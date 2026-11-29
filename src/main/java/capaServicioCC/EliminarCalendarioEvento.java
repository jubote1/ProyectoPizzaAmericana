package capaServicioCC;

import java.io.IOException;
import java.io.PrintWriter;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import capaControladorCC.CalendarioEventoCtrl;

/**
 * Eliminación lógica de un evento del calendario de fechas especiales.
 *
 * Ruta: /ProyectoPizzaAmericana/EliminarCalendarioEvento
 * Método: POST
 */
@WebServlet("/EliminarCalendarioEvento")
public class EliminarCalendarioEvento extends HttpServlet {
    private static final long serialVersionUID = 1L;

    public EliminarCalendarioEvento() {
        super();
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");
        response.setContentType("application/json;charset=UTF-8");
        response.addHeader("Access-Control-Allow-Origin", "*");

        PrintWriter out = response.getWriter();
        String idStr = request.getParameter("idevento");
        String usuario = request.getParameter("usuario");

        int idevento = 0;
        try {
            if (idStr != null && !idStr.trim().isEmpty()) {
                idevento = Integer.parseInt(idStr.trim());
            }
        } catch (NumberFormatException ignored) {}

        CalendarioEventoCtrl ctrl = new CalendarioEventoCtrl();
        out.write(ctrl.eliminar(idevento, usuario != null ? usuario.trim() : "sistema"));
    }
}
