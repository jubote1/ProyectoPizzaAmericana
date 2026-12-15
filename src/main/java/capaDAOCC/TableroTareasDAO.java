package capaDAOCC;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

import capaModeloCC.OpcionTablero;
import capaModeloCC.TareaTablero;
import conexionCC.ConexionBaseDatos;

/** Tablero de tareas del equipo: columnas, tarjetas y anotaciones. */
public class TableroTareasDAO {

	private static final String SELECCION = "select t.idtarea, t.titulo, t.descripcion, t.idestado, e.nombre estado, "
			+ "coalesce(t.idpersona, 0) idpersona, p.nombre persona, p.area, t.solicitante, "
			+ "date_format(t.fecha_compromiso, '%Y-%m-%d') compromiso, t.orden, "
			+ "date_format(t.creado, '%Y-%m-%d %H:%i') creado, "
			+ "(select count(*) from tablero_nota n where n.idtarea = t.idtarea) notas "
			+ "from tablero_tarea t join tablero_estado e on e.idestado = t.idestado "
			+ "left join tablero_persona p on p.idpersona = t.idpersona ";

	private static Connection conectar() {
		return new ConexionBaseDatos().obtenerConexionBDPrincipal();
	}

	private static List<OpcionTablero> opciones(final String consulta) throws SQLException {
		final List<OpcionTablero> lista = new ArrayList<OpcionTablero>();
		try (Connection con = conectar();
				PreparedStatement ps = con.prepareStatement(consulta);
				ResultSet rs = ps.executeQuery()) {
			while (rs.next()) {
				final OpcionTablero o = new OpcionTablero();
				o.setId(rs.getInt(1));
				o.setNombre(rs.getString(2));
				o.setDetalle(rs.getString(3));
				o.setOrden(rs.getInt(4));
				lista.add(o);
			}
		}
		return (lista);
	}

	/** Las columnas del tablero, de izquierda a derecha. */
	public static List<OpcionTablero> estados() throws SQLException {
		return (opciones("select idestado, nombre, es_final, orden from tablero_estado "
				+ "where activo = 'S' order by orden, idestado"));
	}

	/** A quien se le puede asignar una tarea. */
	public static List<OpcionTablero> personas() throws SQLException {
		return (opciones("select idpersona, nombre, area, orden from tablero_persona "
				+ "where activo = 'S' order by orden, nombre"));
	}

	/** Todas las tarjetas, ya ordenadas como quedaron en su columna. */
	public static List<TareaTablero> tareas() throws SQLException {
		final List<TareaTablero> lista = new ArrayList<TareaTablero>();
		try (Connection con = conectar();
				PreparedStatement ps = con.prepareStatement(SELECCION + "order by t.idestado, t.orden, t.idtarea");
				ResultSet rs = ps.executeQuery()) {
			while (rs.next()) {
				final TareaTablero t = new TareaTablero();
				t.setIdTarea(rs.getInt("idtarea"));
				t.setTitulo(rs.getString("titulo"));
				t.setDescripcion(rs.getString("descripcion"));
				t.setIdEstado(rs.getInt("idestado"));
				t.setEstado(rs.getString("estado"));
				t.setIdPersona(rs.getInt("idpersona"));
				t.setPersona(rs.getString("persona"));
				t.setArea(rs.getString("area"));
				t.setSolicitante(rs.getString("solicitante"));
				t.setFechaCompromiso(rs.getString("compromiso"));
				t.setOrden(rs.getInt("orden"));
				t.setCreado(rs.getString("creado"));
				t.setNotas(rs.getInt("notas"));
				lista.add(t);
			}
		}
		return (lista);
	}

	/** Las anotaciones de una tarjeta, de la mas vieja a la mas nueva. */
	public static List<TareaTablero.Nota> notas(final int idTarea) throws SQLException {
		final List<TareaTablero.Nota> lista = new ArrayList<TareaTablero.Nota>();
		try (Connection con = conectar();
				PreparedStatement ps = con.prepareStatement("select idnota, texto, autor, "
						+ "date_format(creado, '%Y-%m-%d %H:%i') creado from tablero_nota "
						+ "where idtarea = ? order by creado, idnota")) {
			ps.setInt(1, idTarea);
			try (ResultSet rs = ps.executeQuery()) {
				while (rs.next()) {
					final TareaTablero.Nota n = new TareaTablero.Nota();
					n.setIdNota(rs.getInt("idnota"));
					n.setTexto(rs.getString("texto"));
					n.setAutor(rs.getString("autor"));
					n.setCreado(rs.getString("creado"));
					lista.add(n);
				}
			}
		}
		return (lista);
	}

	/**
	 * Crea la tarjeta al final de su columna y devuelve su id.
	 *
	 * El orden sale de un max()+1 sobre la columna, no de un contador en
	 * memoria: si dos personas crean una tarjeta a la vez, las dos quedan al
	 * final y ninguna pisa a la otra.
	 */
	public static int crear(final TareaTablero t, final int idUsuario) throws SQLException {
		try (Connection con = conectar();
				PreparedStatement ps = con.prepareStatement("insert into tablero_tarea "
						+ "(titulo, descripcion, idestado, idpersona, solicitante, fecha_compromiso, orden, creado, idusuario_crea) "
						+ "values (?, ?, ?, ?, ?, ?, "
						+ "(select coalesce(max(x.orden), 0) + 1 from (select orden, idestado from tablero_tarea) x where x.idestado = ?), "
						+ "now(), ?)", Statement.RETURN_GENERATED_KEYS)) {
			ps.setString(1, t.getTitulo());
			ps.setString(2, t.getDescripcion());
			ps.setInt(3, t.getIdEstado());
			fijarPersona(ps, 4, t.getIdPersona());
			ps.setString(5, t.getSolicitante());
			fijarFecha(ps, 6, t.getFechaCompromiso());
			ps.setInt(7, t.getIdEstado());
			ps.setInt(8, idUsuario);
			ps.executeUpdate();
			try (ResultSet rs = ps.getGeneratedKeys()) {
				return (rs.next() ? rs.getInt(1) : 0);
			}
		}
	}

	/** Guarda los datos de la tarjeta. No toca ni la columna ni el orden. */
	public static boolean actualizar(final TareaTablero t) throws SQLException {
		try (Connection con = conectar();
				PreparedStatement ps = con.prepareStatement("update tablero_tarea set titulo = ?, descripcion = ?, "
						+ "idpersona = ?, solicitante = ?, fecha_compromiso = ?, actualizado = now() where idtarea = ?")) {
			ps.setString(1, t.getTitulo());
			ps.setString(2, t.getDescripcion());
			fijarPersona(ps, 3, t.getIdPersona());
			ps.setString(4, t.getSolicitante());
			fijarFecha(ps, 5, t.getFechaCompromiso());
			ps.setInt(6, t.getIdTarea());
			return (ps.executeUpdate() > 0);
		}
	}

	/**
	 * Deja la tarjeta en la columna indicada y reescribe el orden de esa
	 * columna con la lista que mando la pantalla.
	 *
	 * Va todo en UNA transaccion: si se cayera a la mitad, la tarjeta quedaria
	 * movida con el resto de la columna en el orden viejo, y el tablero se
	 * veria distinto para cada quien hasta que alguien volviera a arrastrar.
	 */
	public static boolean mover(final int idTarea, final int idEstado, final List<Integer> ordenColumna)
			throws SQLException {
		Connection con = null;
		try {
			con = conectar();
			con.setAutoCommit(false);
			try (PreparedStatement ps = con.prepareStatement(
					"update tablero_tarea set idestado = ?, actualizado = now() where idtarea = ?")) {
				ps.setInt(1, idEstado);
				ps.setInt(2, idTarea);
				if (ps.executeUpdate() == 0) {
					con.rollback();
					return (false);
				}
			}
			try (PreparedStatement ps = con
					.prepareStatement("update tablero_tarea set orden = ? where idtarea = ? and idestado = ?")) {
				for (int i = 0; i < ordenColumna.size(); i++) {
					ps.setInt(1, i + 1);
					ps.setInt(2, ordenColumna.get(i).intValue());
					ps.setInt(3, idEstado);
					ps.addBatch();
				}
				ps.executeBatch();
			}
			con.commit();
			return (true);
		} catch (final SQLException e) {
			if (con != null) {
				try {
					con.rollback();
				} catch (final SQLException e1) {
					// Se reporta la falla original, que es la que explica que paso.
				}
			}
			throw e;
		} finally {
			if (con != null) {
				try {
					con.setAutoCommit(true);
					con.close();
				} catch (final SQLException e) {
					// Cerrar no debe tapar lo que haya pasado antes.
				}
			}
		}
	}

	/** Agrega una anotacion. Devuelve false si la tarjeta ya no existe. */
	public static boolean agregarNota(final int idTarea, final String texto, final String autor, final int idUsuario)
			throws SQLException {
		try (Connection con = conectar();
				PreparedStatement ps = con.prepareStatement("insert into tablero_nota (idtarea, texto, autor, idusuario, creado) "
						+ "select ?, ?, ?, ?, now() from tablero_tarea where idtarea = ?")) {
			ps.setInt(1, idTarea);
			ps.setString(2, texto);
			ps.setString(3, autor);
			ps.setInt(4, idUsuario);
			ps.setInt(5, idTarea);
			return (ps.executeUpdate() > 0);
		}
	}

	/** Borra la tarjeta y sus anotaciones. */
	public static boolean borrar(final int idTarea) throws SQLException {
		try (Connection con = conectar()) {
			try (PreparedStatement ps = con.prepareStatement("delete from tablero_nota where idtarea = ?")) {
				ps.setInt(1, idTarea);
				ps.executeUpdate();
			}
			try (PreparedStatement ps = con.prepareStatement("delete from tablero_tarea where idtarea = ?")) {
				ps.setInt(1, idTarea);
				return (ps.executeUpdate() > 0);
			}
		}
	}

	/** Sin asignar se guarda como NULL, no como 0: 0 no es nadie. */
	private static void fijarPersona(final PreparedStatement ps, final int posicion, final int idPersona)
			throws SQLException {
		if (idPersona > 0) {
			ps.setInt(posicion, idPersona);
		} else {
			ps.setNull(posicion, java.sql.Types.INTEGER);
		}
	}

	/** Sin fecha de compromiso se guarda NULL, no la fecha de hoy. */
	private static void fijarFecha(final PreparedStatement ps, final int posicion, final String fecha)
			throws SQLException {
		if (fecha != null && fecha.trim().length() > 0) {
			ps.setString(posicion, fecha.trim());
		} else {
			ps.setNull(posicion, java.sql.Types.DATE);
		}
	}
}
