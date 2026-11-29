package capaModeloCC;

/**
 * Modelo para el Calendario de Fechas Especiales, Partidos, Festivos y Eventos del Negocio.
 *
 * Permite a la Dirección General, Líderes de Zona, Contact Center, PQRS y CRM
 * conocer y registrar los hitos que aumentan o impactan la demanda operativa de Pizza Americana.
 */
public class CalendarioEvento {

    private int idevento;
    private String fecha = "";
    private String hora = "00:00";
    private String titulo = "";
    private String categoria = "FESTIVO"; // FUTBOL, FESTIVO, CIUDAD_CONCIERTO, PROMO_INTERNA, COMERCIAL, OTRO
    private String descripcion = "";
    private String impactoEsperado = "ALTO"; // ALTO, MEDIO, NORMAL
    private String tiendasAfectadas = "TODAS";
    private String usuarioRegistra = "";
    private String creadoEn = "";
    private String usuarioModifica = "";
    private String modificadoEn = "";
    private String activo = "S";

    public CalendarioEvento() {
    }

    public int getIdevento() { return idevento; }
    public void setIdevento(int idevento) { this.idevento = idevento; }

    public String getFecha() { return fecha; }
    public void setFecha(String fecha) { this.fecha = fecha != null ? fecha.trim() : ""; }

    public String getHora() { return hora; }
    public void setHora(String hora) { this.hora = hora != null ? hora.trim() : "00:00"; }

    public String getTitulo() { return titulo; }
    public void setTitulo(String titulo) { this.titulo = titulo != null ? titulo.trim() : ""; }

    public String getCategoria() { return categoria; }
    public void setCategoria(String categoria) { this.categoria = categoria != null ? categoria.trim() : "FESTIVO"; }

    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion != null ? descripcion.trim() : ""; }

    public String getImpactoEsperado() { return impactoEsperado; }
    public void setImpactoEsperado(String impactoEsperado) { this.impactoEsperado = impactoEsperado != null ? impactoEsperado.trim() : "ALTO"; }

    public String getTiendasAfectadas() { return tiendasAfectadas; }
    public void setTiendasAfectadas(String tiendasAfectadas) { this.tiendasAfectadas = tiendasAfectadas != null ? tiendasAfectadas.trim() : "TODAS"; }

    public String getUsuarioRegistra() { return usuarioRegistra; }
    public void setUsuarioRegistra(String usuarioRegistra) { this.usuarioRegistra = usuarioRegistra != null ? usuarioRegistra.trim() : ""; }

    public String getCreadoEn() { return creadoEn; }
    public void setCreadoEn(String creadoEn) { this.creadoEn = creadoEn; }

    public String getUsuarioModifica() { return usuarioModifica; }
    public void setUsuarioModifica(String usuarioModifica) { this.usuarioModifica = usuarioModifica; }

    public String getModificadoEn() { return modificadoEn; }
    public void setModificadoEn(String modificadoEn) { this.modificadoEn = modificadoEn; }

    public String getActivo() { return activo; }
    public void setActivo(String activo) { this.activo = activo != null ? activo.trim() : "S"; }
}
