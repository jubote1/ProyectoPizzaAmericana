package capaServicioCC;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import capaControladorCC.ActasCtrl;

/**
 * Crea o actualiza (edita/agrega firmas/actualiza compromisos) un acta digital desde AppOperaciones.
 * Ruta: /ProyectoPizzaAmericana/GuardarActaAPP
 * Metodo: POST con cuerpo JSON UTF-8.
 */
@WebServlet("/GuardarActaAPP")
public class GuardarActaAPP extends HttpServlet {
    private static final long serialVersionUID = 1L;

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        response.addHeader("Access-Control-Allow-Origin", "*");
        request.setCharacterEncoding("UTF-8");
        response.setContentType("application/json; charset=UTF-8");
        response.setCharacterEncoding("UTF-8");

        StringBuilder jsonBuffer = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(request.getInputStream(), "UTF-8"))) {
            String line;
            while ((line = reader.readLine()) != null) {
                jsonBuffer.append(line);
            }
        } catch (Exception e) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            response.getWriter().write("{\"status\":\"error\",\"message\":\"Error leyendo el JSON.\"}");
            return;
        }

        ActasCtrl ctrl = new ActasCtrl();
        String respuesta = ctrl.guardarActa(jsonBuffer.toString());
        PrintWriter out = response.getWriter();
        out.write(respuesta);
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        response.setStatus(HttpServletResponse.SC_METHOD_NOT_ALLOWED);
        response.setContentType("application/json; charset=UTF-8");
        response.getWriter().write("{\"status\":\"error\",\"message\":\"Use POST con cuerpo JSON.\"}");
    }
}
