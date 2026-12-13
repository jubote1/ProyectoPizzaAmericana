package capaControladorCC;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import org.apache.http.HttpResponse;
import org.apache.http.client.config.RequestConfig;
import org.apache.http.client.methods.HttpPost;
import org.apache.http.entity.StringEntity;
import org.apache.http.util.EntityUtils;
import org.apache.log4j.Logger;
import org.json.simple.JSONArray;
import org.json.simple.JSONObject;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

import capaDAOCC.ParametrosDAO;
import capaDAOCC.PedidoDAO;
import capaDAOCC.RappiCargoSemaforoDAO;
import capaDAOCC.TercerizadoDomicilioEventoDAO;
import capaModeloCC.Notificaciones;
import capaModeloCC.RappiCargoOrden;
import capaServicioCC.NotificacionSocket;

/**
 * Semaforo de Rappi Cargo: antes de crear la orden dice si es buen momento.
 *
 * Junta dos cosas:
 *
 *  1. Lo que responde Cargo en POST v3/order-validate, que revisa cobertura y
 *     disponibilidad de repartidores SIN crear la orden, y devuelve el tiempo
 *     estimado. Si esta saturado responde IMMEDIATE_DELIVERY_SATURATION_VALIDATION.
 *  2. Lo que le esta pasando a la tienda: cuanto se demoro el repartidor de la
 *     orden anterior y si hay ordenes esperando. Medido en nov-dic 2026, esto
 *     avisa mejor que el tiempo que promete Cargo: cuando la anterior llego en
 *     15 min o menos, 21% tardo mas de 30; cuando tardo mas de 25 o no llego
 *     nadie, 49%.
 *
 * NUNCA impide crear la orden: informa, y la persona decide. Si algo falla
 * (Cargo no responde, falta la migracion) el boton se comporta como antes.
 *
 * LA PROPINA
 *
 * Cuando el semaforo no esta en verde se puede ofrecer propina al repartidor.
 * Va en partner_tip: la paga Pizza Americana, no el cliente. Cargo NO le pone
 * tope (se probo: valida hasta 99 millones), asi que el tope es de este
 * servidor: RP_CARGO_PROPINA_MAX (0 la desactiva).
 */
public final class SemaforoRappiCargoCtrl {

	public static final String VERDE = "VERDE";
	public static final String AMARILLO = "AMARILLO";
	public static final String ROJO = "ROJO";
	/** No se pudo consultar a Cargo ni hay historial que diga nada. */
	public static final String GRIS = "GRIS";

	private static final String SATURADO = "IMMEDIATE_DELIVERY_SATURATION_VALIDATION";

	/** La pantalla espera esta respuesta antes de crear: no puede colgarse. */
	private static final int MILIS_CONEXION = 4000;
	private static final int MILIS_RESPUESTA = 8000;

	private SemaforoRappiCargoCtrl() {
	}

	/** Lo que respondio Cargo en la validacion. */
	static class Validacion {
		boolean consultado = false;
		boolean saturado = false;
		/** Cargo dijo que no la recibe por otra razon (cobertura, datos). */
		String rechazo = "";
		int eta = 0;
		int etaMin = 0;
		int etaMax = 0;
		int precio = 0;
		boolean recargoLluvia = false;
		int recargoDemanda = 0;
	}

	public static boolean activo() {
		return (ParametrosDAO.retornarValorNumerico("RP_CARGO_SEMAFORO") == 1);
	}

	public static int propinaMaxima() {
		return (Math.max(0, ParametrosDAO.retornarValorNumerico("RP_CARGO_PROPINA_MAX")));
	}

	static int parametro(final String nombre, final int porDefecto) {
		final int valor = ParametrosDAO.retornarValorNumerico(nombre);
		return (valor > 0 ? valor : porDefecto);
	}

	/** "" si la propina se puede mandar; si no, la frase para quien esta creando la orden. */
	public static String problemaDePropina(final int propina, final int totalPedido, final String usuario) {
		if (propina == 0) {
			return ("");
		}
		if (propina < 0) {
			return ("La propina no puede ser negativa.");
		}
		final int maximo = propinaMaxima();
		if (maximo == 0) {
			return ("La propina de Rappi Cargo est\u00e1 desactivada.");
		}
		if (propina > maximo) {
			return ("La propina m\u00e1xima permitida es $" + maximo + ".");
		}
		if (propina > totalPedido) {
			return ("La propina no puede ser mayor que el valor del pedido.");
		}
		if (usuario == null || usuario.trim().length() == 0) {
			return ("Para enviar propina vuelva a iniciar sesi\u00f3n: queda registrado quien la puso.");
		}
		return ("");
	}

	/** El semaforo de un pedido. Devuelve un objeto JSON. */
	@SuppressWarnings("unchecked")
	public static String consultar(final int idPedido, final int idTienda, final int numPosHeader,
			final double latitud, final double longitud, final String direccion, final String usuario) {
		final JSONObject r = new JSONObject();
		if (!activo()) {
			r.put("activo", Boolean.FALSE);
			return (r.toJSONString());
		}
		r.put("activo", Boolean.TRUE);

		final RappiCargoOrden orden = TercerizadoDomicilioEventoDAO.ConsultarPedidoRappiCargo(idPedido, idTienda,
				numPosHeader);
		if (orden == null) {
			//Que la creacion diga por que: aqui no se inventa un motivo.
			r.put("nivel", GRIS);
			r.put("preguntar", Boolean.FALSE);
			return (r.toJSONString());
		}
		if (direccion != null && direccion.trim().length() > 0) {
			orden.setAddress(direccion.trim());
		}
		if (latitud != 0 && longitud != 0) {
			orden.setLat(latitud);
			orden.setLng(longitud);
		}
		final int tienda = entero(orden.getExternalPickingPointId());

		final Validacion v = validarEnCargo(orden);
		final Integer anterior = RappiCargoSemaforoDAO.ultimaEspera(tienda);
		final int minutosAlerta = parametro("RP_CARGO_MIN_ALERTA", 15);
		final int esperando = RappiCargoSemaforoDAO.sinRepartidor(tienda, minutosAlerta).size();

		final List<String> motivos = new ArrayList<String>();
		final String nivel = evaluar(v, anterior, esperando, minutosAlerta, parametro("RP_CARGO_ETA_ALERTA", 75),
				motivos);

		final int maximo = propinaMaxima();
		final boolean siempre = ParametrosDAO.retornarValorNumerico("RP_CARGO_PROPINA_SIEMPRE") == 1;
		final boolean alerta = AMARILLO.equals(nivel) || ROJO.equals(nivel) || v.rechazo.length() > 0;

		r.put("nivel", nivel);
		r.put("saturado", Boolean.valueOf(v.saturado));
		r.put("rechazo", v.rechazo);
		r.put("eta", Integer.valueOf(v.eta));
		r.put("etaMin", Integer.valueOf(v.etaMin));
		r.put("etaMax", Integer.valueOf(v.etaMax));
		r.put("precio", Integer.valueOf(v.precio));
		final JSONArray lista = new JSONArray();
		lista.addAll(motivos);
		r.put("motivos", lista);
		r.put("propinaMaxima", Integer.valueOf(maximo));
		r.put("preguntar", Boolean.valueOf(alerta || (siempre && maximo > 0)));

		RappiCargoSemaforoDAO.registrar("CONSULTA", entero(orden.getOrderId()), tienda, usuario, nivel, v.eta,
				String.join(" | ", motivos), 0, 0);
		return (r.toJSONString());
	}

	/**
	 * El color y el porque. Sin base ni red, para poder probarlo.
	 *
	 * @param anterior minutos que tardo en llegar el repartidor de la orden anterior; null si no hay
	 */
	static String evaluar(final Validacion v, final Integer anterior, final int esperando, final int minutosAlerta,
			final int etaAlerta, final List<String> motivos) {
		boolean rojo = false;
		boolean amarillo = false;
		if (v.saturado) {
			rojo = true;
			motivos.add("Rappi Cargo dice que la zona est\u00e1 saturada: puede que no reciba la orden ahora.");
		}
		if (v.rechazo.length() > 0) {
			rojo = true;
			motivos.add("Rappi Cargo no la recibir\u00eda: " + v.rechazo);
		}
		if (anterior != null) {
			final int min = anterior.intValue();
			if (min >= RappiCargoSemaforoDAO.NADIE_LLEGO) {
				rojo = true;
				motivos.add("A la orden anterior de esta tienda no le lleg\u00f3 repartidor.");
			} else if (min > 25) {
				rojo = true;
				motivos.add("El repartidor de la orden anterior de esta tienda tard\u00f3 " + min + " minutos en llegar.");
			} else if (min > 15) {
				amarillo = true;
				motivos.add("El repartidor de la orden anterior de esta tienda tard\u00f3 " + min + " minutos en llegar.");
			}
		}
		if (esperando > 0) {
			rojo = true;
			motivos.add("Hay " + esperando + (esperando == 1 ? " orden" : " \u00f3rdenes")
					+ " de esta tienda con m\u00e1s de " + minutosAlerta + " minutos sin repartidor.");
		}
		if (v.eta >= etaAlerta) {
			amarillo = true;
			motivos.add("Rappi Cargo estima " + v.eta + " minutos para entregar.");
		}
		if (v.recargoDemanda > 0) {
			amarillo = true;
			motivos.add("Rappi Cargo est\u00e1 cobrando recargo por alta demanda.");
		}
		if (v.recargoLluvia) {
			amarillo = true;
			motivos.add("Rappi Cargo marca lluvia en la zona.");
		}
		if (rojo) {
			return (ROJO);
		}
		if (amarillo) {
			return (AMARILLO);
		}
		return (v.consultado ? VERDE : GRIS);
	}

	/** POST v3/order-validate. No crea nada en Cargo. */
	static Validacion validarEnCargo(final RappiCargoOrden orden) {
		final Validacion v = new Validacion();
		try {
			if (!TercerizadoDomicilioCtrl.coordenadaValidaParaRappiCargo(orden.getLat(), orden.getLng())) {
				return (v);
			}
			final String url = ParametrosDAO.retornarValorAlfanumerico("RP_CARGO_URL_SERVICE");
			final String token = ParametrosDAO.retornarValorAlfanumerico("RP_CARGO_TOKEN");
			if (url == null || url.trim().length() == 0 || token == null || token.trim().length() == 0) {
				return (v);
			}
			final ObjectMapper mapper = new ObjectMapper();
			final ObjectNode cuerpo = TercerizadoDomicilioCtrl.construirCuerpo(orden, mapper);
			cuerpo.remove("order_id");
			cuerpo.remove("in_store_reference_id");

			//Con barra al final: sin ella Cargo responde 307.
			final HttpPost request = new HttpPost(
					url.trim() + (url.trim().endsWith("/") ? "" : "/") + "v3/order-validate/");
			request.setConfig(RequestConfig.custom().setConnectTimeout(MILIS_CONEXION)
					.setConnectionRequestTimeout(MILIS_CONEXION).setSocketTimeout(MILIS_RESPUESTA).build());
			request.setHeader("user-token", token);
			request.setHeader("Content-Type", "application/json");
			request.setEntity(new StringEntity(mapper.writeValueAsString(cuerpo), StandardCharsets.UTF_8));

			final HttpResponse response = utilidadesCC.ClientesHttp.apache().execute(request);
			final int status = response.getStatusLine().getStatusCode();
			String texto = "";
			try {
				if (response.getEntity() != null) {
					texto = EntityUtils.toString(response.getEntity(), StandardCharsets.UTF_8);
				}
			} finally {
				EntityUtils.consumeQuietly(response.getEntity());
			}
			leerValidacion(v, status, texto);
		} catch (final Exception e) {
			Logger.getLogger("log_file").error("SemaforoRappiCargo: no se pudo validar en Cargo, " + e.toString());
		}
		return (v);
	}

	/** Interpreta la respuesta de order-validate. Solo un 2xx o un 400 dicen algo. */
	static void leerValidacion(final Validacion v, final int status, final String texto) throws Exception {
		if (status != 400 && (status < 200 || status >= 300)) {
			Logger.getLogger("log_file").error("SemaforoRappiCargo: order-validate respondio HTTP " + status);
			return;
		}
		final JsonNode n = new ObjectMapper().readTree(texto);
		if (status == 400) {
			v.consultado = true;
			if (SATURADO.equals(n.path("code").asText())) {
				v.saturado = true;
			} else {
				v.rechazo = n.path("internationalized_message").asText(n.path("message").asText("HTTP 400"));
			}
			return;
		}
		v.consultado = true;
		v.eta = n.path("eta_for_immediate_delivery").asInt(0);
		v.etaMin = n.path("eta_interval_for_immediate_delivery").path("lower").asInt(0);
		v.etaMax = n.path("eta_interval_for_immediate_delivery").path("upper").asInt(0);
		v.precio = n.path("estimated_price").asInt(0);
		v.recargoLluvia = n.path("rain_charge").asBoolean(false);
		v.recargoDemanda = n.path("high_demand_charge").asInt(0);
		if (n.has("active") && !n.path("active").asBoolean(true)) {
			v.rechazo = "la entrega inmediata no est\u00e1 activa";
		}
	}

	/** Las ordenes sin repartidor, para el aviso de la pantalla de Cargo. */
	@SuppressWarnings("unchecked")
	public static String esperando(final int idTienda) {
		final JSONObject r = new JSONObject();
		final JSONArray lista = new JSONArray();
		final int minutos = parametro("RP_CARGO_MIN_ALERTA", 15);
		if (activo()) {
			for (final RappiCargoSemaforoDAO.Esperando o : RappiCargoSemaforoDAO.sinRepartidor(idTienda, minutos)) {
				final JSONObject j = new JSONObject();
				j.put("idpedido", Integer.valueOf(o.idPedido));
				j.put("numposheader", Integer.valueOf(o.numPosHeader));
				j.put("tienda", o.tienda);
				j.put("minutos", Integer.valueOf(o.minutos));
				lista.add(j);
			}
		}
		r.put("minutos", Integer.valueOf(minutos));
		r.put("ordenes", lista);
		return (r.toJSONString());
	}

	private static int entero(final String texto) {
		try {
			return (Integer.parseInt(texto.trim()));
		} catch (final Exception e) {
			return (0);
		}
	}

	/** Pasado este tiempo ya no es un aviso util: es un pedido viejo que se quedo sin cerrar. */
	private static final int MINUTOS_MAXIMOS_AVISO = 90;

	/**
	 * Avisa al equipo las ordenes que llevan demasiado sin repartidor: campanita
	 * del central y notificacion en el POS de la tienda. Una vez por pedido.
	 * La llama VigilanteCargo cada minuto.
	 */
	public static void avisarSinRepartidor() {
		if (!activo()) {
			return;
		}
		final int minutos = parametro("RP_CARGO_MIN_ALERTA", 15);
		for (final RappiCargoSemaforoDAO.Esperando o : RappiCargoSemaforoDAO.sinRepartidor(0, minutos)) {
			if (o.minutos > MINUTOS_MAXIMOS_AVISO
					|| !RappiCargoSemaforoDAO.reclamarAviso(o.idPedido, o.idTienda, o.minutos)) {
				continue;
			}
			enviarAviso(o);
		}
	}

	static String mensajeAviso(final RappiCargoSemaforoDAO.Esperando o) {
		final String pedido = o.numPosHeader > 0 ? o.numPosHeader + " (central " + o.idPedido + ")"
				: String.valueOf(o.idPedido);
		return ("Rappi Cargo SIN REPARTIDOR: el pedido " + pedido + " de " + o.tienda + " se pidi\u00f3 hace "
				+ o.minutos + " minutos y nadie lo ha tomado. Decida si espera o env\u00eda domiciliario propio.");
	}

	private static void enviarAviso(final RappiCargoSemaforoDAO.Esperando o) {
		try {
			final Notificaciones notificacion = new Notificaciones(mensajeAviso(o));
			//La columna origen es un enum; TERCERO es el que ya usan los avisos de Cargo.
			notificacion.setOrigen("TERCERO");
			notificacion.setIdpedido(o.idPedido);
			final int id = PedidoDAO.insertarNotificacion(notificacion);
			if (id > 0) {
				notificacion.setId(id);
				notificacion.setFechaHora(
						new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new java.util.Date()));
				NotificacionSocket.enviarATodos(notificacion);
			}
			//La tienda conoce el pedido por su numero, no por el del central.
			if (o.numPosHeader > 0) {
				notificacion.setIdpedido(o.numPosHeader);
				PedidoCtrl.registrarNotificacionATiendaAsync(o.idTienda, notificacion);
			}
		} catch (final Exception e) {
			Logger.getLogger("log_file").error("SemaforoRappiCargoCtrl.enviarAviso " + o.idPedido + ": " + e.toString());
		}
	}
}
