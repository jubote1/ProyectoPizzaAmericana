package capaServicioCC;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.PrintWriter;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import org.apache.log4j.Logger;
import org.json.simple.JSONObject;
import org.json.simple.parser.JSONParser;

import capaControladorCC.PedidoCtrl;
import capaDAOCC.AppTokenDAO;
import capaDAOCC.ParametrosDAO;
import capaModeloCC.AppToken;
import capaSeguridad.TokenApp;
import utilidadesCC.LimitadorIntentos;

/**
 * Ingreso de las apps moviles: recibe la clave y entrega un token.
 *
 * Ruta: /ProyectoPizzaAmericana/AppLogin   Metodos: POST unicamente.
 * Tipo: Entrega credencial.  Acceso: publico a proposito (es la puerta), con freno de intentos.
 *
 * Recibe, EN EL CUERPO (form-urlencoded o JSON), nunca en la URL:
 *   aplicacion  DOMICILIARIOS  (la app de operaciones no entra por aqui: usa Firebase)
 *   idtienda    entero
 *   clave       la misma clave rapida que la persona usa hoy en el POS
 * Y opcionalmente el encabezado X-App-Version con la version de la app.
 *
 * Devuelve 200 con {"resultado":"ok","token":...,"vence":...,"idempleado":...,"nombre":...}
 *          401 con {"resultado":"error","mensaje":"Usuario o clave incorrectos"}
 *          429 cuando ese origen ya fallo demasiadas veces.
 *
 * POR QUE EN EL CUERPO Y NO EN LA URL
 * Hoy la clave del domiciliario viaja como ?claveusuario=..., y una clave en la URL queda
 * escrita en el log de accesos de Tomcat, en el proxy y en el historial de cualquier
 * herramienta de red. El cuerpo de un POST no queda en ninguno de esos sitios.
 *
 * COMO SE COMPRUEBA LA CLAVE
 * 1. Se busca en general.empleado (el maestro del central). Resuelve la mayoria de los
 *    casos sin salir a la red y ademas dice QUIEN es (idempleado) y si es administrador.
 * 2. Si no esta alli, se le pregunta a la tienda, igual que hacen hoy los demas
 *    servicios: los domiciliarios temporales y los usuarios creados solo en una tienda
 *    no existen en el maestro del central. Si la tienda dice que si, el token se emite
 *    con idempleado 0 y el nombre que devolvio la tienda.
 * Si la tienda no contesta (cerrada o sin conexion) y la clave tampoco esta en el
 * maestro, no se entrega token. Mientras APPTOKENMODO siga en LOG eso no deja a nadie
 * por fuera: la app sigue trabajando sin token.
 *
 * LA CLAVE SE EXIGE ALFANUMERICA
 * No es cosmetico. La tienda arma su consulta concatenando la clave
 * (UsuarioDAO.validarAutenticacionRapida), asi que una clave con comilla inyecta SQL en
 * la base de la tienda. Rechazarla aqui cierra ese camino desde el central, sin esperar
 * a desplegar las once tiendas.
 *
 * Escrito el 2026-12-09.
 */
@WebServlet("/AppLogin")
public class AppLogin extends HttpServlet {

	private static final long serialVersionUID = 1L;

	/** Lo que se acepta como clave. Cualquier otra cosa se rechaza sin consultar nada. */
	private static final String CLAVE_VALIDA = "^[A-Za-z0-9]{3,20}$";

	private static final int HORAS_POR_DEFECTO = 16;

	protected void doGet(final HttpServletRequest request, final HttpServletResponse response)
			throws ServletException, IOException {
		//A proposito: un GET pondria la clave en la URL, que es lo que este servicio evita.
		response.setContentType("application/json; charset=UTF-8");
		response.setStatus(HttpServletResponse.SC_METHOD_NOT_ALLOWED);
		response.getWriter().write(error("Use POST: la clave no puede viajar en la URL"));
	}

	protected void doPost(final HttpServletRequest request, final HttpServletResponse response)
			throws ServletException, IOException {
		final Logger logger = Logger.getLogger("log_file");
		request.setCharacterEncoding("UTF-8");
		response.setContentType("application/json; charset=UTF-8");
		final PrintWriter out = response.getWriter();

		final String ip = TokenApp.ipOrigen(request);
		final String freno = "applogin:" + ip;
		if (LimitadorIntentos.bloqueado(freno)) {
			response.setStatus(429);
			out.write(error("Demasiados intentos fallidos. Espere "
					+ LimitadorIntentos.minutosRestantes(freno) + " minutos."));
			return;
		}

		final JSONObject cuerpo = leerCuerpo(request);
		final String aplicacion = normalizarAplicacion(valor(request, cuerpo, "aplicacion"));
		final String clave = valor(request, cuerpo, "clave");
		int idTienda = 0;
		try {
			idTienda = Integer.parseInt(valor(request, cuerpo, "idtienda").trim());
		} catch (final Exception e) {
			idTienda = 0;
		}

		if (aplicacion == null) {
			response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
			out.write(error("aplicacion debe ser DOMICILIARIOS"));
			return;
		}
		if (clave == null || !clave.matches(CLAVE_VALIDA)) {
			//No se gasta ni una consulta: tampoco se le dice al que llama por que fallo.
			LimitadorIntentos.registrarFallo(freno);
			response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
			out.write(error("Usuario o clave incorrectos"));
			return;
		}

		AppToken quien = AppTokenDAO.resolverEmpleadoPorClave(clave);
		if (quien == null) {
			quien = preguntarleALaTienda(idTienda, clave);
		}
		if (quien == null) {
			LimitadorIntentos.registrarFallo(freno);
			//Nunca se escribe la clave en el log, ni siquiera cuando falla.
			logger.info("APPLOGIN|rechazado|" + aplicacion + "|tienda=" + idTienda + "|ip=" + ip);
			response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
			out.write(error("Usuario o clave incorrectos"));
			return;
		}

		int horas = ParametrosDAO.retornarValorNumerico("APPTOKENHORAS");
		if (horas <= 0 || horas > 168) {
			horas = HORAS_POR_DEFECTO;
		}

		final String token = TokenApp.generar();
		final int idToken = AppTokenDAO.insertar(aplicacion, TokenApp.huella(token), quien.getIdEmpleado(),
				idTienda, quien.getNombre(), quien.isAdministrador(), horas, ip, TokenApp.versionApp(request));
		if (idToken == 0) {
			//Si no se pudo guardar, el token no serviria para nada: mejor decirlo.
			response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
			out.write(error("No se pudo emitir el token. Intente de nuevo."));
			return;
		}

		logger.info("APPLOGIN|ok|" + aplicacion + "|idempleado=" + quien.getIdEmpleado() + "|tienda=" + idTienda
				+ "|horas=" + horas + "|ip=" + ip + "|version=" + TokenApp.versionApp(request));

		final JSONObject respuesta = new JSONObject();
		respuesta.put("resultado", "ok");
		respuesta.put("token", token);
		respuesta.put("horas", Integer.valueOf(horas));
		respuesta.put("vence", new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss")
				.format(new java.util.Date(System.currentTimeMillis() + horas * 3600000L)));
		respuesta.put("idempleado", Integer.valueOf(quien.getIdEmpleado()));
		respuesta.put("idtienda", Integer.valueOf(idTienda));
		respuesta.put("nombre", quien.getNombre() == null ? "" : quien.getNombre());
		respuesta.put("administrador", quien.isAdministrador() ? "S" : "N");
		out.write(respuesta.toJSONString());
	}

	/**
	 * Le pregunta a la tienda si esa clave existe, con el mismo servicio que la app ya
	 * usa hoy. Devuelve el nombre que contesto la tienda, o null si dijo que no o no
	 * contesto.
	 */
	private AppToken preguntarleALaTienda(final int idTienda, final String clave) {
		if (idTienda <= 0) {
			return (null);
		}
		try {
			final String cruda = new PedidoCtrl().consultarConteoPedidosDomiciliario(idTienda, clave);
			if (cruda == null || cruda.trim().length() == 0) {
				return (null);
			}
			final Object leido = new JSONParser().parse(cruda);
			if (!(leido instanceof JSONObject)) {
				return (null);
			}
			final JSONObject json = (JSONObject) leido;
			if (!"ok".equalsIgnoreCase(String.valueOf(json.get("resultado")))) {
				return (null);
			}
			final AppToken quien = new AppToken();
			quien.setIdEmpleado(0);
			final Object nombre = json.get("nombre");
			quien.setNombre(nombre == null ? "" : String.valueOf(nombre));
			quien.setAdministrador(false);
			return (quien);
		} catch (final Exception e) {
			return (null);
		}
	}

	/** Lee el cuerpo como JSON. Devuelve null si no es JSON (entonces se usa getParameter). */
	private JSONObject leerCuerpo(final HttpServletRequest request) {
		final String tipo = request.getContentType();
		if (tipo == null || tipo.toLowerCase().indexOf("json") < 0) {
			return (null);
		}
		try {
			final StringBuilder sb = new StringBuilder();
			final BufferedReader lector = request.getReader();
			String linea = lector.readLine();
			while (linea != null && sb.length() < 8192) {
				sb.append(linea);
				linea = lector.readLine();
			}
			final Object leido = new JSONParser().parse(sb.toString());
			return (leido instanceof JSONObject ? (JSONObject) leido : null);
		} catch (final Exception e) {
			return (null);
		}
	}

	/** El dato, venga del JSON del cuerpo o de un formulario. */
	private String valor(final HttpServletRequest request, final JSONObject cuerpo, final String nombre) {
		if (cuerpo != null) {
			final Object v = cuerpo.get(nombre);
			return (v == null ? "" : String.valueOf(v).trim());
		}
		final String v = request.getParameter(nombre);
		return (v == null ? "" : v.trim());
	}

	/**
	 * Solo se emiten tokens de la app de domiciliarios.
	 *
	 * La app de operaciones NO entra por aqui a proposito: ya se autentica con Firebase
	 * (FirebaseAuthHelper), que verifica el token criptograficamente y resuelve el
	 * empleado y sus roles. Si ademas se le permitiera entrar con una clave rapida de
	 * tienda, cualquiera con una clave de esas podria aprobar egresos: seria una puerta
	 * mas debil al lado de una fuerte, que es lo mismo que no tener la fuerte.
	 */
	private String normalizarAplicacion(final String texto) {
		if (texto == null) {
			return (null);
		}
		final String limpia = texto.trim().toUpperCase();
		if (AppToken.APP_DOMICILIARIOS.equals(limpia)) {
			return (limpia);
		}
		return (null);
	}

	private String error(final String mensaje) {
		final JSONObject json = new JSONObject();
		json.put("resultado", "error");
		json.put("mensaje", mensaje);
		return (json.toJSONString());
	}
}
