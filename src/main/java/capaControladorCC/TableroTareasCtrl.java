package capaControladorCC;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import org.json.simple.JSONArray;
import org.json.simple.JSONObject;

import capaDAOCC.TableroTareasDAO;
import capaModeloCC.OpcionTablero;
import capaModeloCC.TareaTablero;

/**
 * Tablero de tareas del equipo.
 *
 * Aqui viven las validaciones y el armado del JSON; el DAO solo habla con la
 * base y el servlet solo con el navegador.
 */
public class TableroTareasCtrl {

	private static final int LARGO_TITULO = 150;
	private static final int LARGO_SOLICITANTE = 80;
	private static final int LARGO_NOTA = 4000;

	/**
	 * Todo lo que la pantalla necesita para pintarse, en una sola respuesta:
	 * las columnas, la gente y las tarjetas. Son tres consultas chicas y el
	 * tablero se pinta completo o no se pinta; pedirlas por separado solo
	 * agregaria estados a medio cargar.
	 */
	@SuppressWarnings("unchecked")
	public static JSONObject tablero() throws SQLException {
		final JSONObject raiz = new JSONObject();
		raiz.put("estados", opciones(TableroTareasDAO.estados()));
		raiz.put("personas", opciones(TableroTareasDAO.personas()));

		final JSONArray tareas = new JSONArray();
		for (final TareaTablero t : TableroTareasDAO.tareas()) {
			tareas.add(aJSON(t));
		}
		raiz.put("tareas", tareas);
		return (raiz);
	}

	@SuppressWarnings("unchecked")
	private static JSONArray opciones(final List<OpcionTablero> lista) {
		final JSONArray arreglo = new JSONArray();
		for (final OpcionTablero o : lista) {
			final JSONObject j = new JSONObject();
			j.put("id", Integer.valueOf(o.getId()));
			j.put("nombre", o.getNombre());
			j.put("detalle", o.getDetalle());
			arreglo.add(j);
		}
		return (arreglo);
	}

	@SuppressWarnings("unchecked")
	private static JSONObject aJSON(final TareaTablero t) {
		final JSONObject j = new JSONObject();
		j.put("idtarea", Integer.valueOf(t.getIdTarea()));
		j.put("titulo", t.getTitulo());
		j.put("descripcion", t.getDescripcion());
		j.put("idestado", Integer.valueOf(t.getIdEstado()));
		j.put("estado", t.getEstado());
		j.put("idpersona", Integer.valueOf(t.getIdPersona()));
		j.put("persona", t.getPersona());
		j.put("area", t.getArea());
		j.put("solicitante", t.getSolicitante());
		j.put("compromiso", t.getFechaCompromiso());
		j.put("creado", t.getCreado());
		j.put("notas", Integer.valueOf(t.getNotas()));
		return (j);
	}

	/** Las anotaciones de una tarjeta, listas para la pantalla. */
	@SuppressWarnings("unchecked")
	public static JSONArray notas(final int idTarea) throws SQLException {
		final JSONArray arreglo = new JSONArray();
		for (final TareaTablero.Nota n : TableroTareasDAO.notas(idTarea)) {
			final JSONObject j = new JSONObject();
			j.put("idnota", Integer.valueOf(n.getIdNota()));
			j.put("texto", n.getTexto());
			j.put("autor", n.getAutor());
			j.put("creado", n.getCreado());
			arreglo.add(j);
		}
		return (arreglo);
	}

	/**
	 * Arma la tarjeta a partir de lo que mando la pantalla.
	 *
	 * Devuelve null y deja el motivo en 'razon' si algo no sirve. Se valida
	 * aqui y no en el navegador porque el servlet se puede llamar por fuera de
	 * la pantalla.
	 */
	public static TareaTablero desdeParametros(final String idTarea, final String titulo, final String descripcion,
			final String idEstado, final String idPersona, final String solicitante, final String compromiso,
			final StringBuilder razon) {
		final String limpio = titulo == null ? "" : titulo.trim();
		if (limpio.length() == 0) {
			razon.append("La tarea necesita un título.");
			return (null);
		}
		if (limpio.length() > LARGO_TITULO) {
			razon.append("El título no puede pasar de " + LARGO_TITULO + " caracteres.");
			return (null);
		}
		if (compromiso != null && compromiso.trim().length() > 0 && !esFechaISO(compromiso.trim())) {
			razon.append("La fecha de compromiso no es válida.");
			return (null);
		}

		final TareaTablero t = new TareaTablero();
		t.setIdTarea(entero(idTarea));
		t.setTitulo(limpio);
		t.setDescripcion(descripcion == null ? null : descripcion.trim());
		t.setIdEstado(entero(idEstado));
		t.setIdPersona(entero(idPersona));
		t.setSolicitante(recortar(solicitante, LARGO_SOLICITANTE));
		t.setFechaCompromiso(compromiso == null ? null : compromiso.trim());
		return (t);
	}

	/** El texto de una anotacion, o null con el motivo si no sirve. */
	public static String textoNota(final String texto, final StringBuilder razon) {
		final String limpio = texto == null ? "" : texto.trim();
		if (limpio.length() == 0) {
			razon.append("La anotación está vacía.");
			return (null);
		}
		if (limpio.length() > LARGO_NOTA) {
			razon.append("La anotación es demasiado larga.");
			return (null);
		}
		return (limpio);
	}

	/**
	 * La lista de ids que mando la pantalla como nuevo orden de la columna.
	 * Viaja separada por comas: "12,7,30". Lo que no sea un numero se ignora
	 * en vez de tumbar el movimiento entero.
	 */
	public static List<Integer> listaDeIds(final String texto) {
		final List<Integer> ids = new ArrayList<Integer>();
		if (texto == null || texto.trim().length() == 0) {
			return (ids);
		}
		for (final String parte : texto.split(",")) {
			final int id = entero(parte);
			if (id > 0) {
				ids.add(Integer.valueOf(id));
			}
		}
		return (ids);
	}

	public static int entero(final String texto) {
		try {
			return (Integer.parseInt(texto.trim()));
		} catch (final Exception e) {
			return (0);
		}
	}

	private static String recortar(final String texto, final int largo) {
		if (texto == null) {
			return (null);
		}
		final String limpio = texto.trim();
		if (limpio.length() == 0) {
			return (null);
		}
		return (limpio.length() > largo ? limpio.substring(0, largo) : limpio);
	}

	/** aaaa-MM-dd y que la fecha exista de verdad (no 2026-02-31). */
	private static boolean esFechaISO(final String texto) {
		try {
			java.time.LocalDate.parse(texto);
			return (true);
		} catch (final Exception e) {
			return (false);
		}
	}
}
