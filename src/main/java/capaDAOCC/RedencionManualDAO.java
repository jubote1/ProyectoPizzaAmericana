package capaDAOCC;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import org.apache.log4j.Logger;

import conexionCC.ConexionBaseDatos;

/**
 * La redencion manual de puntos: cuando la tienda no pudo hacerla y la hace
 * administracion.
 *
 * ESTE ARCHIVO YA NO DESCUENTA PUNTOS, Y ESO ES UNA CORRECCION
 *
 * La primera version tenia su propio camino: restaba el saldo con la condicion
 * dentro del UPDATE y guardaba el registro. Resolvia bien el saldo negativo,
 * pero dejaba a medias lo mas importante: NO repartia el debito entre las
 * acumulaciones de fidelizacion_transaccion.
 *
 * La consecuencia no se ve de inmediato. El saldo del cliente baja, pero sus
 * acumulaciones siguen diciendo que esos puntos estan disponibles, y de ahi
 * salen dos cosas: el correo que le avisa al cliente que se le vencen puntos
 * -le avisaria de puntos que ya no tiene- y la reversa, que no sabria a que
 * acumulacion devolverlos.
 *
 * Aparecio mirando un saldo en negativo: cinco clientes tenian el saldo por
 * debajo de su propio detalle, exactamente por el monto de las redenciones
 * manuales que se les habian hecho.
 *
 * Ahora la redencion la hace FidelizacionRedencionDAO.ejecutarRedencion, el
 * mismo camino de las redenciones normales, que reparte el debito, escribe el
 * detalle para que la reversa sea exacta, valida el saldo con las filas
 * bloqueadas y aborta si las acumulaciones no cubren.
 *
 * Aqui queda lo que es propio de la redencion manual: quien puede hacerla, a
 * quien se le hace, y el motivo -que las redenciones normales no tienen-.
 */
public class RedencionManualDAO {

	/** Origen con que queda marcada la redencion. La columna es char(3). */
	public static final String ORIGEN = "ADM";

	/** Lo que hay que saberse del cliente antes de tocarle los puntos. */
	public static class Cliente {
		public boolean existe;
		public boolean existeEnCliente;
		public String correo = "";
		public String nombre = "";
		public String activo = "";
		public double puntos;
	}

	/**
	 * El cliente del plan de fidelizacion, con su nombre y su saldo.
	 *
	 * El nombre no esta en cliente_fidelizacion -esa tabla solo tiene el correo-
	 * asi que se busca en cliente. Puede no aparecer: hay correos del plan que
	 * no tienen ficha. Eso no impide la redencion, solo hace que el correo
	 * salude sin nombre.
	 */
	public static Cliente consultar(final String correo) {
		final Logger logger = Logger.getLogger("log_file");
		final Cliente cliente = new Cliente();
		cliente.correo = (correo == null) ? "" : correo.trim();
		if (cliente.correo.length() == 0) {
			return (cliente);
		}
		final ConexionBaseDatos con = new ConexionBaseDatos();
		Connection cn = null;
		try {
			cn = con.obtenerConexionBDPrincipal();

			final PreparedStatement ps = cn.prepareStatement(
					"SELECT activo, puntos_vigentes FROM cliente_fidelizacion WHERE correo = ?");
			ps.setString(1, cliente.correo);
			final ResultSet rs = ps.executeQuery();
			if (rs.next()) {
				cliente.existe = true;
				cliente.activo = rs.getString("activo");
				cliente.puntos = rs.getDouble("puntos_vigentes");
			}
			rs.close();
			ps.close();

			//Buscar tambien nombre y existencia en cliente / crm.persona aunque no tenga puntos aun
			final PreparedStatement psn = cn.prepareStatement(
					"SELECT nombre, apellido FROM cliente"
					+ " WHERE LOWER(TRIM(email)) = LOWER(?) AND nombre IS NOT NULL AND nombre <> ''"
					+ " ORDER BY idcliente DESC LIMIT 1");
			psn.setString(1, cliente.correo);
			final ResultSet rsn = psn.executeQuery();
			if (rsn.next()) {
				cliente.existeEnCliente = true;
				final String nombre = rsn.getString("nombre") == null ? "" : rsn.getString("nombre").trim();
				final String apellido = rsn.getString("apellido") == null ? "" : rsn.getString("apellido").trim();
				cliente.nombre = (nombre + " " + apellido).trim();
			}
			rsn.close();
			psn.close();

			if (!cliente.existeEnCliente) {
				final PreparedStatement psc = cn.prepareStatement(
						"SELECT 1 FROM cliente WHERE LOWER(TRIM(email)) = LOWER(?) OR LOWER(TRIM(email_facturacion)) = LOWER(?) LIMIT 1");
				psc.setString(1, cliente.correo);
				psc.setString(2, cliente.correo);
				final ResultSet rsc = psc.executeQuery();
				if (rsc.next()) {
					cliente.existeEnCliente = true;
				}
				rsc.close();
				psc.close();
			}

			if (!cliente.existeEnCliente) {
				try (PreparedStatement psp = cn.prepareStatement(
						"SELECT nombre, apellido FROM crm.persona WHERE LOWER(TRIM(email)) = LOWER(?) LIMIT 1")) {
					psp.setString(1, cliente.correo);
					try (ResultSet rsp = psp.executeQuery()) {
						if (rsp.next()) {
							cliente.existeEnCliente = true;
							final String n = rsp.getString("nombre") == null ? "" : rsp.getString("nombre").trim();
							final String a = rsp.getString("apellido") == null ? "" : rsp.getString("apellido").trim();
							if (cliente.nombre.isEmpty()) {
								cliente.nombre = (n + " " + a).trim();
							}
						}
					}
				} catch (final Exception ignored) {
				}
			}
		} catch (final Exception e) {
			logger.error("RedencionManualDAO.consultar: " + e.toString());
		} finally {
			cerrar(cn);
		}
		return (cliente);
	}

	/**
	 * Guarda el motivo de una redencion manual.
	 *
	 * Es lo unico que FidelizacionRedencionDAO.ejecutarRedencion no guarda,
	 * porque las redenciones normales no tienen motivo. Va aparte y despues: la
	 * redencion ya quedo hecha y correcta, y si esto fallara solo quedaria sin
	 * la explicacion escrita.
	 */
	public static boolean guardarMotivo(final int idRedencion, final String motivo) {
		final Logger logger = Logger.getLogger("log_file");
		final ConexionBaseDatos con = new ConexionBaseDatos();
		Connection cn = null;
		boolean listo = false;
		try {
			cn = con.obtenerConexionBDPrincipal();
			final PreparedStatement ps = cn.prepareStatement(
					"UPDATE fidelizacion_redencion SET motivo = ? WHERE idredencion = ?");
			ps.setString(1, recortar(motivo, 200));
			ps.setInt(2, idRedencion);
			listo = (ps.executeUpdate() > 0);
			ps.close();
		} catch (final Exception e) {
			logger.error("RedencionManualDAO.guardarMotivo: " + e.toString());
		} finally {
			cerrar(cn);
		}
		return (listo);
	}

	/**
	 * Si el usuario de la sesion es administrador.
	 *
	 * Se pregunta a la base y no al objeto de la sesion porque ese objeto no
	 * trae la marca, y sobre todo porque asi a quien le quiten el permiso deja
	 * de poder mover puntos en el siguiente clic y no cuando se le venza la
	 * sesion.
	 *
	 * Falla CERRADO: si la consulta no se puede hacer, no se autoriza.
	 */
	public static boolean esAdministrador(final int idUsuario) {
		if (idUsuario <= 0) {
			return (false);
		}
		final Logger logger = Logger.getLogger("log_file");
		final ConexionBaseDatos con = new ConexionBaseDatos();
		Connection cn = null;
		boolean puede = false;
		try {
			cn = con.obtenerConexionBDPrincipal();
			final PreparedStatement ps = cn.prepareStatement(
					"SELECT administrador FROM usuario WHERE id = ? AND activo = 1");
			ps.setInt(1, idUsuario);
			final ResultSet rs = ps.executeQuery();
			if (rs.next()) {
				puede = "S".equalsIgnoreCase(rs.getString(1));
			}
			rs.close();
			ps.close();
		} catch (final Exception e) {
			logger.error("RedencionManualDAO.esAdministrador: " + e.toString());
			puede = false;
		} finally {
			cerrar(cn);
		}
		return (puede);
	}

	/** Las tiendas, para el combo de donde se entrego el producto. */
	public static java.util.ArrayList<String[]> obtenerTiendas() {
		final Logger logger = Logger.getLogger("log_file");
		final ConexionBaseDatos con = new ConexionBaseDatos();
		Connection cn = null;
		final java.util.ArrayList<String[]> tiendas = new java.util.ArrayList<String[]>();
		try {
			cn = con.obtenerConexionBDPrincipal();
			final PreparedStatement ps = cn.prepareStatement(
					"SELECT idtienda, nombre FROM tienda ORDER BY nombre");
			final ResultSet rs = ps.executeQuery();
			while (rs.next()) {
				tiendas.add(new String[] { String.valueOf(rs.getInt("idtienda")), rs.getString("nombre") });
			}
			rs.close();
			ps.close();
		} catch (final Exception e) {
			logger.error("RedencionManualDAO.obtenerTiendas: " + e.toString());
		} finally {
			cerrar(cn);
		}
		return (tiendas);
	}

	public static class ResultadoCambioCorreo {
		public boolean ok = false;
		public String detalle = "";
		public int filasCentralCliente = 0;
		public int filasFidelizacion = 0;
		public int filasCrm = 0;
		public int tiendasOk = 0;
		public int tiendasError = 0;
		public int filasTiendas = 0;
		public boolean puntosFusionados = false;
	}

	/**
	 * Cambia el correo de un cliente en todo el ecosistema:
	 * 1) Central (pizzaamericana.cliente: email, email_facturacion, email_correcto='S')
	 * 2) Fidelizacion (cliente_fidelizacion -fusionando puntos si el nuevo ya existia-,
	 *    fidelizacion_transaccion, fidelizacion_redencion, fidelizacion_redencion_detalle,
	 *    fidelizacion_ajuste_manual, fidelizacion_reversa_solicitud, codigo_redencion_puntos, cliente_no_fidelizacion)
	 * 3) CRM / Datamart de clientes (crm.persona, crm.persona_resumen, crm.stage_cliente_tienda)
	 * 4) Todas las tiendas activas en paralelo (tiendaamericana.cliente: email y email_facturacion).
	 */
	public static ResultadoCambioCorreo cambiarCorreoGlobal(final String correoAnteriorRaw,
			final String correoNuevoRaw, final String motivo, final String usuario) {
		final Logger logger = Logger.getLogger("log_file");
		final ResultadoCambioCorreo res = new ResultadoCambioCorreo();
		final String correoViejo = correoAnteriorRaw == null ? "" : correoAnteriorRaw.trim().toLowerCase();
		final String correoNuevo = correoNuevoRaw == null ? "" : correoNuevoRaw.trim().toLowerCase();
		if (correoViejo.isEmpty() || correoNuevo.isEmpty()) {
			res.detalle = "Debe indicar correo anterior y correo nuevo.";
			return res;
		}
		final ConexionBaseDatos con = new ConexionBaseDatos();
		Connection cn = null;
		final List<String[]> tiendas = new ArrayList<>();
		try {
			cn = con.obtenerConexionBDPrincipal();
			if (cn == null) {
				res.detalle = "No hubo conexion con la base de datos central.";
				return res;
			}
			cn.setAutoCommit(false);

			// 0. Recolectar idpersona ligados al correo viejo antes de actualizar
			final Set<Long> idsPersona = new HashSet<>();
			try (PreparedStatement psId = cn.prepareStatement(
					"SELECT DISTINCT idpersona FROM cliente WHERE idpersona IS NOT NULL AND (LOWER(TRIM(email)) = ? OR LOWER(TRIM(email_facturacion)) = ?)")) {
				psId.setString(1, correoViejo);
				psId.setString(2, correoViejo);
				try (ResultSet rsId = psId.executeQuery()) {
					while (rsId.next()) {
						final long idp = rsId.getLong(1);
						if (idp > 0) {
							idsPersona.add(idp);
						}
					}
				}
			}

			// 1. Central: pizzaamericana.cliente (email_norm es VIRTUAL GENERATED, se actualiza solo)
			try (PreparedStatement ps1 = cn.prepareStatement(
					"UPDATE cliente SET email = ?, email_correcto = 'S' WHERE LOWER(TRIM(email)) = ?")) {
				ps1.setString(1, correoNuevo);
				ps1.setString(2, correoViejo);
				res.filasCentralCliente += ps1.executeUpdate();
			}
			try (PreparedStatement ps2 = cn.prepareStatement(
					"UPDATE cliente SET email_facturacion = ? WHERE LOWER(TRIM(email_facturacion)) = ?")) {
				ps2.setString(1, correoNuevo);
				ps2.setString(2, correoViejo);
				res.filasCentralCliente += ps2.executeUpdate();
			}

			// 2. Fidelizacion: manejar PK en cliente_fidelizacion (fusionar puntos si el correo nuevo ya existe)
			boolean existeViejoFid = false;
			double puntosViejos = 0;
			try (PreparedStatement psOld = cn.prepareStatement(
					"SELECT puntos_vigentes FROM cliente_fidelizacion WHERE LOWER(TRIM(correo)) = ? FOR UPDATE")) {
				psOld.setString(1, correoViejo);
				try (ResultSet rsOld = psOld.executeQuery()) {
					if (rsOld.next()) {
						existeViejoFid = true;
						puntosViejos = rsOld.getDouble("puntos_vigentes");
					}
				}
			}
			if (existeViejoFid) {
				boolean existeNuevoFid = false;
				try (PreparedStatement psNew = cn.prepareStatement(
						"SELECT 1 FROM cliente_fidelizacion WHERE LOWER(TRIM(correo)) = ? FOR UPDATE")) {
					psNew.setString(1, correoNuevo);
					try (ResultSet rsNew = psNew.executeQuery()) {
						existeNuevoFid = rsNew.next();
					}
				}
				if (existeNuevoFid) {
					try (PreparedStatement psMerge = cn.prepareStatement(
							"UPDATE cliente_fidelizacion SET puntos_vigentes = puntos_vigentes + ?, activo = 'S' WHERE LOWER(TRIM(correo)) = ?")) {
						psMerge.setDouble(1, puntosViejos);
						psMerge.setString(2, correoNuevo);
						res.filasFidelizacion += psMerge.executeUpdate();
					}
					try (PreparedStatement psDel = cn.prepareStatement(
							"DELETE FROM cliente_fidelizacion WHERE LOWER(TRIM(correo)) = ?")) {
						psDel.setString(1, correoViejo);
						psDel.executeUpdate();
					}
					res.puntosFusionados = true;
				} else {
					try (PreparedStatement psUpdFid = cn.prepareStatement(
							"UPDATE cliente_fidelizacion SET correo = ? WHERE LOWER(TRIM(correo)) = ?")) {
						psUpdFid.setString(1, correoNuevo);
						psUpdFid.setString(2, correoViejo);
						res.filasFidelizacion += psUpdFid.executeUpdate();
					}
				}
			}

			final String[] tablasCorreoFid = new String[] {
					"fidelizacion_transaccion",
					"fidelizacion_redencion",
					"fidelizacion_redencion_detalle",
					"fidelizacion_ajuste_manual",
					"fidelizacion_reversa_solicitud",
					"codigo_redencion_puntos",
					"cliente_no_fidelizacion"
			};
			for (final String tbl : tablasCorreoFid) {
				try (PreparedStatement psTbl = cn.prepareStatement(
						"UPDATE " + tbl + " SET correo = ? WHERE LOWER(TRIM(correo)) = ?")) {
					psTbl.setString(1, correoNuevo);
					psTbl.setString(2, correoViejo);
					res.filasFidelizacion += psTbl.executeUpdate();
				} catch (final Exception ignored) {
				}
			}

			// 3. CRM / Datamart de clientes
			try (PreparedStatement psCrm1 = cn.prepareStatement(
					"UPDATE crm.persona SET email = ? WHERE LOWER(TRIM(email)) = ?")) {
				psCrm1.setString(1, correoNuevo);
				psCrm1.setString(2, correoViejo);
				res.filasCrm += psCrm1.executeUpdate();
			} catch (final Exception ignored) {
			}
			try (PreparedStatement psCrm2 = cn.prepareStatement(
					"UPDATE crm.persona_resumen SET email = ? WHERE LOWER(TRIM(email)) = ?")) {
				psCrm2.setString(1, correoNuevo);
				psCrm2.setString(2, correoViejo);
				res.filasCrm += psCrm2.executeUpdate();
			} catch (final Exception ignored) {
			}
			for (final Long idp : idsPersona) {
				try (PreparedStatement psId1 = cn.prepareStatement(
						"UPDATE crm.persona SET email = ? WHERE idpersona = ? AND (email IS NULL OR LOWER(TRIM(email)) = '' OR LOWER(TRIM(email)) = ?)")) {
					psId1.setString(1, correoNuevo);
					psId1.setLong(2, idp);
					psId1.setString(3, correoViejo);
					res.filasCrm += psId1.executeUpdate();
				} catch (final Exception ignored) {
				}
				try (PreparedStatement psId2 = cn.prepareStatement(
						"UPDATE crm.persona_resumen SET email = ? WHERE idpersona = ? AND (email IS NULL OR LOWER(TRIM(email)) = '' OR LOWER(TRIM(email)) = ?)")) {
					psId2.setString(1, correoNuevo);
					psId2.setLong(2, idp);
					psId2.setString(3, correoViejo);
					res.filasCrm += psId2.executeUpdate();
				} catch (final Exception ignored) {
				}
			}
			try (PreparedStatement psStage = cn.prepareStatement(
					"UPDATE crm.stage_cliente_tienda SET email = ? WHERE LOWER(TRIM(email)) = ?")) {
				psStage.setString(1, correoNuevo);
				psStage.setString(2, correoViejo);
				res.filasCrm += psStage.executeUpdate();
			} catch (final Exception ignored) {
			}

			// Cargar lista de tiendas activas para propagar en paralelo
			try (PreparedStatement psT = cn.prepareStatement(
					"SELECT idtienda, nombre, hosbd FROM tienda WHERE COALESCE(funcional,'S')='S' AND hosbd IS NOT NULL AND TRIM(hosbd)<>'' AND UPPER(COALESCE(nombre,'')) NOT LIKE '%BODEGA%'");
					ResultSet rsT = psT.executeQuery()) {
				while (rsT.next()) {
					tiendas.add(new String[] { rsT.getString("nombre"), rsT.getString("hosbd").trim() });
				}
			}

			cn.commit();
			res.ok = true;
			logger.info("Cambio global de correo por " + usuario + ": " + correoViejo + " -> " + correoNuevo
					+ " | motivo=" + motivo + " | central=" + res.filasCentralCliente
					+ " | fid=" + res.filasFidelizacion + " | crm=" + res.filasCrm);
		} catch (final Exception e) {
			try {
				if (cn != null) {
					cn.rollback();
				}
			} catch (final Exception ignored) {
			}
			logger.error("RedencionManualDAO.cambiarCorreoGlobal: " + e.toString());
			res.detalle = "Error actualizando correo en central/CRM: " + e.getMessage();
			cerrar(cn);
			return res;
		}
		cerrar(cn);

		// 4. Propagar en paralelo a todas las tiendas (best-effort con timeout corto)
		if (!tiendas.isEmpty()) {
			final AtomicInteger okCnt = new AtomicInteger(0);
			final AtomicInteger errCnt = new AtomicInteger(0);
			final AtomicInteger filasTCnt = new AtomicInteger(0);
			final ExecutorService pool = Executors.newFixedThreadPool(Math.min(tiendas.size(), 8));
			final List<Callable<Void>> tareas = new ArrayList<>();
			for (final String[] t : tiendas) {
				tareas.add(() -> {
					Connection conT = null;
					try {
						conT = new ConexionBaseDatos().obtenerConexionBDTiendaRemota(t[1]);
						if (conT == null) {
							errCnt.incrementAndGet();
							return null;
						}
						try (PreparedStatement psUpT = conT.prepareStatement(
								"UPDATE cliente SET email = ?,"
								+ " email_facturacion = CASE WHEN LOWER(TRIM(COALESCE(email_facturacion,''))) = ? THEN ? ELSE email_facturacion END"
								+ " WHERE LOWER(TRIM(COALESCE(email,''))) = ? OR LOWER(TRIM(COALESCE(email_facturacion,''))) = ?")) {
							psUpT.setQueryTimeout(3);
							psUpT.setString(1, correoNuevo);
							psUpT.setString(2, correoViejo);
							psUpT.setString(3, correoNuevo);
							psUpT.setString(4, correoViejo);
							psUpT.setString(5, correoViejo);
							filasTCnt.addAndGet(psUpT.executeUpdate());
						}
						okCnt.incrementAndGet();
					} catch (final Exception exT) {
						errCnt.incrementAndGet();
					} finally {
						cerrar(conT);
					}
					return null;
				});
			}
			try {
				pool.invokeAll(tareas, 5, TimeUnit.SECONDS);
				pool.shutdownNow();
			} catch (final Exception ignored) {
			}
			res.tiendasOk = okCnt.get();
			res.tiendasError = errCnt.get();
			res.filasTiendas = filasTCnt.get();
		}

		res.detalle = "Correo actualizado de " + correoViejo + " a " + correoNuevo + ".";
		return res;
	}

	private static String recortar(final String texto, final int largo) {
		final String limpio = (texto == null) ? "" : texto.trim();
		return (limpio.length() <= largo ? limpio : limpio.substring(0, largo));
	}

	private static void cerrar(final Connection cn) {
		try {
			if (cn != null) {
				cn.close();
			}
		} catch (final Exception e) {
			Logger.getLogger("log_file").error("RedencionManualDAO: cerrando conexion " + e.toString());
		}
	}
}
