package capaDAOCC;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import org.apache.log4j.Logger;

import conexionCC.ConexionBaseDatos;

/**
 * Registro que deja el POS cuando la campana 15 minutos aplico a un pedido de
 * punto de venta, en el momento exacto en que se envia a cocina. Es la fuente
 * para el job de deteccion de incumplimientos en Servicios y para la hora que
 * se reimprime en la factura si hace falta.
 *
 * Insercion best-effort desde el POS: si esta llamada falla, el pedido queda
 * marcado solo localmente y no entra a la cola central de revision. Riesgo
 * aceptado, es herramienta de soporte, no la venta misma.
 */
public class Campana15MinAplicadoDAO {

	public static boolean registrar(int idPedidoTienda, int idTienda, int idCampana, String fechaHoraInicio,
			double valorBasePizza, String nombreCliente, String celularCliente) {
		Logger logger = Logger.getLogger("log_file");
		ConexionBaseDatos con = new ConexionBaseDatos();
		Connection con1 = con.obtenerConexionBDPrincipal();
		boolean ok = false;
		try {
			PreparedStatement pst = con1.prepareStatement("insert into campana_15min_aplicado (idpedidotienda,"
					+ " idtienda, idcampana, fecha_hora_inicio, valor_base_pizza, nombre_cliente, celular_cliente)"
					+ " values (?,?,?,?,?,?,?)"
					+ " on duplicate key update fecha_hora_inicio = values(fecha_hora_inicio),"
					+ " valor_base_pizza = values(valor_base_pizza), nombre_cliente = values(nombre_cliente),"
					+ " celular_cliente = values(celular_cliente)");
			pst.setInt(1, idPedidoTienda);
			pst.setInt(2, idTienda);
			pst.setInt(3, idCampana);
			pst.setString(4, fechaHoraInicio);
			pst.setDouble(5, valorBasePizza);
			pst.setString(6, nombreCliente == null ? "" : nombreCliente);
			pst.setString(7, celularCliente == null ? "" : celularCliente);
			pst.executeUpdate();
			pst.close();
			con1.close();
			ok = true;
			logger.info("Campana15MinAplicadoDAO.registrar pedido=" + idPedidoTienda + " tienda=" + idTienda
					+ " inicio=" + fechaHoraInicio + " valor=" + valorBasePizza);
		} catch (Exception e) {
			logger.error("registrar: " + e.toString());
			try {
				con1.close();
			} catch (Exception e1) {
			}
		}
		return (ok);
	}

	/** Completa la forma de pago cuando se cierra el pago del pedido, mas tarde en el flujo. */
	public static boolean registrarFormaPago(int idPedidoTienda, int idTienda, boolean esMedioVirtual) {
		Logger logger = Logger.getLogger("log_file");
		ConexionBaseDatos con = new ConexionBaseDatos();
		Connection con1 = con.obtenerConexionBDPrincipal();
		boolean ok = false;
		try {
			PreparedStatement pst = con1.prepareStatement("update campana_15min_aplicado set"
					+ " idformapago_virtual = ? where idpedidotienda = ? and idtienda = ?");
			pst.setString(1, esMedioVirtual ? "S" : "N");
			pst.setInt(2, idPedidoTienda);
			pst.setInt(3, idTienda);
			int filas = pst.executeUpdate();
			pst.close();
			con1.close();
			ok = filas > 0;
		} catch (Exception e) {
			logger.error("registrarFormaPago: " + e.toString());
			try {
				con1.close();
			} catch (Exception e1) {
			}
		}
		return (ok);
	}

	public static class Aplicado {
		public int idPedidoTienda = 0;

		public int idTienda = 0;

		public int idCampana = 0;

		public String fechaHoraInicio = "";

		public double valorBasePizza = 0;

		public String idFormaPagoVirtual = "";

		public String estadoCumplido = "";
	}

	/** Pedidos con campana aplicada, vencidos y aun sin evaluar. Lo usa el job de Servicios. */
	public static java.util.ArrayList<Aplicado> obtenerVencidosSinEvaluar(int minutosPromesa) {
		Logger logger = Logger.getLogger("log_file");
		ConexionBaseDatos con = new ConexionBaseDatos();
		Connection con1 = con.obtenerConexionBDPrincipal();
		java.util.ArrayList<Aplicado> lista = new java.util.ArrayList<>();
		try {
			PreparedStatement pst = con1.prepareStatement("select * from campana_15min_aplicado"
					+ " where estado_cumplido is null and timestampdiff(minute, fecha_hora_inicio, now()) > ?");
			pst.setInt(1, minutosPromesa);
			ResultSet rs = pst.executeQuery();
			while (rs.next()) {
				Aplicado a = new Aplicado();
				a.idPedidoTienda = rs.getInt("idpedidotienda");
				a.idTienda = rs.getInt("idtienda");
				a.idCampana = rs.getInt("idcampana");
				a.fechaHoraInicio = rs.getString("fecha_hora_inicio");
				a.valorBasePizza = rs.getDouble("valor_base_pizza");
				a.idFormaPagoVirtual = rs.getString("idformapago_virtual") == null ? ""
						: rs.getString("idformapago_virtual");
				a.estadoCumplido = rs.getString("estado_cumplido") == null ? "" : rs.getString("estado_cumplido");
				lista.add(a);
			}
			rs.close();
			pst.close();
			con1.close();
		} catch (Exception e) {
			logger.error("obtenerVencidosSinEvaluar: " + e.toString());
			try {
				con1.close();
			} catch (Exception e1) {
			}
		}
		return (lista);
	}

	public static void marcarEvaluado(int idPedidoTienda, int idTienda, boolean cumplido) {
		Logger logger = Logger.getLogger("log_file");
		ConexionBaseDatos con = new ConexionBaseDatos();
		Connection con1 = con.obtenerConexionBDPrincipal();
		try {
			PreparedStatement pst = con1.prepareStatement(
					"update campana_15min_aplicado set estado_cumplido = ? where idpedidotienda = ? and idtienda = ?");
			pst.setString(1, cumplido ? "S" : "N");
			pst.setInt(2, idPedidoTienda);
			pst.setInt(3, idTienda);
			pst.executeUpdate();
			pst.close();
			con1.close();
		} catch (Exception e) {
			logger.error("marcarEvaluado: " + e.toString());
			try {
				con1.close();
			} catch (Exception e1) {
			}
		}
	}

	public static class ProyectadoPedido {
		public int idPedidoTienda = 0;

		public int idTienda = 0;

		public String nombreTienda = "";

		public String hosbd = "";

		public String fechaHoraInicio = "";

		public String horaInicio = "";

		public String horaLimite = "";

		public String nombreCliente = "";

		public String celularCliente = "";

		public double valorBasePizza = 0;

		public int minutosPromesa = 15;

		public int minutosTranscurridos = 0;

		public int minutosHornoProyectado = 8;

		public int minutosProyectados = 0;

		public String tipoPedido = "";

		public String estadoTienda = "";

		public String estadoCategoria = "SIN_CONEXION";

		public String nivelAlerta = "EN_TIEMPO";

		public String estadoCumplido = "";
	}

	/**
	 * Proyectado en vivo de pedidos de hoy con 15 Minutos o Gratis:
	 * lee campana_15min_aplicado de hoy y consulta en paralelo el estado actual en cada tienda
	 * (En Cocina -> suma +8 min de horno; Pendiente Entregar -> tiempo real; Entregado -> cerrado).
	 */
	public static ArrayList<ProyectadoPedido> obtenerProyectadoHoy() {
		Logger logger = Logger.getLogger("log_file");
		ConexionBaseDatos con = new ConexionBaseDatos();
		Connection con1 = con.obtenerConexionBDPrincipal();
		ArrayList<ProyectadoPedido> lista = new ArrayList<>();
		if (con1 == null) {
			return lista;
		}
		try {
			String sql = "select a.idpedidotienda, a.idtienda, coalesce(t.nombre, '') as nombretienda,"
					+ " coalesce(t.hosbd, '') as hosbd, a.fecha_hora_inicio,"
					+ " date_format(a.fecha_hora_inicio, '%H:%i:%s') as hora_inicio,"
					+ " date_format(date_add(a.fecha_hora_inicio, interval c.minutos_promesa minute), '%H:%i:%s') as hora_limite,"
					+ " a.nombre_cliente, a.celular_cliente, a.valor_base_pizza,"
					+ " c.minutos_promesa, timestampdiff(minute, a.fecha_hora_inicio, now()) as min_trans,"
					+ " coalesce(a.estado_cumplido, '') as estado_cumplido"
					+ " from campana_15min_aplicado a"
					+ " join campana_15min_config c on c.idcampana = a.idcampana"
					+ " left join tienda t on t.idtienda = a.idtienda"
					+ " where date(a.fecha_hora_inicio) = curdate()"
					+ " order by a.fecha_hora_inicio desc";
			PreparedStatement pst = con1.prepareStatement(sql);
			ResultSet rs = pst.executeQuery();
			Map<Integer, List<ProyectadoPedido>> porTienda = new HashMap<>();
			while (rs.next()) {
				ProyectadoPedido p = new ProyectadoPedido();
				p.idPedidoTienda = rs.getInt("idpedidotienda");
				p.idTienda = rs.getInt("idtienda");
				p.nombreTienda = rs.getString("nombretienda");
				p.hosbd = rs.getString("hosbd");
				p.fechaHoraInicio = rs.getString("fecha_hora_inicio");
				p.horaInicio = rs.getString("hora_inicio") == null ? "" : rs.getString("hora_inicio");
				p.horaLimite = rs.getString("hora_limite") == null ? "" : rs.getString("hora_limite");
				p.nombreCliente = rs.getString("nombre_cliente") == null ? "" : rs.getString("nombre_cliente");
				p.celularCliente = rs.getString("celular_cliente") == null ? "" : rs.getString("celular_cliente");
				p.valorBasePizza = rs.getDouble("valor_base_pizza");
				p.minutosPromesa = rs.getInt("minutos_promesa") > 0 ? rs.getInt("minutos_promesa") : 15;
				p.minutosTranscurridos = Math.max(0, rs.getInt("min_trans"));
				p.estadoCumplido = rs.getString("estado_cumplido");
				lista.add(p);
				porTienda.computeIfAbsent(p.idTienda, k -> new ArrayList<>()).add(p);
			}
			rs.close();
			pst.close();
			con1.close();

			if (!porTienda.isEmpty()) {
				ExecutorService pool = Executors.newFixedThreadPool(Math.min(porTienda.size(), 8));
				List<Callable<Void>> tareas = new ArrayList<>();
				for (List<ProyectadoPedido> grupo : porTienda.values()) {
					tareas.add(() -> {
						consultarEstadoEnTienda(grupo);
						return null;
					});
				}
				pool.invokeAll(tareas, 4, TimeUnit.SECONDS);
				pool.shutdownNow();
			}

			for (ProyectadoPedido p : lista) {
				calcularProyeccion(p);
			}
		} catch (Exception e) {
			logger.error("obtenerProyectadoHoy: " + e.toString());
			try {
				con1.close();
			} catch (Exception ignored) {
			}
		}
		return lista;
	}

	private static void consultarEstadoEnTienda(List<ProyectadoPedido> pedidosTienda) {
		if (pedidosTienda == null || pedidosTienda.isEmpty()) {
			return;
		}
		String hosbd = pedidosTienda.get(0).hosbd;
		if (hosbd == null || hosbd.trim().isEmpty()) {
			return;
		}
		StringBuilder inClause = new StringBuilder();
		Map<Integer, ProyectadoPedido> mapa = new HashMap<>();
		for (int i = 0; i < pedidosTienda.size(); i++) {
			ProyectadoPedido p = pedidosTienda.get(i);
			if (i > 0) {
				inClause.append(",");
			}
			inClause.append(p.idPedidoTienda);
			mapa.put(p.idPedidoTienda, p);
		}
		Connection conTienda = null;
		try {
			conTienda = new ConexionBaseDatos().obtenerConexionBDTiendaRemota(hosbd.trim());
			if (conTienda == null) {
				return;
			}
			String sql = "select p.idpedidotienda, coalesce(e.descripcion, '') as desc_estado,"
					+ " coalesce(e.estado_cocina, 0) as estado_cocina,"
					+ " coalesce(e.estado_final, 0) as estado_final,"
					+ " coalesce(tp.descripcion, '') as tipo_pedido"
					+ " from pedido p"
					+ " left join estado e on e.idestado = p.idestado"
					+ " left join tipo_pedido tp on tp.idtipopedido = p.idtipopedido"
					+ " where p.idpedidotienda in (" + inClause.toString() + ")";
			try (PreparedStatement pst = conTienda.prepareStatement(sql)) {
				pst.setQueryTimeout(3);
				try (ResultSet rs = pst.executeQuery()) {
					while (rs.next()) {
						ProyectadoPedido target = mapa.get(rs.getInt("idpedidotienda"));
						if (target != null) {
							target.estadoTienda = rs.getString("desc_estado");
							target.tipoPedido = rs.getString("tipo_pedido");
							int esCocina = rs.getInt("estado_cocina");
							int esFinal = rs.getInt("estado_final");
							if (esFinal == 1) {
								target.estadoCategoria = "ENTREGADO";
							} else if (esCocina == 1) {
								target.estadoCategoria = "EN_COCINA";
							} else {
								target.estadoCategoria = "PENDIENTE_ENTREGAR";
							}
						}
					}
				}
			}
		} catch (Exception ignored) {
		} finally {
			if (conTienda != null) {
				try {
					conTienda.close();
				} catch (Exception ignored) {
				}
			}
		}
	}

	private static void calcularProyeccion(ProyectadoPedido p) {
		if ("ENTREGADO".equals(p.estadoCategoria)) {
			p.minutosHornoProyectado = 0;
			p.minutosProyectados = p.minutosTranscurridos;
			p.nivelAlerta = (p.minutosTranscurridos > p.minutosPromesa || "N".equalsIgnoreCase(p.estadoCumplido))
					? "VENCIDO"
					: "ENTREGADO";
			return;
		}
		if ("EN_COCINA".equals(p.estadoCategoria) || "SIN_CONEXION".equals(p.estadoCategoria)) {
			p.minutosHornoProyectado = 8;
			p.minutosProyectados = p.minutosTranscurridos + 8;
		} else {
			p.minutosHornoProyectado = 0;
			p.minutosProyectados = p.minutosTranscurridos;
		}
		if (p.minutosTranscurridos > p.minutosPromesa || p.minutosProyectados > p.minutosPromesa) {
			p.nivelAlerta = "VENCIDO";
		} else if (p.minutosProyectados >= (p.minutosPromesa - 3)) {
			p.nivelAlerta = "PELIGRO";
		} else {
			p.nivelAlerta = "EN_TIEMPO";
		}
	}
}
