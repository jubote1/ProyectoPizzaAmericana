package capaControladorCC;

/**
 * Las reglas que comparten la CREACION del pedido del CRM BOT
 * ({@code PedidoCtrl.insertarProductoBOTCRM}) y la CONFIRMACION que el cliente ve
 * antes ({@code ConfirmacionPedidoCRMBOTCtrl}).
 *
 * <p>Cada una tenia la suya y el cliente veia un total distinto al que se le
 * cobraba: en el pedido 2424360 (28-nov-2026) la confirmacion mostro los deditos
 * como "Incluido" y el pedido los cobro; en PROMO MEDIANA MAX y COMBO DELI GRANDE
 * la confirmacion no sumaba el pepperoni. Cualquier cambio a estas reglas se hace
 * aqui, para que las dos sigan calculando lo mismo.</p>
 */
final class ReglasPedidoBOT {

	private ReglasPedidoBOT() {
	}

	/**
	 * Combos promocionales cuyo acompañante es el propio del combo, homologado como
	 * "Producto Adicional X". En cualquier otro pedido el acompañante es el producto
	 * normal y se cobra.
	 */
	private static final String[] COMBOS_CON_ACOMPANANTE_PROPIO = { "COMBO PARA TODOS", "INSUPERABLE EXTRA GRANDE",
			"INSUPERABLE GRANDE", "INSUPERABLE MEDIANA", "COMBO FUTBOLERO" };

	/** El texto con el que se homologa el acompañante. */
	static String skuAcompanante(boolean esPromocion, String nombreDelCombo, String acompanamiento) {
		if (esPromocion) {
			for (String combo : COMBOS_CON_ACOMPANANTE_PROPIO) {
				if (combo.equals(nombreDelCombo)) {
					return "Producto Adicional " + acompanamiento;
				}
			}
		}
		return acompanamiento;
	}

	/** La abreviatura del tamano en las homologaciones de los modificadores CON. */
	private static final String[][] TAMANO_MODIFICADOR_CON = {
			{ "Pizzeta (4 porciones)", "PIZ" }, { "Mediana (6 porciones)", "MED" },
			{ "Grande (8 porciones)", "GRA" }, { "Extragrande (12 porciones)", "EXT" },
			{ "COMBO DELI GRANDE", "GRA" }, { "PROMO MEDIANA MAX", "MED" },
			{ "COMBO PARA TODOS", "EXT" }, { "Pizzeta promo poblado", "PIZ" } };

	/** El texto con el que se homologa el ingrediente CON, por ejemplo "CON Peperoni MED". */
	static String skuModificadorCon(String sabor, String nombreDelCombo) {
		String tamano = "";
		for (String[] par : TAMANO_MODIFICADOR_CON) {
			if (par[0].equals(nombreDelCombo)) {
				tamano = par[1];
				break;
			}
		}
		return "CON " + sabor + " " + tamano;
	}

	/**
	 * Textos que el BOT manda en el campo de adicion o de acompañante cuando el
	 * cliente no pidio nada.
	 *
	 * El flujo de Kommo no deja el campo vacio: manda un punto, un guion o un
	 * "ninguna". Ese texto no homologa contra ningun producto y terminaba
	 * entrando al pedido como un producto cero.
	 */
	private static final String[] CAMPO_VACIO = { "", ".", "..", "-", "--", "0", "n/a", "na", "no", "ninguna",
			"ninguno", "nada", "sin adicion", "sin adiciones", "no desea" };

	/**
	 * Responde si el texto que mando el BOT es algo que el cliente pidio de verdad.
	 *
	 * @param texto el texto crudo del lead
	 * @return false si viene vacio o si es uno de los rellenos del BOT
	 */
	static boolean esPedidoDeVerdad(String texto) {
		if (texto == null) {
			return false;
		}
		String limpia = texto.trim().toLowerCase();
		for (String vacio : CAMPO_VACIO) {
			if (limpia.equals(vacio)) {
				return false;
			}
		}
		return true;
	}
}
