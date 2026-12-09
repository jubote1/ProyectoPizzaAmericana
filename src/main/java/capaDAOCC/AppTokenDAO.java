package capaDAOCC;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;

import org.apache.log4j.Logger;

import capaModeloCC.AppToken;
import conexionCC.ConexionBaseDatos;

/**
 * Acceso a pizzaamericana.app_token: los tokens vivos de las apps moviles.
 *
 * El token en claro no entra ni sale de aqui: todo se maneja por su resumen SHA-256
 * (ver capaSeguridad.TokenApp). Asi, una copia de la base no permite entrar.
 *
 * Escrito el 2026-12-09.
 */
public class AppTokenDAO {

	/**
	 * Guarda un token recien emitido. Devuelve el id, o 0 si no se pudo guardar
	 * (y entonces NO se le debe entregar el token a nadie).
	 */
	public static int insertar(final String aplicacion, final String tokenHash, final int idEmpleado,
			final int idTienda, final String nombre, final boolean administrador, final int horasVigencia,
			final String ip, final String versionApp) {
		final Logger logger = Logger.getLogger("log_file");
		final ConexionBaseDatos con = new ConexionBaseDatos();
		final Connection con1 = con.obtenerConexionBDPrincipal();
		int id = 0;
		try {
			final String consulta = "insert into app_token (aplicacion, token_hash, idempleado, idtienda, nombre, "
					+ "administrador, vence, ip_emision, version_app) "
					+ "values (?, ?, ?, ?, ?, ?, date_add(now(), interval ? hour), ?, ?)";
			final PreparedStatement ps = con1.prepareStatement(consulta,
					java.sql.Statement.RETURN_GENERATED_KEYS);
			ps.setString(1, aplicacion);
			ps.setString(2, tokenHash);
			ps.setInt(3, idEmpleado);
			ps.setInt(4, idTienda);
			ps.setString(5, nombre == null ? "" : nombre);
			ps.setString(6, administrador ? "S" : "N");
			ps.setInt(7, horasVigencia);
			ps.setString(8, ip == null ? "" : ip);
			ps.setString(9, versionApp == null ? "" : versionApp);
			ps.executeUpdate();
			final ResultSet llaves = ps.getGeneratedKeys();
			if (llaves.next()) {
				id = llaves.getInt(1);
			}
			llaves.close();
			ps.close();
		} catch (final Exception e) {
			logger.error("No se pudo guardar el token de app: " + e.toString());
			id = 0;
		} finally {
			try {
				con1.close();
			} catch (final Exception e) {
			}
		}
		return (id);
	}

	/**
	 * Busca un token vivo por su resumen. Devuelve null si no existe, si vencio o si fue
	 * revocado: desde afuera los tres casos son el mismo y no se distinguen a proposito.
	 */
	public static AppToken buscarVigente(final String tokenHash) {
		final ConexionBaseDatos con = new ConexionBaseDatos();
		final Connection con1 = con.obtenerConexionBDPrincipal();
		AppToken token = null;
		try {
			final String consulta = "select idtoken, aplicacion, idempleado, idtienda, nombre, administrador, vence "
					+ "from app_token where token_hash = ? and revocado = 'N' and vence > now()";
			final PreparedStatement ps = con1.prepareStatement(consulta);
			ps.setString(1, tokenHash);
			final ResultSet rs = ps.executeQuery();
			if (rs.next()) {
				token = new AppToken();
				token.setIdToken(rs.getInt("idtoken"));
				token.setAplicacion(rs.getString("aplicacion"));
				token.setIdEmpleado(rs.getInt("idempleado"));
				token.setIdTienda(rs.getInt("idtienda"));
				token.setNombre(rs.getString("nombre"));
				token.setAdministrador("S".equalsIgnoreCase(rs.getString("administrador")));
				token.setVence(rs.getTimestamp("vence"));
			}
			rs.close();
			ps.close();
		} catch (final Exception e) {
			//Si la tabla no existe todavia o la base no contesta, se devuelve null: el
			//filtro lo trata como "no trae token", que en modo LOG no bloquea nada.
			token = null;
		} finally {
			try {
				con1.close();
			} catch (final Exception e) {
			}
		}
		return (token);
	}

	/**
	 * Anota que el token se uso. Se llama como mucho una vez por minuto por token
	 * (lo controla quien llama): escribir en cada peticion seria una escritura por
	 * cada llamada de cada celular.
	 */
	public static void marcarUso(final int idToken, final int llamadas) {
		final ConexionBaseDatos con = new ConexionBaseDatos();
		final Connection con1 = con.obtenerConexionBDPrincipal();
		try {
			final PreparedStatement ps = con1
					.prepareStatement("update app_token set ultimo_uso = now(), usos = usos + ? where idtoken = ?");
			ps.setInt(1, llamadas);
			ps.setInt(2, idToken);
			ps.executeUpdate();
			ps.close();
		} catch (final Exception e) {
			//Es una estadistica: si falla, la peticion sigue igual.
		} finally {
			try {
				con1.close();
			} catch (final Exception e) {
			}
		}
	}

	/**
	 * Saca a una persona: revoca todos sus tokens vivos de esa app. Es lo que hoy no se
	 * puede hacer cuando alguien se va o pierde el telefono.
	 * Devuelve cuantos tokens quedaron revocados.
	 */
	public static int revocarEmpleado(final String aplicacion, final int idEmpleado, final String quien) {
		final Logger logger = Logger.getLogger("log_file");
		final ConexionBaseDatos con = new ConexionBaseDatos();
		final Connection con1 = con.obtenerConexionBDPrincipal();
		int filas = 0;
		try {
			final PreparedStatement ps = con1.prepareStatement("update app_token set revocado = 'S', "
					+ "revocado_por = ?, revocado_el = now() "
					+ "where aplicacion = ? and idempleado = ? and revocado = 'N'");
			ps.setString(1, quien == null ? "" : quien);
			ps.setString(2, aplicacion);
			ps.setInt(3, idEmpleado);
			filas = ps.executeUpdate();
			ps.close();
		} catch (final Exception e) {
			logger.error("No se pudo revocar el token de app: " + e.toString());
			filas = 0;
		} finally {
			try {
				con1.close();
			} catch (final Exception e) {
			}
		}
		return (filas);
	}

	/**
	 * Borra los tokens vencidos hace mas de una semana. La tabla no tiene por que crecer
	 * para siempre: un token vencido ya no sirve para nada.
	 */
	public static int limpiarVencidos() {
		final ConexionBaseDatos con = new ConexionBaseDatos();
		final Connection con1 = con.obtenerConexionBDPrincipal();
		int filas = 0;
		try {
			final PreparedStatement ps = con1
					.prepareStatement("delete from app_token where vence < date_sub(now(), interval 7 day)");
			filas = ps.executeUpdate();
			ps.close();
		} catch (final Exception e) {
			filas = 0;
		} finally {
			try {
				con1.close();
			} catch (final Exception e) {
			}
		}
		return (filas);
	}

	/**
	 * Resuelve quien es el dueno de una clave rapida en general.empleado (el maestro de
	 * empleados del central). Devuelve null si esa clave no existe alli o si la persona
	 * ya no esta activa.
	 *
	 * OJO: NO todos los domiciliarios estan aqui. Los temporales y los usuarios creados
	 * solo en una tienda viven en la base de esa tienda, y para ellos esto devuelve null:
	 * /AppLogin cae entonces a preguntarle a la tienda. Medido el 2026-12-09 sobre siete
	 * dias de log_avanzar_estado_app: 32 de 64 claves distintas resolvian aqui, que son
	 * el 77% de las llamadas.
	 */
	public static AppToken resolverEmpleadoPorClave(final String claveRapida) {
		if (claveRapida == null || claveRapida.trim().length() == 0) {
			return (null);
		}
		final ConexionBaseDatos con = new ConexionBaseDatos();
		final Connection con1 = con.obtenerConexionBDGeneral();
		AppToken empleado = null;
		try {
			final PreparedStatement ps = con1.prepareStatement("select id, nombre_largo, administrador "
					+ "from empleado where claverapida = ? and activo = 0x31");
			ps.setString(1, claveRapida);
			final ResultSet rs = ps.executeQuery();
			if (rs.next()) {
				empleado = new AppToken();
				empleado.setIdEmpleado(rs.getInt("id"));
				empleado.setNombre(rs.getString("nombre_largo"));
				empleado.setAdministrador("S".equalsIgnoreCase(rs.getString("administrador")));
			}
			rs.close();
			ps.close();
		} catch (final Exception e) {
			empleado = null;
		} finally {
			try {
				con1.close();
			} catch (final Exception e) {
			}
		}
		return (empleado);
	}
}
