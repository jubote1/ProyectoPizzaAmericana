package capaModeloCC;

import java.util.ArrayList;
import java.util.List;

public class MonitoreoDashboardResponse {
    public String timestamp;
    public int total_cocina;
    public int total_pendientes;
    public int total_domiciliarios;
    public int total_en_ruta;
    public int total_pv;
    public int total_didi;
    public int total_rappi;
    public int total_domicilio;
    public int total_artesanos;
    public int total_pagos_virtuales;
    public int total_pqrs;
    public int tiendas_activas;
    public int tiendas_bloqueadas;
    public int tiendas_desconectadas;
    public int alertas_activas;

    public List<MonitoreoDashboardItem> tiendas = new ArrayList<>();
    public Object pagos_virtuales;
    public Object pqrs;

    public MonitoreoDashboardResponse() {
    }
}
