package capaDAOCC;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Timestamp;
import java.util.ArrayList;

import org.apache.log4j.Logger;

import capaModeloCC.AsignacionCargoCancelada;
import capaModeloCC.PedidoCargo;
import conexionCC.ConexionBaseDatos;

/**
 * Datos para el Dashboard Cargo: los pedidos que efectivamente llevo Rappi
 * Cargo (pedido.domicilio_tercerizado = 'S') con sus tiempos, y los pedidos
 * que se alcanzaron a asignar a Cargo pero cuya asignacion se cancelo o
 * reverti (tienen fila en tercerizado_domicilio_evento, pero hoy
 * domicilio_tercerizado ya no es 'S').
 *
 * El tiempo total del pedido se mide de fechainsercion a fecha_entregado: no
 * hay una columna confiable de "hora de recogida" (fecha_domiciliario se
 * descarto para esto por indicacion del usuario), asi que todo se basa en la
 * entrega real.
 */
public class DashboardCargoDAO {

	public static ArrayList<PedidoCargo> consultarPedidosCargo(final int idTienda, final String fechaDesde,
			final String fechaHasta) {
		final Logger logger = Logger.getLogger("log_file");
		final ConexionBaseDatos con = new ConexionBaseDatos();
		try (Connection con1 = con.obtenerConexionBDPrincipal()) {
			try {
				return ejecutarConsultaPedidosCargo(con1, true, idTienda, fechaDesde, fechaHasta);
			} catch (final Exception e) {
				logger.error("DashboardCargoDAO.consultarPedidosCargo (con vista compatibilidad): " + e.toString(), e);
				return ejecutarConsultaPedidosCargo(con1, false, idTienda, fechaDesde, fechaHasta);
			}
		} catch (final Exception e) {
			logger.error("DashboardCargoDAO.consultarPedidosCargo: " + e.toString(), e);
			return new ArrayList<PedidoCargo>();
		}
	}

	private static ArrayList<PedidoCargo> ejecutarConsultaPedidosCargo(final Connection con1,
			final boolean incluirCompatibilidad, final int idTienda, final String fechaDesde,
			final String fechaHasta) throws Exception {
		final ArrayList<PedidoCargo> pedidos = new ArrayList<PedidoCargo>();
		final StringBuilder sql = new StringBuilder();
		// Normalizamos entregado/cancelado a entero (0/1) porque en pedido son binary(1)
		// ('0'/'1' = 0x30/0x31) y en v_pedido_compatibilidad son enteros: unir binary(1)
		// con int hace que MySQL rellene con pad bytes ('1 ') y falle rs.getBoolean().
		sql.append("SELECT p.idpedido, p.idtienda, IFNULL(t.nombre,'') AS nombretienda, p.numposheader,")
				.append(" p.fechapedido, p.fechainsercion, p.fecha_entregado,")
				.append(" p.fecha_cancelacion, p.entregado, p.cancelado")
				.append(" FROM (SELECT idpedido, idtienda, numposheader, fechapedido, fechainsercion, fecha_entregado, fecha_cancelacion,")
				.append("       (CASE WHEN entregado = '1' OR entregado = 0x01 THEN 1 ELSE 0 END) AS entregado,")
				.append("       (CASE WHEN cancelado = '1' OR cancelado = 0x01 THEN 1 ELSE 0 END) AS cancelado,")
				.append("       domicilio_tercerizado FROM pedido");
		if (incluirCompatibilidad) {
			sql.append("       UNION ALL")
					.append("       SELECT idpedido, idtienda, numposheader, fechapedido, fechainsercion, fecha_entregado, fecha_cancelacion,")
					.append("       (CASE WHEN IFNULL(entregado, 0) = 1 OR entregado = '1' THEN 1 ELSE 0 END) AS entregado,")
					.append("       (CASE WHEN IFNULL(cancelado, 0) = 1 OR cancelado = '1' THEN 1 ELSE 0 END) AS cancelado,")
					.append("       domicilio_tercerizado FROM v_pedido_compatibilidad v")
					.append("       WHERE v.idpedido IS NOT NULL AND NOT EXISTS (SELECT 1 FROM pedido ped WHERE ped.idpedido = v.idpedido)");
		}
		sql.append(") p")
				.append(" LEFT JOIN tienda t ON t.idtienda = p.idtienda")
				.append(" WHERE p.domicilio_tercerizado = 'S'");
		if (fechaDesde != null && fechaDesde.trim().length() > 0) {
			sql.append(" AND p.fechapedido >= ?");
		}
		if (fechaHasta != null && fechaHasta.trim().length() > 0) {
			sql.append(" AND p.fechapedido <= ?");
		}
		if (idTienda > 0) {
			sql.append(" AND p.idtienda = ?");
		}
		sql.append(" ORDER BY p.fechapedido, p.idpedido");

		try (PreparedStatement ps = con1.prepareStatement(sql.toString())) {
			int i = 1;
			if (fechaDesde != null && fechaDesde.trim().length() > 0) {
				ps.setString(i++, fechaDesde);
			}
			if (fechaHasta != null && fechaHasta.trim().length() > 0) {
				ps.setString(i++, fechaHasta);
			}
			if (idTienda > 0) {
				ps.setInt(i++, idTienda);
			}
			try (ResultSet rs = ps.executeQuery()) {
				while (rs.next()) {
					final PedidoCargo p = new PedidoCargo();
					p.setIdPedido(rs.getInt("idpedido"));
					p.setIdTienda(rs.getInt("idtienda"));
					p.setNombreTienda(rs.getString("nombretienda"));
					p.setNumPosHeader(rs.getInt("numposheader"));
					p.setFechaPedido(rs.getString("fechapedido"));
					final Timestamp insercion = rs.getTimestamp("fechainsercion");
					final Timestamp entregado = rs.getTimestamp("fecha_entregado");
					final Timestamp cancelacion = rs.getTimestamp("fecha_cancelacion");
					p.setFechaInsercion(insercion == null ? null : insercion.toString());
					p.setFechaEntregado(entregado == null ? null : entregado.toString());
					p.setFechaCancelacion(cancelacion == null ? null : cancelacion.toString());
					p.setEntregado(rs.getInt("entregado") == 1);
					p.setCancelado(rs.getInt("cancelado") == 1);
					if (insercion != null && entregado != null) {
						p.setMinutosTotal(Double.valueOf((entregado.getTime() - insercion.getTime()) / 60000.0));
					}
					pedidos.add(p);
				}
			}
		}
		return pedidos;
	}

	/**
	 * Pedidos con evento de asignacion en tercerizado_domicilio_evento cuya
	 * asignacion no se quedo (domicilio_tercerizado &lt;&gt; 'S' hoy). Se toma el
	 * ultimo evento de cada pedido para saber en que estado quedo Cargo.
	 */
	public static ArrayList<AsignacionCargoCancelada> consultarAsignacionesCanceladas(final int idTienda,
			final String fechaDesde, final String fechaHasta) {
		final Logger logger = Logger.getLogger("log_file");
		final ConexionBaseDatos con = new ConexionBaseDatos();
		try (Connection con1 = con.obtenerConexionBDPrincipal()) {
			try {
				return ejecutarConsultaAsignacionesCanceladas(con1, true, idTienda, fechaDesde, fechaHasta);
			} catch (final Exception e) {
				logger.error("DashboardCargoDAO.consultarAsignacionesCanceladas (con vista compatibilidad): " + e.toString(), e);
				return ejecutarConsultaAsignacionesCanceladas(con1, false, idTienda, fechaDesde, fechaHasta);
			}
		} catch (final Exception e) {
			logger.error("DashboardCargoDAO.consultarAsignacionesCanceladas: " + e.toString(), e);
			return new ArrayList<AsignacionCargoCancelada>();
		}
	}

	private static ArrayList<AsignacionCargoCancelada> ejecutarConsultaAsignacionesCanceladas(final Connection con1,
			final boolean incluirCompatibilidad, final int idTienda, final String fechaDesde,
			final String fechaHasta) throws Exception {
		final ArrayList<AsignacionCargoCancelada> resultado = new ArrayList<AsignacionCargoCancelada>();
		final StringBuilder sql = new StringBuilder();
		sql.append("SELECT p.idpedido, p.idtienda, IFNULL(t.nombre,'') AS nombretienda, p.numposheader,")
				.append(" p.fechapedido, ev.proveedor, ev.estado AS ultimo_estado, ev.fecha_recepcion,")
				.append(" ev.fecha_cancelacion")
				.append(" FROM (SELECT idpedido, idtienda, numposheader, fechapedido, domicilio_tercerizado FROM pedido");
		if (incluirCompatibilidad) {
			sql.append("       UNION ALL")
					.append("       SELECT idpedido, idtienda, numposheader, fechapedido, domicilio_tercerizado FROM v_pedido_compatibilidad v")
					.append("       WHERE v.idpedido IS NOT NULL AND NOT EXISTS (SELECT 1 FROM pedido ped WHERE ped.idpedido = v.idpedido)");
		}
		sql.append(") p")
				.append(" JOIN (SELECT id_pedido, MAX(id_evento) AS max_evento FROM tercerizado_domicilio_evento GROUP BY id_pedido) u")
				.append(" ON u.id_pedido = p.idpedido")
				.append(" JOIN tercerizado_domicilio_evento ev ON ev.id_evento = u.max_evento")
				.append(" LEFT JOIN tienda t ON t.idtienda = p.idtienda")
				.append(" WHERE IFNULL(p.domicilio_tercerizado,'N') <> 'S'");
		if (fechaDesde != null && fechaDesde.trim().length() > 0) {
			sql.append(" AND p.fechapedido >= ?");
		}
		if (fechaHasta != null && fechaHasta.trim().length() > 0) {
			sql.append(" AND p.fechapedido <= ?");
		}
		if (idTienda > 0) {
			sql.append(" AND p.idtienda = ?");
		}
		sql.append(" ORDER BY p.fechapedido, p.idpedido");

		try (PreparedStatement ps = con1.prepareStatement(sql.toString())) {
			int i = 1;
			if (fechaDesde != null && fechaDesde.trim().length() > 0) {
				ps.setString(i++, fechaDesde);
			}
			if (fechaHasta != null && fechaHasta.trim().length() > 0) {
				ps.setString(i++, fechaHasta);
			}
			if (idTienda > 0) {
				ps.setInt(i++, idTienda);
			}
			try (ResultSet rs = ps.executeQuery()) {
				while (rs.next()) {
					final AsignacionCargoCancelada a = new AsignacionCargoCancelada();
					a.setIdPedido(rs.getInt("idpedido"));
					a.setIdTienda(rs.getInt("idtienda"));
					a.setNombreTienda(rs.getString("nombretienda"));
					a.setNumPosHeader(rs.getInt("numposheader"));
					a.setFechaPedido(rs.getString("fechapedido"));
					a.setProveedor(rs.getString("proveedor"));
					a.setUltimoEstadoCargo(rs.getString("ultimo_estado"));
					final Timestamp asignacion = rs.getTimestamp("fecha_recepcion");
					final Timestamp cancelacionCargo = rs.getTimestamp("fecha_cancelacion");
					a.setFechaAsignacion(asignacion == null ? null : asignacion.toString());
					a.setFechaCancelacionCargo(cancelacionCargo == null ? null : cancelacionCargo.toString());
					resultado.add(a);
				}
			}
		}
		return resultado;
	}

}
