package capaDAOCC;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;

import conexionCC.ConexionBaseDatos;

/**
 * Los pedidos de hoy de un telefono, para el servicio de voz /api/voz/v1/estado-pedido.
 *
 * POR QUE NO SE REUSO LO QUE HABIA
 *
 * La logica del bot de WhatsApp (`PedidoCtrl.obtenerMensajePedidoBOTCRM`) usa DOS consultas con
 * criterios DISTINTOS, y por eso le miente al cliente:
 *
 *   `validarTelefonoPedido` (la que cuenta) ..... solo `cliente.telefono`, y solo
 *                                                 `idestadopedido = 2` (Finalizado)
 *   `ConsultaPedido` (la que trae el pedido) .... `telefono` O `telefono_celular`, cualquier estado
 *
 * Como la que manda es la que cuenta, un pedido que todavia esta "En curso" da cero, y la
 * respuesta es "para el dia de hoy no hay ningun pedido registrado con este numero". Es
 * exactamente el momento en que la gente llama a preguntar. Lo mismo le pasa a quien tenga el
 * numero guardado en `telefono_celular`.
 *
 * Aqui hay UNA sola consulta: un criterio, una lista. Si hay dos pedidos devuelve los dos, en vez
 * de rendirse con "hay mas de un pedido".
 *
 * Ademas va con consulta preparada. Las dos viejas pegan el telefono al SQL.
 */
public final class VozEstadoPedidoDAO {

	private VozEstadoPedidoDAO() {
	}

	/** Un pedido de hoy, con lo que el agente necesita decir en voz alta. */
	public static final class PedidoDeHoy {
		public int idPedido;
		public int numeroEnTienda;
		public int idTienda;
		public String tienda = "";
		public String urlTienda = "";
		public String estadoCentral = "";
		public int idEstadoCentral;
		public String nombreCliente = "";
		public String direccion = "";
		public String horaIngreso = "";
		public String horaDespacho = "";
		public String horaPagoVirtual = "";
		public double minutosPrometidos;
		public int idFormaPago;

		public boolean esPagoVirtual() {
			return (this.idFormaPago == 4);
		}

		public boolean estaPagado() {
			return (this.horaPagoVirtual != null && this.horaPagoVirtual.trim().length() > 0
					&& !"null".equalsIgnoreCase(this.horaPagoVirtual.trim()));
		}
	}

	/**
	 * Los pedidos de HOY de ese telefono, del mas reciente al mas viejo.
	 *
	 * Busca en `telefono` y en `telefono_celular`, y NO filtra por estado: un pedido en curso, uno
	 * despachado y uno cancelado son tres respuestas distintas que el cliente tiene derecho a oir.
	 * La forma de pago sale por subconsulta y no por join, porque un pedido puede tener varias y
	 * el join lo duplicaria.
	 */
	public static ArrayList<PedidoDeHoy> pedidosDeHoy(final String telefono) {
		final ArrayList<PedidoDeHoy> pedidos = new ArrayList<PedidoDeHoy>();
		final String tel = (telefono == null) ? "" : telefono.trim();
		if (tel.length() == 0) {
			return (pedidos);
		}
		final ConexionBaseDatos con = new ConexionBaseDatos();
		Connection con1 = null;
		try {
			con1 = con.obtenerConexionBDPrincipal();
			if (con1 == null) {
				return (pedidos);
			}
			final String consulta = "select a.idpedido, a.numposheader, a.idtienda,"
					+ " b.nombre nombretienda, b.url urltienda,"
					+ " a.idestadopedido, d.descripcion estadocentral,"
					+ " c.nombre, c.apellido, c.direccion,"
					+ " a.fechainsercion, a.fechafinalizacion, a.fechapagovirtual, a.tiempopedido,"
					+ " (select min(pf.idforma_pago) from pedido_forma_pago pf where pf.idpedido = a.idpedido) idformapago"
					+ " from pedido a"
					+ " join cliente c on c.idcliente = a.idcliente"
					+ " left join tienda b on b.idtienda = a.idtienda"
					+ " left join estado_pedido d on d.idestadopedido = a.idestadopedido"
					+ " where a.fechapedido = CURDATE()"
					+ "   and (c.telefono = ? or c.telefono_celular = ?)"
					+ " order by a.idpedido desc";
			final PreparedStatement ps = con1.prepareStatement(consulta);
			try {
				ps.setString(1, tel);
				ps.setString(2, tel);
				final ResultSet rs = ps.executeQuery();
				try {
					while (rs.next()) {
						final PedidoDeHoy p = new PedidoDeHoy();
						p.idPedido = rs.getInt("idpedido");
						p.numeroEnTienda = rs.getInt("numposheader");
						p.idTienda = rs.getInt("idtienda");
						p.tienda = texto(rs.getString("nombretienda"));
						p.urlTienda = texto(rs.getString("urltienda"));
						p.idEstadoCentral = rs.getInt("idestadopedido");
						p.estadoCentral = texto(rs.getString("estadocentral"));
						p.nombreCliente = (texto(rs.getString("nombre")) + " " + texto(rs.getString("apellido"))).trim();
						p.direccion = texto(rs.getString("direccion"));
						p.horaIngreso = texto(rs.getString("fechainsercion"));
						p.horaDespacho = texto(rs.getString("fechafinalizacion"));
						p.horaPagoVirtual = texto(rs.getString("fechapagovirtual"));
						p.minutosPrometidos = rs.getDouble("tiempopedido");
						p.idFormaPago = rs.getInt("idformapago");
						pedidos.add(p);
					}
				} finally {
					rs.close();
				}
			} finally {
				ps.close();
			}
		} catch (final Exception e) {
			System.out.println("VozEstadoPedidoDAO.pedidosDeHoy: " + e);
		} finally {
			if (con1 != null) {
				try {
					con1.close();
				} catch (final Exception e) {
					//sin importancia
				}
			}
		}
		return (pedidos);
	}

	private static String texto(final String valor) {
		return ((valor == null) ? "" : valor.trim());
	}
}
