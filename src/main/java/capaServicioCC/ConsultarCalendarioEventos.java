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
 * Consulta eventos y fechas especiales planificadas en el sistema.
 *
 * Ruta: /ProyectoPizzaAmericana/ConsultarCalendarioEventos
 * Parámetros:
 *   - fecha_desde, fecha_hasta (YYYY-MM-DD)
 *   - categoria (FUTBOL, FESTIVO, CIUDAD_CONCIERTO, PROMO_INTERNA, COMERCIAL, OTRO, o vacio/TODAS)
 *   - filtro (búsqueda por texto)
 *   - proximos_dias (opcional: número de días futuros a consultar, ej: 15)
 */
@WebServlet("/ConsultarCalendarioEventos")
public class ConsultarCalendarioEventos extends HttpServlet {
    private static final long serialVersionUID = 1L;

    public ConsultarCalendarioEventos() {
        super();
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        procesar(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        procesar(request, response);
    }

    private void procesar(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");
        response.setContentType("application/json;charset=UTF-8");
        response.addHeader("Access-Control-Allow-Origin", "*");

        PrintWriter out = response.getWriter();
        CalendarioEventoCtrl ctrl = new CalendarioEventoCtrl();

        String proximosDiasStr = request.getParameter("proximos_dias");
        if (proximosDiasStr != null && !proximosDiasStr.trim().isEmpty()) {
            try {
                int dias = Integer.parseInt(proximosDiasStr.trim());
                out.write(ctrl.proximosJson(dias));
                return;
            } catch (NumberFormatException ignored) {}
        }

        String fechaDesde = request.getParameter("fecha_desde");
        String fechaHasta = request.getParameter("fecha_hasta");
        String categoria = request.getParameter("categoria");
        String filtro = request.getParameter("filtro");

        if (fechaDesde == null || fechaDesde.trim().isEmpty() || fechaHasta == null || fechaHasta.trim().isEmpty()) {
            // Por defecto, consulta el mes actual +/- 15 días si no viene rango
            java.time.LocalDate hoy = java.time.LocalDate.now();
            fechaDesde = hoy.withDayOfMonth(1).minusDays(7).toString();
            fechaHasta = hoy.plusMonths(1).withDayOfMonth(hoy.plusMonths(1).lengthOfMonth()).plusDays(7).toString();
        }

        out.write(ctrl.listarJson(fechaDesde.trim(), fechaHasta.trim(), categoria, filtro));
    }
}
