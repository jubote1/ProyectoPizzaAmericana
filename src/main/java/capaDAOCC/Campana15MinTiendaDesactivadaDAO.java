package capaDAOCC;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;

import org.apache.log4j.Logger;

import conexionCC.ConexionBaseDatos;

/**
 * Desactivacion de la campana 15 minutos por tienda, por dia (horno danado,
 * falta de personal, etc.). El POS es quien decide -- este registro es solo
 * para visibilidad central, best-effort desde el POS. Al ser por fecha, se
 * reactiva sola al dia siguiente: no hace falta ningun proceso que la
 * "vuelva a prender".
 */
public class Campana15MinTiendaDesactivadaDAO {

	public static void registrar(int idTienda, String fecha, String motivo, String usuarioAutoriza,
			String usuarioDesactiva) {
		registrar(idTienda, fecha, motivo, usuarioAutoriza, usuarioDesactiva, 0);
	}

	public static void registrar(int idTienda, String fecha, String motivo, String usuarioAutoriza,
			String usuarioDesactiva, int minutosBloqueo) {
		Logger logger = Logger.getLogger("log_file");
		ConexionBaseDatos con = new ConexionBaseDatos();
		Connection con1 = con.obtenerConexionBDPrincipal();
		try {
			String sql = minutosBloqueo > 0
					? "insert into campana_15min_tienda_desactivada_dia"
							+ " (idtienda, fecha, motivo, usuario_autoriza, usuario_desactiva, minutos_bloqueo, fecha_hora_fin)"
							+ " values (?,?,?,?,?,?,date_add(now(), interval ? minute))"
							+ " on duplicate key update motivo = values(motivo), usuario_autoriza = values(usuario_autoriza),"
							+ " usuario_desactiva = values(usuario_desactiva), fecha_hora = now(),"
							+ " minutos_bloqueo = values(minutos_bloqueo), fecha_hora_fin = values(fecha_hora_fin)"
					: "insert into campana_15min_tienda_desactivada_dia"
							+ " (idtienda, fecha, motivo, usuario_autoriza, usuario_desactiva, minutos_bloqueo, fecha_hora_fin)"
							+ " values (?,?,?,?,?,null,null)"
							+ " on duplicate key update motivo = values(motivo), usuario_autoriza = values(usuario_autoriza),"
							+ " usuario_desactiva = values(usuario_desactiva), fecha_hora = now(),"
							+ " minutos_bloqueo = null, fecha_hora_fin = null";
			PreparedStatement pst = con1.prepareStatement(sql);
			pst.setInt(1, idTienda);
			pst.setString(2, fecha);
			pst.setString(3, motivo == null ? "" : motivo);
			pst.setString(4, usuarioAutoriza == null ? "" : usuarioAutoriza);
			pst.setString(5, usuarioDesactiva == null ? "" : usuarioDesactiva);
			if (minutosBloqueo > 0) {
				pst.setInt(6, minutosBloqueo);
			}
			pst.executeUpdate();
			pst.close();
			con1.close();
		} catch (Exception e) {
			logger.error("registrar: " + e.toString());
			try {
				con1.close();
			} catch (Exception e1) {
			}
		}
	}

	/** Elimina la desactivacion de hoy cuando la tienda vuelve a prender la campana el mismo dia. */
	public static void eliminarDeHoy(int idTienda, String fecha) {
		Logger logger = Logger.getLogger("log_file");
		ConexionBaseDatos con = new ConexionBaseDatos();
		Connection con1 = con.obtenerConexionBDPrincipal();
		try {
			PreparedStatement pst = con1.prepareStatement(
					"delete from campana_15min_tienda_desactivada_dia where idtienda = ? and fecha = ?");
			pst.setInt(1, idTienda);
			pst.setString(2, fecha);
			pst.executeUpdate();
			pst.close();
			con1.close();
		} catch (Exception e) {
			logger.error("eliminarDeHoy: " + e.toString());
			try {
				con1.close();
			} catch (Exception e1) {
			}
		}
	}

	public static class Desactivacion {
		public int idTienda = 0;

		public String nombreTienda = "";

		public String fecha = "";

		public String motivo = "";

		public String usuarioAutoriza = "";

		public String usuarioDesactiva = "";

		public String fechaHora = "";
	}

	public static class MonitoreoTienda {
		public int idTienda = 0;

		public String nombreTienda = "";

		public boolean desactivadaHoy = false;

		public String motivo = "";

		public String usuarioAutoriza = "";

		public String usuarioDesactiva = "";

		public String fechaHoraDesactivacion = "";

		public int pedidosHoy = 0;

		public String ultimoPedidoHoy = "";

		public int minutosBloqueo = 0;

		public String horaFin = "";

		public int minutosRestantes = 0;
	}

	/** Monitoreo en vivo de todas las tiendas activas: prendido/apagado hoy y pedidos 15 min de hoy. */
	public static ArrayList<MonitoreoTienda> obtenerMonitoreoHoy() {
		Logger logger = Logger.getLogger("log_file");
		ConexionBaseDatos con = new ConexionBaseDatos();
		Connection con1 = con.obtenerConexionBDPrincipal();
		ArrayList<MonitoreoTienda> lista = new ArrayList<>();
		try {
			String sql = "select t.idtienda, t.nombre,"
					+ " d.motivo, d.usuario_autoriza, d.usuario_desactiva, d.fecha_hora as fecha_hora_desact,"
					+ " coalesce(d.minutos_bloqueo, 0) as minutos_bloqueo,"
					+ " coalesce(date_format(d.fecha_hora_fin, '%H:%i'), '') as hora_fin,"
					+ " timestampdiff(second, now(), d.fecha_hora_fin) as seg_restantes,"
					+ " coalesce(ap.pedidos_hoy, 0) as pedidos_hoy,"
					+ " coalesce(ap.ultimo_pedido, '') as ultimo_pedido"
					+ " from tienda t"
					+ " left join campana_15min_tienda_desactivada_dia d"
					+ "   on d.idtienda = t.idtienda and d.fecha = curdate()"
					+ "   and (d.fecha_hora_fin is null or d.fecha_hora_fin > now())"
					+ " left join ("
					+ "   select idtienda, count(*) as pedidos_hoy, max(fecha_hora_inicio) as ultimo_pedido"
					+ "   from campana_15min_aplicado"
					+ "   where date(fecha_hora_inicio) = curdate()"
					+ "   group by idtienda"
					+ " ) ap on ap.idtienda = t.idtienda"
					+ " where coalesce(t.funcional, 'S') = 'S' and upper(coalesce(t.nombre, '')) not like '%BODEGA%'"
					+ " order by t.nombre";
			PreparedStatement pst = con1.prepareStatement(sql);
			ResultSet rs = pst.executeQuery();
			while (rs.next()) {
				MonitoreoTienda m = new MonitoreoTienda();
				m.idTienda = rs.getInt("idtienda");
				m.nombreTienda = rs.getString("nombre") == null ? "" : rs.getString("nombre");
				String fhDesact = rs.getString("fecha_hora_desact");
				String mot = rs.getString("motivo");
				m.desactivadaHoy = (fhDesact != null || mot != null);
				m.motivo = mot == null ? "" : mot;
				m.usuarioAutoriza = rs.getString("usuario_autoriza") == null ? "" : rs.getString("usuario_autoriza");
				m.usuarioDesactiva = rs.getString("usuario_desactiva") == null ? "" : rs.getString("usuario_desactiva");
				m.fechaHoraDesactivacion = fhDesact == null ? "" : fhDesact;
				m.minutosBloqueo = rs.getInt("minutos_bloqueo");
				m.horaFin = rs.getString("hora_fin") == null ? "" : rs.getString("hora_fin");
				int segRest = rs.getInt("seg_restantes");
				if (m.desactivadaHoy && m.minutosBloqueo > 0 && !rs.wasNull() && segRest > 0) {
					m.minutosRestantes = (int) Math.ceil(segRest / 60.0);
				}
				m.pedidosHoy = rs.getInt("pedidos_hoy");
				m.ultimoPedidoHoy = rs.getString("ultimo_pedido") == null ? "" : rs.getString("ultimo_pedido");
				lista.add(m);
			}
			rs.close();
			pst.close();
			con1.close();
		} catch (Exception e) {
			logger.error("obtenerMonitoreoHoy: " + e.toString());
			try {
				con1.close();
			} catch (Exception e1) {
			}
		}
		return (lista);
	}

	/** Para la pantalla central de visibilidad: que tiendas estan desactivadas hoy. */
	public static ArrayList<Desactivacion> obtenerDeHoy() {
		Logger logger = Logger.getLogger("log_file");
		ConexionBaseDatos con = new ConexionBaseDatos();
		Connection con1 = con.obtenerConexionBDPrincipal();
		ArrayList<Desactivacion> lista = new ArrayList<>();
		try {
			PreparedStatement pst = con1.prepareStatement("select d.*, t.nombre as nombretienda"
					+ " from campana_15min_tienda_desactivada_dia d left join tienda t on t.idtienda = d.idtienda"
					+ " where d.fecha = curdate() order by t.nombre");
			ResultSet rs = pst.executeQuery();
			while (rs.next()) {
				Desactivacion d = new Desactivacion();
				d.idTienda = rs.getInt("idtienda");
				d.nombreTienda = rs.getString("nombretienda") == null ? "" : rs.getString("nombretienda");
				d.fecha = rs.getString("fecha");
				d.motivo = rs.getString("motivo") == null ? "" : rs.getString("motivo");
				d.usuarioAutoriza = rs.getString("usuario_autoriza") == null ? "" : rs.getString("usuario_autoriza");
				d.usuarioDesactiva = rs.getString("usuario_desactiva") == null ? ""
						: rs.getString("usuario_desactiva");
				d.fechaHora = rs.getString("fecha_hora") == null ? "" : rs.getString("fecha_hora");
				lista.add(d);
			}
			rs.close();
			pst.close();
			con1.close();
		} catch (Exception e) {
			logger.error("obtenerDeHoy: " + e.toString());
			try {
				con1.close();
			} catch (Exception e1) {
			}
		}
		return (lista);
	}
}
