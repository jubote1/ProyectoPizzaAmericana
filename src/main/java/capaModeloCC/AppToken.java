package capaModeloCC;

/**
 * Un token vivo de una de las apps moviles (domiciliarios u operaciones).
 *
 * Lo que viaja en el encabezado Authorization es el token en claro, que NO se guarda en
 * ninguna parte: en la base solo queda su resumen SHA-256. Si la base se filtra, los
 * tokens filtrados no sirven para entrar.
 *
 * Escrito el 2026-12-09 junto con el modelo de token de apps.
 */
public class AppToken {

	public static final String APP_DOMICILIARIOS = "DOMICILIARIOS";
	public static final String APP_OPERACIONES = "OPERACIONES";

	private int idToken;
	private String aplicacion = "";
	private int idEmpleado;
	private int idTienda;
	private String nombre = "";
	private boolean administrador;
	private java.sql.Timestamp vence;

	public int getIdToken() {
		return (this.idToken);
	}

	public void setIdToken(final int idToken) {
		this.idToken = idToken;
	}

	public String getAplicacion() {
		return (this.aplicacion);
	}

	public void setAplicacion(final String aplicacion) {
		this.aplicacion = aplicacion;
	}

	public int getIdEmpleado() {
		return (this.idEmpleado);
	}

	public void setIdEmpleado(final int idEmpleado) {
		this.idEmpleado = idEmpleado;
	}

	public int getIdTienda() {
		return (this.idTienda);
	}

	public void setIdTienda(final int idTienda) {
		this.idTienda = idTienda;
	}

	public String getNombre() {
		return (this.nombre);
	}

	public void setNombre(final String nombre) {
		this.nombre = nombre;
	}

	public boolean isAdministrador() {
		return (this.administrador);
	}

	public void setAdministrador(final boolean administrador) {
		this.administrador = administrador;
	}

	public java.sql.Timestamp getVence() {
		return (this.vence);
	}

	public void setVence(final java.sql.Timestamp vence) {
		this.vence = vence;
	}

	/** Para el log: quien es, sin datos personales de mas. */
	public String descripcion() {
		return (this.aplicacion + ":" + (this.idEmpleado > 0 ? ("emp" + this.idEmpleado) : "local")
				+ "@t" + this.idTienda);
	}
}
