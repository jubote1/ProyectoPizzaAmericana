package capaModeloCC;

public class MonitoreoDashboardItem {
    public int idtienda;
    public String nombre;
    public String hosbd;
    public boolean conexion;
    public String estado;
    public String canales_bloqueados;
    public int tiempopedido;

    // Metricas de cocina y operacion
    public int pedidoscocina;
    public int pedidoscocinapv;
    public int pedidoscocinadidi;
    public int pedidosenruta;
    public int pedidoscocinarappi;
    public int pedidoscocinadomicilio;
    public int pedidospendientesalir;
    public int domiciliarios;
    public int artesanos;
    public boolean alerta_pendientes;
    public boolean error_comunicacion;

    // Pedido de mayor prioridad
    public PedidoPrioridad prioridad;

    public MonitoreoDashboardItem() {
        this.estado = "DISPONIBLE";
        this.canales_bloqueados = "";
    }
}
