package capaControladorCC;

import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.json.simple.JSONArray;
import org.json.simple.JSONObject;
import org.json.simple.parser.JSONParser;

import com.google.gson.Gson;

import capaDAOCC.TiempoPedidoDAO;
import capaDAOCC.TiendaDAO;
import capaDAOCC.UsuarioRolDAO;
import capaModeloCC.MonitoreoDashboardItem;
import capaModeloCC.MonitoreoDashboardResponse;
import capaModeloCC.MonitoreoTienda;
import capaModeloCC.PedidoPrioridad;
import capaModeloCC.TiempoPedido;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

public class MonitoreoDashboardCtrl {

    private static final long CACHE_TTL_MS = 8000L;
    private static final Object CACHE_LOCK = new Object();
    private static volatile String cachedJson = null;
    private static volatile long cachedAtMs = 0L;

    private static final String ROL_MONITOREO = "Monitoreo Operativo";
    private static final String ROL_SUPERADMIN = "Superadministrador";

    private final Gson gson = new Gson();
    private final JSONParser parser = new JSONParser();

    /**
     * Verifica si el usuario tiene acceso al Dashboard de Monitoreo en Vivo
     * (solo roles Monitoreo Operativo o Superadministrador).
     */
    public static boolean puedeVer(final int idUsuario) {
        if (idUsuario <= 0) {
            return false;
        }
        final ArrayList<String> roles = UsuarioRolDAO.listarNombresRolPorUsuario(idUsuario);
        if (roles == null) {
            return false;
        }
        for (int i = 0; i < roles.size(); i++) {
            final String rol = roles.get(i);
            if (ROL_MONITOREO.equalsIgnoreCase(rol) || ROL_SUPERADMIN.equalsIgnoreCase(rol)) {
                return true;
            }
        }
        return false;
    }

    public String obtenerDashboardCompleto() {
        return obtenerDashboardCompleto(false);
    }

    /**
     * Retorna el estado consolidado del dashboard reutilizando un micro-cache
     * compartido de 8 segundos para evitar sobrecargar las tiendas si varios
     * usuarios tienen el monitor abierto simultaneamente.
     */
    public String obtenerDashboardCompleto(boolean forzarActualizacion) {
        long ahoraMs = System.currentTimeMillis();
        if (!forzarActualizacion && cachedJson != null && (ahoraMs - cachedAtMs) < CACHE_TTL_MS) {
            return cachedJson;
        }
        synchronized (CACHE_LOCK) {
            ahoraMs = System.currentTimeMillis();
            if (!forzarActualizacion && cachedJson != null && (ahoraMs - cachedAtMs) < CACHE_TTL_MS) {
                return cachedJson;
            }
            String nuevoJson = consultarDashboardEnVivo();
            cachedJson = nuevoJson;
            cachedAtMs = System.currentTimeMillis();
            return nuevoJson;
        }
    }

    private String consultarDashboardEnVivo() {
        MonitoreoDashboardResponse dashboard = new MonitoreoDashboardResponse();
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        SimpleDateFormat sdfHoy = new SimpleDateFormat("yyyy-MM-dd");
        Date ahora = new Date();
        dashboard.timestamp = sdf.format(ahora);
        String fechaHoy = sdfHoy.format(ahora);

        // 1. Obtener estados de tiendas desde Central (bloqueos y canales)
        Map<Integer, TiempoPedido> mapaTiempos = new HashMap<>();
        try {
            ArrayList<TiempoPedido> listaTiempos = TiempoPedidoDAO.retornarTiemposPedidos();
            for (TiempoPedido tp : listaTiempos) {
                mapaTiempos.put(tp.getIdtienda(), tp);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }

        // 2. Obtener lista de hosts de tiendas
        ArrayList<JSONObject> tiendas = TiendaDAO.obtenerHostTiendas();
        ExecutorService executor = Executors.newFixedThreadPool(12);
        List<Callable<MonitoreoDashboardItem>> tasks = new ArrayList<>();

        OkHttpClient client = utilidadesCC.ClientesHttp.ok().newBuilder()
                .connectTimeout(3, TimeUnit.SECONDS)
                .readTimeout(3, TimeUnit.SECONDS)
                .callTimeout(4, TimeUnit.SECONDS)
                .build();

        for (JSONObject t : tiendas) {
            int idtienda = t.get("idtienda") != null ? Integer.parseInt(t.get("idtienda").toString()) : 0;
            String nombre = (String) t.get("nombre");
            String hosbd = (String) t.get("hosbd");
            String funcional = (String) t.get("funcional");

            // Solo mostrar tiendas operativas / funcionales y excluir Bodega
            if (!"S".equalsIgnoreCase(funcional)) {
                continue;
            }
            if (idtienda == 12 || (nombre != null && nombre.equalsIgnoreCase("Bodega"))) {
                continue;
            }
            if (hosbd == null || hosbd.trim().isEmpty()) {
                continue;
            }

            TiempoPedido infoCentral = mapaTiempos.get(idtienda);

            tasks.add(() -> {
                MonitoreoDashboardItem item = new MonitoreoDashboardItem();
                item.idtienda = idtienda;
                item.nombre = nombre;
                item.hosbd = hosbd;
                item.conexion = false;
                item.error_comunicacion = false;

                if (infoCentral != null) {
                    item.estado = infoCentral.getEstado() != null ? infoCentral.getEstado() : "DISPONIBLE";
                    item.canales_bloqueados = infoCentral.getCanalesBloqueados() != null ? infoCentral.getCanalesBloqueados() : "";
                    item.tiempopedido = infoCentral.getMinutosPedido();
                }

                // 2.1 Consultar estado operativo (cocina, domiciliarios, etc.)
                String urlEstado = "http://" + hosbd.trim() + ":8188/ProyectoTiendaAmericana/ObtenerMonitoreoEstadoPedido";
                Request reqEstado = new Request.Builder().url(urlEstado).build();
                try (Response res = client.newCall(reqEstado).execute()) {
                    if (res.isSuccessful() && res.body() != null) {
                        String body = res.body().string();
                        MonitoreoTienda mt = gson.fromJson(body, MonitoreoTienda.class);
                        item.conexion = true;
                        item.pedidoscocina = mt.pedidoscocina;
                        item.pedidoscocinapv = mt.pedidoscocinapv;
                        item.pedidoscocinadidi = mt.pedidoscocinadidi;
                        item.pedidosenruta = mt.pedidosenruta;
                        item.pedidoscocinarappi = mt.pedidoscocinarappi;
                        item.pedidoscocinadomicilio = mt.pedidoscocinadomicilio;
                        item.pedidospendientesalir = mt.pedidospendientesalir;
                        item.domiciliarios = mt.domiciliarios;
                        item.artesanos = mt.artesanos;
                        item.alerta_pendientes = item.pedidospendientesalir > (item.domiciliarios * 3);
                    } else {
                        item.error_comunicacion = true;
                    }
                } catch (Exception e) {
                    item.error_comunicacion = true;
                }

                // 2.2 Consultar pedido prioritario
                String urlPrio = "http://" + hosbd.trim() + ":8188/ProyectoTiendaAmericana/ObtenerPedidoPrioridadV2";
                Request reqPrio = new Request.Builder().url(urlPrio).build();
                try (Response res = client.newCall(reqPrio).execute()) {
                    if (res.isSuccessful() && res.body() != null) {
                        String body = res.body().string();
                        PedidoPrioridad prio = gson.fromJson(body, PedidoPrioridad.class);
                        if (prio != null && prio.idpedidotienda > 0) {
                            prio.nombretienda = nombre;
                            item.prioridad = prio;
                        }
                    }
                } catch (Exception e) {
                    // Si falla prioridad, no rompe el resto de la tienda
                }

                return item;
            });
        }

        try {
            List<Future<MonitoreoDashboardItem>> futures = executor.invokeAll(tasks, 5, TimeUnit.SECONDS);
            for (Future<MonitoreoDashboardItem> f : futures) {
                if (f.isDone()) {
                    try {
                        MonitoreoDashboardItem item = f.get();
                        dashboard.tiendas.add(item);

                        // Acumular totales
                        dashboard.total_cocina += item.pedidoscocina;
                        dashboard.total_pendientes += item.pedidospendientesalir;
                        dashboard.total_domiciliarios += item.domiciliarios;
                        dashboard.total_en_ruta += item.pedidosenruta;
                        dashboard.total_pv += item.pedidoscocinapv;
                        dashboard.total_didi += item.pedidoscocinadidi;
                        dashboard.total_rappi += item.pedidoscocinarappi;
                        dashboard.total_domicilio += item.pedidoscocinadomicilio;
                        dashboard.total_artesanos += item.artesanos;

                        if (item.conexion) {
                            dashboard.tiendas_activas++;
                        } else {
                            dashboard.tiendas_desconectadas++;
                        }

                        if ("BLOQUEADA".equalsIgnoreCase(item.estado) || (item.canales_bloqueados != null && item.canales_bloqueados.contains("TODOS"))) {
                            dashboard.tiendas_bloqueadas++;
                        }

                        if (item.alerta_pendientes) {
                            dashboard.alertas_activas++;
                        }
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            executor.shutdown();
        }

        // 3. Pagos virtuales del día
        try {
            PedidoCtrl pedCtrl = new PedidoCtrl();
            String pagosRaw = pedCtrl.obtenerPedidosMonitoreoPagoVirtual(fechaHoy, fechaHoy);
            if (pagosRaw != null && !pagosRaw.trim().isEmpty()) {
                Object parsed = parser.parse(pagosRaw);
                if (parsed instanceof JSONObject) {
                    JSONObject objPagos = (JSONObject) parsed;
                    Object pedidosObj = objPagos.get("pedidos");
                    dashboard.pagos_virtuales = (pedidosObj != null) ? pedidosObj : new JSONArray();
                } else {
                    dashboard.pagos_virtuales = parsed;
                }
            } else {
                dashboard.pagos_virtuales = new JSONArray();
            }
        } catch (Exception e) {
            dashboard.pagos_virtuales = new JSONArray();
        }

        // 4. PQRS pendientes
        try {
            SolicitudPQRSCtrl pqrsCtrl = new SolicitudPQRSCtrl();
            String pqrsRaw = pqrsCtrl.obtenerPendientesPqrs(null);
            if (pqrsRaw != null && !pqrsRaw.trim().isEmpty()) {
                dashboard.pqrs = parser.parse(pqrsRaw);
            } else {
                dashboard.pqrs = new JSONArray();
            }
        } catch (Exception e) {
            dashboard.pqrs = new JSONArray();
        }

        if (dashboard.pagos_virtuales instanceof List) {
            dashboard.total_pagos_virtuales = ((List<?>) dashboard.pagos_virtuales).size();
        }
        if (dashboard.pqrs instanceof List) {
            dashboard.total_pqrs = ((List<?>) dashboard.pqrs).size();
        }

        return gson.toJson(dashboard);
    }
}
