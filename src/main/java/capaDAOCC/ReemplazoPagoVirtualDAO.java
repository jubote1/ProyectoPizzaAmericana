package capaDAOCC;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Timestamp;
import java.text.NumberFormat;
import java.util.LinkedHashSet;
import java.util.Locale;

import org.apache.log4j.Logger;

import conexionCC.ConexionBaseDatos;

/**
 * Validacion y registro atomico de reemplazos de Pago Virtual ya realizado en otro pedido
 * (por ejemplo, cuando el pedido pagado por Wompi se fue a una tienda equivocada y se
 * recrea en la tienda correcta sin generar un nuevo link de pago).
 */
public final class ReemplazoPagoVirtualDAO {

	private static final Logger LOGGER = Logger.getLogger("log_file");
	private static final int MAX_DIAS_ANTIGUEDAD = 2;

	private ReemplazoPagoVirtualDAO() {
	}

	public static class ResultadoValidacion {
		public boolean valido = false;
		public String mensaje = "";
		public int idPedidoOrigen = 0;
		public int idTiendaOrigen = 0;
		public String nombreTiendaOrigen = "";
		public String nombreClienteOrigen = "";
		public double valorOrigen = 0.0;
		public String idLinkOrigen = "";
		public Timestamp fechaPagoVirtual = null;
		public String tipoPago = "";
		public int idEstadoOrigen = 0;
	}

	public static ResultadoValidacion validarOrigen(Connection conExterna, int idPedidoOrigen,
			double montoNuevo, int idPedidoNuevoOpcional) {
		ResultadoValidacion res = new ResultadoValidacion();
		res.idPedidoOrigen = idPedidoOrigen;

		if (idPedidoOrigen <= 0) {
			res.mensaje = "Debe ingresar un número de pedido origen válido.";
			return res;
		}
		if (idPedidoNuevoOpcional > 0 && idPedidoOrigen == idPedidoNuevoOpcional) {
			res.mensaje = "El pedido origen no puede ser el mismo pedido que se está despachando.";
			return res;
		}

		Connection con = conExterna;
		boolean cerrarAlSalir = false;
		try {
			if (con == null || con.isClosed()) {
				con = new ConexionBaseDatos().obtenerConexionBDPrincipal();
				cerrarAlSalir = true;
			}
			if (con == null) {
				res.mensaje = "Sin conexión a la base de datos central.";
				return res;
			}

			// 1. Leer pedido origen
			String sqlPed = "SELECT p.idpedido, p.idtienda, IFNULL(t.nombre, '') AS tienda, "
					+ "CONCAT(IFNULL(c.nombre,''), ' ', IFNULL(c.apellido,'')) AS cliente, "
					+ "p.total_neto, p.fechapedido, IFNULL(p.idlink, '') AS idlink, "
					+ "p.fechapagovirtual, IFNULL(p.tipopago, '') AS tipopago, p.idestadopedido, "
					+ "DATEDIFF(CURDATE(), p.fechapedido) AS dias_antiguedad "
					+ "FROM pizzaamericana.pedido p "
					+ "LEFT JOIN pizzaamericana.tienda t ON t.idtienda = p.idtienda "
					+ "LEFT JOIN pizzaamericana.cliente c ON c.idcliente = p.idcliente "
					+ "WHERE p.idpedido = ? LIMIT 1";
			int diasAntiguedad = 999;
			try (PreparedStatement ps = con.prepareStatement(sqlPed)) {
				ps.setInt(1, idPedidoOrigen);
				try (ResultSet rs = ps.executeQuery()) {
					if (!rs.next()) {
						res.mensaje = "No existe el pedido #" + idPedidoOrigen + " en el sistema.";
						return res;
					}
					res.idTiendaOrigen = rs.getInt("idtienda");
					res.nombreTiendaOrigen = rs.getString("tienda") != null ? rs.getString("tienda").trim() : "";
					res.nombreClienteOrigen = rs.getString("cliente") != null ? rs.getString("cliente").trim() : "";
					res.valorOrigen = rs.getDouble("total_neto");
					res.idLinkOrigen = rs.getString("idlink") != null ? rs.getString("idlink").trim() : "";
					res.fechaPagoVirtual = rs.getTimestamp("fechapagovirtual");
					res.tipoPago = rs.getString("tipopago") != null ? rs.getString("tipopago").trim() : "";
					res.idEstadoOrigen = rs.getInt("idestadopedido");
					diasAntiguedad = rs.getInt("dias_antiguedad");
				}
			}

			if (diasAntiguedad > MAX_DIAS_ANTIGUEDAD || diasAntiguedad < -1) {
				res.mensaje = "El pedido #" + idPedidoOrigen + " tiene más de " + MAX_DIAS_ANTIGUEDAD
						+ " días de antigüedad y no puede reutilizarse para reemplazo.";
				return res;
			}

			// 2. Verificar que el pedido origen no haya sido usado ya en otro reemplazo (ni sea reemplazo de otro)
			try {
				String sqlChkUso = "SELECT idpedido_nuevo FROM pizzaamericana.pedido_reemplazo_pago_virtual "
						+ "WHERE idpedido_origen = ? LIMIT 1";
				try (PreparedStatement psU = con.prepareStatement(sqlChkUso)) {
					psU.setInt(1, idPedidoOrigen);
					try (ResultSet rsU = psU.executeQuery()) {
						if (rsU.next()) {
							int usadoEn = rsU.getInt("idpedido_nuevo");
							res.mensaje = "El pedido #" + idPedidoOrigen + " ya fue utilizado para respaldar el pago virtual del pedido #"
									+ usadoEn + ". No es posible reutilizar el mismo pago dos veces.";
							return res;
						}
					}
				}
				String sqlChkCadena = "SELECT idpedido_origen FROM pizzaamericana.pedido_reemplazo_pago_virtual "
						+ "WHERE idpedido_nuevo = ? LIMIT 1";
				try (PreparedStatement psC = con.prepareStatement(sqlChkCadena)) {
					psC.setInt(1, idPedidoOrigen);
					try (ResultSet rsC = psC.executeQuery()) {
						if (rsC.next()) {
							int origPrev = rsC.getInt("idpedido_origen");
							res.mensaje = "El pedido #" + idPedidoOrigen + " ya hereda un pago del pedido #" + origPrev
									+ ". Debe referenciar directamente el pedido pagado original.";
							return res;
						}
					}
				}
				if (idPedidoNuevoOpcional > 0) {
					String sqlChkNuevo = "SELECT idpedido_origen FROM pizzaamericana.pedido_reemplazo_pago_virtual "
							+ "WHERE idpedido_nuevo = ? LIMIT 1";
					try (PreparedStatement psN = con.prepareStatement(sqlChkNuevo)) {
						psN.setInt(1, idPedidoNuevoOpcional);
						try (ResultSet rsN = psN.executeQuery()) {
							if (rsN.next()) {
								res.mensaje = "El pedido #" + idPedidoNuevoOpcional
										+ " ya tiene registrado un pago heredado del pedido #" + rsN.getInt("idpedido_origen") + ".";
								return res;
							}
						}
					}
				}
			} catch (Exception exTab) {
				LOGGER.warn("ReemplazoPagoVirtualDAO: verificando tabla pedido_reemplazo_pago_virtual: " + exTab.getMessage());
				res.mensaje = "Falta crear la tabla pizzaamericana.pedido_reemplazo_pago_virtual en base de datos.";
				return res;
			}

			// 3. Verificar que el pedido origen tenga pago virtual confirmado (fechapagovirtual o APPROVED en log_evento_wompi)
			LinkedHashSet<String> linksOrigen = new LinkedHashSet<String>();
			if (!res.idLinkOrigen.isEmpty() && !"0".equals(res.idLinkOrigen)) {
				linksOrigen.add(res.idLinkOrigen);
			}
			try (PreparedStatement psLinks = con.prepareStatement(
					"SELECT idlink FROM pizzaamericana.pedido_idlink WHERE idpedido = ?")) {
				psLinks.setInt(1, idPedidoOrigen);
				try (ResultSet rsLinks = psLinks.executeQuery()) {
					while (rsLinks.next()) {
						String lk = rsLinks.getString("idlink");
						if (lk != null && !lk.trim().isEmpty() && !"0".equals(lk.trim())) {
							linksOrigen.add(lk.trim());
						}
					}
				}
			}

			boolean wompiAprobado = false;
			String linkAprobado = res.idLinkOrigen;
			if (!linksOrigen.isEmpty()) {
				StringBuilder ph = new StringBuilder();
				for (int i = 0; i < linksOrigen.size(); i++) {
					ph.append(i == 0 ? "?" : ",?");
				}
				String sqlWompi = "SELECT id_link, fecha_hora FROM pizzaamericana.log_evento_wompi "
						+ "WHERE estado = 'APPROVED' AND id_link IN (" + ph.toString() + ") "
						+ "ORDER BY fecha_hora DESC LIMIT 1";
				try (PreparedStatement psW = con.prepareStatement(sqlWompi)) {
					int idx = 1;
					for (String lk : linksOrigen) {
						psW.setString(idx++, lk);
					}
					try (ResultSet rsW = psW.executeQuery()) {
						if (rsW.next()) {
							wompiAprobado = true;
							String lkAp = rsW.getString("id_link");
							if (lkAp != null && !lkAp.trim().isEmpty()) {
								linkAprobado = lkAp.trim();
							}
							if (res.fechaPagoVirtual == null) {
								res.fechaPagoVirtual = rsW.getTimestamp("fecha_hora");
							}
						}
					}
				}
			}
			res.idLinkOrigen = linkAprobado != null ? linkAprobado : "";

			boolean tienePagoConfirmado = (res.fechaPagoVirtual != null) || wompiAprobado;
			if (!tienePagoConfirmado) {
				res.mensaje = "El pedido #" + idPedidoOrigen + " (" + res.nombreTiendaOrigen
						+ ") NO registra pago virtual aprobado en el sistema ni en Wompi.";
				return res;
			}

			// 4. Exigir monto exacto
			if (montoNuevo > 0 && Math.abs(res.valorOrigen - montoNuevo) > 0.01) {
				res.mensaje = "El valor del pedido origen #" + idPedidoOrigen + " (" + formatearPesos(res.valorOrigen)
						+ ") no coincide exactamente con el pedido nuevo (" + formatearPesos(montoNuevo) + ").";
				return res;
			}

			res.valido = true;
			res.mensaje = "Pago virtual validado: Pedido #" + idPedidoOrigen + " (" + res.nombreTiendaOrigen
					+ ") - " + formatearPesos(res.valorOrigen)
					+ (res.idLinkOrigen.isEmpty() ? "" : " - Link: " + res.idLinkOrigen);
			return res;
		} catch (Exception e) {
			LOGGER.error("ReemplazoPagoVirtualDAO.validarOrigen(" + idPedidoOrigen + "): " + e.toString(), e);
			res.mensaje = "Error validando el pedido origen #" + idPedidoOrigen + ": " + e.getMessage();
			return res;
		} finally {
			if (cerrarAlSalir && con != null) {
				try {
					con.close();
				} catch (Exception ignorada) {
				}
			}
		}
	}

	/**
	 * Aplica el reemplazo dentro de la conexion dada (transaccional si el llamador desactivo autocommit):
	 * - Registra en pizzaamericana.pedido_reemplazo_pago_virtual (candado 1:1)
	 * - Marca el pedido nuevo como pagado virtualmente con el link heredado y enviadopixel listo para tienda
	 * - Deja marca/nota en el pedido origen (tipopago, pos_central.observacion y bitacora pedido_reenvio)
	 */
	public static void registrarYAplicarReemplazo(Connection conExterna, int idPedidoNuevo, int idTiendaNueva,
			String nombreTiendaNueva, double valorNuevo, ResultadoValidacion valOrigen, String motivo,
			String usuario, boolean registrarBitacoraNuevo, boolean actualizarEnvioPixelNuevo) throws Exception {

		if (valOrigen == null || !valOrigen.valido || idPedidoNuevo <= 0) {
			throw new IllegalArgumentException("Datos de reemplazo de pago virtual inválidos.");
		}

		Connection con = conExterna;
		boolean cerrarAlSalir = false;
		try {
			if (con == null || con.isClosed()) {
				con = new ConexionBaseDatos().obtenerConexionBDPrincipal();
				cerrarAlSalir = true;
			}

			String motivoLimpio = (motivo != null && !motivo.trim().isEmpty()) ? motivo.trim() : "Tienda errada";
			if (motivoLimpio.length() > 140) {
				motivoLimpio = motivoLimpio.substring(0, 140);
			}
			String usrLimpio = (usuario != null) ? usuario.trim() : "";
			String tiendaDestNom = (nombreTiendaNueva != null && !nombreTiendaNueva.trim().isEmpty())
					? nombreTiendaNueva.trim()
					: ("Tienda " + idTiendaNueva);
			String tiendaOrigNom = (valOrigen.nombreTiendaOrigen != null && !valOrigen.nombreTiendaOrigen.trim().isEmpty())
					? valOrigen.nombreTiendaOrigen.trim()
					: ("Tienda " + valOrigen.idTiendaOrigen);

			// 1. Insertar registro 1:1 (si falla por unique key, aborta antes de despachar)
			String sqlInsReemp = "INSERT INTO pizzaamericana.pedido_reemplazo_pago_virtual "
					+ "(idpedido_nuevo, idtienda_nueva, idpedido_origen, idtienda_origen, idlink_origen, "
					+ "valor_origen, valor_nuevo, motivo, usuario, fecha_hora) "
					+ "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, CURRENT_TIMESTAMP())";
			try (PreparedStatement psR = con.prepareStatement(sqlInsReemp)) {
				psR.setInt(1, idPedidoNuevo);
				psR.setInt(2, idTiendaNueva);
				psR.setInt(3, valOrigen.idPedidoOrigen);
				psR.setInt(4, valOrigen.idTiendaOrigen);
				psR.setString(5, valOrigen.idLinkOrigen != null ? valOrigen.idLinkOrigen : "");
				psR.setDouble(6, valOrigen.valorOrigen);
				psR.setDouble(7, valorNuevo > 0 ? valorNuevo : valOrigen.valorOrigen);
				psR.setString(8, motivoLimpio);
				psR.setString(9, usrLimpio.length() > 50 ? usrLimpio.substring(0, 50) : usrLimpio);
				psR.executeUpdate();
			}

			// 2. Actualizar pedido nuevo: hereda fechapagovirtual, idlink y tipopago descriptivo
			String tipoBaseOrig = (valOrigen.tipoPago != null && !valOrigen.tipoPago.trim().isEmpty())
					? valOrigen.tipoPago.trim()
					: "WOMPI";
			String tipoPagoNuevo = "REEMP #" + valOrigen.idPedidoOrigen + " (" + tipoBaseOrig + ")";
			if (tipoPagoNuevo.length() > 50) {
				tipoPagoNuevo = tipoPagoNuevo.substring(0, 50);
			}
			StringBuilder sqlUpdNuevo = new StringBuilder(
					"UPDATE pizzaamericana.pedido SET fechapagovirtual = ?, tipopago = ?, idlink = ?");
			if (actualizarEnvioPixelNuevo) {
				sqlUpdNuevo.append(", enviadopixel = 0, idestadopedido = 2");
			}
			sqlUpdNuevo.append(" WHERE idpedido = ?");
			try (PreparedStatement psN = con.prepareStatement(sqlUpdNuevo.toString())) {
				psN.setTimestamp(1, valOrigen.fechaPagoVirtual != null ? valOrigen.fechaPagoVirtual
						: new Timestamp(System.currentTimeMillis()));
				psN.setString(2, tipoPagoNuevo);
				psN.setString(3, valOrigen.idLinkOrigen != null ? valOrigen.idLinkOrigen : "");
				psN.setInt(4, idPedidoNuevo);
				psN.executeUpdate();
			}

			if (valOrigen.idLinkOrigen != null && !valOrigen.idLinkOrigen.trim().isEmpty()) {
				try (PreparedStatement psIL = con.prepareStatement(
						"INSERT IGNORE INTO pizzaamericana.pedido_idlink (idpedido, idlink) VALUES (?, ?)")) {
					psIL.setInt(1, idPedidoNuevo);
					psIL.setString(2, valOrigen.idLinkOrigen.trim());
					psIL.executeUpdate();
				} catch (Exception ignorada) {
				}
			}

			// 3. Nota en pos_central del pedido nuevo (si ya fue proyectado)
			try (PreparedStatement psPosN = con.prepareStatement(
					"UPDATE pos_central.pedido SET observacion = LEFT(CONCAT("
					+ "CASE WHEN IFNULL(observacion,'') IN ('','0') THEN '' ELSE CONCAT(observacion, ' ') END, "
					+ "'[PAGO VIRTUAL HEREDADO PEDIDO #', ?, ' (', ?, ') - ', ?, ']'), 2000) "
					+ "WHERE idpedidocontact = ?")) {
				psPosN.setInt(1, valOrigen.idPedidoOrigen);
				psPosN.setString(2, tiendaOrigNom);
				psPosN.setString(3, motivoLimpio);
				psPosN.setInt(4, idPedidoNuevo);
				psPosN.executeUpdate();
			} catch (Exception ignorada) {
			}

			// 4. Marca / nota en el pedido origen (tipopago + pos_central.pedido + bitacora pedido_reenvio)
			try (PreparedStatement psOrig = con.prepareStatement(
					"UPDATE pizzaamericana.pedido SET tipopago = LEFT(CONCAT('REEMP->#', ?, ' | ', IFNULL(tipopago, '')), 50) "
					+ "WHERE idpedido = ?")) {
				psOrig.setInt(1, idPedidoNuevo);
				psOrig.setInt(2, valOrigen.idPedidoOrigen);
				psOrig.executeUpdate();
			}

			try (PreparedStatement psPosO = con.prepareStatement(
					"UPDATE pos_central.pedido SET observacion = LEFT(CONCAT("
					+ "CASE WHEN IFNULL(observacion,'') IN ('','0') THEN '' ELSE CONCAT(observacion, ' ') END, "
					+ "'[PAGO VIRTUAL TRASLADADO A PEDIDO #', ?, ' (', ?, ') - ', ?, ' - ANULAR EN ESTA TIENDA SI NO SE ENTREGO]'), 2000) "
					+ "WHERE idpedidocontact = ?")) {
				psPosO.setInt(1, idPedidoNuevo);
				psPosO.setString(2, tiendaDestNom);
				psPosO.setString(3, motivoLimpio);
				psPosO.setInt(4, valOrigen.idPedidoOrigen);
				psPosO.executeUpdate();
			} catch (Exception ignorada) {
			}

			String expOrigen = "REEMPLAZADO POR PEDIDO #" + idPedidoNuevo + " (" + tiendaDestNom + ") - " + motivoLimpio;
			if (expOrigen.length() > 500) {
				expOrigen = expOrigen.substring(0, 500);
			}
			try (PreparedStatement psBitO = con.prepareStatement(
					"INSERT INTO pizzaamericana.pedido_reenvio "
					+ "(idpedido, idtienda, usuario, envio_tienda, pago_virtual, pagado_al_reenvio, valor, idlink, explicacion) "
					+ "VALUES (?, ?, ?, 'N', 'S', 'S', ?, ?, ?)")) {
				psBitO.setInt(1, valOrigen.idPedidoOrigen);
				psBitO.setInt(2, valOrigen.idTiendaOrigen);
				psBitO.setString(3, usrLimpio);
				psBitO.setDouble(4, valOrigen.valorOrigen);
				psBitO.setString(5, valOrigen.idLinkOrigen != null ? valOrigen.idLinkOrigen : "");
				psBitO.setString(6, expOrigen);
				psBitO.executeUpdate();
			} catch (Exception exBitO) {
				LOGGER.warn("No se pudo insertar bitacora origen en pedido_reenvio: " + exBitO.getMessage());
			}

			if (registrarBitacoraNuevo) {
				String expNuevo = "PAGO VIRTUAL HEREDADO DE PEDIDO #" + valOrigen.idPedidoOrigen + " ("
						+ tiendaOrigNom + ") - " + motivoLimpio;
				if (expNuevo.length() > 500) {
					expNuevo = expNuevo.substring(0, 500);
				}
				try (PreparedStatement psBitN = con.prepareStatement(
						"INSERT INTO pizzaamericana.pedido_reenvio "
						+ "(idpedido, idtienda, usuario, envio_tienda, pago_virtual, pagado_al_reenvio, valor, idlink, explicacion) "
						+ "VALUES (?, ?, ?, 'S', 'S', 'S', ?, ?, ?)")) {
					psBitN.setInt(1, idPedidoNuevo);
					psBitN.setInt(2, idTiendaNueva);
					psBitN.setString(3, usrLimpio);
					psBitN.setDouble(4, valorNuevo > 0 ? valorNuevo : valOrigen.valorOrigen);
					psBitN.setString(5, valOrigen.idLinkOrigen != null ? valOrigen.idLinkOrigen : "");
					psBitN.setString(6, expNuevo);
					psBitN.executeUpdate();
				} catch (Exception exBitN) {
					LOGGER.warn("No se pudo insertar bitacora nuevo en pedido_reenvio: " + exBitN.getMessage());
				}
			}
		} finally {
			if (cerrarAlSalir && con != null) {
				try {
					con.close();
				} catch (Exception ignorada) {
				}
			}
		}
	}

	public static String obtenerNombreTienda(Connection con, int idTienda) {
		if (con == null || idTienda <= 0) {
			return "";
		}
		try (PreparedStatement ps = con.prepareStatement(
				"SELECT nombre FROM pizzaamericana.tienda WHERE idtienda = ? LIMIT 1")) {
			ps.setInt(1, idTienda);
			try (ResultSet rs = ps.executeQuery()) {
				if (rs.next() && rs.getString("nombre") != null) {
					return rs.getString("nombre").trim();
				}
			}
		} catch (Exception ignorada) {
		}
		return "";
	}

	private static String formatearPesos(double v) {
		NumberFormat nf = NumberFormat.getIntegerInstance(new Locale("es", "CO"));
		return "$" + nf.format(Math.round(v));
	}
}
