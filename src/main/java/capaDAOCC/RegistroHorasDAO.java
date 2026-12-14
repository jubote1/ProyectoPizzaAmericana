package capaDAOCC;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.apache.log4j.Logger;

import capaModeloCC.RegistroHoras;
import conexionCC.ConexionBaseDatos;

/** Horas de las personas de medio tiempo no vinculadas. */
public class RegistroHorasDAO {

	private static final String SELECCION = "select h.idregistro, h.idusuario, u.nombre_largo, h.fecha, "
			+ "time_format(h.hora_ingreso, '%H:%i') ingreso, time_format(h.hora_salida, '%H:%i') salida, "
			+ "h.minutos, h.observacion, h.estado, rv.nombre_largo revisa, h.motivo_rechazo "
			+ "from registro_horas h join usuario u on u.id = h.idusuario "
			+ "left join usuario rv on rv.id = h.idusuario_revisa ";

	private static Connection conectar() {
		return new ConexionBaseDatos().obtenerConexionBDPrincipal();
	}

	private static void anotar(Exception e) {
		Logger.getLogger("log_file").error("RegistroHorasDAO: " + e);
	}

	private static List<RegistroHoras> consultar(String condicion, Object... valores) throws SQLException {
		List<RegistroHoras> lista = new ArrayList<RegistroHoras>();
		try (Connection con = conectar(); PreparedStatement ps = con.prepareStatement(SELECCION + condicion)) {
			for (int i = 0; i < valores.length; i++) {
				ps.setObject(i + 1, valores[i]);
			}
			try (ResultSet rs = ps.executeQuery()) {
				while (rs.next()) {
					RegistroHoras r = new RegistroHoras();
					r.setIdRegistro(rs.getInt("idregistro"));
					r.setIdUsuario(rs.getInt("idusuario"));
					r.setPersona(rs.getString("nombre_largo"));
					r.setFecha(LocalDate.parse(rs.getString("fecha")));
					r.setIngreso(rs.getString("ingreso"));
					r.setSalida(rs.getString("salida"));
					r.setMinutos(rs.getInt("minutos"));
					r.setObservacion(rs.getString("observacion"));
					r.setEstado(rs.getString("estado"));
					r.setRevisa(rs.getString("revisa"));
					r.setMotivoRechazo(rs.getString("motivo_rechazo"));
					lista.add(r);
				}
			}
		}
		return lista;
	}

	public static List<RegistroHoras> delUsuario(int idUsuario, LocalDate desde) throws SQLException {
		return consultar("where h.idusuario = ? and h.fecha >= ? order by h.fecha desc, h.hora_ingreso desc", idUsuario,
				desde.toString());
	}

	public static List<RegistroHoras> entre(LocalDate desde, LocalDate hasta) throws SQLException {
		return consultar("where h.fecha between ? and ? order by u.nombre_largo, h.fecha, h.hora_ingreso",
				desde.toString(), hasta.toString());
	}

	public static List<RegistroHoras> pendientes() throws SQLException {
		return consultar("where h.estado = 'PENDIENTE' order by h.fecha, u.nombre_largo, h.hora_ingreso");
	}

	public static boolean insertar(RegistroHoras r) {
		String sql = "insert into registro_horas (idusuario, fecha, hora_ingreso, hora_salida, minutos, observacion, "
				+ "estado, creado) values (?, ?, ?, ?, ?, ?, 'PENDIENTE', now())";
		try (Connection con = conectar(); PreparedStatement ps = con.prepareStatement(sql)) {
			ps.setInt(1, r.getIdUsuario());
			ps.setString(2, r.getFecha().toString());
			ps.setString(3, r.getIngreso());
			ps.setString(4, r.getSalida());
			ps.setInt(5, r.getMinutos());
			ps.setString(6, r.getObservacion());
			return ps.executeUpdate() == 1;
		} catch (Exception e) {
			anotar(e);
			return false;
		}
	}

	/** Solo el dueno, y solo mientras nadie lo haya revisado. */
	public static boolean borrarPendiente(int idRegistro, int idUsuario) {
		String sql = "delete from registro_horas where idregistro = ? and idusuario = ? and estado = 'PENDIENTE'";
		try (Connection con = conectar(); PreparedStatement ps = con.prepareStatement(sql)) {
			ps.setInt(1, idRegistro);
			ps.setInt(2, idUsuario);
			return ps.executeUpdate() == 1;
		} catch (Exception e) {
			anotar(e);
			return false;
		}
	}

	/** Nadie revisa sus propias horas. */
	public static int decidir(int idRegistro, String estado, int idRevisa, String motivo) {
		String sql = "update registro_horas set estado = ?, idusuario_revisa = ?, fecha_revision = now(), "
				+ "motivo_rechazo = ? where idregistro = ? and idusuario <> ?";
		try (Connection con = conectar(); PreparedStatement ps = con.prepareStatement(sql)) {
			ps.setString(1, estado);
			ps.setInt(2, idRevisa);
			ps.setString(3, motivo);
			ps.setInt(4, idRegistro);
			ps.setInt(5, idRevisa);
			return ps.executeUpdate();
		} catch (Exception e) {
			anotar(e);
			return 0;
		}
	}

	/** Nombres de quienes tienen el rol de registrar, aunque no hayan registrado nada. */
	public static List<String> personasConRol(String rol) throws SQLException {
		List<String> nombres = new ArrayList<String>();
		String sql = "select u.nombre_largo from usuario_rol ur join rol r on r.idrol = ur.idrol "
				+ "join usuario u on u.id = ur.idusuario where r.nombre = ? and u.activo = 1 order by u.nombre_largo";
		try (Connection con = conectar(); PreparedStatement ps = con.prepareStatement(sql)) {
			ps.setString(1, rol);
			try (ResultSet rs = ps.executeQuery()) {
				while (rs.next()) {
					nombres.add(rs.getString(1));
				}
			}
		}
		return nombres;
	}

	public static boolean hayRegistrosHasta(LocalDate fecha) {
		try (Connection con = conectar();
				PreparedStatement ps = con.prepareStatement("select 1 from registro_horas where fecha <= ? limit 1")) {
			ps.setString(1, fecha.toString());
			try (ResultSet rs = ps.executeQuery()) {
				return rs.next();
			}
		} catch (Exception e) {
			anotar(e);
			return false;
		}
	}

	/** true si esta corrida se quedo con la semana; false si ya se informo. */
	public static boolean apartarSemana(LocalDate inicio) {
		try (Connection con = conectar();
				PreparedStatement ps = con.prepareStatement(
						"insert ignore into registro_horas_envio (semana_inicio, enviado) values (?, now())")) {
			ps.setString(1, inicio.toString());
			return ps.executeUpdate() == 1;
		} catch (Exception e) {
			anotar(e);
			return false;
		}
	}

	/** Si el correo no salio, para que se vuelva a intentar. */
	public static void soltarSemana(LocalDate inicio) {
		try (Connection con = conectar(); Statement st = con.createStatement()) {
			st.executeUpdate("delete from registro_horas_envio where semana_inicio = '" + inicio + "'");
		} catch (Exception e) {
			anotar(e);
		}
	}
}
