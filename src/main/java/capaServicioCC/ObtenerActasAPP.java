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
 * Lista actas registradas o consulta el detalle completo de un acta para visualizar/editar/firmar.
 * Ruta: /ProyectoPizzaAmericana/ObtenerActasAPP
 * Parametros:
 *  - idacta (opcional: si se envia > 0, retorna el detalle completo del acta)
 *  - fecha_inicio, fecha_fin, idtipoacta, idtienda, estado, idempleado (filtros para listado)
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
        request.setCharacterEncoding("UTF-8");
        response.setContentType("application/json; charset=UTF-8");
        response.setCharacterEncoding("UTF-8");

        ActasCtrl ctrl = new ActasCtrl();
        PrintWriter out = response.getWriter();

        Integer idActa = parseIntOpt(request.getParameter("idacta"));
        if (idActa != null && idActa > 0) {
            out.write(ctrl.obtenerDetalleActa(idActa));
            return;
        }

        String fechaInicio = request.getParameter("fecha_inicio");
        String fechaFin = request.getParameter("fecha_fin");
        Integer idTipoActa = parseIntOpt(request.getParameter("idtipoacta"));
        Integer idTienda = parseIntOpt(request.getParameter("idtienda"));
        String estado = request.getParameter("estado");
        Integer idEmpleado = parseIntOpt(request.getParameter("idempleado"));

        out.write(ctrl.listarActas(fechaInicio, fechaFin, idTipoActa, idTienda, estado, idEmpleado));
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        doGet(request, response);
    }
}
