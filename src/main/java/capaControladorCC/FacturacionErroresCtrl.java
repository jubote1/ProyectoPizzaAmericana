package capaControladorCC;

import java.io.File;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.apache.log4j.Logger;
import org.json.simple.JSONArray;
import org.json.simple.JSONObject;

import capaDAOCC.FacturacionElectronicaDAO;
import capaDAOCC.FacturacionElectronicaDAO.ResumenTienda;
import capaDAOCC.FacturacionErroresDAO;
import capaDAOCC.FacturacionErroresDAO.Cruce;
import capaDAOCC.FacturacionErroresDAO.CruceTienda;
import capaDAOCC.TiendaDAO;
import capaModeloCC.Tienda;

/** Cruce de la facturacion contra la DIAN, y el tramite de los errores de facturacion. */
public final class FacturacionErroresCtrl {

	private static final Logger logger = Logger.getLogger("log_file");

	private static final String FALTA_SQL = "No se pudo consultar. Si las tablas no existen, falta correr "
			+ "sql/2026_12_14_01_facturacion_errores.sql en el central.";

	private FacturacionErroresCtrl() {
	}

	/** Lee el archivo de la DIAN y lo deja cargado. */
	public static String cargarArchivoDian(final File archivo, final String usuario) {
		final JSONObject r = new JSONObject();
		final List<ArchivoDianLector.Documento> documentos;
		try {
			documentos = ArchivoDianLector.leer(archivo);
		} catch (final Exception e) {
			logger.info("cargarArchivoDian: " + e);
			return error(e instanceof java.io.IOException && e.getMessage() != null ? e.getMessage()
					: "No se pudo leer el archivo. Debe ser el Excel (.xlsx) que se descarga de la DIAN.");
		}
		if (documentos.isEmpty()) {
			return error("El archivo no trae facturas ni notas credito emitidas.");
		}
		try {
			FacturacionErroresDAO.guardarDocumentosDian(documentos, usuario);
		} catch (final SQLException e) {
			logger.error("cargarArchivoDian: " + e);
			return error(FALTA_SQL);
		}
		String desde = documentos.get(0).fecha;
		String hasta = desde;
		int facturas = 0;
		for (final ArchivoDianLector.Documento d : documentos) {
			desde = d.fecha.compareTo(desde) < 0 ? d.fecha : desde;
			hasta = d.fecha.compareTo(hasta) > 0 ? d.fecha : hasta;
			facturas += "FE".equals(d.tipo) ? 1 : 0;
		}
		r.put("facturas", facturas);
		r.put("notas", documentos.size() - facturas);
		r.put("desde", desde);
		r.put("hasta", hasta);
		return r.toJSONString();
	}

	/** El cruce del mes y la lista de errores por tramitar. */
	/**
	 * @param anteriores true para sumar a la lista lo que quedo sin cerrar de meses pasados
	 */
	public static String consultar(final String mes, final int dia, final boolean anteriores) {
		if (!FacturacionElectronicaCtrl.mesValido(mes)) {
			return error("Mes invalido: use el formato aaaa-mm");
		}
		final String desde = mes + "-01";
		final String hasta = FacturacionElectronicaCtrl.corte(mes, dia);
		try {
			final Cruce cruce = FacturacionErroresDAO.cruzar(desde, hasta);
			final List<FacturacionErroresDAO.Error> errores = new ArrayList<FacturacionErroresDAO.Error>();
			errores.addAll(FacturacionErroresDAO.pendientes(desde, hasta));
			errores.addAll(cruce.diferencias);
			FacturacionErroresDAO.anotarTramite(errores);
			final String inicio = inicioControl();
			if (anteriores && inicio.compareTo(desde) < 0) {
				final String vispera = java.time.LocalDate.parse(desde).minusDays(1).toString();
				final List<FacturacionErroresDAO.Error> previos = new ArrayList<FacturacionErroresDAO.Error>();
				previos.addAll(FacturacionErroresDAO.pendientes(inicio, vispera));
				previos.addAll(FacturacionErroresDAO.cruzar(inicio, vispera).diferencias);
				FacturacionErroresDAO.anotarTramite(previos);
				int posicion = 0;
				for (final FacturacionErroresDAO.Error e : previos) {
					// De los meses pasados solo interesa lo que todavia no se ha decidido o terminado.
					if (!"RESUELTO".equals(e.estado) && !"NO_APLICA".equals(e.estado)) {
						errores.add(posicion++, e);
					}
				}
			}

			// Lo anterior al inicio del control ya se concilio a mano con el contador: no se pide decidirlo.
			for (final java.util.Iterator<FacturacionErroresDAO.Error> i = errores.iterator(); i.hasNext();) {
				if (i.next().fecha.compareTo(inicio) < 0) {
					i.remove();
				}
			}

			final ArrayList<Tienda> tiendas = TiendaDAO.obtenerTiendas();
			final JSONObject r = new JSONObject();
			r.put("mes", mes);
			r.put("conciliado", hasta.compareTo(inicio) < 0);
			r.put("control_desde", inicio);
			final JSONObject dian = new JSONObject();
			dian.put("cargado", !cruce.desde.isEmpty());
			dian.put("desde", cruce.desde);
			dian.put("hasta", cruce.hasta);
			dian.put("cargado_en", cruce.cargadoEn);
			final JSONArray filas = new JSONArray();
			if (!cruce.desde.isEmpty()) {
				// El sistema se suma en las mismas fechas que cubre el archivo, para comparar lo comparable.
				final Map<Integer, ResumenTienda> sistema = FacturacionElectronicaDAO.resumen(cruce.desde,
						cruce.hasta);
				if (sistema == null) {
					return error(FALTA_SQL);
				}
				final java.util.TreeSet<Integer> ids = new java.util.TreeSet<Integer>(cruce.tiendas.keySet());
				ids.addAll(sistema.keySet());
				for (final Integer id : ids) {
					final CruceTienda d = cruce.tiendas.containsKey(id) ? cruce.tiendas.get(id) : new CruceTienda();
					final ResumenTienda s = sistema.containsKey(id) ? sistema.get(id) : new ResumenTienda();
					final double netoSistema = s.facturas.total - s.notas.total;
					if (d.facturasDian == 0 && d.notasDian == 0 && s.facturas.cantidad == 0 && s.notas.cantidad == 0) {
						continue;
					}
					final JSONObject f = new JSONObject();
					f.put("nombre", id.intValue() == 0 ? "Notas credito sin tienda identificada"
							: FacturacionElectronicaCtrl.nombreTienda(tiendas, id.intValue()));
					f.put("facturas_sistema", s.facturas.cantidad);
					f.put("facturas_dian", d.facturasDian);
					f.put("neto_sistema", netoSistema);
					f.put("neto_dian", d.netoDian);
					filas.add(f);
				}
			}
			dian.put("tiendas", filas);
			r.put("dian", dian);

			final JSONArray lista = new JSONArray();
			for (final FacturacionErroresDAO.Error e : errores) {
				final JSONObject o = new JSONObject();
				o.put("clave", e.clave);
				o.put("tipo", e.tipo);
				o.put("idtienda", e.idTienda);
				o.put("tienda", e.idTienda == 0 ? "" : FacturacionElectronicaCtrl.nombreTienda(tiendas, e.idTienda));
				o.put("referencia", e.referencia);
				o.put("fecha", e.fecha);
				o.put("valor_sistema", e.valorSistema);
				o.put("valor_dian", e.valorDian);
				o.put("detalle", e.detalle);
				o.put("pedido", e.idPedidoTienda);
				o.put("reintentable", e.reintentable);
				o.put("estado", e.estado);
				o.put("nota", e.nota);
				o.put("usuario", e.usuario);
				lista.add(o);
			}
			r.put("errores", lista);
			return r.toJSONString();
		} catch (final SQLException e) {
			logger.error("FacturacionErroresCtrl.consultar: " + e);
			return error(FALTA_SQL);
		}
	}

	/** Desde cuando se controlan los errores (FACTELECDESDE): lo anterior ya se concilio a mano. */
	private static String inicioControl() {
		final String v = capaDAOCC.ParametrosDAO.retornarValorAlfanumerico("FACTELECDESDE");
		return v != null && v.trim().matches("^\\d{4}-\\d{2}-\\d{2}$") ? v.trim() : "2026-11-01";
	}

	public static String guardarTramite(final String[] claves, final String estado, final String nota,
			final String usuario) {
		if (claves == null || claves.length == 0) {
			return error("No hay errores seleccionados.");
		}
		for (final String clave : claves) {
			if (!clave.matches("^(PEDIDO:[0-9]+:[0-9]+|DIAN:[A-Za-z0-9\\-]{8,140})$")) {
				return error("Error no reconocido.");
			}
		}
		if (estado == null || !estado.matches("^(PENDIENTE|EN_TRAMITE|RESUELTO|NO_APLICA)$")) {
			return error("Estado no valido.");
		}
		final String texto = nota == null ? "" : nota.trim();
		if (("RESUELTO".equals(estado) || "NO_APLICA".equals(estado)) && texto.isEmpty()) {
			return error("Para cerrar un error escriba en la nota que se hizo.");
		}
		try {
			FacturacionErroresDAO.guardarTramite(java.util.Arrays.asList(claves), estado,
					texto.length() > 500 ? texto.substring(0, 500) : texto, usuario);
		} catch (final SQLException e) {
			logger.error("guardarTramite: " + e);
			return error(FALTA_SQL);
		}
		return "{\"ok\":true}";
	}

	/** Manda el pedido otra vez a la cola de facturacion de su tienda. */
	public static String reintentar(final int idTienda, final int idPedidoTienda, final String usuario) {
		try {
			final FacturacionErroresDAO.Error e = FacturacionErroresDAO.pendiente(idTienda, idPedidoTienda);
			if (e == null) {
				return error("Ese pedido no esta en la lista de pendientes.");
			}
			if (!e.reintentable) {
				return error("Ese pedido pudo haber quedado facturado en el proveedor: reviselo alla antes, "
						+ "para no facturarlo dos veces.");
			}
			String hosbd = "";
			for (final Tienda t : TiendaDAO.obtenerTiendas()) {
				if (t.getIdTienda() == idTienda) {
					hosbd = t.getHosbd();
				}
			}
			if (hosbd == null || hosbd.trim().isEmpty()) {
				return error("La tienda no tiene servidor configurado.");
			}
			final String problema = FacturacionErroresDAO.encolarEnTienda(hosbd.trim(), idPedidoTienda);
			if (!problema.isEmpty()) {
				return error(problema);
			}
			logger.info("Reintento de facturacion: tienda " + idTienda + " pedido " + idPedidoTienda + " por "
					+ usuario);
			FacturacionErroresDAO.guardarTramite(java.util.Collections.singletonList(e.clave), "EN_TRAMITE",
					"Enviado a facturar de nuevo el " + java.time.LocalDate.now(), usuario);
			return "{\"ok\":true}";
		} catch (final SQLException ex) {
			logger.error("reintentar: " + ex);
			return error(FALTA_SQL);
		}
	}

	static String error(final String mensaje) {
		final JSONObject r = new JSONObject();
		r.put("error", mensaje);
		return r.toJSONString();
	}
}
