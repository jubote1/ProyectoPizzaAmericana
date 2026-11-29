package capaModeloCC;

/**
 * Un pedido de plataforma que la tienda tuvo que avanzar a mano, con todo lo que se sabe de el.
 *
 * Junta tres fuentes que viven separadas: la novedad la escribe el POS en la base de la tienda,
 * el numero de orden y la plataforma estan en `pedido` del central, y lo que de verdad paso
 * hay que preguntarselo a DiDi o a Rappi. Por separado ninguna de las tres dice nada util.
 */
public class NovedadPlataforma {

	private int idTienda;
	private String nombreTienda = "";
	private int idPedidoTienda;
	private String novedad = "";
	private String fecha = "";
	private String estadoEnTienda = "";

	private double valorTotal;
	private double valorAnulacion;
	private double valorDescuento;

	/** DID o RAP, como lo guarda pedido.origen. */
	private String plataforma = "";
	private String idOrdenComercio = "";
	/** Los delivery_status que DiDi nos mando. En Rappi siempre es "ninguno": esa tabla no es suya. */
	private String eventosRecibidos = "";
	private boolean falloEnvioATienda;

	// Lo que contesta la plataforma cuando se le pregunta. Se llena aparte, porque sale a internet.
	private int estadoPlataforma = -1;
	private String estadoPlataformaDescripcion = "";
	private boolean entregadoEnPlataforma;
	private boolean canceladoEnPlataforma;
	private String fechaCierrePlataforma = "";
	private boolean consultada;

	public String getNombrePlataforma() {
		if ("DID".equalsIgnoreCase(plataforma)) {
			return "DiDi";
		}
		if ("RAP".equalsIgnoreCase(plataforma)) {
			return "Rappi";
		}
		return plataforma == null || plataforma.isEmpty() ? "(sin identificar)" : plataforma;
	}

	/** La novedad en corto, que el texto completo del POS no cabe en una tabla. */
	public String getNovedadCorta() {
		if (novedad != null && novedad.contains("ESPERA")) {
			return "Se quedo en espera";
		}
		if (novedad != null && novedad.contains("SIN ENTREGAR")) {
			return "Sin entregar por el domiciliario";
		}
		return novedad;
	}

	/**
	 * Lo que hay que entender del caso, en una frase, para no dejar al lector cruzando
	 * columnas. El orden es a proposito: primero lo grave.
	 */
	public String getLectura() {
		if (canceladoEnPlataforma) {
			return "La tienda lo cerro como entregado y la plataforma lo tiene CANCELADO";
		}
		if (entregadoEnPlataforma) {
			return "Quedo bien: la plataforma lo tiene entregado, solo no nos llego el aviso";
		}
		if (estadoPlataforma > 0) {
			return "Sigue abierto en la plataforma: " + estadoPlataformaDescripcion;
		}
		if (falloEnvioATienda) {
			return "No pudimos avisarle a la tienda del cambio de estado";
		}
		if (consultada) {
			return estadoPlataformaDescripcion.isEmpty() ? "No se pudo consultar" : estadoPlataformaDescripcion;
		}
		return "Sin consultar en la plataforma";
	}

	/** Lo que la tienda cobro y la plataforma no reconoce. Cero cuando no hay nada que conciliar. */
	public double getValorPorConciliar() {
		if (!canceladoEnPlataforma) {
			return 0;
		}
		final double neto = valorTotal - valorAnulacion - valorDescuento;
		return neto > 0 ? neto : 0;
	}

	public int getIdTienda() {
		return idTienda;
	}

	public void setIdTienda(int idTienda) {
		this.idTienda = idTienda;
	}

	public String getNombreTienda() {
		return nombreTienda;
	}

	public void setNombreTienda(String nombreTienda) {
		this.nombreTienda = nombreTienda;
	}

	public int getIdPedidoTienda() {
		return idPedidoTienda;
	}

	public void setIdPedidoTienda(int idPedidoTienda) {
		this.idPedidoTienda = idPedidoTienda;
	}

	public String getNovedad() {
		return novedad;
	}

	public void setNovedad(String novedad) {
		this.novedad = novedad;
	}

	public String getFecha() {
		return fecha;
	}

	public void setFecha(String fecha) {
		this.fecha = fecha;
	}

	public String getEstadoEnTienda() {
		return estadoEnTienda;
	}

	public void setEstadoEnTienda(String estadoEnTienda) {
		this.estadoEnTienda = estadoEnTienda;
	}

	public double getValorTotal() {
		return valorTotal;
	}

	public void setValorTotal(double valorTotal) {
		this.valorTotal = valorTotal;
	}

	public double getValorAnulacion() {
		return valorAnulacion;
	}

	public void setValorAnulacion(double valorAnulacion) {
		this.valorAnulacion = valorAnulacion;
	}

	public double getValorDescuento() {
		return valorDescuento;
	}

	public void setValorDescuento(double valorDescuento) {
		this.valorDescuento = valorDescuento;
	}

	public String getPlataforma() {
		return plataforma;
	}

	public void setPlataforma(String plataforma) {
		this.plataforma = plataforma;
	}

	public String getIdOrdenComercio() {
		return idOrdenComercio;
	}

	public void setIdOrdenComercio(String idOrdenComercio) {
		this.idOrdenComercio = idOrdenComercio;
	}

	public String getEventosRecibidos() {
		return eventosRecibidos;
	}

	public void setEventosRecibidos(String eventosRecibidos) {
		this.eventosRecibidos = eventosRecibidos;
	}

	public boolean isFalloEnvioATienda() {
		return falloEnvioATienda;
	}

	public void setFalloEnvioATienda(boolean falloEnvioATienda) {
		this.falloEnvioATienda = falloEnvioATienda;
	}

	public int getEstadoPlataforma() {
		return estadoPlataforma;
	}

	public void setEstadoPlataforma(int estadoPlataforma) {
		this.estadoPlataforma = estadoPlataforma;
	}

	public String getEstadoPlataformaDescripcion() {
		return estadoPlataformaDescripcion;
	}

	public void setEstadoPlataformaDescripcion(String estadoPlataformaDescripcion) {
		this.estadoPlataformaDescripcion = estadoPlataformaDescripcion;
	}

	public boolean isEntregadoEnPlataforma() {
		return entregadoEnPlataforma;
	}

	public void setEntregadoEnPlataforma(boolean entregadoEnPlataforma) {
		this.entregadoEnPlataforma = entregadoEnPlataforma;
	}

	public boolean isCanceladoEnPlataforma() {
		return canceladoEnPlataforma;
	}

	public void setCanceladoEnPlataforma(boolean canceladoEnPlataforma) {
		this.canceladoEnPlataforma = canceladoEnPlataforma;
	}

	public String getFechaCierrePlataforma() {
		return fechaCierrePlataforma;
	}

	public void setFechaCierrePlataforma(String fechaCierrePlataforma) {
		this.fechaCierrePlataforma = fechaCierrePlataforma;
	}

	public boolean isConsultada() {
		return consultada;
	}

	public void setConsultada(boolean consultada) {
		this.consultada = consultada;
	}
}
