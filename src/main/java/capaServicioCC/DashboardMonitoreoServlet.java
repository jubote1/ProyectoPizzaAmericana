package capaServicioCC;

import java.io.IOException;
import java.io.PrintWriter;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import capaControladorCC.MonitoreoDashboardCtrl;

@WebServlet("/DashboardMonitoreo")
public class DashboardMonitoreoServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;

    public DashboardMonitoreoServlet() {
        super();
    }

    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        response.setHeader("Access-Control-Allow-Origin", "*");
        response.setHeader("Access-Control-Allow-Methods", "GET, POST, OPTIONS");
        response.setHeader("Access-Control-Allow-Headers", "Content-Type");
        response.setContentType("application/json; charset=UTF-8");
        response.setCharacterEncoding("UTF-8");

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
