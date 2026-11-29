package capaControladorCC;

import java.util.List;

import org.json.simple.JSONArray;
import org.json.simple.JSONObject;

import capaDAOCC.CalendarioEventoDAO;
import capaModeloCC.CalendarioEvento;

/**
 * Controlador para la gestión y serialización de Eventos y Fechas Especiales.
 */
public class CalendarioEventoCtrl {

    @SuppressWarnings("unchecked")
    public String listarJson(String fechaDesde, String fechaHasta, String categoria, String filtro) {
        List<CalendarioEvento> lista = CalendarioEventoDAO.listar(fechaDesde, fechaHasta, categoria, filtro);
        JSONObject root = new JSONObject();
        root.put("resultado", "OK");
        root.put("total", lista.size());

        JSONArray arr = new JSONArray();
        for (CalendarioEvento ev : lista) {
            arr.add(aJson(ev));
        }
        root.put("eventos", arr);
        return root.toJSONString();
    }

    @SuppressWarnings("unchecked")
    public String proximosJson(int dias) {
        List<CalendarioEvento> lista = CalendarioEventoDAO.proximos(dias);
        JSONObject root = new JSONObject();
        root.put("resultado", "OK");
        root.put("total", lista.size());

        JSONArray arr = new JSONArray();
        for (CalendarioEvento ev : lista) {
            arr.add(aJson(ev));
        }
        root.put("eventos", arr);
        return root.toJSONString();
    }

    @SuppressWarnings("unchecked")
    public String guardar(CalendarioEvento e) {
        JSONObject res = new JSONObject();
        if (e.getFecha().isEmpty() || !e.getFecha().matches("\\d{4}-\\d{2}-\\d{2}")) {
            res.put("resultado", "ERROR");
            res.put("mensaje", "La fecha es obligatoria y debe tener formato YYYY-MM-DD.");
            return res.toJSONString();
        }
        if (e.getTitulo().isEmpty()) {
            res.put("resultado", "ERROR");
            res.put("mensaje", "El título del evento es obligatorio.");
            return res.toJSONString();
        }

        if (e.getIdevento() > 0) {
            boolean ok = CalendarioEventoDAO.modificar(e);
            res.put("resultado", ok ? "OK" : "ERROR");
            res.put("mensaje", ok ? "Evento actualizado correctamente." : "No se pudo actualizar el evento.");
            res.put("idevento", e.getIdevento());
        } else {
            int id = CalendarioEventoDAO.crear(e);
            if (id > 0) {
                res.put("resultado", "OK");
                res.put("mensaje", "Evento programado con éxito.");
                res.put("idevento", id);
            } else {
                res.put("resultado", "ERROR");
                res.put("mensaje", "No se pudo crear el evento en el calendario.");
            }
        }
        return res.toJSONString();
    }

    @SuppressWarnings("unchecked")
    public String eliminar(int idevento, String usuario) {
        JSONObject res = new JSONObject();
        if (idevento <= 0) {
            res.put("resultado", "ERROR");
            res.put("mensaje", "ID de evento inválido.");
            return res.toJSONString();
        }
        boolean ok = CalendarioEventoDAO.eliminar(idevento, usuario);
        res.put("resultado", ok ? "OK" : "ERROR");
        res.put("mensaje", ok ? "Evento eliminado del calendario." : "No se pudo eliminar el evento.");
        return res.toJSONString();
    }

    @SuppressWarnings("unchecked")
    private JSONObject aJson(CalendarioEvento ev) {
        JSONObject o = new JSONObject();
        o.put("idevento", ev.getIdevento());
        o.put("fecha", ev.getFecha());
        o.put("hora", ev.getHora());
        o.put("titulo", ev.getTitulo());
        o.put("categoria", ev.getCategoria());
        o.put("descripcion", ev.getDescripcion());
        o.put("impacto_esperado", ev.getImpactoEsperado());
        o.put("tiendas_afectadas", ev.getTiendasAfectadas());
        o.put("usuario_registra", ev.getUsuarioRegistra());
        o.put("creado_en", ev.getCreadoEn());
        o.put("usuario_modifica", ev.getUsuarioModifica());
        o.put("modificado_en", ev.getModificadoEn());
        return o;
    }
}
