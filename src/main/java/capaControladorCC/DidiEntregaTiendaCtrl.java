package capaControladorCC;

import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;

import org.apache.http.HttpResponse;
import org.apache.http.client.HttpClient;
import org.apache.http.client.config.RequestConfig;
import org.apache.http.client.methods.HttpGet;
import org.apache.http.util.EntityUtils;

import capaDAOCC.IntegracionCRMDAO;
import capaDAOCC.DidiEstadoPendienteDAO;
import capaDAOCC.PedidoDAO;
import capaDAOCC.TiendaDAO;
import capaModeloCC.EstadoOrdenPlataforma;
import capaModeloCC.IntegracionCRM;
import capaModeloCC.Tienda;
import utilidadesCC.ClientesHttp;

/**
 * Le sube el estado a la tienda cuando DiDi avisa que el domiciliario recogio o
 * entrego, y deja escrito como le fue.
 *
 * POR QUE EXISTE
 *
 * Esto vivia suelto dentro de PedidoCtrl: la llamada a la tienda iba en un try
 * cuyo catch hacia solo un System.out.println. Si la tienda no contestaba, el
 * pedido se quedaba sin subir de estado, no se reintentaba y no habia donde
 * verlo. Del 28 al 30 de octubre de 2026 eso le pasaba a 1 o 2 pedidos por
 * tienda por dia, repartido parejo entre siete tiendas.
 *
 * Ahora cada cambio queda anotado en didi_estado_pendiente con su resultado, y
 * el que falle lo recoge reintentarPendientes(), que corre desde Servicios.
 * Es el mismo arreglo que ya tienen los eventos de Bold en
 * BoldEntregaTiendaCtrl.
 *
 * LOS DOS ESTADOS QUE VIAJAN
 *
 *   140 el domiciliario recogio -> DarSalidaDomicilioPlataforma, estado 5 a 7
 *   160 el domiciliario entrego -> DarEntregaDomicilio, estado 7 a 8
 *
 * El usuario con el que viaja es el 180, "Caja", que es el usuario tecnico de
 * la tienda: por eso en cambios_estado_pedido los cambios automaticos salen a
 * nombre de Caja y no de una persona.
 */
public class DidiEntregaTiendaCtrl {

	public static final int RECOGIO = 140;
	public static final int ENTREGO = 160;

	/** Despues de esto se deja de insistir: la fila queda con su ultimo_error. */
	private static final int MAX_INTENTOS = 8;
	/** Subirle el estado a un pedido de hace dias no le sirve a nadie. */
	private static final int DIAS_ATRAS = 2;
	private static final int LIMITE_POR_CORRIDA = 200;

	/**
	 * Anota el cambio y trata de entregarlo de una vez.
	 *
	 * Se anota ANTES de intentar, para que si el central se cae en mitad de la
	 * llamada el cambio no se pierda: queda pendiente y el reintento lo recoge.
	 *
	 * Si no se pudo ni anotar, se intenta la entrega igual. Perder el rastro es
	 * malo; no entregarle el estado a la tienda es peor.
	 */
	public static boolean registrarYEntregar(final BigInteger idOrdenComercio, final int deliveryStatus,
			final int idTienda, final int numPosHeader) {
		final long idPendiente = DidiEstadoPendienteDAO.registrar(idOrdenComercio, deliveryStatus,
				idTienda, numPosHeader);
		return entregar(idPendiente, idOrdenComercio, deliveryStatus, idTienda, numPosHeader);
	}

	/**
	 * Llama a la tienda y deja escrito el resultado.
	 *
	 * La marca en el central -domiciliario = 1, o entregado- se pone SOLO si la
	 * tienda contesto. Asi esa marca sigue significando lo que siempre
	 * significo: que el estado si llego.
	 */
	private static boolean entregar(final long idPendiente, final BigInteger idOrdenComercio,
			final int deliveryStatus, final int idTienda, final int numPosHeader) {
		final Tienda tienda = TiendaDAO.obtenerTienda(idTienda);
		if (tienda == null || tienda.getUrl() == null || tienda.getUrl().trim().isEmpty()) {
			anotarFallo(idPendiente, "La tienda " + idTienda + " no tiene URL configurada");
			return false;
		}
		final String ruta;
		if (deliveryStatus == RECOGIO) {
			ruta = tienda.getUrl() + "DarSalidaDomicilioPlataforma?idpedido=" + numPosHeader
					+ "&idusuario=180&usuario=Caja";
		} else {
			ruta = tienda.getUrl() + "DarEntregaDomicilio?idpedidotienda=" + numPosHeader
					+ "&claveusuario=2&idtienda=" + idTienda
					+ "&observacion=PedidoEntregadoPorPlataforma";
		}

		try {
			//Contra la URL de una tienda que puede estar apagada: tiempos cortos.
			//Sin esto, una tienda sin corriente deja la peticion de DiDi colgada
			//hasta el timeout largo del cliente compartido.
			final RequestConfig config = RequestConfig.custom().setConnectTimeout(5000)
					.setConnectionRequestTimeout(3000).setSocketTimeout(10000).build();
			final HttpClient client = ClientesHttp.apache();
			final HttpGet request = new HttpGet(ruta);
			request.setConfig(config);

			final HttpResponse respuestaHttp = client.execute(request);
			final int estado = respuestaHttp.getStatusLine().getStatusCode();
			String cuerpo = "";
			try {
				if (respuestaHttp.getEntity() != null) {
					cuerpo = EntityUtils.toString(respuestaHttp.getEntity(), StandardCharsets.UTF_8);
				}
			} finally {
				EntityUtils.consumeQuietly(respuestaHttp.getEntity());
			}

			if (estado < 200 || estado >= 300) {
				anotarFallo(idPendiente, "La tienda respondio HTTP " + estado);
				return false;
			}
			//Una respuesta vacia es lo que antes se trataba como error, y asi se
			//mantiene: la tienda contesta algo cuando de verdad hizo el cambio.
			if (cuerpo == null || cuerpo.trim().isEmpty()) {
				anotarFallo(idPendiente, "La tienda contesto vacio");
				return false;
			}

			if (deliveryStatus == RECOGIO) {
				PedidoDAO.marcarDomiciliarioPlataforma(idOrdenComercio);
			} else {
				PedidoDAO.marcarEntregadoPlataforma(idOrdenComercio);
			}
			if (idPendiente > 0) {
				DidiEstadoPendienteDAO.marcarEntregado(idPendiente);
			}
			return true;
		} catch (final Exception e) {
			anotarFallo(idPendiente, e.toString());
			return false;
		}
	}

	private static void anotarFallo(final long idPendiente, final String motivo) {
		System.out.println("DidiEntregaTiendaCtrl: " + motivo);
		if (idPendiente > 0) {
			DidiEstadoPendienteDAO.marcarFallo(idPendiente, motivo);
		}
	}

	/**
	 * Vuelve a intentar los cambios que no llegaron. Corre desde Servicios.
	 *
	 * @return cuantos se lograron entregar en esta corrida
	 */
	public static int reintentarPendientes() {
		final ArrayList<DidiEstadoPendienteDAO.Pendiente> pendientes =
				DidiEstadoPendienteDAO.pendientes(MAX_INTENTOS, DIAS_ATRAS, LIMITE_POR_CORRIDA);
		int entregados = 0;
		for (final DidiEstadoPendienteDAO.Pendiente p : pendientes) {
			if (entregar(p.idPendiente, p.idOrdenComercio, p.deliveryStatus, p.idTienda, p.numPosHeader)) {
				entregados++;
			}
		}
		System.out.println("Estados DiDi pendientes: " + pendientes.size()
				+ ", entregados a su tienda: " + entregados);
		return entregados;
	}

	// ---------------------------------------------------------------------------------
	// Preguntarle a DiDi como quedo el pedido de verdad
	// ---------------------------------------------------------------------------------

	/**
	 * Le pregunta a DiDi en que estado quedo una orden.
	 *
	 * POR QUE: cuando la tienda avanza un pedido de plataforma a mano no queda dicho en
	 * ninguna parte que paso realmente. Medido del 15 al 28 de noviembre de 2026 en
	 * Manrique Piloto, de 16 pedidos avanzados a mano 5 estaban entregados en DiDi (600) y
	 * 11 estaban cancelados (961, 941, 945) aunque en la tienda figuraban como Entregado con
	 * valor completo. Sin esta consulta esos dos casos se ven iguales, y son opuestos: uno
	 * es un aviso que no llego, el otro es plata que hay que conciliar.
	 *
	 * Es SOLO LECTURA: GET /v1/order/order/detail. No cambia nada en la plataforma.
	 *
	 * Nunca lanza excepcion: si no hay token, no hay red o DiDi responde error, devuelve el
	 * objeto con consultaOk en false y el motivo en error. Un informe no se puede caer
	 * porque una consulta de adorno falle.
	 */
	public static EstadoOrdenPlataforma consultarEstadoOrden(final int idTienda, final String idOrdenComercio) {
		final EstadoOrdenPlataforma resultado = new EstadoOrdenPlataforma(idOrdenComercio);
		if (idOrdenComercio == null || idOrdenComercio.trim().isEmpty()) {
			resultado.setError("Sin numero de orden de DiDi");
			return resultado;
		}
		try {
			final IntegracionCRM intCRM = IntegracionCRMDAO.obtenerInformacionIntegracionXTienda("DIDI", idTienda);
			if (intCRM == null || intCRM.getAccessToken() == null || intCRM.getAccessToken().trim().isEmpty()) {
				resultado.setError("La tienda " + idTienda + " no tiene token de DiDi");
				return resultado;
			}
			final String ruta = "https://openapi.didi-food.com/v1/order/order/detail?auth_token="
					+ java.net.URLEncoder.encode(intCRM.getAccessToken().trim(), "UTF-8")
					+ "&order_id=" + java.net.URLEncoder.encode(idOrdenComercio.trim(), "UTF-8");

			//Mismos tiempos cortos que el resto de la clase: esto corre en lote sobre cientos
			//de pedidos y una consulta colgada no puede frenar el informe entero.
			final RequestConfig config = RequestConfig.custom().setConnectTimeout(5000)
					.setConnectionRequestTimeout(3000).setSocketTimeout(10000).build();
			final HttpGet peticion = new HttpGet(ruta);
			peticion.setConfig(config);
			final HttpClient cliente = ClientesHttp.apache();

			String cuerpo = "";
			final HttpResponse respuesta = cliente.execute(peticion);
			try {
				if (respuesta.getEntity() != null) {
					cuerpo = EntityUtils.toString(respuesta.getEntity(), StandardCharsets.UTF_8);
				}
			} finally {
				EntityUtils.consumeQuietly(respuesta.getEntity());
			}

			final org.json.simple.JSONObject json = (org.json.simple.JSONObject) new org.json.simple.parser.JSONParser()
					.parse(cuerpo);
			final String errno = json.get("errno") == null ? "" : json.get("errno").toString();
			if (!"0".equals(errno)) {
				final Object msg = json.get("errmsg");
				resultado.setError("DiDi respondio errno " + errno + (msg == null ? "" : " (" + msg + ")"));
				return resultado;
			}
			final org.json.simple.JSONObject datos = (org.json.simple.JSONObject) json.get("data");
			if (datos == null) {
				resultado.setError("DiDi respondio sin datos");
				return resultado;
			}
			resultado.setConsultaOk(true);
			if (datos.get("status") != null) {
				resultado.setEstado(Integer.parseInt(datos.get("status").toString()));
			}
			if (datos.get("complete_time") != null) {
				resultado.setCompleteTime(Long.parseLong(datos.get("complete_time").toString()));
			}
			resultado.setDescripcion(describirEstadoDidi(resultado.getEstado()));
		} catch (Exception exc) {
			resultado.setConsultaOk(false);
			resultado.setError(exc.toString());
		}
		return resultado;
	}

	/**
	 * Traduce el codigo de estado de DiDi.
	 *
	 * Los codigos salen de la tabla "Order Status" de la documentacion de DiDi. OJO: 941 y
	 * 945 NO estan en esa tabla y si llegan en produccion (8 de 16 casos medidos en
	 * noviembre de 2026). Se rotulan como cancelacion sin precisar el motivo, que es lo
	 * unico que se puede afirmar por el rango 9xx, y queda pendiente que DiDi diga que son.
	 * No inventar una descripcion para ellos: el numero es el dato con el que se reclama.
	 */
	public static String describirEstadoDidi(final int estado) {
		switch (estado) {
		case 100:
			return "Creado";
		case 200:
			return "Aceptado por la tienda";
		case 400:
			return "El domiciliario lo tomo para entregar";
		case 500:
			return "El domiciliario llego donde el cliente";
		case 600:
			return "Terminado, entregado";
		case 901:
		case 902:
			return "Cancelado por el cliente";
		case 921:
		case 923:
			return "Cancelado por la tienda";
		case 922:
			return "Cancelado por la tienda (no se confirmo a tiempo)";
		case 961:
			return "Cancelado por servicio al cliente de DiDi";
		case 971:
		case 981:
			return "Cancelado por el domiciliario";
		default:
			if (estado >= 900 && estado <= 999) {
				return "Cancelado (codigo " + estado + ", DiDi no lo documenta)";
			}
			return estado == EstadoOrdenPlataforma.SIN_RESPUESTA ? "No se pudo consultar" : "Estado " + estado;
		}
	}
}
