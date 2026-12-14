package capaControladorCC;

import java.sql.SQLException;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.json.simple.JSONArray;
import org.json.simple.JSONObject;

import capaDAOCC.RegistroHorasDAO;
import capaDAOCC.UsuarioRolDAO;
import capaModeloCC.RegistroHoras;

/** Reglas del registro, la aprobacion y el informe de horas de medio tiempo. */
public class RegistroHorasCtrl {

	public static final String ROL_REGISTRA = "Registro de Horas Medio Tiempo";
	public static final String ROL_APRUEBA = "Aprobador de Horas Medio Tiempo";
	private static final String ROL_SUPER = "Superadministrador";

	public static final ZoneId ZONA = ZoneId.of("America/Bogota");
	/** Hasta cuantos dias atras se puede registrar un dia olvidado. */
	static final int DIAS_ATRAS = 7;
	static final int MAXIMO_MINUTOS = 14 * 60;
	/** Un turno que pasa de la medianoche solo puede terminar hasta esta hora. */
	static final LocalTime FIN_DE_MADRUGADA = LocalTime.of(3, 0);
	static final int GRACIA_MINUTOS = 15;

	private static final Locale COLOMBIA = new Locale("es", "CO");

	public static boolean puedeRegistrar(int idUsuario) {
		return tieneRol(idUsuario, ROL_REGISTRA);
	}

	public static boolean puedeAprobar(int idUsuario) {
		return tieneRol(idUsuario, ROL_APRUEBA) || tieneRol(idUsuario, ROL_SUPER);
	}

	private static boolean tieneRol(int idUsuario, String rol) {
		if (idUsuario <= 0) {
			return false;
		}
		for (String nombre : UsuarioRolDAO.listarNombresRolPorUsuario(idUsuario)) {
			if (rol.equalsIgnoreCase(nombre)) {
				return true;
			}
		}
		return false;
	}

	/** Minutos del turno; negativo si las horas no tienen sentido. */
	public static int minutosDelTurno(LocalTime ingreso, LocalTime salida) {
		int minutos = (int) Duration.between(ingreso, salida).toMinutes();
		if (minutos < 0 && !salida.isAfter(FIN_DE_MADRUGADA)) {
			minutos += 24 * 60;
		}
		return minutos > 0 && minutos <= MAXIMO_MINUTOS ? minutos : -1;
	}

	/**
	 * @param previos los turnos que la persona ya tiene alrededor de esa fecha.
	 * @return null si se puede guardar; si no, la razon.
	 */
	public static String problema(LocalDate fecha, LocalTime ingreso, LocalTime salida, LocalDateTime ahora,
			List<RegistroHoras> previos) {
		if (fecha.isAfter(ahora.toLocalDate())) {
			return "No se puede registrar un día que todavía no ha llegado.";
		}
		if (fecha.isBefore(ahora.toLocalDate().minusDays(DIAS_ATRAS))) {
			return "Solo se pueden registrar días de la última semana (hasta " + DIAS_ATRAS + " días atrás).";
		}
		int minutos = minutosDelTurno(ingreso, salida);
		if (minutos < 0) {
			return "Revise las horas: la salida debe ser posterior al ingreso y el turno no puede pasar de 14 horas.";
		}
		LocalDateTime inicio = fecha.atTime(ingreso);
		LocalDateTime fin = inicio.plusMinutes(minutos);
		if (fin.isAfter(ahora.plusMinutes(GRACIA_MINUTOS))) {
			return "Registre el turno cuando lo haya terminado.";
		}
		for (RegistroHoras otro : previos) {
			if ("RECHAZADO".equals(otro.getEstado())) {
				continue;
			}
			LocalDateTime otroInicio = otro.getFecha().atTime(LocalTime.parse(otro.getIngreso()));
			if (inicio.isBefore(otroInicio.plusMinutes(otro.getMinutos())) && otroInicio.isBefore(fin)) {
				return "Ese horario se cruza con otro turno que ya registró.";
			}
		}
		return null;
	}

	/** @return null si quedo guardado; si no, la razon. */
	public String registrar(int idUsuario, String fechaTexto, String ingresoTexto, String salidaTexto,
			String observacion) throws SQLException {
		LocalDate fecha;
		LocalTime ingreso;
		LocalTime salida;
		try {
			fecha = LocalDate.parse(fechaTexto);
			ingreso = LocalTime.parse(ingresoTexto);
			salida = LocalTime.parse(salidaTexto);
		} catch (Exception e) {
			return "Escriba la fecha, la hora de ingreso y la hora de salida.";
		}
		String razon = problema(fecha, ingreso, salida, LocalDateTime.now(ZONA),
				RegistroHorasDAO.delUsuario(idUsuario, fecha.minusDays(1)));
		if (razon != null) {
			return razon;
		}
		RegistroHoras nuevo = new RegistroHoras();
		nuevo.setIdUsuario(idUsuario);
		nuevo.setFecha(fecha);
		nuevo.setIngreso(ingreso.toString());
		nuevo.setSalida(salida.toString());
		nuevo.setMinutos(minutosDelTurno(ingreso, salida));
		nuevo.setObservacion(recortar(observacion));
		return RegistroHorasDAO.insertar(nuevo) ? null : "No se pudo guardar. Intente de nuevo.";
	}

	public static String recortar(String texto) {
		if (texto == null || texto.trim().isEmpty()) {
			return null;
		}
		String limpio = texto.trim();
		return limpio.length() > 200 ? limpio.substring(0, 200) : limpio;
	}

	@SuppressWarnings("unchecked")
	public static JSONArray aJSON(List<RegistroHoras> registros) {
		JSONArray lista = new JSONArray();
		for (RegistroHoras r : registros) {
			JSONObject o = new JSONObject();
			o.put("idregistro", r.getIdRegistro());
			o.put("persona", r.getPersona());
			o.put("fecha", r.getFecha().toString());
			o.put("ingreso", r.getIngreso());
			o.put("salida", r.getSalida());
			o.put("minutos", r.getMinutos());
			o.put("observacion", r.getObservacion());
			o.put("estado", r.getEstado());
			o.put("revisa", r.getRevisa());
			o.put("motivo", r.getMotivoRechazo());
			lista.add(o);
		}
		return lista;
	}

	/** El lunes de la semana anterior a la de esa fecha. */
	public static LocalDate semanaAnterior(LocalDate hoy) {
		return hoy.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).minusWeeks(1);
	}

	/** 330 -> "5 h 30 min (5,50)". */
	public static String horas(int minutos) {
		return (minutos / 60) + " h " + (minutos % 60) + " min ("
				+ String.format(COLOMBIA, "%.2f", minutos / 60.0) + ")";
	}

	static String escapar(String texto) {
		if (texto == null) {
			return "";
		}
		return texto.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
	}

	/** El correo de los lunes: totales por persona y el detalle de cada turno. */
	public static String informe(LocalDate inicio, List<String> personas, List<RegistroHoras> registros) {
		DateTimeFormatter dia = DateTimeFormatter.ofPattern("EEEE d 'de' MMMM", COLOMBIA);
		Map<String, int[]> totales = new LinkedHashMap<String, int[]>();
		for (String persona : personas) {
			totales.put(persona, new int[3]);
		}
		for (RegistroHoras r : registros) {
			int columna = "APROBADO".equals(r.getEstado()) ? 0 : "PENDIENTE".equals(r.getEstado()) ? 1 : 2;
			totales.computeIfAbsent(r.getPersona(), k -> new int[3])[columna] += r.getMinutos();
		}
		String celda = "<td style=\"border:1px solid #ccc;padding:5px 9px\">";
		String tabla = "<table style=\"border-collapse:collapse;font-family:Arial,sans-serif;font-size:13px\">";
		StringBuilder html = new StringBuilder();
		html.append("<div style=\"font-family:Arial,sans-serif\"><h3>Horas de medio tiempo: ").append(inicio.format(dia))
				.append(" a ").append(inicio.plusDays(6).format(dia)).append("</h3>");
		html.append(tabla).append("<tr style=\"background:#FDC806\">");
		for (String titulo : new String[] { "Persona", "Aprobadas", "Sin aprobar", "Rechazadas" }) {
			html.append(celda).append("<b>").append(titulo).append("</b></td>");
		}
		html.append("</tr>");
		for (Map.Entry<String, int[]> e : totales.entrySet()) {
			html.append("<tr>").append(celda).append(escapar(e.getKey())).append("</td>");
			for (int minutos : e.getValue()) {
				html.append(celda).append(horas(minutos)).append("</td>");
			}
			html.append("</tr>");
		}
		html.append("</table>");
		if (registros.isEmpty()) {
			return html.append("<p>No se registraron turnos en la semana.</p></div>").toString();
		}
		html.append("<h4>Detalle</h4>").append(tabla).append("<tr style=\"background:#eee\">");
		for (String titulo : new String[] { "Persona", "Día", "Ingreso", "Salida", "Tiempo", "Estado", "Revisó",
				"Nota" }) {
			html.append(celda).append("<b>").append(titulo).append("</b></td>");
		}
		html.append("</tr>");
		for (RegistroHoras r : registros) {
			List<String> notas = new ArrayList<String>();
			if (r.getObservacion() != null) {
				notas.add(r.getObservacion());
			}
			if ("RECHAZADO".equals(r.getEstado()) && r.getMotivoRechazo() != null) {
				notas.add("Rechazo: " + r.getMotivoRechazo());
			}
			String[] datos = { r.getPersona(), r.getFecha().format(dia), r.getIngreso(), r.getSalida(),
					horas(r.getMinutos()), "PENDIENTE".equals(r.getEstado()) ? "SIN APROBAR" : r.getEstado(),
					r.getRevisa(), String.join(". ", notas) };
			html.append("<tr>");
			for (String dato : datos) {
				html.append(celda).append(escapar(dato)).append("</td>");
			}
			html.append("</tr>");
		}
		return html.append("</table><p style=\"color:#777\">Las horas del detalle están en reloj de 24 horas.</p></div>")
				.toString();
	}
}
