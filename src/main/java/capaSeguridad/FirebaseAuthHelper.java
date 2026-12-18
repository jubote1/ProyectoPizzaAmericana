package capaSeguridad;

import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.Key;
import java.security.PublicKey;
import java.security.cert.CertificateFactory;
import java.security.cert.X509Certificate;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.text.Normalizer;
import java.util.Arrays;
import java.util.Base64;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javax.servlet.http.HttpServletRequest;

import org.apache.log4j.Logger;
import org.json.JSONArray;
import org.json.JSONObject;

import conexionCC.ConexionBaseDatos;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwsHeader;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.LocatorAdapter;

/**
 * Verificador criptográfico de tokens de Firebase Auth (AppOperaciones) y resolvedor
 * server-side de identidad (idempleado, idusuario_web) y roles privilegiados (GH / Admin).
 */
public class FirebaseAuthHelper {

    private static final Logger logger = Logger.getLogger("log_file");
    private static final String FIREBASE_PROJECT_ID = "appoperaciones-190c0";
    private static final String FIREBASE_ISSUER = "https://securetoken.google.com/" + FIREBASE_PROJECT_ID;
    private static final String FIREBASE_CERTS_URL =
            "https://www.googleapis.com/robot/v1/metadata/x509/securetoken@system.gserviceaccount.com";
    private static final String FIRESTORE_BASE_URL =
            "https://firestore.googleapis.com/v1/projects/" + FIREBASE_PROJECT_ID + "/databases/(default)/documents";

    private static final Set<String> ROLES_ADMIN_EXACTO = new HashSet<>(Arrays.asList(
            "administrador",
            "administrador del sistema",
            "superadministrador",
            "superadmin"
    ));

    private static final Set<String> ROLES_ACCESO_TOTAL_FALLBACK = new HashSet<>(Arrays.asList(
            "administrador",
            "administrador del sistema",
            "superadministrador",
            "superadmin",
            "gestion humana",
            "gestion de talento humano",
            "talento humano",
            "gestion_humana",
            "talento_humano"
    ));

    private static final Map<String, PublicKey> CERTS_CACHE = new ConcurrentHashMap<>();
    private static volatile long certsExpiresAtMs = 0L;
    private static final Object CERTS_LOCK = new Object();

    private static final Map<String, CachedAuth> USER_CACHE = new ConcurrentHashMap<>();
    private static final long USER_CACHE_TTL_MS = 30_000L;

    private static class CachedAuth {
        final AuthContext ctx;
        final long expiresAt;

        CachedAuth(AuthContext ctx, long expiresAt) {
            this.ctx = ctx;
            this.expiresAt = expiresAt;
        }
    }

    public static class AuthContext {
        public final String uid;
        public final String email;
        public final String documento;
        public final int idEmpleado;
        public final int idUsuarioWeb;
        public final String username;
        public final boolean esAdmin;
        public final boolean esAdminOGestionHumana;
        public final boolean usuarioInactivo;
        public final boolean existeEnFirestore;
        public final boolean tieneConfigAppMysql;
        public final boolean autorizado;
        public final Set<String> refs;
        public final Set<Integer> visibleUserWebIds;
        public final Set<Integer> visibleEmpleadoIds;
        public final Set<String> visibleRefs;
        public final Set<String> modulos;
        public final Set<String> legacyFirestorePermisos;

        public AuthContext(String uid, String email, String documento, int idEmpleado,
                           int idUsuarioWeb, String username, boolean esAdmin,
                           boolean esAdminOGestionHumana, boolean usuarioInactivo,
                           boolean existeEnFirestore, boolean tieneConfigAppMysql,
                           boolean autorizado, Set<String> refs,
                           Set<Integer> visibleUserWebIds, Set<Integer> visibleEmpleadoIds,
                           Set<String> visibleRefs, Set<String> modulos,
                           Set<String> legacyFirestorePermisos) {
            this.uid = uid;
            this.email = email;
            this.documento = documento;
            this.idEmpleado = idEmpleado;
            this.idUsuarioWeb = idUsuarioWeb;
            this.username = username;
            this.esAdmin = esAdmin;
            this.esAdminOGestionHumana = esAdminOGestionHumana;
            this.usuarioInactivo = usuarioInactivo;
            this.existeEnFirestore = existeEnFirestore;
            this.tieneConfigAppMysql = tieneConfigAppMysql;
            this.autorizado = autorizado;
            this.refs = refs;
            this.visibleUserWebIds = visibleUserWebIds;
            this.visibleEmpleadoIds = visibleEmpleadoIds;
            this.visibleRefs = visibleRefs;
            this.modulos = modulos;
            this.legacyFirestorePermisos = legacyFirestorePermisos;
        }
    }

    public static String normalizarRol(String texto) {
        if (texto == null) return "";
        String norm = Normalizer.normalize(texto, Normalizer.Form.NFD)
                .replaceAll("\\p{InCombiningDiacriticalMarks}+", "");
        return norm.toLowerCase().trim().replaceAll("\\s+", " ");
    }

    public static boolean esRolAdminExacto(String rol) {
        return ROLES_ADMIN_EXACTO.contains(normalizarRol(rol));
    }

    public static boolean esRolPrivilegiado(String rol) {
        return ROLES_ACCESO_TOTAL_FALLBACK.contains(normalizarRol(rol));
    }

    /**
     * Valida el Bearer Token de Firebase Auth recibido en la petición HTTP y resuelve
     * el perfil real del colaborador en Firestore + BD general/permisos.
     */
    public static AuthContext authenticate(HttpServletRequest request) {
        String token = extractToken(request);
        if (token == null || token.isEmpty()) {
            return null;
        }

        try {
            Claims claims = Jwts.parser()
                    .keyLocator(new LocatorAdapter<Key>() {
                        @Override
                        protected Key locate(JwsHeader header) {
                            return getPublicKey(header.getKeyId());
                        }
                    })
                    .requireIssuer(FIREBASE_ISSUER)
                    .requireAudience(FIREBASE_PROJECT_ID)
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();

            String uid = claims.getSubject();
            String email = claims.get("email", String.class);
            if (uid == null || uid.trim().isEmpty() || email == null || email.trim().isEmpty()) {
                return null;
            }
            String cleanEmail = email.trim().toLowerCase();

            long now = System.currentTimeMillis();
            CachedAuth cached = USER_CACHE.get(cleanEmail);
            if (cached != null && now < cached.expiresAt) {
                return cached.ctx;
            }

            AuthContext ctx = resolveAuthContext(uid.trim(), cleanEmail, token);
            if (ctx != null) {
                USER_CACHE.put(cleanEmail, new CachedAuth(ctx, now + USER_CACHE_TTL_MS));
            }
            return ctx;
        } catch (Exception e) {
            logger.warn("FirebaseAuthHelper.authenticate fallo: " + e.getMessage());
            return null;
        }
    }

    private static String extractToken(HttpServletRequest request) {
        if (request == null) return null;
        String authHeader = request.getHeader("Authorization");
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            String t = authHeader.substring(7).trim();
            if (!t.isEmpty()) return t;
        }
        String paramToken = request.getParameter("id_token");
        if (paramToken != null && !paramToken.trim().isEmpty()) {
            return paramToken.trim();
        }
        return null;
    }

    private static PublicKey getPublicKey(String kid) {
        if (kid == null || kid.isEmpty()) return null;
        long now = System.currentTimeMillis();
        if (now >= certsExpiresAtMs || !CERTS_CACHE.containsKey(kid)) {
            refreshCerts();
        }
        return CERTS_CACHE.get(kid);
    }

    private static void refreshCerts() {
        synchronized (CERTS_LOCK) {
            long now = System.currentTimeMillis();
            if (now < certsExpiresAtMs && !CERTS_CACHE.isEmpty()) {
                return;
            }
            HttpURLConnection conn = null;
            try {
                URL url = new URL(FIREBASE_CERTS_URL);
                conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("GET");
                conn.setConnectTimeout(5000);
                conn.setReadTimeout(5000);

                if (conn.getResponseCode() != 200) return;

                String cc = conn.getHeaderField("Cache-Control");
                long maxAgeSec = 1800L;
                if (cc != null) {
                    Matcher m = Pattern.compile("max-age=(\\d+)").matcher(cc);
                    if (m.find()) {
                        maxAgeSec = Math.max(300L, Long.parseLong(m.group(1)));
                    }
                }

                String body = readAll(conn.getInputStream());
                JSONObject json = new JSONObject(body);
                CertificateFactory cf = CertificateFactory.getInstance("X.509");
                Map<String, PublicKey> fresh = new ConcurrentHashMap<>();
                Iterator<String> keys = json.keys();
                while (keys.hasNext()) {
                    String k = keys.next();
                    String pem = json.getString(k);
                    X509Certificate cert = (X509Certificate) cf.generateCertificate(
                            new ByteArrayInputStream(pem.getBytes(StandardCharsets.UTF_8)));
                    fresh.put(k, cert.getPublicKey());
                }
                if (!fresh.isEmpty()) {
                    CERTS_CACHE.clear();
                    CERTS_CACHE.putAll(fresh);
                    certsExpiresAtMs = System.currentTimeMillis() + (maxAgeSec * 1000L);
                }
            } catch (Exception e) {
                logger.error("Error refrescando llaves publicas de Firebase: " + e.getMessage());
            } finally {
                if (conn != null) conn.disconnect();
            }
        }
    }

    private static AuthContext resolveAuthContext(String uid, String cleanEmail, String bearerToken) {
        String documento = "";
        boolean privByFirestore = false;
        boolean existeEnFirestore = false;
        Set<String> refs = new HashSet<>();
        refs.add(cleanEmail);
        Set<String> legacyFirestorePermisos = new HashSet<>();

        // 1. Consultar Firestore Usuario/<email> con el mismo token del usuario (respaldo y migracion automatica)
        try {
            String docUrl = FIRESTORE_BASE_URL + "/Usuario/" + URLEncoder.encode(cleanEmail, "UTF-8");
            JSONObject fsDoc = httpGetJson(docUrl, bearerToken);
            if (fsDoc != null && fsDoc.has("fields")) {
                existeEnFirestore = true;
                JSONObject fields = fsDoc.getJSONObject("fields");
                if (fields.has("documento")) {
                    documento = fields.getJSONObject("documento").optString("stringValue", "").trim();
                }
                if (fields.has("rol")) {
                    JSONObject rolField = fields.getJSONObject("rol");
                    JSONArray arrVals = rolField.has("arrayValue")
                            ? rolField.getJSONObject("arrayValue").optJSONArray("values") : null;
                    if (arrVals != null) {
                        for (int i = 0; i < arrVals.length(); i++) {
                            JSONObject vObj = arrVals.optJSONObject(i);
                            if (vObj == null) continue;
                            String rolId = vObj.optString("stringValue", "").trim();
                            if (rolId.isEmpty()) continue;
                            if (esRolPrivilegiado(rolId)) {
                                privByFirestore = true;
                            }
                            // Leer Roles/<rolId> para nombre privilegiado y permisos legacy mientras migra a MySQL
                            String roleUrl = FIRESTORE_BASE_URL + "/Roles/" + URLEncoder.encode(rolId, "UTF-8");
                            JSONObject roleDoc = httpGetJson(roleUrl, bearerToken);
                            if (roleDoc != null && roleDoc.has("fields")) {
                                JSONObject rf = roleDoc.getJSONObject("fields");
                                for (String fn : new String[]{"nombre", "name", "rol", "titulo"}) {
                                    if (rf.has(fn) && esRolPrivilegiado(rf.getJSONObject(fn).optString("stringValue", ""))) {
                                        privByFirestore = true;
                                        break;
                                    }
                                }
                                if (rf.has("permisos") && rf.getJSONObject("permisos").has("arrayValue")) {
                                    JSONArray pVals = rf.getJSONObject("permisos").getJSONObject("arrayValue").optJSONArray("values");
                                    if (pVals != null) {
                                        for (int p = 0; p < pVals.length(); p++) {
                                            JSONObject pv = pVals.optJSONObject(p);
                                            if (pv != null) {
                                                String permCode = pv.optString("stringValue", "").trim();
                                                if (!permCode.isEmpty()) {
                                                    legacyFirestorePermisos.add(permCode);
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } catch (Exception e) {
            logger.warn("Firestore Usuario lookup aviso (" + cleanEmail + "): " + e.getMessage());
        }

        // 2. Resolver empleado por cedula (prioridad) + usuario y modulos en BD permisos
        int idEmpleado = 0;
        int idUsuarioWeb = 0;
        String username = "";
        boolean usuarioInactivo = false;
        boolean isSuperUser = false;
        boolean esAdminMysql = false;
        boolean tieneConfigAppMysql = false;
        boolean emailVacioEnUser = false;
        Set<String> modulos = new HashSet<>();
        Set<Integer> visibleUserWebIds = new HashSet<>();
        Set<Integer> visibleEmpleadoIds = new HashSet<>();
        Set<String> visibleRefs = new HashSet<>(refs);

        ConexionBaseDatos con = new ConexionBaseDatos();
        try (Connection c = con.obtenerConexionBDGeneral()) {
            if (c != null) {
                if (!documento.isEmpty()) {
                    try (PreparedStatement ps = c.prepareStatement(
                            "SELECT id, email FROM general.empleado "
                          + "WHERE TRIM(nombre) = ? OR LOWER(TRIM(email)) = ? "
                          + "ORDER BY (TRIM(nombre) = ?) DESC, (activo = '1') DESC, (es_empleado = '1') DESC LIMIT 1")) {
                        ps.setString(1, documento);
                        ps.setString(2, cleanEmail);
                        ps.setString(3, documento);
                        try (ResultSet rs = ps.executeQuery()) {
                            if (rs.next()) {
                                idEmpleado = rs.getInt("id");
                                String empEmail = rs.getString("email");
                                if (empEmail != null && !empEmail.trim().isEmpty()) {
                                    refs.add(empEmail.trim().toLowerCase());
                                }
                            }
                        }
                    }
                } else {
                    try (PreparedStatement ps = c.prepareStatement(
                            "SELECT u.idempleado, COALESCE(NULLIF(TRIM(e.nombre), ''), '') AS doc, e.email "
                          + "FROM permisos.usuario_user u "
                          + "LEFT JOIN general.empleado e ON e.id = u.idempleado "
                          + "WHERE LOWER(TRIM(u.email)) = ? "
                          + "ORDER BY (u.is_active = 1) DESC, u.id ASC LIMIT 1")) {
                        ps.setString(1, cleanEmail);
                        try (ResultSet rs = ps.executeQuery()) {
                            if (rs.next()) {
                                idEmpleado = rs.getInt("idempleado");
                                documento = rs.getString("doc") != null ? rs.getString("doc").trim() : "";
                                String empEmail = rs.getString("email");
                                if (empEmail != null && !empEmail.trim().isEmpty()) {
                                    refs.add(empEmail.trim().toLowerCase());
                                }
                            }
                        }
                    }
                    if (idEmpleado == 0) {
                        try (PreparedStatement ps = c.prepareStatement(
                                "SELECT id, nombre, email FROM general.empleado "
                              + "WHERE LOWER(TRIM(email)) = ? "
                              + "ORDER BY (activo = '1') DESC, (es_empleado = '1') DESC LIMIT 1")) {
                            ps.setString(1, cleanEmail);
                            try (ResultSet rs = ps.executeQuery()) {
                                if (rs.next()) {
                                    idEmpleado = rs.getInt("id");
                                    documento = rs.getString("nombre") != null ? rs.getString("nombre").trim() : "";
                                }
                            }
                        }
                    }
                }

                try (PreparedStatement ps = c.prepareStatement(
                        "SELECT u.id, u.is_active, u.username, u.is_superuser, u.email, g.name AS grupo "
                      + "FROM permisos.usuario_user u "
                      + "LEFT JOIN permisos.usuario_user_groups ug ON ug.user_id = u.id "
                      + "LEFT JOIN permisos.auth_group g ON g.id = ug.group_id "
                      + "WHERE ((? > 0 AND u.idempleado = ?) OR LOWER(TRIM(u.email)) = ?) "
                      + "ORDER BY (u.is_active = 1) DESC, (u.idempleado = ?) DESC, u.id ASC")) {
                    ps.setInt(1, idEmpleado);
                    ps.setInt(2, idEmpleado);
                    ps.setString(3, cleanEmail);
                    ps.setInt(4, idEmpleado);
                    try (ResultSet rs = ps.executeQuery()) {
                        while (rs.next()) {
                            int uidRow = rs.getInt("id");
                            if (idUsuarioWeb == 0) {
                                if (rs.getInt("is_active") != 1) {
                                    usuarioInactivo = true;
                                    break;
                                }
                                idUsuarioWeb = uidRow;
                            } else if (uidRow != idUsuarioWeb) {
                                break;
                            }
                            String un = rs.getString("username");
                            if (un != null && !un.trim().isEmpty()) {
                                username = un.trim();
                                refs.add(username.toLowerCase());
                            }
                            String ue = rs.getString("email");
                            if (ue != null && !ue.trim().isEmpty()) {
                                refs.add(ue.trim().toLowerCase());
                            } else {
                                emailVacioEnUser = true;
                            }
                            if (rs.getInt("is_superuser") == 1) {
                                isSuperUser = true;
                            }
                            String grp = rs.getString("grupo");
                            if (grp != null && esRolAdminExacto(grp)) {
                                esAdminMysql = true;
                            }
                        }
                    }
                }

                // Auto-vincular email de Google verificado en usuario_user si aun estaba vacio
                if (idUsuarioWeb > 0 && emailVacioEnUser && existeEnFirestore && !cleanEmail.isEmpty()) {
                    try (PreparedStatement psUpd = c.prepareStatement(
                            "UPDATE permisos.usuario_user SET email = ? "
                          + "WHERE id = ? AND (email IS NULL OR TRIM(email) = '')")) {
                        psUpd.setString(1, cleanEmail);
                        psUpd.setInt(2, idUsuarioWeb);
                        psUpd.executeUpdate();
                    } catch (Exception exUpd) {
                        logger.warn("No se pudo auto-vincular email en usuario_user (" + idUsuarioWeb + "): " + exUpd.getMessage());
                    }
                }

                if (idUsuarioWeb > 0) {
                    if (isSuperUser || esAdminMysql) {
                        tieneConfigAppMysql = true;
                        try (PreparedStatement psAll = c.prepareStatement("SELECT codigo FROM permisos.usuario_modulo")) {
                            try (ResultSet rsAll = psAll.executeQuery()) {
                                while (rsAll.next()) {
                                    String cod = rsAll.getString("codigo");
                                    if (cod != null && !cod.trim().isEmpty()) {
                                        modulos.add(cod.trim());
                                    }
                                }
                            }
                        }
                    } else {
                        String sqlMods = "SELECT DISTINCT m.codigo, m.plataforma FROM permisos.usuario_modulo m "
                                       + "INNER JOIN permisos.usuario_user_modulos um ON um.modulo_id = m.id "
                                       + "WHERE um.user_id = ?";
                        try (PreparedStatement psM = c.prepareStatement(sqlMods)) {
                            psM.setInt(1, idUsuarioWeb);
                            try (ResultSet rsM = psM.executeQuery()) {
                                while (rsM.next()) {
                                    String cod = rsM.getString("codigo");
                                    String plat = rsM.getString("plataforma");
                                    if (cod != null && !cod.trim().isEmpty()) {
                                        modulos.add(cod.trim());
                                    }
                                    if (plat != null && "APP".equalsIgnoreCase(plat.trim())) {
                                        tieneConfigAppMysql = true;
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } catch (Exception e) {
            logger.error("Error resolviendo usuario en BD permisos/general: " + e.getMessage());
        }

        if (usuarioInactivo) {
            return new AuthContext(
                    uid, cleanEmail, documento, idEmpleado, 0, username,
                    false, false, true, existeEnFirestore, false, false,
                    refs, new HashSet<>(), new HashSet<>(), new HashSet<>(),
                    new HashSet<>(), new HashSet<>()
            );
        }

        // Unica fuente de verdad cuando existe usuario en MySQL permisos:
        // Admin/Superuser o permiso granular explicito 'actas_ver_todas'.
        // Solo si el usuario aun no tiene cuenta en ReportesG (idUsuarioWeb == 0) usa fallback de Firestore.
        boolean esAdminFinal = isSuperUser || esAdminMysql || (idUsuarioWeb == 0 && privByFirestore);
        boolean puedeVerTodasActas = (idUsuarioWeb > 0)
                ? (isSuperUser || esAdminMysql || modulos.contains("actas_ver_todas"))
                : privByFirestore;
        boolean autorizado = (idUsuarioWeb > 0) || existeEnFirestore;

        if (idUsuarioWeb > 0) {
            visibleUserWebIds.add(idUsuarioWeb);
        }
        if (idEmpleado > 0) {
            visibleEmpleadoIds.add(idEmpleado);
        }
        visibleRefs.addAll(refs);

        // Si el usuario tiene el permiso 'actas_ver_supervisores' (sin acceso total),
        // comparte actas unicamente con los usuarios activos que tambien tienen ese permiso explicito.
        if (idUsuarioWeb > 0 && !puedeVerTodasActas && modulos.contains("actas_ver_supervisores")) {
            try (Connection cSup = con.obtenerConexionBDGeneral()) {
                if (cSup != null) {
                    String sqlSup = "SELECT u.id, COALESCE(u.idempleado, 0) AS idempleado, "
                                  + "COALESCE(u.username, '') AS username, "
                                  + "COALESCE(u.email, '') AS user_email, "
                                  + "COALESCE(e.email, '') AS emp_email "
                                  + "FROM permisos.usuario_user u "
                                  + "INNER JOIN permisos.usuario_user_modulos um ON um.user_id = u.id "
                                  + "INNER JOIN permisos.usuario_modulo m ON m.id = um.modulo_id "
                                  + "LEFT JOIN general.empleado e ON e.id = u.idempleado "
                                  + "WHERE u.is_active = 1 AND m.codigo = 'actas_ver_supervisores'";
                    try (PreparedStatement psSup = cSup.prepareStatement(sqlSup);
                         ResultSet rsSup = psSup.executeQuery()) {
                        while (rsSup.next()) {
                            int pUid = rsSup.getInt("id");
                            int pEmp = rsSup.getInt("idempleado");
                            String pUn = rsSup.getString("username");
                            String pUe = rsSup.getString("user_email");
                            String pEe = rsSup.getString("emp_email");
                            if (pUid > 0) visibleUserWebIds.add(pUid);
                            if (pEmp > 0) visibleEmpleadoIds.add(pEmp);
                            if (pUn != null && !pUn.trim().isEmpty()) visibleRefs.add(pUn.trim().toLowerCase());
                            if (pUe != null && !pUe.trim().isEmpty()) visibleRefs.add(pUe.trim().toLowerCase());
                            if (pEe != null && !pEe.trim().isEmpty()) visibleRefs.add(pEe.trim().toLowerCase());
                        }
                    }
                }
            } catch (Exception exSup) {
                logger.warn("No se pudo resolver pares de actas_ver_supervisores: " + exSup.getMessage());
            }
        }

        return new AuthContext(
                uid,
                cleanEmail,
                documento,
                idEmpleado,
                idUsuarioWeb,
                username,
                esAdminFinal,
                puedeVerTodasActas,
                false,
                existeEnFirestore,
                tieneConfigAppMysql,
                autorizado,
                refs,
                visibleUserWebIds,
                visibleEmpleadoIds,
                visibleRefs,
                modulos,
                legacyFirestorePermisos
        );
    }

    private static JSONObject httpGetJson(String urlStr, String bearerToken) {
        HttpURLConnection conn = null;
        try {
            URL url = new URL(urlStr);
            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("GET");
            conn.setConnectTimeout(4000);
            conn.setReadTimeout(5000);
            if (bearerToken != null && !bearerToken.isEmpty()) {
                conn.setRequestProperty("Authorization", "Bearer " + bearerToken);
            }
            if (conn.getResponseCode() != 200) {
                return null;
            }
            return new JSONObject(readAll(conn.getInputStream()));
        } catch (Exception e) {
            return null;
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    private static String readAll(InputStream is) throws Exception {
        if (is == null) return "";
        StringBuilder sb = new StringBuilder();
        try (BufferedReader br = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
            String line;
            while ((line = br.readLine()) != null) {
                sb.append(line);
            }
        }
        return sb.toString();
    }
}
