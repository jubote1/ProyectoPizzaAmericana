package capaControladorCC.motor;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import capaModeloCC.motor.MotorResultado;
import capaModeloCC.motor.MotorSolicitud;

/**
 * Capa de Proyeccion Bidireccional de Pedidos (Etapa 3 - Piloto Manrique).
 *
 * Cuando un pedido se procesa con el motor nuevo:
 *  1. Lo guarda en el esquema pos_central (pos_central.pedido y pos_central.detalle_pedido)
 *     con la estructura jerarquica maestra/hijas nativa del POS.
 *  2. Lo proyecta en las tablas tradicionales (pizzaamericana.detalle_pedido)
 *     para asegurar que el Datamart, la Facturacion Electronica, el CRM de Kommo,
 *     los reportes de ventas y la varianza semanal continuen funcionando sin alteraciones.
 */
public class ProyectorPedidoLegacy {

	/**
	 * Guarda el pedido en pos_central y lo proyecta a pizzaamericana.
	 */
	public static boolean proyectarPedido(Connection con, int idPedidoCentral, int idTienda, int idCliente,
			MotorSolicitud solicitud, MotorResultado resultado, String usuario) {
		return proyectarPedidoRetornandoIdPos(con, idPedidoCentral, idTienda, idCliente, solicitud, resultado, usuario) > 0;
	}

	/**
	 * Guarda el pedido en pos_central y lo proyecta a pizzaamericana, retornando el id de pedido generado en pos_central.pedido.
	 */
	public static int proyectarPedidoRetornandoIdPos(Connection con, int idPedidoCentral, int idTienda, int idCliente,
			MotorSolicitud solicitud, MotorResultado resultado, String usuario) {

		if (idPedidoCentral <= 0 || resultado == null || !MotorResultado.OK.equals(resultado.estado)) {
			return 0;
		}

		try {
			// 1. Guardar en pos_central.pedido
			String sqlPosPed = "insert into pos_central.pedido (idtienda, total_bruto, impuesto, total_neto, idcliente, "
					+ "fechapedido, idpedidocontact, usuariopedido, tiempopedido, idtipopedido, idestado, programado, hora_programado) "
					+ "values (?,?,?,?,?,current_date(),?,?,?,?,1,?,?)";

			int idPedidoPosGenerado = 0;
			try (PreparedStatement ps = con.prepareStatement(sqlPosPed, Statement.RETURN_GENERATED_KEYS)) {
				double totalNeto = resultado.total;
				double totalBruto = totalNeto / 1.08;
				double valorImpuesto = totalNeto - totalBruto;

				ps.setInt(1, idTienda);
				ps.setDouble(2, totalBruto);
				ps.setDouble(3, valorImpuesto);
				ps.setDouble(4, totalNeto);
				ps.setInt(5, idCliente);
				ps.setInt(6, idPedidoCentral);
				ps.setString(7, usuario != null && !usuario.trim().isEmpty() ? usuario : "MOTOR");
				ps.setInt(8, 30);
				ps.setInt(9, solicitud.contexto != null ? solicitud.contexto.idtipopedido : 1);
				ps.setString(10, solicitud.contexto != null && solicitud.contexto.programado ? "S" : "N");
				ps.setString(11,
						solicitud.contexto != null && solicitud.contexto.horaProgramado != null
								? solicitud.contexto.horaProgramado
								: "");
				ps.executeUpdate();
				try (ResultSet rs = ps.getGeneratedKeys()) {
					if (rs.next()) {
						idPedidoPosGenerado = rs.getInt(1);
					}
				}
			}

			CatalogoEquivalencias eq = cargarCatalogoEquivalencias(con);

			// 2. Guardar lineas en pos_central.detalle_pedido en formato POS de dos mitades
			List<MotorResultado.Linea> lineasPos = ConectorTiendaPos.normalizarLineasParaPos(resultado.lineas, eq.posTipo);
			String sqlPosDet = "insert into pos_central.detalle_pedido (idpedidotienda, idtienda, idproducto, cantidad, "
					+ "valorunitario, valortotal, valorimpuesto, iddetalle_pedido_master, iddetalle_modificador) "
					+ "values (?,?,?,?,?,?,?,?,?)";

			Map<Integer, Integer> mapaRefToIdDetalle = new HashMap<Integer, Integer>();
			try (PreparedStatement ps = con.prepareStatement(sqlPosDet, Statement.RETURN_GENERATED_KEYS)) {
				for (MotorResultado.Linea l : lineasPos) {
					ps.setInt(1, idPedidoPosGenerado > 0 ? idPedidoPosGenerado : idPedidoCentral);
					ps.setInt(2, idTienda);
					ps.setInt(3, l.idproducto);
					ps.setDouble(4, l.cantidad);
					ps.setDouble(5, l.valorUnitario);
					ps.setDouble(6, l.valorTotal);
					double impLinea = (l.valorTotal > 0) ? (l.valorTotal - (l.valorTotal / 1.08)) : 0.0;
					ps.setDouble(7, impLinea);
					int masterId = (l.refMaster > 0 && mapaRefToIdDetalle.containsKey(l.refMaster))
							? mapaRefToIdDetalle.get(l.refMaster)
							: l.refMaster;
					int modId = (l.refModificador > 0 && mapaRefToIdDetalle.containsKey(l.refModificador))
							? mapaRefToIdDetalle.get(l.refModificador)
							: 0;
					ps.setInt(8, masterId);
					ps.setInt(9, modId);
					ps.executeUpdate();
					try (ResultSet rs = ps.getGeneratedKeys()) {
						if (rs.next()) {
							mapaRefToIdDetalle.put(l.ref, rs.getInt(1));
						}
					}
				}
			}

			// 3. Proyeccion hacia pizzaamericana.detalle_pedido
			limpiarDetalleLegacy(con, idPedidoCentral);

			// Agrupar hijas por refMaster manteniendo orden
			Map<Integer, List<MotorResultado.Linea>> hijasPorMaster = new HashMap<Integer, List<MotorResultado.Linea>>();
			for (MotorResultado.Linea l : resultado.lineas) {
				if (l.refMaster > 0) {
					if (!hijasPorMaster.containsKey(l.refMaster)) {
						hijasPorMaster.put(l.refMaster, new ArrayList<MotorResultado.Linea>());
					}
					hijasPorMaster.get(l.refMaster).add(l);
				}
			}

			String sqlLegDet = "insert into pizzaamericana.detalle_pedido "
					+ "(idproducto, idpedido, cantidad, idespecialidad1, idespecialidad2, "
					+ "valorUnitario, valorTotal, adicion, observacion, "
					+ "idsabortipoliquido, idexcepcion, modespecialidad1, modespecialidad2) "
					+ "values (?,?,?,?,?,?,?,?,?,?,?,?,?)";

			String sqlAdiDet = "insert into pizzaamericana.adicion_detalle_pedido "
					+ "(iddetallepedidopadre, iddetallepedidoadicion, idespecialidad1, idespecialidad2, cantidad1, cantidad2) "
					+ "values (?,?,?,?,?,?)";

			String sqlModDet = "insert into pizzaamericana.modificador_detalle_pedido "
					+ "(iddetallepedidopadre, idproductoespecialidad1, idproductoespecialidad2, cantidad, iddetallepedidoasociado) "
					+ "values (?,?,?,?,?)";

			int solicitudIdx = 0;
			try (PreparedStatement psDet = con.prepareStatement(sqlLegDet, Statement.RETURN_GENERATED_KEYS)) {
				for (MotorResultado.Linea l : resultado.lineas) {
					if (l.refMaster != 0) {
						continue;
					}

					boolean esDomicilio = "DOMICILIO".equals(l.origen);
					String obsMaster = "";
					if (!esDomicilio && solicitud != null && solicitud.lineas != null
							&& solicitudIdx < solicitud.lineas.size()) {
						String obsSol = solicitud.lineas.get(solicitudIdx).observacion;
						if (obsSol != null) {
							obsMaster = obsSol.trim();
						}
						solicitudIdx++;
					}

					int[] masterResolved = resolverProductoMasterLegacy(eq, l, esDomicilio);
					int idProdMaster = masterResolved[0];
					int idExcepcionMaster = masterResolved[1];
					int idSaborMaster = masterResolved[2];

					int esp1 = 0;
					int esp2 = 0;
					StringBuilder modEsp1 = new StringBuilder();
					StringBuilder modEsp2 = new StringBuilder();
					StringBuilder adicionesText = new StringBuilder();
					Map<Integer, Integer> refToMitad = new HashMap<Integer, Integer>();
					Set<Integer> refsEspecialidad = new HashSet<Integer>();

					double totalPadre = l.valorTotal;
					List<AdicionPendiente> adicionesSeparadas = new ArrayList<AdicionPendiente>();
					List<ModificadorPendiente> modificadoresPendientes = new ArrayList<ModificadorPendiente>();
					List<MotorResultado.Linea> incluidosPendientes = new ArrayList<MotorResultado.Linea>();

					List<MotorResultado.Linea> hijas = hijasPorMaster.get(l.ref);
					if (hijas != null) {
						// Pasada 1: resolver especialidades y mitades primero para enlazar modificadores y adiciones
						for (MotorResultado.Linea h : hijas) {
							if (!"MODIFICADOR".equals(h.origen) && !"INCLUIDO".equals(h.origen)
									&& esEspecialidad(eq, h)) {
								int espId = resolverEspecialidadLegacy(eq, h);
								if (espId > 0) {
									if (h.mitad == 2) {
										if (esp2 == 0) {
											esp2 = espId;
										} else if (esp1 == 0) {
											esp1 = espId;
										}
										refToMitad.put(h.ref, 2);
									} else if (h.mitad == 1) {
										if (esp1 == 0) {
											esp1 = espId;
										} else if (esp2 == 0) {
											esp2 = espId;
										}
										refToMitad.put(h.ref, 1);
									} else {
										if (esp1 == 0) {
											esp1 = espId;
											refToMitad.put(h.ref, 1);
										} else if (esp2 == 0) {
											esp2 = espId;
											refToMitad.put(h.ref, 2);
										}
									}
									totalPadre += h.valorTotal;
									refsEspecialidad.add(h.ref);
								}
							}
						}

						// Pasada 2: modificadores, bebidas, adiciones y productos incluidos
						for (MotorResultado.Linea h : hijas) {
							if (refsEspecialidad.contains(h.ref)) {
								continue;
							}
							String nomH = textoHija(eq, h);
							String nomNorm = normalizar(nomH);

							if ("MODIFICADOR".equals(h.origen)) {
								int idModLegacy = resolverProductoSimpleLegacy(eq, h.idproducto, nomH);
								if (h.mitad == 0 && !refToMitad.isEmpty() && h.cantidad >= master.cantidad - 1e-6) {
									if (modEsp1.length() == 0) modEsp1.append(" ");
									modEsp1.append(nomH).append(" / ");
									if (modEsp2.length() == 0) modEsp2.append(" ");
									modEsp2.append(nomH).append(" / ");
									double cantMitad = h.cantidad / 2.0;
									double valMitad = h.valorTotal / 2.0;
									modificadoresPendientes.add(new ModificadorPendiente(
											idModLegacy, 1, cantMitad, h.valorUnitario, valMitad));
									modificadoresPendientes.add(new ModificadorPendiente(
											idModLegacy, 2, cantMitad, h.valorUnitario, valMitad));
								} else {
									int half = (h.mitad == 1 || h.mitad == 2) ? h.mitad
											: (refToMitad.containsKey(h.refModificador)
													? refToMitad.get(h.refModificador)
													: 1);
									StringBuilder sbMod = (half == 2) ? modEsp2 : modEsp1;
									if (sbMod.length() == 0) {
										sbMod.append(" ");
									}
									sbMod.append(nomH).append(" / ");
									modificadoresPendientes.add(new ModificadorPendiente(
											idModLegacy, half, h.cantidad, h.valorUnitario, h.valorTotal));
								}
							} else if (esBebida(eq, h)) {
								if (nomNorm.startsWith("no desea")) {
									totalPadre += h.valorTotal;
									continue;
								}
								int saborId = resolverSaborLegacy(eq, h.idproducto, nomH);
								if (saborId > 0 && idSaborMaster == 0) {
									idSaborMaster = saborId;
									totalPadre += h.valorTotal;
								} else {
									if (adicionesText.length() > 0) {
										adicionesText.append(", ");
									}
									adicionesText.append(nomH);
									if (h.valorTotal > 0 || "INCLUIDO".equals(h.origen)) {
										incluidosPendientes.add(h);
									} else {
										totalPadre += h.valorTotal;
									}
								}
							} else if (h.esAdicion || "A".equalsIgnoreCase(eq.posTipo.get(h.idproducto))) {
								if (adicionesText.length() > 0) {
									adicionesText.append(", ");
								}
								String labelAd = nomH;
								if (h.cantidad < 1.0) {
									labelAd += (h.mitad > 0 ? " (1/2 M" + h.mitad + ")" : " (1/2)");
								}
								adicionesText.append(labelAd);
								int idAdLegacy = resolverProductoSimpleLegacy(eq, h.idproducto, nomH);
								adicionesSeparadas.add(new AdicionPendiente(
										idAdLegacy, h.cantidad, h.valorUnitario, h.valorTotal, h.mitad));
							} else {
								incluidosPendientes.add(h);
							}
						}
					}

					double valUnitPadre = l.cantidad > 0 ? (totalPadre / l.cantidad) : totalPadre;
					int idDetallePadre = insertarDetalleLegacy(
							psDet, idProdMaster, idPedidoCentral, l.cantidad, esp1, esp2,
							valUnitPadre, totalPadre, adicionesText.toString(), obsMaster,
							idSaborMaster, idExcepcionMaster, modEsp1.toString(), modEsp2.toString());

					if (idDetallePadre > 0) {
						// Insertar filas separadas de adiciones + relacion en adicion_detalle_pedido
						for (AdicionPendiente ad : adicionesSeparadas) {
							int idDetAd = insertarDetalleLegacy(
									psDet, ad.idProductoLegacy, idPedidoCentral, ad.cantidad, 0, 0,
									ad.valorUnitario, ad.valorTotal, "", "", 0, 0, "", "");
							if (idDetAd > 0) {
								insertarAdicionRelacionLegacy(con, sqlAdiDet, idDetallePadre, idDetAd, esp1, esp2, ad);
							}
						}

						// Insertar modificadores CON/SIN (y fila separada si tiene costo)
						for (ModificadorPendiente mp : modificadoresPendientes) {
							int idDetModAsoc = 0;
							if (mp.valorTotal > 0) {
								idDetModAsoc = insertarDetalleLegacy(
										psDet, mp.idProductoLegacy, idPedidoCentral, mp.cantidad, 0, 0,
										mp.valorUnitario, mp.valorTotal, "", "", 0, 0, "", "");
							}
							insertarModificadorRelacionLegacy(con, sqlModDet, idDetallePadre, mp, idDetModAsoc);
						}

						// Insertar productos incluidos y opciones adicionales distintas de especialidad/bebida
						for (MotorResultado.Linea inc : incluidosPendientes) {
							String nomInc = textoHija(eq, inc);
							int idIncLegacy = resolverProductoSimpleLegacy(eq, inc.idproducto, nomInc);
							String obsInc = inc.valorTotal <= 0 ? ("Producto Incluido-" + idDetallePadre) : "";
							insertarDetalleLegacy(
									psDet, idIncLegacy, idPedidoCentral, inc.cantidad, 0, 0,
									inc.valorUnitario, inc.valorTotal, "", obsInc, 0, 0, "", "");
						}
					}
				}
			}

			// 4. Actualizar totales en pizzaamericana.pedido con regla fiscal oficial (Impoconsumo 8%)
			double totalNetoAct = resultado.total;
			double totalBrutoAct = totalNetoAct / 1.08;
			double valorImpuestoAct = totalNetoAct - totalBrutoAct;
			String sqlUpdPed = "update pizzaamericana.pedido set total_bruto = ?, impuesto = ?, descuento = ?, total_neto = ? where idpedido = ?";
			try (PreparedStatement ps = con.prepareStatement(sqlUpdPed)) {
				ps.setDouble(1, totalBrutoAct);
				ps.setDouble(2, valorImpuestoAct);
				ps.setDouble(3, resultado.descuento);
				ps.setDouble(4, totalNetoAct);
				ps.setInt(5, idPedidoCentral);
				ps.executeUpdate();
			}

			return idPedidoPosGenerado > 0 ? idPedidoPosGenerado : idPedidoCentral;

		} catch (Throwable t) {
			System.out.println("ERROR en ProyectorPedidoLegacy: " + t.getMessage());
			t.printStackTrace();
			return 0;
		}
	}

	private static class CatalogoEquivalencias {
		final Map<Integer, String> posDesc = new HashMap<Integer, String>();
		final Map<Integer, String> posTipo = new HashMap<Integer, String>();
		final Map<Integer, Integer> posToProdCentral = new HashMap<Integer, Integer>();
		final Map<Integer, Integer> posToEspCentral = new HashMap<Integer, Integer>();
		final Map<Integer, Integer> posToSaborCentral = new HashMap<Integer, Integer>();
		final Map<Integer, int[]> posToExcCentral = new HashMap<Integer, int[]>();
		final Set<Integer> legacyProdIds = new HashSet<Integer>();
		final Map<Integer, String> legacyProdNormById = new HashMap<Integer, String>();
		final Map<String, Integer> legacyProdByNameNorm = new HashMap<String, Integer>();
		final Map<String, Integer> legacyEspByNameNorm = new HashMap<String, Integer>();
		final Map<Integer, Integer> legacySaborToProd = new HashMap<Integer, Integer>();
		final Map<String, Integer> legacySaborByNameNorm = new HashMap<String, Integer>();
	}

	private static class AdicionPendiente {
		final int idProductoLegacy;
		final double cantidad;
		final double valorUnitario;
		final double valorTotal;
		final int mitad;

		AdicionPendiente(int idProductoLegacy, double cantidad, double valorUnitario, double valorTotal, int mitad) {
			this.idProductoLegacy = idProductoLegacy;
			this.cantidad = cantidad;
			this.valorUnitario = valorUnitario;
			this.valorTotal = valorTotal;
			this.mitad = mitad;
		}
	}

	private static class ModificadorPendiente {
		final int idProductoLegacy;
		final int half;
		final double cantidad;
		final double valorUnitario;
		final double valorTotal;

		ModificadorPendiente(int idProductoLegacy, int half, double cantidad, double valorUnitario, double valorTotal) {
			this.idProductoLegacy = idProductoLegacy;
			this.half = half;
			this.cantidad = cantidad;
			this.valorUnitario = valorUnitario;
			this.valorTotal = valorTotal;
		}
	}

	private static void limpiarDetalleLegacy(Connection con, int idPedidoCentral) throws Exception {
		try (PreparedStatement ps = con.prepareStatement(
				"delete from pizzaamericana.modificador_detalle_pedido where iddetallepedidopadre in (select iddetalle_pedido from pizzaamericana.detalle_pedido where idpedido = ?)")) {
			ps.setInt(1, idPedidoCentral);
			ps.executeUpdate();
		} catch (Exception ignorada) {
		}
		try (PreparedStatement ps = con.prepareStatement(
				"delete from pizzaamericana.adicion_detalle_pedido where iddetallepedidopadre in (select iddetalle_pedido from pizzaamericana.detalle_pedido where idpedido = ?)")) {
			ps.setInt(1, idPedidoCentral);
			ps.executeUpdate();
		} catch (Exception ignorada) {
		}
		try (PreparedStatement ps = con.prepareStatement(
				"delete from pizzaamericana.detalle_pedido where idpedido = ?")) {
			ps.setInt(1, idPedidoCentral);
			ps.executeUpdate();
		}
	}

	private static CatalogoEquivalencias cargarCatalogoEquivalencias(Connection con) throws Exception {
		CatalogoEquivalencias eq = new CatalogoEquivalencias();

		try (PreparedStatement ps = con
				.prepareStatement("select idproducto, descripcion, tipo_producto from pos_central.producto");
				ResultSet rs = ps.executeQuery()) {
			while (rs.next()) {
				int id = rs.getInt(1);
				eq.posDesc.put(id, rs.getString(2));
				eq.posTipo.put(id, rs.getString(3));
			}
		}

		try (PreparedStatement ps = con
				.prepareStatement("select idproducto, nombre from pizzaamericana.producto");
				ResultSet rs = ps.executeQuery()) {
			while (rs.next()) {
				int id = rs.getInt(1);
				String nom = rs.getString(2);
				eq.legacyProdIds.add(id);
				String n = normalizar(nom);
				if (!n.isEmpty()) {
					eq.legacyProdNormById.put(id, n);
					if (!eq.legacyProdByNameNorm.containsKey(n)) {
						eq.legacyProdByNameNorm.put(n, id);
					}
				}
			}
		} catch (Exception ignorada) {
		}

		try (PreparedStatement ps = con.prepareStatement(
				"select tipo, idproducto_central, idespecialidad_central, idsabor_central, idexcepcion_central, idproducto_pos "
						+ "from pos_central.equivalencia_producto");
				ResultSet rs = ps.executeQuery()) {
			while (rs.next()) {
				String tipo = rs.getString(1);
				int idProdCentral = rs.getInt(2);
				int idEspCentral = rs.getInt(3);
				int idSaborCentral = rs.getInt(4);
				int idExcCentral = rs.getInt(5);
				int idPos = rs.getInt(6);
				if (idPos <= 0) {
					continue;
				}
				if ("PRODUCTO".equalsIgnoreCase(tipo) && idProdCentral > 0) {
					String posNorm = normalizar(eq.posDesc.get(idPos));
					String legNorm = eq.legacyProdNormById.get(idProdCentral);
					boolean matchExacto = !posNorm.isEmpty() && posNorm.equals(legNorm);
					if (!eq.posToProdCentral.containsKey(idPos) || matchExacto) {
						eq.posToProdCentral.put(idPos, idProdCentral);
					}
				} else if ("EXCEPCION".equalsIgnoreCase(tipo) && idProdCentral > 0 && idExcCentral > 0) {
					if (!eq.posToExcCentral.containsKey(idPos)) {
						eq.posToExcCentral.put(idPos, new int[] { idProdCentral, idExcCentral });
					}
				} else if ("ESPECIALIDAD".equalsIgnoreCase(tipo) && idEspCentral > 0) {
					if (!eq.posToEspCentral.containsKey(idPos)) {
						eq.posToEspCentral.put(idPos, idEspCentral);
					}
				} else if ("SABOR".equalsIgnoreCase(tipo) && idSaborCentral > 0) {
					if (!eq.posToSaborCentral.containsKey(idPos)) {
						eq.posToSaborCentral.put(idPos, idSaborCentral);
					}
				}
				if (idEspCentral > 0 && !eq.posToEspCentral.containsKey(idPos)) {
					eq.posToEspCentral.put(idPos, idEspCentral);
				}
				if (idSaborCentral > 0 && !eq.posToSaborCentral.containsKey(idPos)) {
					eq.posToSaborCentral.put(idPos, idSaborCentral);
				}
			}
		}

		try (PreparedStatement ps = con
				.prepareStatement("select idespecialidad, nombre from pizzaamericana.especialidad");
				ResultSet rs = ps.executeQuery()) {
			while (rs.next()) {
				String n = normalizar(rs.getString(2));
				if (!n.isEmpty() && !eq.legacyEspByNameNorm.containsKey(n)) {
					eq.legacyEspByNameNorm.put(n, rs.getInt(1));
				}
			}
		} catch (Exception ignorada) {
		}

		try (PreparedStatement ps = con
				.prepareStatement("select idsabor_x_tipo_liquido, descripcion, idproducto from pizzaamericana.sabor_x_tipo_liquido");
				ResultSet rs = ps.executeQuery()) {
			while (rs.next()) {
				int idSabor = rs.getInt(1);
				String desc = rs.getString(2);
				int idProd = rs.getInt(3);
				if (idProd > 0) {
					eq.legacySaborToProd.put(idSabor, idProd);
				}
				String n = normalizar(desc);
				if (!n.isEmpty() && !eq.legacySaborByNameNorm.containsKey(n)) {
					eq.legacySaborByNameNorm.put(n, idSabor);
				}
			}
		} catch (Exception ignorada) {
		}

		return eq;
	}

	private static int[] resolverProductoMasterLegacy(CatalogoEquivalencias eq, MotorResultado.Linea l,
			boolean esDomicilio) {
		int posId = l.idproducto;
		String desc = textoHija(eq, l);

		if (esDomicilio) {
			Integer mapped = eq.posToProdCentral.get(posId);
			if (mapped != null && mapped > 0 && (eq.legacyProdIds.isEmpty() || eq.legacyProdIds.contains(mapped))) {
				return new int[] { mapped, 0, 0 };
			}
			if (l.valorTotal <= 0 && eq.legacyProdIds.contains(247)) {
				return new int[] { 247, 0, 0 };
			}
			if (l.valorTotal > 0 && l.valorTotal <= 2500 && eq.legacyProdIds.contains(304)) {
				return new int[] { 304, 0, 0 };
			}
			if (eq.legacyProdIds.contains(246)) {
				return new int[] { 246, 0, 0 };
			}
			return new int[] { mapped != null && mapped > 0 ? mapped : posId, 0, 0 };
		}

		if (eq.posToExcCentral.containsKey(posId)) {
			int[] exc = eq.posToExcCentral.get(posId);
			return new int[] { exc[0], exc[1], 0 };
		}

		if (eq.posToProdCentral.containsKey(posId)) {
			return new int[] { eq.posToProdCentral.get(posId), 0, 0 };
		}

		if (eq.posToSaborCentral.containsKey(posId)) {
			int idSabor = eq.posToSaborCentral.get(posId);
			int idProd = resolverProductoSaborLegacy(eq, idSabor, desc, posId);
			return new int[] { idProd, 0, idSabor };
		}

		return new int[] { resolverProductoSimpleLegacy(eq, posId, desc), 0, 0 };
	}

	private static int resolverProductoSaborLegacy(CatalogoEquivalencias eq, int idSabor, String desc, int posId) {
		Integer byName = eq.legacyProdByNameNorm.get(normalizar(desc));
		if (byName != null && byName > 0) {
			return byName;
		}
		Integer bySabor = eq.legacySaborToProd.get(idSabor);
		if (bySabor != null && bySabor > 0 && (eq.legacyProdIds.isEmpty() || eq.legacyProdIds.contains(bySabor))) {
			return bySabor;
		}
		return resolverProductoSimpleLegacy(eq, posId, desc);
	}

	private static int resolverProductoSimpleLegacy(CatalogoEquivalencias eq, int posId, String desc) {
		if (eq.posToProdCentral.containsKey(posId)) {
			return eq.posToProdCentral.get(posId);
		}
		if (eq.posToExcCentral.containsKey(posId)) {
			return eq.posToExcCentral.get(posId)[0];
		}
		String norm = normalizar(desc);
		if (!norm.isEmpty() && eq.legacyProdByNameNorm.containsKey(norm)) {
			return eq.legacyProdByNameNorm.get(norm);
		}
		if (eq.posToSaborCentral.containsKey(posId)) {
			Integer bySabor = eq.legacySaborToProd.get(eq.posToSaborCentral.get(posId));
			if (bySabor != null && bySabor > 0) {
				return bySabor;
			}
		}
		if (eq.legacyProdIds.contains(posId)) {
			return posId;
		}
		return posId;
	}

	private static boolean esEspecialidad(CatalogoEquivalencias eq, MotorResultado.Linea h) {
		if (eq.posToEspCentral.containsKey(h.idproducto)) {
			return true;
		}
		String tipo = eq.posTipo.get(h.idproducto);
		if ("D".equalsIgnoreCase(tipo)) {
			return true;
		}
		if (h.esAdicion || "A".equalsIgnoreCase(tipo) || "G".equalsIgnoreCase(tipo)) {
			return false;
		}
		return resolverEspecialidadPorNombre(eq, textoHija(eq, h)) > 0;
	}

	private static int resolverEspecialidadLegacy(CatalogoEquivalencias eq, MotorResultado.Linea h) {
		Integer espId = eq.posToEspCentral.get(h.idproducto);
		if (espId != null && espId > 0) {
			return espId;
		}
		return resolverEspecialidadPorNombre(eq, textoHija(eq, h));
	}

	private static int resolverEspecialidadPorNombre(CatalogoEquivalencias eq, String desc) {
		String norm = normalizar(desc);
		if (norm.isEmpty()) {
			return 0;
		}
		Integer exact = eq.legacyEspByNameNorm.get(norm);
		if (exact != null && exact > 0) {
			return exact;
		}
		String sinTam = norm.replaceAll("\\s+(xl|gd|md|pz|xg|xgrande|grande|mediana|pizzeta)$", "").trim();
		Integer byStrip = eq.legacyEspByNameNorm.get(sinTam);
		return byStrip != null ? byStrip : 0;
	}

	private static boolean esBebida(CatalogoEquivalencias eq, MotorResultado.Linea h) {
		if (eq.posToSaborCentral.containsKey(h.idproducto)) {
			return true;
		}
		String tipo = eq.posTipo.get(h.idproducto);
		if ("G".equalsIgnoreCase(tipo)) {
			return true;
		}
		String norm = normalizar(textoHija(eq, h));
		return !norm.isEmpty() && eq.legacySaborByNameNorm.containsKey(norm);
	}

	private static int resolverSaborLegacy(CatalogoEquivalencias eq, int posId, String desc) {
		Integer mapped = eq.posToSaborCentral.get(posId);
		if (mapped != null && mapped > 0) {
			return mapped;
		}
		String norm = normalizar(desc);
		if (!norm.isEmpty()) {
			Integer byName = eq.legacySaborByNameNorm.get(norm);
			if (byName != null && byName > 0) {
				return byName;
			}
			String sinEsp = norm.replaceAll("\\(esp\\)$", "").trim();
			Integer bySinEsp = eq.legacySaborByNameNorm.get(sinEsp);
			if (bySinEsp != null && bySinEsp > 0) {
				return bySinEsp;
			}
		}
		return 0;
	}

	private static String textoHija(CatalogoEquivalencias eq, MotorResultado.Linea l) {
		if (l.descripcion != null && !l.descripcion.trim().isEmpty()) {
			return l.descripcion.trim();
		}
		String d = eq.posDesc.get(l.idproducto);
		return (d != null && !d.trim().isEmpty()) ? d.trim() : ("Item " + l.idproducto);
	}

	private static int insertarDetalleLegacy(PreparedStatement ps, int idProducto, int idPedido, double cantidad,
			int esp1, int esp2, double valUnitario, double valTotal, String adicion, String observacion,
			int idSabor, int idExcepcion, String modEsp1, String modEsp2) throws Exception {
		ps.setInt(1, idProducto);
		ps.setInt(2, idPedido);
		ps.setDouble(3, cantidad);
		ps.setInt(4, esp1);
		ps.setInt(5, esp2);
		ps.setDouble(6, valUnitario);
		ps.setDouble(7, valTotal);
		ps.setString(8, adicion != null ? adicion : "");
		ps.setString(9, observacion != null ? observacion : "");
		ps.setInt(10, idSabor);
		ps.setInt(11, idExcepcion);
		ps.setString(12, modEsp1 != null ? modEsp1 : "");
		ps.setString(13, modEsp2 != null ? modEsp2 : "");
		ps.executeUpdate();
		try (ResultSet rs = ps.getGeneratedKeys()) {
			if (rs.next()) {
				return rs.getInt(1);
			}
		}
		return 0;
	}

	private static void insertarAdicionRelacionLegacy(Connection con, String sqlAdiDet, int idDetallePadre,
			int idDetAd, int esp1, int esp2, AdicionPendiente ad) {
		try (PreparedStatement ps = con.prepareStatement(sqlAdiDet)) {
			if (ad.mitad == 1) {
				ps.setInt(1, idDetallePadre);
				ps.setInt(2, idDetAd);
				ps.setInt(3, esp1);
				ps.setInt(4, 0);
				ps.setDouble(5, ad.cantidad);
				ps.setDouble(6, 0);
				ps.executeUpdate();
			} else if (ad.mitad == 2) {
				ps.setInt(1, idDetallePadre);
				ps.setInt(2, idDetAd);
				ps.setInt(3, 0);
				ps.setInt(4, esp2 > 0 ? esp2 : esp1);
				ps.setDouble(5, 0);
				ps.setDouble(6, ad.cantidad);
				ps.executeUpdate();
			} else if (esp1 > 0 && esp2 > 0) {
				ps.setInt(1, idDetallePadre);
				ps.setInt(2, idDetAd);
				ps.setInt(3, esp1);
				ps.setInt(4, 0);
				ps.setDouble(5, 0.5 * ad.cantidad);
				ps.setDouble(6, 0);
				ps.executeUpdate();

				ps.setInt(1, idDetallePadre);
				ps.setInt(2, idDetAd);
				ps.setInt(3, 0);
				ps.setInt(4, esp2);
				ps.setDouble(5, 0);
				ps.setDouble(6, 0.5 * ad.cantidad);
				ps.executeUpdate();
			} else {
				ps.setInt(1, idDetallePadre);
				ps.setInt(2, idDetAd);
				ps.setInt(3, esp1);
				ps.setInt(4, 0);
				ps.setDouble(5, ad.cantidad);
				ps.setDouble(6, 0);
				ps.executeUpdate();
			}
		} catch (Exception ignorada) {
		}
	}

	private static void insertarModificadorRelacionLegacy(Connection con, String sqlModDet, int idDetallePadre,
			ModificadorPendiente mp, int idDetModAsoc) {
		try (PreparedStatement ps = con.prepareStatement(sqlModDet)) {
			ps.setInt(1, idDetallePadre);
			ps.setInt(2, mp.half == 2 ? 0 : mp.idProductoLegacy);
			ps.setInt(3, mp.half == 2 ? mp.idProductoLegacy : 0);
			ps.setDouble(4, mp.cantidad);
			ps.setInt(5, idDetModAsoc);
			ps.executeUpdate();
		} catch (Exception ignorada) {
		}
	}

	private static String normalizar(String t) {
		if (t == null) {
			return "";
		}
		String sinAcentos = Normalizer.normalize(t.trim(), Normalizer.Form.NFD).replaceAll("\\p{M}", "");
		return sinAcentos.replaceAll("\\s+", " ").toLowerCase();
	}
}
