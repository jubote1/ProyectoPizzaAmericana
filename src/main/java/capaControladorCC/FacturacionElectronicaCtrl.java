package capaControladorCC;

import java.util.ArrayList;
import java.util.Map;

import org.json.simple.JSONArray;
import org.json.simple.JSONObject;

import capaDAOCC.FacturacionElectronicaDAO;
import capaDAOCC.FacturacionElectronicaDAO.Cifras;
import capaDAOCC.FacturacionElectronicaDAO.NotaDetalle;
import capaDAOCC.FacturacionElectronicaDAO.ResumenTienda;
import capaDAOCC.TiendaDAO;
import capaModeloCC.Tienda;

/**
 * El reporte mensual de facturacion electronica: por tienda, cuanto se facturo, cuantas notas credito hubo y cual es
 * el neto facturado, para conciliar contra lo que tiene la contadora.
 *
 * Todo sale del datamart (ver FacturacionElectronicaDAO). Si la replica no ha copiado todos los dias del mes de una
 * tienda, el reporte lo dice con "dias_con_datos": un mes que parece completo y no lo es seria peor que no tener
 * reporte.
 */
public class FacturacionElectronicaCtrl {

	/**
	 * @param mes yyyy-MM
	 * @param dia hasta que dia del mes (corte); 0 para el mes completo
	 */
	public static String consultar(final String mes, final int dia) {
		final JSONObject respuesta = new JSONObject();
		if (!mesValido(mes)) {
			respuesta.put("error", "Mes invalido: use el formato aaaa-mm");
			return respuesta.toJSONString();
		}
		final String desde = mes + "-01";
		final int diasDelMes = diasDelMes(mes);
		// El ultimo dia REAL del mes: con un "-31" fijo, en los meses de 30 MySQL rechaza la comparacion contra
		// replica_log.fecha_datos (DATE) y el reporte marcaba todos los dias "sin datos".
		final String hasta = corte(mes, dia);
		final int diaCorte = Integer.parseInt(hasta.substring(8));
		// Dias que se esperan ya replicados: el mes completo, o hasta AYER si es el mes en curso (el de hoy
		// se copia esta noche, no es un hueco).
		final java.time.YearMonth ym = java.time.YearMonth.of(Integer.parseInt(mes.substring(0, 4)),
				Integer.parseInt(mes.substring(5, 7)));
		final java.time.LocalDate ayer = java.time.LocalDate.now().minusDays(1);
		final int diasEsperados = Math.min(diaCorte, ym.isAfter(java.time.YearMonth.from(ayer)) ? 0
				: (ym.equals(java.time.YearMonth.from(ayer)) ? ayer.getDayOfMonth() : diasDelMes));
		final Map<Integer, ResumenTienda> resumen = FacturacionElectronicaDAO.resumen(desde, hasta);
		if (resumen == null) {
			respuesta.put("error", "No se pudo consultar el datamart. Si la tabla factura_electronica_generada no existe, "
					+ "falta correr la migracion 2026_10_06_02_datamart_facturacion.sql.");
			return respuesta.toJSONString();
		}
		final ArrayList<Tienda> tiendas = TiendaDAO.obtenerTiendas();
		final JSONArray filas = new JSONArray();
		final Cifras totalFact = new Cifras();
		final Cifras totalNotas = new Cifras();
		final Cifras totalOtros = new Cifras();
		int sinCobertura = 0;
		for (final Tienda t : tiendas) {
			final ResumenTienda r = resumen.containsKey(Integer.valueOf(t.getIdTienda()))
					? resumen.get(Integer.valueOf(t.getIdTienda()))
					: new ResumenTienda();
			final JSONObject f = new JSONObject();
			f.put("idtienda", t.getIdTienda());
			f.put("nombre", t.getNombreTienda());
			f.put("nombre_contador", nombreParaContador(tiendas, t.getIdTienda()));
			f.put("orden", new ArrayList<Integer>(ordenContador(tiendas)).indexOf(Integer.valueOf(t.getIdTienda())));
			f.put("facturas", cifras(r.facturas));
			f.put("notas", cifras(r.notas));
			f.put("otros_meses", cifras(r.deOtrosMeses));
			f.put("neto_base", r.facturas.base - r.notas.base);
			f.put("neto_impuesto", r.facturas.impuesto - r.notas.impuesto);
			f.put("neto_total", r.facturas.total - r.notas.total);
			f.put("facturas_no_aceptadas", r.facturasNoAceptadas);
			f.put("notas_no_aceptadas", r.notasNoAceptadas);
			f.put("dias_con_datos", r.diasConDatos);
			// Los dias que faltan, nombrados: "26/31" no dice cual, y ese dato es lo que permite arreglarlo.
			final JSONArray faltan = new JSONArray();
			for (int n = 1; n <= diasEsperados; n++) {
				final String fecha = mes + "-" + (n < 10 ? "0" : "") + n;
				if (!r.diasCubiertos.contains(fecha)) {
					faltan.add(fecha);
				}
			}
			f.put("dias_faltantes", faltan);
			f.put("atrasadas_cantidad", r.atrasadas.cantidad);
			f.put("atrasadas_total", r.atrasadas.total);
			f.put("atrasadas_desde", r.atrasadasDesde);
			f.put("atrasadas_hasta", r.atrasadasHasta);
			f.put("despues_cierre_cantidad", r.despuesDelCierre.cantidad);
			f.put("despues_cierre_total", r.despuesDelCierre.total);
			f.put("despues_cierre_desde", r.despuesDelCierreDesde);
			f.put("despues_cierre_hasta", r.despuesDelCierreHasta);
			filas.add(f);
			if (!faltan.isEmpty()) {
				sinCobertura++;
			}
			sumar(totalFact, r.facturas);
			sumar(totalNotas, r.notas);
			sumar(totalOtros, r.deOtrosMeses);
		}
		respuesta.put("mes", mes);
		respuesta.put("dias_del_mes", diasDelMes);
		respuesta.put("desde", desde);
		respuesta.put("hasta", hasta);
		respuesta.put("tiendas", filas);
		respuesta.put("tiendas_sin_cobertura_completa", sinCobertura);
		final JSONObject totales = new JSONObject();
		totales.put("facturas", cifras(totalFact));
		totales.put("notas", cifras(totalNotas));
		totales.put("otros_meses", cifras(totalOtros));
		totales.put("neto_base", totalFact.base - totalNotas.base);
		totales.put("neto_impuesto", totalFact.impuesto - totalNotas.impuesto);
		totales.put("neto_total", totalFact.total - totalNotas.total);
		respuesta.put("totales", totales);

		// Las notas credito una por una, con la fecha de la factura que anulan: las de facturas de meses
		// anteriores son las que mas explican una diferencia contra el contador.
		final JSONArray notas = new JSONArray();
		for (final NotaDetalle n : FacturacionElectronicaDAO.notasDelMes(desde, hasta)) {
			final JSONObject o = new JSONObject();
			o.put("tienda", nombreTienda(tiendas, n.idTienda));
			o.put("fecha", n.fecha);
			o.put("hora", n.hora);
			o.put("nota", n.documentoNota);
			o.put("factura", n.documentoFactura);
			o.put("fecha_factura", n.fechaFactura);
			o.put("pedido", n.idPedidoTienda);
			o.put("motivo", n.motivo);
			o.put("total", n.total);
			o.put("factura_de_otro_mes", n.fechaFactura.length() > 0 && !n.fechaFactura.startsWith(mes));
			notas.add(o);
		}
		respuesta.put("notas_detalle", notas);
		return respuesta.toJSONString();
	}

	/** El orden en que el contador recibe las tiendas; las que no esten aqui van al final. */
	private static final int[] ORDEN_CONTADOR = { 1, 7, 2, 5, 8, 4, 3, 9, 10, 11, 13 };

	/** Nombre del archivo que se descarga, sin extension. */
	public static String nombreResumenContador(final String mes, final int idTienda, final int dia) {
		if (!mesValido(mes)) {
			return "RESUMEN VENTAS";
		}
		String nombre = "RESUMEN VENTAS " + nombreMes(mes).toUpperCase() + " " + mes.substring(0, 4);
		if (Integer.parseInt(corte(mes, dia).substring(8)) < diasDelMes(mes)) {
			nombre += " AL " + Integer.parseInt(corte(mes, dia).substring(8));
		}
		if (idTienda > 0) {
			nombre += " - " + nombreTienda(TiendaDAO.obtenerTiendas(), idTienda).replaceAll("[^A-Za-z0-9 ]", "");
		}
		return nombre;
	}

	/**
	 * El Excel para el contador: el neto facturado (facturas aceptadas menos notas credito) de cada tienda.
	 *
	 * @param idTienda 0 para todas las tiendas con total
	 * @param conDian  true para usar las cifras del archivo de la DIAN que se haya cargado, en vez de las del sistema
	 * @return el xlsx, o null si no hay nada que exportar o no se pudo consultar
	 */
	public static byte[] resumenContador(final String mes, final int idTienda, final boolean conDian, final int dia) {
		if (!mesValido(mes)) {
			return null;
		}
		if (conDian) {
			return resumenContadorDian(mes, idTienda, dia);
		}
		final Map<Integer, ResumenTienda> resumen = FacturacionElectronicaDAO.resumen(mes + "-01", corte(mes, dia));
		if (resumen == null) {
			return null;
		}
		final ArrayList<Tienda> tiendas = TiendaDAO.obtenerTiendas();
		final java.util.LinkedHashSet<Integer> orden = ordenContador(tiendas);
		final ArrayList<ResumenContadorXlsx.Cuadro> cuadros = new ArrayList<ResumenContadorXlsx.Cuadro>();
		for (final Integer id : orden) {
			final ResumenTienda r = resumen.get(id);
			if (r == null || (idTienda > 0 && id.intValue() != idTienda)
					|| (r.facturas.cantidad == 0 && r.notas.cantidad == 0)) {
				continue;
			}
			cuadros.add(new ResumenContadorXlsx.Cuadro(nombreParaContador(tiendas, id.intValue()),
					r.facturas.total - r.notas.total));
		}
		if (cuadros.isEmpty()) {
			return null;
		}
		// Del mes en curso solo hay datos hasta ayer, y el encabezado lo dice.
		final java.time.LocalDate ayer = java.time.LocalDate.now().minusDays(1);
		final boolean enCurso = java.time.YearMonth.parse(mes).equals(java.time.YearMonth.from(ayer));
		final int ultimo = Math.min(Integer.parseInt(corte(mes, dia).substring(8)),
				enCurso ? ayer.getDayOfMonth() : diasDelMes(mes));
		final String etiqueta = " " + nombreMes(mes) + " " + mes.substring(0, 4);
		try {
			return ResumenContadorXlsx.generar(cuadros, "1" + etiqueta + " - " + ultimo + etiqueta, idTienda <= 0);
		} catch (final java.io.IOException e) {
			org.apache.log4j.Logger.getLogger("log_file").error("resumenContador: " + e);
			return null;
		}
	}

	/** El mismo Excel, con el neto que dice el archivo de la DIAN. */
	private static byte[] resumenContadorDian(final String mes, final int idTienda, final int dia) {
		try {
			final capaDAOCC.FacturacionErroresDAO.Cruce cruce = capaDAOCC.FacturacionErroresDAO
					.cruzar(mes + "-01", corte(mes, dia));
			if (cruce.desde.isEmpty()) {
				return null;
			}
			final ArrayList<Tienda> tiendas = TiendaDAO.obtenerTiendas();
			final ArrayList<ResumenContadorXlsx.Cuadro> cuadros = new ArrayList<ResumenContadorXlsx.Cuadro>();
			final java.util.LinkedHashSet<Integer> orden = ordenContador(tiendas);
			// Las notas credito que no se pudieron asignar van en su propio cuadro, para que el total cuadre.
			orden.add(Integer.valueOf(0));
			for (final Integer id : orden) {
				final capaDAOCC.FacturacionErroresDAO.CruceTienda c = cruce.tiendas.get(id);
				if (c == null || (idTienda > 0 && id.intValue() != idTienda)) {
					continue;
				}
				cuadros.add(new ResumenContadorXlsx.Cuadro(id.intValue() == 0 ? "- Notas credito sin tienda"
						: nombreParaContador(tiendas, id.intValue()), c.netoDian));
			}
			if (cuadros.isEmpty()) {
				return null;
			}
			final String etiqueta = " " + nombreMes(mes) + " " + mes.substring(0, 4);
			return ResumenContadorXlsx.generar(cuadros, Integer.parseInt(cruce.desde.substring(8)) + etiqueta + " - "
					+ Integer.parseInt(cruce.hasta.substring(8)) + etiqueta, idTienda <= 0);
		} catch (final Exception e) {
			org.apache.log4j.Logger.getLogger("log_file").error("resumenContadorDian: " + e);
			return null;
		}
	}

	private static java.util.LinkedHashSet<Integer> ordenContador(final ArrayList<Tienda> tiendas) {
		final java.util.LinkedHashSet<Integer> orden = new java.util.LinkedHashSet<Integer>();
		for (final int id : ORDEN_CONTADOR) {
			orden.add(Integer.valueOf(id));
		}
		for (final Tienda t : tiendas) {
			orden.add(Integer.valueOf(t.getIdTienda()));
		}
		return orden;
	}

	/** El ultimo dia que se consulta: el dia pedido, o el fin del mes si no se pidio o se pasa. */
	static String corte(final String mes, final int dia) {
		final int ultimo = diasDelMes(mes);
		final int d = dia > 0 && dia < ultimo ? dia : ultimo;
		return mes + "-" + (d < 10 ? "0" : "") + d;
	}

	/** El contador conoce tres tiendas por otro nombre del que tienen en el sistema. */
	private static String nombreParaContador(final ArrayList<Tienda> tiendas, final int idTienda) {
		if (idTienda == 4) {
			return "La 80";
		}
		if (idTienda == 3) {
			return "La America";
		}
		if (idTienda == 11) {
			return "Piloto";
		}
		return nombreTienda(tiendas, idTienda);
	}

	private static String nombreMes(final String mes) {
		final String[] meses = { "Enero", "Febrero", "Marzo", "Abril", "Mayo", "Junio", "Julio", "Agosto",
				"Septiembre", "Octubre", "Noviembre", "Diciembre" };
		return meses[Integer.parseInt(mes.substring(5, 7)) - 1];
	}

	/** El CSV del mes con todos los documentos, separado por punto y coma para que Excel en espanol lo abra bien. */
	public static String csv(final String mes, final int dia) {
		if (!mesValido(mes)) {
			return "Mes invalido";
		}
		final ArrayList<Tienda> tiendas = TiendaDAO.obtenerTiendas();
		final StringBuilder sb = new StringBuilder();
		boolean primera = true;
		for (final String[] fila : FacturacionElectronicaDAO.documentosDelMes(mes + "-01", corte(mes, dia))) {
			for (int i = 0; i < fila.length; i++) {
				String celda = fila[i] == null ? "" : fila[i];
				// La columna idtienda sale con el nombre de la tienda.
				if (!primera && i == 1) {
					try {
						celda = nombreTienda(tiendas, Integer.parseInt(celda));
					} catch (final Exception e) {
						// Se deja el numero.
					}
				}
				if (i > 0) {
					sb.append(';');
				}
				sb.append('"').append(celda.replace("\"", "\"\"")).append('"');
			}
			sb.append("\r\n");
			primera = false;
		}
		return sb.toString();
	}

	private static JSONObject cifras(final Cifras c) {
		final JSONObject o = new JSONObject();
		o.put("cantidad", c.cantidad);
		o.put("base", c.base);
		o.put("impuesto", c.impuesto);
		o.put("total", c.total);
		o.put("sin_valor", c.sinValor);
		return o;
	}

	private static void sumar(final Cifras destino, final Cifras c) {
		destino.cantidad += c.cantidad;
		destino.base += c.base;
		destino.impuesto += c.impuesto;
		destino.total += c.total;
		destino.sinValor += c.sinValor;
	}

	static String nombreTienda(final ArrayList<Tienda> tiendas, final int idTienda) {
		for (final Tienda t : tiendas) {
			if (t.getIdTienda() == idTienda) {
				return t.getNombreTienda();
			}
		}
		return String.valueOf(idTienda);
	}

	static boolean mesValido(final String mes) {
		return mes != null && mes.matches("^[0-9]{4}-(0[1-9]|1[0-2])$");
	}

	static int diasDelMes(final String mes) {
		return java.time.YearMonth.of(Integer.parseInt(mes.substring(0, 4)), Integer.parseInt(mes.substring(5, 7)))
				.lengthOfMonth();
	}
}
