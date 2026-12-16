package capaControladorCC;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.TimeZone;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import capaDAOCC.TercerizadoDomicilioEventoDAO;

/**
 * Arma, para la tienda, TODO lo que se sabe de la asignacion de un pedido a Rappi Cargo.
 *
 * De donde sale: NO se le pregunta a la API de Cargo. Cada vez que algo le pasa a la orden,
 * Cargo nos manda un webhook con la foto completa de la orden -estado, repartidor, ETA y la
 * linea de tiempo entera-, y eso queda guardado en tercerizado_domicilio_evento.json_evento.
 * O sea que el dato ya esta en casa, mas completo de lo que daria una consulta de estado, y
 * el token de Cargo se queda en un solo sitio en vez de repartirse por las once tiendas.
 *
 * LO QUE NO SE MANDA A LA TIENDA, A PROPOSITO: las tarifas. estimated_price,
 * estimated_tax_base_price, high_demand_charge, raining_charge, price{} y los incentivos son
 * informacion comercial del contrato con Rappi y no se le muestran al personal de tienda.
 * Si alguien agrega campos aqui, que no se le cuelen esos.
 *
 * Los textos en espanol los pone el POS, no este controlador: aqui solo viajan los estados
 * crudos de Cargo. Asi no hay que pelear con la codificacion de los fuentes del central.
 */
public class DetalleCargoCtrl {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    /** Cargo manda las horas en UTC; en Medellin hay que restarles cinco. */
    private static final String ZONA = "America/Bogota";

    private DetalleCargoCtrl() {
    }

    /**
     * @param idPedidoTienda numposheader, el numero del pedido en la tienda
     * @param idTienda       la tienda
     * @return json listo para el POS; nunca null
     */
    public static String detalle(final int idPedidoTienda, final int idTienda) {
        return armar(TercerizadoDomicilioEventoDAO
                .consultarUltimoEventoCompleto(idPedidoTienda, idTienda), idPedidoTienda);
    }

    /**
     * Lo mismo, pero recibiendo la fila ya leida. Separado de la consulta a proposito: asi se
     * puede comprobar el armado contra eventos reales sin levantar el servidor.
     */
    static String armar(final String[] fila, final int idPedidoTienda) {

        final ObjectNode r = MAPPER.createObjectNode();

        if (fila == null) {
            //El pedido no existe, o esta marcado como tercerizado pero Cargo todavia no ha
            //mandado un solo evento. Para la tienda es lo mismo: no hay nada que mostrar aun.
            r.put("hayinformacion", false);
            r.put("idpedido", idPedidoTienda);
            return r.toString();
        }

        r.put("hayinformacion", true);

        //Las cinco claves de siempre, con el mismo nombre y el mismo significado, para que un
        //POS viejo que todavia no sepa de las nuevas siga funcionando igual.
        r.put("idpedido", entero(fila[7]));
        texto(r, "idpedidologistico", fila[1]);
        texto(r, "urlseguimiento", fila[2]);
        texto(r, "fechaentrega", fila[3]);
        texto(r, "fechacancelacion", fila[4]);

        r.put("pedidotienda", idPedidoTienda);
        texto(r, "estado", fila[0]);
        texto(r, "actualizado", fila[6]);
        r.put("canceladointerno", entero(fila[8]));

        JsonNode j = null;
        try {
            if (fila[5] != null && fila[5].length() > 0) {
                j = MAPPER.readTree(fila[5]);
            }
        } catch (final Exception e) {
            //El json de Cargo llego roto: se devuelve lo que se pudo sacar de las columnas.
            r.put("jsonilegible", true);
        }

        if (j == null) {
            return r.toString();
        }

        texto(r, "estadodetalle", str(j, "state_detail"));
        texto(r, "ordencargo", str(j, "cargo_order_id"));
        texto(r, "ordenrappi", str(j, "rappi_order_id"));
        texto(r, "referenciatienda", str(j, "external_order_id"));
        texto(r, "transporte", str(j, "transport_media_type"));

        if (j.hasNonNull("distance")) {
            r.put("distanciakm", j.get("distance").asDouble());
        }

        //ETA. current_eta son los minutos que faltan segun Cargo; eta_range trae la hora
        //prometida y la ventana. Es lo que se le puede decir al cliente cuando llama.
        final ObjectNode eta = MAPPER.createObjectNode();
        if (j.hasNonNull("current_eta")) {
            eta.put("minutos", j.get("current_eta").asInt());
        }
        final JsonNode rango = j.get("eta_range");
        if (rango != null && !rango.isNull()) {
            texto(eta, "horaprometida", str(rango, "eta_publish"));
            texto(eta, "minutosmin", str(rango, "delivery_min_time"));
            texto(eta, "minutosmax", str(rango, "delivery_max_time"));
        }
        if (eta.size() > 0) {
            r.set("eta", eta);
        }

        //El repartidor. Sin esto la tienda no sabe a quien esta esperando ni a quien llamar.
        final JsonNode sk = j.get("storeKeeper");
        if (sk != null && !sk.isNull()) {
            final ObjectNode rep = MAPPER.createObjectNode();
            final String nombre = (str(sk, "first_name") + " " + str(sk, "last_name")).trim();
            texto(rep, "nombre", nombre);
            texto(rep, "telefono", str(sk, "phone"));
            texto(rep, "vehiculo", str(sk, "transport_media_type"));
            texto(rep, "tipo", str(sk, "deliveryman_type"));
            if (sk.hasNonNull("lat")) {
                rep.put("lat", sk.get("lat").asDouble());
            }
            if (sk.hasNonNull("lng")) {
                rep.put("lng", sk.get("lng").asDouble());
            }
            //OJO: storeKeeper.timestamp termina en "Z" como si fuera UTC, pero NO lo es: la
            //hora ya viene en hora de Medellin. Comprobado contra seis eventos seguidos del
            //15-dic -siempre cae a pocos minutos de fecha_recepcion, que es local-, mientras
            //que order_created_at del mismo cuerpo si viene en UTC. Si se le restan las cinco
            //horas, la tienda ve al repartidor "visto a las 4 de la tarde" en plena noche.
            texto(rep, "visto", sinZonaHoraria(str(sk, "timestamp")));
            r.set("repartidor", rep);
        }

        //Efectivo que el repartidor tiene que recoger. Si se equivoca la tienda, el descuadre
        //lo paga la tienda, asi que el numero tiene que estar a la vista.
        final ObjectNode pago = MAPPER.createObjectNode();
        texto(pago, "medio", str(j, "payment_method"));
        final boolean cobraEfectivo = "CASH".equalsIgnoreCase(str(j, "payment_method"))
                || (j.hasNonNull("collect_cash") && j.get("collect_cash").asInt() == 1);
        pago.put("cobraefectivo", cobraEfectivo);
        if (j.hasNonNull("total_value")) {
            pago.put("valor", j.get("total_value").asDouble());
        }
        r.set("pago", pago);

        //El codigo que el cliente le tiene que dar al repartidor. Cuando el cliente llama
        //preguntando "que codigo le doy", la tienda hoy no lo tiene y toca escribirle a Rappi.
        texto(r, "codigoentrega", str(j, "handshake_code"));
        texto(r, "codigoentrega2", str(j, "handoff_code"));
        r.put("exigecodigo", "true".equalsIgnoreCase(str(j, "requires_handshake")));
        r.put("exigefoto", "true".equalsIgnoreCase(str(j, "requires_photo")));

        //El cliente, como lo tiene Cargo. Sirve para cotejar contra el pedido de la tienda
        //cuando la direccion que ve el repartidor no es la que se tomo.
        final JsonNode cli = j.get("client");
        if (cli != null && !cli.isNull()) {
            final ObjectNode c = MAPPER.createObjectNode();
            texto(c, "nombre", (str(cli, "first_name") + " " + str(cli, "last_name")).trim());
            texto(c, "telefono", str(cli, "phone"));
            texto(c, "direccion", str(cli, "address"));
            texto(c, "indicaciones", str(cli, "address_comments"));
            r.set("cliente", c);
        }

        final JsonNode pp = j.get("picking_point");
        if (pp != null && !pp.isNull()) {
            texto(r, "recogidaen", str(pp, "name"));
        }

        texto(r, "motivocancelacion", str(j, "cancelation_reason"));
        texto(r, "canceladopor", str(j, "cancellation_username"));
        texto(r, "ordencreada", aHoraLocal(str(j, "order_created_at")));
        texto(r, "pedidolisto", aHoraLocal(str(j, "order_ready_at")));
        texto(r, "entregado", aHoraLocal(str(j, "delivered_at")));
        texto(r, "cancelado", aHoraLocal(str(j, "cancelled_at")));

        //La linea de tiempo: es lo que de verdad contesta "por que se demoro".
        r.set("linea", linea(j));
        r.put("reasignaciones", reasignaciones(j));

        return r.toString();
    }

    /**
     * Los pasos de order_modification, en orden y con la hora local. Cada paso es un
     * objeto {paso, hora}; el POS les pone el nombre en espanol y calcula los minutos.
     */
    private static ArrayNode linea(final JsonNode j) {

        final ArrayNode salida = MAPPER.createArrayNode();
        final JsonNode mods = j.get("order_modification");

        if (mods == null || !mods.isArray()) {
            return salida;
        }

        //Cargo no los manda siempre ordenados: el ejemplo real trae in_store despues de
        //on_the_route. Se ordenan por hora antes de pintarlos.
        final List<String[]> pasos = new ArrayList<String[]>();
        for (int i = 0; i < mods.size(); i++) {
            final JsonNode m = mods.get(i);
            final String tipo = str(m, "type");
            final String cuando = str(m, "created_at");
            if (tipo.length() == 0) {
                continue;
            }
            pasos.add(new String[] { cuando, tipo });
        }

        java.util.Collections.sort(pasos, new java.util.Comparator<String[]>() {
            public int compare(final String[] a, final String[] b) {
                return a[0].compareTo(b[0]);
            }
        });

        for (int i = 0; i < pasos.size(); i++) {
            final ObjectNode paso = MAPPER.createObjectNode();
            paso.put("paso", pasos.get(i)[1]);
            paso.put("hora", aHoraLocal(pasos.get(i)[0]));
            salida.add(paso);
        }

        return salida;
    }

    /** Cuantas veces le quitaron la orden a un repartidor y se la dieron a otro. */
    private static int reasignaciones(final JsonNode j) {
        int n = 0;
        final JsonNode mods = j.get("order_modification");
        if (mods == null || !mods.isArray()) {
            return 0;
        }
        for (int i = 0; i < mods.size(); i++) {
            if ("release_storekeeper".equals(str(mods.get(i), "type"))) {
                n++;
            }
        }
        return n;
    }

    /**
     * De "2026-12-16T02:45:05.000Z" a "2026-12-15 21:45:05". Si no se entiende, se
     * devuelve tal cual: mejor una hora rara que ninguna.
     */
    private static String aHoraLocal(final String utc) {

        if (utc == null || utc.length() < 19) {
            return utc == null ? "" : utc;
        }

        final String[] formatos = {
                "yyyy-MM-dd'T'HH:mm:ss.SSSXXX",
                "yyyy-MM-dd'T'HH:mm:ssXXX",
                "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
                "yyyy-MM-dd'T'HH:mm:ss'Z'" };

        for (int i = 0; i < formatos.length; i++) {
            try {
                final SimpleDateFormat entra = new SimpleDateFormat(formatos[i]);
                entra.setTimeZone(TimeZone.getTimeZone("UTC"));
                final Date d = entra.parse(utc);
                final SimpleDateFormat sale = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
                sale.setTimeZone(TimeZone.getTimeZone(ZONA));
                return sale.format(d);
            } catch (final Exception e) {
                //se prueba el siguiente formato
            }
        }

        return utc;
    }

    /**
     * De "2026-12-15T21:44:09.000Z" a "2026-12-15 21:44:09", SIN mover la hora. Para los
     * campos de Cargo que traen la Z pero ya vienen en hora local.
     */
    private static String sinZonaHoraria(final String fecha) {
        if (fecha == null || fecha.length() < 19) {
            return fecha == null ? "" : fecha;
        }
        return fecha.substring(0, 10) + " " + fecha.substring(11, 19);
    }

    private static String str(final JsonNode n, final String campo) {
        if (n == null) {
            return "";
        }
        final JsonNode v = n.get(campo);
        if (v == null || v.isNull()) {
            return "";
        }
        return v.asText("");
    }

    private static void texto(final ObjectNode destino, final String clave, final String valor) {
        if (valor != null && valor.length() > 0 && !"null".equals(valor)) {
            destino.put(clave, valor);
        }
    }

    private static int entero(final String s) {
        try {
            return Integer.parseInt(s);
        } catch (final Exception e) {
            return 0;
        }
    }
}
