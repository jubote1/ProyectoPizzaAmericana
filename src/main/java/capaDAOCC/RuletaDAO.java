package capaDAOCC;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import org.json.simple.JSONObject;

import capaConexionPOS.ConexionBaseDatos;
import capaModeloCC.EncuestaServicio;
import capaModeloCC.Tienda;
import capaSeguridad.TokenRoulette;

public class RuletaDAO {
	
	

    
    public static List<JSONObject> ListaOpcionesRuleta() {

        List<JSONObject> listaOpciones = new ArrayList<>();
        ConexionBaseDatos con = new ConexionBaseDatos();

        //OJO: la conexion tiene que ir dentro del try-with-resources. Antes se abria
        //aqui afuera y no se cerraba nunca -no habia finally-, asi que cada vez que
        //alguien abria la pantalla de la ruleta quedaba una conexion dormida en el
        //servidor. Con wait_timeout en 8 horas no las reciclaba nadie y se iban
        //acumulando durante todo el dia hasta disparar la alerta de la base de datos.
        //Los demas metodos de esta clase ya cierran en su finally.
        String sql = "SELECT * FROM opciones_ruleta where activo = 1";
        try (Connection con1 = con.obtenerConexionBDPrincipal();
             PreparedStatement pstmt = con1.prepareStatement(sql);
             ResultSet rs = pstmt.executeQuery()) {

            while (rs.next()) {
                JSONObject obj = new JSONObject();
                obj.put("idopcion", rs.getInt("idopcion"));
                obj.put("premio", rs.getInt("premio"));
                obj.put("titulo", rs.getString("titulo"));
                obj.put("descripcion", rs.getString("descripcion"));
                obj.put("valor", rs.getString("valor"));
                obj.put("idtipo", rs.getInt("idtipo"));
                obj.put("indice", rs.getInt("indice"));
                obj.put("repeticiones", rs.getInt("repeticiones"));
                obj.put("reintento", rs.getInt("reintento"));

                int repeticiones = rs.getInt("repeticiones");

                for(int i = 0; i < repeticiones; i++){
                    listaOpciones.add(obj);
                }
            }

        } catch (Exception e) {
            System.out.println("Error al obtener opciones de la ruleta: " + e.getMessage());
            e.printStackTrace();
        }

        return listaOpciones;
    }

    
    public static int registrarResultadoRuletaConToken(EncuestaServicio encuesta, int idopcion, String token) {
        String sqlInsert = "INSERT INTO resultado_ruleta (idpedido, idopcion, token, correo, idtienda, telefono, nombre_cliente) "
                         + "VALUES (?, ?, ?, ?, ?, ?, ?)";
        String sqlUpdate = "UPDATE resultado_ruleta SET token = ? WHERE idresultado = ?";
        
        ConexionBaseDatos con = new ConexionBaseDatos();
        Connection con1 = null;
        int idGenerado = 0;

        try {
            con1 = con.obtenerConexionBDPrincipal();
            con1.setAutoCommit(false); // 🔒 Inicia transacción manual

            // 1️⃣ INSERTAR registro
            try (PreparedStatement pstmt = con1.prepareStatement(sqlInsert, Statement.RETURN_GENERATED_KEYS)) {
                pstmt.setInt(1, encuesta.getIdpedido());
                pstmt.setInt(2, idopcion);
                pstmt.setString(3, token); // puede ir null inicialmente
                pstmt.setString(4, encuesta.getCorreo());
                pstmt.setInt(5, encuesta.getIdtienda());
                pstmt.setString(6, encuesta.getTelefono());
                pstmt.setString(7, encuesta.getNombre_cliente());
                pstmt.executeUpdate();

                try (ResultSet rs = pstmt.getGeneratedKeys()) {
                    if (rs.next()) idGenerado = rs.getInt(1);
                }
            }

            // 2️⃣ Generar token después de tener el ID
            String nuevoToken = TokenRoulette.generateToken(idopcion, encuesta.getIdpedido(), idGenerado);

            // 3️⃣ Actualizar token en el mismo contexto
            try (PreparedStatement pstmt = con1.prepareStatement(sqlUpdate)) {
                pstmt.setString(1, nuevoToken);
                pstmt.setInt(2, idGenerado);
                pstmt.executeUpdate();
            }

            con1.commit(); // ✅ Todo OK → confirmar transacción
            return idGenerado;

        } catch (Exception e) {
            e.printStackTrace();
            try { if (con1 != null) con1.rollback(); } catch (SQLException ex) { ex.printStackTrace(); } // ❌ Revertir todo
            return 0;
        } finally {
            try { if (con1 != null) con1.close(); } catch (SQLException e) { e.printStackTrace(); }
        }
    }

    /**
     * Verifica si ya existe un resultado de ruleta registrado para el pedido y la tienda.
     */
    public static boolean existeResultadoRuleta(int idPedido, int idTienda) {
        String sql = "SELECT 1 FROM resultado_ruleta WHERE idpedido = ? AND idtienda = ? LIMIT 1";
        try (
            Connection con = new ConexionBaseDatos().obtenerConexionBDPrincipal();
            PreparedStatement ps = con.prepareStatement(sql)
        ) {
            ps.setInt(1, idPedido);
            ps.setInt(2, idTienda);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    /**
     * Obtiene el resultado de ruleta previamente registrado junto con los datos de la opcion.
     */
    public static JSONObject obtenerResultadoRuletaExistente(int idPedido, int idTienda) {
        String sql = "SELECT r.idresultado, r.idopcion, IFNULL(o.indice, 0) AS indice, "
                   + "IFNULL(o.premio, 0) AS premio, IFNULL(o.reintento, 0) AS reintento, "
                   + "IFNULL(o.titulo, '') AS titulo, IFNULL(o.descripcion, '') AS descripcion "
                   + "FROM resultado_ruleta r "
                   + "LEFT JOIN opciones_ruleta o ON o.idopcion = r.idopcion "
                   + "WHERE r.idpedido = ? AND r.idtienda = ? "
                   + "ORDER BY r.idresultado DESC LIMIT 1";
        try (
            Connection con = new ConexionBaseDatos().obtenerConexionBDPrincipal();
            PreparedStatement ps = con.prepareStatement(sql)
        ) {
            ps.setInt(1, idPedido);
            ps.setInt(2, idTienda);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    JSONObject obj = new JSONObject();
                    obj.put("idresultado", rs.getInt("idresultado"));
                    obj.put("idopcion", rs.getInt("idopcion"));
                    obj.put("indice", rs.getInt("indice"));
                    obj.put("premio", rs.getInt("premio"));
                    obj.put("reintento", rs.getInt("reintento"));
                    obj.put("titulo", rs.getString("titulo"));
                    obj.put("descripcion", rs.getString("descripcion"));
                    return obj;
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return null;
    }


    /**
     * Premios ganados en un rango de fechas, con todo lo que la pantalla de
     * dispersion necesita: el premio, los datos del cliente, la oferta que le
     * corresponde, y si ya se disperso, si ya se le aviso y si ya redimio.
     *
     * De donde sale el dato del cliente. Hay dos origenes de encuesta y se
     * comportan al contrario de lo que parece:
     *
     *  - Encuesta de tienda: el cliente escribe sus datos en el formulario, asi
     *    que el correo viene en resultado_ruleta. Pero casi nunca cruza con un
     *    pedido del central (4 de 139 medidos).
     *  - Encuesta directa (canales no fisicos): el formulario llega con el numero
     *    de pedido y el cliente no escribe correo, queda el texto
     *    'ENCUESTA-DIRECTA'. Estos si cruzan con el central (100 de 101), y de ahi
     *    se recupera el correo real.
     *
     * Juntando los dos origenes se pasa de 139 a 219 ganadores alcanzables por
     * correo, de 240.
     *
     * Tres cuidados para no multiplicar filas, que aqui seria grave porque cada
     * fila duplicada es un premio dispersado dos veces:
     *
     *  1. log_encuesta_servicio tiene 586 claves (idtienda, numero_pedido)
     *     repetidas. Se consulta con subconsultas escalares, no con join.
     *  2. (idtienda, numposheader) NO es unico en pedido: hay 23 combinaciones
     *     repetidas, una hasta 67 veces. Por eso el pedido se resuelve con una
     *     subconsulta que elige uno solo, acotada a los 15 dias anteriores a la
     *     jugada, y el join se hace contra idpedido, que es la llave primaria.
     *  3. cliente se une por idcliente, su llave primaria. Unirlo por correo
     *     seria un error: hay 30.300 correos repetidos en esa tabla, uno de ellos
     *     37.974 veces.
     *
     * @param fechaDesde formato yyyy-MM-dd, inclusive
     * @param fechaHasta formato yyyy-MM-dd, inclusive (el dia completo)
     */
    public static List<JSONObject> obtenerPremiosParaDispersion(String fechaDesde, String fechaHasta) {

        List<JSONObject> premios = new ArrayList<>();

        String sql = "SELECT r.idresultado, DATE_FORMAT(r.fecha,'%Y-%m-%d %H:%i') AS fecha,"
                + " r.idtienda, IFNULL(t.nombre,'') AS tienda, r.idpedido,"
                + " r.idopcion, o.titulo AS premio,"
                // El correo propio manda; si no tiene forma de correo, se usa el del
                // cliente del pedido central.
                + " IFNULL(COALESCE(CASE WHEN r.correo LIKE '%@%' THEN TRIM(r.correo) END,"
                // El correo generico de las plataformas no es del cliente.
                + "   CASE WHEN c.email LIKE '%@%' AND c.email NOT LIKE '%@rappi.com'"
                + "        THEN TRIM(c.email) END),'') AS correo,"
                + " IFNULL(COALESCE(NULLIF(TRIM(r.nombre_cliente),''),"
                + "   (SELECT MAX(l.nombre_cliente) FROM log_encuesta_servicio l"
                + "     WHERE l.numero_pedido = r.idpedido AND l.idtienda = r.idtienda),"
                + "   NULLIF(TRIM(CONCAT(IFNULL(c.nombre,''),' ',IFNULL(c.apellido,''))),'')),'') AS nombre_cliente,"
                + " IFNULL(COALESCE(NULLIF(TRIM(r.telefono),''),"
                + "   (SELECT MAX(l.telefono) FROM log_encuesta_servicio l"
                + "     WHERE l.numero_pedido = r.idpedido AND l.idtienda = r.idtienda),"
                + "   NULLIF(TRIM(c.telefono_celular),''), NULLIF(TRIM(c.telefono),'')),'') AS telefono,"
                + " IFNULL(p.idcliente,0) AS idcliente, IFNULL(p.idpedido,0) AS idpedido_central,"
                + " IFNULL(p.origen,'') AS origen,"
                + " IFNULL(ro.idoferta,0) AS idoferta, IFNULL(f.nombre_oferta,'') AS nombre_oferta,"
                // Texto que se le muestra al cliente en el correo. Solo se llena para
                // los premios que por si solos no dicen que gano -el caso de Premio
                // Sorpresa-; en los demas seria repetir el nombre del premio.
                + " IFNULL(ro.observacion,'') AS mensaje_premio,"
                + " IFNULL(f.dias_caducidad,0) AS dias_caducidad,"
                + " r.idofertacliente,"
                + " IFNULL(r.telefono,'') AS telefono_guardado, IFNULL(r.nombre_cliente,'') AS nombre_guardado,"
                + " IFNULL(r.correo,'') AS correo_guardado,"
                + " IFNULL(DATE_FORMAT(r.fecha_dispersion,'%Y-%m-%d %H:%i'),'') AS fecha_dispersion,"
                + " IFNULL(r.usuario_dispersion,'') AS usuario_dispersion,"
                + " IFNULL(oc.codigo_promocion,'') AS codigo_promocion,"
                + " IFNULL(DATE_FORMAT(oc.fecha_caducidad,'%Y-%m-%d'),'') AS fecha_caducidad,"
                + " IFNULL(DATE_FORMAT(oc.fecha_mensaje,'%Y-%m-%d %H:%i'),'') AS fecha_aviso,"
                + " IFNULL(oc.utilizada,'') AS utilizada,"
                + " IFNULL(DATE_FORMAT(oc.uso_oferta,'%Y-%m-%d %H:%i'),'') AS uso_oferta,"
                + " IFNULL(oc.usuario_uso,'') AS usuario_uso,"
                // El motivo de sospecha, para que quien dispersa lo vea ANTES de
                // oprimir el boton. No bloquea: la decision sigue siendo suya.
                + " IFNULL(s.motivo,'') AS motivo_sospecha"
                + " FROM resultado_ruleta r"
                + " JOIN opciones_ruleta o ON o.idopcion = r.idopcion AND o.premio = 1"
                + " LEFT JOIN tienda t ON t.idtienda = r.idtienda"
                + " LEFT JOIN ruleta_oferta ro ON ro.idopcion = r.idopcion AND ro.activo = 'S'"
                + " LEFT JOIN oferta f ON f.idoferta = ro.idoferta"
                + " LEFT JOIN oferta_cliente oc ON oc.idofertacliente = r.idofertacliente"
                // Las marcas por IP + navegador NO cuentan mientras esa regla este
                // apagada: la pagina web le pega al central desde una sola IP y marca
                // a clientes normales. Se filtra aqui, ademas del interruptor, porque
                // un vigilante sin actualizar en el servidor las sigue creando.
                + " LEFT JOIN premio_sospechoso s ON s.idresultado = r.idresultado"
                + "   AND (s.regla <> '" + PremioSospechosoDAO.REGLA_NAVEGADOR + "'"
                + "     OR EXISTS (SELECT 1 FROM general.parametros g"
                + "                 WHERE g.valorparametro = 'VIGILANTEENCUESTA_NAVEGADOR'"
                + "                   AND g.valortexto = 'S'))"
                // Se elige UN pedido y se une por llave primaria, para que la fila
                // no se pueda multiplicar. Usa el indice numposheader.
                + " LEFT JOIN pedido p ON p.idpedido = ("
                + "   SELECT p2.idpedido FROM pedido p2"
                + "    WHERE p2.numposheader = r.idpedido AND p2.idtienda = r.idtienda"
                + "      AND p2.fechapedido BETWEEN DATE_SUB(DATE(r.fecha), INTERVAL 15 DAY) AND DATE(r.fecha)"
                + "    ORDER BY p2.fechapedido DESC, p2.idpedido DESC LIMIT 1)"
                + " LEFT JOIN cliente c ON c.idcliente = p.idcliente"
                + " WHERE r.fecha >= ? AND r.fecha < DATE_ADD(?, INTERVAL 1 DAY)"
                + " ORDER BY r.fecha, r.idresultado";

        ConexionBaseDatos con = new ConexionBaseDatos();
        Connection con1 = null;
        try {
            con1 = con.obtenerConexionBDPrincipal();
            try (PreparedStatement pstmt = con1.prepareStatement(sql)) {
                pstmt.setString(1, fechaDesde);
                pstmt.setString(2, fechaHasta);
                try (ResultSet rs = pstmt.executeQuery()) {
                    while (rs.next()) {
                        JSONObject obj = new JSONObject();
                        obj.put("idresultado", rs.getInt("idresultado"));
                        obj.put("fecha", rs.getString("fecha"));
                        obj.put("idtienda", rs.getInt("idtienda"));
                        obj.put("tienda", rs.getString("tienda"));
                        obj.put("idpedido", rs.getInt("idpedido"));
                        obj.put("idpedido_central", rs.getInt("idpedido_central"));
                        obj.put("origen", rs.getString("origen"));
                        obj.put("idopcion", rs.getInt("idopcion"));
                        obj.put("premio", rs.getString("premio"));
                        obj.put("correo", rs.getString("correo"));
                        obj.put("nombre_cliente", rs.getString("nombre_cliente"));
                        obj.put("telefono", rs.getString("telefono"));
                        obj.put("idcliente", rs.getInt("idcliente"));
                        obj.put("idoferta", rs.getInt("idoferta"));
                        obj.put("nombre_oferta", rs.getString("nombre_oferta"));
                        obj.put("mensaje_premio", rs.getString("mensaje_premio"));
                        obj.put("dias_caducidad", rs.getInt("dias_caducidad"));
                        obj.put("idofertacliente", rs.getInt("idofertacliente"));
                        obj.put("telefono_guardado", rs.getString("telefono_guardado"));
                        obj.put("nombre_guardado", rs.getString("nombre_guardado"));
                        obj.put("correo_guardado", rs.getString("correo_guardado"));
                        obj.put("fecha_dispersion", rs.getString("fecha_dispersion"));
                        obj.put("usuario_dispersion", rs.getString("usuario_dispersion"));
                        obj.put("codigo_promocion", rs.getString("codigo_promocion"));
                        obj.put("fecha_caducidad", rs.getString("fecha_caducidad"));
                        obj.put("fecha_aviso", rs.getString("fecha_aviso"));
                        obj.put("utilizada", rs.getString("utilizada"));
                        obj.put("uso_oferta", rs.getString("uso_oferta"));
                        obj.put("usuario_uso", rs.getString("usuario_uso"));
                        obj.put("motivo_sospecha", rs.getString("motivo_sospecha"));
                        obj.put("estado", calcularEstado(rs.getInt("idofertacliente"),
                                rs.getInt("idoferta"), rs.getString("correo"),
                                rs.getString("fecha_aviso"), rs.getString("motivo_sospecha")));
                        premios.add(obj);
                    }
                }
            }
        } catch (Exception e) {
            System.out.println("Error al obtener premios para dispersion: " + e.getMessage());
            e.printStackTrace();
        } finally {
            try { if (con1 != null) { con1.close(); } } catch (Exception e1) { }
        }
        return premios;
    }

    /**
     * Los premios de un rango, despues de rebuscar en la tienda los datos de los
     * ganadores que no tienen correo. Es la consulta que deben usar la pantalla,
     * la dispersion y el reenvio, para que los tres vean lo mismo.
     */
    public static List<JSONObject> obtenerPremiosCompletandoDatos(String fechaDesde, String fechaHasta) {
        return obtenerPremiosCompletandoDatos(fechaDesde, fechaHasta, new ArrayList<String>());
    }

    /**
     * Igual que la anterior, pero deja en tiendasSinRespuesta el nombre de las tiendas con las
     * que no se pudo trabajar (apagadas, sin red o muy lentas). Una tienda que no responde no
     * frena a las demas: se sigue con el resto y la pantalla avisa cuales faltaron.
     */
    public static List<JSONObject> obtenerPremiosCompletandoDatos(String fechaDesde, String fechaHasta,
            final List<String> tiendasSinRespuesta) {
        final List<JSONObject> premios = obtenerPremiosParaDispersion(fechaDesde, fechaHasta);
        if (completarDatosDesdeTienda(premios, tiendasSinRespuesta) == 0) {
            return premios;
        }
        return obtenerPremiosParaDispersion(fechaDesde, fechaHasta);
    }

    /**
     * Tiempo maximo, en total, que una consulta espera a las tiendas. Las tiendas se consultan al
     * mismo tiempo, asi que una apagada cuesta a lo sumo este tiempo y no uno por cada tienda.
     */
    private static final long TOPE_TIENDAS_MS = 20000;

    /**
     * El central no tiene los pedidos de punto de venta ni de recoger en tienda,
     * asi que de esos ganadores no sale correo por ningun lado aunque la tienda si
     * lo tenga. Aqui se busca el cliente del pedido en la base de la tienda y, si
     * alli no tiene correo, en el central por el telefono.
     *
     * Lo que se encuentra queda guardado en resultado_ruleta: la siguiente
     * consulta ya no depende de que la tienda este encendida.
     *
     * Una tienda apagada no dana nada: sus premios quedan como estaban y se
     * reintentan en la siguiente consulta.
     *
     * @return cuantos premios quedaron con algun dato nuevo
     */
    private static int completarDatosDesdeTienda(final List<JSONObject> premios,
            final List<String> tiendasSinRespuesta) {

        // Solo los que todavia se pueden avisar (los negativos son entregas a mano
        // o bloqueos), agrupados por tienda para abrir una sola conexion a cada una.
        final Map<Integer, List<JSONObject>> porTienda = new LinkedHashMap<>();
        for (final JSONObject premio : premios) {
            if (((Number) premio.get("idofertacliente")).intValue() < 0
                    || (correoValido((String) premio.get("correo")) && !faltaGuardar(premio))) {
                continue;
            }
            final Integer idTienda = ((Number) premio.get("idtienda")).intValue();
            porTienda.computeIfAbsent(idTienda, k -> new ArrayList<JSONObject>()).add(premio);
        }
        if (porTienda.isEmpty()) {
            return 0;
        }

        // Cada tienda en su propio hilo: una apagada no hace esperar a las demas.
        final ExecutorService pool = Executors.newFixedThreadPool(Math.min(porTienda.size(), 12),
                new ThreadFactory() {
                    public Thread newThread(final Runnable r) {
                        final Thread t = new Thread(r, "ruleta-tienda");
                        t.setDaemon(true);
                        return t;
                    }
                });
        try {
            final Map<Integer, Future<int[]>> tareas = new LinkedHashMap<>();
            for (final Map.Entry<Integer, List<JSONObject>> grupo : porTienda.entrySet()) {
                final Integer idTienda = grupo.getKey();
                final List<JSONObject> lista = grupo.getValue();
                tareas.put(idTienda, pool.submit(new Callable<int[]>() {
                    public int[] call() {
                        return completarTienda(idTienda, lista);
                    }
                }));
            }
            final long limite = System.currentTimeMillis() + TOPE_TIENDAS_MS;
            int completados = 0;
            for (final Map.Entry<Integer, Future<int[]>> tarea : tareas.entrySet()) {
                boolean sinRespuesta = false;
                try {
                    final long falta = Math.max(1L, limite - System.currentTimeMillis());
                    final int[] resultado = tarea.getValue().get(falta, TimeUnit.MILLISECONDS);
                    completados += resultado[0];
                    sinRespuesta = resultado[1] == 1;
                } catch (final TimeoutException e) {
                    tarea.getValue().cancel(true);
                    sinRespuesta = true;
                } catch (final Exception e) {
                    System.out.println("Error completando datos de premios de la tienda " + tarea.getKey()
                            + ": " + e.toString());
                    sinRespuesta = true;
                }
                if (sinRespuesta && tiendasSinRespuesta != null) {
                    final String nombre = texto(porTienda.get(tarea.getKey()).get(0).get("tienda")).trim();
                    final String rotulo = nombre.length() > 0 ? nombre : ("tienda " + tarea.getKey());
                    if (!tiendasSinRespuesta.contains(rotulo)) {
                        tiendasSinRespuesta.add(rotulo);
                    }
                }
            }
            return completados;
        } finally {
            pool.shutdownNow();
        }
    }

    /**
     * Trabaja los premios de UNA tienda, con sus propias conexiones (en un hilo aparte).
     *
     * @return {premios completados, 1 si la tienda no respondio}. Con la tienda sin respuesta igual
     *         se guarda lo que el central ya sabe (nombre, telefono y correo por el celular).
     */
    private static int[] completarTienda(final Integer idTienda, final List<JSONObject> lista) {
        int completados = 0;
        boolean sinRespuesta = false;
        Connection central = null;
        Connection tienda = null;
        try {
            central = new ConexionBaseDatos().obtenerConexionBDPrincipal();
            final Tienda datos = TiendaDAO.obtenerTienda(idTienda);
            if (datos != null && datos.getHosbd() != null && datos.getHosbd().trim().length() > 0) {
                tienda = new conexionCC.ConexionBaseDatos().obtenerConexionBDTiendaRemota(datos.getHosbd());
            }
            if (tienda == null) {
                sinRespuesta = true;
            }
            for (final JSONObject premio : lista) {
                if (Thread.currentThread().isInterrupted()) {
                    break;
                }
                try {
                    if (completarPremio(central, tienda, premio)) {
                        completados++;
                    }
                } catch (final Exception e) {
                    System.out.println("No se pudieron completar los datos del premio "
                            + premio.get("idresultado") + ": " + e.toString());
                }
            }
        } catch (final Exception e) {
            System.out.println("Error completando datos de premios de la tienda " + idTienda + ": " + e.toString());
            sinRespuesta = true;
        } finally {
            try { if (tienda != null) { tienda.close(); } } catch (final Exception e1) { }
            try { if (central != null) { central.close(); } } catch (final Exception e1) { }
        }
        return new int[] { completados, sinRespuesta ? 1 : 0 };
    }

    /**
     * Completa un premio sin correo.
     *
     * @param central conexion a la base principal
     * @param tienda  conexion a la base de la tienda del premio; null si no responde
     * @return true si se guardo algun dato que no estaba
     */
    private static boolean completarPremio(final Connection central, final Connection tienda,
            final JSONObject premio) throws SQLException {

        final String nombreActual = (String) premio.get("nombre_cliente");
        final String telefonoActual = (String) premio.get("telefono");
        String nombre = "";
        String telefono = "";
        String correo = "";

        // Lo que la pantalla ya muestra (viene del pedido del central) tambien debe quedar guardado
        // en resultado_ruleta: el informe nocturno lee esa tabla, no la consulta de la pantalla.
        final String correoActual = texto(premio.get("correo")).trim();
        final boolean correoYaValido = correoValido(correoActual);
        final String telefonoGuardado = texto(premio.get("telefono_guardado")).trim();
        final String nombreGuardado = texto(premio.get("nombre_guardado")).trim();
        final String correoGuardado = texto(premio.get("correo_guardado")).trim();
        // Si ya se ve correo, nombre y telefono no hace falta ir a la tienda: solo se guarda lo visible.
        final boolean todoVisible = correoYaValido && nombreActual.trim().length() > 0
                && telefonoActual.trim().length() > 0;

        if (tienda != null && !todoVisible) {
            // En la tienda el numero del pedido es la llave, pero se acota la fecha
            // igual que en el central: un numero mal digitado no debe traer al
            // cliente de un pedido viejo.
            final String fecha = ((String) premio.get("fecha")).substring(0, 10);
            try (PreparedStatement pst = tienda.prepareStatement(
                    "SELECT IFNULL(c.nombre,'') AS nombre, IFNULL(c.apellido,'') AS apellido,"
                    + " IFNULL(c.email,'') AS email, IFNULL(c.telefono_celular,'') AS celular,"
                    + " IFNULL(c.telefono,'') AS telefono"
                    + " FROM pedido p JOIN cliente c ON c.idcliente = p.idcliente"
                    + " WHERE p.idpedidotienda = ? AND p.idcliente > 0"
                    + " AND p.fechapedido BETWEEN DATE_SUB(?, INTERVAL 15 DAY) AND ?")) {
                pst.setQueryTimeout(10);
                pst.setInt(1, ((Number) premio.get("idpedido")).intValue());
                pst.setString(2, fecha);
                pst.setString(3, fecha);
                try (ResultSet rs = pst.executeQuery()) {
                    if (rs.next()) {
                        nombre = (rs.getString("nombre").trim() + " " + rs.getString("apellido").trim()).trim();
                        // Los pedidos de plataforma traen un cliente ficticio.
                        if (nombre.toLowerCase().contains("privacy protection")) {
                            return false;
                        }
                        telefono = rs.getString("celular").trim();
                        if (telefono.length() < 7) {
                            telefono = rs.getString("telefono").trim();
                        }
                        final String email = rs.getString("email").trim();
                        if (correoDeCliente(email)) {
                            correo = email;
                        }
                    }
                }
            }
        }

        if (correo.length() == 0 && !correoYaValido) {
            correo = buscarCorreoPorTelefono(central,
                    telefonoActual.trim().length() >= 10 ? telefonoActual.trim() : telefono);
        }

        // Lo que ya se conocia del cliente manda sobre lo de la tienda.
        if (nombreActual.trim().length() > 0) {
            nombre = nombreActual.trim();
        }
        if (telefonoActual.trim().length() > 0) {
            telefono = telefonoActual.trim();
        }
        // El correo que la pantalla ya usa para dispersar manda; solo se guarda si aun no estaba guardado.
        if (correoYaValido) {
            correo = correoValido(correoGuardado) ? "" : correoActual;
        }
        final boolean hayNuevo = correo.length() > 0
                || (nombreGuardado.length() == 0 && nombre.length() > 0)
                || (telefonoGuardado.length() == 0 && telefono.length() > 0);
        if (!hayNuevo) {
            return false;
        }

        try (PreparedStatement pst = central.prepareStatement(
                "UPDATE resultado_ruleta SET correo = IF(? <> '', ?, correo),"
                + " nombre_cliente = IF(TRIM(IFNULL(nombre_cliente,'')) = '', ?, nombre_cliente),"
                + " telefono = IF(TRIM(IFNULL(telefono,'')) = '', ?, telefono)"
                + " WHERE idresultado = ? AND idofertacliente >= 0")) {
            pst.setString(1, correo);
            pst.setString(2, correo);
            pst.setString(3, nombre.length() > 100 ? nombre.substring(0, 100) : nombre);
            pst.setString(4, telefono.length() > 12 ? telefono.substring(0, 12) : telefono);
            pst.setInt(5, ((Number) premio.get("idresultado")).intValue());
            return pst.executeUpdate() == 1;
        }
    }

    /**
     * El correo que el central tiene para un celular, solo si es uno solo. Con dos
     * correos distintos no hay como saber de quien es, y el premio lleva un codigo
     * canjeable.
     */
    private static String buscarCorreoPorTelefono(final Connection central, final String telefono)
            throws SQLException {
        if (telefono == null || !telefono.matches("3[0-9]{9}")) {
            return "";
        }
        String encontrado = "";
        try (PreparedStatement pst = central.prepareStatement(
                "SELECT LOWER(TRIM(email)) AS email FROM cliente WHERE telefono = ?"
                + " UNION SELECT LOWER(TRIM(email)) FROM cliente WHERE telefono_celular = ?")) {
            pst.setString(1, telefono);
            pst.setString(2, telefono);
            try (ResultSet rs = pst.executeQuery()) {
                while (rs.next()) {
                    final String email = rs.getString(1);
                    if (!correoDeCliente(email)) {
                        continue;
                    }
                    if (encontrado.length() > 0) {
                        return "";
                    }
                    encontrado = email;
                }
            }
        }
        return encontrado;
    }

    private static String texto(final Object valor) {
        return valor == null ? "" : valor.toString();
    }

    /**
     * True si la pantalla muestra un dato (correo, nombre o telefono) que en resultado_ruleta
     * todavia esta vacio. Esos datos vienen del pedido del central y, sin guardarlos, el
     * informe nocturno los muestra en blanco.
     */
    private static boolean faltaGuardar(final JSONObject premio) {
        return (correoValido(texto(premio.get("correo"))) && !correoValido(texto(premio.get("correo_guardado"))))
                || (texto(premio.get("telefono_guardado")).trim().length() == 0
                        && texto(premio.get("telefono")).trim().length() > 0)
                || (texto(premio.get("nombre_guardado")).trim().length() == 0
                        && texto(premio.get("nombre_cliente")).trim().length() > 0);
    }

    /** Un correo bien formado y que no sea el generico de una plataforma. */
    private static boolean correoDeCliente(final String correo) {
        return correoValido(correo) && !correo.trim().toLowerCase().endsWith("@rappi.com");
    }

    /**
     * Estado de un premio, para que la pantalla sepa que puede hacer con el.
     * Se calcula aqui y no en la pantalla para que la lista y el boton de
     * dispersar nunca discrepen sobre que es dispersable.
     */
    private static String calcularEstado(int idOfertaCliente, int idOferta, String correo,
            String fechaAviso, String motivoSospecha) {
        // -2 es un premio retenido a proposito: salio de una encuesta que se
        // lleno en masa cambiando el numero de pedido en el QR (ver
        // sql/2026_11_27_01_bloquear_premios_ruleta_encuesta_masiva.sql). Tiene
        // que leerse distinto de los entregados a mano: decir "ENTREGADO A MANO"
        // de algo que se bloqueo por sospecha haria creer que el premio salio.
        // El bloqueo en si no depende de esta etiqueta sino de que
        // marcarDispersion exija idofertacliente = 0.
        if (idOfertaCliente == -2) {
            return "BLOQUEADO POR REVISAR";
        }
        // Los demas negativos son la marca de los premios entregados a mano antes
        // de que existiera esta pantalla. Se distinguen de los que disperso el
        // sistema porque de esos no tenemos codigo ni fecha de aviso: mostrarlos
        // como DISPERSADO haria creer que la informacion esta, y esas columnas
        // estarian vacias sin explicacion.
        if (idOfertaCliente < 0) {
            return "ENTREGADO A MANO";
        }
        if (idOfertaCliente > 0) {
            // Oferta asignada pero sin fecha de aviso: el codigo existe y el cliente
            // no se entero. Pasa cuando el servidor de correo rechaza el envio, por
            // ejemplo si Gmail frena una tanda por ritmo. Se distingue para poder
            // reintentar solo esos, sin volver a asignar ofertas.
            if (fechaAviso == null || fechaAviso.trim().length() == 0) {
                return "FALTA AVISO";
            }
            return "DISPERSADO";
        }
        if (idOferta == 0) {
            return "SIN OFERTA";
        }
        // El premio salio de una encuesta que el vigilante marco como llenada en
        // masa. A PROPOSITO NO SE BLOQUEA: sigue siendo dispersable -confirmandolo
        // aparte, ver RuletaCtrl.dispersarPremios- y la decision es de quien oprime
        // el boton, que para eso ve el motivo al lado. Es la diferencia con
        // BLOQUEADO POR REVISAR, que si impide entregarlo.
        //
        // Se decidio asi porque la dispersion ya es manual -o sea que la marca
        // alcanza a un humano antes de que se mueva la plata- y porque hay casos
        // legitimos que caen en la regla: una familia, un pedido corregido varias
        // veces. Retener le quitaria la decision a esa persona y obligaria a
        // meterse a la base para soltarlo.
        //
        // Va despues de SIN OFERTA y antes de SIN CORREO: si no hay nada que
        // entregar, eso es lo primero que hay que saber.
        if (motivoSospecha != null && motivoSospecha.trim().length() > 0) {
            return "SOSPECHOSO";
        }
        if (!correoValido(correo)) {
            return "SIN CORREO";
        }
        return "PENDIENTE";
    }

    /**
     * El correo lo escribe el cliente a mano en el formulario de la ruleta, asi
     * que llegan errores de dedo, y cuando no lo escribe queda el texto
     * 'ENCUESTA-DIRECTA'. Se valida antes de dispersar para que esos no salgan a
     * rebotar: cada rebote golpea la reputacion de la cuenta de correo.
     * No pretende verificar que el buzon exista, solo descartar lo que ni siquiera
     * tiene forma de correo.
     */
    public static boolean correoValido(String correo) {
        if (correo == null) {
            return false;
        }
        String c = correo.trim();
        if (c.length() < 6 || c.length() > 200) {
            return false;
        }
        if (c.indexOf(' ') >= 0) {
            return false;
        }
        int arroba = c.indexOf('@');
        if (arroba <= 0 || arroba != c.lastIndexOf('@')) {
            return false;
        }
        String dominio = c.substring(arroba + 1);
        int punto = dominio.indexOf('.');
        return (punto > 0 && punto < dominio.length() - 1);
    }

    /**
     * Deja constancia de que un resultado de ruleta ya fue dispersado, guardando
     * a que oferta del cliente quedo amarrado, cuando y quien lo hizo.
     *
     * El idofertacliente cumple dos papeles a la vez: es el enlace para consultar
     * el codigo, el aviso y la redencion, y es la marca de dispersado. Al ser la
     * misma columna es imposible que las dos cosas queden en desacuerdo, que es
     * lo que pasaria con una bandera aparte.
     *
     * La condicion "AND idofertacliente = 0" es la que evita dispersar dos veces:
     * si dos personas aprietan el boton al mismo tiempo, la segunda actualizacion
     * no toca ninguna fila y el metodo devuelve false, asi que el llamador sabe
     * que no debe enviar el correo.
     *
     * @param idResultado     resultado de ruleta a marcar
     * @param idOfertaCliente oferta que se le asigno al cliente
     * @param usuario         quien ejecuto la dispersion
     * @return true si esta llamada fue la que lo marco
     */
    public static boolean marcarDispersion(final int idResultado, final int idOfertaCliente,
            final String usuario) {

        final String sql = "UPDATE resultado_ruleta SET idofertacliente = ?, fecha_dispersion = NOW(),"
                + " usuario_dispersion = ? WHERE idresultado = ? AND idofertacliente = 0";

        ConexionBaseDatos con = new ConexionBaseDatos();
        Connection con1 = null;
        try {
            con1 = con.obtenerConexionBDPrincipal();
            try (PreparedStatement pstmt = con1.prepareStatement(sql)) {
                pstmt.setInt(1, idOfertaCliente);
                pstmt.setString(2, usuario == null ? "" : usuario);
                pstmt.setInt(3, idResultado);
                return (pstmt.executeUpdate() == 1);
            }
        } catch (final Exception e) {
            System.out.println("Error al marcar dispersion del resultado " + idResultado + ": " + e.getMessage());
            e.printStackTrace();
            return (false);
        } finally {
            try { if (con1 != null) { con1.close(); } } catch (final Exception e1) { }
        }
    }

    /** Lo que quedo despues de corregir el correo de un premio. */
    public static class CorreoCorregido {
        public boolean ok = false;
        public String mensaje = "";
        /** true si ademas se le puso el correo a la ficha del cliente. */
        public boolean tocoCliente = false;
    }

    /**
     * Corrige el correo con el que se le va a avisar al cliente de su premio.
     *
     * Escribe SIEMPRE en resultado_ruleta.correo, que es de donde lee la pantalla de
     * dispersion: ese es el correo que el cliente tecleo al jugar y es el que manda en
     * la consulta, asi que corregirlo en la pantalla de Clientes no cambiaba nada.
     *
     * A la ficha del cliente (cliente.email) solo se le escribe cuando esta VACIA o no
     * tiene formato de correo. No se pisa un correo bueno: esa ficha puede ser de
     * alguien que ademas hizo otros pedidos, y una correccion hecha para un premio no
     * tiene por que cambiarle su registro oficial.
     *
     * @param idResultado el premio que se esta corrigiendo
     * @param correo      el correo nuevo, ya validado por quien llama
     */
    public static CorreoCorregido corregirCorreo(final int idResultado, final String correo) {

        final CorreoCorregido r = new CorreoCorregido();
        final ConexionBaseDatos con = new ConexionBaseDatos();
        Connection con1 = null;
        try {
            con1 = con.obtenerConexionBDPrincipal();

            try (PreparedStatement pst = con1.prepareStatement(
                    "UPDATE resultado_ruleta SET correo = ? WHERE idresultado = ?")) {
                pst.setString(1, correo);
                pst.setInt(2, idResultado);
                if (pst.executeUpdate() != 1) {
                    r.mensaje = "No se encontro el premio " + idResultado + ".";
                    return (r);
                }
            }

            //El cliente del pedido, con la misma regla de la consulta de dispersion: un
            //solo pedido, elegido por llave primaria y acotado a 15 dias.
            int idCliente = 0;
            try (PreparedStatement pst = con1.prepareStatement(
                    "SELECT IFNULL(p.idcliente,0) AS idcliente FROM resultado_ruleta r"
                    + " LEFT JOIN pedido p ON p.idpedido = ("
                    + "   SELECT p2.idpedido FROM pedido p2"
                    + "    WHERE p2.numposheader = r.idpedido AND p2.idtienda = r.idtienda"
                    + "      AND p2.fechapedido BETWEEN DATE_SUB(DATE(r.fecha), INTERVAL 15 DAY) AND DATE(r.fecha)"
                    + "    ORDER BY p2.fechapedido DESC, p2.idpedido DESC LIMIT 1)"
                    + " WHERE r.idresultado = ?")) {
                pst.setInt(1, idResultado);
                try (ResultSet rs = pst.executeQuery()) {
                    if (rs.next()) {
                        idCliente = rs.getInt("idcliente");
                    }
                }
            }

            if (idCliente > 1) {
                try (PreparedStatement pst = con1.prepareStatement(
                        "UPDATE cliente SET email = ? WHERE idcliente = ?"
                        + " AND (email IS NULL OR TRIM(email) = '' OR email NOT LIKE '%_@_%._%')")) {
                    pst.setString(1, correo);
                    pst.setInt(2, idCliente);
                    r.tocoCliente = (pst.executeUpdate() == 1);
                }
            }

            r.ok = true;
            r.mensaje = r.tocoCliente
                    ? "Correo corregido. Tambien se le puso a la ficha del cliente, que no tenia uno valido."
                    : "Correo corregido para este premio. La ficha del cliente se dejo como estaba.";
            return (r);

        } catch (final Exception e) {
            System.out.println("No se pudo corregir el correo del premio " + idResultado + ": "
                    + e.toString());
            r.mensaje = "No se pudo guardar el correo.";
            return (r);
        } finally {
            try { if (con1 != null) { con1.close(); } } catch (final Exception e1) { }
        }
    }

    /**
     * Busca el cliente activo que tenga ese telefono.
     *
     * Se elige el de idcliente mas alto, es decir el mas reciente, porque un mismo
     * telefono puede tener varios clientes y hay que quedarse con uno de forma
     * determinista: si se dejara al azar, dos dispersiones del mismo premio
     * podrian amarrar la oferta a clientes distintos.
     *
     * Se busca por telefono y no por correo a proposito: en cliente hay 30.300
     * correos repetidos, uno de ellos 37.974 veces (integration@rappi.com), asi
     * que el correo no identifica a nadie.
     *
     * @param telefono telefono a buscar
     * @return el idcliente, o 0 si no existe
     */
    public static int buscarClientePorTelefono(final String telefono) {

        if (telefono == null || telefono.trim().length() < 7) {
            return (0);
        }

        final String sql = "SELECT MAX(idcliente) AS idcliente FROM cliente"
                + " WHERE telefono = ? AND activo = 1";

        ConexionBaseDatos con = new ConexionBaseDatos();
        Connection con1 = null;
        try {
            con1 = con.obtenerConexionBDPrincipal();
            try (PreparedStatement pstmt = con1.prepareStatement(sql)) {
                pstmt.setString(1, telefono.trim());
                try (ResultSet rs = pstmt.executeQuery()) {
                    if (rs.next()) {
                        return (rs.getInt("idcliente"));
                    }
                }
            }
        } catch (final Exception e) {
            System.out.println("Error al buscar cliente por telefono: " + e.getMessage());
            e.printStackTrace();
        } finally {
            try { if (con1 != null) { con1.close(); } } catch (final Exception e1) { }
        }
        return (0);
    }
}
