package capaDAOCC;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.apache.log4j.Logger;

import capaControladorCC.ArchivoDianLector.Documento;
import conexionCC.ConexionBaseDatos;

/**
 * El cruce de la facturacion electronica contra el archivo de la DIAN y los errores por tramitar. Todo en el DATAMART.
 *
 * Tablas: ver sql/2026_12_14_01_facturacion_errores.sql.
 */
public class FacturacionErroresDAO {

	private static final Logger logger = Logger.getLogger("log_file");

	/** Valor de una factura f, con respaldo en el total del pedido p (igual que FacturacionElectronicaDAO). */
	private static final String TOTAL_FACTURA = "COALESCE(f.valor_total, NULLIF(p.total_neto, 0))";

	/** Un error que alguien tiene que mirar. */
	public static class Error {
		public String clave;
		/** SIN_FACTURA, FALTA_EN_SISTEMA, NO_ACEPTADA, SOBRA_EN_SISTEMA, VALOR_DISTINTO */
		public String tipo;
		public int idTienda;
		public String referencia = "";
		public String fecha = "";
		public Double valorSistema;
		public Double valorDian;
		public String detalle = "";
		public int idPedidoTienda;
		public boolean reintentable;
		public String estado = "PENDIENTE";
		public String nota = "";
		public String usuario = "";
	}

	/** Lo que dice la DIAN y lo que dice el sistema de una tienda en el mes (facturas menos notas credito). */
	public static class CruceTienda {
		public int facturasDian;
		public int notasDian;
		public double netoDian;
	}

	public static class Cruce {
		/** Fechas que cubre el archivo cargado para ese mes; "" si no se ha cargado nada. */
		public String desde = "";
		public String hasta = "";
		public String cargadoEn = "";
		/** idtienda -> cifras de la DIAN; 0 = notas credito que no se pudieron asignar a una tienda. */
		public Map<Integer, CruceTienda> tiendas = new LinkedHashMap<Integer, CruceTienda>();
		public List<Error> diferencias = new ArrayList<Error>();
	}

	private static Connection conexion() throws SQLException {
		final Connection cn = new ConexionBaseDatos().obtenerConexionBDDatamartLocal();
		if (cn == null) {
			throw new SQLException("No hay conexion con el datamart");
		}
		return cn;
	}

	/** Reemplaza lo cargado entre la primera y la ultima fecha del archivo. */
	public static void guardarDocumentosDian(final List<Documento> documentos, final String usuario)
			throws SQLException {
		String desde = null;
		String hasta = null;
		for (final Documento d : documentos) {
			if (desde == null || d.fecha.compareTo(desde) < 0) {
				desde = d.fecha;
			}
			if (hasta == null || d.fecha.compareTo(hasta) > 0) {
				hasta = d.fecha;
			}
		}
		if (desde == null) {
			return;
		}
		try (Connection cn = conexion()) {
			cn.setAutoCommit(false);
			try {
				try (PreparedStatement ps = cn
						.prepareStatement("DELETE FROM dian_documento WHERE fecha_emision BETWEEN ? AND ?")) {
					ps.setString(1, desde);
					ps.setString(2, hasta);
					ps.executeUpdate();
				}
				try (PreparedStatement ps = cn.prepareStatement("REPLACE INTO dian_documento "
						+ "(cufe, tipo, prefijo, folio, fecha_emision, total, usuario) VALUES (?, ?, ?, ?, ?, ?, ?)")) {
					int enLote = 0;
					for (final Documento d : documentos) {
						ps.setString(1, d.cufe);
						ps.setString(2, d.tipo);
						ps.setString(3, d.prefijo);
						ps.setString(4, d.folio);
						ps.setString(5, d.fecha);
						ps.setDouble(6, d.total);
						ps.setString(7, usuario);
						ps.addBatch();
						if (++enLote % 1000 == 0) {
							ps.executeBatch();
						}
					}
					ps.executeBatch();
				}
				cn.commit();
			} catch (final SQLException e) {
				cn.rollback();
				throw e;
			}
		}
	}

	/**
	 * @param desde yyyy-MM-dd primer dia del mes
	 * @param hasta yyyy-MM-dd ultimo dia del mes
	 */
	public static Cruce cruzar(final String desde, final String hasta) throws SQLException {
		final Cruce cruce = new Cruce();
		try (Connection cn = conexion()) {
			try (PreparedStatement ps = cn.prepareStatement("SELECT MIN(fecha_emision), MAX(fecha_emision), "
					+ "MAX(cargado_en) FROM dian_documento WHERE fecha_emision BETWEEN ? AND ?")) {
				ps.setString(1, desde);
				ps.setString(2, hasta);
				try (ResultSet rs = ps.executeQuery()) {
					if (!rs.next() || rs.getString(1) == null) {
						return cruce;
					}
					cruce.desde = rs.getString(1);
					cruce.hasta = rs.getString(2);
					cruce.cargadoEn = rs.getString(3);
				}
			}
			final Map<String, Integer> prefijos = tiendaPorPrefijo(cn, desde, hasta);
			cruzarDesdeDian(cn, cruce, prefijos, "FE",
					"SELECT d.cufe, d.prefijo, d.folio, d.fecha_emision, d.total, f.idtienda, f.validacion_dian, "
							+ TOTAL_FACTURA + " valor, f.idpedidotienda FROM dian_documento d "
							+ "LEFT JOIN factura_electronica_generada f ON f.cufe = d.cufe "
							+ "LEFT JOIN pedido p ON p.idtienda = f.idtienda AND p.idpedidotienda = f.idpedidotienda "
							+ "WHERE d.tipo = 'FE' AND d.fecha_emision BETWEEN ? AND ? ORDER BY d.fecha_emision, d.folio");
			cruzarDesdeDian(cn, cruce, prefijos, "NC",
					"SELECT d.cufe, d.prefijo, d.folio, d.fecha_emision, d.total, n.idtienda, n.validacion_dian, "
							+ "NULLIF(n.valor_total, 0) valor, n.idpedidotienda FROM dian_documento d "
							+ "LEFT JOIN nota_credito_electronica_generada n ON n.cufe_nota = d.cufe "
							+ "WHERE d.tipo = 'NC' AND d.fecha_emision BETWEEN ? AND ? ORDER BY d.fecha_emision, d.folio");
			// Lo que el sistema da por aceptado y la DIAN no tiene, solo en las fechas que cubre el archivo.
			sobrantes(cn, cruce, "SELECT f.idtienda, f.cufe, CONCAT(f.prefijo, f.numerodocumento) documento, f.fecha, "
					+ TOTAL_FACTURA + " valor, f.idpedidotienda FROM factura_electronica_generada f "
					+ "LEFT JOIN pedido p ON p.idtienda = f.idtienda AND p.idpedidotienda = f.idpedidotienda "
					+ "LEFT JOIN dian_documento d ON d.cufe = f.cufe "
					+ "WHERE f.fecha BETWEEN ? AND ? AND f.validacion_dian = 1 AND f.cufe <> '' AND d.cufe IS NULL "
					+ "ORDER BY f.fecha, f.idtienda");
			sobrantes(cn, cruce, "SELECT n.idtienda, n.cufe_nota cufe, n.documento_nota documento, n.fecha, "
					+ "n.valor_total valor, n.idpedidotienda FROM nota_credito_electronica_generada n "
					+ "LEFT JOIN dian_documento d ON d.cufe = n.cufe_nota "
					+ "WHERE n.fecha BETWEEN ? AND ? AND n.validacion_dian = 1 AND d.cufe IS NULL "
					+ "ORDER BY n.fecha, n.idtienda");
		}
		return cruce;
	}

	private static void cruzarDesdeDian(final Connection cn, final Cruce cruce, final Map<String, Integer> prefijos,
			final String tipo, final String sql) throws SQLException {
		final boolean nota = "NC".equals(tipo);
		final java.util.HashSet<String> vistos = new java.util.HashSet<String>();
		try (PreparedStatement ps = cn.prepareStatement(sql)) {
			ps.setString(1, cruce.desde);
			ps.setString(2, cruce.hasta);
			try (ResultSet rs = ps.executeQuery()) {
				while (rs.next()) {
					final String cufe = rs.getString("cufe");
					if (!vistos.add(cufe)) {
						continue;
					}
					final double totalDian = rs.getDouble("total");
					int idTienda = rs.getInt("idtienda");
					final boolean enSistema = !rs.wasNull();
					if (!enSistema) {
						final Integer porPrefijo = nota ? null : prefijos.get(rs.getString("prefijo"));
						idTienda = porPrefijo == null ? 0 : porPrefijo.intValue();
					}
					CruceTienda t = cruce.tiendas.get(Integer.valueOf(idTienda));
					if (t == null) {
						t = new CruceTienda();
						cruce.tiendas.put(Integer.valueOf(idTienda), t);
					}
					if (nota) {
						t.notasDian++;
						t.netoDian -= totalDian;
					} else {
						t.facturasDian++;
						t.netoDian += totalDian;
					}

					final Error e = new Error();
					e.clave = "DIAN:" + cufe;
					e.idTienda = idTienda;
					e.referencia = (nota ? "Nota " : "") + rs.getString("prefijo") + rs.getString("folio");
					e.fecha = rs.getString("fecha_emision");
					e.valorDian = Double.valueOf(totalDian);
					if (!enSistema) {
						e.tipo = "FALTA_EN_SISTEMA";
						e.detalle = "La DIAN la tiene y el sistema no.";
					} else {
						e.idPedidoTienda = rs.getInt("idpedidotienda");
						final int validacion = rs.getInt("validacion_dian");
						final double valor = rs.getDouble("valor");
						final boolean sinValor = rs.wasNull();
						e.valorSistema = sinValor ? null : Double.valueOf(valor);
						if (validacion != 1) {
							e.tipo = "NO_ACEPTADA";
							e.detalle = "Aceptada en la DIAN; en el sistema figura rechazada o sin validar.";
						} else if (sinValor || Math.abs(valor - totalDian) > 1) {
							e.tipo = "VALOR_DISTINTO";
							e.detalle = sinValor ? "En el sistema no tiene valor." : "El valor no coincide.";
						} else {
							continue;
						}
					}
					cruce.diferencias.add(e);
				}
			}
		}
	}

	private static void sobrantes(final Connection cn, final Cruce cruce, final String sql) throws SQLException {
		try (PreparedStatement ps = cn.prepareStatement(sql)) {
			ps.setString(1, cruce.desde);
			ps.setString(2, cruce.hasta);
			try (ResultSet rs = ps.executeQuery()) {
				while (rs.next()) {
					final Error e = new Error();
					e.clave = "DIAN:" + rs.getString("cufe");
					e.tipo = "SOBRA_EN_SISTEMA";
					e.idTienda = rs.getInt("idtienda");
					e.referencia = rs.getString("documento");
					e.fecha = rs.getString("fecha");
					final double valor = rs.getDouble("valor");
					e.valorSistema = rs.wasNull() ? null : Double.valueOf(valor);
					e.idPedidoTienda = rs.getInt("idpedidotienda");
					e.detalle = "El sistema la da por aceptada y no viene en el archivo de la DIAN.";
					cruce.diferencias.add(e);
				}
			}
		}
	}

	/** La DIAN no dice la tienda: se saca del prefijo que cada una usa. */
	private static Map<String, Integer> tiendaPorPrefijo(final Connection cn, final String desde, final String hasta)
			throws SQLException {
		final Map<String, Integer> mapa = new HashMap<String, Integer>();
		try (PreparedStatement ps = cn.prepareStatement("SELECT prefijo, idtienda, COUNT(*) c "
				+ "FROM factura_electronica_generada WHERE fecha BETWEEN DATE_FORMAT(DATE_SUB(?, INTERVAL 3 MONTH), "
				+ "'%Y-%m-%d') AND ? AND prefijo <> '' GROUP BY prefijo, idtienda ORDER BY c")) {
			ps.setString(1, desde);
			ps.setString(2, hasta);
			try (ResultSet rs = ps.executeQuery()) {
				while (rs.next()) {
					// Ordenado por cantidad: gana la tienda que mas lo usa.
					mapa.put(rs.getString("prefijo"), Integer.valueOf(rs.getInt("idtienda")));
				}
			}
		}
		return mapa;
	}

	/** Los pedidos que se intentaron facturar y siguen sin factura. */
	public static List<Error> pendientes(final String desde, final String hasta) throws SQLException {
		final List<Error> lista = new ArrayList<Error>();
		try (Connection cn = conexion();
				PreparedStatement ps = cn.prepareStatement("SELECT q.idtienda, q.idpedidotienda, q.fecha_pedido, "
						+ "q.valor, q.codigo, q.motivo, q.reintentable FROM facturacion_pendiente q "
						+ "WHERE q.fecha_pedido BETWEEN ? AND ? AND NOT EXISTS (SELECT 1 FROM "
						+ "factura_electronica_generada f WHERE f.idtienda = q.idtienda "
						+ "AND f.idpedidotienda = q.idpedidotienda) ORDER BY q.fecha_pedido, q.idtienda, "
						+ "q.idpedidotienda")) {
			ps.setString(1, desde);
			ps.setString(2, hasta);
			try (ResultSet rs = ps.executeQuery()) {
				while (rs.next()) {
					lista.add(pendiente(rs));
				}
			}
		}
		return lista;
	}

	/** El pendiente de un pedido, o null si no esta en la lista. */
	public static Error pendiente(final int idTienda, final int idPedidoTienda) throws SQLException {
		try (Connection cn = conexion();
				PreparedStatement ps = cn.prepareStatement("SELECT idtienda, idpedidotienda, fecha_pedido, valor, "
						+ "codigo, motivo, reintentable FROM facturacion_pendiente "
						+ "WHERE idtienda = ? AND idpedidotienda = ?")) {
			ps.setInt(1, idTienda);
			ps.setInt(2, idPedidoTienda);
			try (ResultSet rs = ps.executeQuery()) {
				return rs.next() ? pendiente(rs) : null;
			}
		}
	}

	private static Error pendiente(final ResultSet rs) throws SQLException {
		final Error e = new Error();
		e.tipo = "SIN_FACTURA";
		e.idTienda = rs.getInt("idtienda");
		e.idPedidoTienda = rs.getInt("idpedidotienda");
		e.clave = "PEDIDO:" + e.idTienda + ":" + e.idPedidoTienda;
		e.referencia = "Pedido " + e.idPedidoTienda;
		e.fecha = rs.getString("fecha_pedido");
		e.valorSistema = Double.valueOf(rs.getDouble("valor"));
		e.detalle = rs.getString("motivo");
		e.reintentable = "S".equals(rs.getString("reintentable"));
		return e;
	}

	/** Le pone a cada error lo que ya se anoto de el. */
	public static void anotarTramite(final List<Error> errores) throws SQLException {
		final Map<String, String[]> tramites = new HashMap<String, String[]>();
		try (Connection cn = conexion();
				PreparedStatement ps = cn
						.prepareStatement("SELECT clave, estado, nota, usuario FROM facturacion_tramite");
				ResultSet rs = ps.executeQuery()) {
			while (rs.next()) {
				tramites.put(rs.getString(1).toLowerCase(),
						new String[] { rs.getString(2), rs.getString(3), rs.getString(4) });
			}
		}
		for (final Error e : errores) {
			final String[] t = tramites.get(e.clave.toLowerCase());
			if (t != null) {
				e.estado = t[0];
				e.nota = t[1];
				e.usuario = t[2];
			}
		}
	}

	/** El mismo estado y la misma nota para varios errores a la vez. */
	public static void guardarTramite(final List<String> claves, final String estado, final String nota,
			final String usuario) throws SQLException {
		try (Connection cn = conexion();
				PreparedStatement ps = cn.prepareStatement("INSERT INTO facturacion_tramite "
						+ "(clave, estado, nota, usuario) VALUES (?, ?, ?, ?) "
						+ "ON DUPLICATE KEY UPDATE estado = ?, nota = ?, usuario = ?")) {
			for (final String clave : claves) {
				ps.setString(1, clave);
				ps.setString(2, estado);
				ps.setString(3, nota);
				ps.setString(4, usuario);
				ps.setString(5, estado);
				ps.setString(6, nota);
				ps.setString(7, usuario);
				ps.addBatch();
			}
			ps.executeBatch();
		}
	}

	/**
	 * Vuelve a poner el pedido en la cola de facturacion de la tienda (la misma que usa el POS). Las comprobaciones se
	 * hacen en la base de la tienda, que es la que sabe si ya se facturo.
	 *
	 * @return "" si quedo en la cola; si no, por que no
	 */
	public static String encolarEnTienda(final String hosbd, final int idPedidoTienda) {
		final Connection cn = new ConexionBaseDatos().obtenerConexionBDTiendaRemota(hosbd);
		if (cn == null) {
			return "No hay conexion con la tienda.";
		}
		try {
			try {
				if (existe(cn, "SELECT 1 FROM factura_electronica_generada WHERE idpedidotienda = ?", idPedidoTienda)) {
					return "Ese pedido ya tiene factura en la tienda.";
				}
				if (existe(cn, "SELECT 1 FROM cola_factura_electronica WHERE idpedidotienda = ?", idPedidoTienda)) {
					return "Ese pedido ya esta en la cola de facturacion.";
				}
				if (!existe(cn, "SELECT 1 FROM pedido WHERE idpedidotienda = ? AND total_neto > 0 "
						+ "AND idmotivoanulacion IS NULL", idPedidoTienda)) {
					return "El pedido no existe, esta anulado o vale cero.";
				}
				try (PreparedStatement ps = cn
						.prepareStatement("INSERT INTO cola_factura_electronica (idpedidotienda) VALUES (?)")) {
					ps.setInt(1, idPedidoTienda);
					ps.executeUpdate();
				}
				return "";
			} finally {
				cn.close();
			}
		} catch (final SQLException e) {
			logger.error("FacturacionErroresDAO.encolarEnTienda: " + e);
			return "No se pudo escribir en la tienda.";
		}
	}

	private static boolean existe(final Connection cn, final String sql, final int idPedidoTienda)
			throws SQLException {
		try (PreparedStatement ps = cn.prepareStatement(sql)) {
			ps.setInt(1, idPedidoTienda);
			try (ResultSet rs = ps.executeQuery()) {
				return rs.next();
			}
		}
	}
}
