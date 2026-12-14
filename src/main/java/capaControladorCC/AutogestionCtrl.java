package capaControladorCC;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.apache.log4j.Logger;
import org.json.simple.JSONArray;
import org.json.simple.JSONObject;

import capaDAOCC.AutogestionDAO;
import capaModeloCC.EstadoOrdenPlataforma;

/**
 * Arma la respuesta de la pantalla de Autogestion de pedidos: que paso con un pedido de
 * HOY, por que canal llego, como llego, como quedo registrado y como va en la tienda.
 *
 * Solo consulta. La usan las tiendas cuando no hay quien conteste en el contact center.
 */
@SuppressWarnings("unchecked")
public class AutogestionCtrl {

	private static final String ROJO = "rojo";
	private static final String VERDE = "verde";
	private static final String AZUL = "azul";
	private static final String AMARILLO = "amarillo";
	private static final String GRIS = "gris";

	/** El numero generico con que entran los clientes de Rappi sin telefono. */
	private static final String TELEFONO_GENERICO_RAPPI = "3225556677";

	private static String t(final Map<String, String> m, final String llave) {
		if (m == null) {
			return "";
		}
		final String v = m.get(llave);
		return v == null || "null".equals(v) ? "" : v.trim();
	}

	private static double d(final Map<String, String> m, final String llave) {
		return AutogestionOriginalCtrl.numero(t(m, llave));
	}

	private static int i(final Map<String, String> m, final String llave) {
		return (int) d(m, llave);
	}

	private static long largo(final Map<String, String> m, final String llave) {
		try {
			return Long.parseLong(t(m, llave));
		} catch (final Exception e) {
			return 0L;
		}
	}

	/** Deja el telefono en 10 digitos, o vacio si no sirve para buscar una llamada. */
	public static String telefonoUtil(final String crudo) {
		String n = crudo == null ? "" : crudo.replaceAll("[^0-9]", "");
		if (n.length() == 12 && n.startsWith("57")) {
			n = n.substring(2);
		}
		if (n.length() == 7) {
			n = "604" + n;
		}
		if (n.length() != 10 || TELEFONO_GENERICO_RAPPI.equals(n) || n.matches("(\\d)\\1{9}")) {
			return "";
		}
		return n;
	}

	/** Los telefonos con los que quedo registrado el pedido, en el central y en la tienda. */
	public static List<String> telefonosDelPedido(final Map<String, String> central,
			final Map<String, String> tienda) {
		final Set<String> lista = new LinkedHashSet<String>();
		for (final Map<String, String> m : java.util.Arrays.asList(central, tienda)) {
			if (m == null) {
				continue;
			}
			for (final String llave : new String[] { "cli_celular", "cli_telefono" }) {
				final String n = telefonoUtil(t(m, llave));
				if (n.length() > 0) {
					lista.add(n);
				}
			}
		}
		return new ArrayList<String>(lista);
	}

	// ---------------------------------------------------------------------------------
	// El pedido
	// ---------------------------------------------------------------------------------

	public static JSONObject consultarPedido(final int idTienda, final String nombreTienda, final String hosbd,
			final int numero) {
		final JSONObject r = new JSONObject();
		r.put("numero", Integer.valueOf(numero));
		r.put("tienda", nombreTienda);
		r.put("consultadoA", new SimpleDateFormat("HH:mm").format(new Date()));

		final ArrayList<Map<String, String>> enCentral = AutogestionDAO.pedidosDeHoy(idTienda, numero);
		final AutogestionDAO.EnTienda tienda = AutogestionDAO.leerTienda(hosbd, numero);
		final Map<String, String> central = enCentral.isEmpty() ? null : enCentral.get(0);
		final Map<String, String> local = tienda.pedido;

		if (central == null && local == null) {
			r.put("encontrado", Boolean.FALSE);
			r.put("mensaje", tienda.conectada
					? "No hay ning\u00fan pedido de HOY con el n\u00famero " + numero + " en " + nombreTienda
							+ ". Revise el n\u00famero en la comanda."
					: "No aparece en el contact center y no pudimos conectarnos con la tienda para revisarlo.");
			return r;
		}
		r.put("encontrado", Boolean.TRUE);
		r.put("registrado", Boolean.valueOf(central != null));

		final JSONObject canal = canal(central, local);
		r.put("canal", canal);
		final String codigoCanal = (String) canal.get("codigo");

		final AutogestionOriginalCtrl.Original original = original(codigoCanal, central);
		final JSONArray avisos = new JSONArray();
		r.put("avisos", avisos);

		r.put("veredicto", veredicto(central, local, tienda.conectada, original, (String) canal.get("nombre")));
		r.put("consejoCancelado", consejoCancelado(local));
		r.put("resumen", resumen(central, local, tienda, original));
		r.put("cliente", cliente(central, local));
		r.put("productosSistema", central == null ? new JSONArray()
				: productosCentral(AutogestionDAO.detalleCentral(i(central, "idpedido"))));
		r.put("productosTienda", productosTienda(tienda.detalle));
		if (original != null) {
			r.put("original", original.json);
			r.put("contraste", contraste(central, original));
		}
		r.put("recorrido", recorrido(central, tienda, original, (String) canal.get("nombre")));

		final boolean plataforma = ("DIDI".equals(codigoCanal) || "RAPPI".equals(codigoCanal))
				&& largo(central, "idordencomercio") > 0;
		r.put("consultaPlataforma", Boolean.valueOf(plataforma));
		if (plataforma) {
			r.put("ordenPlataforma", t(central, "idordencomercio"));
		}

		final JSONArray telefonos = new JSONArray();
		telefonos.addAll(telefonosDelPedido(central, local));
		r.put("telefonos", telefonos);
		r.put("esTelefonico", Boolean.valueOf("CONTACT".equals(codigoCanal)));

		avisosDe(avisos, idTienda, numero, central, local, tienda, enCentral.size());
		return r;
	}

	private static void avisosDe(final JSONArray avisos, final int idTienda, final int numero,
			final Map<String, String> central, final Map<String, String> local, final AutogestionDAO.EnTienda tienda,
			final int enCentral) {
		if (!tienda.conectada) {
			avisos.add("No pudimos conectarnos con la tienda: el estado de cocina y domicilio no est\u00e1 disponible.");
		}
		if (tienda.conectada && local == null) {
			avisos.add("El contact center lo registr\u00f3 con este n\u00famero, pero la tienda no lo tiene hoy. "
					+ "Rev\u00edselo con Sistemas antes de prepararlo.");
		}
		if (t(central, "retenido_motivo").length() > 0) {
			avisos.add("El pedido est\u00e1 RETENIDO en el sistema central (" + t(central, "retenido_motivo") + ").");
		}
		if (enCentral > 1) {
			avisos.add("Hay " + enCentral + " registros centrales con este mismo n\u00famero; se muestra el \u00faltimo.");
		}
		if (t(central, "usuarioreenvio").length() > 0) {
			avisos.add("El pedido fue reenviado a la tienda por " + t(central, "usuarioreenvio")
					+ ". Verifique que no est\u00e9 repetido en la comanda.");
		}
		if (central != null && i(central, "idcliente") > 0
				&& telefonosDelPedido(central, null).size() > 0) {
			for (final Map<String, String> otro : AutogestionDAO.otrosPedidosDelCliente(i(central, "idcliente"),
					i(central, "idpedido"))) {
				avisos.add("El mismo cliente tiene otro pedido hoy: n\u00famero " + t(otro, "numposheader") + " en "
						+ t(otro, "tienda") + " a las " + t(otro, "hora") + " por "
						+ AutogestionOriginalCtrl.pesos(d(otro, "total_neto")) + ".");
			}
		}
		if (central == null) {
			for (final String telefono : telefonosDelPedido(null, local)) {
				for (final Map<String, String> otro : AutogestionDAO.pedidosDeHoyPorTelefono(telefono, idTienda)) {
					if (i(otro, "numposheader") != numero) {
						avisos.add("Ojo: ese tel\u00e9fono tiene en el contact center el pedido n\u00famero "
								+ t(otro, "numposheader") + " de las " + t(otro, "hora") + " por "
								+ AutogestionOriginalCtrl.pesos(d(otro, "total_neto")) + ".");
					}
				}
			}
		}
	}

	// ---------------------------------------------------------------------------------
	// Canal
	// ---------------------------------------------------------------------------------

	private static JSONObject canalDe(final String codigo, final String nombre, final String detalle) {
		final JSONObject c = new JSONObject();
		c.put("codigo", codigo);
		c.put("nombre", nombre);
		c.put("detalle", detalle);
		return c;
	}

	private static JSONObject canal(final Map<String, String> central, final Map<String, String> local) {
		if (central == null) {
			return canalDe("TIENDA", "Tomado en la tienda",
					"No pas\u00f3 por el contact center. Estaci\u00f3n: " + t(local, "estacion")
							+ (t(local, "usuariopedido").length() > 0 ? ", usuario " + t(local, "usuariopedido") : ""));
		}
		final String origen = t(central, "origen");
		final String fuente = t(central, "fuentepedido");
		if ("DID".equals(origen)) {
			return canalDe("DIDI", "DiDi Food", "Lleg\u00f3 de la plataforma DiDi");
		}
		if ("RAP".equals(origen)) {
			return canalDe("RAPPI", "Rappi", "Lleg\u00f3 de la plataforma Rappi");
		}
		if ("TK".equals(origen)) {
			return canalDe("VIRTUAL", "Tienda virtual",
					"mobile_web".equals(fuente) ? "Pedido hecho desde el celular en la p\u00e1gina"
							: "Pedido hecho en la p\u00e1gina web");
		}
		if ("APP".equals(origen)) {
			return canalDe("APP", "App Pizza Americana", fuente.startsWith("ios") ? "Desde iPhone" : "Desde Android");
		}
		if ("CRM".equals(origen)) {
			return canalDe("BOT", "WhatsApp (bot)", "Pedido por WhatsApp a trav\u00e9s del CRM");
		}
		if ("T".equals(origen)) {
			return canalDe("VIRTUAL_ANTIGUA", "Tienda virtual", "Canal virtual anterior");
		}
		return canalDe("CONTACT", "Contact Center", "Lo tom\u00f3 "
				+ (t(central, "agente").length() > 0 ? t(central, "agente") : t(central, "usuariopedido"))
				+ " por tel\u00e9fono o chat");
	}

	private static AutogestionOriginalCtrl.Original original(final String codigoCanal,
			final Map<String, String> central) {
		if (central == null) {
			return null;
		}
		final long orden = largo(central, "idordencomercio");
		if ("BOT".equals(codigoCanal)) {
			return AutogestionOriginalCtrl.bot(i(central, "idpedido"));
		}
		if (orden <= 0) {
			return null;
		}
		if ("DIDI".equals(codigoCanal)) {
			return AutogestionOriginalCtrl.didi(orden);
		}
		if ("RAPPI".equals(codigoCanal)) {
			return AutogestionOriginalCtrl.rappi(orden);
		}
		if ("VIRTUAL".equals(codigoCanal) || "APP".equals(codigoCanal)) {
			return AutogestionOriginalCtrl.virtual(orden);
		}
		return null;
	}

	// ---------------------------------------------------------------------------------
	// Veredicto: la respuesta corta que necesita la tienda
	// ---------------------------------------------------------------------------------

	private static JSONObject dictamen(final String nivel, final String titulo, final String detalle) {
		final JSONObject v = new JSONObject();
		v.put("nivel", nivel);
		v.put("titulo", titulo);
		v.put("detalle", detalle);
		return v;
	}

	private static JSONObject veredicto(final Map<String, String> central, final Map<String, String> local,
			final boolean conectada, final AutogestionOriginalCtrl.Original original, final String canal) {
		if (t(local, "idmotivoanulacion").length() > 0) {
			return dictamen(ROJO, "ANULADO en la tienda", "Motivo: " + valorO(t(local, "motivo_anulacion"), "sin motivo")
					+ (t(local, "obs_anulacion").length() > 0 ? " (" + t(local, "obs_anulacion") + ")" : "")
					+ (t(local, "autorizo_anulacion").length() > 0 ? ". Autoriz\u00f3 " + t(local, "autorizo_anulacion")
							: "")
					+ ".");
		}
		final boolean canceladoCentral = "1".equals(t(central, "cancelado")) || i(central, "idestadopedido") == 4;
		final boolean canceladoCanal = original != null && original.cancelado;
		if (canceladoCentral || canceladoCanal) {
			final String hora = t(central, "hora_cancelacion").length() > 0 ? t(central, "hora_cancelacion")
					: canceladoCanal ? original.horaCancelacion : "";
			return dictamen(ROJO, "CANCELADO", "Figura cancelado" + (canceladoCanal ? " en " + canal : "")
					+ (hora.length() > 0 ? " desde las " + hora : "")
					+ ". " + consejoCancelado(local));
		}
		if (local == null) {
			return dictamen(conectada ? AMARILLO : GRIS,
					conectada ? "La tienda no tiene este pedido" : "No pudimos consultar la tienda",
					"En el sistema central est\u00e1 como " + valorO(t(central, "estado_central"), "sin estado")
							+ (t(central, "hora_envio").length() > 0
									? " y se envi\u00f3 a la tienda a las " + t(central, "hora_envio")
									: "")
							+ ".");
		}
		final int estado = i(local, "idestado");
		final String ultimo = "Estado en la tienda: " + t(local, "estado") + ".";
		switch (estado) {
		case 8:
		case 12:
		case 16:
		case 23:
			return dictamen(VERDE, "ENTREGADO", ultimo);
		case 7:
			return dictamen(AZUL, "EN CAMINO", "Sali\u00f3 con "
					+ valorO(t(local, "domiciliario"), "un domiciliario sin identificar") + ". " + ultimo);
		case 2:
		case 9:
		case 13:
		case 20:
			return dictamen(AMARILLO, "EN PREPARACI\u00d3N", ultimo);
		case 3:
		case 10:
		case 14:
		case 21:
			return dictamen(AMARILLO, "EN EL HORNO", ultimo);
		case 5:
			return dictamen(AMARILLO, "LISTO, ESPERANDO SALIR", ultimo);
		case 11:
		case 15:
		case 22:
			return dictamen(AMARILLO, "LISTO, SIN ENTREGAR", ultimo);
		case 17:
		case 18:
		case 19:
		case 24:
			return dictamen(AZUL, "PROGRAMADO",
					"Programado para " + valorO(t(local, "hora_programado"), "m\u00e1s tarde") + ". " + ultimo);
		default:
			return dictamen(GRIS, valorO(t(local, "estado"), "SIN ESTADO"), ultimo);
		}
	}

	/** "Producto Incluido-8473154": el numero es una marca interna. */
	private static String sinMarcaInterna(final String nota) {
		return nota.replaceAll("(?i)(producto incluido)-\\d+", "$1");
	}

	/** Que hacer con un cancelado segun en que va en la tienda. */
	private static String consejoCancelado(final Map<String, String> local) {
		switch (i(local, "idestado")) {
		case 8:
		case 12:
		case 16:
		case 23:
			return "En la tienda figura ENTREGADO: rep\u00f3rtelo para conciliarlo.";
		case 7:
			return "En la tienda figura EN RUTA: av\u00edsenle al domiciliario antes de entregar.";
		default:
			return "No lo preparen ni lo despachen sin confirmarlo."
					+ (local != null ? " En la tienda est\u00e1 en estado: " + t(local, "estado") + "." : "");
		}
	}

	private static String valorO(final String valor, final String otro) {
		return valor == null || valor.length() == 0 ? otro : valor;
	}

	// ---------------------------------------------------------------------------------
	// Resumen, cliente y productos
	// ---------------------------------------------------------------------------------

	private static JSONObject resumen(final Map<String, String> central, final Map<String, String> local,
			final AutogestionDAO.EnTienda tienda, final AutogestionOriginalCtrl.Original original) {
		final JSONObject r = new JSONObject();
		r.put("horaIngreso", central != null ? t(central, "hora_ingreso") : t(local, "hora_ingreso"));
		r.put("total", Double.valueOf(central != null ? d(central, "total_neto") : d(local, "total_neto")));
		r.put("totalTienda", local == null ? null : Double.valueOf(d(local, "total_neto")));
		r.put("tipo", t(central, "tipo_pedido"));
		r.put("minutosPrometidos", Integer.valueOf(central != null ? i(central, "tiempopedido")
				: i(local, "tiempopedido")));
		r.put("programado", "S".equals(t(central, "programado")) ? t(central, "hora_programado") : "");

		final ArrayList<Map<String, String>> pagos = central != null
				? AutogestionDAO.formasPagoCentral(i(central, "idpedido"))
				: tienda.pagos;
		final StringBuilder nombres = new StringBuilder();
		int idForma = 0;
		for (final Map<String, String> p : pagos) {
			nombres.append(nombres.length() > 0 ? " + " : "").append(t(p, "nombre"));
			idForma = i(p, "idforma_pago");
		}
		r.put("pago", nombres.toString());
		r.put("cobro", cobro(central, pagos.size(), idForma, original, (Double) r.get("total")));
		return r;
	}

	/** Lo que la tienda tiene que saber antes de entregar: si debe cobrar o no. */
	private static JSONObject cobro(final Map<String, String> central, final int formas, final int idForma,
			final AutogestionOriginalCtrl.Original original, final Double total) {
		final JSONObject c = new JSONObject();
		String texto = "";
		String nivel = GRIS;
		final boolean reparteLaPlataforma = original != null && original.entrega.indexOf("repartidor de") >= 0;
		if (reparteLaPlataforma) {
			texto = "No se cobra: el cliente paga en la plataforma";
			nivel = VERDE;
		} else if (formas > 1) {
			texto = "Pago dividido: revise los valores en la comanda";
			nivel = AMARILLO;
		} else if (idForma == 4) {
			final boolean pagado = t(central, "hora_pago").length() > 0;
			texto = pagado ? "Pago virtual recibido a las " + t(central, "hora_pago")
					: "Pago virtual SIN CONFIRMAR: no lo entreguen sin revisar el pago";
			nivel = pagado ? VERDE : ROJO;
		} else if (idForma == 3 || idForma == 5 || idForma == 6) {
			texto = "Ya est\u00e1 pagado en l\u00ednea";
			nivel = VERDE;
		} else if (idForma == 1) {
			texto = "Cobrar en EFECTIVO " + AutogestionOriginalCtrl.pesos(total.doubleValue());
			nivel = AMARILLO;
		} else if (idForma == 2 || idForma == 8) {
			texto = "Cobrar con TARJETA (llevar dat\u00e1fono) " + AutogestionOriginalCtrl.pesos(total.doubleValue());
			nivel = AMARILLO;
		}
		c.put("texto", texto);
		c.put("nivel", nivel);
		return c;
	}

	private static JSONObject cliente(final Map<String, String> central, final Map<String, String> local) {
		final Map<String, String> m = central != null ? central : local;
		final JSONObject c = new JSONObject();
		c.put("nombre", (t(m, "cli_nombre") + " " + t(m, "cli_apellido")).trim());
		c.put("direccion", t(m, "cli_direccion"));
		c.put("barrio", t(m, "cli_barrio"));
		c.put("observacion", t(m, "cli_observacion"));
		c.put("observacionVirtual", t(central, "cli_observacion_virtual"));
		c.put("observacionPedido", "0".equals(t(local, "observacion")) ? "" : t(local, "observacion"));
		c.put("domiciliario", t(local, "domiciliario"));
		c.put("obsDomiciliario", t(local, "obs_domiciliario"));
		return c;
	}

	private static JSONArray productosCentral(final ArrayList<Map<String, String>> detalle) {
		final JSONArray lista = new JSONArray();
		for (final Map<String, String> f : detalle) {
			final JSONObject p = new JSONObject();
			final JSONArray partes = new JSONArray();
			final String uno = t(f, "especialidad1");
			final String dos = t(f, "especialidad2");
			if (uno.length() > 0 && dos.length() > 0 && !uno.equals(dos)) {
				partes.add("Mitad " + uno);
				partes.add("Mitad " + dos);
			} else if (uno.length() > 0) {
				partes.add(uno);
			}
			if (t(f, "sabor").length() > 0) {
				partes.add(t(f, "sabor"));
			}
			partes.addAll(adiciones(t(f, "adicion")));
			if (t(f, "producto").length() == 0 && partes.isEmpty() && d(f, "valortotal") == 0) {
				continue;
			}
			p.put("nombre", t(f, "producto"));
			p.put("cantidad", Double.valueOf(d(f, "cantidad")));
			p.put("valor", Double.valueOf(d(f, "valortotal")));
			p.put("nota", sinMarcaInterna(t(f, "observacion")));
			p.put("partes", partes);
			lista.add(p);
		}
		return lista;
	}

	/** La columna adicion viene como "12-Adicion Queso XL-MIT1/12-Adicion Queso XL-MIT2/". */
	private static List<String> adiciones(final String crudo) {
		final List<String> lista = new ArrayList<String>();
		for (String trozo : crudo.split("/")) {
			trozo = trozo.trim();
			if (trozo.length() == 0 || "null".equals(trozo)) {
				continue;
			}
			trozo = trozo.replaceFirst("^\\d+-", "");
			trozo = trozo.replace("-MIT1", " (mitad 1)").replace("-MIT2", " (mitad 2)");
			lista.add("+ " + trozo);
		}
		return lista;
	}

	private static JSONArray productosTienda(final ArrayList<Map<String, String>> detalle) {
		final JSONArray lista = new JSONArray();
		for (final Map<String, String> f : detalle) {
			if (t(f, "producto").length() == 0 && d(f, "valortotal") == 0) {
				continue;
			}
			final JSONObject p = new JSONObject();
			p.put("nombre", t(f, "producto"));
			p.put("cantidad", Double.valueOf(d(f, "cantidad")));
			p.put("valor", Double.valueOf(d(f, "valortotal")));
			p.put("nota", "0".equals(t(f, "observacion")) ? "" : t(f, "observacion"));
			p.put("anulado", Boolean.valueOf(t(f, "idmotivoanulacion").length() > 0));
			p.put("adicional", Boolean.valueOf(i(f, "iddetalle_pedido_master") > 0));
			lista.add(p);
		}
		return lista;
	}

	// ---------------------------------------------------------------------------------
	// Contraste y recorrido
	// ---------------------------------------------------------------------------------

	private static JSONObject fila(final String campo, final String canal, final String sistema,
			final boolean coincide) {
		final JSONObject f = new JSONObject();
		f.put("campo", campo);
		f.put("canal", canal);
		f.put("sistema", sistema);
		f.put("coincide", Boolean.valueOf(coincide));
		return f;
	}

	private static JSONArray contraste(final Map<String, String> central,
			final AutogestionOriginalCtrl.Original original) {
		final JSONArray lista = new JSONArray();
		if (central == null) {
			return lista;
		}
		if (original.total >= 0) {
			final double sistema = d(central, "total_neto");
			lista.add(fila("Valor de los productos", AutogestionOriginalCtrl.pesos(original.total),
					AutogestionOriginalCtrl.pesos(sistema), Math.abs(original.total - sistema) <= 100));
		}
		if (original.descuento >= 0) {
			final double sistema = d(central, "descuento");
			lista.add(fila("Descuento", AutogestionOriginalCtrl.pesos(original.descuento),
					AutogestionOriginalCtrl.pesos(sistema), Math.abs(original.descuento - sistema) <= 100));
		}
		if (original.pago.length() > 0) {
			final StringBuilder nombres = new StringBuilder();
			for (final Map<String, String> p : AutogestionDAO.formasPagoCentral(i(central, "idpedido"))) {
				nombres.append(nombres.length() > 0 ? " + " : "").append(t(p, "nombre"));
			}
			lista.add(fila("Forma de pago", original.pago, nombres.toString(),
					original.pago.equalsIgnoreCase(nombres.toString())));
		}
		return lista;
	}

	private static void paso(final ArrayList<JSONObject> pasos, final String hora, final String quien,
			final String texto, final boolean grave) {
		if (hora == null || hora.length() == 0) {
			return;
		}
		final JSONObject p = new JSONObject();
		p.put("hora", hora);
		p.put("quien", quien);
		p.put("texto", texto);
		p.put("grave", Boolean.valueOf(grave));
		pasos.add(p);
	}

	private static JSONArray recorrido(final Map<String, String> central, final AutogestionDAO.EnTienda tienda,
			final AutogestionOriginalCtrl.Original original, final String canal) {
		final ArrayList<JSONObject> pasos = new ArrayList<JSONObject>();
		if (original != null) {
			for (final Object x : original.eventos) {
				final JSONObject e = (JSONObject) x;
				paso(pasos, (String) e.get("hora"), canal, (String) e.get("texto"),
						((Boolean) e.get("grave")).booleanValue());
			}
		}
		paso(pasos, t(central, "hora_ingreso"), "Sistema", "El pedido qued\u00f3 registrado", false);
		paso(pasos, t(central, "hora_pago"), "Sistema", "Se confirm\u00f3 el pago", false);
		paso(pasos, t(central, "hora_envio"), "Sistema", "Se envi\u00f3 a la tienda", false);
		paso(pasos, t(central, "hora_cancelacion"), "Sistema", "Qued\u00f3 marcado como CANCELADO", true);
		for (final Map<String, String> c : tienda.historial) {
			final String quien = "indefinido".equalsIgnoreCase(t(c, "usuario")) ? "" : t(c, "usuario");
			if (t(c, "estado").length() > 0) {
				paso(pasos, t(c, "hora"), "Tienda", t(c, "estado") + (quien.length() > 0 ? " (" + quien + ")" : ""), false);
			}
		}
		for (final Map<String, String> n : tienda.novedades) {
			paso(pasos, t(n, "hora"), "Tienda", t(n, "novedad"), true);
		}
		// Orden estable: con la misma hora quedan como se agregaron.
		Collections.sort(pasos, new Comparator<JSONObject>() {
			public int compare(final JSONObject a, final JSONObject b) {
				return ((String) a.get("hora")).compareTo((String) b.get("hora"));
			}
		});
		final JSONArray lista = new JSONArray();
		lista.addAll(pasos);
		return lista;
	}

	// ---------------------------------------------------------------------------------
	// Preguntarle a la plataforma, ahora mismo
	// ---------------------------------------------------------------------------------

	public static JSONObject consultarPlataforma(final int idTienda, final Map<String, String> central) {
		final JSONObject r = new JSONObject();
		final long orden = largo(central, "idordencomercio");
		final String origen = t(central, "origen");
		if (orden <= 0 || !("DID".equals(origen) || "RAP".equals(origen))) {
			r.put("consultaOk", Boolean.FALSE);
			r.put("descripcion", "Este pedido no es de DiDi ni de Rappi.");
			return r;
		}
		final boolean rappi = "RAP".equals(origen);
		final JSONArray avisos = new JSONArray();
		final EstadoOrdenPlataforma estado = rappi ? RappiConsultaOrdenCtrl.consultarEstadoOrden(String.valueOf(orden))
				: DidiEntregaTiendaCtrl.consultarEstadoOrden(idTienda, String.valueOf(orden));
		if (rappi && estado.isConsultaOk()) {
			for (final String[] a : RappiConsultaOrdenCtrl.eventosDeLaOrden(String.valueOf(orden))) {
				final JSONObject x = new JSONObject();
				x.put("hora", a[0].length() >= 16 ? a[0].substring(11, 16) : a[0]);
				x.put("texto", a[1]);
				x.put("grave", Boolean.valueOf("S".equals(a[2])));
				avisos.add(x);
			}
		}
		if (!estado.isConsultaOk()) {
			Logger.getLogger("log_file").error("Autogestion plataforma " + orden + ": " + estado.getError());
		}
		r.put("plataforma", rappi ? "Rappi" : "DiDi");
		r.put("orden", String.valueOf(orden));
		r.put("consultaOk", Boolean.valueOf(estado.isConsultaOk()));
		r.put("descripcion", estado.isConsultaOk() ? estado.getDescripcion()
				: "La plataforma no respondi\u00f3. Intente de nuevo en un momento.");
		r.put("cancelado", Boolean.valueOf(estado.isCanceladoEnPlataforma()));
		r.put("entregado", Boolean.valueOf(estado.isEntregadoEnPlataforma()));
		r.put("avisos", avisos);
		r.put("consultadoA", new SimpleDateFormat("HH:mm:ss").format(new Date()));
		return r;
	}
}
