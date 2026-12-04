package capaServicioCC;

import java.io.IOException;
import java.io.PrintWriter;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import org.json.JSONArray;
import org.json.JSONObject;

import capaSeguridad.FirebaseAuthHelper;
import capaSeguridad.FirebaseAuthHelper.AuthContext;

/**
 * Expone los permisos reales del usuario autenticado desde MySQL (permisos.usuario_modulo)
 * resolviendo su empleado por cedula (documento) desde Firebase/Firestore.
 */
@WebServlet("/ObtenerPermisosAPP")
public class ObtenerPermisosAPP extends HttpServlet {
    private static final long serialVersionUID = 1L;

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        response.addHeader("Access-Control-Allow-Origin", "*");
        response.addHeader("Access-Control-Allow-Headers", "Content-Type, Authorization");
        request.setCharacterEncoding("UTF-8");
        response.setContentType("application/json; charset=UTF-8");
        response.setCharacterEncoding("UTF-8");

        PrintWriter out = response.getWriter();
        AuthContext auth = FirebaseAuthHelper.authenticate(request);
        if (auth == null) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            out.write("{\"status\":\"error\",\"message\":\"Sesión no válida o expirada.\"}");
            return;
        }

        JSONObject res = new JSONObject();
        res.put("status", "success");
        res.put("autorizado", auth.autorizado);
        res.put("usuario_inactivo", auth.usuarioInactivo);
        res.put("documento", auth.documento != null ? auth.documento : "");
        res.put("idempleado", auth.idEmpleado);
        res.put("idusuario_web", auth.idUsuarioWeb);
        res.put("username", auth.username != null ? auth.username : "");
        res.put("es_admin", auth.esAdmin);
        res.put("puede_ver_todas_actas", auth.esAdminOGestionHumana);
        res.put("tiene_config_app_mysql", auth.tieneConfigAppMysql);

        JSONArray arr = new JSONArray();
        if (auth.modulos != null) {
            for (String m : auth.modulos) {
                arr.put(m);
            }
        }
        res.put("modulos", arr);

        JSONArray legacyArr = new JSONArray();
        if (!auth.esAdmin && !auth.tieneConfigAppMysql && auth.legacyFirestorePermisos != null) {
            for (String lp : auth.legacyFirestorePermisos) {
                legacyArr.put(lp);
            }
        }
        res.put("legacy_permisos", legacyArr);
        out.write(res.toString());
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        doGet(request, response);
    }

    @Override
    protected void doOptions(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        response.addHeader("Access-Control-Allow-Origin", "*");
        response.addHeader("Access-Control-Allow-Methods", "GET, POST, OPTIONS");
        response.addHeader("Access-Control-Allow-Headers", "Content-Type, Authorization");
        response.setStatus(HttpServletResponse.SC_OK);
    }
}
