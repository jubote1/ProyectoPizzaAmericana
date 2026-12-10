package capaSeguridad;

import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.concurrent.ConcurrentHashMap;

import javax.servlet.http.HttpServletRequest;

import capaDAOCC.AppTokenDAO;
import capaModeloCC.AppToken;

/**
 * El token de las apps moviles: como se emite, como se reconoce y donde se guarda.
 *
 * QUE ES EL TOKEN
 * 32 bytes al azar de SecureRandom, en Base64 sin relleno. No lleva informacion dentro:
 * no es un JWT, no se puede leer ni fabricar. Quien lo tiene, lo tiene porque se lo
 * entregamos nosotros.
 *
 * DONDE VIAJA
 *   Authorization: Bearer <token>
 * En el ENCABEZADO, nunca en la URL. Una clave en la URL queda escrita en el log de
 * accesos de Tomcat, en el proxy y en el historial de cualquier herramienta de red: es
 * una clave publicada. Hoy claveusuario viaja asi, y ese es justamente el problema.
 *
 * QUE SE GUARDA
 * Solo el resumen SHA-256 del token. El token en claro existe en dos sitios: en el
 * telefono y, por un instante, en la respuesta de /AppLogin. Una copia de la base no
 * sirve para entrar.
 *
 * COMO SE USA DESDE UN FILTRO O UN SERVLET
 *   AppToken t = TokenApp.deLaPeticion(req);
 *   if (t != null) { ... t.getIdEmpleado() ... }
 * La validacion se hace UNA sola vez por peticion aunque se pregunte varias veces: el
 * resultado queda guardado en un atributo de la peticion. Asi el filtro de token y el
 * de control de acceso no consultan la base dos veces.
 *
 * Escrito el 2026-12-09.
 */
public final class TokenApp {

	/** Donde queda el resultado ya calculado, para no validar dos veces la misma peticion. */
	private static final String ATRIBUTO = "capaSeguridad.TokenApp.resultado";
	private static final String ATRIBUTO_CALCULADO = "capaSeguridad.TokenApp.calculado";
	private static final String ATRIBUTO_FIREBASE = "capaSeguridad.TokenApp.firebase";

	private static final SecureRandom AZAR = new SecureRandom();

	/** Cada cuanto se escribe el "ultimo uso" de un token en la base. */
	private static final long MILIS_ENTRE_USOS = 60000L;

	/** idtoken -> {ultima escritura, llamadas no escritas todavia} */
	private static final ConcurrentHashMap<Integer, long[]> USOS = new ConcurrentHashMap<Integer, long[]>();

	/** Cuanto se recuerda en memoria el resultado de validar un token. */
	private static final long MILIS_CACHE = 60000L;
	private static final int MAX_CACHE = 5000;

	/** huella -> {momento, AppToken o null si ese token no vale} */
	private static final ConcurrentHashMap<String, Object[]> CACHE = new ConcurrentHashMap<String, Object[]>();

	private TokenApp() {
	}

	/** Un token nuevo, en claro. Hay que entregarlo y olvidarlo: no se puede recuperar. */
	public static String generar() {
		final byte[] bytes = new byte[32];
		AZAR.nextBytes(bytes);
		return (Base64.getUrlEncoder().withoutPadding().encodeToString(bytes));
	}

	/** El resumen con el que se guarda y se busca el token. */
	public static String huella(final String token) {
		if (token == null) {
			return ("");
		}
		try {
			final MessageDigest md = MessageDigest.getInstance("SHA-256");
			final byte[] resumen = md.digest(token.getBytes("UTF-8"));
			final StringBuilder sb = new StringBuilder(64);
			for (int i = 0; i < resumen.length; i++) {
				final String hex = Integer.toHexString(resumen[i] & 0xFF);
				if (hex.length() == 1) {
					sb.append('0');
				}
				sb.append(hex);
			}
			return (sb.toString());
		} catch (final Exception e) {
			return ("");
		}
	}

	/** El texto del encabezado Authorization, sin el "Bearer ". null si no viene. */
	public static String tokenCrudo(final HttpServletRequest req) {
		if (req == null) {
			return (null);
		}
		String cabecera = req.getHeader("Authorization");
		if (cabecera == null || cabecera.trim().length() == 0) {
			//Algunos clientes de Android no dejan poner Authorization a mano. Se acepta
			//tambien un encabezado propio, que es igual de seguro: lo que importa es que
			//NO vaya en la URL.
			cabecera = req.getHeader("X-App-Token");
			if (cabecera == null || cabecera.trim().length() == 0) {
				return (null);
			}
			return (cabecera.trim());
		}
		final String limpia = cabecera.trim();
		if (limpia.regionMatches(true, 0, "Bearer ", 0, 7)) {
			final String token = limpia.substring(7).trim();
			return (token.length() == 0 ? null : token);
		}
		return (null);
	}

	/** true si la peticion trae algo en el encabezado, aunque resulte invalido. */
	public static boolean traeToken(final HttpServletRequest req) {
		return (tokenCrudo(req) != null);
	}

	/**
	 * El token valido de esta peticion, o null si no trae, si vencio, si fue revocado o
	 * si no existe. Se calcula una sola vez por peticion.
	 */
	public static AppToken deLaPeticion(final HttpServletRequest req) {
		if (req == null) {
			return (null);
		}
		if (Boolean.TRUE.equals(req.getAttribute(ATRIBUTO_CALCULADO))) {
			final Object guardado = req.getAttribute(ATRIBUTO);
			return (guardado instanceof AppToken ? (AppToken) guardado : null);
		}
		AppToken token = null;
		try {
			final String crudo = tokenCrudo(req);
			if (crudo != null) {
				token = buscarConCache(huella(crudo));
				if (token != null) {
					anotarUso(token.getIdToken());
				}
			}
		} catch (final Throwable t) {
			//Nunca se revienta por culpa del token: sin token se comporta como la app vieja.
			token = null;
		}
		req.setAttribute(ATRIBUTO_CALCULADO, Boolean.TRUE);
		req.setAttribute(ATRIBUTO, token);
		return (token);
	}

	/**
	 * Busca el token en memoria antes de ir a la base.
	 *
	 * POR QUE: una vez migradas las apps, CADA llamada de CADA celular preguntaria por su
	 * token. El central ya abre una conexion por consulta (no hay pool), asi que eso serian
	 * miles de conexiones nuevas al dia solo para repetir la misma respuesta.
	 *
	 * EL PRECIO: revocar a alguien tarda hasta un minuto en surtir efecto. Es el mismo
	 * minuto que ya tardan los dos interruptores de los filtros, y a cambio la validacion
	 * no toca la base casi nunca.
	 *
	 * Tambien se recuerda el NO: un token que no existe se recuerda igual que uno que si,
	 * para que quien pruebe tokens al azar no genere una consulta por intento. No hay
	 * riesgo de dejar afuera a nadie, porque un token nuevo tiene otra huella.
	 */
	private static AppToken buscarConCache(final String huella) {
		final long ahora = System.currentTimeMillis();
		final Object[] guardado = CACHE.get(huella);
		if (guardado != null && ahora - ((Long) guardado[0]).longValue() < MILIS_CACHE) {
			return ((AppToken) guardado[1]);
		}
		final AppToken token = AppTokenDAO.buscarVigente(huella);
		if (CACHE.size() > MAX_CACHE) {
			CACHE.clear();
		}
		CACHE.put(huella, new Object[] { Long.valueOf(ahora), token });
		return (token);
	}

	/**
	 * Lleva la cuenta de uso sin escribir en la base en cada llamada: acumula y escribe
	 * como mucho una vez por minuto por token.
	 */
	private static void anotarUso(final int idToken) {
		final long ahora = System.currentTimeMillis();
		final Integer clave = Integer.valueOf(idToken);
		final long[] estado = USOS.get(clave);
		if (estado == null) {
			USOS.put(clave, new long[] { ahora, 0L });
			AppTokenDAO.marcarUso(idToken, 1);
			return;
		}
		synchronized (estado) {
			estado[1]++;
			if (ahora - estado[0] < MILIS_ENTRE_USOS) {
				return;
			}
			final int pendientes = (int) estado[1];
			estado[0] = ahora;
			estado[1] = 0L;
			if (USOS.size() > 5000) {
				USOS.clear();
			}
			AppTokenDAO.marcarUso(idToken, pendientes);
		}
	}

	/**
	 * true si la peticion trae una credencial de app valida, de cualquiera de las dos
	 * clases que existen hoy:
	 *
	 *   - un token emitido por /AppLogin  (app de domiciliarios)
	 *   - un token de Firebase Auth       (app de operaciones, que ya entra con Firebase)
	 *
	 * La app de operaciones NO necesita /AppLogin: ya tiene con que identificarse y
	 * FirebaseAuthHelper ya lo verifica criptograficamente y resuelve el empleado. Pedirle
	 * una credencial nueva seria trabajo de mas para quien mantiene esa app y una segunda
	 * identidad que mantener. Lo que falta no es el login: es que los servicios VIEJOS de
	 * esa app miren la credencial que la app ya manda.
	 */
	public static boolean hayCredencialDeApp(final HttpServletRequest req) {
		if (deLaPeticion(req) != null) {
			return (true);
		}
		return (firebaseValido(req));
	}

	/**
	 * true si la peticion trae un token de Firebase valido.
	 *
	 * OJO CON EL CUERPO: FirebaseAuthHelper.authenticate, si no encuentra el encabezado,
	 * cae a request.getParameter("id_token"), y eso CONSUME el cuerpo de un POST. Un
	 * filtro que lo llamara a ciegas dejaria sin cuerpo a los servicios que lo leen ellos
	 * mismos. Por eso aqui solo se llama cuando el encabezado Authorization ya trae un
	 * Bearer: en ese caso authenticate lo saca de alli y nunca toca los parametros.
	 */
	public static boolean firebaseValido(final HttpServletRequest req) {
		if (req == null) {
			return (false);
		}
		final Object guardado = req.getAttribute(ATRIBUTO_FIREBASE);
		if (guardado instanceof Boolean) {
			return (((Boolean) guardado).booleanValue());
		}
		boolean valido = false;
		try {
			final String cabecera = req.getHeader("Authorization");
			if (cabecera != null && cabecera.trim().regionMatches(true, 0, "Bearer ", 0, 7)) {
				valido = FirebaseAuthHelper.authenticate(req) != null;
			}
		} catch (final Throwable t) {
			valido = false;
		}
		req.setAttribute(ATRIBUTO_FIREBASE, Boolean.valueOf(valido));
		return (valido);
	}

	/** La version de la app, si la manda. Sirve para saber a quien falta empujar. */
	public static String versionApp(final HttpServletRequest req) {
		if (req == null) {
			return ("");
		}
		final String v = req.getHeader("X-App-Version");
		if (v == null || v.trim().length() == 0) {
			return ("");
		}
		final String limpia = v.trim();
		return (limpia.length() > 30 ? limpia.substring(0, 30) : limpia);
	}

	/** Lo que vio el proxy de confianza: el ULTIMO X-Forwarded-For, no el primero. */
	public static String ipOrigen(final HttpServletRequest req) {
		if (req == null) {
			return ("");
		}
		final String xff = req.getHeader("X-Forwarded-For");
		if (xff != null && xff.trim().length() > 0) {
			final String[] partes = xff.split(",");
			return (partes[partes.length - 1].trim());
		}
		final String directa = req.getRemoteAddr();
		return (directa == null ? "" : directa);
	}
}
