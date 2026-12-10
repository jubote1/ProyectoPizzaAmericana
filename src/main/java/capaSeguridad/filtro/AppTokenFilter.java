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
import capaModeloCC.AppToken;
import capaSeguridad.TokenApp;
import conexionCC.ConexionBaseDatos;

/**
 * Exige (o solo anota) el token de las apps moviles en los servicios que esas apps usan.
 *
 * POR QUE EXISTE
 *
 * La app de domiciliarios y la app de operaciones llaman servicios del central que no
 * piden NINGUNA credencial: quien conozca la URL los llama. No se pueden cerrar de golpe
 * porque las apps se distribuyen por Play Store y no se puede obligar a todo el mundo a
 * actualizar el mismo dia. Este filtro permite que las dos formas convivan.
 *
 * LAS DOS LLAVES (ninguna necesita desplegar ni reiniciar; se releen cada 60 segundos)
 *
 *   1. general.parametros APPTOKENMODO = ENFORCE   (por defecto o ausente: solo anota)
 *   2. pizzaamericana.app_servicio.modo = ENFORCE en la fila de ESE servicio
 *
 * Solo si las dos dicen ENFORCE se rechaza una llamada sin token. Volver atras es
 * cambiar una fila.
 *
 * QUE PASA EN CADA CASO
 *
 *   Token valido          -> pasa. Ademas queda disponible con TokenApp.deLaPeticion(req),
 *                            asi que el servicio ya puede saber QUIEN pregunta.
 *   Token vencido o malo  -> en LOG pasa igual que hoy; en ENFORCE 401.
 *   Sin token             -> en LOG pasa igual que hoy y se anota; en ENFORCE 401.
 *
 * En TODOS los casos se devuelve el encabezado X-App-Token-Estado (OK, INVALIDO o
 * SIN_TOKEN). Es la senal para que la app nueva sepa que su token ya no sirve y vuelva a
 * entrar por /AppLogin, y sirve para probar el cambio antes de prender nada.
 *
 * EL CRITERIO PARA PRENDER ENFORCE NO ES UNA FECHA, ES EL LOG
 * Cuando pasen varios dias seguidos sin una sola linea SIN_TOKEN de un servicio, es que
 * todos los telefonos ya actualizaron. Ahi se cambia el modo de esa fila.
 *
 * NO SE ANOTA LO QUE VIENE DE UNA PANTALLA
 * Algunos de estos servicios tambien los llama una pantalla web, que trae sesion. Esas
 * llamadas se dejan pasar sin anotarlas: si no, el log se llena de ruido y "cero
 * SIN_TOKEN" nunca llegaria. Lo que se mide es la app, que no trae sesion.
 *
 * LO QUE NO HACE, A PROPOSITO
 * - Nunca falla cerrado: cualquier excepcion deja pasar la peticion.
 * - No toca el cuerpo ni los parametros (no llama a getParameter*): hay servicios que
 *   leen el cuerpo ellos mismos.
 * - No escribe en la base por peticion. El "ultimo uso" del token lo agrupa TokenApp y se
 *   escribe como mucho una vez por minuto por token.
 *
 * Como se lee:  grep "APPTOKEN|" catalina.out
 *   APPTOKEN|fecha|ruta|aplicacion|modo|estado|ip|version-app|rep=n
 *
 * Escrito el 2026-12-09.
 */
@WebFilter("/*")
public class AppTokenFilter implements Filter {

	private static final long MILIS_REFRESCO = 60000L;
	private static final long MILIS_SILENCIO = 30000L;
	private static final int MAX_CLAVES_SILENCIO = 5000;

	private static final class Regla {
		final String aplicacion;
		final boolean enforce;

		Regla(final String aplicacion, final boolean enforce) {
			this.aplicacion = aplicacion;
			this.enforce = enforce;
		}
	}

	private static volatile Map<String, Regla> reglas = new HashMap<String, Regla>();
	private static volatile boolean cargado = false;
	private static volatile boolean enforceGlobal = false;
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
				final HttpServletResponse res = (HttpServletResponse) response;
				refrescarSiToca();
				if (cargado) {
					final Regla regla = reglas.get(rutaDe(req));
					if (regla != null) {
						bloqueado = evaluar(req, res, regla);
					}
				}
			}
		} catch (final Throwable t) {
			//Ni siquiera se escribe el error: si el log esta fallando, insistir empeora.
			bloqueado = false;
		}
		if (!bloqueado) {
			chain.doFilter(request, response);
		}
	}

	/** Devuelve true si la peticion queda bloqueada. */
	private boolean evaluar(final HttpServletRequest req, final HttpServletResponse res, final Regla regla)
			throws IOException {
		final AppToken token = TokenApp.deLaPeticion(req);
		if (token != null) {
			res.setHeader("X-App-Token-Estado", "OK");
			return (false);
		}
		//La app de operaciones ya entra con Firebase: ese token tambien vale.
		if (TokenApp.firebaseValido(req)) {
			res.setHeader("X-App-Token-Estado", "OK");
			return (false);
		}

		final boolean traia = TokenApp.traeToken(req);
		final String estado = traia ? "INVALIDO" : "SIN_TOKEN";
		res.setHeader("X-App-Token-Estado", estado);

		//Una pantalla web con sesion no es la app: pasa y no ensucia la medicion.
		if (!traia && haySesionWeb(req)) {
			return (false);
		}

		final boolean enforce = enforceGlobal && regla.enforce;
		anotar(req, regla, estado, enforce);
		if (!enforce) {
			return (false);
		}
		res.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
		res.setContentType("application/json; charset=UTF-8");
		res.getWriter().write("{\"resultado\":\"error\",\"mensaje\":\"Sesion de la aplicacion vencida. "
				+ "Vuelva a ingresar.\",\"estado\":\"" + estado + "\"}");
		return (true);
	}

	private boolean haySesionWeb(final HttpServletRequest req) {
		final HttpSession sesion = req.getSession(false);
		return (sesion != null && sesion.getAttribute("usuario") instanceof capaModeloCC.Usuario);
	}

	private String rutaDe(final HttpServletRequest req) {
		final String ruta = req.getServletPath();
		return (ruta == null ? "" : ruta);
	}

	private void anotar(final HttpServletRequest req, final Regla regla, final String estado,
			final boolean enforce) {
		final String ruta = rutaDe(req);
		final String ip = TokenApp.ipOrigen(req);
		final String clave = ruta + "|" + estado + "|" + ip;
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

		String version = TokenApp.versionApp(req);
		if (version.length() == 0) {
			version = "(sin version)";
		}
		System.out.println("APPTOKEN|" + new java.sql.Timestamp(ahora) + "|" + ruta + "|" + regla.aplicacion
				+ "|" + (enforce ? "ENFORCE" : "LOG") + "|" + estado + "|" + ip + "|" + version
				+ "|rep=" + suprimidas);
	}

	/** Relee la tabla y el parametro como mucho una vez por minuto, y una sola peticion a la vez. */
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
			//Se conserva lo ultimo que se cargo. Si nunca se cargo (tabla sin crear), no
			//se evalua nada y todo sigue como antes de este filtro.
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
			final ResultSet rs = stm.executeQuery("select patron_url, aplicacion, modo from app_servicio");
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

		final String modo = ParametrosDAO.retornarValorAlfanumerico("APPTOKENMODO");
		enforceGlobal = modo != null && "ENFORCE".equalsIgnoreCase(modo.trim());
	}
}
