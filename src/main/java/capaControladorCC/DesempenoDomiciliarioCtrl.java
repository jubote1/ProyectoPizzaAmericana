package capaControladorCC;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.apache.log4j.Logger;
import org.json.simple.JSONArray;
import org.json.simple.JSONObject;

import capaDAOCC.DesempenoDomiciliarioDAO;
import capaDAOCC.TiendaDAO;
import capaModeloCC.Tienda;

/**
 * Arma el tablero de desempeno de un domiciliario.
 *
 * POR QUE BARRE LAS TIENDAS Y EN PARALELO
 *
 * El trabajo del domiciliario queda en la base local de cada tienda, no en el
 * central. Un domiciliario normalmente esta en una sola tienda, pero rota, y
 * preguntarle al usuario en cual estaba seria pedirle justo lo que viene a
 * averiguar.
 *
 * Se pregunta en paralelo porque en serie no sirve: obtenerConexionBDTiendaRemota
 * espera hasta 10 segundos por tienda, y con doce tiendas una sola apagada ya
 * se siente. El 2026-09-17, sin ir mas lejos, Manrique Piloto no contestaba. En
 * paralelo el peor caso es el de la tienda mas lenta, no la suma de todas.
 *
 * La que no contesta NO se cuenta como cero: se devuelve en tiendas_sin_respuesta
 * para que la pantalla lo diga. Un domiciliario que aparece con cero pedidos
 * porque su tienda estaba apagada es peor que no mostrar nada.
 */
public class DesempenoDomiciliarioCtrl {

	/** Seis a la vez, como el monitoreo de tiendas de TiendaCtrl. */
	private static final int HILOS = 6;

	/** Tope para que una tienda trabada no deje la pantalla colgada. */
	private static final int SEGUNDOS_ESPERA = 45;

	public static String obtenerDomiciliarios() {
		final JSONArray lista = new JSONArray();
		for (final DesempenoDomiciliarioDAO.Domiciliario d : DesempenoDomiciliarioDAO.obtenerDomiciliarios()) {
			final JSONObject o = new JSONObject();
			o.put("id", d.id);
			o.put("nombre", d.nombre);
			o.put("nombrelargo", d.nombreLargo);
			o.put("tipo", d.tipo);
			lista.add(o);
		}
		final JSONObject respuesta = new JSONObject();
		respuesta.put("domiciliarios", lista);
		return (respuesta.toJSONString());
	}

	public static String consultarDesempeno(final int idEmpleado, final String desde, final String hasta) {
		return (consultarDesempeno(idEmpleado, desde, hasta, new java.util.HashSet<Integer>()));
	}

	/**
	 * El desempeno barriendo las tiendas en vivo, y para las tiendas de idsDatamart leyendo el DATAMART.
	 *
	 * Las tiendas que no contestan NO se completan solas con el datamart: se devuelven en
	 * tiendas_sin_respuesta_detalle, con la fecha hasta la que el datamart las tiene, y es la persona la que
	 * decide si quiere verlas asi. El datamart solo llega hasta AYER, y mezclarlo en silencio le dejaria
	 * pensar que tiene lo de hoy.
	 */
	public static String consultarDesempeno(final int idEmpleado, final String desde, final String hasta,
			final java.util.Set<Integer> idsDatamart) {
		return (consultarDesempeno(idEmpleado, desde, hasta, idsDatamart, 0));
	}

	/**
	 * Igual, pero barriendo UNA sola tienda cuando idTiendaUnica es mayor que cero.
	 *
	 * Es lo que se le da al administrador de punto de venta: en esta pantalla el no
	 * escoge tienda -se consultan las once-, asi que la unica forma de que no vea las
	 * otras diez es no preguntarles.
	 */
	@SuppressWarnings("unchecked")
	public static String consultarDesempeno(final int idEmpleado, final String desde, final String hasta,
			final java.util.Set<Integer> idsDatamart, final int idTiendaUnica) {
		final Logger logger = Logger.getLogger("log_file");
		final JSONObject respuesta = new JSONObject();
		respuesta.put("desde", desde);
		respuesta.put("hasta", hasta);

		if (idEmpleado <= 0 || desde == null || desde.length() == 0 || hasta == null || hasta.length() == 0) {
			respuesta.put("error", "Falta el domiciliario o el rango de fechas.");
			return (respuesta.toJSONString());
		}

		//El nombre sale de la misma lista de domiciliarios: asi la pantalla no
		//puede mostrar el desempeno de alguien que ya no esta activo.
		DesempenoDomiciliarioDAO.Domiciliario elegido = null;
		for (final DesempenoDomiciliarioDAO.Domiciliario d : DesempenoDomiciliarioDAO.obtenerDomiciliarios()) {
			if (d.id == idEmpleado) {
				elegido = d;
				break;
			}
		}
		if (elegido == null) {
			respuesta.put("error", "Ese empleado no esta activo o no esta marcado como domiciliario.");
			return (respuesta.toJSONString());
		}
		final JSONObject jsonDomi = new JSONObject();
		jsonDomi.put("id", elegido.id);
		jsonDomi.put("nombre", elegido.nombre);
		jsonDomi.put("nombrelargo", elegido.nombreLargo);
		jsonDomi.put("tipo", elegido.tipo);
		respuesta.put("domiciliario", jsonDomi);

		final ArrayList<DesempenoDomiciliarioDAO.ResultadoTienda> resultados = barrerTiendas(idEmpleado, desde,
				hasta, logger, idsDatamart, idTiendaUnica);

		//Todo junto, para los numeros consolidados.
		final ArrayList<DesempenoDomiciliarioDAO.Entrega> entregas = new ArrayList<DesempenoDomiciliarioDAO.Entrega>();
		final ArrayList<DesempenoDomiciliarioDAO.Salida> salidas = new ArrayList<DesempenoDomiciliarioDAO.Salida>();
		final JSONArray sinRespuesta = new JSONArray();
		final JSONArray sinRespuestaDetalle = new JSONArray();
		final JSONArray desdeDatamart = new JSONArray();
		final ArrayList<Integer> idsSinRespuesta = new ArrayList<Integer>();
		final ArrayList<String> nombresSinRespuesta = new ArrayList<String>();
		final JSONArray porTienda = new JSONArray();
		final DesempenoDomiciliarioDAO.Enrutamiento enrTotal = new DesempenoDomiciliarioDAO.Enrutamiento();

		for (final DesempenoDomiciliarioDAO.ResultadoTienda r : resultados) {
			if (!r.conecto) {
				sinRespuesta.add(r.tienda);
				idsSinRespuesta.add(Integer.valueOf(r.idTienda));
				nombresSinRespuesta.add(r.tienda);
				continue;
			}
			if ("DATAMART".equals(r.fuente)) {
				final JSONObject dm = new JSONObject();
				dm.put("idtienda", r.idTienda);
				dm.put("tienda", r.tienda);
				dm.put("datos_hasta", r.datosHasta);
				desdeDatamart.add(dm);
			}
			entregas.addAll(r.entregas);
			salidas.addAll(r.salidas);
			sumarEnrutamiento(enrTotal, r.enrutamiento);
			//Una tienda donde nunca trabajo no aporta nada a la pantalla.
			if (r.entregas.isEmpty() && r.salidas.isEmpty()) {
				continue;
			}
			porTienda.add(resumenTienda(r));
		}

		respuesta.put("tiendas_consultadas", resultados.size());
		respuesta.put("tiendas_sin_respuesta", sinRespuesta);
		//Para cada tienda apagada, si el datamart tiene algo de ella y hasta que dia: es lo que se le ofrece a la persona.
		final java.util.HashMap<Integer, String> disponibles =
				DesempenoDomiciliarioDAO.datosDisponiblesDatamart(idsSinRespuesta);
		for (int i = 0; i < idsSinRespuesta.size(); i++) {
			final JSONObject d = new JSONObject();
			d.put("idtienda", idsSinRespuesta.get(i));
			d.put("tienda", nombresSinRespuesta.get(i));
			final String hastaDm = disponibles.get(idsSinRespuesta.get(i));
			d.put("datamart_hasta", hastaDm == null ? "" : hastaDm);
			sinRespuestaDetalle.add(d);
		}
		respuesta.put("tiendas_sin_respuesta_detalle", sinRespuestaDetalle);
		respuesta.put("tiendas_datamart", desdeDatamart);
		respuesta.put("por_tienda", porTienda);
		respuesta.put("resumen", resumenEntregas(entregas, salidas.size()));
		respuesta.put("regreso", resumenRegreso(salidas));
		respuesta.put("enrutamiento", aJson(enrTotal));
		respuesta.put("distribucion_promesa", distribucionPromesa(entregas));
		respuesta.put("distribucion_regreso", distribucionRegreso(salidas));
		respuesta.put("por_dia", porDia(entregas));
		respuesta.put("peores", peoresEntregas(entregas));

		// Horas reales trabajadas para evaluacion de productividad y liquidacion (Gerencia)
		double horasTrabajadas = DesempenoDomiciliarioDAO.obtenerHorasTrabajadas(idEmpleado, desde, hasta);
		respuesta.put("horas_trabajadas", redondear(horasTrabajadas, 2));

		return (respuesta.toJSONString());
	}

	// =======================================================================
	// El barrido
	// =======================================================================

	private static ArrayList<DesempenoDomiciliarioDAO.ResultadoTienda> barrerTiendas(final int idEmpleado,
			final String desde, final String hasta, final Logger logger, final java.util.Set<Integer> idsDatamart,
			final int idTiendaUnica) {
		final ArrayList<DesempenoDomiciliarioDAO.ResultadoTienda> resultados =
				new ArrayList<DesempenoDomiciliarioDAO.ResultadoTienda>();
		final ArrayList<Tienda> tiendas = TiendaDAO.obtenerTiendasFuncionales();
		if (tiendas == null || tiendas.isEmpty()) {
			return (resultados);
		}

		final ExecutorService executor = Executors.newFixedThreadPool(HILOS);
		try {
			final List<Callable<DesempenoDomiciliarioDAO.ResultadoTienda>> tareas =
					new ArrayList<Callable<DesempenoDomiciliarioDAO.ResultadoTienda>>();
			for (final Tienda t : tiendas) {
				//El administrador de punto de venta solo barre la suya.
				if (idTiendaUnica > 0 && t.getIdTienda() != idTiendaUnica) {
					continue;
				}
				final String hosbd = t.getHosbd();
				//Las que se piden por datamart no necesitan el host de la tienda.
				if (idsDatamart != null && idsDatamart.contains(Integer.valueOf(t.getIdTienda()))) {
					tareas.add(new Callable<DesempenoDomiciliarioDAO.ResultadoTienda>() {
						public DesempenoDomiciliarioDAO.ResultadoTienda call() {
							return (DesempenoDomiciliarioDAO.consultarTiendaDatamart(t.getIdTienda(), t.getNombreTienda(),
									idEmpleado, desde, hasta));
						}
					});
					continue;
				}
				if (hosbd == null || hosbd.trim().length() == 0) {
					continue;
				}
				tareas.add(new Callable<DesempenoDomiciliarioDAO.ResultadoTienda>() {
					public DesempenoDomiciliarioDAO.ResultadoTienda call() {
						return (DesempenoDomiciliarioDAO.consultarTienda(t.getIdTienda(), t.getNombreTienda(),
								hosbd.trim(), idEmpleado, desde, hasta));
					}
				});
			}
			final List<Future<DesempenoDomiciliarioDAO.ResultadoTienda>> futuros =
					executor.invokeAll(tareas, SEGUNDOS_ESPERA, TimeUnit.SECONDS);
			for (int i = 0; i < futuros.size(); i++) {
				try {
					resultados.add(futuros.get(i).get());
				} catch (final Exception e) {
					//La tienda se paso del tiempo o reviento: cuenta como que
					//no contesto, no como que el domiciliario no trabajo.
					logger.error("DesempenoDomiciliarioCtrl: tienda sin respuesta, " + e.toString());
					final DesempenoDomiciliarioDAO.ResultadoTienda fallo =
							new DesempenoDomiciliarioDAO.ResultadoTienda();
					fallo.conecto = false;
					fallo.tienda = nombreDe(tiendas, i, idsDatamart);
					fallo.error = "Se paso del tiempo de espera";
					resultados.add(fallo);
				}
			}
		} catch (final Exception e) {
			logger.error("DesempenoDomiciliarioCtrl.barrerTiendas: " + e.toString());
		} finally {
			executor.shutdownNow();
		}
		return (resultados);
	}

	/** El nombre de la tienda que quedo en esa posicion de la lista de tareas. */
	private static String nombreDe(final ArrayList<Tienda> tiendas, final int posicion,
			final java.util.Set<Integer> idsDatamart) {
		int i = 0;
		for (final Tienda t : tiendas) {
			final String hosbd = t.getHosbd();
			final boolean porDatamart = idsDatamart != null && idsDatamart.contains(Integer.valueOf(t.getIdTienda()));
			if (!porDatamart && (hosbd == null || hosbd.trim().length() == 0)) {
				continue;
			}
			if (i == posicion) {
				return (t.getNombreTienda());
			}
			i++;
		}
		return ("Tienda " + posicion);
	}

	// =======================================================================
	// Los numeros
	// =======================================================================

	@SuppressWarnings("unchecked")
	private static JSONObject resumenEntregas(final ArrayList<DesempenoDomiciliarioDAO.Entrega> entregas,
			final int salidas) {
		final JSONObject o = new JSONObject();
		final ArrayList<Integer> totales = new ArrayList<Integer>();
		final ArrayList<Integer> calles = new ArrayList<Integer>();
		int aTiempo = 0;
		int medibles = 0;
		//Los programados se entregan pero no se juzgan por tiempo (ver DesempenoDomiciliarioDAO.cargarEntregas):
		//se cuentan aparte, como cumplimiento de entrega, no como parte de "medibles"/"a_tiempo"/los promedios.
		int programados = 0;
		for (final DesempenoDomiciliarioDAO.Entrega e : entregas) {
			if (e.programado) {
				programados++;
			}
			if (!e.medible) {
				continue;
			}
			medibles++;
			totales.add(Integer.valueOf(e.minutosTotal));
			if (e.minutosCalle >= 0) {
				calles.add(Integer.valueOf(e.minutosCalle));
			}
			if (e.minutosTotal <= e.prometido) {
				aTiempo++;
			}
		}
		//PEDIDOS DISTINTOS, no filas de despacho_real_det.
		//
		//Un pedido que el mismo domiciliario saca dos veces -salio, volvio sin
		//entregar y volvio a salir- deja DOS filas en despacho_real_det, las dos
		//con hora_entrega, y entregas.size() lo contaba dos veces. Medido del
		//31-oct al 6-nov de 2026: 135 pedidos en la semana en las once tiendas.
		//Por eso esta pantalla daba uno o dos domicilios mas que el informe que
		//cuenta sobre pedido, y no habia forma de saber cual creer.
		//
		//Los promedios de tiempo SI siguen yendo por salida, a proposito: si le
		//toco volver, las dos salidas gastaron calle y las dos cuentan para el
		//tiempo. Lo que no se puede es contarle dos domicilios.
		//
		//La regla unica vive en capaDAOPOS.ConteoDomiciliosDAO (POS) y
		//CapaDAOSer.ConteoDomiciliosDAO (Servicios); aqui se aplica la misma
		//idea sobre lo que el DAO ya trajo, sin volver a la base.
		//La llave lleva la tienda. Los idpedidotienda se repiten entre tiendas, y
		//este mismo metodo arma tanto el resumen de UNA tienda como el
		//consolidado de varias: con solo el id del pedido, dos pedidos distintos
		//de dos tiendas se fundirian en uno y el consolidado saldria corto.
		final java.util.HashSet<String> pedidosDistintos = new java.util.HashSet<String>();
		for (final DesempenoDomiciliarioDAO.Entrega e : entregas) {
			pedidosDistintos.add(e.idTienda + "-" + e.idPedido);
		}
		final int pedidos = pedidosDistintos.size();
		o.put("pedidos", pedidos);
		o.put("salidas", salidas);
		o.put("pedidos_por_salida", salidas > 0 ? redondear((double) pedidos / salidas, 2) : 0);
		//Cuantas veces hubo que volver a sacar un pedido ya despachado. Se
		//publica para que la diferencia contra las filas de despacho quede a la
		//vista en vez de parecer un error de conteo.
		o.put("reintentos", entregas.size() - pedidos);
		//Programados entregados: cumplieron (se entregaron), y quedan fuera de "medibles" porque no se
		//juzgan por tiempo. Ojo, esto cuenta los que SI llegaron a salir con un domiciliario; un programado
		//que nunca se despacho no aparece aqui (esta pantalla solo ve lo que paso por despacho_real).
		o.put("programados", programados);
		o.put("medibles", medibles);
		o.put("sin_medir", entregas.size() - medibles);
		o.put("a_tiempo", aTiempo);
		o.put("tarde", medibles - aTiempo);
		o.put("porcentaje", medibles > 0 ? redondear(aTiempo * 100.0 / medibles, 1) : 0);
		o.put("promedio_total", promedio(totales));
		o.put("mediana_total", mediana(totales));
		o.put("promedio_calle", promedio(calles));
		o.put("mediana_calle", mediana(calles));
		return (o);
	}

	@SuppressWarnings("unchecked")
	private static JSONObject resumenRegreso(final ArrayList<DesempenoDomiciliarioDAO.Salida> salidas) {
		final JSONObject o = new JSONObject();
		final ArrayList<Integer> minutos = new ArrayList<Integer>();
		int aTiempo = 0;
		int demorados = 0;
		int negativos = 0;
		int sinMarcar = 0;
		int sinRegreso = 0;
		int sinEntrega = 0;
		for (final DesempenoDomiciliarioDAO.Salida s : salidas) {
			if ("OK".equals(s.estadoRegreso)) {
				minutos.add(Integer.valueOf(s.minutosRegreso));
				if (s.minutosRegreso <= DesempenoDomiciliarioDAO.MINUTOS_REGRESO_ALERTA) {
					aTiempo++;
				} else {
					demorados++;
				}
			} else if ("NEGATIVO".equals(s.estadoRegreso)) {
				negativos++;
			} else if ("SINMARCAR".equals(s.estadoRegreso)) {
				sinMarcar++;
			} else if ("SINREGRESO".equals(s.estadoRegreso)) {
				sinRegreso++;
			} else {
				sinEntrega++;
			}
		}
		o.put("salidas", salidas.size());
		o.put("medibles", minutos.size());
		o.put("a_tiempo", aTiempo);
		o.put("demorados", demorados);
		o.put("porcentaje", minutos.size() > 0 ? redondear(aTiempo * 100.0 / minutos.size(), 1) : 0);
		o.put("promedio", promedio(minutos));
		o.put("mediana", mediana(minutos));
		o.put("negativos", negativos);
		o.put("sin_marcar", sinMarcar);
		o.put("sin_regreso", sinRegreso);
		o.put("sin_entrega", sinEntrega);
		o.put("alerta_minutos", DesempenoDomiciliarioDAO.MINUTOS_REGRESO_ALERTA);
		o.put("tope_minutos", DesempenoDomiciliarioDAO.MINUTOS_REGRESO_MAXIMO);
		return (o);
	}

	@SuppressWarnings("unchecked")
	private static JSONObject resumenTienda(final DesempenoDomiciliarioDAO.ResultadoTienda r) {
		final JSONObject o = new JSONObject();
		o.put("idtienda", r.idTienda);
		o.put("tienda", r.tienda);
		o.put("fuente", r.fuente);
		o.put("datos_hasta", r.datosHasta);
		o.put("resumen", resumenEntregas(r.entregas, r.salidas.size()));
		o.put("regreso", resumenRegreso(r.salidas));
		o.put("enrutamiento", aJson(r.enrutamiento));
		return (o);
	}

	@SuppressWarnings("unchecked")
	private static JSONObject aJson(final DesempenoDomiciliarioDAO.Enrutamiento e) {
		final JSONObject o = new JSONObject();
		o.put("sugerencias", e.sugerenciasRecibidas);
		o.put("aceptadas", e.aceptadas);
		o.put("rechazadas", e.rechazadas);
		o.put("expiradas", e.expiradas);
		o.put("pendientes", e.pendientes);
		o.put("reasignaciones", e.vecesReasignada);
		o.put("pedidos_llevados", e.pedidosLlevados);
		o.put("pedidos_reasignados", e.pedidosReasignados);
		o.put("pedidos_sin_llevar", e.pedidosSinLlevar);
		o.put("salidas_sugeridas", e.salidasDesdeSugerencia);
		return (o);
	}

	private static void sumarEnrutamiento(final DesempenoDomiciliarioDAO.Enrutamiento total,
			final DesempenoDomiciliarioDAO.Enrutamiento parte) {
		total.sugerenciasRecibidas = total.sugerenciasRecibidas + parte.sugerenciasRecibidas;
		total.aceptadas = total.aceptadas + parte.aceptadas;
		total.rechazadas = total.rechazadas + parte.rechazadas;
		total.expiradas = total.expiradas + parte.expiradas;
		total.pendientes = total.pendientes + parte.pendientes;
		total.vecesReasignada = total.vecesReasignada + parte.vecesReasignada;
		total.pedidosLlevados = total.pedidosLlevados + parte.pedidosLlevados;
		total.pedidosReasignados = total.pedidosReasignados + parte.pedidosReasignados;
		total.pedidosSinLlevar = total.pedidosSinLlevar + parte.pedidosSinLlevar;
		total.salidasDesdeSugerencia = total.salidasDesdeSugerencia + parte.salidasDesdeSugerencia;
	}

	// =======================================================================
	// Para las graficas
	// =======================================================================

	/**
	 * Cuanto se paso o le sobro contra la promesa. Se mide la DIFERENCIA y no
	 * el minuto suelto porque la promesa cambia: hay pedidos de 30 minutos y
	 * de 60, y 45 minutos es tarde en uno y temprano en el otro.
	 */
	@SuppressWarnings("unchecked")
	private static JSONArray distribucionPromesa(final ArrayList<DesempenoDomiciliarioDAO.Entrega> entregas) {
		final String[] rangos = { "20 o mas antes", "10 a 19 antes", "1 a 9 antes", "justo a tiempo",
				"1 a 9 tarde", "10 a 19 tarde", "20 a 29 tarde", "30 o mas tarde" };
		final int[] cuenta = new int[rangos.length];
		for (final DesempenoDomiciliarioDAO.Entrega e : entregas) {
			if (!e.medible) {
				continue;
			}
			final int diferencia = e.minutosTotal - e.prometido;
			if (diferencia <= -20) {
				cuenta[0]++;
			} else if (diferencia <= -10) {
				cuenta[1]++;
			} else if (diferencia <= -1) {
				cuenta[2]++;
			} else if (diferencia == 0) {
				cuenta[3]++;
			} else if (diferencia <= 9) {
				cuenta[4]++;
			} else if (diferencia <= 19) {
				cuenta[5]++;
			} else if (diferencia <= 29) {
				cuenta[6]++;
			} else {
				cuenta[7]++;
			}
		}
		return (aBarras(rangos, cuenta, 3));
	}

	@SuppressWarnings("unchecked")
	private static JSONArray distribucionRegreso(final ArrayList<DesempenoDomiciliarioDAO.Salida> salidas) {
		final String[] rangos = { "0 a 5", "6 a 10", "11 a 15", "16 a 30", "31 a 60", "mas de 60" };
		final int[] cuenta = new int[rangos.length];
		for (final DesempenoDomiciliarioDAO.Salida s : salidas) {
			if (!"OK".equals(s.estadoRegreso)) {
				continue;
			}
			final int m = s.minutosRegreso;
			if (m <= 5) {
				cuenta[0]++;
			} else if (m <= 10) {
				cuenta[1]++;
			} else if (m <= 15) {
				cuenta[2]++;
			} else if (m <= 30) {
				cuenta[3]++;
			} else if (m <= 60) {
				cuenta[4]++;
			} else {
				cuenta[5]++;
			}
		}
		//Los tres primeros rangos estan dentro del limite de alerta.
		return (aBarras(rangos, cuenta, 2));
	}

	/** Las barras, diciendo cual es el ultimo rango que todavia esta bien. */
	@SuppressWarnings("unchecked")
	private static JSONArray aBarras(final String[] rangos, final int[] cuenta, final int ultimoBueno) {
		final JSONArray lista = new JSONArray();
		for (int i = 0; i < rangos.length; i++) {
			final JSONObject o = new JSONObject();
			o.put("rango", rangos[i]);
			o.put("valor", cuenta[i]);
			o.put("bueno", i <= ultimoBueno);
			lista.add(o);
		}
		return (lista);
	}

	@SuppressWarnings("unchecked")
	private static JSONArray porDia(final ArrayList<DesempenoDomiciliarioDAO.Entrega> entregas) {
		//LinkedHashMap para que los dias salgan en el orden en que llegaron,
		//que ya viene ordenado por fecha desde la consulta.
		final Map<String, int[]> dias = new LinkedHashMap<String, int[]>();
		//Los pedidos del dia se cuentan DISTINTOS, con la misma regla del total general.
		//
		//Este era el numero que el domiciliario veia inflado en su aplicacion. El total ya contaba
		//pedidos distintos (arriba, con pedidosDistintos), pero el detalle dia por dia sumaba una
		//unidad por cada renglon de despacho_real_det: un pedido que salio dos veces -salio, se
		//devolvio sin entregar y volvio a salir- aparecia dos veces ese dia. Por eso la app
		//mostraba mas domicilios que la hoja de liquidacion y el reclamo parecia tener razon.
		//Medido en noviembre de 2026: 409 pedidos repetidos en las once tiendas, 456 domicilios
		//contados de mas.
		//
		//La llave lleva la tienda por lo mismo que el total: los idpedidotienda se repiten entre
		//tiendas y este metodo tambien arma el consolidado de varias.
		//
		//Los tiempos (medibles, a_tiempo, promedio_calle) siguen yendo por RENGLON y no por pedido
		//distinto, igual que en el total: si le toco volver a salir, las dos salidas gastaron
		//calle y las dos cuentan para el tiempo. Lo que no se puede es abonarle dos domicilios.
		final Map<String, java.util.HashSet<String>> pedidosDelDia =
				new LinkedHashMap<String, java.util.HashSet<String>>();
		for (final DesempenoDomiciliarioDAO.Entrega e : entregas) {
			int[] d = dias.get(e.fecha);
			if (d == null) {
				//d[0] quedo sin usar: era el conteo por renglon que ahora sale de pedidosDelDia.
				//Se deja el tamano para no renumerar d[1], d[2] y d[3].
				d = new int[4];
				dias.put(e.fecha, d);
				pedidosDelDia.put(e.fecha, new java.util.HashSet<String>());
			}
			pedidosDelDia.get(e.fecha).add(e.idTienda + "-" + e.idPedido);
			if (e.medible) {
				d[1]++;
				if (e.minutosTotal <= e.prometido) {
					d[2]++;
				}
				if (e.minutosCalle >= 0) {
					d[3] = d[3] + e.minutosCalle;
				}
			}
		}
		final ArrayList<String> fechas = new ArrayList<String>(dias.keySet());
		Collections.sort(fechas);
		final JSONArray lista = new JSONArray();
		for (final String fecha : fechas) {
			final int[] d = dias.get(fecha);
			final JSONObject o = new JSONObject();
			o.put("fecha", fecha);
			o.put("pedidos", pedidosDelDia.get(fecha).size());
			o.put("medibles", d[1]);
			o.put("a_tiempo", d[2]);
			o.put("porcentaje", d[1] > 0 ? redondear(d[2] * 100.0 / d[1], 1) : 0);
			o.put("promedio_calle", d[1] > 0 ? redondear((double) d[3] / d[1], 1) : 0);
			lista.add(o);
		}
		return (lista);
	}

	/** Las quince entregas que mas se pasaron, para poder ir a mirarlas. */
	@SuppressWarnings("unchecked")
	private static JSONArray peoresEntregas(final ArrayList<DesempenoDomiciliarioDAO.Entrega> entregas) {
		final ArrayList<DesempenoDomiciliarioDAO.Entrega> tarde =
				new ArrayList<DesempenoDomiciliarioDAO.Entrega>();
		for (final DesempenoDomiciliarioDAO.Entrega e : entregas) {
			if (e.medible && e.minutosTotal > e.prometido) {
				tarde.add(e);
			}
		}
		Collections.sort(tarde, new java.util.Comparator<DesempenoDomiciliarioDAO.Entrega>() {
			public int compare(final DesempenoDomiciliarioDAO.Entrega a,
					final DesempenoDomiciliarioDAO.Entrega b) {
				return ((b.minutosTotal - b.prometido) - (a.minutosTotal - a.prometido));
			}
		});
		final JSONArray lista = new JSONArray();
		for (int i = 0; i < tarde.size() && i < 15; i++) {
			final DesempenoDomiciliarioDAO.Entrega e = tarde.get(i);
			final JSONObject o = new JSONObject();
			o.put("tienda", e.tienda);
			o.put("fecha", e.fecha);
			o.put("idpedido", e.idPedido);
			o.put("prometido", e.prometido);
			o.put("minutos", e.minutosTotal);
			o.put("exceso", e.minutosTotal - e.prometido);
			o.put("calle", e.minutosCalle);
			lista.add(o);
		}
		return (lista);
	}

	// =======================================================================
	// Plomeria
	// =======================================================================

	private static double promedio(final ArrayList<Integer> valores) {
		if (valores.isEmpty()) {
			return (0);
		}
		long suma = 0;
		for (final Integer v : valores) {
			suma = suma + v.intValue();
		}
		return (redondear((double) suma / valores.size(), 1));
	}

	/**
	 * La mediana. Se muestra al lado del promedio a proposito: cuando las dos
	 * se separan mucho es que hay unos pocos casos extremos estirando el
	 * promedio, y conviene mirar el detalle antes de sacar conclusiones.
	 */
	private static int mediana(final ArrayList<Integer> valores) {
		if (valores.isEmpty()) {
			return (0);
		}
		final ArrayList<Integer> copia = new ArrayList<Integer>(valores);
		Collections.sort(copia);
		return (copia.get(copia.size() / 2).intValue());
	}

	private static double redondear(final double valor, final int decimales) {
		double factor = 1;
		for (int i = 0; i < decimales; i++) {
			factor = factor * 10;
		}
		return (Math.round(valor * factor) / factor);
	}
}
