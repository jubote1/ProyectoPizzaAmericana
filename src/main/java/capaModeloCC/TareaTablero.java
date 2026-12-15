package capaModeloCC;

import java.util.ArrayList;
import java.util.List;

/**
 * Una tarjeta del tablero de tareas del equipo.
 *
 * Las fechas viajan como texto y no como Date a proposito: la pantalla las
 * pinta tal cual y el unico formato que se cruza con la base es ISO, asi que
 * convertirlas de ida y vuelta solo agrega una zona horaria donde meter la
 * pata. 'fechaCompromiso' es aaaa-MM-dd y 'creado' es aaaa-MM-dd HH:mm.
 */
public class TareaTablero {

	/**
	 * Una anotacion. Solo se agrega: no se edita ni se borra, porque es lo que
	 * alguien dijo en un momento y corregirla despues borraria el rastro.
	 */
	public static class Nota {
		private int idNota;
		private String texto;
		private String autor;
		private String creado;

		public int getIdNota() {
			return (idNota);
		}

		public void setIdNota(final int idNota) {
			this.idNota = idNota;
		}

		public String getTexto() {
			return (texto);
		}

		public void setTexto(final String texto) {
			this.texto = texto;
		}

		public String getAutor() {
			return (autor);
		}

		public void setAutor(final String autor) {
			this.autor = autor;
		}

		public String getCreado() {
			return (creado);
		}

		public void setCreado(final String creado) {
			this.creado = creado;
		}
	}

	private int idTarea;
	private String titulo;
	private String descripcion;
	private int idEstado;
	private String estado;
	private int idPersona;
	private String persona;
	private String area;
	private String solicitante;
	private String fechaCompromiso;
	private int orden;
	private String creado;
	private int notas;
	private List<Nota> anotaciones = new ArrayList<Nota>();

	public int getIdTarea() {
		return (idTarea);
	}

	public void setIdTarea(final int idTarea) {
		this.idTarea = idTarea;
	}

	public String getTitulo() {
		return (titulo);
	}

	public void setTitulo(final String titulo) {
		this.titulo = titulo;
	}

	public String getDescripcion() {
		return (descripcion);
	}

	public void setDescripcion(final String descripcion) {
		this.descripcion = descripcion;
	}

	public int getIdEstado() {
		return (idEstado);
	}

	public void setIdEstado(final int idEstado) {
		this.idEstado = idEstado;
	}

	public String getEstado() {
		return (estado);
	}

	public void setEstado(final String estado) {
		this.estado = estado;
	}

	public int getIdPersona() {
		return (idPersona);
	}

	public void setIdPersona(final int idPersona) {
		this.idPersona = idPersona;
	}

	public String getPersona() {
		return (persona);
	}

	public void setPersona(final String persona) {
		this.persona = persona;
	}

	public String getArea() {
		return (area);
	}

	public void setArea(final String area) {
		this.area = area;
	}

	public String getSolicitante() {
		return (solicitante);
	}

	public void setSolicitante(final String solicitante) {
		this.solicitante = solicitante;
	}

	public String getFechaCompromiso() {
		return (fechaCompromiso);
	}

	public void setFechaCompromiso(final String fechaCompromiso) {
		this.fechaCompromiso = fechaCompromiso;
	}

	public int getOrden() {
		return (orden);
	}

	public void setOrden(final int orden) {
		this.orden = orden;
	}

	public String getCreado() {
		return (creado);
	}

	public void setCreado(final String creado) {
		this.creado = creado;
	}

	public int getNotas() {
		return (notas);
	}

	public void setNotas(final int notas) {
		this.notas = notas;
	}

	public List<Nota> getAnotaciones() {
		return (anotaciones);
	}

	public void setAnotaciones(final List<Nota> anotaciones) {
		this.anotaciones = anotaciones;
	}
}
