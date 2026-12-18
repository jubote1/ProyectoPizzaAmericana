package capaDAOCC;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.util.HashMap;
import java.util.Map;

import org.apache.log4j.Logger;
import org.json.JSONArray;
import org.json.JSONObject;

import capaSeguridad.FirebaseAuthHelper.AuthContext;
import conexionCC.ConexionBaseDatos;

/**
 * DAO para el modulo escalable de Actas Digitales en la BD general.
 * Compartido entre AppOperaciones (via ProyectoPizzaAmericana) y el Portal de Reportes.
 */
public class ActasDAO {

    private static final Logger logger = Logger.getLogger("log_file");

    private static Map<Integer, String> obtenerMapaTiendas() {
        Map<Integer, String> map = new HashMap<>();
        map.put(0, "Oficina / Bodega Central");
        map.put(6, "Contact Center");
        ConexionBaseDatos con = new ConexionBaseDatos();
        try (Connection c = con.obtenerConexionBDPrincipal();
             PreparedStatement ps = c.prepareStatement("SELECT idtienda, nombre FROM tienda");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                int id = rs.getInt("idtienda");
                if (id != 6) {
                    map.put(id, rs.getString("nombre"));
                }
            }
        } catch (Exception e) {
            logger.error("Error obtenerMapaTiendas: " + e.getMessage());
        }
        return map;
    }

    public static JSONArray obtenerTiposActaActivos() {
        JSONArray lista = new JSONArray();
        ConexionBaseDatos con = new ConexionBaseDatos();
        String sql = "SELECT idtipoacta, codigo, nombre, titulo_formato, codigo_formato, "
                   + "usa_consecutivo, consecutivo_actual, esquema_json, activo "
                   + "FROM acta_tipo WHERE activo = 1 ORDER BY idtipoacta ASC";
        try (Connection c = con.obtenerConexionBDGeneral();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                JSONObject item = new JSONObject();
                item.put("idtipoacta", rs.getInt("idtipoacta"));
                item.put("codigo", rs.getString("codigo"));
                item.put("nombre", rs.getString("nombre"));
                item.put("titulo_formato", rs.getString("titulo_formato"));
                item.put("codigo_formato", rs.getString("codigo_formato") != null ? rs.getString("codigo_formato") : "");
                item.put("usa_consecutivo", rs.getInt("usa_consecutivo") == 1);
                item.put("consecutivo_actual", rs.getInt("consecutivo_actual"));
                String esqStr = rs.getString("esquema_json");
                item.put("esquema", (esqStr != null && !esqStr.isEmpty()) ? new JSONObject(esqStr) : new JSONObject());
                lista.put(item);
            }
        } catch (Exception e) {
            logger.error("Error obtenerTiposActaActivos: " + e.getMessage());
        }
        return lista;
    }

    public static JSONArray obtenerEmpleadosActivos() {
        JSONArray lista = new JSONArray();
        ConexionBaseDatos con = new ConexionBaseDatos();
        String sql = "SELECT e.id, e.nombre AS documento, e.nombre_largo, "
                   + "COALESCE(te.descripcion, 'Colaborador') AS cargo "
                   + "FROM empleado e "
                   + "LEFT JOIN tipo_empleado te ON COALESCE(NULLIF(e.idtipoempleado, 0), e.idtipoempleado2) = te.idtipoempleado "
                   + "WHERE e.activo = '1' AND e.es_empleado = '1' "
                   + "AND e.nombre_largo NOT LIKE 'Domiciliario %' "
                   + "AND e.nombre_largo NOT LIKE '%Usuario%' "
                   + "ORDER BY e.nombre_largo ASC";
        try (Connection c = con.obtenerConexionBDGeneral();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                JSONObject emp = new JSONObject();
                emp.put("id", rs.getInt("id"));
                emp.put("documento", rs.getString("documento"));
                emp.put("nombre_largo", rs.getString("nombre_largo"));
                emp.put("cargo", rs.getString("cargo"));
                lista.put(emp);
            }
        } catch (Exception e) {
            logger.error("Error obtenerEmpleadosActivos: " + e.getMessage());
        }
        return lista;
    }

    public static JSONArray obtenerTiendasActivas() {
        JSONArray lista = new JSONArray();
        JSONObject ofi = new JSONObject();
        ofi.put("idtienda", 0);
        ofi.put("nombre", "Oficina / Bodega Central");
        lista.put(ofi);

        JSONObject cc = new JSONObject();
        cc.put("idtienda", 6);
        cc.put("nombre", "Contact Center");
        lista.put(cc);

        ConexionBaseDatos con = new ConexionBaseDatos();
        String sql = "SELECT idtienda, nombre FROM tienda "
                   + "WHERE funcional = 'S' AND idtienda NOT IN (6, 12, 14) "
                   + "AND LOWER(nombre) NOT LIKE '%bodega%' "
                   + "AND LOWER(nombre) NOT LIKE '%medayoung%' "
                   + "AND LOWER(nombre) NOT LIKE '%pruebas%' "
                   + "AND LOWER(nombre) NOT LIKE '%contact%' "
                   + "ORDER BY nombre ASC";
        try (Connection c = con.obtenerConexionBDPrincipal();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                JSONObject t = new JSONObject();
                t.put("idtienda", rs.getInt("idtienda"));
                t.put("nombre", rs.getString("nombre"));
                lista.put(t);
            }
        } catch (Exception e) {
            logger.error("Error obtenerTiendasActivas: " + e.getMessage());
        }
        return lista;
    }

    private static String placeholders(int count) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < count; i++) {
            if (i > 0) sb.append(", ");
            sb.append("?");
        }
        return sb.toString();
    }

    private static boolean usuarioPuedeVerActa(int idEmpleadoCrea, Integer idUsuarioWebCrea,
                                               Integer idEmpleadoOwner, String creadoPor, AuthContext auth) {
        if (auth == null) return false;
        if (auth.esAdminOGestionHumana) return true;

        if (idUsuarioWebCrea != null && auth.visibleUserWebIds != null && auth.visibleUserWebIds.contains(idUsuarioWebCrea)) {
            return true;
        }
        if (idEmpleadoOwner != null && auth.visibleEmpleadoIds != null && auth.visibleEmpleadoIds.contains(idEmpleadoOwner)) {
            return true;
        }
        String cp = creadoPor != null ? creadoPor.trim().toLowerCase() : "";
        if (!cp.isEmpty() && auth.visibleRefs != null && auth.visibleRefs.contains(cp)) {
            return true;
        }
        if (idUsuarioWebCrea == null && idEmpleadoOwner == null && cp.isEmpty()
                && auth.visibleEmpleadoIds != null && auth.visibleEmpleadoIds.contains(idEmpleadoCrea)) {
            return true;
        }
        return false;
    }

    public static JSONArray listarActas(String fechaInicio, String fechaFin, Integer idTipoActa,
                                        Integer idTienda, String estado, Integer idEmpleado, AuthContext auth) {
        JSONArray lista = new JSONArray();
        if (auth == null) {
            return lista;
        }
        Map<Integer, String> tiendasMap = obtenerMapaTiendas();
        ConexionBaseDatos con = new ConexionBaseDatos();

        StringBuilder sql = new StringBuilder(
            "SELECT r.idacta, r.idtipoacta, t.codigo AS tipo_codigo, t.nombre AS tipo_nombre, "
          + "t.titulo_formato, r.numero_acta, r.idempleado_crea, "
          + "COALESCE(ec.nombre_largo, 'Sistema') AS nombre_crea, "
          + "r.idempleado_colaborador, COALESCE(ecol.nombre_largo, '') AS nombre_colaborador, "
          + "r.idtienda, COALESCE(r.lugar, '') AS lugar, r.fecha_acta, "
          + "TIME_FORMAT(r.hora_inicio, '%H:%i') AS hora_inicio, "
          + "TIME_FORMAT(r.hora_fin, '%H:%i') AS hora_fin, "
          + "COALESCE(r.subtipo, '') AS subtipo, COALESCE(r.asunto, '') AS asunto, "
          + "r.estado, r.origen, DATE_FORMAT(r.fecha_creacion, '%Y-%m-%d %H:%i') AS fecha_creacion, "
          + "(SELECT COUNT(*) FROM acta_firma f WHERE f.idacta = r.idacta) AS firmas_fijas_total, "
          + "(SELECT COUNT(*) FROM acta_firma f WHERE f.idacta = r.idacta AND f.firma IS NOT NULL AND f.firma != '') AS firmas_fijas_ok, "
          + "(SELECT COUNT(*) FROM acta_tabla_fila tf WHERE tf.idacta = r.idacta AND tf.clave_tabla = 'asistencia') AS asistencias_total, "
          + "(SELECT COUNT(*) FROM acta_tabla_fila tf WHERE tf.idacta = r.idacta AND tf.clave_tabla = 'asistencia' AND tf.firma IS NOT NULL AND tf.firma != '') AS asistencias_firmadas, "
          + "(SELECT COUNT(*) FROM acta_tabla_fila tf WHERE tf.idacta = r.idacta AND tf.clave_tabla = 'compromisos') AS compromisos_total "
          + "FROM acta_registro r "
          + "JOIN acta_tipo t ON t.idtipoacta = r.idtipoacta "
          + "LEFT JOIN empleado ec ON ec.id = r.idempleado_crea "
          + "LEFT JOIN empleado ecol ON ecol.id = r.idempleado_colaborador "
          + "WHERE 1=1 "
        );

        java.util.List<Object> params = new java.util.ArrayList<>();
        if (!auth.esAdminOGestionHumana) {
            java.util.List<String> orParts = new java.util.ArrayList<>();
            if (auth.visibleUserWebIds != null && !auth.visibleUserWebIds.isEmpty()) {
                orParts.add("r.idusuario_web_crea IN (" + placeholders(auth.visibleUserWebIds.size()) + ")");
                params.addAll(auth.visibleUserWebIds);
            }
            if (auth.visibleEmpleadoIds != null && !auth.visibleEmpleadoIds.isEmpty()) {
                String empPh = placeholders(auth.visibleEmpleadoIds.size());
                orParts.add("r.idempleado_owner IN (" + empPh + ")");
                params.addAll(auth.visibleEmpleadoIds);
                orParts.add("(r.idusuario_web_crea IS NULL AND r.idempleado_owner IS NULL AND r.creado_por IS NULL AND r.idempleado_crea IN (" + empPh + "))");
                params.addAll(auth.visibleEmpleadoIds);
            }
            if (auth.visibleRefs != null && !auth.visibleRefs.isEmpty()) {
                orParts.add("LOWER(r.creado_por) IN (" + placeholders(auth.visibleRefs.size()) + ")");
                params.addAll(auth.visibleRefs);
            }
            if (orParts.isEmpty()) {
                sql.append(" AND 1=0 ");
            } else {
                sql.append(" AND (").append(String.join(" OR ", orParts)).append(") ");
            }
        }
        if (fechaInicio != null && !fechaInicio.isEmpty() && fechaFin != null && !fechaFin.isEmpty()) {
            sql.append(" AND r.fecha_acta BETWEEN ? AND ? ");
            params.add(fechaInicio);
            params.add(fechaFin);
        }
        if (idTipoActa != null && idTipoActa > 0) {
            sql.append(" AND r.idtipoacta = ? ");
            params.add(idTipoActa);
        }
        if (idTienda != null) {
            sql.append(" AND r.idtienda = ? ");
            params.add(idTienda);
        }
        if (estado != null && !estado.isEmpty() && !"TODOS".equalsIgnoreCase(estado)) {
            sql.append(" AND r.estado = ? ");
            params.add(estado);
        }
        if (auth.esAdminOGestionHumana && idEmpleado != null && idEmpleado > 0) {
            sql.append(" AND (r.idempleado_colaborador = ? OR r.idempleado_crea = ?) ");
            params.add(idEmpleado);
            params.add(idEmpleado);
        }
        sql.append(" ORDER BY r.fecha_acta DESC, r.idacta DESC ");

        try (Connection c = con.obtenerConexionBDGeneral();
             PreparedStatement ps = c.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    JSONObject row = new JSONObject();
                    row.put("idacta", rs.getInt("idacta"));
                    row.put("idtipoacta", rs.getInt("idtipoacta"));
                    row.put("tipo_codigo", rs.getString("tipo_codigo"));
                    row.put("tipo_nombre", rs.getString("tipo_nombre"));
                    row.put("titulo_formato", rs.getString("titulo_formato"));
                    int num = rs.getInt("numero_acta");
                    row.put("numero_acta", rs.wasNull() ? JSONObject.NULL : num);
                    row.put("idempleado_crea", rs.getInt("idempleado_crea"));
                    row.put("nombre_crea", rs.getString("nombre_crea"));
                    int idCol = rs.getInt("idempleado_colaborador");
                    row.put("idempleado_colaborador", rs.wasNull() ? JSONObject.NULL : idCol);
                    row.put("nombre_colaborador", rs.getString("nombre_colaborador"));
                    int tid = rs.getInt("idtienda");
                    boolean tidNull = rs.wasNull();
                    row.put("idtienda", tidNull ? JSONObject.NULL : tid);
                    row.put("lugar", rs.getString("lugar"));
                    row.put("nombre_tienda", !tidNull ? tiendasMap.getOrDefault(tid, rs.getString("lugar")) : rs.getString("lugar"));
                    row.put("fecha_acta", rs.getString("fecha_acta"));
                    row.put("hora_inicio", rs.getString("hora_inicio") != null ? rs.getString("hora_inicio") : "");
                    row.put("hora_fin", rs.getString("hora_fin") != null ? rs.getString("hora_fin") : "");
                    row.put("subtipo", rs.getString("subtipo"));
                    row.put("asunto", rs.getString("asunto"));
                    row.put("estado", rs.getString("estado"));
                    row.put("origen", rs.getString("origen"));
                    row.put("fecha_creacion", rs.getString("fecha_creacion"));
                    row.put("firmas_fijas_total", rs.getInt("firmas_fijas_total"));
                    row.put("firmas_fijas_ok", rs.getInt("firmas_fijas_ok"));
                    row.put("asistencias_total", rs.getInt("asistencias_total"));
                    row.put("asistencias_firmadas", rs.getInt("asistencias_firmadas"));
                    row.put("compromisos_total", rs.getInt("compromisos_total"));
                    lista.put(row);
                }
            }
        } catch (Exception e) {
            logger.error("Error listarActas: " + e.getMessage());
        }
        return lista;
    }

    public static JSONObject obtenerDetalleActa(int idActa, AuthContext auth) {
        if (auth == null) {
            throw new SecurityException("Sesión no autorizada.");
        }
        Map<Integer, String> tiendasMap = obtenerMapaTiendas();
        ConexionBaseDatos con = new ConexionBaseDatos();

        String sql = "SELECT r.idacta, r.idtipoacta, r.numero_acta, r.idempleado_crea, "
                   + "r.idusuario_web_crea, r.idempleado_owner, COALESCE(r.creado_por, '') AS creado_por, "
                   + "r.idempleado_colaborador, "
                   + "r.idtienda, COALESCE(r.lugar, '') AS lugar, r.fecha_acta, "
                   + "TIME_FORMAT(r.hora_inicio, '%H:%i') AS hora_inicio, "
                   + "TIME_FORMAT(r.hora_fin, '%H:%i') AS hora_fin, "
                   + "COALESCE(r.subtipo, '') AS subtipo, COALESCE(r.asunto, '') AS asunto, "
                   + "r.datos_json, r.estado, r.origen, "
                   + "DATE_FORMAT(r.fecha_creacion, '%Y-%m-%d %H:%i:%s') AS fecha_creacion, "
                   + "DATE_FORMAT(r.fecha_actualizacion, '%Y-%m-%d %H:%i:%s') AS fecha_actualizacion, "
                   + "t.codigo AS tipo_codigo, t.nombre AS tipo_nombre, t.titulo_formato, "
                   + "COALESCE(t.codigo_formato, '') AS codigo_formato, t.usa_consecutivo, t.esquema_json, "
                   + "COALESCE(ec.nombre_largo, 'Sistema') AS nombre_crea, COALESCE(tec.descripcion, '') AS cargo_crea, "
                   + "COALESCE(ecol.nombre_largo, '') AS nombre_colaborador, COALESCE(tecol.descripcion, '') AS cargo_colaborador "
                   + "FROM acta_registro r "
                   + "JOIN acta_tipo t ON t.idtipoacta = r.idtipoacta "
                   + "LEFT JOIN empleado ec ON ec.id = r.idempleado_crea "
                   + "LEFT JOIN tipo_empleado tec ON COALESCE(NULLIF(ec.idtipoempleado, 0), ec.idtipoempleado2) = tec.idtipoempleado "
                   + "LEFT JOIN empleado ecol ON ecol.id = r.idempleado_colaborador "
                   + "LEFT JOIN tipo_empleado tecol ON COALESCE(NULLIF(ecol.idtipoempleado, 0), ecol.idtipoempleado2) = tecol.idtipoempleado "
                   + "WHERE r.idacta = ?";

        try (Connection c = con.obtenerConexionBDGeneral();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, idActa);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                int empCrea = rs.getInt("idempleado_crea");
                int uwRaw = rs.getInt("idusuario_web_crea");
                Integer uwObj = rs.wasNull() ? null : uwRaw;
                int eoRaw = rs.getInt("idempleado_owner");
                Integer eoObj = rs.wasNull() ? null : eoRaw;
                String cpStr = rs.getString("creado_por");

                if (!usuarioPuedeVerActa(empCrea, uwObj, eoObj, cpStr, auth)) {
                    throw new SecurityException("No tiene permiso para consultar esta acta confidencial.");
                }
                JSONObject acta = new JSONObject();
                acta.put("idacta", rs.getInt("idacta"));
                acta.put("idtipoacta", rs.getInt("idtipoacta"));
                int num = rs.getInt("numero_acta");
                acta.put("numero_acta", rs.wasNull() ? JSONObject.NULL : num);
                acta.put("idempleado_crea", rs.getInt("idempleado_crea"));
                int idCol = rs.getInt("idempleado_colaborador");
                acta.put("idempleado_colaborador", rs.wasNull() ? JSONObject.NULL : idCol);
                int tid = rs.getInt("idtienda");
                boolean tidNull = rs.wasNull();
                acta.put("idtienda", tidNull ? JSONObject.NULL : tid);
                acta.put("lugar", rs.getString("lugar"));
                acta.put("nombre_tienda", !tidNull ? tiendasMap.getOrDefault(tid, rs.getString("lugar")) : rs.getString("lugar"));
                acta.put("fecha_acta", rs.getString("fecha_acta"));
                acta.put("hora_inicio", rs.getString("hora_inicio") != null ? rs.getString("hora_inicio") : "");
                acta.put("hora_fin", rs.getString("hora_fin") != null ? rs.getString("hora_fin") : "");
                acta.put("subtipo", rs.getString("subtipo"));
                acta.put("asunto", rs.getString("asunto"));
                acta.put("estado", rs.getString("estado"));
                acta.put("origen", rs.getString("origen"));
                acta.put("fecha_creacion", rs.getString("fecha_creacion"));
                acta.put("fecha_actualizacion", rs.getString("fecha_actualizacion"));
                acta.put("tipo_codigo", rs.getString("tipo_codigo"));
                acta.put("tipo_nombre", rs.getString("tipo_nombre"));
                acta.put("titulo_formato", rs.getString("titulo_formato"));
                acta.put("codigo_formato", rs.getString("codigo_formato"));
                acta.put("usa_consecutivo", rs.getInt("usa_consecutivo") == 1);
                acta.put("nombre_crea", rs.getString("nombre_crea"));
                acta.put("cargo_crea", rs.getString("cargo_crea"));
                acta.put("nombre_colaborador", rs.getString("nombre_colaborador"));
                acta.put("cargo_colaborador", rs.getString("cargo_colaborador"));

                String dStr = rs.getString("datos_json");
                acta.put("datos", (dStr != null && !dStr.isEmpty()) ? new JSONObject(dStr) : new JSONObject());
                String eStr = rs.getString("esquema_json");
                acta.put("esquema", (eStr != null && !eStr.isEmpty()) ? new JSONObject(eStr) : new JSONObject());

                // Tablas dinamicas
                JSONObject tablas = new JSONObject();
                String sqlTab = "SELECT idfila, clave_tabla, orden, idempleado, datos_fila, COALESCE(firma, '') AS firma, "
                              + "DATE_FORMAT(fecha_firma, '%Y-%m-%d %H:%i') AS fecha_firma "
                              + "FROM acta_tabla_fila WHERE idacta = ? ORDER BY clave_tabla ASC, orden ASC, idfila ASC";
                try (PreparedStatement psT = c.prepareStatement(sqlTab)) {
                    psT.setInt(1, idActa);
                    try (ResultSet rsT = psT.executeQuery()) {
                        while (rsT.next()) {
                            String clave = rsT.getString("clave_tabla");
                            if (!tablas.has(clave)) {
                                tablas.put(clave, new JSONArray());
                            }
                            JSONObject fObj = new JSONObject();
                            fObj.put("idfila", rsT.getInt("idfila"));
                            fObj.put("orden", rsT.getInt("orden"));
                            int idE = rsT.getInt("idempleado");
                            fObj.put("idempleado", rsT.wasNull() ? JSONObject.NULL : idE);
                            String dfStr = rsT.getString("datos_fila");
                            fObj.put("datos", (dfStr != null && !dfStr.isEmpty()) ? new JSONObject(dfStr) : new JSONObject());
                            fObj.put("firma", rsT.getString("firma"));
                            fObj.put("fecha_firma", rsT.getString("fecha_firma") != null ? rsT.getString("fecha_firma") : "");
                            tablas.getJSONArray(clave).put(fObj);
                        }
                    }
                }
                acta.put("tablas", tablas);

                // Firmas fijas
                JSONArray firmas = new JSONArray();
                String sqlF = "SELECT idfirma, clave_rol, etiqueta_rol, orden, idempleado, "
                            + "COALESCE(nombre_firmante, '') AS nombre_firmante, "
                            + "COALESCE(cargo_firmante, '') AS cargo_firmante, "
                            + "COALESCE(firma, '') AS firma, "
                            + "DATE_FORMAT(fecha_firma, '%Y-%m-%d %H:%i') AS fecha_firma "
                            + "FROM acta_firma WHERE idacta = ? ORDER BY orden ASC, idfirma ASC";
                try (PreparedStatement psF = c.prepareStatement(sqlF)) {
                    psF.setInt(1, idActa);
                    try (ResultSet rsF = psF.executeQuery()) {
                        while (rsF.next()) {
                            JSONObject fObj = new JSONObject();
                            fObj.put("idfirma", rsF.getInt("idfirma"));
                            fObj.put("clave_rol", rsF.getString("clave_rol"));
                            fObj.put("etiqueta_rol", rsF.getString("etiqueta_rol"));
                            fObj.put("orden", rsF.getInt("orden"));
                            int idE = rsF.getInt("idempleado");
                            fObj.put("idempleado", rsF.wasNull() ? JSONObject.NULL : idE);
                            fObj.put("nombre_firmante", rsF.getString("nombre_firmante"));
                            fObj.put("cargo_firmante", rsF.getString("cargo_firmante"));
                            fObj.put("firma", rsF.getString("firma"));
                            fObj.put("fecha_firma", rsF.getString("fecha_firma") != null ? rsF.getString("fecha_firma") : "");
                            firmas.put(fObj);
                        }
                    }
                }
                acta.put("firmas", firmas);
                return acta;
            }
        } catch (SecurityException se) {
            throw se;
        } catch (Exception e) {
            logger.error("Error obtenerDetalleActa: " + e.getMessage());
        }
        return null;
    }

    public static JSONObject guardarActa(JSONObject payload, AuthContext auth) throws Exception {
        if (auth == null) {
            throw new SecurityException("Sesión no autorizada.");
        }
        ConexionBaseDatos con = new ConexionBaseDatos();
        Connection c = con.obtenerConexionBDGeneral();
        if (c == null) {
            throw new Exception("No se pudo conectar a la base de datos general.");
        }

        try {
            c.setAutoCommit(false);

            int idActa = payload.optInt("idacta", 0);
            int idTipoActa = payload.optInt("idtipoacta", 0);
            Integer numeroActa = null;
            int idEmpleadoCrea = payload.optInt("idempleado_crea", 0);
            if (idEmpleadoCrea <= 0 && auth.idEmpleado > 0) {
                idEmpleadoCrea = auth.idEmpleado;
            }
            Integer idColab = payload.isNull("idempleado_colaborador") || payload.optInt("idempleado_colaborador", 0) == 0
                    ? null : payload.optInt("idempleado_colaborador");
            Integer idTienda = payload.isNull("idtienda") || "".equals(payload.optString("idtienda", ""))
                    ? null : payload.optInt("idtienda");
            String lugar = payload.optString("lugar", "").trim();
            String fechaActa = payload.optString("fecha_acta", "").trim();
            if (fechaActa.isEmpty()) {
                fechaActa = new java.text.SimpleDateFormat("yyyy-MM-dd").format(new java.util.Date());
            }
            String horaInicio = payload.optString("hora_inicio", "").trim();
            String horaFin = payload.optString("hora_fin", "").trim();
            String subtipo = payload.optString("subtipo", "").trim();
            String asunto = payload.optString("asunto", "").trim();
            String estado = payload.optString("estado", "En Seguimiento").trim();
            String origen = payload.optString("origen", "AppOperaciones").trim();
            JSONObject datos = payload.optJSONObject("datos");
            if (datos == null) datos = new JSONObject();

            if (idActa > 0) {
                try (PreparedStatement ps = c.prepareStatement(
                        "SELECT idtipoacta, numero_acta, idempleado_crea, idusuario_web_crea, idempleado_owner, COALESCE(creado_por, '') AS creado_por "
                      + "FROM acta_registro WHERE idacta = ?")) {
                    ps.setInt(1, idActa);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            throw new Exception("El acta a editar no existe.");
                        }
                        int empCrea = rs.getInt("idempleado_crea");
                        int uwRaw = rs.getInt("idusuario_web_crea");
                        Integer uwObj = rs.wasNull() ? null : uwRaw;
                        int eoRaw = rs.getInt("idempleado_owner");
                        Integer eoObj = rs.wasNull() ? null : eoRaw;
                        String cpStr = rs.getString("creado_por");

                        if (!usuarioPuedeVerActa(empCrea, uwObj, eoObj, cpStr, auth)) {
                            throw new SecurityException("No tiene permiso para modificar esta acta confidencial.");
                        }
                        idTipoActa = rs.getInt("idtipoacta");
                        int n = rs.getInt("numero_acta");
                        numeroActa = rs.wasNull() ? null : n;
                    }
                }
                String upd = "UPDATE acta_registro SET idempleado_colaborador=?, idtienda=?, lugar=?, "
                           + "fecha_acta=?, hora_inicio=?, hora_fin=?, subtipo=?, asunto=?, datos_json=?, estado=? "
                           + "WHERE idacta=?";
                try (PreparedStatement ps = c.prepareStatement(upd)) {
                    if (idColab != null) ps.setInt(1, idColab); else ps.setNull(1, Types.INTEGER);
                    if (idTienda != null) ps.setInt(2, idTienda); else ps.setNull(2, Types.INTEGER);
                    ps.setString(3, lugar);
                    ps.setString(4, fechaActa);
                    if (!horaInicio.isEmpty()) ps.setString(5, horaInicio); else ps.setNull(5, Types.TIME);
                    if (!horaFin.isEmpty()) ps.setString(6, horaFin); else ps.setNull(6, Types.TIME);
                    if (!subtipo.isEmpty()) ps.setString(7, subtipo); else ps.setNull(7, Types.VARCHAR);
                    ps.setString(8, asunto);
                    ps.setString(9, datos.toString());
                    ps.setString(10, estado);
                    ps.setInt(11, idActa);
                    ps.executeUpdate();
                }
            } else {
                if (idTipoActa <= 0) {
                    throw new Exception("Debe especificar el tipo de acta.");
                }
                boolean usaCons = false;
                int consAct = 0;
                try (PreparedStatement ps = c.prepareStatement(
                        "SELECT usa_consecutivo, consecutivo_actual FROM acta_tipo WHERE idtipoacta = ? FOR UPDATE")) {
                    ps.setInt(1, idTipoActa);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            throw new Exception("Tipo de acta no encontrado.");
                        }
                        usaCons = rs.getInt("usa_consecutivo") == 1;
                        consAct = rs.getInt("consecutivo_actual");
                    }
                }
                if (usaCons) {
                    numeroActa = consAct + 1;
                    try (PreparedStatement ps = c.prepareStatement("UPDATE acta_tipo SET consecutivo_actual = ? WHERE idtipoacta = ?")) {
                        ps.setInt(1, numeroActa);
                        ps.setInt(2, idTipoActa);
                        ps.executeUpdate();
                    }
                }

                String ins = "INSERT INTO acta_registro (idtipoacta, numero_acta, idempleado_crea, "
                           + "idusuario_web_crea, idempleado_owner, creado_por, "
                           + "idempleado_colaborador, idtienda, lugar, fecha_acta, hora_inicio, hora_fin, "
                           + "subtipo, asunto, datos_json, estado, origen) "
                           + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
                try (PreparedStatement ps = c.prepareStatement(ins, Statement.RETURN_GENERATED_KEYS)) {
                    ps.setInt(1, idTipoActa);
                    if (numeroActa != null) ps.setInt(2, numeroActa); else ps.setNull(2, Types.INTEGER);
                    ps.setInt(3, idEmpleadoCrea);
                    if (auth.idUsuarioWeb > 0) ps.setInt(4, auth.idUsuarioWeb); else ps.setNull(4, Types.INTEGER);
                    if (auth.idEmpleado > 0) ps.setInt(5, auth.idEmpleado); else ps.setNull(5, Types.INTEGER);
                    ps.setString(6, auth.email);
                    if (idColab != null) ps.setInt(7, idColab); else ps.setNull(7, Types.INTEGER);
                    if (idTienda != null) ps.setInt(8, idTienda); else ps.setNull(8, Types.INTEGER);
                    ps.setString(9, lugar);
                    ps.setString(10, fechaActa);
                    if (!horaInicio.isEmpty()) ps.setString(11, horaInicio); else ps.setNull(11, Types.TIME);
                    if (!horaFin.isEmpty()) ps.setString(12, horaFin); else ps.setNull(12, Types.TIME);
                    if (!subtipo.isEmpty()) ps.setString(13, subtipo); else ps.setNull(13, Types.VARCHAR);
                    ps.setString(14, asunto);
                    ps.setString(15, datos.toString());
                    ps.setString(16, estado);
                    ps.setString(17, origen);
                    ps.executeUpdate();
                    try (ResultSet gk = ps.getGeneratedKeys()) {
                        if (gk.next()) idActa = gk.getInt(1);
                    }
                }
            }

            // Leer esquema de firmas
            JSONObject esquema = new JSONObject();
            try (PreparedStatement ps = c.prepareStatement("SELECT esquema_json FROM acta_tipo WHERE idtipoacta = ?")) {
                ps.setInt(1, idTipoActa);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next() && rs.getString("esquema_json") != null) {
                        esquema = new JSONObject(rs.getString("esquema_json"));
                    }
                }
            }

            Timestamp nowTs = new Timestamp(System.currentTimeMillis());

            // Preservar fechas de firmas previas en tablas
            Map<Integer, String> prevFilaFirma = new HashMap<>();
            Map<Integer, Timestamp> prevFilaFecha = new HashMap<>();
            try (PreparedStatement ps = c.prepareStatement("SELECT idfila, firma, fecha_firma FROM acta_tabla_fila WHERE idacta = ?")) {
                ps.setInt(1, idActa);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        prevFilaFirma.put(rs.getInt("idfila"), rs.getString("firma"));
                        prevFilaFecha.put(rs.getInt("idfila"), rs.getTimestamp("fecha_firma"));
                    }
                }
            }
            try (PreparedStatement ps = c.prepareStatement("DELETE FROM acta_tabla_fila WHERE idacta = ?")) {
                ps.setInt(1, idActa);
                ps.executeUpdate();
            }

            JSONObject tablas = payload.optJSONObject("tablas");
            if (tablas != null) {
                String insFila = "INSERT INTO acta_tabla_fila (idacta, clave_tabla, orden, idempleado, datos_fila, firma, fecha_firma) "
                               + "VALUES (?, ?, ?, ?, ?, ?, ?)";
                try (PreparedStatement ps = c.prepareStatement(insFila)) {
                    for (String claveTabla : tablas.keySet()) {
                        JSONArray arr = tablas.optJSONArray(claveTabla);
                        if (arr == null) continue;
                        for (int i = 0; i < arr.length(); i++) {
                            JSONObject f = arr.getJSONObject(i);
                            Integer idEmpF = f.isNull("idempleado") || f.optInt("idempleado", 0) == 0 ? null : f.optInt("idempleado");
                            JSONObject df = f.optJSONObject("datos");
                            if (df == null) df = new JSONObject();
                            String firmaStr = f.optString("firma", "").trim();
                            int oldIdFila = f.optInt("idfila", 0);

                            Timestamp ff = null;
                            if (!firmaStr.isEmpty()) {
                                if (oldIdFila > 0 && firmaStr.equals(prevFilaFirma.get(oldIdFila)) && prevFilaFecha.get(oldIdFila) != null) {
                                    ff = prevFilaFecha.get(oldIdFila);
                                } else {
                                    ff = nowTs;
                                }
                            }
                            ps.setInt(1, idActa);
                            ps.setString(2, claveTabla);
                            ps.setInt(3, i + 1);
                            if (idEmpF != null) ps.setInt(4, idEmpF); else ps.setNull(4, Types.INTEGER);
                            ps.setString(5, df.toString());
                            if (!firmaStr.isEmpty()) ps.setString(6, firmaStr); else ps.setNull(6, Types.LONGVARCHAR);
                            if (ff != null) ps.setTimestamp(7, ff); else ps.setNull(7, Types.TIMESTAMP);
                            ps.addBatch();
                        }
                    }
                    ps.executeBatch();
                }
            }

            // Preservar fechas de firmas previas al pie
            Map<String, String> prevPieFirma = new HashMap<>();
            Map<String, Timestamp> prevPieFecha = new HashMap<>();
            try (PreparedStatement ps = c.prepareStatement("SELECT clave_rol, firma, fecha_firma FROM acta_firma WHERE idacta = ?")) {
                ps.setInt(1, idActa);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        prevPieFirma.put(rs.getString("clave_rol"), rs.getString("firma"));
                        prevPieFecha.put(rs.getString("clave_rol"), rs.getTimestamp("fecha_firma"));
                    }
                }
            }
            try (PreparedStatement ps = c.prepareStatement("DELETE FROM acta_firma WHERE idacta = ?")) {
                ps.setInt(1, idActa);
                ps.executeUpdate();
            }

            Map<String, JSONObject> firmasInMap = new HashMap<>();
            JSONArray firmasArr = payload.optJSONArray("firmas");
            if (firmasArr != null) {
                for (int i = 0; i < firmasArr.length(); i++) {
                    JSONObject f = firmasArr.getJSONObject(i);
                    String cr = f.optString("clave_rol", "");
                    if (!cr.isEmpty()) firmasInMap.put(cr, f);
                }
            }

            JSONArray schemaFirmas = esquema.optJSONArray("firmas");
            if (schemaFirmas != null && schemaFirmas.length() > 0) {
                String insF = "INSERT INTO acta_firma (idacta, clave_rol, etiqueta_rol, orden, idempleado, "
                            + "nombre_firmante, cargo_firmante, firma, fecha_firma) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
                try (PreparedStatement ps = c.prepareStatement(insF)) {
                    for (int i = 0; i < schemaFirmas.length(); i++) {
                        JSONObject sf = schemaFirmas.getJSONObject(i);
                        String claveRol = sf.getString("clave_rol");
                        String etiqRol = sf.optString("etiqueta", claveRol);
                        JSONObject fin = firmasInMap.getOrDefault(claveRol, new JSONObject());
                        Integer idEmpF = fin.isNull("idempleado") || fin.optInt("idempleado", 0) == 0 ? null : fin.optInt("idempleado");
                        String nomF = fin.optString("nombre_firmante", "").trim();
                        String carF = fin.optString("cargo_firmante", "").trim();
                        String firmaStr = fin.optString("firma", "").trim();

                        Timestamp ff = null;
                        if (!firmaStr.isEmpty()) {
                            if (firmaStr.equals(prevPieFirma.get(claveRol)) && prevPieFecha.get(claveRol) != null) {
                                ff = prevPieFecha.get(claveRol);
                            } else {
                                ff = nowTs;
                            }
                        }
                        ps.setInt(1, idActa);
                        ps.setString(2, claveRol);
                        ps.setString(3, etiqRol);
                        ps.setInt(4, i + 1);
                        if (idEmpF != null) ps.setInt(5, idEmpF); else ps.setNull(5, Types.INTEGER);
                        if (!nomF.isEmpty()) ps.setString(6, nomF); else ps.setNull(6, Types.VARCHAR);
                        if (!carF.isEmpty()) ps.setString(7, carF); else ps.setNull(7, Types.VARCHAR);
                        if (!firmaStr.isEmpty()) ps.setString(8, firmaStr); else ps.setNull(8, Types.LONGVARCHAR);
                        if (ff != null) ps.setTimestamp(9, ff); else ps.setNull(9, Types.TIMESTAMP);
                        ps.addBatch();
                    }
                    ps.executeBatch();
                }
            }

            c.commit();

            JSONObject res = new JSONObject();
            res.put("status", "success");
            res.put("message", "Acta guardada correctamente.");
            res.put("idacta", idActa);
            res.put("numero_acta", numeroActa != null ? numeroActa : JSONObject.NULL);
            return res;
        } catch (Exception e) {
            try { c.rollback(); } catch (Exception ignored) {}
            throw e;
        } finally {
            try { c.setAutoCommit(true); c.close(); } catch (Exception ignored) {}
        }
    }
}
