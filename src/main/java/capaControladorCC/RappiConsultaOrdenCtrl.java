package capaControladorCC;

import java.nio.charset.StandardCharsets;

import org.apache.http.HttpResponse;
import org.apache.http.client.HttpClient;
import org.apache.http.client.config.RequestConfig;
import org.apache.http.client.methods.HttpGet;
import org.apache.http.util.EntityUtils;

import capaDAOCC.IntegracionCRMDAO;
import capaModeloCC.EstadoOrdenPlataforma;
import capaModeloCC.IntegracionCRM;
import utilidadesCC.ClientesHttp;

/**
 * Le pregunta a Rappi como quedo un pedido de verdad.
 *
 * POR QUE EXISTE, igual que el de DiDi
 *
 * La tienda a veces tiene que avanzar a mano un pedido de plataforma, y hasta ahora no
 * quedaba dicho que habia pasado realmente. Con DiDi se encontro que la mayoria de esos
 * pedidos estaban CANCELADOS en la plataforma aunque la tienda los cerro como entregados.
 * Rappi se comporta igual: medido el 2026-11-29 en Manrique Piloto, los pedidos 212179 y
 * 212186 tienen 'cancel_by_user' en Rappi y en la tienda figuraban avanzados a mano.
 *
 * LA DIFERENCIA CON DIDI
 *
 * DiDi devuelve UN estado (600 entregado, 9xx cancelado). Rappi no: devuelve la LISTA DE
 * EVENTOS del pedido, y hay que leerla. El equivalente a "entregado" es que exista el evento
 * 'close_order'; el equivalente a "cancelado" es un evento que empiece por 'cancel'.
 *
 * Por eso aqui no se busca un codigo sino que se recorre la lista. Y por eso el estado que
 * se guarda es inventado por nosotros (600/900/400), para que el informe pueda tratar las dos
 * plataformas igual sin preguntarse cual es cual.
 *
 * EL TOKEN ES UNO SOLO
 *
 * A diferencia de DiDi, que tiene token por tienda, Rappi tiene un unico token global
 * (integracion_crm con crm='RAPPI', idtienda 0). ServicioRenovacionTokenRAPPI lo renueva.
 *
 * Es SOLO LECTURA: GET /orders/{id}/events. No cambia nada en la plataforma.
 */
public class RappiConsultaOrdenCtrl {

	/** Estados propios, para que el informe lea igual a Rappi y a DiDi. */
	public static final int ENTREGADO = 600;
	public static final int CANCELADO = 900;
	public static final int ABIERTO = 400;

	private static final String URL_EVENTOS =
			"https://services.rappi.com/api/v2/restaurants-integrations-public-api/orders/";

	/**
	 * Devuelve como quedo el pedido en Rappi. Nunca lanza excepcion: si no hay token, no hay
	 * red o Rappi responde error, devuelve consultaOk en false con el motivo. Un informe no
	 * se puede caer porque una consulta falle.
	 */
	public static EstadoOrdenPlataforma consultarEstadoOrden(final String idOrdenComercio) {
		return consultar(idOrdenComercio, null);
	}

	private static EstadoOrdenPlataforma consultar(final String idOrdenComercio,
			final java.util.ArrayList<String[]> avisos) {
		final EstadoOrdenPlataforma resultado = new EstadoOrdenPlataforma(idOrdenComercio);
		if (idOrdenComercio == null || idOrdenComercio.trim().isEmpty()) {
			resultado.setError("Sin numero de orden de Rappi");
			return resultado;
		}
		try {
			final IntegracionCRM intCRM = IntegracionCRMDAO.obtenerInformacionIntegracion("RAPPI");
			if (intCRM == null || intCRM.getAccessToken() == null || intCRM.getAccessToken().trim().isEmpty()) {
				resultado.setError("No hay token de Rappi");
				return resultado;
			}
			final RequestConfig config = RequestConfig.custom().setConnectTimeout(5000)
					.setConnectionRequestTimeout(3000).setSocketTimeout(10000).build();
			final HttpGet peticion = new HttpGet(URL_EVENTOS + idOrdenComercio.trim() + "/events");
			peticion.setConfig(config);
			peticion.addHeader("x-authorization", "bearer " + intCRM.getAccessToken().trim());
			final HttpClient cliente = ClientesHttp.apache();

			String cuerpo = "";
			final HttpResponse respuesta = cliente.execute(peticion);
			final int codigo = respuesta.getStatusLine().getStatusCode();
			try {
				if (respuesta.getEntity() != null) {
					cuerpo = EntityUtils.toString(respuesta.getEntity(), StandardCharsets.UTF_8);
				}
			} finally {
				EntityUtils.consumeQuietly(respuesta.getEntity());
			}
			if (codigo != 200) {
				resultado.setError("Rappi respondio HTTP " + codigo);
				return resultado;
			}

			interpretarEventos(cuerpo, resultado);
			if (avisos != null && resultado.isConsultaOk()) {
				juntarAvisos(cuerpo, avisos);
			}
		} catch (Exception exc) {
			resultado.setConsultaOk(false);
			resultado.setError(exc.toString());
		}
		return resultado;
	}


	/** {hora, texto, "S" si es cancelacion}, ordenados del mas viejo al mas nuevo. */
	private static void juntarAvisos(final String cuerpo, final java.util.ArrayList<String[]> avisos) throws Exception {
		for (final Object x : (org.json.simple.JSONArray) new org.json.simple.parser.JSONParser().parse(cuerpo)) {
			final org.json.simple.JSONObject ev = (org.json.simple.JSONObject) x;
			if (ev.get("event") == null) {
				continue;
			}
			final String nombre = ev.get("event").toString();
			final boolean cancelacion = nombre.startsWith("cancel");
			avisos.add(new String[] { ev.get("event_time") == null ? "" : ev.get("event_time").toString(),
					cancelacion ? describirCancelacionRappi(nombre) : describirEventoRappi(nombre),
					cancelacion ? "S" : "N" });
		}
		java.util.Collections.sort(avisos, new java.util.Comparator<String[]>() {
			public int compare(final String[] a, final String[] b) {
				return a[0].compareTo(b[0]);
			}
		});
	}

	/**
	 * Lee la lista de eventos que devuelve Rappi y decide como quedo el pedido.
	 *
	 * Esta separado de la llamada HTTP a proposito: asi se puede probar con una respuesta de
	 * verdad sin salir a internet ni necesitar el token, que es como se verifico.
	 *
	 * Se recorre TODA la lista y no solo el primero. Rappi la devuelve del mas nuevo al mas
	 * viejo, pero no conviene depender de ese orden: lo que importa es si en algun momento el
	 * pedido se cerro o se cancelo.
	 */
	static void interpretarEventos(final String cuerpo, final EstadoOrdenPlataforma resultado) throws Exception {
		final org.json.simple.JSONArray eventos = (org.json.simple.JSONArray) new org.json.simple.parser.JSONParser()
				.parse(cuerpo);
		if (eventos == null || eventos.isEmpty()) {
			resultado.setError("Rappi no reporta eventos de ese pedido");
			return;
		}
		boolean cerrado = false;
		boolean cancelado = false;
		String eventoCancelacion = "";
		String cuandoCerro = "";
		for (int i = 0; i < eventos.size(); i++) {
			final org.json.simple.JSONObject ev = (org.json.simple.JSONObject) eventos.get(i);
			final Object nombreObj = ev.get("event");
			if (nombreObj == null) {
				continue;
			}
			final String nombre = nombreObj.toString();
			final String hora = ev.get("event_time") == null ? "" : ev.get("event_time").toString();
			if ("close_order".equals(nombre)) {
				cerrado = true;
				cuandoCerro = hora;
			} else if (nombre.startsWith("cancel")) {
				cancelado = true;
				eventoCancelacion = nombre;
				if (cuandoCerro.isEmpty()) {
					cuandoCerro = hora;
				}
			}
		}

		resultado.setConsultaOk(true);
		resultado.setFechaCierreTexto(cuandoCerro);
		//La cancelacion manda sobre el cierre: si Rappi cancelo el pedido, eso es lo que hay
		//que reportar aunque tambien aparezca cerrado.
		if (cancelado) {
			resultado.setEstado(CANCELADO);
			resultado.setDescripcion(describirCancelacionRappi(eventoCancelacion));
		} else if (cerrado) {
			resultado.setEstado(ENTREGADO);
			resultado.setDescripcion("Terminado, entregado");
		} else {
			resultado.setEstado(ABIERTO);
			resultado.setDescripcion("Sigue abierto en Rappi (ultimo evento: "
					+ ((org.json.simple.JSONObject) eventos.get(0)).get("event") + ")");
		}
	}
	/** Traduce un evento de avance de Rappi; el que no se conozca sale con su nombre. */
	public static String describirEventoRappi(final String evento) {
		if (evento == null || evento.isEmpty()) {
			return "Aviso de Rappi";
		}
		if ("close_order".equals(evento)) {
			return "Rappi lo cerr\u00f3 como entregado";
		}
		if ("taken_visible_order".equals(evento)) {
			return "Un repartidor de Rappi tom\u00f3 el pedido";
		}
		if ("replace_storekeeper".equals(evento)) {
			return "Rappi cambi\u00f3 de repartidor";
		}
		if ("ready_for_pick_up".equals(evento)) {
			return "Marcado como listo para recoger";
		}
		return "Rappi: " + evento.replace('_', ' ');
	}

	/**
	 * Los avisos de la lista que devuelve Rappi, del mas viejo al mas nuevo, para mostrar el
	 * recorrido y no solo el resultado. Lista vacia si la consulta falla.
	 */
	public static java.util.ArrayList<String[]> eventosDeLaOrden(final String idOrdenComercio) {
		final java.util.ArrayList<String[]> lista = new java.util.ArrayList<String[]>();
		consultar(idOrdenComercio, lista);
		return lista;
	}

	/**
	 * Traduce el evento de cancelacion. Se deja el nombre crudo entre parentesis cuando no es
	 * uno de los conocidos, por lo mismo que con DiDi: el dato con el que se reclama es el
	 * nombre que manda la plataforma, no nuestra interpretacion.
	 */
	public static String describirCancelacionRappi(final String evento) {
		if (evento == null) {
			return "Cancelado en Rappi";
		}
		if (evento.contains("user") || evento.contains("client")) {
			return "Cancelado por el cliente";
		}
		if (evento.contains("store") || evento.contains("rest")) {
			return "Cancelado por la tienda";
		}
		if (evento.contains("support") || evento.contains("operation")) {
			return "Cancelado por soporte de Rappi";
		}
		return "Cancelado en Rappi (evento " + evento + ")";
	}
}
