package capaDAOCC;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Map;

import org.apache.log4j.Logger;

import conexionCC.ConexionBaseDatos;

/**
 * La base del Registro de Numeros Excluidos (RNE) de la CRC.
 *
 * Tres tablas del esquema crm (migracion 2026_12_08_05):
 *
 *   rne_token     el token de la empresa, una sola fila
 *   rne_consulta  cada consulta hecha a la CRC: la prueba de que se consulto antes de enviar
 *   rne_inscrito  lo ultimo que dijo la CRC de cada correo o telefono inscrito
 *
 * El cliente del servicio esta en utilidadesCC.RegistroNumerosExcluidos.
 */
public class RneDAO {

	/** Lo que hay guardado del token. */
	public static class Token {
		public String token = "";
		public Timestamp venceEn = null;
	}

	/** Lo que la CRC dijo de un correo o un telefono. null en un canal = la CRC no lo trajo. */
	public static class Inscrito {
		public String tipo = "";
		public String llave = "";
		public Boolean correo = null;
		public Boolean aplicacion = null;
		public Boolean sms = null;
		public Boolean llamada = null;
		public String tipoLinea = "";
		public String inscritoDesde = "";
	}

	/** Un destinatario de una tanda, para preguntarle a la CRC. */
	public static class Pendiente {
		public long idPersona;
		public String destino = "";
	}

	// =======================================================================
	// Token
	// =======================================================================

	public static Token leerToken() {
		final Token t = new Token();
		final ConexionBaseDatos con = new ConexionBaseDatos();
		Connection cn = null;
		try {
			cn = con.obtenerConexionBDPrincipal();
			final PreparedStatement ps = cn.prepareStatement(
					"SELECT token, vence_en FROM crm.rne_token WHERE id = 1");
			final ResultSet rs = ps.executeQuery();
			if (rs.next()) {
				final String valor = rs.getString("token");
				t.token = valor == null ? "" : valor.trim();
				t.venceEn = rs.getTimestamp("vence_en");
			}
			rs.close();
			ps.close();
		} catch (final Exception e) {
			Logger.getLogger("log_file").error("RneDAO.leerToken: " + e.toString());
		} finally {
			cerrar(cn);
		}
		return (t);
	}

	/**
	 * Guarda el token. Solo pisa la fila si el token guardado sigue siendo el
	 * que se renovo: si dos hilos renuevan a la vez, gana el primero y el
	 * segundo no deja guardado uno que la CRC ya invalido.
	 *
	 * @param anterior el token que se uso para pedir este; "" para no condicionar
	 */
	public static boolean guardarToken(final String anterior, final String nuevo, final Timestamp venceEn,
			final String por) {
		final ConexionBaseDatos con = new ConexionBaseDatos();
		Connection cn = null;
		try {
			cn = con.obtenerConexionBDPrincipal();
			final String sql = "UPDATE crm.rne_token SET token = ?, vence_en = ?, actualizado_en = NOW(),"
					+ " actualizado_por = ? WHERE id = 1"
					+ (anterior.length() > 0 ? " AND token = ?" : "");
			final PreparedStatement ps = cn.prepareStatement(sql);
			ps.setString(1, nuevo);
			ps.setTimestamp(2, venceEn);
			ps.setString(3, por);
			if (anterior.length() > 0) {
				ps.setString(4, anterior);
			}
			final int n = ps.executeUpdate();
			ps.close();
			return (n > 0);
		} catch (final Exception e) {
			Logger.getLogger("log_file").error("RneDAO.guardarToken: " + e.toString());
			return (false);
		} finally {
			cerrar(cn);
		}
	}

	// =======================================================================
	// Bitacora
	// =======================================================================

	public static long registrarConsulta(final String tipo, final String origen, final int enviados,
			final int inscritos, final int excluidos, final int http, final String error, final long milisegundos) {
		final ConexionBaseDatos con = new ConexionBaseDatos();
		Connection cn = null;
		try {
			cn = con.obtenerConexionBDPrincipal();
			final PreparedStatement ps = cn.prepareStatement(
					"INSERT INTO crm.rne_consulta (fecha, tipo, origen, enviados, inscritos, excluidos, http, error,"
							+ " milisegundos) VALUES (NOW(), ?, ?, ?, ?, ?, ?, ?, ?)",
					java.sql.Statement.RETURN_GENERATED_KEYS);
			ps.setString(1, tipo);
			ps.setString(2, recortar(origen, 60));
			ps.setInt(3, enviados);
			ps.setInt(4, inscritos);
			ps.setInt(5, excluidos);
			ps.setInt(6, http);
			ps.setString(7, error == null || error.length() == 0 ? null : recortar(error, 400));
			ps.setInt(8, (int) Math.min(Integer.MAX_VALUE, milisegundos));
			ps.executeUpdate();
			long id = 0;
			final ResultSet rs = ps.getGeneratedKeys();
			if (rs.next()) {
				id = rs.getLong(1);
			}
			rs.close();
			ps.close();
			return (id);
		} catch (final Exception e) {
			Logger.getLogger("log_file").error("RneDAO.registrarConsulta: " + e.toString());
			return (0);
		} finally {
			cerrar(cn);
		}
	}

	/** Deja al dia lo que dijo la CRC de cada inscrito que devolvio. */
	public static void guardarInscritos(final Collection<Inscrito> inscritos) {
		if (inscritos == null || inscritos.isEmpty()) {
			return;
		}
		final ConexionBaseDatos con = new ConexionBaseDatos();
		Connection cn = null;
		try {
			cn = con.obtenerConexionBDPrincipal();
			final PreparedStatement ps = cn.prepareStatement(
					"INSERT INTO crm.rne_inscrito (tipo, llave, correo, aplicacion, sms, llamada, tipo_linea,"
							+ " inscrito_desde, primera_vez, ultima_vez)"
							+ " VALUES (?, ?, ?, ?, ?, ?, ?, ?, NOW(), NOW())"
							+ " ON DUPLICATE KEY UPDATE correo = ?, aplicacion = ?, sms = ?, llamada = ?,"
							+ " tipo_linea = ?, inscrito_desde = ?, ultima_vez = NOW()");
			int lote = 0;
			for (final Inscrito i : inscritos) {
				final Timestamp desde = fecha(i.inscritoDesde);
				int k = 1;
				ps.setString(k++, i.tipo);
				ps.setString(k++, recortar(i.llave, 120));
				ps.setString(k++, sn(i.correo));
				ps.setString(k++, sn(i.aplicacion));
				ps.setString(k++, sn(i.sms));
				ps.setString(k++, sn(i.llamada));
				ps.setString(k++, recortar(i.tipoLinea, 20));
				ps.setTimestamp(k++, desde);
				ps.setString(k++, sn(i.correo));
				ps.setString(k++, sn(i.aplicacion));
				ps.setString(k++, sn(i.sms));
				ps.setString(k++, sn(i.llamada));
				ps.setString(k++, recortar(i.tipoLinea, 20));
				ps.setTimestamp(k++, desde);
				ps.addBatch();
				if (++lote % 500 == 0) {
					ps.executeBatch();
				}
			}
			ps.executeBatch();
			ps.close();
		} catch (final Exception e) {
			Logger.getLogger("log_file").error("RneDAO.guardarInscritos: " + e.toString());
		} finally {
			cerrar(cn);
		}
	}

	// =======================================================================
	// Tandas de publicidad
	// =======================================================================

	/** Los destinatarios que aun no salen de una tanda. */
	public static ArrayList<Pendiente> pendientesDeTanda(final long idEnvio) {
		final ArrayList<Pendiente> lista = new ArrayList<Pendiente>();
		final ConexionBaseDatos con = new ConexionBaseDatos();
		Connection cn = null;
		try {
			cn = con.obtenerConexionBDPrincipal();
			final PreparedStatement ps = cn.prepareStatement(
					"SELECT idpersona, destino FROM crm.campana_destinatario WHERE idenvio = ? AND estado = 'PENDIENTE'");
			ps.setLong(1, idEnvio);
			final ResultSet rs = ps.executeQuery();
			while (rs.next()) {
				final Pendiente p = new Pendiente();
				p.idPersona = rs.getLong("idpersona");
				p.destino = rs.getString("destino") == null ? "" : rs.getString("destino");
				lista.add(p);
			}
			rs.close();
			ps.close();
		} catch (final Exception e) {
			Logger.getLogger("log_file").error("RneDAO.pendientesDeTanda: " + e.toString());
			return (null);
		} finally {
			cerrar(cn);
		}
		return (lista);
	}

	/**
	 * Saca de la tanda a quienes estan en el RNE para ese canal. No se borran:
	 * quedan con estado EXCLUIDO y el motivo, para poder mostrar despues que se
	 * consulto y por que no se les escribio.
	 *
	 * @param excluidos idpersona -> el motivo
	 * @return cuantos se excluyeron, o -1 si fallo
	 */
	public static int excluirDeTanda(final long idEnvio, final Map<Long, String> excluidos) {
		if (excluidos == null || excluidos.isEmpty()) {
			return (0);
		}
		final ConexionBaseDatos con = new ConexionBaseDatos();
		Connection cn = null;
		try {
			cn = con.obtenerConexionBDPrincipal();
			final PreparedStatement ps = cn.prepareStatement(
					"UPDATE crm.campana_destinatario SET estado = 'EXCLUIDO', detalle = ?"
							+ " WHERE idenvio = ? AND idpersona = ? AND estado = 'PENDIENTE'");
			int lote = 0;
			for (final Map.Entry<Long, String> e : excluidos.entrySet()) {
				ps.setString(1, recortar(e.getValue(), 300));
				ps.setLong(2, idEnvio);
				ps.setLong(3, e.getKey().longValue());
				ps.addBatch();
				if (++lote % 500 == 0) {
					ps.executeBatch();
				}
			}
			ps.executeBatch();
			ps.close();

			//El publico de la tanda es a quien SI se le va a escribir.
			final PreparedStatement psUp = cn.prepareStatement(
					"UPDATE crm.campana_envio e SET e.publico = (SELECT COUNT(*) FROM crm.campana_destinatario d"
							+ " WHERE d.idenvio = e.idenvio AND d.estado <> 'EXCLUIDO') WHERE e.idenvio = ?");
			psUp.setLong(1, idEnvio);
			psUp.executeUpdate();
			psUp.close();
			return (excluidos.size());
		} catch (final Exception e) {
			Logger.getLogger("log_file").error("RneDAO.excluirDeTanda: " + e.toString());
			return (-1);
		} finally {
			cerrar(cn);
		}
	}

	// =======================================================================

	private static String sn(final Boolean b) {
		return (b == null ? null : (b.booleanValue() ? "S" : "N"));
	}

	/** "2024-04-22 16:05:26" -> Timestamp; null si no se entiende. */
	private static Timestamp fecha(final String texto) {
		if (texto == null || !texto.matches("\\d{4}-\\d{2}-\\d{2} \\d{2}:\\d{2}:\\d{2}.*")) {
			return (null);
		}
		try {
			return (Timestamp.valueOf(texto.substring(0, 19)));
		} catch (final Exception e) {
			return (null);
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
			Logger.getLogger("log_file").error("RneDAO: no cerro la conexion, " + e.toString());
		}
	}
}
