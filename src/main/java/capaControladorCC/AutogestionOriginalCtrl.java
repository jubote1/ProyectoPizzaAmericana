package capaControladorCC;

import java.util.ArrayList;
import java.util.Map;

import org.apache.log4j.Logger;
import org.json.simple.JSONArray;
import org.json.simple.JSONObject;
import org.json.simple.parser.JSONParser;

import capaDAOCC.AutogestionDAO;

/**
 * Lee lo que llego TAL CUAL de cada canal (las tablas log_pedido_*) y lo deja en una
 * forma comun, para ponerlo al lado de lo que quedo registrado.
 *
 * Nunca muestra comisiones ni valores de contrato con las plataformas: la pantalla la
 * usan las tiendas. Nunca lanza excepcion: si algo no se puede leer, disponible=false
 * y el resto de la consulta sigue.
 */
@SuppressWarnings("unchecked")
public class AutogestionOriginalCtrl {

	/** Lo que se pudo recuperar del canal. */
	public static class Original {
		public final JSONObject json = new JSONObject();
		public final JSONArray eventos = new JSONArray();
		public boolean cancelado;
		public String horaCancelacion = "";
		/** Valores para el contraste; negativo significa "no se sabe". */
		public double total = -1;
		public double descuento = -1;
		public String pago = "";
		public String entrega = "";

		Original(final String fuente) {
			json.put("disponible", Boolean.FALSE);
			json.put("fuente", fuente);
			json.put("productos", new JSONArray());
			json.put("datos", new JSONArray());
		}

		void producto(final String nombre, final double cantidad, final double valor, final String nota,
				final ArrayList<String> partes) {
			final JSONObject p = new JSONObject();
			p.put("nombre", nombre);
			p.put("cantidad", Double.valueOf(cantidad));
			p.put("valor", Double.valueOf(valor));
			p.put("nota", nota);
			final JSONArray a = new JSONArray();
			a.addAll(partes);
			p.put("partes", a);
			((JSONArray) json.get("productos")).add(p);
		}

		void dato(final String etiqueta, final String valor) {
			if (valor == null || valor.trim().length() == 0 || "null".equals(valor)) {
				return;
			}
			final JSONObject d = new JSONObject();
			d.put("etiqueta", etiqueta);
			d.put("valor", valor.trim());
			((JSONArray) json.get("datos")).add(d);
		}

		void evento(final String hora, final String texto, final boolean grave) {
			if (!eventos.isEmpty()) {
				final JSONObject anterior = (JSONObject) eventos.get(eventos.size() - 1);
				if (texto.equals(anterior.get("texto"))) {
					return;
				}
			}
			final JSONObject e = new JSONObject();
			e.put("hora", hora);
			e.put("texto", texto);
			e.put("grave", Boolean.valueOf(grave));
			eventos.add(e);
		}
	}

	// ---------------------------------------------------------------------------------
	// Ayudas de lectura
	// ---------------------------------------------------------------------------------

	private static JSONObject objeto(final Object o) {
		return o instanceof JSONObject ? (JSONObject) o : new JSONObject();
	}

	private static JSONArray lista(final Object o) {
		return o instanceof JSONArray ? (JSONArray) o : new JSONArray();
	}

	private static String texto(final Object o) {
		return o == null ? "" : String.valueOf(o).trim();
	}

	static double numero(final Object o) {
		if (o instanceof Number) {
			return ((Number) o).doubleValue();
		}
		try {
			return Double.parseDouble(texto(o));
		} catch (final Exception e) {
			return 0;
		}
	}

	private static JSONObject leer(final String json) {
		try {
			return objeto(new JSONParser().parse(json));
		} catch (final Exception e) {
			return new JSONObject();
		}
	}

	private static String nombreFormaPago(final String codigoPlataforma) {
		try {
			final int id = new ParametrosCtrl().realizarHomologacionFormaPagoTiendaVirtual(codigoPlataforma);
			return id > 0 ? AutogestionDAO.nombreFormaPago(id) : "";
		} catch (final Exception e) {
			Logger.getLogger("log_file").error("AutogestionOriginal forma de pago: " + e.toString());
			return "";
		}
	}

	// ---------------------------------------------------------------------------------
	// DiDi. Los valores vienen en centavos.
	// ---------------------------------------------------------------------------------

	public static Original didi(final long idOrdenComercio) {
		final Original o = new Original("DiDi Food");
		final String orden = String.valueOf(idOrdenComercio);
		try {
			for (final Map<String, String> fila : AutogestionDAO.logsDidi(idOrdenComercio)) {
				final JSONObject mensaje = leer(fila.get("datos_json"));
				final JSONObject data = objeto(mensaje.get("data"));
				final String tipo = texto(mensaje.get("type"));
				final String hora = fila.get("hora");
				final String idMensaje = texto(data.get("order_id"));
				if (idMensaje.length() > 0 && !orden.equals(idMensaje)) {
					continue;
				}
				if ("orderNew".equals(tipo)) {
					o.evento(hora, "DiDi envi\u00f3 el pedido", false);
					leerPedidoDidi(o, objeto(data.get("order_info")));
				} else if ("orderConfirm".equals(tipo)) {
					o.evento(hora, "Pedido confirmado con DiDi", false);
				} else if ("orderReady".equals(tipo)) {
					o.evento(hora, "Marcado como listo en DiDi", false);
				} else if ("orderFinish".equals(tipo)) {
					o.evento(hora, "DiDi lo dio por finalizado", false);
				} else if ("orderCancel".equals(tipo)) {
					o.cancelado = true;
					o.horaCancelacion = hora;
					o.evento(hora, "DiDi avis\u00f3 que el pedido fue CANCELADO", true);
				} else if ("deliveryStatus".equals(tipo)) {
					final int estado = (int) numero(data.get("delivery_status"));
					if (estado == 140) {
						o.evento(hora, "El repartidor de DiDi sali\u00f3 con el pedido", false);
					} else if (estado == 160) {
						o.evento(hora, "DiDi lo marc\u00f3 como entregado", false);
					}
				}
			}
		} catch (final Exception e) {
			Logger.getLogger("log_file").error("AutogestionOriginal DiDi " + orden + ": " + e.toString());
		}
		return o;
	}

	private static void leerPedidoDidi(final Original o, final JSONObject info) {
		final JSONObject precio = objeto(info.get("price"));
		if (info.isEmpty()) {
			return;
		}
		o.json.put("disponible", Boolean.TRUE);
		final double lista = numero(precio.get("order_price")) / 100;
		final double descuento = numero(precio.get("items_discount")) / 100;
		o.total = lista - descuento;
		o.descuento = descuento;
		for (final Object x : lista(info.get("order_items"))) {
			final JSONObject item = objeto(x);
			final ArrayList<String> partes = new ArrayList<String>();
			partesDidi(partes, lista(item.get("sub_item_list")));
			o.producto(texto(item.get("name")), numero(item.get("amount")), numero(item.get("total_price")) / 100,
					texto(item.get("remark")), partes);
		}
		final boolean entregaDidi = (int) numero(info.get("delivery_type")) == 1;
		o.entrega = entregaDidi ? "La lleva un repartidor de DiDi" : "La lleva la tienda";
		o.pago = nombreFormaPago(entregaDidi ? "1-DIDI" : ((int) numero(info.get("pay_type"))) + "-DIDI");
		o.dato("N\u00famero del d\u00eda en DiDi", texto(info.get("order_index")));
		o.dato("Nota del cliente", texto(info.get("remark")));
		o.dato("Precio de lista", pesos(lista));
		o.dato("Descuentos en productos", pesos(descuento));
		o.dato("Entrega", o.entrega);
	}

	private static void partesDidi(final ArrayList<String> partes, final JSONArray subitems) {
		for (final Object x : subitems) {
			final JSONObject s = objeto(x);
			final int cantidad = (int) numero(s.get("amount"));
			partes.add((cantidad > 1 ? cantidad + " x " : "") + texto(s.get("name")));
			partesDidi(partes, lista(s.get("sub_item_list")));
		}
	}

	// ---------------------------------------------------------------------------------
	// Rappi: la primera fila es el pedido y las siguientes los eventos.
	// ---------------------------------------------------------------------------------

	public static Original rappi(final long idOrdenComercio) {
		final Original o = new Original("Rappi");
		final String orden = String.valueOf(idOrdenComercio);
		try {
			for (final Map<String, String> fila : AutogestionDAO.logsRappi(idOrdenComercio)) {
				final JSONObject mensaje = leer(fila.get("datos_json"));
				final String hora = fila.get("hora");
				final JSONObject detalle = objeto(mensaje.get("order_detail"));
				if (!detalle.isEmpty()) {
					if (orden.equals(texto(detalle.get("order_id")))) {
						o.evento(hora, "Rappi envi\u00f3 el pedido", false);
						leerPedidoRappi(o, detalle);
					}
					continue;
				}
				if (!orden.equals(texto(mensaje.get("order_id")))) {
					continue;
				}
				final String evento = texto(mensaje.get("event"));
				if (evento.startsWith("cancel")) {
					o.cancelado = true;
					o.horaCancelacion = hora;
					o.evento(hora, "Rappi: " + RappiConsultaOrdenCtrl.describirCancelacionRappi(evento).toUpperCase(),
							true);
				} else if (evento.length() > 0) {
					o.evento(hora, RappiConsultaOrdenCtrl.describirEventoRappi(evento), false);
				}
			}
		} catch (final Exception e) {
			Logger.getLogger("log_file").error("AutogestionOriginal Rappi " + orden + ": " + e.toString());
		}
		return o;
	}

	private static void leerPedidoRappi(final Original o, final JSONObject detalle) {
		o.json.put("disponible", Boolean.TRUE);
		final JSONObject totales = objeto(detalle.get("totals"));
		o.total = numero(totales.get("total_products_with_discount"));
		o.descuento = numero(totales.get("total_discount_by_partner"));
		for (final Object x : lista(detalle.get("items"))) {
			final JSONObject item = objeto(x);
			final ArrayList<String> partes = new ArrayList<String>();
			for (final Object y : lista(item.get("subitems"))) {
				final JSONObject s = objeto(y);
				final int cantidad = (int) numero(s.get("quantity"));
				partes.add((cantidad > 1 ? cantidad + " x " : "") + texto(s.get("name")));
			}
			o.producto(texto(item.get("name")), numero(item.get("quantity")),
					numero(item.get("price")) * numero(item.get("quantity")), texto(item.get("comments")), partes);
		}
		final String metodo = texto(detalle.get("delivery_method"));
		if ("marketplace".equals(metodo)) {
			o.entrega = "La lleva la tienda";
			o.pago = nombreFormaPago(texto(detalle.get("payment_method")));
		} else {
			o.entrega = "pickup".equals(metodo) ? "El cliente la recoge" : "La lleva un repartidor de Rappi";
			o.pago = AutogestionDAO.nombreFormaPago(3);
		}
		o.dato("Productos sin descuento", pesos(numero(totales.get("total_products_without_discount"))));
		o.dato("Descuento que asume Pizza Americana", pesos(o.descuento));
		o.dato("Entrega", o.entrega);
	}

	// ---------------------------------------------------------------------------------
	// Tienda virtual y app (GloriaFood)
	// ---------------------------------------------------------------------------------

	public static Original virtual(final long idOrdenComercio) {
		final Original o = new Original("Tienda virtual / App");
		final String orden = String.valueOf(idOrdenComercio);
		try {
			boolean leido = false;
			for (final Map<String, String> fila : AutogestionDAO.logsKuno(idOrdenComercio)) {
				final JSONObject mensaje = leer(fila.get("datos_json"));
				for (final Object x : lista(mensaje.get("orders"))) {
					final JSONObject pedido = objeto(x);
					if (!orden.equals(texto(pedido.get("id")))) {
						continue;
					}
					final String estado = texto(pedido.get("status"));
					final boolean anulado = estado.startsWith("cancel") || "rejected".equals(estado);
					if (anulado) {
						o.cancelado = true;
						o.horaCancelacion = fila.get("hora");
					}
					o.evento(fila.get("hora"), anulado ? "La tienda virtual lo report\u00f3 CANCELADO"
							: "accepted".equals(estado) ? "Pedido aceptado en la tienda virtual"
									: "La tienda virtual envi\u00f3 el pedido",
							anulado);
					if (!leido) {
						leerPedidoVirtual(o, pedido);
						leido = true;
					}
				}
			}
		} catch (final Exception e) {
			Logger.getLogger("log_file").error("AutogestionOriginal virtual " + orden + ": " + e.toString());
		}
		return o;
	}

	private static void leerPedidoVirtual(final Original o, final JSONObject pedido) {
		o.json.put("disponible", Boolean.TRUE);
		o.total = numero(pedido.get("total_price"));
		for (final Object x : lista(pedido.get("items"))) {
			final JSONObject item = objeto(x);
			final ArrayList<String> partes = new ArrayList<String>();
			for (final Object y : lista(item.get("options"))) {
				final JSONObject s = objeto(y);
				final int cantidad = (int) numero(s.get("quantity"));
				partes.add((cantidad > 1 ? cantidad + " x " : "") + texto(s.get("name")));
			}
			// El domicilio y la propina llegan como renglones; se ven tal cual.
			o.producto("DELIVERY_FEE".equals(texto(item.get("name"))) ? "Domicilio" : texto(item.get("name")),
					numero(item.get("quantity")), numero(item.get("total_item_price")),
					texto(item.get("instructions")), partes);
		}
		final JSONArray medios = lista(pedido.get("used_payment_methods"));
		final String medio = medios.isEmpty() ? texto(pedido.get("payment")) : texto(medios.get(0));
		final String tipo = texto(pedido.get("type"));
		o.entrega = "pickup".equals(tipo) ? "El cliente la recoge" : "La lleva la tienda";
		o.dato("Medio de pago elegido", "CASH".equalsIgnoreCase(medio) ? "Efectivo" : medio);
		o.dato("Nota del cliente", texto(pedido.get("instructions")));
		o.dato("Entrega", o.entrega);
		o.dato("Pedido para despu\u00e9s", "true".equals(texto(pedido.get("for_later"))) ? "S\u00ed" : "");
	}

	// ---------------------------------------------------------------------------------
	// Bot de WhatsApp (CRM)
	// ---------------------------------------------------------------------------------

	public static Original bot(final int idPedido) {
		final Original o = new Original("WhatsApp (bot)");
		try {
			final Map<String, String> fila = AutogestionDAO.logBot(idPedido);
			if (fila == null) {
				return o;
			}
			final JSONObject lead = leer(fila.get("info_lead"));
			for (final Object x : lista(lead.get("custom_fields_values"))) {
				final JSONObject campo = objeto(x);
				final String nombre = texto(campo.get("field_name"));
				if (nombre.length() == 0 || "LATITUD".equals(nombre) || "LONGITUD".equals(nombre)
						|| "ESTADO TIENDA".equals(nombre) || "VERIFICAR COBERTURA".equals(nombre)) {
					continue;
				}
				final StringBuilder valores = new StringBuilder();
				for (final Object y : lista(campo.get("values"))) {
					if (valores.length() > 0) {
						valores.append(", ");
					}
					valores.append(texto(objeto(y).get("value")));
				}
				o.dato(nombre, valores.toString());
			}
			if (!((JSONArray) o.json.get("datos")).isEmpty()) {
				o.json.put("disponible", Boolean.TRUE);
				o.evento(fila.get("hora"), "El bot arm\u00f3 el pedido y lo envi\u00f3 al sistema", false);
			}
		} catch (final Exception e) {
			Logger.getLogger("log_file").error("AutogestionOriginal bot " + idPedido + ": " + e.toString());
		}
		return o;
	}

	static String pesos(final double valor) {
		return "$" + String.format(java.util.Locale.US, "%,d", Long.valueOf(Math.round(valor))).replace(',', '.');
	}
}
