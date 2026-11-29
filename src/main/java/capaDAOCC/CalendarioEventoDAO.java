package capaDAOCC;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

import org.apache.log4j.Logger;

import capaModeloCC.CalendarioEvento;
import conexionCC.ConexionBaseDatos;

/**
 * Acceso a datos para el Calendario de Fechas Especiales, Festivos, Partidos y Eventos.
 * Tabla: pizzaamericana.calendario_evento
 */
public class CalendarioEventoDAO {

    private static final Logger logger = Logger.getLogger("log_file");

    private static final String SELECT_BASE =
            "SELECT idevento, fecha, DATE_FORMAT(hora, '%H:%i') AS hora_str, titulo, categoria, descripcion, "
            + "impacto_esperado, tiendas_afectadas, usuario_registra, DATE_FORMAT(creado_en, '%Y-%m-%d %H:%i') AS creado_en_str, "
            + "usuario_modifica, DATE_FORMAT(modificado_en, '%Y-%m-%d %H:%i') AS modificado_en_str, activo "
            + "FROM pizzaamericana.calendario_evento ";

    /**
     * Lista los eventos activos dentro de un rango de fechas con filtros opcionales.
     */
    public static List<CalendarioEvento> listar(String fechaDesde, String fechaHasta, String categoria, String filtro) {
        List<CalendarioEvento> lista = new ArrayList<>();
        StringBuilder sql = new StringBuilder(SELECT_BASE);
        sql.append("WHERE activo = 'S' AND fecha >= ? AND fecha <= ? ");

        if (categoria != null && !categoria.trim().isEmpty() && !"TODAS".equalsIgnoreCase(categoria.trim())) {
            sql.append("AND categoria = ? ");
        }
        if (filtro != null && !filtro.trim().isEmpty()) {
            sql.append("AND (titulo LIKE ? OR descripcion LIKE ?) ");
        }
        sql.append("ORDER BY fecha ASC, hora ASC, idevento ASC");

        try (Connection con = new ConexionBaseDatos().obtenerConexionBDPrincipal();
             PreparedStatement ps = con.prepareStatement(sql.toString())) {

            int idx = 1;
            ps.setString(idx++, fechaDesde);
            ps.setString(idx++, fechaHasta);

            if (categoria != null && !categoria.trim().isEmpty() && !"TODAS".equalsIgnoreCase(categoria.trim())) {
                ps.setString(idx++, categoria.trim().toUpperCase());
            }
            if (filtro != null && !filtro.trim().isEmpty()) {
                String f = "%" + filtro.trim() + "%";
                ps.setString(idx++, f);
                ps.setString(idx++, f);
            }

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(mapear(rs));
                }
            }
        } catch (Exception e) {
            logger.error("CalendarioEventoDAO.listar: " + e.getMessage(), e);
        }
        return lista;
    }

    /**
     * Lista los eventos de los próximos N días a partir de hoy (utilizado por el programador de publicidad).
     */
    public static List<CalendarioEvento> proximos(int dias) {
        List<CalendarioEvento> lista = new ArrayList<>();
        String sql = SELECT_BASE
                + "WHERE activo = 'S' AND fecha >= CURDATE() AND fecha <= DATE_ADD(CURDATE(), INTERVAL ? DAY) "
                + "ORDER BY fecha ASC, hora ASC, idevento ASC";

        try (Connection con = new ConexionBaseDatos().obtenerConexionBDPrincipal();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, Math.max(1, dias));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(mapear(rs));
                }
            }
        } catch (Exception e) {
            logger.error("CalendarioEventoDAO.proximos: " + e.getMessage(), e);
        }
        return lista;
    }

    /**
     * Obtiene un evento por su ID.
     */
    public static CalendarioEvento obtener(int idevento) {
        String sql = SELECT_BASE + "WHERE idevento = ?";
        try (Connection con = new ConexionBaseDatos().obtenerConexionBDPrincipal();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, idevento);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapear(rs);
                }
            }
        } catch (Exception e) {
            logger.error("CalendarioEventoDAO.obtener: " + e.getMessage(), e);
        }
        return null;
    }

    /**
     * Crea un nuevo evento en el calendario.
     */
    public static int crear(CalendarioEvento e) {
        String sql = "INSERT INTO pizzaamericana.calendario_evento "
                + "(fecha, hora, titulo, categoria, descripcion, impacto_esperado, tiendas_afectadas, usuario_registra, activo) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, 'S')";

        try (Connection con = new ConexionBaseDatos().obtenerConexionBDPrincipal();
             PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            ps.setString(1, e.getFecha());
            ps.setString(2, sanitizarHora(e.getHora()));
            ps.setString(3, e.getTitulo());
            ps.setString(4, e.getCategoria());
            ps.setString(5, e.getDescripcion());
            ps.setString(6, e.getImpactoEsperado());
            ps.setString(7, e.getTiendasAfectadas());
            ps.setString(8, e.getUsuarioRegistra());

            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        } catch (Exception ex) {
            logger.error("CalendarioEventoDAO.crear: " + ex.getMessage(), ex);
        }
        return 0;
    }

    /**
     * Actualiza un evento existente.
     */
    public static boolean modificar(CalendarioEvento e) {
        String sql = "UPDATE pizzaamericana.calendario_evento SET "
                + "fecha = ?, hora = ?, titulo = ?, categoria = ?, descripcion = ?, "
                + "impacto_esperado = ?, tiendas_afectadas = ?, usuario_modifica = ?, modificado_en = NOW() "
                + "WHERE idevento = ?";

        try (Connection con = new ConexionBaseDatos().obtenerConexionBDPrincipal();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, e.getFecha());
            ps.setString(2, sanitizarHora(e.getHora()));
            ps.setString(3, e.getTitulo());
            ps.setString(4, e.getCategoria());
            ps.setString(5, e.getDescripcion());
            ps.setString(6, e.getImpactoEsperado());
            ps.setString(7, e.getTiendasAfectadas());
            ps.setString(8, e.getUsuarioModifica());
            ps.setInt(9, e.getIdevento());

            return ps.executeUpdate() > 0;
        } catch (Exception ex) {
            logger.error("CalendarioEventoDAO.modificar: " + ex.getMessage(), ex);
        }
        return false;
    }

    /**
     * Eliminación lógica de un evento (activo = 'N').
     */
    public static boolean eliminar(int idevento, String usuario) {
        String sql = "UPDATE pizzaamericana.calendario_evento SET "
                + "activo = 'N', usuario_modifica = ?, modificado_en = NOW() "
                + "WHERE idevento = ?";

        try (Connection con = new ConexionBaseDatos().obtenerConexionBDPrincipal();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, usuario != null ? usuario : "");
            ps.setInt(2, idevento);
            return ps.executeUpdate() > 0;
        } catch (Exception ex) {
            logger.error("CalendarioEventoDAO.eliminar: " + ex.getMessage(), ex);
        }
        return false;
    }

    private static CalendarioEvento mapear(ResultSet rs) throws Exception {
        CalendarioEvento e = new CalendarioEvento();
        e.setIdevento(rs.getInt("idevento"));
        e.setFecha(rs.getString("fecha"));
        e.setHora(rs.getString("hora_str") != null ? rs.getString("hora_str") : "00:00");
        e.setTitulo(rs.getString("titulo"));
        e.setCategoria(rs.getString("categoria"));
        e.setDescripcion(rs.getString("descripcion") != null ? rs.getString("descripcion") : "");
        e.setImpactoEsperado(rs.getString("impacto_esperado"));
        e.setTiendasAfectadas(rs.getString("tiendas_afectadas"));
        e.setUsuarioRegistra(rs.getString("usuario_registra"));
        e.setCreadoEn(rs.getString("creado_en_str"));
        e.setUsuarioModifica(rs.getString("usuario_modifica"));
        e.setModificadoEn(rs.getString("modificado_en_str"));
        e.setActivo(rs.getString("activo"));
        return e;
    }

    private static String sanitizarHora(String h) {
        if (h == null || h.trim().isEmpty()) {
            return "00:00:00";
        }
        String t = h.trim();
        if (t.matches("\\d{2}:\\d{2}")) {
            return t + ":00";
        }
        if (t.matches("\\d{2}:\\d{2}:\\d{2}")) {
            return t;
        }
        return "00:00:00";
    }
}
