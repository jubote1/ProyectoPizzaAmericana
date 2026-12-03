package capaServicioCC.voz;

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
}
