package capaServicioCC;

import java.io.IOException;
import java.io.PrintWriter;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import capaControladorCC.ActasCtrl;

/**
 * Consulta los tipos de actas activos y su esquema JSON dinamico (+ opcional empleados y tiendas).
 * Ruta: /ProyectoPizzaAmericana/ObtenerTiposActaAPP
 * Parametros opcionales: incluir_catalogos=1 (incluye lista de empleados activos y tiendas).
 */
@WebServlet("/ObtenerTiposActaAPP")
public class ObtenerTiposActaAPP extends HttpServlet {
    private static final long serialVersionUID = 1L;

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        response.addHeader("Access-Control-Allow-Origin", "*");
        request.setCharacterEncoding("UTF-8");
        response.setContentType("application/json; charset=UTF-8");
        response.setCharacterEncoding("UTF-8");

        String inc = request.getParameter("incluir_catalogos");
        boolean incluirCatalogos = "1".equals(inc) || "true".equalsIgnoreCase(inc);

        ActasCtrl ctrl = new ActasCtrl();
        PrintWriter out = response.getWriter();
        out.write(ctrl.obtenerTiposActa(incluirCatalogos));
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        doGet(request, response);
    }
}
