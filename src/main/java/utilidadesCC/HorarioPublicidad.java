package utilidadesCC;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;

import org.apache.log4j.Logger;

import capaDAOCC.ParametrosDAO;
import conexionCC.ConexionBaseDatos;

/**
 * El horario en que la ley deja mandar publicidad.
 *
 * Ley 2300 de 2023, articulo 3 (aplicado a la publicidad por el articulo 5,
 * paragrafo 3), y lo repite la CRC en el ABC del RNE:
 *
 *     lunes a viernes   7:00 a.m. a 7:00 p.m.
 *     sabados           8:00 a.m. a 3:00 p.m.
 *     domingos y festivos, nunca
 *
 * Aplica a correo, WhatsApp, SMS y llamadas de caracter comercial o
 * publicitario. NO aplica a lo que el cliente pidio o a lo transaccional (el
 * link de pago, el codigo de un premio que gano, el aviso de su pedido): eso no
 * pasa por aqui.
 *
 * Los festivos salen de general.dia_festivo. Si un ano no esta cargado, un
 * festivo se veria como dia habil: por eso la migracion del RNE cargo 2027.
 *
 * Se puede apagar con PUBLICIDADHORARIOLEY = 0, solo para una emergencia.
 */
public final class HorarioPublicidad {

	private static final ZoneId COLOMBIA = ZoneId.of("America/Bogota");
	private static final String PARAMETRO = "PUBLICIDADHORARIOLEY";

	/** Para no ir a la base en cada correo: el festivo se averigua una vez por dia. */
	private static LocalDate diaConsultado = null;
	private static boolean diaEsFestivo = false;

	private HorarioPublicidad() {
	}

	/** Hora actual de Colombia, sin depender de la zona del servidor. */
	public static LocalDateTime ahora() {
		return (LocalDateTime.now(COLOMBIA));
	}

	/** Si en este momento se puede mandar publicidad. */
	public static boolean permitidoAhora() {
		return (motivoNoPermitido(ahora()).length() == 0);
	}

	/** "" si se puede, o la frase que explica por que no. Para el momento actual. */
	public static String motivoAhora() {
		return (motivoNoPermitido(ahora()));
	}

	/**
	 * "" si en ese momento se puede mandar publicidad; si no, la frase para
	 * mostrarle a quien envia.
	 */
	public static String motivoNoPermitido(final LocalDateTime cuando) {
		if (ParametrosDAO.retornarValorNumerico(PARAMETRO) == 0) {
			return ("");
		}
		final DayOfWeek dia = cuando.getDayOfWeek();
		final LocalTime hora = cuando.toLocalTime();
		if (dia == DayOfWeek.SUNDAY) {
			return ("Por la Ley 2300 de 2023 no se puede enviar publicidad los domingos. " + HORARIO);
		}
		if (esFestivo(cuando.toLocalDate())) {
			return ("Por la Ley 2300 de 2023 no se puede enviar publicidad en dia festivo. " + HORARIO);
		}
		if (dia == DayOfWeek.SATURDAY) {
			if (hora.isBefore(LocalTime.of(8, 0)) || !hora.isBefore(LocalTime.of(15, 0))) {
				return ("Por la Ley 2300 de 2023 los sabados la publicidad solo puede salir de 8:00 a.m. a 3:00 p.m. "
						+ HORARIO);
			}
			return ("");
		}
		if (hora.isBefore(LocalTime.of(7, 0)) || !hora.isBefore(LocalTime.of(19, 0))) {
			return ("Por la Ley 2300 de 2023 entre semana la publicidad solo puede salir de 7:00 a.m. a 7:00 p.m. "
					+ HORARIO);
		}
		return ("");
	}

	private static final String HORARIO = "(Horario permitido: lunes a viernes 7 a.m. a 7 p.m., sabados 8 a.m. a 3 p.m., "
			+ "nunca domingos ni festivos.)";

	/**
	 * Si la fecha esta en general.dia_festivo. Ante un error de base responde
	 * false y lo registra: el resto del horario (domingos y horas) sigue
	 * protegiendo, y no se frena toda la publicidad por una consulta caida.
	 */
	public static synchronized boolean esFestivo(final LocalDate fecha) {
		final LocalDate hoy = LocalDate.now(COLOMBIA);
		if (fecha.equals(hoy) && hoy.equals(diaConsultado)) {
			return (diaEsFestivo);
		}
		boolean festivo = false;
		final ConexionBaseDatos con = new ConexionBaseDatos();
		Connection cn = null;
		try {
			cn = con.obtenerConexionBDGeneral();
			final PreparedStatement ps = cn.prepareStatement(
					"SELECT 1 FROM dia_festivo WHERE fecha_festiva = ? LIMIT 1");
			ps.setDate(1, java.sql.Date.valueOf(fecha));
			final ResultSet rs = ps.executeQuery();
			festivo = rs.next();
			rs.close();
			ps.close();
		} catch (final Exception e) {
			Logger.getLogger("log_file").error("HorarioPublicidad: no se pudo consultar festivos, " + e.toString());
			return (false);
		} finally {
			try {
				if (cn != null) {
					cn.close();
				}
			} catch (final Exception e) {
				//nada que hacer
			}
		}
		if (fecha.equals(hoy)) {
			diaConsultado = hoy;
			diaEsFestivo = festivo;
		}
		return (festivo);
	}
}
