package capaModeloCC;

/**
 * Lo que la plataforma (DiDi o Rappi) dice de un pedido cuando se le pregunta directamente.
 *
 * Para que sirve: la tienda a veces tiene que avanzar un pedido de plataforma a mano, porque
 * la plataforma nunca mando el evento de entrega. Hasta ahora quedaba la duda de que paso de
 * verdad. Preguntandole a la plataforma se sabe: si el pedido alla figura entregado, el avance
 * manual solo corrigio un aviso que no llego; si figura cancelado, la tienda cerro como
 * entregado algo que la plataforma no reconoce, y eso hay que conciliarlo.
 *
 * Los codigos crudos se guardan tal cual (estado) ademas de la lectura en palabras, porque la
 * tabla de DiDi no esta completa: en produccion aparecen 941 y 945, que no figuran en su
 * documentacion. Guardar el numero deja reclamarselos con el dato en la mano.
 */
public class EstadoOrdenPlataforma {

	/** No se pudo preguntar (sin token, sin red, la plataforma respondio error). */
	public static final int SIN_RESPUESTA = -1;

	private String idOrdenComercio;
	private int estado = SIN_RESPUESTA;
	private String descripcion = "No se pudo consultar";
	private long completeTime;
	private boolean consultaOk;
	private String error = "";

	public EstadoOrdenPlataforma() {
	}

	public EstadoOrdenPlataforma(String idOrdenComercio) {
		this.idOrdenComercio = idOrdenComercio;
	}

	/** True solo cuando la plataforma dice que el pedido se completo. */
	public boolean isEntregadoEnPlataforma() {
		return consultaOk && estado == 600;
	}

	/**
	 * True cuando la plataforma lo da por cancelado. Se decide por el rango 9xx y no por una
	 * lista fija: DiDi documenta 901/902, 921/922/923, 961 y 971/981, pero en produccion
	 * tambien manda 941 y 945. Una lista fija dejaria esos dos como "desconocido" y se
	 * perderia justo el caso que importa.
	 */
	public boolean isCanceladoEnPlataforma() {
		return consultaOk && estado >= 900 && estado <= 999;
	}

	/** True cuando el pedido sigue abierto en la plataforma: nadie lo cerro, ni bien ni mal. */
	public boolean isAbiertoEnPlataforma() {
		return consultaOk && estado >= 100 && estado < 900 && estado != 600;
	}

	public String getIdOrdenComercio() {
		return idOrdenComercio;
	}

	public void setIdOrdenComercio(String idOrdenComercio) {
		this.idOrdenComercio = idOrdenComercio;
	}

	public int getEstado() {
		return estado;
	}

	public void setEstado(int estado) {
		this.estado = estado;
	}

	public String getDescripcion() {
		return descripcion;
	}

	public void setDescripcion(String descripcion) {
		this.descripcion = descripcion;
	}

	public long getCompleteTime() {
		return completeTime;
	}

	public void setCompleteTime(long completeTime) {
		this.completeTime = completeTime;
	}

	public boolean isConsultaOk() {
		return consultaOk;
	}

	public void setConsultaOk(boolean consultaOk) {
		this.consultaOk = consultaOk;
	}

	public String getError() {
		return error;
	}

	public void setError(String error) {
		this.error = error;
	}

	/**
	 * Cuando la plataforma dio el pedido por cerrado, ya en texto legible.
	 *
	 * Existe ademas de completeTime porque las dos plataformas lo entregan distinto: DiDi
	 * manda un numero (unix) y Rappi manda la fecha ya escrita ("2026-11-28T23:09:05"). En
	 * vez de obligar a Rappi a convertir a unix y volver a formatear, cada una llena el campo
	 * que le sirve y el informe muestra el que tenga.
	 */
	private String fechaCierreTexto = "";

	public String getFechaCierreTexto() {
		return fechaCierreTexto;
	}

	public void setFechaCierreTexto(String fechaCierreTexto) {
		this.fechaCierreTexto = fechaCierreTexto;
	}
}
