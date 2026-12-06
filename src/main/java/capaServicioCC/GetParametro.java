package capaServicioCC;

import java.io.IOException;
import java.io.PrintWriter;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

import capaControladorCC.ParametrosCtrl;
import capaModeloCC.Usuario;

/**
 * Devuelve el valor de un parametro de configuracion de la tabla parametros (base general).
 *
 * Ruta: /ProyectoPizzaAmericana/GetParametro   Metodos: GET, POST (doPost delega en doGet).
 * Tipo: Consulta.  Acceso: EXIGE SESION y solo sirve los parametros de la lista blanca.
 * Recibe (query/form): parametro (string).
 * Devuelve: application/json; claves: valornumerico, valortexto. 401 sin sesion, 403 si el
 * parametro no esta en la lista.
 * Lee: parametros.
 *
 * POR QUE SE CERRO (2026-12-06)
 *
 * Este servicio recibia CUALQUIER nombre de parametro, respondia con
 * Access-Control-Allow-Origin: * y no pedia sesion. Como en `parametros` viven tambien las
 * claves de correo, la llave de Google y las llaves de Wompi, era un lector universal de
 * secretos alcanzable desde cualquier origen.
 *
 * No era teorico. Comprobado contra produccion el 2026-12-06:
 *   GetParametro?parametro=WOMPIPRODUCCIONPRI  ->  HTTP 200, 41 caracteres
 * O sea que la llave PRIVADA de produccion de Wompi se entregaba por internet a quien la
 * pidiera. Con esa llave un tercero opera contra Wompi en nombre de Pizza Americana.
 *
 * Se habia detectado el 2026-09-12 y habia quedado sin arreglar.
 *
 * LAS DOS CERRADURAS
 *
 * 1. Exige sesion. Se verificaron TODAS las pantallas que lo llaman (cc, consultacargo,
 *    consultapedidos y sus variantes, consultapedidosmapa, pedidos, pedidosfinal,
 *    pedidos_clasico, solicitudfacturaelectronica): las trece validan con
 *    ValidarUsuarioAplicacion antes de pedir parametros, asi que ninguna se rompe. Ni el POS
 *    ni Servicios ni Inventario llaman a este servicio: se reviso.
 * 2. Lista blanca. Aunque haya sesion, solo salen los parametros que alguna pantalla
 *    necesita de verdad. Un usuario con sesion tampoco tiene por que poder leer la clave del
 *    correo. Y como el SQL de abajo se arma concatenando -es inyectable-, la lista blanca
 *    tapa tambien eso: solo pasan nombres conocidos.
 *
 * LO QUE SIGUE PENDIENTE
 *
 * WOMPIPRODUCCIONPRI y WOMPISANDBOXPRI siguen en la lista porque trece pantallas se bajan la
 * llave privada al navegador y le pegan a Wompi DESDE el javascript. Eso hay que moverlo al
 * servidor -ya existe PedidoCtrl.recrearLinkPagoWompi y verificarEnvioLinkPagos, que lo hacen
 * bien- y ahi si sacarlas de aqui. Mientras tanto la llave ya no sale a internet, pero sigue
 * llegando al navegador de quien tenga sesion.
 * Y la llave privada HAY QUE ROTARLA en el tablero de Wompi: ya circulo por fuera.
 *
 * Estado de esta descripcion: escrita junto con el cierre el 2026-12-06.
 */
@WebServlet("/GetParametro")
public class GetParametro extends HttpServlet {
	private static final long serialVersionUID = 1L;

	/**
	 * Lo unico que este servicio puede entregar. Sale de buscar en TODO el webapp que pide
	 * cada pantalla, no de suponer. Si manana una pantalla necesita otro parametro, se agrega
	 * aqui a proposito: ese es el punto.
	 *
	 * NO agregar aqui claves de correo, tokens ni nada que no tenga que estar en un navegador.
	 */
	private static final Set<String> PERMITIDOS = Collections.unmodifiableSet(new HashSet<String>(Arrays.asList(
			// Wompi: ambiente y endpoints (no son secretos)
			"WOMPIAMBIENTE", "WOMPIENDPOINTC", "WOMPIENDPOINTP",
			// Wompi: llaves. Las publicas no son secretas; las privadas estan aqui solo
			// mientras las pantallas crean el link desde el navegador. Ver la nota de arriba.
			"WOMPIPRODUCCIONPUB", "WOMPISANDBOXPUB",
			"WOMPIPRODUCCIONPRI", "WOMPISANDBOXPRI",
			// Mapa de pedidos
			"CLAVEAPIGOOGLE", "UBICAMAPA",
			// Toma de pedidos
			"MONTOFACTURA", "PILOTODOMICILIOTERCERIZADO")));

	public GetParametro() {
		super();
	}

	protected void doGet(final HttpServletRequest request, final HttpServletResponse response)
			throws ServletException, IOException {
		response.setContentType("application/json;charset=UTF-8");
		//Ya NO se manda Access-Control-Allow-Origin: *. Lo pedian las propias pantallas del
		//central, que son del mismo origen y no lo necesitan; con el abierto, cualquier sitio
		//web podia leer la respuesta desde el navegador de un empleado con sesion abierta.

		final PrintWriter out = response.getWriter();
		final String parametro = request.getParameter("parametro") == null ? ""
				: request.getParameter("parametro").trim();

		final HttpSession sesion = request.getSession(false);
		final Usuario usuario = (sesion != null) ? (Usuario) sesion.getAttribute("usuario") : null;
		if (usuario == null) {
			//Se anota para poder ver si alguien lo esta sondeando, y con que nombre.
			System.out.println("GetParametro RECHAZADO sin sesion: parametro='" + parametro
					+ "' desde " + request.getRemoteAddr());
			response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
			out.write("{\"error\":\"Se requiere sesion\"}");
			out.flush();
			return;
		}

		if (!PERMITIDOS.contains(parametro.toUpperCase())) {
			//Que un usuario CON sesion pida algo fuera de la lista es lo que hay que mirar:
			//o falta agregar un parametro legitimo, o alguien esta buscando secretos.
			System.out.println("GetParametro RECHAZADO fuera de lista: parametro='" + parametro
					+ "' usuario='" + usuario.getNombreUsuario() + "' desde " + request.getRemoteAddr());
			response.setStatus(HttpServletResponse.SC_FORBIDDEN);
			out.write("{\"error\":\"Parametro no permitido\"}");
			out.flush();
			return;
		}

		try {
			final ParametrosCtrl parCtrl = new ParametrosCtrl();
			out.write(parCtrl.obtenerParametro(parametro));
		} catch (final Exception e) {
			System.out.println("Error-GetParametro: " + e.getMessage());
			response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
			out.write("{\"error\":\"No se pudo consultar el parametro\"}");
		}
		out.flush();
	}

	protected void doPost(final HttpServletRequest request, final HttpServletResponse response)
			throws ServletException, IOException {
		doGet(request, response);
	}
}
