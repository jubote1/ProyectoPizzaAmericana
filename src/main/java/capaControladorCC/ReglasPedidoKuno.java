package capaControladorCC;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Locale;

import org.json.simple.JSONObject;

/**
 * Qué hacer con cada llamada de la tienda virtual (GloriaFood) a
 * InsertarPedidoTiendaVirtualKuno, y el aviso de las que no crean pedido.
 *
 * Por qué existe: antes solo se ignoraba el "pending" no programado y CUALQUIER
 * otro estado creaba el pedido, incluidos "timed_out" (venció sin atenderse) y
 * "rejected". El 1-dic-2026 GloriaFood dejó de enviar dos horas, soltó de golpe
 * 39 pedidos "timed_out" -con las copias repetidas de clientes que volvieron a
 * pedir- y el central los creó todos; ocho llegaron a las tiendas. Con uno o
 * tres casos ya había pasado en 2024 y 2025 sin que se notara.
 *
 * La regla es una lista blanca: solo crea lo que la plataforma da por bueno. Un
 * estado que hoy no existe cae en "avisar", no en "crear".
 *
 * Es solo lógica: no consulta ni escribe nada.
 */
public final class ReglasPedidoKuno {

	/** Qué hacer con la llamada. */
	public enum Accion {
		/** Nada: el pedido inmediato todavía no se ha aceptado. */
		IGNORAR,
		/** Seguir el flujo normal: crear el pedido, o dar por aceptado el programado. */
		PROCESAR,
		/** No crear nada y avisar, para que alguien atienda al cliente. */
		AVISAR_SIN_CREAR
	}

	private ReglasPedidoKuno() {
	}

	public static Accion decidir(final String estado, final boolean programado) {
		if ("accepted".equals(estado)) {
			return Accion.PROCESAR;
		}
		if ("pending".equals(estado)) {
			// El programado se crea desde que llega, para que se vea con anticipación.
			return programado ? Accion.PROCESAR : Accion.IGNORAR;
		}
		return Accion.AVISAR_SIN_CREAR;
	}

	/** Completa la frase "un pedido que ...", dejando el nombre que manda la plataforma. */
	public static String describirEstado(final String estado) {
		if ("timed_out".equals(estado)) {
			return "venció sin atenderse (timed_out)";
		}
		if ("rejected".equals(estado)) {
			return "fue rechazado (rejected)";
		}
		if ("canceled".equals(estado) || "cancelled".equals(estado)) {
			return "fue cancelado (" + estado + ")";
		}
		return "llegó con un estado no reconocido (" + estado + ")";
	}

	/** Sin tildes: el asunto de estos correos no se codifica en UTF-8. */
	public static String asuntoAviso(final String estado, final long idOrdenComercio) {
		return "Tienda virtual: pedido NO creado (" + estado + ") orden " + idOrdenComercio;
	}

	/**
	 * El cuerpo del aviso, en HTML.
	 *
	 * @param orden             la orden tal como llegó de la plataforma
	 * @param idPedidoExistente pedido del central que ya tenía esa orden, o 0
	 * @param existenteEnTienda si ese pedido ya está en la tienda
	 */
	public static String cuerpoAviso(final JSONObject orden, final int idPedidoExistente,
			final boolean existenteEnTienda) {
		final String estado = texto(orden, "status");
		final boolean programado = Boolean.TRUE.equals(orden.get("for_later"));
		final String pago = texto(orden, "payment");

		final StringBuilder sb = new StringBuilder();
		sb.append("<p><b>La tienda virtual envió un pedido que ").append(h(describirEstado(estado)))
				.append(". No se creó en el sistema.</b><br>Contactar al cliente si hace falta tomarle el pedido.</p>");

		if (idPedidoExistente > 0) {
			sb.append("<p style=\"color:#b00020;\"><b>OJO: esa orden ya tenía el pedido ").append(idPedidoExistente)
					.append(existenteEnTienda ? ", que YA está en la tienda." : ", que todavía no está en la tienda.")
					.append(" No se anuló: revisar si hay que anularlo.</b></p>");
		} else if (programado) {
			sb.append("<p>Era un pedido programado: revisar que no haya quedado uno creado.</p>");
		}

		sb.append("<table cellpadding=\"4\" style=\"border-collapse:collapse;\">");
		fila(sb, "Orden tienda virtual", texto(orden, "id"));
		fila(sb, "Tienda", texto(orden, "restaurant_name"));
		fila(sb, "Cliente", (texto(orden, "client_first_name") + " " + texto(orden, "client_last_name")).trim());
		fila(sb, "Teléfono", texto(orden, "client_phone"));
		fila(sb, "Valor", pesos(orden.get("total_price")));
		fila(sb, "Forma de pago", pago);
		fila(sb, "Entrega", "pickup".equals(texto(orden, "type")) ? "recoge en la tienda" : "domicilio");
		if (programado) {
			fila(sb, "Programado para", horaColombia(texto(orden, "fulfill_at")));
		}
		sb.append("</table>");

		if (!"CASH".equalsIgnoreCase(pago)) {
			sb.append("<p><b>No era pago en efectivo (").append(h(pago))
					.append("): confirmar que no se le haya cobrado.</b></p>");
		}
		return sb.toString();
	}

	private static String pesos(final Object valor) {
		if (!(valor instanceof Number)) {
			return valor == null ? "" : valor.toString();
		}
		final DecimalFormatSymbols simbolos = new DecimalFormatSymbols(Locale.US);
		simbolos.setGroupingSeparator('.');
		return "$" + new DecimalFormat("#,##0", simbolos).format(valor);
	}

	/** La plataforma manda la hora en UTC; quien lee el aviso necesita la de aquí. */
	private static String horaColombia(final String utc) {
		try {
			return DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm").withZone(ZoneId.of("America/Bogota"))
					.format(Instant.parse(utc));
		} catch (final DateTimeParseException e) {
			return utc;
		}
	}

	private static String texto(final JSONObject orden, final String campo) {
		final Object valor = orden.get(campo);
		return valor == null ? "" : valor.toString();
	}

	private static void fila(final StringBuilder sb, final String rotulo, final String valor) {
		sb.append("<tr><td style=\"border:1px solid #ccc;\"><b>").append(h(rotulo))
				.append("</b></td><td style=\"border:1px solid #ccc;\">").append(h(valor)).append("</td></tr>");
	}

	private static String h(final String texto) {
		return texto.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
	}
}
