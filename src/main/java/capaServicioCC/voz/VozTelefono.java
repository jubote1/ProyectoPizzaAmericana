package capaServicioCC.voz;

import java.io.BufferedReader;
import javax.servlet.http.HttpServletRequest;

import org.json.simple.JSONObject;
import org.json.simple.parser.JSONParser;

/**
 * El telefono, como lo entiende la familia /api/voz/v1.
 *
 * Existe para que la regla viva en un solo lugar. Cada servicio de voz recibe el numero del que
 * llama y todos lo tienen que entender igual; si cada uno trae su copia, el dia que la central
 * cambie el prefijo se arregla uno y se olvidan los otros.
 */
public final class VozTelefono {

	/** En Colombia el numero del cliente son 10 digitos, y asi esta guardado en la base. */
	public static final int DIGITOS = 10;

	private VozTelefono() {
	}

	/**
	 * La central entrega el numero como `0099` + `57` + 10 digitos (ver 02 REVISION TELEFONIA).
	 * Se descarta todo lo que no sea digito y se conservan los ultimos 10.
	 */
	public static String normalizar(final String crudo) {
		if (crudo == null) {
			return ("");
		}
		final StringBuilder digitos = new StringBuilder();
		for (int i = 0; i < crudo.length(); i++) {
			final char c = crudo.charAt(i);
			if (Character.isDigit(c)) {
				digitos.append(c);
			}
		}
		final String soloDigitos = digitos.toString();
		if (soloDigitos.length() <= DIGITOS) {
			return (soloDigitos);
		}
		return (soloDigitos.substring(soloDigitos.length() - DIGITOS));
	}

	public static boolean esValido(final String telefonoNormalizado) {
		return (telefonoNormalizado != null && telefonoNormalizado.length() == DIGITOS);
	}

	/**
	 * Extrae el telefono tanto de query/form (?telefono=...) como de un body JSON de Retell AI
	 * ({"args":{"telefono":"..."}}, {"telefono":"..."} o {"call":{"from_number":"..."}}).
	 */
	public static String extraerTelefono(final HttpServletRequest request) {
		final String param = request.getParameter("telefono");
		if (param != null && !param.trim().isEmpty()) {
			return param.trim();
		}
		final String method = request.getMethod();
		if (!"POST".equalsIgnoreCase(method)) {
			return "";
		}
		try {
			final StringBuilder sb = new StringBuilder();
			final BufferedReader reader = request.getReader();
			String line;
			while ((line = reader.readLine()) != null) {
				sb.append(line);
			}
			final String body = sb.toString().trim();
			if (body.isEmpty() || !body.startsWith("{")) {
				return "";
			}
			final Object parsed = new JSONParser().parse(body);
			if (!(parsed instanceof JSONObject)) {
				return "";
			}
			final JSONObject root = (JSONObject) parsed;
			if (root.get("args") instanceof JSONObject) {
				final JSONObject args = (JSONObject) root.get("args");
				if (args.get("telefono") != null) {
					return String.valueOf(args.get("telefono")).trim();
				}
			}
			if (root.get("telefono") != null) {
				return String.valueOf(root.get("telefono")).trim();
			}
			if (root.get("call") instanceof JSONObject) {
				final JSONObject call = (JSONObject) root.get("call");
				if (call.get("from_number") != null) {
					return String.valueOf(call.get("from_number")).trim();
				}
			}
		} catch (final Exception ignored) {
		}
		return "";
	}
}
