package capaDAOCC;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;

import org.apache.log4j.Logger;

import conexionCC.ConexionBaseDatos;

/**
 * Lo que el semaforo de Rappi Cargo lee de tercerizado_domicilio_evento y lo que
 * deja anotado en rappi_cargo_semaforo (migracion 2026_12_13_01).
 *
 * Estados del webhook: una orden esta SIN REPARTIDOR cuando su ultimo evento es
 * 'created' o 'finding_courier'; 'in_progress' ya tiene repartidor.
 */
public class RappiCargoSemaforoDAO {

	/** Una orden de Cargo que sigue sin repartidor. */
	public static class Esperando {
		public int idPedido;
		public int numPosHeader;
		public int idTienda;
		public String tienda = "";
		public int minutos;
	}

	/** Valor de ultimaEspera cuando la orden anterior no consiguio repartidor. */
	public static final int NADIE_LLEGO = 99;

	/** Desde estos minutos sin llegar, una orden ya cuenta como "no llego nadie". */
	private static final int MINUTOS_PARA_JUZGAR = 26;

	/**
	 * Cuanto se demoro en llegar el repartidor de la orden mas reciente de la
	 * tienda (ultima hora). NADIE_LLEGO si no llego. null si no hay ninguna que
	 * ya se pueda juzgar.
	 */
	public static Integer ultimaEspera(final int idTienda) {
		final ConexionBaseDatos con = new ConexionBaseDatos();
		Connection cn = null;
		try {
			cn = con.obtenerConexionBDPrincipal();
			final PreparedStatement ps = cn.prepareStatement(
					"SELECT TIMESTAMPDIFF(MINUTE, c.fc, NOW()) AS edad, TIMESTAMPDIFF(MINUTE, c.fc, s.fs) AS llego"
					+ " FROM (SELECT e.id_pedido_logistico l, MIN(e.fecha_recepcion) fc"
					+ "         FROM pizzaamericana.tercerizado_domicilio_evento e"
					+ "         JOIN pizzaamericana.pedido p ON p.idpedido = e.id_pedido"
					+ "        WHERE e.proveedor = 'RAPPICARGO' AND e.estado = 'created'"
					+ "          AND e.fecha_recepcion >= NOW() - INTERVAL 60 MINUTE AND p.idtienda = ?"
					+ "        GROUP BY e.id_pedido_logistico) c"
					+ " LEFT JOIN (SELECT id_pedido_logistico l, MIN(fecha_recepcion) fs"
					+ "              FROM pizzaamericana.tercerizado_domicilio_evento"
					+ "             WHERE proveedor = 'RAPPICARGO' AND estado = 'in_store'"
					+ "               AND fecha_recepcion >= NOW() - INTERVAL 60 MINUTE"
					+ "             GROUP BY id_pedido_logistico) s ON s.l = c.l"
					+ " ORDER BY c.fc DESC");
			ps.setInt(1, idTienda);
			final ResultSet rs = ps.executeQuery();
			Integer resultado = null;
			while (resultado == null && rs.next()) {
				final int llego = rs.getInt("llego");
				if (!rs.wasNull()) {
					resultado = Integer.valueOf(llego);
				} else if (rs.getInt("edad") >= MINUTOS_PARA_JUZGAR) {
					resultado = Integer.valueOf(NADIE_LLEGO);
				}
			}
			rs.close();
			ps.close();
			return (resultado);
		} catch (final Exception e) {
			Logger.getLogger("log_file").error("RappiCargoSemaforoDAO.ultimaEspera: " + e.toString());
			return (null);
		} finally {
			cerrar(cn);
		}
	}

	/**
	 * Ordenes de las ultimas 3 horas que llevan al menos 'minutos' sin repartidor.
	 *
	 * @param idTienda 0 para todas
	 */
	public static ArrayList<Esperando> sinRepartidor(final int idTienda, final int minutos) {
		final ArrayList<Esperando> lista = new ArrayList<Esperando>();
		final ConexionBaseDatos con = new ConexionBaseDatos();
		Connection cn = null;
		try {
			cn = con.obtenerConexionBDPrincipal();
			final PreparedStatement ps = cn.prepareStatement(
					"SELECT p.idpedido, IFNULL(p.numposheader, 0) AS numposheader, p.idtienda, t.nombre,"
					+ "       TIMESTAMPDIFF(MINUTE, x.fc, NOW()) AS minutos"
					+ " FROM (SELECT id_pedido_logistico, MIN(fecha_recepcion) fc, MAX(id_evento) ultimo"
					+ "         FROM pizzaamericana.tercerizado_domicilio_evento"
					+ "        WHERE proveedor = 'RAPPICARGO' AND fecha_recepcion >= NOW() - INTERVAL 3 HOUR"
					+ "        GROUP BY id_pedido_logistico) x"
					+ " JOIN pizzaamericana.tercerizado_domicilio_evento e ON e.id_evento = x.ultimo"
					+ " JOIN pizzaamericana.pedido p ON p.idpedido = e.id_pedido"
					+ " JOIN pizzaamericana.tienda t ON t.idtienda = p.idtienda"
					+ " WHERE e.estado IN ('created', 'finding_courier')"
					+ "   AND TIMESTAMPDIFF(MINUTE, x.fc, NOW()) >= ?"
					+ (idTienda > 0 ? " AND p.idtienda = ?" : "")
					+ " ORDER BY minutos DESC");
			ps.setInt(1, minutos);
			if (idTienda > 0) {
				ps.setInt(2, idTienda);
			}
			final ResultSet rs = ps.executeQuery();
			while (rs.next()) {
				final Esperando o = new Esperando();
				o.idPedido = rs.getInt("idpedido");
				o.numPosHeader = rs.getInt("numposheader");
				o.idTienda = rs.getInt("idtienda");
				o.tienda = rs.getString("nombre");
				o.minutos = rs.getInt("minutos");
				lista.add(o);
			}
			rs.close();
			ps.close();
		} catch (final Exception e) {
			Logger.getLogger("log_file").error("RappiCargoSemaforoDAO.sinRepartidor: " + e.toString());
		} finally {
			cerrar(cn);
		}
		return (lista);
	}

	/**
	 * Anota el aviso de "sin repartidor" y dice si le toca a quien llama. La base
	 * decide: aunque corran dos centrales, o se reinicie, el aviso sale una vez.
	 */
	public static boolean reclamarAviso(final int idPedido, final int idTienda, final int minutos) {
		final ConexionBaseDatos con = new ConexionBaseDatos();
		Connection cn = null;
		boolean mio = false;
		try {
			cn = con.obtenerConexionBDPrincipal();
			final PreparedStatement ps = cn.prepareStatement(
					"INSERT INTO pizzaamericana.rappi_cargo_semaforo (fecha, accion, idpedido, idtienda, motivos)"
					+ " SELECT NOW(), 'AVISO', ?, ?, ? FROM DUAL WHERE NOT EXISTS"
					+ " (SELECT 1 FROM pizzaamericana.rappi_cargo_semaforo WHERE accion = 'AVISO'"
					+ "     AND idpedido = ? AND fecha >= NOW() - INTERVAL 3 HOUR)");
			ps.setInt(1, idPedido);
			ps.setInt(2, idTienda);
			ps.setString(3, minutos + " minutos sin repartidor");
			ps.setInt(4, idPedido);
			mio = ps.executeUpdate() == 1;
			ps.close();
		} catch (final Exception e) {
			Logger.getLogger("log_file").error("RappiCargoSemaforoDAO.reclamarAviso: " + e.toString());
		} finally {
			cerrar(cn);
		}
		return (mio);
	}

	/**
	 * Anota una consulta del semaforo o una orden creada, para saber despues si
	 * el semaforo acierta y si la propina sirve.
	 *
	 * @param accion CONSULTA o CREACION
	 */
	public static void registrar(final String accion, final int idPedido, final int idTienda, final String usuario,
			final String nivel, final int eta, final String motivos, final int propina, final long ordenCargo) {
		final ConexionBaseDatos con = new ConexionBaseDatos();
		Connection cn = null;
		try {
			cn = con.obtenerConexionBDPrincipal();
			final PreparedStatement ps = cn.prepareStatement(
					"INSERT INTO pizzaamericana.rappi_cargo_semaforo"
					+ " (fecha, accion, idpedido, idtienda, usuario, nivel, eta, motivos, propina, orden_cargo)"
					+ " VALUES (NOW(), ?, ?, ?, ?, ?, ?, ?, ?, ?)");
			ps.setString(1, accion);
			ps.setInt(2, idPedido);
			ps.setInt(3, idTienda);
			ps.setString(4, recortar(usuario, 50));
			ps.setString(5, recortar(nivel, 10));
			ps.setInt(6, eta);
			ps.setString(7, recortar(motivos, 400));
			ps.setInt(8, propina);
			ps.setLong(9, ordenCargo);
			ps.executeUpdate();
			ps.close();
		} catch (final Exception e) {
			//Sin la tabla (migracion sin correr) no se frena el pedido por una anotacion.
			Logger.getLogger("log_file").error("RappiCargoSemaforoDAO.registrar: " + e.toString());
		} finally {
			cerrar(cn);
		}
	}

	private static String recortar(final String texto, final int largo) {
		if (texto == null) {
			return ("");
		}
		return (texto.length() > largo ? texto.substring(0, largo) : texto);
	}

	private static void cerrar(final Connection cn) {
		try {
			if (cn != null) {
				cn.close();
			}
		} catch (final Exception e) {
			Logger.getLogger("log_file").error("RappiCargoSemaforoDAO: no cerro la conexion, " + e.toString());
		}
	}
}
