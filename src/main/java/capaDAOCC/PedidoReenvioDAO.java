package capaDAOCC;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;

import org.apache.log4j.Logger;

import conexionCC.ConexionBaseDatos;

/**
 * Bitacora de reenvios de pedido, y la regla de cuando hay que pedirle al asesor
 * que explique por que esta reenviando.
 *
 * POR QUE EXISTE
 *
 * Un reenvio no dejaba rastro: `pedido.usuarioreenvio` es UNA columna que se
 * sobrescribe con el ultimo que reenvio, asi que un pedido reenviado tres veces
 * solo guarda el nombre del ultimo. Lo unico que avisaba era un correo quemado a
 * un Gmail personal que disparaba en el 93,6% de los reenvios: nadie lo miraba.
 *
 * Medido el 2026-11-29 sobre el 1-sep al 28-nov: 112 pedidos de pago virtual se
 * reenviaron a la tienda sin pago ($7.211.430) y 109 de ellos no tienen un solo
 * evento en log_evento_wompi ($7.043.680), pero la tienda los cerro como
 * PAG-VIRTUAL. El central no puede saber si esa plata se recogio de otra forma:
 * por eso se le pregunta al asesor, y por eso la respuesta se guarda.
 */
public class PedidoReenvioDAO {

	/** La forma de pago virtual, tal como la reconoce la tienda. */
	public static final int FORMA_PAGO_VIRTUAL = 4;

	/**
	 * Lo que se le muestra al asesor cuando hay que pedirle la explicacion.
	 *
	 * Vive aqui y no en la pantalla porque lo usan dos caminos distintos:
	 * ReenvioExigeExplicacion (que es el que de verdad pregunta, antes de mandar
	 * nada) y PedidoCtrl cuando rechaza un reenvio que llego sin explicacion.
	 * Si cambia el texto, cambia en los dos.
	 */
	public static final String MENSAJE_EXPLICACION = "Este pedido tiene pago virtual y todavia no registra el pago. "
			+ "Para enviarlo a la tienda escriba por que lo esta reenviando.";

	/**
	 * Lo que se sabe de un pedido justo antes de reenviarlo.
	 *
	 * Se arma UNA vez y se usa para las dos cosas -decidir si se pide explicacion
	 * y escribir la bitacora- para no consultar lo mismo dos veces ni arriesgar
	 * que entre una consulta y otra el pedido cambie de estado.
	 */
	public static class Estado {
		public int idTienda = 0;
		public boolean pagado = false;
		public double valor = 0;
		public String idLink = "";
	}

	/**
	 * Lee de una sola vez lo que hace falta saber del pedido.
	 *
	 * OJO: aqui NO se decide si es pago virtual. Eso lo dice la forma de pago que
	 * el asesor esta APLICANDO en el reenvio (parametro idformapago, homologado a
	 * la tienda), no la que tiene guardada el pedido, porque son cosas distintas:
	 * si el asesor esta cambiando el pedido a efectivo, ya no hay nada que
	 * explicar. Es el mismo criterio del correo viejo, que miraba
	 * `idformapagotienda == 4` en finalizarPedidoReenvioPOSPM.
	 */
	public static Estado obtenerEstado(final int idPedido) {
		final Logger logger = Logger.getLogger("log_file");
		final Estado estado = new Estado();
		final ConexionBaseDatos con = new ConexionBaseDatos();
		Connection con1 = null;
		try {
			con1 = con.obtenerConexionBDPrincipal();
			final String consulta = "SELECT p.idtienda, p.total_neto, IFNULL(p.idlink,'') AS idlink,"
					+ " (p.fechapagovirtual IS NOT NULL) AS pagado"
					+ " FROM pedido p WHERE p.idpedido = ?";
			final PreparedStatement pst = con1.prepareStatement(consulta);
			pst.setInt(1, idPedido);
			final ResultSet rs = pst.executeQuery();
			if (rs.next()) {
				estado.idTienda = rs.getInt("idtienda");
				estado.valor = rs.getDouble("total_neto");
				estado.idLink = rs.getString("idlink") == null ? "" : rs.getString("idlink");
				estado.pagado = rs.getInt("pagado") == 1;
			}
			rs.close();
			pst.close();
			con1.close();
		} catch (final Exception e) {
			logger.error("PedidoReenvioDAO.obtenerEstado: " + e.toString());
			cerrar(con1);
		}
		return (estado);
	}

	/**
	 * Si hay que exigirle una explicacion al asesor antes de dejar pasar el reenvio.
	 *
	 * Solo cuando las tres cosas se dan juntas: va a la tienda, la forma de pago
	 * que se aplica es la virtual y el pedido no esta pago. Es el unico caso donde
	 * el pedido sale a producirse sin que exista el dinero, y es el que vale la
	 * pena preguntar.
	 *
	 * Preguntar en TODO reenvio seria preguntar 6 veces al dia (519 en tres meses)
	 * y a las dos semanas las respuestas serian "ok" y "ya". Asi son 1,2 al dia.
	 */
	public static boolean exigeExplicacion(final Estado estado, final boolean enviarTienda,
			final int idFormaPagoTienda) {
		return (enviarTienda && idFormaPagoTienda == FORMA_PAGO_VIRTUAL && !estado.pagado);
	}

	/**
	 * Deja el reenvio en la bitacora. Nunca lanza: si la bitacora falla, el pedido
	 * igual tiene que poder salir; se registra en el log y se sigue.
	 */
	public static void registrar(final int idPedido, final Estado estado, final String usuario,
			final boolean enviarTienda, final int idFormaPagoTienda, final String explicacion) {
		final Logger logger = Logger.getLogger("log_file");
		final ConexionBaseDatos con = new ConexionBaseDatos();
		Connection con1 = null;
		try {
			con1 = con.obtenerConexionBDPrincipal();
			final String insertar = "INSERT INTO pedido_reenvio (idpedido, idtienda, usuario, envio_tienda,"
					+ " pago_virtual, pagado_al_reenvio, valor, idlink, explicacion)"
					+ " VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
			final PreparedStatement pst = con1.prepareStatement(insertar);
			pst.setInt(1, idPedido);
			pst.setInt(2, estado.idTienda);
			pst.setString(3, usuario == null ? "" : usuario.trim());
			pst.setString(4, enviarTienda ? "S" : "N");
			pst.setString(5, idFormaPagoTienda == FORMA_PAGO_VIRTUAL ? "S" : "N");
			pst.setString(6, estado.pagado ? "S" : "N");
			pst.setDouble(7, estado.valor);
			pst.setString(8, estado.idLink);
			pst.setString(9, recortar(explicacion));
			pst.executeUpdate();
			pst.close();
			con1.close();
		} catch (final Exception e) {
			logger.error("PedidoReenvioDAO.registrar pedido " + idPedido + ": " + e.toString());
			cerrar(con1);
		}
	}

	/** La columna es varchar(500): se recorta aqui y no se deja reventar el insert. */
	private static String recortar(final String texto) {
		if (texto == null) {
			return ("");
		}
		final String limpio = texto.trim();
		return (limpio.length() > 500 ? limpio.substring(0, 500) : limpio);
	}

	private static void cerrar(final Connection con1) {
		try {
			if (con1 != null && !con1.isClosed()) {
				con1.close();
			}
		} catch (final Exception e) {
		}
	}
}
