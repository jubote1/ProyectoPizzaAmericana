package utilidadesCC;

import java.util.regex.Pattern;

/**
 * Validaciones para los valores que todavia se pegan a un SQL armado con texto.
 *
 * Lo correcto es PreparedStatement con parametros (?). Pero hay reportes que arman la consulta en
 * varias ramas (por tienda, por fecha, consolidado...) y pasarlos todos a parametros es mucho
 * cambio para poco: lo unico que reciben de afuera son fechas. Para esos casos, en vez de reescribir
 * la consulta, se valida el valor: una fecha solo puede traer digitos, guiones, barras, dos puntos,
 * punto, espacio y la T de ISO. Con eso no puede entrar una comilla ni ninguna palabra de SQL.
 *
 * Si el valor no cumple, se lanza IllegalArgumentException: el DAO la atrapa en su catch como
 * cualquier otro error y devuelve vacio, que es lo mismo que pasaba antes con una fecha mala.
 *
 * Creado el 2026-12-07 (lote de SQL concatenado en servicios sin sesion).
 */
public final class SqlSeguro {

	private static final Pattern FECHA = Pattern.compile("[0-9:/ .T-]{0,30}");

	private SqlSeguro() {
	}

	/**
	 * Devuelve la misma fecha si es segura para pegar entre comillas en un SQL.
	 * null se devuelve como "null", igual que lo hacia la concatenacion.
	 */
	public static String fecha(String valor) {
		if (valor == null) {
			return "null";
		}
		if (!FECHA.matcher(valor).matches()) {
			System.out.println("SQLSEGURO|fecha rechazada|largo=" + valor.length());
			throw new IllegalArgumentException("Fecha con caracteres no permitidos");
		}
		return valor;
	}
}
