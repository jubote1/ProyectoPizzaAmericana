package capaServicioCC;

import java.io.IOException;
import java.io.PrintWriter;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import capaControladorCC.ActasCtrl;
import capaSeguridad.FirebaseAuthHelper;
import capaSeguridad.FirebaseAuthHelper.AuthContext;

/**
 * Lista actas registradas o consulta el detalle completo de un acta para visualizar/editar/firmar.
 * Requiere token valido de Firebase Auth: solo Gestion Humana / Administrador consultan todas;
 * los demas usuarios solo pueden consultar las actas creadas por ellos.
 */
@WebServlet("/ObtenerActasAPP")
public class ObtenerActasAPP extends HttpServlet {
    private static final long serialVersionUID = 1L;

    private Integer parseIntOpt(String val) {
        if (val == null || val.trim().isEmpty() || "ALL".equalsIgnoreCase(val)) return null;
        try {
            return Integer.parseInt(val.trim());
        } catch (Exception e) {
            return null;
        }
    }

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
            out.write("{\"status\":\"error\",\"message\":\"Sesión no válida o expirada. Vuelve a iniciar sesión.\"}");
            return;
        }

        ActasCtrl ctrl = new ActasCtrl();
        Integer idActa = parseIntOpt(request.getParameter("idacta"));
        if (idActa != null && idActa > 0) {
            try {
                out.write(ctrl.obtenerDetalleActa(idActa, auth));
            } catch (SecurityException se) {
                response.setStatus(HttpServletResponse.SC_FORBIDDEN);
                out.write("{\"status\":\"error\",\"message\":\"" + se.getMessage().replace("\"", "'") + "\"}");
            }
            return;
        }

        String fechaInicio = request.getParameter("fecha_inicio");
        String fechaFin = request.getParameter("fecha_fin");
        Integer idTipoActa = parseIntOpt(request.getParameter("idtipoacta"));
        Integer idTienda = parseIntOpt(request.getParameter("idtienda"));
        String estado = request.getParameter("estado");
        Integer idEmpleado = parseIntOpt(request.getParameter("idempleado"));

        out.write(ctrl.listarActas(fechaInicio, fechaFin, idTipoActa, idTienda, estado, idEmpleado, auth));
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
