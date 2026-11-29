package capaDAOCC;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashMap;

import org.apache.log4j.Logger;

import conexionCC.ConexionBaseDatos;
import capaModeloCC.NovedadPlataforma;
import capaModeloCC.Tienda;

/**
 * Lee los pedidos de plataforma que las tiendas tuvieron que avanzar a mano, y les pega lo
 * que sabemos en el central.
 *
 * POR QUE EXISTE
 *
 * La novedad la escribe el POS en la base de CADA tienda (`pedido_novedad_plataforma`), y el
 * por que vive en el central. Juntarlos es lo unico que permite distinguir los dos casos, que
 * son opuestos y antes se veian iguales:
 *
 *   - la plataforma lo tiene entregado y solo no nos llego el aviso  -> benigno
 *   - la plataforma lo tiene CANCELADO y la tienda lo cobro          -> hay que conciliar
 *
 * Medido el 2026-11-29 en Manrique Piloto (14 dias): de 16 pedidos de DiDi avanzados a mano,
 * 11 estaban cancelados en la plataforma y en la tienda figuraban Entregado con valor
 * completo. Con Rappi pasa lo mismo.
 *
 * COMO LEE
 *
 * Una consulta por tienda, cada una con su propia conexion y su propio try: si una tienda
 * esta apagada se anota y se sigue con las demas. Una pantalla que se cae entera porque una
 * tienda no contesta no le sirve a nadie, y las tiendas se apagan todos los dias.
 */
public class NovedadPlataformaDAO {

	/** Las dos novedades que el POS escribe. */
	private static final String NOVEDADES =
			"'PEDIDO DE PLATAFORMA SE QUEDO EN ESTADO ESPERA','PEDIDO DE PLATAFORMA SIN ENTREGAR POR DOMICILIARIO'";

	/**
	 * Trae las novedades del rango en las tiendas pedidas.
	 *
	 * @param fechaDesde yyyy-MM-dd
	 * @param fechaHasta yyyy-MM-dd
	 * @param idTienda   0 para todas
	 * @param plataforma "DID", "RAP" o vacio para las dos
	 * @param tiendasSinRespuesta se llena con el nombre de las tiendas que no contestaron,
	 *                            para poder decirlo en pantalla en vez de mostrar un vacio
	 *                            que parece "no hubo novedades".
	 */
	public static ArrayList<NovedadPlataforma> obtenerNovedades(final String fechaDesde, final String fechaHasta,
			final int idTienda, final String plataforma, final ArrayList<String> tiendasSinRespuesta) {
		final Logger logger = Logger.getLogger("log_file");
		final ArrayList<NovedadPlataforma> novedades = new ArrayList<NovedadPlataforma>();
		final ArrayList<Tienda> tiendas = TiendaDAO.obtenerTiendas();

		for (int i = 0; i < tiendas.size(); i++) {
			final Tienda tienda = tiendas.get(i);
			if (tienda.getHosbd() == null || tienda.getHosbd().trim().isEmpty()) {
				continue;
			}
			if (idTienda > 0 && tienda.getIdTienda() != idTienda) {
				continue;
			}
			final ArrayList<NovedadPlataforma> deLaTienda = leerDeUnaTienda(tienda, fechaDesde, fechaHasta, logger);
			if (deLaTienda == null) {
				if (tiendasSinRespuesta != null) {
					tiendasSinRespuesta.add(tienda.getNombreTienda());
				}
				continue;
			}
			if (!deLaTienda.isEmpty()) {
				completarDesdeCentral(deLaTienda, tienda.getIdTienda(), logger);
			}
			for (int j = 0; j < deLaTienda.size(); j++) {
				final NovedadPlataforma nov = deLaTienda.get(j);
				//El filtro de plataforma se aplica DESPUES de cruzar contra el central, porque
				//la tienda no sabe de que plataforma es el pedido: eso solo esta en `pedido`.
				if (plataforma != null && !plataforma.trim().isEmpty()
						&& !plataforma.trim().equalsIgnoreCase(nov.getPlataforma())) {
					continue;
				}
				novedades.add(nov);
			}
		}
		return novedades;
	}

	/** Devuelve null -no una lista vacia- cuando la tienda no contesto. La diferencia importa. */
	private static ArrayList<NovedadPlataforma> leerDeUnaTienda(final Tienda tienda, final String fechaDesde,
			final String fechaHasta, final Logger logger) {
		final ConexionBaseDatos con = new ConexionBaseDatos();
		Connection con1 = null;
		try {
			con1 = con.obtenerConexionBDTiendaRemota(tienda.getHosbd());
			if (con1 == null) {
				return null;
			}
			final ArrayList<NovedadPlataforma> lista = new ArrayList<NovedadPlataforma>();
			final String consulta = "SELECT a.idpedidotienda, a.novedad, MIN(a.fecha) fecha, "
					+ " IFNULL((SELECT SUM(b.valortotal) FROM detalle_pedido b "
					+ "   WHERE b.idpedidotienda = a.idpedidotienda AND b.idmotivoanulacion IS NOT NULL),0) anulacion, "
					+ " IFNULL((SELECT SUM(d.descuentopesos) FROM pedido_descuento d "
					+ "   WHERE d.idpedido = a.idpedidotienda),0) descuento, "
					+ " IFNULL((SELECT e.total_neto FROM pedido e WHERE e.idpedidotienda = a.idpedidotienda),0) total, "
					+ " IFNULL((SELECT f.descripcion FROM pedido e JOIN estado f ON f.idestado = e.idestado "
					+ "   WHERE e.idpedidotienda = a.idpedidotienda),'') estado_tienda "
					+ " FROM pedido_novedad_plataforma a "
					+ " WHERE DATE(a.fecha) BETWEEN '" + fechaDesde + "' AND '" + fechaHasta + "'"
					+ " AND a.novedad IN (" + NOVEDADES + ")"
					+ " GROUP BY a.idpedidotienda, a.novedad ORDER BY MIN(a.fecha)";
			final Statement stm = con1.createStatement();
			final ResultSet rs = stm.executeQuery(consulta);
			while (rs.next()) {
				final NovedadPlataforma nov = new NovedadPlataforma();
				nov.setIdTienda(tienda.getIdTienda());
				nov.setNombreTienda(tienda.getNombreTienda());
				nov.setIdPedidoTienda(rs.getInt("idpedidotienda"));
				nov.setNovedad(rs.getString("novedad"));
				nov.setFecha(rs.getString("fecha"));
				nov.setValorAnulacion(rs.getDouble("anulacion"));
				nov.setValorDescuento(rs.getDouble("descuento"));
				nov.setValorTotal(rs.getDouble("total"));
				nov.setEstadoEnTienda(rs.getString("estado_tienda"));
				lista.add(nov);
			}
			rs.close();
			stm.close();
			con1.close();
			return lista;
		} catch (final Exception e) {
			logger.error("NovedadPlataformaDAO-" + tienda.getNombreTienda() + ": " + e.toString());
			try {
				if (con1 != null) {
					con1.close();
				}
			} catch (final Exception ex) {
			}
			return null;
		}
	}

	/**
	 * Le pega a cada novedad de que plataforma es, su numero de orden alla, que eventos nos
	 * mando y si alcanzamos a avisarle a la tienda.
	 *
	 * OJO: `numposheader` NO es unico entre tiendas, asi que el cruce filtra tambien por
	 * idtienda. Sin eso se mezclan pedidos de tiendas distintas, y el numero de orden que
	 * saldria seria el de otra tienda.
	 */
	private static void completarDesdeCentral(final ArrayList<NovedadPlataforma> novedades, final int idTienda,
			final Logger logger) {
		final StringBuilder ids = new StringBuilder();
		for (int i = 0; i < novedades.size(); i++) {
			if (ids.length() > 0) {
				ids.append(",");
			}
			ids.append(novedades.get(i).getIdPedidoTienda());
		}
		final ConexionBaseDatos con = new ConexionBaseDatos();
		Connection con1 = null;
		try {
			con1 = con.obtenerConexionBDPrincipal();
			final HashMap<Integer, String[]> dePedido = new HashMap<Integer, String[]>();
			final Statement stm1 = con1.createStatement();
			final ResultSet rs1 = stm1.executeQuery("SELECT numposheader, MAX(idordencomercio) idorden, "
					+ " MAX(origen) origen FROM pedido WHERE idtienda = " + idTienda
					+ " AND numposheader IN (" + ids.toString() + ") AND idordencomercio IS NOT NULL"
					+ " GROUP BY numposheader");
			while (rs1.next()) {
				dePedido.put(Integer.valueOf(rs1.getInt("numposheader")),
						new String[] { rs1.getString("idorden"), rs1.getString("origen") });
			}
			rs1.close();
			stm1.close();

			final HashMap<Integer, String[]> deEventos = new HashMap<Integer, String[]>();
			final Statement stm2 = con1.createStatement();
			final ResultSet rs2 = stm2.executeQuery("SELECT numposheader, "
					+ " GROUP_CONCAT(DISTINCT delivery_status ORDER BY delivery_status) eventos, "
					+ " MAX(CASE WHEN entregado = 0 THEN 1 ELSE 0 END) fallo "
					+ " FROM didi_estado_pendiente WHERE idtienda = " + idTienda
					+ " AND numposheader IN (" + ids.toString() + ") GROUP BY numposheader");
			while (rs2.next()) {
				deEventos.put(Integer.valueOf(rs2.getInt("numposheader")),
						new String[] { rs2.getString("eventos"), String.valueOf(rs2.getInt("fallo")) });
			}
			rs2.close();
			stm2.close();
			con1.close();

			for (int i = 0; i < novedades.size(); i++) {
				final NovedadPlataforma nov = novedades.get(i);
				final Integer llave = Integer.valueOf(nov.getIdPedidoTienda());
				final String[] ped = dePedido.get(llave);
				if (ped != null) {
					nov.setIdOrdenComercio(ped[0] == null ? "" : ped[0]);
					nov.setPlataforma(ped[1] == null ? "" : ped[1].trim());
				}
				final String[] eve = deEventos.get(llave);
				if (eve == null) {
					//Que no haya fila es informacion, no un vacio: la plataforma nunca nos
					//mando un cambio de estado. En Rappi es lo normal, esa tabla no es suya.
					nov.setEventosRecibidos("ninguno");
				} else {
					nov.setEventosRecibidos(eve[0] == null ? "ninguno" : eve[0]);
					nov.setFalloEnvioATienda("1".equals(eve[1]));
				}
			}
		} catch (final Exception e) {
			logger.error("NovedadPlataformaDAO-completarDesdeCentral: " + e.toString());
			try {
				if (con1 != null) {
					con1.close();
				}
			} catch (final Exception ex) {
			}
		}
	}
}
