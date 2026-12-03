package capaControladorCC;

import org.json.JSONObject;

import capaDAOCC.ActasDAO;

/**
 * Controlador de Actas Digitales para servicios consumidos por AppOperaciones.
 */
public class ActasCtrl {

    public String obtenerTiposActa(boolean incluirCatalogos) {
        JSONObject res = new JSONObject();
        try {
            res.put("status", "success");
            res.put("tipos", ActasDAO.obtenerTiposActaActivos());
            if (incluirCatalogos) {
                res.put("empleados", ActasDAO.obtenerEmpleadosActivos());
                res.put("tiendas", ActasDAO.obtenerTiendasActivas());
            }
        } catch (Exception e) {
            res.put("status", "error");
            res.put("message", e.getMessage());
        }
        return res.toString();
    }

    public String listarActas(String fechaInicio, String fechaFin, Integer idTipoActa,
                              Integer idTienda, String estado, Integer idEmpleado) {
        JSONObject res = new JSONObject();
        try {
            res.put("status", "success");
            res.put("data", ActasDAO.listarActas(fechaInicio, fechaFin, idTipoActa, idTienda, estado, idEmpleado));
        } catch (Exception e) {
            res.put("status", "error");
            res.put("message", e.getMessage());
        }
        return res.toString();
    }

    public String obtenerDetalleActa(int idActa) {
        JSONObject res = new JSONObject();
        try {
            JSONObject detalle = ActasDAO.obtenerDetalleActa(idActa);
            if (detalle == null) {
                res.put("status", "error");
                res.put("message", "Acta no encontrada.");
            } else {
                res.put("status", "success");
                res.put("data", detalle);
            }
        } catch (Exception e) {
            res.put("status", "error");
            res.put("message", e.getMessage());
        }
        return res.toString();
    }

    public String guardarActa(String jsonBody) {
        JSONObject res = new JSONObject();
        try {
            JSONObject payload = new JSONObject(jsonBody);
            if (!payload.has("origen") || payload.optString("origen", "").isEmpty()) {
                payload.put("origen", "AppOperaciones");
            }
            return ActasDAO.guardarActa(payload).toString();
        } catch (Exception e) {
            res.put("status", "error");
            res.put("message", e.getMessage());
            return res.toString();
        }
    }
}
