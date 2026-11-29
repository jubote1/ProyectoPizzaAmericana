package capaServicioCC;

import java.io.IOException;
import java.io.PrintWriter;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import capaControladorCC.CalendarioEventoCtrl;
import capaModeloCC.CalendarioEvento;

/**
 * Registra o actualiza una fecha especial o evento en el calendario de Pizza Americana.
 *
 * Ruta: /ProyectoPizzaAmericana/GuardarCalendarioEvento
 * Método: POST
 */
@WebServlet("/GuardarCalendarioEvento")
public class GuardarCalendarioEvento extends HttpServlet {
    private static final long serialVersionUID = 1L;

    public GuardarCalendarioEvento() {
        super();
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");
        response.setContentType("application/json;charset=UTF-8");
        response.addHeader("Access-Control-Allow-Origin", "*");

        PrintWriter out = response.getWriter();

        String idStr = request.getParameter("idevento");
        String fecha = request.getParameter("fecha");
        String hora = request.getParameter("hora");
        String titulo = request.getParameter("titulo");
        String categoria = request.getParameter("categoria");
        String descripcion = request.getParameter("descripcion");
        String impacto = request.getParameter("impacto_esperado");
        String tiendas = request.getParameter("tiendas_afectadas");
        String usuario = request.getParameter("usuario");

        int idevento = 0;
        try {
            if (idStr != null && !idStr.trim().isEmpty()) {
                idevento = Integer.parseInt(idStr.trim());
            }
        } catch (NumberFormatException ignored) {}

        CalendarioEvento ev = new CalendarioEvento();
        ev.setIdevento(idevento);
        ev.setFecha(fecha);
        ev.setHora(hora != null && !hora.trim().isEmpty() ? hora.trim() : "00:00");
        ev.setTitulo(titulo);
        ev.setCategoria(categoria != null && !categoria.trim().isEmpty() ? categoria.trim().toUpperCase() : "FESTIVO");
        ev.setDescripcion(descripcion);
        ev.setImpactoEsperado(impacto != null && !impacto.trim().isEmpty() ? impacto.trim().toUpperCase() : "ALTO");
        ev.setTiendasAfectadas(tiendas != null && !tiendas.trim().isEmpty() ? tiendas.trim() : "TODAS");

        if (idevento > 0) {
            ev.setUsuarioModifica(usuario != null ? usuario.trim() : "sistema");
        } else {
            ev.setUsuarioRegistra(usuario != null ? usuario.trim() : "sistema");
        }

        CalendarioEventoCtrl ctrl = new CalendarioEventoCtrl();
        out.write(ctrl.guardar(ev));
    }
}
