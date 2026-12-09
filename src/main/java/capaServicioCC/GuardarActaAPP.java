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
import capaSeguridad.FirebaseAuthHelper;
import capaSeguridad.FirebaseAuthHelper.AuthContext;

/**
 * Crea o actualiza (edita/agrega firmas/actualiza compromisos) un acta digital desde AppOperaciones.
 * Ruta: /ProyectoPizzaAmericana/GuardarActaAPP
 * Requiere Bearer token valido de Firebase Auth y valida propiedad del acta en ediciones.
 */
@WebServlet("/GuardarActaAPP")
public class GuardarActaAPP extends HttpServlet {
    private static final long serialVersionUID = 1L;

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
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

        StringBuilder jsonBuffer = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(request.getInputStream(), "UTF-8"))) {
            String line;
            while ((line = reader.readLine()) != null) {
                jsonBuffer.append(line);
            }
        } catch (Exception e) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            out.write("{\"status\":\"error\",\"message\":\"Error leyendo el JSON.\"}");
            return;
        }

        ActasCtrl ctrl = new ActasCtrl();
        try {
            String respuesta = ctrl.guardarActa(jsonBuffer.toString(), auth);
            out.write(respuesta);
        } catch (SecurityException se) {
            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
            out.write("{\"status\":\"error\",\"message\":\"" + se.getMessage().replace("\"", "'") + "\"}");
        }
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        response.setStatus(HttpServletResponse.SC_METHOD_NOT_ALLOWED);
        response.setContentType("application/json; charset=UTF-8");
        response.getWriter().write("{\"status\":\"error\",\"message\":\"Use POST con cuerpo JSON.\"}");
    }

    @Override
    protected void doOptions(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        response.addHeader("Access-Control-Allow-Origin", "*");
        response.addHeader("Access-Control-Allow-Methods", "POST, OPTIONS");
        response.addHeader("Access-Control-Allow-Headers", "Content-Type, Authorization");
        response.setStatus(HttpServletResponse.SC_OK);
    }
}
