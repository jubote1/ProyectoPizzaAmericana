package capaServicioCC.voz;

import java.io.IOException;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import org.apache.http.HttpResponse;
import org.apache.http.client.HttpClient;
import org.apache.http.client.config.RequestConfig;
import org.apache.http.client.methods.HttpGet;
import org.apache.http.util.EntityUtils;
import org.json.simple.JSONArray;
import org.json.simple.JSONObject;
import org.json.simple.parser.JSONParser;

import capaDAOCC.VozEstadoPedidoDAO;

/**
 * En que va mi pedido. Primer servicio de la familia /api/voz/v1 (ver 08 CONVENCION DE SERVICIOS
 * PARA LA IA, en MANUALES PIZZA AMERICANA\AGENTES IA CONTACT CENTER).
 *
 *   GET /ProyectoPizzaAmericana/api/voz/v1/estado-pedido?telefono=3001234567
 *
 * DEVUELVE DATOS, NO FRASES
 *
 * Es la diferencia con el mensaje del bot de WhatsApp, que entrega un parrafo ya redactado
 * ("Estimado Cliente! ..."). Para voz eso esta mal por dos razones: el modelo leyendo una frase
 * armada suena a maquina, y con un parrafo no se puede medir nada. Aqui cada cosa va en su campo
 * y el agente lo dice con sus palabras.
 *
 * TRES ARREGLOS FRENTE A LA LOGICA VIEJA
 *
 * 1. Un solo criterio de busqueda (ver VozEstadoPedidoDAO): la del bot contaba con un criterio y
 *    buscaba con otro, asi que a un pedido recien tomado le respondia "no hay ningun pedido".
 * 2. Si hay varios pedidos hoy los devuelve TODOS, en vez de rendirse.
 * 3. Tiempo limite corto contra la tienda. El camino viejo espera hasta 30 segundos; en una
 *    llamada telefonica eso es una eternidad y el adaptador corta a los 6.
 *
 * SOLO LEE. No crea, no cambia estados, no toca al cliente. Por eso NO se usa
 * `ConsultarEstadoPedidoTracking`, que avanza el estado del pedido al consultarlo.
 */
@WebServlet({ "/api/voz/v1/estado-pedido" })
public class VozEstadoPedido extends HttpServlet {

	private static final long serialVersionUID = 1L;

	/** Lo que el adaptador espera como maximo. Mejor responder "no se pudo" que hacer esperar. */
	private static final int CONECTAR_MS = 2000;
	private static final int RESPUESTA_MS = 4000;

	@Override
	protected void doGet(final HttpServletRequest request, final HttpServletResponse response)
			throws ServletException, IOException {
		response.setContentType("application/json; charset=UTF-8");
		response.setCharacterEncoding("UTF-8");
		final PrintWriter out = response.getWriter();

		final String crudo = request.getParameter("telefono");
		final String telefono = normalizarTelefono(crudo);

		utilidadesCC.RegistroUsoServicio.anotar("voz/estado-pedido", request,
				utilidadesCC.RegistroUsoServicio.detalleTelefono(crudo));

		if (telefono.length() != 10) {
			out.write(sobre(false, telefono, "El telefono debe tener 10 digitos.", null).toJSONString());
			return;
		}

		final ArrayList<VozEstadoPedidoDAO.PedidoDeHoy> pedidos = VozEstadoPedidoDAO.pedidosDeHoy(telefono);
		final JSONArray lista = new JSONArray();
		for (final VozEstadoPedidoDAO.PedidoDeHoy p : pedidos) {
			lista.add(describir(p));
		}
		final JSONObject respuesta = sobre(true, telefono, null, lista);
		out.write(respuesta.toJSONString());
	}

	@Override
	protected void doPost(final HttpServletRequest request, final HttpServletResponse response)
			throws ServletException, IOException {
		doGet(request, response);
	}

	// ------------------------------------------------------------------

	/**
	 * La envoltura fija de la familia /api/voz/v1: el adaptador siempre sabe que leer, haya ido
	 * bien o mal.
	 */
	private static JSONObject sobre(final boolean ok, final String telefono, final String mensaje,
			final JSONArray pedidos) {
		final JSONObject sobre = new JSONObject();
		sobre.put("servicio", "estado-pedido");
		sobre.put("version", "v1");
		sobre.put("ok", Boolean.valueOf(ok));
		sobre.put("telefono", telefono);
		if (mensaje != null) {
			sobre.put("mensaje", mensaje);
		}
		sobre.put("cantidad", Integer.valueOf((pedidos == null) ? 0 : pedidos.size()));
		sobre.put("pedidos", (pedidos == null) ? new JSONArray() : pedidos);
		return (sobre);
	}

	@SuppressWarnings("unchecked")
	private static JSONObject describir(final VozEstadoPedidoDAO.PedidoDeHoy p) {
		final JSONObject j = new JSONObject();
		j.put("numero", Integer.valueOf(p.idPedido));
		j.put("numero_en_tienda", Integer.valueOf(p.numeroEnTienda));
		j.put("tienda", p.tienda);
		j.put("cliente", p.nombreCliente);
		j.put("direccion", p.direccion);
		j.put("hora_ingreso", p.horaIngreso);
		j.put("minutos_prometidos", Integer.valueOf((int) Math.round(p.minutosPrometidos)));
		j.put("pago_virtual", Boolean.valueOf(p.esPagoVirtual()));
		if (p.esPagoVirtual()) {
			// Un pedido de pago virtual no entra a elaborarse hasta que llega la notificacion del
			// pago. Es la causa mas comun de "¿por que no ha llegado?" y el agente tiene que
			// poder decirlo.
			j.put("pagado", Boolean.valueOf(p.estaPagado()));
			j.put("hora_pago", p.horaPagoVirtual);
		}
		j.put("estado_central", p.estadoCentral);
		j.put("despachado_a_tienda", Boolean.valueOf(p.numeroEnTienda > 0));

		// El estado de verdad lo sabe la tienda. El central solo sabe si lo despacho.
		String estado = "";
		String desde = "";
		String origenEstado = "central";
		if (p.numeroEnTienda > 0 && p.urlTienda.length() > 0) {
			final JSONObject enTienda = preguntarALaTienda(p);
			if (enTienda != null) {
				estado = texto(enTienda.get("estadopedido"));
				desde = texto(enTienda.get("fechadesde"));
				origenEstado = "tienda";
			} else {
				origenEstado = "tienda-no-responde";
			}
		}
		j.put("estado", (estado.length() > 0) ? estado : p.estadoCentral);
		j.put("estado_desde", desde);
		j.put("origen_estado", origenEstado);
		j.put("etapa", etapa(estado, p));
		return (j);
	}

	/**
	 * Una palabra estable para que el agente no dependa del texto exacto de la tienda, que puede
	 * cambiar. El texto original va aparte, en `estado`.
	 */
	private static String etapa(final String estadoTienda, final VozEstadoPedidoDAO.PedidoDeHoy p) {
		final String e = (estadoTienda == null) ? "" : estadoTienda.toLowerCase();
		if (e.contains("entregado")) {
			return ("entregado");
		}
		if (e.contains("en ruta")) {
			return ("en_ruta");
		}
		if (e.contains("en espera")) {
			return ("listo_esperando_domiciliario");
		}
		if (e.contains("elaboraci")) {
			return ("en_preparacion");
		}
		if (p.idEstadoCentral == 4) {
			return ("cancelado");
		}
		// Programado: el cliente lo dejo para mas tarde. Sin esto caeria en "tomado" y el agente
		// le diria que esta en proceso cuando todavia no ha entrado a la tienda.
		if (p.idEstadoCentral == 5) {
			return ("programado");
		}
		if (p.esPagoVirtual() && !p.estaPagado()) {
			return ("esperando_pago");
		}
		if (p.numeroEnTienda > 0) {
			return ("en_tienda");
		}
		return ("tomado");
	}

	/** Pregunta a la tienda, con tiempo limite corto. Si no contesta, devuelve null y sigue. */
	private static JSONObject preguntarALaTienda(final VozEstadoPedidoDAO.PedidoDeHoy p) {
		try {
			final HttpClient cliente = utilidadesCC.ClientesHttp.apache();
			final HttpGet peticion = new HttpGet(p.urlTienda + "ConsultarEstadoPedido?idpedidotienda="
					+ p.numeroEnTienda);
			// El cliente es compartido: los tiempos cortos se ponen en la PETICION, nunca
			// creando un cliente nuevo.
			peticion.setConfig(RequestConfig.custom()
					.setConnectTimeout(CONECTAR_MS)
					.setConnectionRequestTimeout(CONECTAR_MS)
					.setSocketTimeout(RESPUESTA_MS)
					.build());
			final HttpResponse respuesta = cliente.execute(peticion);
			String cuerpo = "";
			try {
				if (respuesta.getEntity() != null) {
					cuerpo = EntityUtils.toString(respuesta.getEntity(), StandardCharsets.UTF_8);
				}
			} finally {
				EntityUtils.consumeQuietly(respuesta.getEntity());
			}
			if (cuerpo.trim().length() == 0) {
				return (null);
			}
			return ((JSONObject) new JSONParser().parse(cuerpo));
		} catch (final Exception e) {
			System.out.println("VozEstadoPedido: la tienda " + p.tienda + " no respondio. " + e);
			return (null);
		}
	}

	/**
	 * El numero llega de la central como `0099` + `57` + 10 digitos. Se queda con los ultimos 10,
	 * que es lo que hay en la base.
	 */
	private static String normalizarTelefono(final String crudo) {
		if (crudo == null) {
			return ("");
		}
		final StringBuilder digitos = new StringBuilder();
		for (int i = 0; i < crudo.length(); i++) {
			final char c = crudo.charAt(i);
			if (Character.isDigit(c)) {
				digitos.append(c);
			}
		}
		final String soloDigitos = digitos.toString();
		if (soloDigitos.length() <= 10) {
			return (soloDigitos);
		}
		return (soloDigitos.substring(soloDigitos.length() - 10));
	}

	private static String texto(final Object valor) {
		return ((valor == null) ? "" : valor.toString().trim());
	}
}
