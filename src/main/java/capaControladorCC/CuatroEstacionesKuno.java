package capaControladorCC;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;

import org.apache.log4j.Logger;
import org.json.simple.JSONArray;
import org.json.simple.JSONObject;

import capaDAOCC.PedidoDAO;
import capaDAOCC.ProductoDAO;
import capaDAOCC.SaborTipoLiquidoDAO;
import capaModeloCC.DetallePedido;
import capaModeloCC.ExcepcionPrecio;
import capaModeloCC.ProductoIncluido;

/**
 * "Las 4 Estaciones" en la tienda virtual (GloriaFood / Kuno). 17-dic-2026.
 *
 * El item de GloriaFood se llama exactamente "Las 4 Estaciones" y trae estos grupos de opciones
 * (el nombre del grupo es lo que identifica de que estacion se trata):
 *   - "Pizzeta 1 - ..." / "Pizzeta 2 - ..." / "Pizzeta 3 - ..." : uno o dos sabores (cada uno es una mitad).
 *   - "Acompanante ...": Deditos o Madurito.
 *   - "Gaseosa 1.5 Litros opcional ...": una gaseosa de 1.5 L a $6.000 (opcional).
 *   - "Condimentos": igual que en las demas promociones.
 *
 * MODELO VIEJO (camino real hoy, Kuno esta en modo PARALELO): el combo se parte en lineas del central:
 *   3 lineas de la pizzeta 4 Estaciones (producto viejo 411 + excepcion 65, $19.000 c/u, con su especialidad
 *   o par de especialidades), 1 linea de acompanante (producto viejo 409/410, $5.900) y, si la pidio,
 *   1 linea de gaseosa a lo que cobro GloriaFood. Suma 62.900 (+6.000 con gaseosa). La llave del item, de los
 *   acompanantes y de la excepcion vive en homologacion_producto_pedidovirtual (ver sql/2026_12_17_03).
 *
 * MODELO NUEVO: lo traduce TraductorKuno (camino de pos_central), que reutiliza claseGrupo() de aqui.
 */
public class CuatroEstacionesKuno {

	public static final String SKU = "Las 4 Estaciones";
	public static final String SKU_DEDITOS = "Las 4 Estaciones Deditos";
	public static final String SKU_MADURITO = "Las 4 Estaciones Madurito";

	public static final String ESTACION_1 = "P1";
	public static final String ESTACION_2 = "P2";
	public static final String ESTACION_3 = "P3";
	public static final String ACOMPANANTE = "ACOMP";
	public static final String GASEOSA = "GASEOSA";
	public static final String CONDIMENTO = "COND";

	private static final Logger logger = Logger.getLogger("log_file");

	/** Minusculas, sin tildes y con espacios simples. */
	public static String normalizar(String t) {
		if (t == null) {
			return "";
		}
		String n = Normalizer.normalize(t, Normalizer.Form.NFD).replaceAll("\\p{M}+", "");
		return n.toLowerCase().replaceAll("\\s+", " ").trim();
	}

	/** Es el item "Las 4 Estaciones" de la tienda virtual. */
	public static boolean esItem(String sku) {
		return sku != null && normalizar(sku).equals(normalizar(SKU));
	}

	/** Clase del grupo de opciones, o cadena vacia si no es de este producto. */
	public static String claseGrupo(String grupo) {
		String g = normalizar(grupo);
		if (g.startsWith("pizzeta 1")) {
			return ESTACION_1;
		}
		if (g.startsWith("pizzeta 2")) {
			return ESTACION_2;
		}
		if (g.startsWith("pizzeta 3")) {
			return ESTACION_3;
		}
		if (g.contains("acompan")) {
			return ACOMPANANTE;
		}
		if (g.contains("gaseosa") || g.contains("bebida")) {
			return GASEOSA;
		}
		if (g.contains("condimento")) {
			return CONDIMENTO;
		}
		return "";
	}

	/** Cierto si la opcion de acompanante es el madurito (por defecto, deditos). */
	public static boolean esMadurito(String nombreOpcion) {
		return normalizar(nombreOpcion).contains("madur");
	}

	/** Cierto si la opcion de gaseosa es "no deseo". */
	public static boolean esSinGaseosa(String nombreOpcion) {
		String n = normalizar(nombreOpcion);
		return n.isEmpty() || n.contains("no desea") || n.contains("sin gaseosa") || n.contains("sin bebida")
				|| n.equals("ninguna");
	}

	private static String texto(Object o) {
		return o == null ? "" : o.toString().trim();
	}

	private static long numero(Object o) {
		if (o instanceof Number) {
			return ((Number) o).longValue();
		}
		return 0;
	}

	/**
	 * Inserta en el central (modelo viejo) las lineas del item "Las 4 Estaciones".
	 *
	 * @param item              el item del pedido de GloriaFood
	 * @param idPedido          pedido del central ya creado
	 * @param productosIncluidos productos incluidos (para los condimentos)
	 * @return valor total insertado, o -1 si no se pudo armar
	 */
	public static long procesarModeloViejo(JSONObject item, int idPedido, ArrayList<ProductoIncluido> productosIncluidos) {
		ParametrosCtrl par = new ParametrosCtrl();
		double cantidad = 1;
		if (item.get("quantity") instanceof Number) {
			cantidad = ((Number) item.get("quantity")).doubleValue();
		}
		if (cantidad <= 0) {
			cantidad = 1;
		}
		ExcepcionPrecio exc = par.homologarExcepcionTiendaVirtual(SKU);
		if (exc.getIdExcepcion() == 0 || exc.getIdProducto() == 0) {
			logger.error("Las 4 Estaciones: no hay excepcion homologada para '" + SKU + "' (homologacion_producto_pedidovirtual tipo EX)");
			return -1;
		}
		JSONArray opciones = (JSONArray) item.get("options");
		if (opciones == null) {
			opciones = new JSONArray();
		}
		List<List<String>> estaciones = new ArrayList<List<String>>();
		estaciones.add(new ArrayList<String>());
		estaciones.add(new ArrayList<String>());
		estaciones.add(new ArrayList<String>());
		String acompanante = "";
		String gaseosa = "";
		long precioGaseosa = 0;
		List<String> condimentos = new ArrayList<String>();
		List<String> condGrupos = new ArrayList<String>();
		for (int j = 0; j < opciones.size(); j++) {
			JSONObject op = (JSONObject) opciones.get(j);
			String grupo = texto(op.get("group_name"));
			String nombre = texto(op.get("name"));
			if (nombre.isEmpty()) {
				continue;
			}
			String clase = claseGrupo(grupo);
			if (ESTACION_1.equals(clase)) {
				estaciones.get(0).add(nombre);
			} else if (ESTACION_2.equals(clase)) {
				estaciones.get(1).add(nombre);
			} else if (ESTACION_3.equals(clase)) {
				estaciones.get(2).add(nombre);
			} else if (ACOMPANANTE.equals(clase)) {
				acompanante = nombre;
			} else if (GASEOSA.equals(clase)) {
				if (!esSinGaseosa(nombre)) {
					gaseosa = nombre;
					precioGaseosa = numero(op.get("price"));
				}
			} else if (CONDIMENTO.equals(clase)) {
				condimentos.add(nombre);
				condGrupos.add(grupo);
			} else {
				logger.warn("Las 4 Estaciones: grupo de opciones desconocido '" + grupo + "' (opcion '" + nombre + "')");
			}
		}

		long total = 0;
		double valorPizzeta = exc.getPrecio();
		// 1. Las tres pizzetas
		for (int k = 0; k < 3; k++) {
			List<String> sabores = estaciones.get(k);
			if (sabores.isEmpty() || sabores.size() > 2) {
				logger.error("Las 4 Estaciones: la pizzeta " + (k + 1) + " trae " + sabores.size()
						+ " sabores (debe traer 1 o 2). Pedido " + idPedido);
			}
			int esp1 = sabores.size() > 0 ? especialidad(par, sabores.get(0)) : 0;
			int esp2 = sabores.size() > 1 ? especialidad(par, sabores.get(1)) : 0;
			DetallePedido det = new DetallePedido(exc.getIdProducto(), idPedido, cantidad, esp1, esp2, valorPizzeta,
					valorPizzeta * cantidad, "", "", 0, exc.getIdExcepcion(), "", "");
			PedidoDAO.InsertarDetallePedido(det);
			total += (long) (valorPizzeta * cantidad);
		}
		// 2. El acompanante
		if (acompanante.isEmpty()) {
			logger.error("Las 4 Estaciones: el pedido " + idPedido + " no trae acompanante");
		} else {
			String llave = esMadurito(acompanante) ? SKU_MADURITO : SKU_DEDITOS;
			int idProd = par.homologarProductoTiendaVirtual(llave);
			if (idProd == 0) {
				logger.error("Las 4 Estaciones: sin homologacion para '" + llave + "'");
			} else {
				double valor = ProductoDAO.retornarProducto(idProd).getPreciogeneral();
				DetallePedido det = new DetallePedido(idProd, idPedido, cantidad, 0, 0, valor, valor * cantidad, "", "",
						0, 0, "", "");
				PedidoDAO.InsertarDetallePedido(det);
				total += (long) (valor * cantidad);
			}
		}
		// 3. La gaseosa opcional, a lo que cobro la tienda virtual (igual que en las demas promociones)
		if (!gaseosa.isEmpty()) {
			int idSabor = par.homologarLiquidoTiendaVirtual(gaseosa);
			if (idSabor <= 0) {
				idSabor = par.homologarLiquidoTiendaVirtual("Selecciona tu bebida 1.5 Litros " + gaseosa + " PROMO");
			}
			if (idSabor <= 0) {
				logger.error("Las 4 Estaciones: sin homologacion de la gaseosa '" + gaseosa + "'");
			} else {
				int idProdGas = SaborTipoLiquidoDAO.retornarProductoSaborTipoLiquido(idSabor);
				DetallePedido det = new DetallePedido(idProdGas, idPedido, cantidad, 0, 0, precioGaseosa,
						precioGaseosa * cantidad, "", "", 0, 0, "", "");
				PedidoDAO.InsertarDetallePedido(det);
				total += (long) (precioGaseosa * cantidad);
			}
		}
		// 4. Condimentos (sin costo), con sus productos incluidos
		for (int c = 0; c < condimentos.size(); c++) {
			String clave = condGrupos.get(c) + " " + condimentos.get(c);
			int idCond = par.homologarProductoTiendaVirtual(clave);
			if (idCond <= 0) {
				logger.warn("Las 4 Estaciones: condimento sin homologar '" + clave + "'");
				continue;
			}
			double valor = ProductoDAO.retornarProducto(idCond).getPreciogeneral();
			DetallePedido det = new DetallePedido(idCond, idPedido, cantidad, 0, 0, valor, valor * cantidad, clave, "",
					0, 0, "", "");
			int idDet = PedidoDAO.InsertarDetallePedido(det);
			total += (long) (valor * cantidad);
			for (ProductoIncluido inc : productosIncluidos) {
				if (inc.getIdproductopadre() == idCond) {
					DetallePedido detInc = new DetallePedido(inc.getIdproductohijo(), idPedido, inc.getCantidad(), 0, 0,
							0, 0, "", "Producto Incluido-" + idDet, 0, 0, "", "");
					PedidoDAO.InsertarDetallePedido(detInc);
				}
			}
		}
		return total;
	}

	/** Id de especialidad del central para el nombre de sabor de GloriaFood (misma llave que las mitades). */
	private static int especialidad(ParametrosCtrl par, String sabor) {
		int id = par.homologarEspecialidadTiendaVirtual("Mitad y Mitad " + sabor);
		if (id <= 0) {
			id = par.homologarEspecialidadTiendaVirtual("PIZZA " + sabor);
		}
		if (id <= 0) {
			id = par.homologarEspecialidadTiendaVirtual(sabor);
		}
		if (id <= 0) {
			logger.error("Las 4 Estaciones: sabor sin homologar '" + sabor + "'");
			return 0;
		}
		return id;
	}
}
