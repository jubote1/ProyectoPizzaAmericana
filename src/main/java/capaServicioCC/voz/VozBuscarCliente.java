package capaServicioCC.voz;

import java.io.IOException;
import java.io.PrintWriter;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import org.json.simple.JSONArray;
import org.json.simple.JSONObject;

import capaDAOCC.VozClienteDAO;

/**
 * Quien esta llamando. Segundo servicio de la familia /api/voz/v1 (ver 08 CONVENCION DE SERVICIOS
 * PARA LA IA, en MANUALES PIZZA AMERICANA\AGENTES IA CONTACT CENTER).
 *
 *   GET /ProyectoPizzaAmericana/api/voz/v1/buscar-cliente?telefono=3001234567
 *
 * Es el primer paso de la llamada: la central entrega el numero antes de que el cliente diga nada,
 * asi que el agente puede saludar por el nombre y proponer la direccion de siempre.
 *
 * QUE AGREGA FRENTE A GetClienteIA
 *
 * GetClienteIA sigue vivo y no se toca. Las diferencias estan explicadas en VozClienteDAO; en
 * resumen: busca tambien en telefono_celular, no deja por fuera al cliente de hace mas de un ano
 * (que es el que hoy se duplica), devuelve 3 registros en vez de 2 y dice cuantos habia.
 *
 * DOS CAMPOS QUE EL AGENTE NECESITA Y NO SON OBVIOS
 *
 * - `autoriza_datos`: la Ley 1581 pide autorizacion para tratar los datos de la persona. El 9% de
 *   los clientes la tiene en N. El agente tiene que saberlo ANTES de ponerse a leerle datos.
 * - `varios_registros`: cuando el numero trae mas de uno, el agente PREGUNTA a cual direccion se
 *   manda. No escoge. Con un numero comodin (por ejemplo el de los pedidos de Rappi, que tiene 340
 *   registros) esta es la unica defensa.
 *
 * SOLO LEE. No crea el cliente ni lo modifica.
 *
 * SIN AUTENTICACION, igual que el resto de la familia en la fase 1: solo lee y vive dentro de la
 * red. Antes de la fase 2 va el JWT que ya existe en capaSeguridad. Mientras tanto cada llamada
 * queda anotada en log_uso_servicio, con la FORMA del telefono y nunca el telefono.
 */
@WebServlet({ "/api/voz/v1/buscar-cliente" })
public class VozBuscarCliente extends HttpServlet {

	private static final long serialVersionUID = 1L;

	@Override
	protected void doGet(final HttpServletRequest request, final HttpServletResponse response)
			throws ServletException, IOException {

		response.setContentType("application/json; charset=UTF-8");
		response.setCharacterEncoding("UTF-8");
		final PrintWriter out = response.getWriter();

		final String crudo = VozTelefono.extraerTelefono(request);
		final String telefono = VozTelefono.normalizar(crudo);

		utilidadesCC.RegistroUsoServicio.anotar("voz/buscar-cliente", request,
				utilidadesCC.RegistroUsoServicio.detalleTelefono(crudo));

		if (!VozTelefono.esValido(telefono)) {
			out.write(sobre(false, telefono, "El telefono debe tener 10 digitos.", null, 0).toJSONString());
			return;
		}

		final VozClienteDAO.Hallazgo hallazgo = VozClienteDAO.buscarPorTelefono(telefono);

		final JSONArray lista = new JSONArray();
		for (final VozClienteDAO.ClienteDeVoz c : hallazgo.clientes) {
			lista.add(describir(c));
		}

		out.write(sobre(true, telefono, null, lista, hallazgo.totalRegistros).toJSONString());
	}

	@Override
	protected void doPost(final HttpServletRequest request, final HttpServletResponse response)
			throws ServletException, IOException {
		doGet(request, response);
	}

	// ------------------------------------------------------------------

	/** La envoltura fija de la familia: el adaptador siempre sabe que leer, haya ido bien o mal. */
	@SuppressWarnings("unchecked")
	private static JSONObject sobre(final boolean ok, final String telefono, final String mensaje,
			final JSONArray clientes, final int totalRegistros) {

		final int devueltos = (clientes == null) ? 0 : clientes.size();

		final JSONObject sobre = new JSONObject();
		sobre.put("servicio", "buscar-cliente");
		sobre.put("version", "v1");
		sobre.put("ok", Boolean.valueOf(ok));
		sobre.put("telefono", telefono);
		if (mensaje != null) {
			sobre.put("mensaje", mensaje);
		}
		// `conocido` es la palabra estable: el agente no tiene que interpretar una lista vacia.
		sobre.put("conocido", Boolean.valueOf(devueltos > 0));
		sobre.put("cantidad", Integer.valueOf(devueltos));
		sobre.put("registros_encontrados", Integer.valueOf(totalRegistros));
		// Si trae mas de uno, el agente PREGUNTA. No escoge por su cuenta.
		sobre.put("varios_registros", Boolean.valueOf(totalRegistros > 1));
		sobre.put("clientes", (clientes == null) ? new JSONArray() : clientes);
		return (sobre);
	}

	@SuppressWarnings("unchecked")
	private static JSONObject describir(final VozClienteDAO.ClienteDeVoz c) {

		final JSONObject j = new JSONObject();
		j.put("idcliente", Integer.valueOf(c.idCliente));
		j.put("nombre", c.nombre);
		j.put("apellido", c.apellido);
		j.put("nombre_completo", (c.nombre + " " + c.apellido).trim());
		j.put("direccion", c.direccion);
		j.put("nomenclatura", c.nomenclatura);
		j.put("barrio", c.barrio);
		j.put("municipio", c.municipio);
		// Lo que el cliente le dijo alguna vez al cajero: "porton verde", "al lado de la tienda".
		// Para voz vale oro: evita una pregunta y una llamada del domiciliario.
		j.put("referencia", c.referencia);
		j.put("telefono", c.telefono);
		j.put("telefono_celular", c.telefonoCelular);
		j.put("email", c.email);
		j.put("autoriza_datos", Boolean.valueOf(c.autorizaDatos));
		j.put("fecha_nacimiento", c.fechaNacimiento);
		j.put("idtienda", Integer.valueOf(c.idTienda));
		// El resto del sistema espera la tienda por NOMBRE (ver ValidacionCobertura), asi que van
		// los dos y el adaptador no tiene que traducir.
		j.put("tienda", c.tienda);
		j.put("latitud", Double.valueOf(c.latitud));
		j.put("longitud", Double.valueOf(c.longitud));
		j.put("distancia_tienda", Double.valueOf(c.distanciaTienda));
		// Vacio = no pidio en el ultimo ano. No es que no exista: es un cliente viejo, y es el que
		// hoy se duplica porque GetClienteIA lo deja por fuera.
		j.put("ultimo_pedido", c.ultimoPedido);
		j.put("pedidos_ultimo_ano", Integer.valueOf(c.pedidosUltimoAno));
		// Direccion ya ubicada: si es true, el agente puede confirmarla sin volver a geocodificar,
		// que es lo que de verdad cuesta segundos en una llamada.
		j.put("tiene_ubicacion",
				Boolean.valueOf(Math.abs(c.latitud) > 0.001 && Math.abs(c.longitud) > 0.001));
		return (j);
	}
}
