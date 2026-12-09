package capaSeguridad.filtro;

import java.io.IOException;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

import javax.servlet.Filter;
import javax.servlet.FilterChain;
import javax.servlet.FilterConfig;
import javax.servlet.ServletException;
import javax.servlet.ServletRequest;
import javax.servlet.ServletResponse;
import javax.servlet.annotation.WebFilter;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

import capaDAOCC.ParametrosDAO;
import capaModeloCC.Usuario;
import conexionCC.ConexionBaseDatos;

/**
 * Control de acceso de TODOS los servicios del central, por clase de servicio.
 *
 * POR QUE EXISTE
 *
 * De 374 servlets, solo 8 estaban catalogados en pantalla_servlet y el SeguridadFilter solo
 * actua sobre esos. Los otros 366 quedaban abiertos, y cerrarlos a ciegas rompe cosas: al cerrar
 * GetParametro hubo que revisar a mano las trece pantallas que lo llamaban. Este filtro cambia el
 * enfoque: TODO servicio tiene una clase, y la clase dice que se le exige.
 *
 * LAS CLASES (tabla pizzaamericana.servicio_acceso, editable sin desplegar)
 *
 *   SESION    Lo usan las pantallas web. Exige sesion de usuario (la que crea GetIngresarAplicacion).
 *   INTERNO   Lo usan el POS, la tablet o Servicios. No traen sesion: se exige que la llamada
 *             venga de la red interna.
 *   MIXTO     Lo usan pantallas y maquinas: pasa con sesion O desde la red interna.
 *   EXTERNO   Webhooks, bots y apps con su propia credencial. Aqui no se exige nada todavia: cada
 *             integracion tiene o tendra su propia firma.
 *   PUBLICO   Es publico a proposito (ingreso, vacantes). No se exige nada.
 *   PENDIENTE Aun sin decidir. No se exige nada.
 *
 * Un servicio que NO esta en la tabla se anota como SIN_CLASIFICAR: asi se mide cuanto falta.
 *
 * NO BLOQUEA NADA SI NO SE LE PIDE. Doble interruptor, los dos en general/tabla, releidos cada 60
 * segundos, sin desplegar ni reiniciar:
 *
 *   1. general.parametros SEGURIDADACCESOMODO = ENFORCE   (por defecto o ausente: solo registra)
 *   2. servicio_acceso.modo = ENFORCE en la fila de ESE servicio  (por defecto LOG)
 *
 * Solo si los dos dicen ENFORCE se rechaza. Volver atras es cambiar una fila.
 *
 * LO QUE NO HACE, A PROPOSITO
 *
 * - Nunca falla cerrado: cualquier excepcion (tabla sin crear, base caida, un bug) deja pasar la
 *   peticion, igual que el SeguridadFilter y la traza.
 * - No toca el cuerpo ni los parametros de la peticion (no llama a getParameter*): hay servicios
 *   que leen el cuerpo ellos mismos, como ObtenerRespuestaWompi.
 * - No escribe en la base por peticion: una linea al log y ya. La tabla se lee una vez por minuto.
 * - No escribe valores de parametros, solo la ruta, la clase y el veredicto.
 * - No toca /api/* (el agente de voz tiene su propio filtro) ni archivos estaticos.
 *
 * LA IP QUE SE USA
 *
 * El central esta detras de un proxy: getRemoteAddr() siempre es el proxy. Se usa el ULTIMO
 * elemento de X-Forwarded-For, que es lo que el proxy de confianza vio conectarse, y NO el primero:
 * el primero lo puede escribir quien llama y entonces cualquiera se haria pasar por la red
 * interna. Si no hay encabezado, getRemoteAddr().
 *
 * Parametros: SEGURIDADACCESOMODO (LOG|ENFORCE) y SEGURIDADREDESEXTRA (prefijos de IP separados por
 * coma que tambien cuentan como red interna, por ejemplo la IP publica de la oficina).
 *
 * Como se lee: grep "SEGACC" catalina.out
 *   SEGACC|fecha|ruta|clase|modo|veredicto|quien|ip|xff|origen|repetidas
 *
 * Estado de esta descripcion: escrita junto con el filtro el 2026-12-06.
 */
@WebFilter("/*")
public class ControlAccesoServiciosFilter implements Filter {

	private static final long MILIS_REFRESCO = 60000L;
	private static final long MILIS_SILENCIO = 30000L;
	private static final int MAX_CLAVES_SILENCIO = 5000;

	private static final class Regla {
		final String clase;
		final boolean enforce;

		Regla(final String clase, final boolean enforce) {
			this.clase = clase;
			this.enforce = enforce;
		}
	}

	private static final class Veredicto {
		final String codigo;
		final String clase;
		final boolean bloquear;
		final int codigoHttp;

		Veredicto(final String codigo, final String clase, final boolean bloquear, final int codigoHttp) {
			this.codigo = codigo;
			this.clase = clase;
			this.bloquear = bloquear;
			this.codigoHttp = codigoHttp;
		}
	}

	private static volatile Map<String, Regla> reglas = new HashMap<String, Regla>();
	private static volatile boolean cargado = false;
	private static volatile boolean enforceGlobal = false;
	private static volatile String[] redesExtra = new String[0];
	private static volatile long ultimaCarga = 0L;
	private static final AtomicBoolean cargando = new AtomicBoolean(false);

	/** clave -> {ultimo log, repeticiones suprimidas desde entonces} */
	private static final ConcurrentHashMap<String, long[]> silencio = new ConcurrentHashMap<String, long[]>();

	public void init(final FilterConfig config) throws ServletException {
	}

	public void destroy() {
	}

	public void doFilter(final ServletRequest request, final ServletResponse response, final FilterChain chain)
			throws IOException, ServletException {
		boolean bloqueado = false;
		//TODO lo del filtro va dentro de un try: pase lo que pase, la peticion sigue.
		try {
			if (request instanceof HttpServletRequest && response instanceof HttpServletResponse) {
				final HttpServletRequest req = (HttpServletRequest) request;
				refrescarSiToca();
				if (cargado) {
					final Veredicto v = evaluar(req);
					if (v != null) {
						anotar(req, v);
						if (v.bloquear) {
							bloqueado = true;
							((HttpServletResponse) response).sendError(v.codigoHttp, "Acceso no autorizado");
						}
					}
				}
			}
		} catch (final Throwable t) {
			//Ni siquiera se escribe el error: si el log esta fallando, insistir empeora.
		}
		if (!bloqueado) {
			chain.doFilter(request, response);
		}
	}

	/** Devuelve null si todo esta bien (o no aplica). */
	private Veredicto evaluar(final HttpServletRequest req) {
		final String ruta = req.getServletPath();
		if (ruta == null || ruta.length() == 0 || "/".equals(ruta) || ruta.startsWith("/api/") || esEstatico(ruta)) {
			return null;
		}
		final Regla regla = reglas.get(ruta);
		if (regla == null) {
			//No esta en la tabla: se anota para medir cuanto falta. Nunca se bloquea.
			return new Veredicto("SIN_CLASIFICAR", "-", false, 0);
		}
		final String clase = regla.clase;
		String codigo = null;
		int http = 403;
		if ("SESION".equals(clase)) {
			if (!haySesion(req)) {
				codigo = "SIN_SESION";
				http = 401;
			}
		} else if ("INTERNO".equals(clase)) {
			if (!esRedInterna(ipOrigen(req))) {
				codigo = "FUERA_DE_RED_INTERNA";
			}
		} else if ("MIXTO".equals(clase)) {
			if (!haySesion(req) && !esRedInterna(ipOrigen(req))) {
				codigo = "SIN_SESION_NI_RED_INTERNA";
			}
		}
		if (codigo == null) {
			return null;
		}
		//Un token de app valido es credencial suficiente: la app de domiciliarios y la de
		//operaciones no tienen sesion de navegador ni llaman desde la red interna. Se
		//pregunta solo aqui, cuando la peticion iba a quedar marcada, para no consultar la
		//base por cada llamada que traiga un encabezado Authorization de otra integracion.
		if (capaSeguridad.TokenApp.deLaPeticion(req) != null) {
			return null;
		}
		return new Veredicto(codigo, clase, enforceGlobal && regla.enforce, http);
	}

	private boolean haySesion(final HttpServletRequest req) {
		final HttpSession sesion = req.getSession(false);
		return sesion != null && sesion.getAttribute("usuario") instanceof Usuario;
	}

	/** Lo que vio el proxy de confianza: el ultimo elemento de X-Forwarded-For, o la conexion directa. */
	private String ipOrigen(final HttpServletRequest req) {
		final String xff = req.getHeader("X-Forwarded-For");
		if (xff != null && xff.trim().length() > 0) {
			final String[] partes = xff.split(",");
			return partes[partes.length - 1].trim();
		}
		return req.getRemoteAddr();
	}

	private boolean esRedInterna(final String ipTexto) {
		if (ipTexto == null) {
			return false;
		}
		String ip = ipTexto.trim();
		final int porcentaje = ip.indexOf('%');
		if (porcentaje > 0) {
			ip = ip.substring(0, porcentaje);
		}
		if ("::1".equals(ip) || "0:0:0:0:0:0:0:1".equals(ip)) {
			return true;
		}
		final String[] extra = redesExtra;
		for (int i = 0; i < extra.length; i++) {
			if (extra[i].length() > 0 && ip.startsWith(extra[i])) {
				return true;
			}
		}
		final String[] o = ip.split("\\.");
		if (o.length != 4) {
			return false;
		}
		try {
			final int a = Integer.parseInt(o[0]);
			final int b = Integer.parseInt(o[1]);
			if (a == 10 || a == 127) {
				return true;
			}
			if (a == 192 && b == 168) {
				return true;
			}
			if (a == 172 && b >= 16 && b <= 31) {
				return true;
			}
		} catch (final NumberFormatException e) {
			return false;
		}
		return false;
	}

	private void anotar(final HttpServletRequest req, final Veredicto v) {
		final String ruta = req.getServletPath();
		final String ip = ipOrigen(req);
		final String clave = ruta + "|" + v.codigo + "|" + ip;
		final long ahora = System.currentTimeMillis();
		final long[] previo = silencio.get(clave);
		if (previo != null && ahora - previo[0] < MILIS_SILENCIO) {
			previo[1]++;
			return;
		}
		final long suprimidas = previo == null ? 0L : previo[1];
		if (silencio.size() > MAX_CLAVES_SILENCIO) {
			silencio.clear();
		}
		silencio.put(clave, new long[] { ahora, 0L });

		String origen = req.getHeader("Referer");
		if (origen == null || origen.trim().length() == 0) {
			origen = "(sin referer)";
		} else {
			final int corte = origen.indexOf('?');
			if (corte > 0) {
				origen = origen.substring(0, corte);
			}
		}
		String quien = "(sin sesion)";
		final HttpSession sesion = req.getSession(false);
		if (sesion != null) {
			final Object u = sesion.getAttribute("usuario");
			quien = (u instanceof Usuario) ? ("sesion:" + ((Usuario) u).getNombreUsuario()) : "(sesion sin usuario)";
		}
		String xff = req.getHeader("X-Forwarded-For");
		if (xff == null) {
			xff = "";
		} else if (xff.length() > 120) {
			xff = xff.substring(0, 120) + "...";
		}
		System.out.println("SEGACC|" + new java.sql.Timestamp(ahora) + "|" + ruta + "|" + v.clase + "|"
				+ (v.bloquear ? "ENFORCE" : "LOG") + "|" + v.codigo + "|" + quien + "|" + ip + "|" + xff + "|"
				+ origen + "|rep=" + suprimidas);
	}

	/** Relee la tabla y los parametros como mucho una vez por minuto, y una sola peticion a la vez. */
	private void refrescarSiToca() {
		final long ahora = System.currentTimeMillis();
		if (ahora - ultimaCarga < MILIS_REFRESCO) {
			return;
		}
		if (!cargando.compareAndSet(false, true)) {
			return;
		}
		try {
			ultimaCarga = ahora;
			cargar();
		} catch (final Throwable t) {
			//Se conserva lo ultimo que se cargo. Si nunca se cargo (tabla sin crear), no se evalua nada.
		} finally {
			cargando.set(false);
		}
	}

	private void cargar() throws Exception {
		final Map<String, Regla> nuevo = new HashMap<String, Regla>();
		final ConexionBaseDatos con = new ConexionBaseDatos();
		final Connection con1 = con.obtenerConexionBDPrincipal();
		try {
			final Statement stm = con1.createStatement();
			final ResultSet rs = stm.executeQuery("select patron_url, clase, modo from servicio_acceso");
			while (rs.next()) {
				nuevo.put(rs.getString(1), new Regla(rs.getString(2), "ENFORCE".equalsIgnoreCase(rs.getString(3))));
			}
			rs.close();
			stm.close();
		} finally {
			try {
				con1.close();
			} catch (final Exception e) {
			}
		}
		reglas = nuevo;
		cargado = true;

		String modo = ParametrosDAO.retornarValorAlfanumerico("SEGURIDADACCESOMODO");
		enforceGlobal = modo != null && "ENFORCE".equalsIgnoreCase(modo.trim());
		final String extra = ParametrosDAO.retornarValorAlfanumerico("SEGURIDADREDESEXTRA");
		if (extra == null || extra.trim().length() == 0) {
			redesExtra = new String[0];
		} else {
			final String[] partes = extra.split(",");
			for (int i = 0; i < partes.length; i++) {
				partes[i] = partes[i].trim();
			}
			redesExtra = partes;
		}
	}

	private boolean esEstatico(final String ruta) {
		final String r = ruta.toLowerCase();
		return r.endsWith(".js") || r.endsWith(".css") || r.endsWith(".png") || r.endsWith(".jpg")
				|| r.endsWith(".jpeg") || r.endsWith(".gif") || r.endsWith(".ico") || r.endsWith(".svg")
				|| r.endsWith(".woff") || r.endsWith(".woff2") || r.endsWith(".ttf") || r.endsWith(".map")
				|| r.endsWith(".html") || r.endsWith(".htm") || r.endsWith(".mp3") || r.endsWith(".wav")
				|| r.endsWith(".json");
	}
}
