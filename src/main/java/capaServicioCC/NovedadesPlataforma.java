package capaServicioCC;

import java.io.IOException;
import java.io.PrintWriter;
import java.util.ArrayList;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import org.json.simple.JSONArray;
import org.json.simple.JSONObject;

import capaControladorCC.DidiEntregaTiendaCtrl;
import capaControladorCC.RappiConsultaOrdenCtrl;
import capaDAOCC.NovedadPlataformaDAO;
import capaModeloCC.EstadoOrdenPlataforma;
import capaModeloCC.NovedadPlataforma;

/**
 * Los pedidos de plataforma que las tiendas tuvieron que avanzar a mano, con lo que dice la
 * plataforma de cada uno.
 *
 * Ruta: /ProyectoPizzaAmericana/NovedadesPlataforma   Metodos: GET, POST (doPost delega en doGet).
 * Tipo: Solo consulta, no modifica nada.  Acceso: No exige sesion (la pantalla si valida).
 * Recibe (query/form): fechaDesde (yyyy-MM-dd), fechaHasta (yyyy-MM-dd), idtienda (integer,
 *   0 = todas), plataforma (DID | RAP | vacio = las dos), consultarApi (true | false).
 * Devuelve: application/json;charset=UTF-8; objeto con novedades (arreglo), resumen (objeto)
 *   y tiendasSinRespuesta (arreglo de nombres).
 * Lee: pedido_novedad_plataforma y pedido de CADA tienda; pedido y didi_estado_pendiente del
 *   central; integracion_crm para los tokens.
 * Escribe: nada.
 * Sistemas externos: DiDi (GET /v1/order/order/detail) y Rappi (GET /orders/{id}/events),
 *   ambos de solo lectura, y SOLO cuando consultarApi viene en true.
 *
 * POR QUE EXISTE
 *
 * El informe diario por correo responde "que paso hoy". Esta pantalla responde "que ha venido
 * pasando", que es lo que sirve para reclamarle a la plataforma: con historial, filtrable por
 * tienda y por plataforma, y con el numero de orden a la mano.
 *
 * POR QUE consultarApi ES OPCIONAL
 *
 * Preguntarle a la plataforma es UNA LLAMADA HTTP POR PEDIDO. Con un dia son dos o tres y no
 * se nota; con un mes son ochenta y la pantalla se queda pensando. Por eso la lista carga
 * primero con lo que ya tenemos en casa -que es gratis- y la consulta a la plataforma se pide
 * aparte. Asi el filtro se puede mover sin castigar a nadie.
 *
 * Trampas y riesgos conocidos:
 * - Si una tienda esta apagada NO se cae la pantalla: se devuelve su nombre en
 *   tiendasSinRespuesta para poder decirlo. Una lista vacia por tienda caida se leeria como
 *   "no hubo novedades", que es exactamente lo contrario.
 * - El filtro de plataforma se aplica despues de cruzar contra el central, porque la tienda
 *   no sabe de que plataforma es el pedido.
 *
 * Estado de esta descripcion: escrita junto con el servlet el 2026-11-29.
 */
@WebServlet("/NovedadesPlataforma")
public class NovedadesPlataforma extends HttpServlet {
	private static final long serialVersionUID = 1L;

	/**
	 * Tope de consultas a la plataforma en una sola carga. Es una red de seguridad, no un
	 * limite de negocio: con el volumen real (1 a 3 novedades por dia en toda Pizza Americana)
	 * nunca se alcanza, pero evita que alguien pida un ano y deje el servidor esperando
	 * cientos de respuestas HTTP.
	 */
	private static final int TOPE_CONSULTAS = 150;

	public NovedadesPlataforma() {
		super();
	}

	protected void doGet(final HttpServletRequest request, final HttpServletResponse response)
			throws ServletException, IOException {
		response.setContentType("application/json;charset=UTF-8");
		final PrintWriter out = response.getWriter();
		final JSONObject respuesta = new JSONObject();
		final JSONArray filas = new JSONArray();
		final JSONArray sinRespuesta = new JSONArray();

		try {
			final String fechaDesde = valor(request.getParameter("fechaDesde"));
			final String fechaHasta = valor(request.getParameter("fechaHasta"));
			final String plataforma = valor(request.getParameter("plataforma"));
			int idTienda = 0;
			try {
				idTienda = Integer.parseInt(valor(request.getParameter("idtienda")));
			} catch (final Exception e) {
				idTienda = 0;
			}
			final boolean consultarApi = "true".equalsIgnoreCase(valor(request.getParameter("consultarApi")));

			if (fechaDesde.isEmpty() || fechaHasta.isEmpty()) {
				respuesta.put("error", "Hay que indicar las dos fechas.");
				out.print(respuesta);
				out.flush();
				return;
			}

			final ArrayList<String> tiendasCaidas = new ArrayList<String>();
			final ArrayList<NovedadPlataforma> novedades = NovedadPlataformaDAO.obtenerNovedades(fechaDesde,
					fechaHasta, idTienda, plataforma, tiendasCaidas);

			int cancelados = 0;
			int entregados = 0;
			int abiertos = 0;
			int sinConsultar = 0;
			double porConciliar = 0;
			int consultadas = 0;

			for (int i = 0; i < novedades.size(); i++) {
				final NovedadPlataforma nov = novedades.get(i);

				if (consultarApi && consultadas < TOPE_CONSULTAS && !nov.getIdOrdenComercio().isEmpty()) {
					consultarEnLaPlataforma(nov);
					consultadas++;
				}

				if (nov.isCanceladoEnPlataforma()) {
					cancelados++;
					porConciliar = porConciliar + nov.getValorPorConciliar();
				} else if (nov.isEntregadoEnPlataforma()) {
					entregados++;
				} else if (nov.getEstadoPlataforma() > 0) {
					abiertos++;
				} else {
					sinConsultar++;
				}
				filas.add(aJson(nov));
			}

			for (int i = 0; i < tiendasCaidas.size(); i++) {
				sinRespuesta.add(tiendasCaidas.get(i));
			}

			final JSONObject resumen = new JSONObject();
			resumen.put("total", Integer.valueOf(novedades.size()));
			resumen.put("cancelados", Integer.valueOf(cancelados));
			resumen.put("entregados", Integer.valueOf(entregados));
			resumen.put("abiertos", Integer.valueOf(abiertos));
			resumen.put("sinConsultar", Integer.valueOf(sinConsultar));
			resumen.put("porConciliar", Double.valueOf(porConciliar));
			resumen.put("seAlcanzoElTope", Boolean.valueOf(consultarApi && consultadas >= TOPE_CONSULTAS));

			respuesta.put("novedades", filas);
			respuesta.put("resumen", resumen);
			respuesta.put("tiendasSinRespuesta", sinRespuesta);
		} catch (final Exception e) {
			System.out.println("Error-NovedadesPlataforma: " + e.toString());
			respuesta.put("error", "No se pudo consultar: " + e.toString());
		}
		out.print(respuesta);
		out.flush();
	}

	/**
	 * Le pregunta a la plataforma que corresponda. Cada una contesta distinto -DiDi un estado,
	 * Rappi una lista de eventos- pero las dos devuelven el mismo objeto, asi que de aqui en
	 * adelante da igual cual era.
	 */
	private void consultarEnLaPlataforma(final NovedadPlataforma nov) {
		EstadoOrdenPlataforma est;
		if ("RAP".equalsIgnoreCase(nov.getPlataforma())) {
			est = RappiConsultaOrdenCtrl.consultarEstadoOrden(nov.getIdOrdenComercio());
		} else {
			est = DidiEntregaTiendaCtrl.consultarEstadoOrden(nov.getIdTienda(), nov.getIdOrdenComercio());
		}
		nov.setConsultada(true);
		if (est.isConsultaOk()) {
			nov.setEstadoPlataforma(est.getEstado());
			nov.setEstadoPlataformaDescripcion(est.getDescripcion());
			nov.setEntregadoEnPlataforma(est.isEntregadoEnPlataforma());
			nov.setCanceladoEnPlataforma(est.isCanceladoEnPlataforma());
			if (est.getCompleteTime() > 0) {
				nov.setFechaCierrePlataforma(new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm")
						.format(new java.util.Date(est.getCompleteTime() * 1000L)));
			} else {
				//Rappi la manda ya escrita, no como numero.
				nov.setFechaCierrePlataforma(est.getFechaCierreTexto());
			}
		} else {
			nov.setEstadoPlataformaDescripcion(est.getError());
		}
	}

	@SuppressWarnings("unchecked")
	private JSONObject aJson(final NovedadPlataforma nov) {
		final JSONObject o = new JSONObject();
		o.put("idtienda", Integer.valueOf(nov.getIdTienda()));
		o.put("tienda", nov.getNombreTienda());
		o.put("pedido", Integer.valueOf(nov.getIdPedidoTienda()));
		o.put("fecha", nov.getFecha());
		o.put("plataforma", nov.getNombrePlataforma());
		o.put("novedad", nov.getNovedadCorta());
		o.put("estadoEnTienda", nov.getEstadoEnTienda());
		o.put("idOrdenComercio", nov.getIdOrdenComercio());
		o.put("eventos", nov.getEventosRecibidos());
		o.put("falloEnvio", Boolean.valueOf(nov.isFalloEnvioATienda()));
		o.put("estadoPlataforma", Integer.valueOf(nov.getEstadoPlataforma()));
		o.put("queDiceLaPlataforma", nov.getEstadoPlataformaDescripcion());
		o.put("cierreEnLaPlataforma", nov.getFechaCierrePlataforma());
		o.put("cancelado", Boolean.valueOf(nov.isCanceladoEnPlataforma()));
		o.put("entregado", Boolean.valueOf(nov.isEntregadoEnPlataforma()));
		o.put("consultada", Boolean.valueOf(nov.isConsultada()));
		o.put("lectura", nov.getLectura());
		o.put("total", Double.valueOf(nov.getValorTotal()));
		o.put("anulado", Double.valueOf(nov.getValorAnulacion()));
		o.put("descuento", Double.valueOf(nov.getValorDescuento()));
		o.put("porConciliar", Double.valueOf(nov.getValorPorConciliar()));
		return o;
	}

	private String valor(final String s) {
		return s == null ? "" : s.trim();
	}

	protected void doPost(final HttpServletRequest request, final HttpServletResponse response)
			throws ServletException, IOException {
		doGet(request, response);
	}
}
