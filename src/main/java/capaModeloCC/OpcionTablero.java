package capaModeloCC;

/**
 * Una opcion de catalogo del tablero: una columna (tablero_estado) o una
 * persona a quien asignar (tablero_persona).
 *
 * Las dos son lo mismo visto desde la pantalla -un id, un nombre, un dato al
 * lado y un orden-, asi que comparten clase en vez de tener dos iguales. En
 * una columna 'detalle' dice si es final ('S' o 'N'); en una persona dice el
 * area ('Tecnologia', 'Mercadeo').
 */
public class OpcionTablero {

	private int id;
	private String nombre;
	private String detalle;
	private int orden;

	public int getId() {
		return (id);
	}

	public void setId(final int id) {
		this.id = id;
	}

	public String getNombre() {
		return (nombre);
	}

	public void setNombre(final String nombre) {
		this.nombre = nombre;
	}

	public String getDetalle() {
		return (detalle);
	}

	public void setDetalle(final String detalle) {
		this.detalle = detalle;
	}

	public int getOrden() {
		return (orden);
	}

	public void setOrden(final int orden) {
		this.orden = orden;
	}
}
