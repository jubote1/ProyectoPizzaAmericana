package capaSeguridad.filtro;

import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import javax.servlet.Filter;
import javax.servlet.FilterChain;
import javax.servlet.FilterConfig;
import javax.servlet.ReadListener;
import javax.servlet.ServletException;
import javax.servlet.ServletInputStream;
import javax.servlet.ServletRequest;
import javax.servlet.ServletResponse;
import javax.servlet.annotation.WebFilter;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletRequestWrapper;
import javax.servlet.http.HttpServletResponse;

import capaDAOCC.ParametrosDAO;
import capaModeloCC.Parametro;
import utilidadesCC.RegistroUsoServicio;

/**
 * Filtro de seguridad EXCLUSIVO para los endpoints del Agente de Voz (/api/voz/v1/*).
 * No afecta ni intercepta /api/brevo/webhook ni ningun otro servicio existente.
 *
 * Capas de proteccion aplicadas:
 * 1. Whitelist opcional de IPs (parametro general.parametros: VOZ_IPS_PERMITIDAS, ej. 100.20.5.228 de Retell).
 * 2. Rate limiting ligero por IP (60 peticiones/minuto).
 * 3. Autenticacion criptografica nativa de Retell (header X-Retell-Signature = v=ts,d=hmacSha256(body+ts, key))
 *    contra VOZ_RETELL_API_KEY (o variable de entorno RETELL_API_KEY), con tolerancia de 5 minutos,
 *    y/o clave secreta en header X-Voz-Api-Key / Authorization: Bearer <VOZ_API_KEY>.
 *    Cerrado por defecto (HTTP 401) si no hay clave configurada.
 */
@WebFilter(urlPatterns = { "/api/voz/v1/*" })
public class VozRetellAuthFilter implements Filter {

	private static final long VENTANA_FIRMA_MS = 5 * 60 * 1000L;
	private static final long CACHE_PARAM_MS = 60 * 1000L;
	private static final int MAX_REQ_POR_MIN = 60;
	private static final int MAX_BODY_BYTES = 256 * 1024;

	private static volatile long cacheExpiraEn = 0L;
	private static volatile String cacheRetellKey = "";
	private static volatile String cacheApiKey = "";
	private static volatile Set<String> cacheIpsPermitidas = new HashSet<>();

	private static final ConcurrentHashMap<String, VentanaRate> RATE_MAP = new ConcurrentHashMap<>();

	private static class VentanaRate {
		long minutoInicio;
		final AtomicInteger contador = new AtomicInteger(0);
	}

	@Override
	public void init(final FilterConfig filterConfig) throws ServletException {
	}

	@Override
	public void destroy() {
	}

	@Override
	public void doFilter(final ServletRequest request, final ServletResponse response, final FilterChain chain)
			throws IOException, ServletException {

		final HttpServletRequest req = (HttpServletRequest) request;
		final HttpServletResponse res = (HttpServletResponse) response;

		res.setContentType("application/json; charset=UTF-8");
		res.setCharacterEncoding("UTF-8");

		refrescarParametrosSiNecesario();

		final String ipOrigen = extraerIpCliente(req);

		// 1. Whitelist opcional de IP
		if (!cacheIpsPermitidas.isEmpty() && !cacheIpsPermitidas.contains(ipOrigen)) {
			RegistroUsoServicio.anotar("voz/auth-ip-bloqueada", req, ipOrigen);
			responderError(res, HttpServletResponse.SC_FORBIDDEN, "IP no autorizada.");
			return;
		}

		// 2. Rate limiting basico por IP
		if (superaRateLimit(ipOrigen)) {
			RegistroUsoServicio.anotar("voz/auth-rate-limit", req, ipOrigen);
			responderError(res, 429, "Demasiadas solicitudes.");
			return;
		}

		// 3. Cachear el cuerpo crudo para verificar firma Retell sin consumir el stream del servlet
		final CachedBodyHttpServletRequest wrappedReq = new CachedBodyHttpServletRequest(req);
		final String rawBody = new String(wrappedReq.getCachedBody(), StandardCharsets.UTF_8);

		final boolean hayRetellKey = !cacheRetellKey.isEmpty();
		final boolean hayApiKey = !cacheApiKey.isEmpty();

		if (!hayRetellKey && !hayApiKey) {
			responderError(res, HttpServletResponse.SC_UNAUTHORIZED,
					"Seguridad de /api/voz/v1 no configurada (defina VOZ_RETELL_API_KEY o VOZ_API_KEY).");
			return;
		}

		boolean autorizado = false;

		// 3a. Validacion por firma criptografica nativa de Retell AI (X-Retell-Signature)
		final String retellSig = req.getHeader("X-Retell-Signature");
		if (hayRetellKey && retellSig != null && !retellSig.trim().isEmpty()) {
			autorizado = verificarFirmaRetell(rawBody, cacheRetellKey, retellSig.trim());
		}

		// 3b. Validacion por Header secreto X-Voz-Api-Key o Authorization: Bearer <token>
		if (!autorizado && hayApiKey) {
			final String headerKey = req.getHeader("X-Voz-Api-Key");
			final String authHeader = req.getHeader("Authorization");
			String token = headerKey != null ? headerKey.trim() : "";
			if (token.isEmpty() && authHeader != null && authHeader.startsWith("Bearer ")) {
				token = authHeader.substring("Bearer ".length()).trim();
			}
			if (!token.isEmpty() && constanteEquals(cacheApiKey, token)) {
				autorizado = true;
			}
		}

		if (!autorizado) {
			RegistroUsoServicio.anotar("voz/auth-rechazada", req, ipOrigen);
			responderError(res, HttpServletResponse.SC_UNAUTHORIZED, "No autorizado.");
			return;
		}

		chain.doFilter(wrappedReq, response);
	}

	private static void refrescarParametrosSiNecesario() {
		final long ahora = System.currentTimeMillis();
		if (ahora < cacheExpiraEn) {
			return;
		}
		synchronized (VozRetellAuthFilter.class) {
			if (ahora < cacheExpiraEn) {
				return;
			}
			String rk = leerParametroSeguro("VOZ_RETELL_API_KEY");
			if (rk.isEmpty()) {
				final String env = System.getenv("RETELL_API_KEY");
				if (env != null) {
					rk = env.trim();
				}
			}
			final String ak = leerParametroSeguro("VOZ_API_KEY");
			final String ipsRaw = leerParametroSeguro("VOZ_IPS_PERMITIDAS");
			final Set<String> ips = new HashSet<>();
			if (!ipsRaw.isEmpty()) {
				for (final String p : ipsRaw.split("[,;\\s]+")) {
					if (!p.trim().isEmpty()) {
						ips.add(p.trim());
					}
				}
			}
			cacheRetellKey = rk;
			cacheApiKey = ak;
			cacheIpsPermitidas = ips;
			cacheExpiraEn = ahora + CACHE_PARAM_MS;
		}
	}

	private static String leerParametroSeguro(final String nombre) {
		try {
			final Parametro p = ParametrosDAO.obtenerParametro(nombre);
			if (p != null && p.getValorTexto() != null) {
				return p.getValorTexto().trim();
			}
		} catch (final Exception ignored) {
		}
		return "";
	}

	private static boolean verificarFirmaRetell(final String rawBody, final String apiKey, final String headerSig) {
		try {
			String tsStr = null;
			String digestHex = null;
			for (final String parte : headerSig.split(",")) {
				final String[] kv = parte.trim().split("=", 2);
				if (kv.length == 2) {
					if ("v".equals(kv[0].trim())) {
						tsStr = kv[1].trim();
					} else if ("d".equals(kv[0].trim())) {
						digestHex = kv[1].trim();
					}
				}
			}
			if (tsStr == null || digestHex == null) {
				return false;
			}
			final long tsMs = Long.parseLong(tsStr);
			final long diff = Math.abs(System.currentTimeMillis() - tsMs);
			if (diff > VENTANA_FIRMA_MS) {
				return false;
			}
			final String payload = (rawBody == null ? "" : rawBody) + tsStr;
			final Mac mac = Mac.getInstance("HmacSHA256");
			mac.init(new SecretKeySpec(apiKey.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
			final byte[] hash = mac.doFinal(payload.getBytes(StandardCharsets.UTF_8));
			final StringBuilder hex = new StringBuilder(hash.length * 2);
			for (final byte b : hash) {
				hex.append(String.format("%02x", b));
			}
			return constanteEquals(hex.toString(), digestHex.toLowerCase());
		} catch (final Exception e) {
			return false;
		}
	}

	private static boolean constanteEquals(final String a, final String b) {
		if (a == null || b == null) {
			return false;
		}
		return MessageDigest.isEqual(a.getBytes(StandardCharsets.UTF_8), b.getBytes(StandardCharsets.UTF_8));
	}

	private static String extraerIpCliente(final HttpServletRequest req) {
		String ip = req.getHeader("CF-Connecting-IP");
		if (ip == null || ip.trim().isEmpty()) {
			final String xff = req.getHeader("X-Forwarded-For");
			if (xff != null && !xff.trim().isEmpty()) {
				ip = xff.split(",")[0].trim();
			}
		}
		if (ip == null || ip.trim().isEmpty()) {
			ip = req.getHeader("X-Real-IP");
		}
		if (ip == null || ip.trim().isEmpty()) {
			ip = req.getRemoteAddr();
		}
		return ip == null ? "" : ip.trim();
	}

	private static boolean superaRateLimit(final String ip) {
		final long minutoActual = System.currentTimeMillis() / 60000L;
		final VentanaRate v = RATE_MAP.computeIfAbsent(ip, k -> {
			final VentanaRate nueva = new VentanaRate();
			nueva.minutoInicio = minutoActual;
			return nueva;
		});
		synchronized (v) {
			if (v.minutoInicio != minutoActual) {
				v.minutoInicio = minutoActual;
				v.contador.set(0);
			}
			return v.contador.incrementAndGet() > MAX_REQ_POR_MIN;
		}
	}

	private static void responderError(final HttpServletResponse res, final int status, final String mensaje)
			throws IOException {
		res.setStatus(status);
		final String msgEsc = mensaje == null ? "" : mensaje.replace("\"", "\\\"");
		res.getWriter().write("{\"servicio\":\"voz\",\"version\":\"v1\",\"ok\":false,\"mensaje\":\"" + msgEsc + "\"}");
	}

	private static class CachedBodyHttpServletRequest extends HttpServletRequestWrapper {
		private final byte[] cachedBody;

		CachedBodyHttpServletRequest(final HttpServletRequest request) throws IOException {
			super(request);
			final InputStream is = request.getInputStream();
			final ByteArrayOutputStream baos = new ByteArrayOutputStream();
			final byte[] buf = new byte[4096];
			int total = 0;
			int n;
			while ((n = is.read(buf)) != -1) {
				total += n;
				if (total > MAX_BODY_BYTES) {
					break;
				}
				baos.write(buf, 0, n);
			}
			this.cachedBody = baos.toByteArray();
		}

		byte[] getCachedBody() {
			return Arrays.copyOf(this.cachedBody, this.cachedBody.length);
		}

		@Override
		public ServletInputStream getInputStream() {
			final ByteArrayInputStream bais = new ByteArrayInputStream(this.cachedBody);
			return new ServletInputStream() {
				@Override
				public boolean isFinished() {
					return bais.available() == 0;
				}

				@Override
				public boolean isReady() {
					return true;
				}

				@Override
				public void setReadListener(final ReadListener readListener) {
				}

				@Override
				public int read() {
					return bais.read();
				}
			};
		}

		@Override
		public BufferedReader getReader() {
			return new BufferedReader(new InputStreamReader(this.getInputStream(), StandardCharsets.UTF_8));
		}
	}
}
