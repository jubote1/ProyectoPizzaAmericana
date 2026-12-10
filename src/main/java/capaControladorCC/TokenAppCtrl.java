package capaControladorCC;

import java.util.ArrayList;

import org.json.simple.JSONArray;
import org.json.simple.JSONObject;

import capaDAOCC.AppTokenDAO;
import capaDAOCC.UsuarioRolDAO;

/**
 * Lo que necesita la pantalla de tokens de las apps: quien puede verla, la lista y la
 * revocacion.
 *
 * POR QUE EXISTE LA PANTALLA
 * Hasta ahora, cuando un domiciliario se iba o perdia el telefono, no habia como sacarlo:
 * la app no tenia credencial que quitar. Con el token si la hay, pero solo sirve de algo
 * si alguien puede revocarlo sin pedirle a tecnologia que entre a la base.
 *
 * Escrito el 2026-12-09.
 */
public class TokenAppCtrl {

	private static final String ROL_SUPER = "Superadministrador";

	/**
	 * Solo el Superadministrador. Revocar un token saca a una persona de la app en
	 * mitad de un turno: no es una pantalla de consulta cualquiera.
	 *
	 * El rol se lee de la base en cada peticion, no de la sesion: el objeto Usuario se
	 * congela al ingresar y quitarle el rol a alguien no tendria efecto hasta que
	 * cerrara sesion.
	 */
	public static boolean puedeAdministrar(final int idUsuario) {
		if (idUsuario <= 0) {
			return (false);
		}
		final ArrayList<String> roles = UsuarioRolDAO.listarNombresRolPorUsuario(idUsuario);
		if (roles == null) {
			return (false);
		}
		for (int i = 0; i < roles.size(); i++) {
			if (ROL_SUPER.equalsIgnoreCase(roles.get(i))) {
				return (true);
			}
		}
		return (false);
	}

	/** La lista para la pantalla, con el resumen de arriba. */
	@SuppressWarnings("unchecked")
	public static String listar(final boolean soloVivos) {
		final JSONObject respuesta = new JSONObject();
		final JSONArray filas = new JSONArray();
		final ArrayList<JSONObject> tokens = AppTokenDAO.listar(soloVivos);
		for (int i = 0; i < tokens.size(); i++) {
			filas.add(tokens.get(i));
		}
		respuesta.put("resultado", "ok");
		respuesta.put("resumen", AppTokenDAO.resumen());
		respuesta.put("tokens", filas);
		return (respuesta.toJSONString());
	}

	/**
	 * Revoca un token. Surte efecto en menos de un minuto: la validacion guarda el
	 * resultado en memoria ese tiempo para no consultar la base en cada llamada.
	 */
	@SuppressWarnings("unchecked")
	public static String revocar(final int idToken, final String quien) {
		final JSONObject respuesta = new JSONObject();
		if (idToken <= 0) {
			respuesta.put("resultado", "error");
			respuesta.put("mensaje", "Token no valido.");
			return (respuesta.toJSONString());
		}
		final boolean hecho = AppTokenDAO.revocarToken(idToken, quien);
		if (hecho) {
			respuesta.put("resultado", "ok");
			respuesta.put("mensaje", "Token revocado. La aplicacion deja de responderle en menos de un minuto.");
		} else {
			respuesta.put("resultado", "error");
			respuesta.put("mensaje", "Ese token ya estaba revocado o no existe.");
		}
		return (respuesta.toJSONString());
	}
}
