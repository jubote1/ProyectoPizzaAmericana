package utilidadesCC;

import java.sql.Connection;
import java.sql.PreparedStatement;

import javax.servlet.http.HttpServletRequest;

import conexionCC.ConexionBaseDatos;

/**
 * Anota quien llamo a un servicio, para poder responder "¿quien lo usa?" sin pedirle el log del
 * servidor a nadie.
 *
 * POR QUE EXISTE
 *
 * `GetClienteIA` no lo llama ninguna pantalla del repositorio: se usa desde afuera y nadie sabe
 * quien. Mientras no se sepa, ponerle autenticacion es romperle el trabajo a alguien sin avisar.
 * Con esto, en unos dias la tabla `log_uso_servicio` lo dice.
 *
 * QUE GUARDA Y QUE NO
 *
 * Quien llama -IP, programa, pagina de origen- y COMO viene el parametro, nunca su valor. Para
 * eso esta `detalleTelefono`: escribe "telefono=10 digitos", no el telefono. Un registro de
 * diagnostico no tiene por que llevar datos de clientes.
 *
 * NUNCA TUMBA LA LLAMADA
 *
 * Si la tabla no existe, la base no responde o lo que sea, se traga el error y sigue. Esto es
 * una ayuda de diagnostico: que falle no puede costarle una llamada al cliente.
 */
public final class RegistroUsoServicio {

	private RegistroUsoServicio() {
	}

	/**
	 * Anota una llamada.
	 *
	 * @param servicio nombre corto del servicio, por ejemplo "GetClienteIA"
	 * @param request  la peticion, para sacar de ahi quien llama
	 * @param detalle  como venian los parametros, SIN su valor (ver detalleTelefono)
	 */
	public static void anotar(final String servicio, final HttpServletRequest request, final String detalle) {
		Connection con1 = null;
		try {
			final ConexionBaseDatos con = new ConexionBaseDatos();
			con1 = con.obtenerConexionBDPrincipal();
			if (con1 == null) {
				return;
			}
			final PreparedStatement ps = con1.prepareStatement("insert into log_uso_servicio"
					+ " (servicio, ip, user_agent, referer, metodo, detalle) values (?, ?, ?, ?, ?, ?)");
			try {
				ps.setString(1, recortar(servicio, 60));
				ps.setString(2, recortar(quienLlama(request), 45));
				ps.setString(3, recortar(cabecera(request, "User-Agent"), 255));
				ps.setString(4, recortar(cabecera(request, "Referer"), 255));
				ps.setString(5, recortar(request == null ? "" : request.getMethod(), 10));
				ps.setString(6, recortar(detalle, 120));
				ps.executeUpdate();
			} finally {
				ps.close();
			}
		} catch (final Exception e) {
			//A proposito: anotar no puede tumbar el servicio.
			System.out.println("RegistroUsoServicio: no se pudo anotar " + servicio + ". " + e);
		} finally {
			if (con1 != null) {
				try {
					con1.close();
				} catch (final Exception e) {
					//sin importancia
				}
			}
		}
	}

	/**
	 * Describe un telefono SIN escribirlo: cuantos digitos trae y si venia con basura. Es lo
	 * unico que hace falta para saber si quien llama lo manda bien.
	 */
	public static String detalleTelefono(final String telefono) {
		if (telefono == null) {
			return ("telefono=ausente");
		}
		final String limpio = telefono.trim();
		if (limpio.length() == 0) {
			return ("telefono=vacio");
		}
		int digitos = 0;
		for (int i = 0; i < limpio.length(); i++) {
			if (Character.isDigit(limpio.charAt(i))) {
				digitos++;
			}
		}
		final String forma = (digitos == limpio.length()) ? "solo digitos" : "con otros caracteres";
		return ("telefono=" + digitos + " digitos, " + forma);
	}

	/**
	 * La IP de quien llama. Si hay un proxy delante, `X-Forwarded-For` trae la verdadera y puede
	 * traer varias separadas por coma: la primera es el cliente.
	 */
	private static String quienLlama(final HttpServletRequest request) {
		if (request == null) {
			return ("");
		}
		final String reenviada = request.getHeader("X-Forwarded-For");
		if (reenviada != null && reenviada.trim().length() > 0) {
			final int coma = reenviada.indexOf(',');
			return ((coma < 0) ? reenviada.trim() : reenviada.substring(0, coma).trim());
		}
		final String remota = request.getRemoteAddr();
		return ((remota == null) ? "" : remota);
	}

	private static String cabecera(final HttpServletRequest request, final String nombre) {
		if (request == null) {
			return ("");
		}
		final String valor = request.getHeader(nombre);
		return ((valor == null) ? "" : valor);
	}

	private static String recortar(final String texto, final int maximo) {
		if (texto == null) {
			return ("");
		}
		final String limpio = texto.trim();
		return ((limpio.length() <= maximo) ? limpio : limpio.substring(0, maximo));
	}
}
