package capaDAOCC;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import org.apache.log4j.Logger;

import conexionCC.ConexionBaseDatos;

/**
 * La regla "un codigo promocional no se combina con promociones", en UN solo sitio.
 *
 * Cada oferta dice si se puede combinar (oferta.acumula_promocion). Por defecto NO.
 * La usan los tres caminos por donde entra un codigo:
 *
 *   Tienda (POS)              servicio CodigoPromocional           manda los ids de producto del pedido
 *   Contact center nuevo      GetValidarCodigoPromocional y        manda / calcula los ids de producto
 *                             MotorFinalizarPedido
 *   Contact center anterior   GetValidarCodigoPromocional          manda el numero del pedido del central
 *
 * QUE CUENTA COMO PROMOCION
 *
 * Con ids de producto del POS (tienda y tomador nuevo), cualquiera de estas tres:
 *   - pos_central.producto.promocion = 'S'  (Max, Insuperables, 50%...)
 *   - el producto esta en el catalogo de promociones de Mercadeo (promocion_reporte / _item,
 *     activos): ahi estan las que no tienen la marca (Futbolero, Volante Para Todos, plataformas...)
 *   - la propia tienda lo tiene marcado como promocion y el central todavia no lo conoce
 *     (una promocion creada solo en las tiendas)
 *
 * En el tomador anterior, una linea con precio de excepcion (detalle_pedido.idexcepcion). No cuentan:
 *   - las excepciones que se pagan con puntos: es el cliente gastando sus puntos, no una promocion
 *   - la excepcion que la misma oferta del codigo entrega
 *
 * Si todavia no se ha corrido el SQL que crea la columna, la regla queda APAGADA (todo se puede
 * combinar), para que desplegar el war antes que el SQL no deje a nadie sin redimir.
 */
public class AcumulacionPromoDAO {

	/** MySQL: "Unknown column". */
	private static final int COLUMNA_NO_EXISTE = 1054;

	/** Tope de ids que se aceptan de afuera: un pedido real no llega ni cerca. */
	private static final int MAXIMO_PRODUCTOS = 200;

	private AcumulacionPromoDAO() {
	}

	/** Lo que hay que saber del pedido para decidir. */
	public static class Pedido {
		/** Ids de producto del POS. */
		public final Set<Integer> productos = new LinkedHashSet<Integer>();
		/** De esos, los que la tienda tiene marcados como promocion en su propia base. */
		public final Set<Integer> marcadosPorTienda = new LinkedHashSet<Integer>();
		/** Pedido del tomador anterior (pizzaamericana.pedido), o 0. */
		public int idPedidoCentral;

		public boolean vacio() {
			return productos.isEmpty() && marcadosPorTienda.isEmpty() && idPedidoCentral <= 0;
		}
	}

	/** Arma el pedido con lo que llega por la URL: listas "480,12,7" y/o el numero del pedido del central. */
	public static Pedido pedido(final String productos, final String marcados, final String idPedidoCentral) {
		final Pedido p = new Pedido();
		p.productos.addAll(ids(productos));
		p.marcadosPorTienda.addAll(ids(marcados));
		try {
			p.idPedidoCentral = idPedidoCentral == null ? 0 : Integer.parseInt(idPedidoCentral.trim());
		} catch (final NumberFormatException e) {
			p.idPedidoCentral = 0;
		}
		return p;
	}

	/** Los enteros positivos de una lista separada por comas; lo demas se ignora. */
	public static Set<Integer> ids(final String lista) {
		final Set<Integer> r = new LinkedHashSet<Integer>();
		if (lista == null) {
			return r;
		}
		for (final String parte : lista.split(",")) {
			final String t = parte.trim();
			if (t.matches("[0-9]{1,9}") && Integer.parseInt(t) > 0) {
				r.add(Integer.valueOf(t));
				if (r.size() >= MAXIMO_PRODUCTOS) {
					break;
				}
			}
		}
		return r;
	}

	/**
	 * El motivo por el que esta oferta no se puede usar en este pedido, o null si se puede (porque la
	 * oferta permite combinarse o porque el pedido no tiene promociones).
	 */
	public static String rechazo(final Connection cn, final int idOferta, final Pedido p) throws SQLException {
		if (p == null || p.vacio() || ofertaPermiteCombinar(cn, idOferta)) {
			return null;
		}
		final Set<String> promos = new LinkedHashSet<String>();
		if (!p.productos.isEmpty() || !p.marcadosPorTienda.isEmpty()) {
			promos.addAll(promocionesPorProducto(cn, p.productos, p.marcadosPorTienda));
		}
		if (p.idPedidoCentral > 0) {
			promos.addAll(promocionesDelPedidoCentral(cn, p.idPedidoCentral, idOferta));
		}
		return mensaje(new ArrayList<String>(promos));
	}

	/**
	 * Lo mismo partiendo del codigo, para revisar al final del pedido un codigo que ya se habia aplicado.
	 * No vuelve a revisar vigencia ni horario: solo la combinacion con promociones.
	 *
	 * @return null si se puede, el motivo si no. Si el codigo no existe lanza IllegalArgumentException.
	 */
	public static String rechazoDeCodigo(final String codigo, final Pedido p) throws SQLException {
		final Connection cn = new ConexionBaseDatos().obtenerConexionBDPrincipal();
		try {
			final CodigoPromoDAO.Codigo c = CodigoPromoDAO.buscar(cn, codigo);
			if (c == null) {
				throw new IllegalArgumentException("El codigo no existe.");
			}
			return rechazo(cn, c.idOferta, p);
		} finally {
			try {
				cn.close();
			} catch (final Exception e) {
				Logger.getLogger("log_file").error("AcumulacionPromoDAO.rechazoDeCodigo: " + e);
			}
		}
	}

	public static boolean ofertaPermiteCombinar(final Connection cn, final int idOferta) throws SQLException {
		try (PreparedStatement ps = cn
				.prepareStatement("select acumula_promocion from pizzaamericana.oferta where idoferta = ?")) {
			ps.setInt(1, idOferta);
			try (ResultSet rs = ps.executeQuery()) {
				return !rs.next() || "S".equalsIgnoreCase(rs.getString(1));
			}
		} catch (final SQLException e) {
			if (e.getErrorCode() == COLUMNA_NO_EXISTE) {
				Logger.getLogger("log_file").warn("Falta correr el SQL de oferta.acumula_promocion: la regla esta apagada.");
				return true;
			}
			throw e;
		}
	}

	/** Los nombres de los productos del pedido que son promocion. */
	public static List<String> promocionesPorProducto(final Connection cn, final Set<Integer> productos,
			final Set<Integer> marcadosPorTienda) throws SQLException {
		final Set<Integer> todos = new LinkedHashSet<Integer>(productos);
		todos.addAll(marcadosPorTienda);
		final List<String> nombres = new ArrayList<String>();
		if (todos.isEmpty()) {
			return nombres;
		}
		final StringBuilder marcas = new StringBuilder();
		for (int i = 0; i < todos.size(); i++) {
			marcas.append(i == 0 ? "?" : ",?");
		}
		final Set<Integer> conocidos = new LinkedHashSet<Integer>();
		final String sql = "select p.idproducto, p.descripcion, (p.promocion = 'S' or exists ("
				+ " select 1 from pizzaamericana.promocion_reporte_item i"
				+ " join pizzaamericana.promocion_reporte r on r.idpromo = i.idpromo"
				+ " where i.idproducto = p.idproducto and i.activo = 'S' and r.activo = 'S')) as es_promocion"
				+ " from pos_central.producto p where p.idproducto in (" + marcas + ")";
		try (PreparedStatement ps = cn.prepareStatement(sql)) {
			int n = 1;
			for (final Integer id : todos) {
				ps.setInt(n++, id.intValue());
			}
			try (ResultSet rs = ps.executeQuery()) {
				while (rs.next()) {
					final int id = rs.getInt("idproducto");
					conocidos.add(Integer.valueOf(id));
					if (rs.getInt("es_promocion") == 1 || marcadosPorTienda.contains(Integer.valueOf(id))) {
						nombres.add(rs.getString("descripcion"));
					}
				}
			}
		}
		for (final Integer id : marcadosPorTienda) {
			if (!conocidos.contains(id)) {
				nombres.add("producto " + id);
			}
		}
		return nombres;
	}

	/** Las promociones (precios de excepcion) de un pedido del tomador anterior. */
	public static List<String> promocionesDelPedidoCentral(final Connection cn, final int idPedido, final int idOferta)
			throws SQLException {
		final List<String> nombres = new ArrayList<String>();
		final String sql = "select distinct e.descripcion from pizzaamericana.detalle_pedido d"
				+ " join pizzaamericana.excepcion_precio e on e.idexcepcion = d.idexcepcion"
				+ " where d.idpedido = ? and d.idexcepcion > 0 and ifnull(e.precio_puntos, 0) = 0"
				+ " and d.idexcepcion <> ifnull((select o.idexcepcion from pizzaamericana.oferta o"
				+ " where o.idoferta = ?), 0)";
		try (PreparedStatement ps = cn.prepareStatement(sql)) {
			ps.setInt(1, idPedido);
			ps.setInt(2, idOferta);
			try (ResultSet rs = ps.executeQuery()) {
				while (rs.next()) {
					nombres.add(rs.getString(1));
				}
			}
		}
		return nombres;
	}

	/** El texto que ve quien toma el pedido, o null si no hay promociones. */
	public static String mensaje(final List<String> promociones) {
		if (promociones == null || promociones.isEmpty()) {
			return null;
		}
		final StringBuilder lista = new StringBuilder();
		for (int i = 0; i < promociones.size() && i < 3; i++) {
			lista.append(i == 0 ? "" : ", ").append(promociones.get(i) == null ? "" : promociones.get(i).trim());
		}
		if (promociones.size() > 3) {
			lista.append(" y ").append(promociones.size() - 3).append(" más");
		}
		return "Este código no se puede combinar con promociones y el pedido tiene: " + lista
				+ ". Quite la promoción o no use el código.";
	}
}
