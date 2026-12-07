package utilidadesCC;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

import org.json.simple.JSONArray;
import org.json.simple.JSONObject;
import org.json.simple.parser.JSONParser;

/**
 * Verifica la firma de un evento (webhook) de Wompi.
 *
 * POR QUE EXISTE
 *
 * El servicio ObtenerRespuestaWompi esta abierto a internet y marca un pedido como PAGADO
 * con solo recibir un JSON que diga APPROVED y un payment_link_id. Nada prueba que ese JSON
 * lo mando Wompi: cualquiera que conozca (o adivine) un id de link puede declarar pagado un
 * pedido sin haber pagado.
 *
 * Wompi firma cada evento. Segun su documentacion, el cuerpo trae:
 *
 *   "signature": { "properties": ["transaction.id","transaction.status","transaction.amount_in_cents"],
 *                  "checksum": "..." },
 *   "timestamp": 1530291411
 *
 * y el checksum es SHA-256 de: los valores de esas propiedades (rutas dentro de "data"), en el
 * orden dado, seguidos del timestamp y del SECRETO DE EVENTOS de la cuenta (el que aparece en el
 * tablero de Wompi, en "Secretos para integracion tecnica"; NO es la llave privada).
 *
 * LO QUE NO HACE
 *
 * - No decide nada: solo devuelve un veredicto. Quien llama decide si bloquea.
 * - No imprime ni guarda el secreto ni el checksum.
 * - Nunca lanza: cualquier fallo es un veredicto (ILEGIBLE).
 *
 * Estado de esta descripcion: escrita junto con la clase el 2026-12-07.
 */
public final class FirmaEventoWompi {

	/** El checksum calculado coincide con el que mando Wompi. */
	public static final String FIRMA_OK = "FIRMA_OK";
	/** Hay firma pero no coincide: el evento NO viene de Wompi (o el secreto configurado es otro). */
	public static final String FIRMA_INVALIDA = "FIRMA_INVALIDA";
	/** El evento no trae firma. */
	public static final String SIN_FIRMA = "SIN_FIRMA";
	/** No hay secreto de eventos configurado: no se puede verificar. */
	public static final String SIN_SECRETO = "SIN_SECRETO";
	/** El cuerpo no se pudo interpretar. */
	public static final String ILEGIBLE = "ILEGIBLE";

	private FirmaEventoWompi() {
	}

	public static String verificar(final String cuerpo, final String secreto) {
		try {
			if (secreto == null || secreto.trim().length() == 0) {
				return SIN_SECRETO;
			}
			if (cuerpo == null || cuerpo.trim().length() == 0) {
				return ILEGIBLE;
			}
			final JSONObject evento = (JSONObject) new JSONParser().parse(cuerpo);
			final Object firmaObj = evento.get("signature");
			if (!(firmaObj instanceof JSONObject)) {
				return SIN_FIRMA;
			}
			final JSONObject firma = (JSONObject) firmaObj;
			final Object checksumObj = firma.get("checksum");
			final Object propsObj = firma.get("properties");
			final Object timestamp = evento.get("timestamp");
			if (!(checksumObj instanceof String) || !(propsObj instanceof JSONArray) || timestamp == null) {
				return SIN_FIRMA;
			}
			final Object data = evento.get("data");
			if (!(data instanceof JSONObject)) {
				return ILEGIBLE;
			}

			final StringBuilder concatenado = new StringBuilder();
			final JSONArray props = (JSONArray) propsObj;
			for (int i = 0; i < props.size(); i++) {
				final Object valor = valorDePropiedad((JSONObject) data, String.valueOf(props.get(i)));
				if (valor == null) {
					return ILEGIBLE;
				}
				concatenado.append(valor.toString());
			}
			concatenado.append(timestamp.toString());
			concatenado.append(secreto.trim());

			final String calculado = sha256Hex(concatenado.toString());
			final String recibido = ((String) checksumObj).trim().toLowerCase();
			//Comparacion en tiempo constante: el checksum es un secreto derivado.
			final boolean igual = MessageDigest.isEqual(calculado.getBytes(StandardCharsets.UTF_8),
					recibido.getBytes(StandardCharsets.UTF_8));
			return igual ? FIRMA_OK : FIRMA_INVALIDA;
		} catch (final Throwable t) {
			return ILEGIBLE;
		}
	}

	/** True si el evento dice venir del ambiente de pruebas (campo "environment" = "test"). */
	public static boolean esPruebas(final String cuerpo) {
		try {
			final Object env = ((JSONObject) new JSONParser().parse(cuerpo)).get("environment");
			return env != null && "test".equalsIgnoreCase(env.toString().trim());
		} catch (final Throwable t) {
			return false;
		}
	}

	/** Sigue una ruta como "transaction.amount_in_cents" dentro de data. */
	private static Object valorDePropiedad(final JSONObject data, final String ruta) {
		Object actual = data;
		final String[] partes = ruta.split("\\.");
		for (int i = 0; i < partes.length; i++) {
			if (!(actual instanceof JSONObject)) {
				return null;
			}
			actual = ((JSONObject) actual).get(partes[i]);
		}
		return actual;
	}

	static String sha256Hex(final String texto) throws Exception {
		final byte[] hash = MessageDigest.getInstance("SHA-256").digest(texto.getBytes(StandardCharsets.UTF_8));
		final StringBuilder sb = new StringBuilder();
		for (int i = 0; i < hash.length; i++) {
			sb.append(String.format("%02x", hash[i] & 0xff));
		}
		return sb.toString();
	}
}
