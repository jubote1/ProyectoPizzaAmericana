package capaServicioCC;

import java.io.IOException;
import java.io.PrintWriter;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

import capaControladorCC.MonitoreoDashboardCtrl;
import capaModeloCC.Usuario;

@WebServlet("/DashboardMonitoreo")
public class DashboardMonitoreoServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;

    public DashboardMonitoreoServlet() {
        super();
    }

    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        response.setContentType("application/json; charset=UTF-8");
        response.setCharacterEncoding("UTF-8");

        HttpSession sesion = request.getSession(false);
        if (sesion == null || !(sesion.getAttribute("usuario") instanceof Usuario)) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            try (PrintWriter out = response.getWriter()) {
                out.write("{\"error\": \"Sesion no valida. Vuelva a ingresar.\"}");
                out.flush();
            }
            return;
        }

        Usuario usuario = (Usuario) sesion.getAttribute("usuario");
        if (!MonitoreoDashboardCtrl.puedeVer(usuario.getId())) {
            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
            try (PrintWriter out = response.getWriter()) {
                out.write("{\"error\": \"No tiene permiso para acceder al Dashboard de Monitoreo.\"}");
                out.flush();
            }
            return;
        }

        boolean forzar = "1".equals(request.getParameter("force")) || "true".equalsIgnoreCase(request.getParameter("force"));

        try (PrintWriter out = response.getWriter()) {
            MonitoreoDashboardCtrl ctrl = new MonitoreoDashboardCtrl();
            String json = ctrl.obtenerDashboardCompleto(forzar);
            out.write(json);
            out.flush();
        } catch (Exception e) {
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            try (PrintWriter out = response.getWriter()) {
                out.write("{\"error\": \"Error generando dashboard: " + e.getMessage() + "\"}");
                out.flush();
            }
        }
    }

    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        doGet(request, response);
    }
}
