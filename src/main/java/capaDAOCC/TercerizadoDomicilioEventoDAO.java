package capaDAOCC;


import java.math.BigInteger;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;

import capaModeloCC.DetallePedido;
import capaModeloCC.RappiCargoOrden;
import capaModeloCC.RappiCargoOrden.RappiCargoProducto;
import capaModeloCC.TercerizadoDomicilioEvento;
import conexionCC.ConexionBaseDatos;

public class TercerizadoDomicilioEventoDAO {


	public static RappiCargoOrden ConsultarPedidoRappiCargo(
	        int idPedido,
	        int idtienda,
	        int numposheader) {

	    RappiCargoOrden orden = null;

	    ConexionBaseDatos con = new ConexionBaseDatos();
	    Connection con1 = con.obtenerConexionBDPrincipal();

	    PreparedStatement ps = null;
	    ResultSet rs = null;

	    try {

	        /*
	         * Si viene numposheader, primero obtenemos
	         * el idpedido real.
	         */
	        if (numposheader != 0) {

	            String consultaIdPedido =
	                    "SELECT idpedido " +
	                    "FROM pedido " +
	                    "WHERE numposheader = ? " +
	                    "AND idtienda = ?";

	            ps = con1.prepareStatement(consultaIdPedido);

	            ps.setInt(1, numposheader);
	            ps.setInt(2, idtienda);

	            rs = ps.executeQuery();

	            if (rs.next()) {

	                idPedido = rs.getInt("idpedido");

	            } else {

	                // No se encontró el pedido
	                return null;
	            }

	            rs.close();
	            ps.close();

	            rs = null;
	            ps = null;
	        }

	        /*
	         * A partir de aquí idPedido ya es el ID real
	         * de la tabla pedido.
	         *
	         * Si numposheader era 0, conserva el idPedido
	         * que llegó originalmente.
	         */

	        String consulta =
	                "SELECT " +
	                "p.idpedido, " +
	                "p.total_neto, " +
	                "p.idtienda, " +
	                "c.idcliente, " +     
	                "c.nombre, " +
	                "c.apellido, " +
	                "c.telefono, " +
	                "c.telefono_celular, " +
	                "c.email, " +
	                "c.direccion, " +
	                "c.latitud, " +
	                "c.longitud, " +
	                "c.observacion, " +
	                "m.nombre AS municipio, " +
	                "f.idforma_pago " +
	                "FROM pedido p " +
	                "INNER JOIN cliente c ON p.idcliente = c.idcliente " +
	                "LEFT JOIN municipio m ON c.idmunicipio = m.idmunicipio " +
	                "INNER JOIN pedido_forma_pago f ON f.idpedido = p.idpedido " +
	                "WHERE p.idpedido = ?";

	        ps = con1.prepareStatement(consulta);
	        ps.setInt(1, idPedido);

	        rs = ps.executeQuery();

	        if (rs.next()) {

	            orden = new RappiCargoOrden();

	            orden.setOrderId(String.valueOf(rs.getInt("idpedido")));
	            orden.setInStoreReferenceId(String.valueOf(rs.getInt("idpedido")));

	            orden.setTotalValue((int) rs.getDouble("total_neto"));
	            orden.setUserTip(0);

	            orden.setVehicleType("BIKE");
	            orden.setPaymentMethod("ONLINE");
	            
	            if(rs.getInt("idforma_pago") == 1) {
	            	  orden.setPaymentMethod("CASH");
	            }
	          

	            orden.setExternalPickingPointId(String.valueOf(rs.getInt("idtienda")));
	            orden.setInstructions("");

	            String nombre = rs.getString("nombre");
	            String apellido = rs.getString("apellido");
	            int idcliente = rs.getInt("idcliente");
	            

	            if (nombre == null) {
	                nombre = "";
	            }

	            if (apellido == null || apellido.trim().isEmpty()) {

	                nombre = nombre.trim();

	                int ultimoEspacio = nombre.lastIndexOf(" ");

	                if (ultimoEspacio > 0) {

	                    apellido = nombre.substring(ultimoEspacio + 1).trim();
	                    nombre = nombre.substring(0, ultimoEspacio).trim();

	                } else {

	                    apellido = "N/A";
	                }
	            }

	            orden.setFirstName(nombre);
	            orden.setLastName(apellido);
	            orden.setIdcliente(idcliente);

	            String telefono = rs.getString("telefono_celular");
	            if (telefono == null || telefono.trim().isEmpty()) {
	                telefono = rs.getString("telefono");
	            }

	            if (telefono == null) {
	                telefono = "";
	            }

	            orden.setPhone(telefono.trim());
	            orden.setPhoneCountryCode("57");

	            String email = rs.getString("email");

	            if (email == null || email.trim().isEmpty()) {

	                String emailDefault = ParametrosDAO.retornarValorAlfanumerico("CORREO_DEFAULT_RAPPI_CARGO");

	                if (emailDefault != null && !emailDefault.trim().isEmpty()) {
	                    email = emailDefault;
	                } else {
	                    email = "";
	                }
	            }

	            orden.setEmail(email);

	            orden.setAddress(rs.getString("direccion"));
	            orden.setLat(rs.getDouble("latitud"));
	            orden.setLng(rs.getDouble("longitud"));

	            orden.setComplement("");

	            String ciudad = rs.getString("municipio");
	            if (ciudad == null) {
	                ciudad = "";
	            }

	            orden.setCity(ciudad);

	            String comentarios = rs.getString("observacion");
	            if (comentarios == null) {
	                comentarios = "";
	            }

	            orden.setComments(comentarios);

	            ArrayList<DetallePedido> detalles = PedidoDAO.ConsultarDetallePedido(idPedido);

	            ArrayList<RappiCargoProducto> productos = new ArrayList<RappiCargoProducto>();

	            for (DetallePedido detalle : detalles) {

	                RappiCargoProducto producto = new RappiCargoOrden.RappiCargoProducto();

	                producto.setProductId(String.valueOf(detalle.getIdproducto()));
	                producto.setProductName(detalle.getNombreproducto());

	                StringBuilder descripcion = new StringBuilder();

	                if (detalle.getNombreespecialidad1() != null)
	                    descripcion.append(detalle.getNombreespecialidad1()).append(" ");

	                if (detalle.getNombreespecialidad2() != null)
	                    descripcion.append(detalle.getNombreespecialidad2()).append(" ");

	                if (detalle.getAdicion() != null)
	                    descripcion.append(detalle.getAdicion()).append(" ");

	                if (detalle.getObservacion() != null)
	                    descripcion.append(detalle.getObservacion());

	                producto.setProductDescription(descripcion.toString().trim());
	                producto.setUnits((int) detalle.getCantidad());
	                producto.setUnitPrice((int) detalle.getValorunitario());

	                productos.add(producto);
	            }

	            orden.setProducts(productos);
	        }

	    } catch (Exception e) {

	        e.printStackTrace();

	    } finally {

	        try {
	            if (rs != null)
	                rs.close();
	        } catch (Exception e) {
	        }

	        try {
	            if (ps != null)
	                ps.close();
	        } catch (Exception e) {
	        }

	        try {
	            if (con1 != null)
	                con1.close();
	        } catch (Exception e) {
	        }
	    }

	    return orden;
	}
	public static Long guardarEvento(
	        long idPedido,
	        String proveedor,
	        String idPedidoProveedor,
	        String idPedidoLogistico,
	        String estado,
	        String urlSeguimiento,
	        String fechaEntrega,
	        String fechaCancelacion,
	        String jsonEvento,
	        String resultadoProceso) {

	    ConexionBaseDatos con = new ConexionBaseDatos();
	    Connection con1 = con.obtenerConexionBDPrincipal();
	    PreparedStatement ps = null;
	    ResultSet rs = null;

	    try {

	        String sql =
	                "INSERT INTO tercerizado_domicilio_evento ("
	              + "id_pedido,"
	              + "proveedor,"
	              + "id_pedido_proveedor,"
	              + "id_pedido_logistico,"
	              + "estado,"
	              + "url_seguimiento,"
	              + "fecha_entrega,"
	              + "fecha_cancelacion,"
	              + "json_evento,"
	              + "resultado_proceso"
	              + ") VALUES (?,?,?,?,?,?,?,?,?,?)";

	        ps = con1.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);

	        ps.setLong(1, idPedido);
	        ps.setString(2, proveedor);
	        ps.setString(3, idPedidoProveedor);
	        ps.setString(4, idPedidoLogistico);
	        ps.setString(5, estado);
	        ps.setString(6, urlSeguimiento);

	        // Fecha de entrega
	        Timestamp tsEntrega = convertirTimestamp(fechaEntrega);

	        if (tsEntrega == null) {
	            ps.setNull(7, Types.TIMESTAMP);
	        } else {
	            ps.setTimestamp(7, tsEntrega);
	        }

	        // Fecha de cancelación
	        Timestamp tsCancelacion = convertirTimestamp(fechaCancelacion);

	        if (tsCancelacion == null) {
	            ps.setNull(8, Types.TIMESTAMP);
	        } else {
	            ps.setTimestamp(8, tsCancelacion);
	        }

	        ps.setString(9, jsonEvento);

	        if (resultadoProceso == null || resultadoProceso.trim().isEmpty()) {
	            ps.setNull(10, Types.VARCHAR);
	        } else {
	            ps.setString(10, resultadoProceso);
	        }

	        int filas = ps.executeUpdate();

	        if (filas > 0) {
	            rs = ps.getGeneratedKeys();
	            if (rs.next()) {
	                return rs.getLong(1); // id_evento generado
	            }
	        }

	        return null;

	    } catch (Exception e) {

	        e.printStackTrace();
	        return null;

	    } finally {

	        try {
	            if (rs != null) rs.close();
	        } catch (Exception ignored) {}

	        try {
	            if (ps != null) ps.close();
	        } catch (Exception ignored) {}

	        try {
	            if (con1 != null) con1.close();
	        } catch (Exception ignored) {}
	    }
	}

    /**
     * Convierte diferentes formatos de fecha a Timestamp.
     *
     * Soporta:
     * 2022-09-12T21:41:39.694Z
     * 2022-09-12T21:41:39Z
     * 2022-09-12T21:41:39
     * 2022-09-12 21:41:39
     */
	private static Timestamp convertirTimestamp(String fecha) {

	    if (fecha == null || fecha.trim().isEmpty()) {
	        return null;
	    }

	    fecha = fecha.trim();

	    // Formato ISO-8601 con zona horaria (ej: 2022-09-12T21:41:39.694Z)
	    try {
	        Instant instant = Instant.parse(fecha);
	        LocalDateTime ldtBogota =
	                LocalDateTime.ofInstant(instant, ZoneId.of("America/Bogota"));
	        return Timestamp.valueOf(ldtBogota);
	    } catch (Exception ignored) {
	    }

	    // Formato ISO-8601 sin zona horaria (ej: 2022-09-12T21:41:39)
	    try {
	        LocalDateTime ldt = LocalDateTime.parse(fecha);
	        return Timestamp.valueOf(ldt);
	    } catch (Exception ignored) {
	    }

	    // Formato SQL (ej: 2022-09-12 21:41:39)
	    try {
	        return Timestamp.valueOf(fecha);
	    } catch (Exception ignored) {
	    }

	    System.err.println("Formato de fecha no soportado recibido de Rappi: " + fecha);

	    return null;
	}
    
    
    public static boolean actualizarResultadoProcesoPorPedido(
            long idPedido,
            boolean procesado,
            String mensaje,
            Long idEvento
          ) {
    	
    	
    	if (idEvento == null) {
    	    return false;
    	}

        ConexionBaseDatos con = new ConexionBaseDatos();
        Connection con1 = con.obtenerConexionBDPrincipal();
        PreparedStatement ps = null;

        try {

            String sql =
                    "UPDATE tercerizado_domicilio_evento " +
                    "SET procesado = ?, " +
                    "resultado_proceso = ? " +
                    "WHERE id_pedido = ? AND id_evento = ?";

            ps = con1.prepareStatement(sql);

            ps.setInt(1, procesado ? 1 : 0);
            ps.setString(2, mensaje);
            ps.setLong(3, idPedido);
            ps.setLong(4, idEvento);

            return ps.executeUpdate() > 0;

        } catch (Exception e) {

            e.printStackTrace();
            return false;

        } finally {

            try {
                if (ps != null)
                    ps.close();
            } catch (Exception ignored) {
            }

            try {
                if (con1 != null)
                    con1.close();
            } catch (Exception ignored) {
            }
        }
    }

    
    
    public static boolean actualizarPedidoRappiCargo(
            int idpedido,
            BigInteger cargoOrderId) {

        ConexionBaseDatos con = new ConexionBaseDatos();
        Connection con1 = con.obtenerConexionBDPrincipal();
        PreparedStatement ps = null;

        try {

            String update =
                    "UPDATE pedido "
                  + "SET domicilio_tercerizado = 'S', "
                  + "    idordencomercio = ? "
                  + "WHERE idpedido = ? ";

            ps = con1.prepareStatement(update);

            ps.setLong(1, cargoOrderId.longValueExact());
            ps.setInt(2, idpedido);

            return ps.executeUpdate() > 0;

        } catch (Exception e) {

            e.printStackTrace();
            return false;

        } finally {

            try {
                if (ps != null) ps.close();
            } catch (Exception ignored) {}

            try {
                if (con1 != null) con1.close();
            } catch (Exception ignored) {}
        }
    }
    
    
    public static boolean desmarcarPedidoRappiCargo(int idpedido) {

        ConexionBaseDatos con = new ConexionBaseDatos();
        Connection con1 = con.obtenerConexionBDPrincipal();
        PreparedStatement ps = null;

        try {

            String update =
                    "UPDATE pedido "
                  + "SET domicilio_tercerizado = 'N' "
                  + "WHERE idpedido = ? ";

            ps = con1.prepareStatement(update);

            ps.setInt(1, idpedido);

            return ps.executeUpdate() > 0;

        } catch (Exception e) {

            e.printStackTrace();
            return false;

        } finally {

            try {
                if (ps != null) ps.close();
            } catch (Exception ignored) {}

            try {
                if (con1 != null) con1.close();
            } catch (Exception ignored) {}
        }
    }

    public static long consultarIdOrdenComercioPedido(int idpedido) {

        ConexionBaseDatos con = new ConexionBaseDatos();
        Connection con1 = con.obtenerConexionBDPrincipal();
        PreparedStatement ps = null;
        ResultSet rs = null;

        try {

            String sql =
                    "SELECT idordencomercio "
                  + "FROM pedido "
                  + "WHERE idpedido = ?";

            ps = con1.prepareStatement(sql);
            ps.setInt(1, idpedido);

            rs = ps.executeQuery();

            if (rs.next()) {
                return rs.getLong("idordencomercio");
            }

            return -1L;

        } catch (Exception e) {

            e.printStackTrace();
            return -1L;

        } finally {

            try {
                if (rs != null) rs.close();
            } catch (Exception ignored) {}

            try {
                if (ps != null) ps.close();
            } catch (Exception ignored) {}

            try {
                if (con1 != null) con1.close();
            } catch (Exception ignored) {}
        }
    }
    
    /**
     * Método que se encarga de dado un pedido de tienda, retornar la información de CARGO del pedido en cuestion
     * @param idPedidoTienda
     * @param idTienda
     * @return
     */
    
    public static TercerizadoDomicilioEvento ConsultarInfoRappiCargo(int idPedidoTienda, int idTienda) {

        TercerizadoDomicilioEvento infoPedidoCargo = null;
        int idPedidoContact = 0;
        int cancelado = 0;

        String consulta =
                "SELECT a.idpedido ,a.cancelado  " +
                "FROM pedido a " +
                "WHERE a.numposheader = ? " +
                "AND a.idtienda = ?";

        String consulta2 =
                "SELECT id_pedido, " +
                "       id_pedido_logistico, " +
                "       url_seguimiento, " +
                "       fecha_entrega, " +
                "       fecha_cancelacion " +
                "FROM tercerizado_domicilio_evento " +
                "WHERE id_pedido = ? " +
                "ORDER BY id_evento DESC " +
                "LIMIT 1";

        ConexionBaseDatos con = new ConexionBaseDatos();
        Connection con1 = con.obtenerConexionBDPrincipal();

        PreparedStatement ps = null;
        PreparedStatement ps2 = null;

        ResultSet rsPedido = null;
        ResultSet rsEvento = null;

        try {

            // Buscar el id del pedido interno
            ps = con1.prepareStatement(consulta);
            ps.setInt(1, idPedidoTienda);
            ps.setInt(2, idTienda);

            rsPedido = ps.executeQuery();

            if (rsPedido.next()) {
                idPedidoContact = rsPedido.getInt("idpedido");
                cancelado = rsPedido.getInt("cancelado");}

            if (idPedidoContact == 0) {
                return null;
            }

            // Buscar el último evento de Rappi Cargo
            ps2 = con1.prepareStatement(consulta2);
            ps2.setInt(1, idPedidoContact);

            rsEvento = ps2.executeQuery();

            if (rsEvento.next()) {

                infoPedidoCargo = new TercerizadoDomicilioEvento();

                infoPedidoCargo.setIdPedido(rsEvento.getInt("id_pedido"));
                infoPedidoCargo.setIdPedidoLogistico(rsEvento.getString("id_pedido_logistico"));
                infoPedidoCargo.setUrlSeguimiento(rsEvento.getString("url_seguimiento"));
                infoPedidoCargo.setFechaEntrega(rsEvento.getString("fecha_entrega"));
                infoPedidoCargo.setFechaCancelacion(rsEvento.getString("fecha_cancelacion"));
                infoPedidoCargo.setCanceladoInterno(cancelado);            }

        } catch (Exception e) {

            e.printStackTrace();

        } finally {

            try {
                if (rsPedido != null)
                    rsPedido.close();
            } catch (Exception e) {
            }

            try {
                if (rsEvento != null)
                    rsEvento.close();
            } catch (Exception e) {
            }

            try {
                if (ps != null)
                    ps.close();
            } catch (Exception e) {
            }

            try {
                if (ps2 != null)
                    ps2.close();
            } catch (Exception e) {
            }

            try {
                if (con1 != null)
                    con1.close();
            } catch (Exception e) {
            }
        }

        return infoPedidoCargo;
    }
    
    
    /**
     * Retorna el estado del último evento registrado en
     * tercerizado_domicilio_evento para un pedido de tienda dado.
     * Retorna null si no hay pedido o no hay eventos.
     */
    public static String consultarUltimoEstadoPorPedidoTienda(int idPedidoTienda, int idTienda) {

        String estado = null;

        String consultaPedido =
                "SELECT idpedido FROM pedido WHERE numposheader = ? AND idtienda = ?";
        String consultaEvento =
                "SELECT estado FROM tercerizado_domicilio_evento " +
                "WHERE id_pedido = ? ORDER BY id_evento DESC LIMIT 1";

        ConexionBaseDatos con = new ConexionBaseDatos();
        Connection con1 = con.obtenerConexionBDPrincipal();
        PreparedStatement ps = null;
        PreparedStatement ps2 = null;
        ResultSet rs = null;
        ResultSet rs2 = null;

        try {
            ps = con1.prepareStatement(consultaPedido);
            ps.setInt(1, idPedidoTienda);
            ps.setInt(2, idTienda);
            rs = ps.executeQuery();

            int idPedido = 0;
            if (rs.next()) {
                idPedido = rs.getInt("idpedido");
            }
            if (idPedido == 0) {
                return null;
            }

            ps2 = con1.prepareStatement(consultaEvento);
            ps2.setInt(1, idPedido);
            rs2 = ps2.executeQuery();
            if (rs2.next()) {
                estado = rs2.getString("estado");
            }

        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            try { if (rs != null) rs.close(); } catch (Exception ignored) {}
            try { if (rs2 != null) rs2.close(); } catch (Exception ignored) {}
            try { if (ps != null) ps.close(); } catch (Exception ignored) {}
            try { if (ps2 != null) ps2.close(); } catch (Exception ignored) {}
            try { if (con1 != null) con1.close(); } catch (Exception ignored) {}
        }

        return estado;
    }

 
    


    /**
     * Ultimo evento completo de Rappi Cargo de un pedido de tienda, con el json
     * tal como lo mando Cargo.
     *
     * Por que el ULTIMO y no una mezcla: cada webhook de Cargo trae la foto completa de
     * la orden, no un delta -el mismo cuerpo trae el estado, el repartidor, el ETA y toda
     * la linea de tiempo en order_modification-. Asi que el ultimo evento es el estado de
     * hoy; los anteriores solo sirven de historia.
     *
     * Devuelve un arreglo de String: [0] estado, [1] id_pedido_logistico, [2] url_seguimiento,
     * [3] fecha_entrega, [4] fecha_cancelacion, [5] json_evento, [6] fecha_recepcion,
     * [7] idpedido del central, [8] cancelado del pedido. null si el pedido no existe o
     * no tiene eventos.
     */
    public static String[] consultarUltimoEventoCompleto(int idPedidoTienda, int idTienda) {

        String consultaPedido =
                "SELECT idpedido, cancelado FROM pedido WHERE numposheader = ? AND idtienda = ?";
        String consultaEvento =
                "SELECT estado, id_pedido_logistico, url_seguimiento, fecha_entrega, " +
                "       fecha_cancelacion, json_evento, fecha_recepcion " +
                "  FROM tercerizado_domicilio_evento " +
                " WHERE id_pedido = ? ORDER BY id_evento DESC LIMIT 1";

        ConexionBaseDatos con = new ConexionBaseDatos();
        Connection con1 = con.obtenerConexionBDPrincipal();
        PreparedStatement ps = null;
        PreparedStatement ps2 = null;
        ResultSet rs = null;
        ResultSet rs2 = null;

        try {
            ps = con1.prepareStatement(consultaPedido);
            ps.setInt(1, idPedidoTienda);
            ps.setInt(2, idTienda);
            rs = ps.executeQuery();

            int idPedido = 0;
            int cancelado = 0;
            if (rs.next()) {
                idPedido = rs.getInt("idpedido");
                cancelado = rs.getInt("cancelado");
            }
            if (idPedido == 0) {
                return null;
            }

            ps2 = con1.prepareStatement(consultaEvento);
            ps2.setInt(1, idPedido);
            rs2 = ps2.executeQuery();
            if (!rs2.next()) {
                return null;
            }

            String[] fila = new String[9];
            fila[0] = rs2.getString("estado");
            fila[1] = rs2.getString("id_pedido_logistico");
            fila[2] = rs2.getString("url_seguimiento");
            fila[3] = rs2.getString("fecha_entrega");
            fila[4] = rs2.getString("fecha_cancelacion");
            fila[5] = rs2.getString("json_evento");
            fila[6] = rs2.getString("fecha_recepcion");
            fila[7] = String.valueOf(idPedido);
            fila[8] = String.valueOf(cancelado);
            return fila;

        } catch (Exception e) {
            e.printStackTrace();
            return null;
        } finally {
            try { if (rs != null) rs.close(); } catch (Exception ignored) {}
            try { if (rs2 != null) rs2.close(); } catch (Exception ignored) {}
            try { if (ps != null) ps.close(); } catch (Exception ignored) {}
            try { if (ps2 != null) ps2.close(); } catch (Exception ignored) {}
            try { if (con1 != null) con1.close(); } catch (Exception ignored) {}
        }
    }
}
