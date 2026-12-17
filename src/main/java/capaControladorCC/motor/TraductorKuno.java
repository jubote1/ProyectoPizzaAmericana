package capaControladorCC.motor;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.json.simple.JSONArray;
import org.json.simple.JSONObject;

import capaControladorCC.CuatroEstacionesKuno;
import capaModeloCC.motor.MotorSolicitud;

/**
 * Traductor de Pedidos de Tienda Virtual Kuno / APP hacia el Motor de Pedidos (pos_central).
 *
 * Convierte el arreglo de items y opciones enviado por GloriaFood / Ecommerce Kuno / App movil
 * a la estructura de contrato MotorSolicitud, utilizando las tablas de equivalencia:
 *   1. homologacion_producto_pedidovirtual: mapea el SKU del ecommerce a idproducto o idespecialidad del central.
 *   2. pos_central.equivalencia_producto: mapea los ids del central a los ids nativos de pos_central.producto.
 */
public class TraductorKuno {

	public static final int PRODUCTO_DOMICILIO_POS = 412;

	private final CatalogoPos catalogo;
	private final Map<String, Integer> skus = new HashMap<String, Integer>();
	private final Map<String, Integer> eqProducto = new HashMap<String, Integer>();
	private final Map<String, Integer> eqEspecialidad = new HashMap<String, Integer>();
	private final Map<Integer, Integer> espDirecta = new HashMap<Integer, Integer>();
	private final Map<String, Integer> eqExcepcion = new HashMap<String, Integer>();
	private final Map<Integer, Integer> eqSabor = new HashMap<Integer, Integer>();
	private final Map<Integer, Integer> saborAProductoCentral = new HashMap<Integer, Integer>();
	private final Map<String, Integer> saborLiquidoDirecto = new HashMap<String, Integer>();

	public TraductorKuno(Connection con, CatalogoPos catalogo) throws Exception {
		this.catalogo = catalogo;
		cargarTablasHomologacion(con);
	}

	private void cargarTablasHomologacion(Connection con) throws Exception {
		try (Statement st = con.createStatement();
				ResultSet rs = st.executeQuery("select tipo, sku, idinterno from pizzaamericana.homologacion_producto_pedidovirtual")) {
			while (rs.next()) {
				String clave = rs.getString(1) + "|" + normalizar(rs.getString(2));
				if (!skus.containsKey(clave)) {
					skus.put(clave, rs.getInt(3));
				}
			}
		}

		try (Statement st = con.createStatement();
				ResultSet rs = st.executeQuery("select tipo, idproducto_central, idespecialidad_central, idsabor_central, "
						+ "idexcepcion_central, idproducto_pos from pos_central.equivalencia_producto")) {
			while (rs.next()) {
				String tipo = rs.getString(1);
				int pos = rs.getInt(6);
				if ("PRODUCTO".equals(tipo)) {
					eqProducto.put(String.valueOf(rs.getInt(2)), pos);
				} else if ("ESPECIALIDAD".equals(tipo)) {
					eqEspecialidad.put(rs.getInt(2) + "|" + rs.getInt(3), pos);
					if (!espDirecta.containsKey(rs.getInt(3))) {
						espDirecta.put(rs.getInt(3), pos);
					}
				} else if ("EXCEPCION".equals(tipo)) {
					eqExcepcion.put(rs.getInt(2) + "|" + rs.getInt(5), pos);
				} else if ("SABOR".equals(tipo)) {
					eqSabor.put(rs.getInt(4), pos);
				}
			}
		}

		try (Statement st = con.createStatement();
				ResultSet rs = st.executeQuery(
						"select idsabor_x_tipo_liquido, idproducto, idtipo_liquido from pizzaamericana.sabor_x_tipo_liquido")) {
			while (rs.next()) {
				int idSabor = rs.getInt(1);
				int idProd = rs.getInt(2);
				int idTipo = rs.getInt(3);
				if (idProd > 0 && idTipo != 8) {
					saborAProductoCentral.put(idSabor, idProd);
				}
			}
		}

		TraductorPlataformaHelper.cargarLiquidosHomologados(con, saborLiquidoDirecto);
	}

	public static String normalizar(String t) {
		return TraductorPlataformaHelper.normalizar(t);
	}

	/**
	 * Traduce la orden de Kuno a MotorSolicitud.
	 */
	public MotorSolicitud traducir(JSONArray jsonItemsArray, int idTienda, int idCliente, int idTipoPedido,
			String canal, boolean esProgramado, String horaProgramado) {

		MotorSolicitud solicitud = new MotorSolicitud();
		solicitud.contexto.canal = (canal != null && !canal.trim().isEmpty()) ? canal.toUpperCase() : "KUNO";
		solicitud.contexto.idtienda = idTienda;
		solicitud.contexto.idcliente = idCliente;
		solicitud.contexto.idtipopedido = idTipoPedido > 0 ? idTipoPedido : 1;
		solicitud.contexto.esDomicilio = (idTipoPedido == 1);
		solicitud.contexto.programado = esProgramado;
		solicitud.contexto.horaProgramado = (horaProgramado != null) ? horaProgramado : "";
		solicitud.contexto.fechaHora = new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new java.util.Date());

		if (jsonItemsArray == null) {
			return solicitud;
		}

		for (int i = 0; i < jsonItemsArray.size(); i++) {
			JSONObject item = (JSONObject) jsonItemsArray.get(i);
			procesarItem(item, solicitud);
		}

		return solicitud;
	}

	private void procesarItem(JSONObject item, MotorSolicitud solicitud) {
		String sku = (String) item.get("name");
		if (sku == null) {
			return;
		}
		sku = sku.trim();

		// 1. Manejo del costo de domicilio
		if ("DELIVERY_FEE".equalsIgnoreCase(sku) || sku.toLowerCase().contains("domicilio")) {
			long precioDomi = 0;
			try {
				precioDomi = (Long) item.get("price");
			} catch (Exception e) {
				try {
					precioDomi = (Long) item.get("total_item_price");
				} catch (Exception ex2) {
				}
			}
			solicitud.domicilio = new MotorSolicitud.Domicilio();
			solicitud.domicilio.idproducto = PRODUCTO_DOMICILIO_POS;
			solicitud.domicilio.valor = precioDomi;
			return;
		}

		// 1b. Las 4 Estaciones (17-dic-2026): producto 623 de pos_central con sus 5 preguntas
		if (CuatroEstacionesKuno.esItem(sku)) {
			procesarCuatroEstaciones(item, solicitud);
			return;
		}

		// 2. Extraer cantidad
		double cantidad = 1.0;
		try {
			Long q = (Long) item.get("quantity");
			if (q != null) cantidad = q.doubleValue();
		} catch (Exception e) {
		}

		JSONArray options = (JSONArray) item.get("options");

		// 3. Extraer tamaño de las opciones cuando el item padre representa especialidad (ej. PIZZA MITAD Y MITAD)
		String tamanoPizza = "";
		if (options != null) {
			for (int j = 0; j < options.size(); j++) {
				JSONObject opt = (JSONObject) options.get(j);
				String optType = opt.get("type") != null ? opt.get("type").toString() : "";
				String grp = opt.get("group_name") != null ? opt.get("group_name").toString() : "";
				String grpNorm = normalizar(grp);
				if ("size".equalsIgnoreCase(optType) || "tamano".equals(grpNorm) || "size".equals(grpNorm)) {
					Object optNameObj = opt.get("name");
					if (optNameObj != null) {
						tamanoPizza = optNameObj.toString().trim();
						break;
					}
				}
			}
		}

		// 4. Mapear producto base y posible especialidad implicita en el item padre
		int idProductoCentral = 0;
		int idProductoPos = 0;
		int idEspecialidadFija = 0;

		Integer idExcItem = skus.get("EX|" + normalizar(sku));
		if (idExcItem == null) {
			idExcItem = skus.get("X|" + normalizar(sku));
		}

		if (!tamanoPizza.isEmpty() && idExcItem == null) {
			idProductoCentral = obtenerIdCentral("P", tamanoPizza);
			if (idProductoCentral > 0 && eqProducto.containsKey(String.valueOf(idProductoCentral))) {
				idProductoPos = eqProducto.get(String.valueOf(idProductoCentral));
			}
			idEspecialidadFija = obtenerIdCentral("E", sku);
		}

		if (idProductoPos == 0) {
			idProductoCentral = obtenerIdCentral("P", sku);
			if (idProductoCentral > 0 && eqProducto.containsKey(String.valueOf(idProductoCentral))) {
				idProductoPos = eqProducto.get(String.valueOf(idProductoCentral));
			}
		}

		if (idProductoPos == 0 && idExcItem != null && idExcItem > 0) {
			for (Map.Entry<String, Integer> entry : eqExcepcion.entrySet()) {
				if (entry.getKey().endsWith("|" + idExcItem)) {
					idProductoPos = entry.getValue();
					try {
						String[] partes = entry.getKey().split("\\|");
						idProductoCentral = Integer.parseInt(partes[0]);
					} catch (Exception ignorada) {
					}
					break;
				}
			}
		}

		if (idProductoPos == 0) {
			solicitud.avisosTraduccion.add("PRODUCTO_NO_HOMOLOGADO: " + sku);
			return;
		}

		MotorSolicitud.Linea linea = new MotorSolicitud.Linea();
		linea.idproducto = idProductoPos;
		linea.cantidad = cantidad;

		if (idEspecialidadFija > 0) {
			int idEspPos = resolverEspecialidadPos(idProductoCentral, idEspecialidadFija);
			if (idEspPos > 0) {
				MotorSolicitud.Seleccion sel = new MotorSolicitud.Seleccion();
				sel.idproductoOpcion = idEspPos;
				sel.mitad = 0;
				sel.cantidad = 1.0;
				linea.selecciones.add(sel);
			}
		}

		// Contar opciones de sabor/mitad para repartir 1.0 (entera) o 0.5 (mitades)
		int totalSabores = 0;
		if (options != null) {
			for (int j = 0; j < options.size(); j++) {
				JSONObject opt = (JSONObject) options.get(j);
				String gNorm = normalizar((String) opt.get("group_name"));
				if (esGrupoSabor(gNorm)) {
					totalSabores++;
				}
			}
		}

		// 5. Procesar Opciones (sabores, mitades, bebidas, adiciones, condimentos, ingredientes)
		if (options != null) {
			int[] indiceMitad = new int[] { 1 };
			for (int j = 0; j < options.size(); j++) {
				JSONObject opt = (JSONObject) options.get(j);
				procesarOpcion(opt, linea, solicitud, idProductoCentral, sku, tamanoPizza, totalSabores, indiceMitad);
			}
		}

		solicitud.lineas.add(linea);
	}

	/**
	 * Las 4 Estaciones (pos_central 623): tres pizzetas (preguntas con division), acompanante (Deditos o
	 * Madurito) y gaseosa opcional. El grupo de GloriaFood dice a que estacion pertenece cada sabor; cada
	 * estacion se enlaza a la pregunta del producto que le corresponde, por orden.
	 */
	private void procesarCuatroEstaciones(JSONObject item, MotorSolicitud solicitud) {
		Integer idPos = skus.get("N|" + normalizar(CuatroEstacionesKuno.SKU));
		if (idPos == null || idPos <= 0) {
			solicitud.avisosTraduccion.add("PRODUCTO_NO_HOMOLOGADO: " + CuatroEstacionesKuno.SKU);
			return;
		}
		double cantidad = 1.0;
		if (item.get("quantity") instanceof Number) {
			cantidad = ((Number) item.get("quantity")).doubleValue();
		}
		MotorSolicitud.Linea linea = new MotorSolicitud.Linea();
		linea.idproducto = idPos;
		linea.cantidad = cantidad;

		// Preguntas del producto: las tres primeras que dividen son las estaciones; la del acompanante se
		// reconoce por el titulo.
		int[] pregEstacion = new int[3];
		int nEst = 0;
		int pregAcomp = 0;
		if (catalogo != null && catalogo.productos != null && catalogo.productos.get(idPos) != null) {
			for (int idPreg : catalogo.productos.get(idPos).preguntas) {
				if (idPreg <= 0) {
					continue;
				}
				CatalogoPos.Pregunta pq = catalogo.preguntas.get(idPreg);
				if (pq == null) {
					continue;
				}
				if (pq.permiteDividir >= 2 && nEst < 3) {
					pregEstacion[nEst++] = idPreg;
				} else if (pq.titulo != null && CuatroEstacionesKuno.normalizar(pq.titulo).contains("acompan")) {
					pregAcomp = idPreg;
				}
			}
		}

		List<List<String>> saboresPorEstacion = new ArrayList<List<String>>();
		for (int k = 0; k < 3; k++) {
			saboresPorEstacion.add(new ArrayList<String>());
		}
		String acompanante = "";
		JSONObject opGaseosa = null;
		List<JSONObject> opCondimentos = new ArrayList<JSONObject>();
		JSONArray options = (JSONArray) item.get("options");
		if (options != null) {
			for (int j = 0; j < options.size(); j++) {
				JSONObject opt = (JSONObject) options.get(j);
				String grupo = opt.get("group_name") != null ? opt.get("group_name").toString() : "";
				String nombre = opt.get("name") != null ? opt.get("name").toString().trim() : "";
				if (nombre.isEmpty()) {
					continue;
				}
				String clase = CuatroEstacionesKuno.claseGrupo(grupo);
				if (CuatroEstacionesKuno.ESTACION_1.equals(clase)) {
					saboresPorEstacion.get(0).add(nombre);
				} else if (CuatroEstacionesKuno.ESTACION_2.equals(clase)) {
					saboresPorEstacion.get(1).add(nombre);
				} else if (CuatroEstacionesKuno.ESTACION_3.equals(clase)) {
					saboresPorEstacion.get(2).add(nombre);
				} else if (CuatroEstacionesKuno.ACOMPANANTE.equals(clase)) {
					acompanante = nombre;
				} else if (CuatroEstacionesKuno.GASEOSA.equals(clase)) {
					if (!CuatroEstacionesKuno.esSinGaseosa(nombre)) {
						opGaseosa = opt;
					}
				} else if (CuatroEstacionesKuno.CONDIMENTO.equals(clase)) {
					opCondimentos.add(opt);
				} else {
					solicitud.avisosTraduccion.add("OPCION_NO_HOMOLOGADA: " + nombre + " (" + grupo + ")");
				}
			}
		}

		// Sabores de cada estacion: uno solo = pizzeta entera; dos = mitad y mitad
		for (int k = 0; k < 3; k++) {
			List<String> sabores = saboresPorEstacion.get(k);
			int idPreg = pregEstacion[k];
			if (sabores.isEmpty() || sabores.size() > 2) {
				solicitud.avisosTraduccion.add("OPCION_NO_HOMOLOGADA: la pizzeta " + (k + 1) + " trae " + sabores.size()
						+ " sabores");
			}
			for (int s = 0; s < sabores.size() && s < 2; s++) {
				String nombre = sabores.get(s);
				int idEspCentral = obtenerIdCentral("E", "Mitad y Mitad " + nombre);
				if (idEspCentral <= 0) {
					idEspCentral = obtenerIdCentral("E", "PIZZA " + nombre);
				}
				if (idEspCentral <= 0) {
					idEspCentral = obtenerIdCentral("E", nombre);
				}
				int idEspPos = resolverEspecialidadPos(9, idEspCentral);
				CatalogoPos.Pregunta pq = (catalogo != null && idPreg > 0) ? catalogo.preguntas.get(idPreg) : null;
				// El sabor debe ser una opcion de ESA pregunta; si no, la regla de sabores no lo permite
				if (idEspPos <= 0 || (pq != null && !pq.opciones.containsKey(idEspPos))) {
					solicitud.avisosTraduccion.add("OPCION_NO_HOMOLOGADA: " + nombre + " (pizzeta " + (k + 1) + ")");
					continue;
				}
				MotorSolicitud.Seleccion sel = new MotorSolicitud.Seleccion();
				sel.idpregunta = idPreg;
				sel.idproductoOpcion = idEspPos;
				if (sabores.size() == 1) {
					sel.mitad = 0;
					sel.cantidad = 1.0;
				} else {
					sel.mitad = s + 1;
					sel.cantidad = 0.5;
				}
				linea.selecciones.add(sel);
			}
		}

		// Acompanante
		if (acompanante.isEmpty()) {
			solicitud.avisosTraduccion.add("OPCION_NO_HOMOLOGADA: falta el acompanante de Las 4 Estaciones");
		} else {
			String llave = CuatroEstacionesKuno.esMadurito(acompanante) ? CuatroEstacionesKuno.SKU_MADURITO
					: CuatroEstacionesKuno.SKU_DEDITOS;
			Integer idAcomp = skus.get("N|" + normalizar(llave));
			if (idAcomp == null || idAcomp <= 0) {
				solicitud.avisosTraduccion.add("OPCION_NO_HOMOLOGADA: " + acompanante + " (acompanante)");
			} else {
				MotorSolicitud.Seleccion sel = new MotorSolicitud.Seleccion();
				sel.idpregunta = pregAcomp;
				sel.idproductoOpcion = idAcomp;
				sel.mitad = 0;
				sel.cantidad = 1.0;
				linea.selecciones.add(sel);
			}
		}

		// Gaseosa opcional: la pregunta 10 la cobra a precio2 ($6.000); se enlaza por precio como en las demas promos
		if (opGaseosa != null) {
			String nombre = opGaseosa.get("name").toString().trim();
			double optPrice = 0.0;
			if (opGaseosa.get("price") instanceof Number) {
				optPrice = ((Number) opGaseosa.get("price")).doubleValue();
			}
			int idSabor = obtenerIdCentral("T", nombre);
			if (idSabor <= 0) {
				idSabor = obtenerIdCentral("T", "Selecciona tu bebida 1.5 Litros " + nombre + " PROMO");
			}
			int idGasCentral = 0;
			if (idSabor > 0 && saborAProductoCentral.containsKey(idSabor)) {
				idGasCentral = saborAProductoCentral.get(idSabor);
			} else if (saborLiquidoDirecto.containsKey(normalizar(nombre))) {
				idGasCentral = saborLiquidoDirecto.get(normalizar(nombre));
			}
			Integer idGasPos = idGasCentral > 0 ? eqProducto.get(String.valueOf(idGasCentral)) : null;
			if (idGasPos != null && idGasPos > 0) {
				TraductorPlataformaHelper.agregarBebidaEnLineaOPedido(catalogo, solicitud, linea, idGasPos,
						linea.cantidad, optPrice);
			} else {
				solicitud.avisosTraduccion.add("OPCION_NO_HOMOLOGADA: " + nombre + " (gaseosa)");
			}
		}

		// Condimentos: igual que en las demas promociones
		int[] indiceMitad = new int[] { 1 };
		for (JSONObject opt : opCondimentos) {
			procesarOpcion(opt, linea, solicitud, 0, CuatroEstacionesKuno.SKU, "", 0, indiceMitad);
		}

		solicitud.lineas.add(linea);
	}

	private boolean esGrupoSabor(String grupoNorm) {
		return grupoNorm.contains("elige uno o dos sabor")
				|| grupoNorm.contains("mitad y mitad")
				|| grupoNorm.contains("elige la especialidad")
				|| grupoNorm.contains("selecciona la especialidad");
	}

	private String limpiarGrupoIngredientes(String grupo) {
		if (grupo == null) return "";
		String g = grupo
				.replace("Elige 1 ingrediente Primera Pizza", "Elige hasta 3 ingredientes")
				.replace("Elige 1 ingrediente Segunda Pizza", "Elige hasta 3 ingredientes")
				.replace("Elige 1 ingrediente Segunda Mitad", "Elige hasta 3 ingredientes")
				.replace("Elige 1 ingrediente Primera Mitad", "Elige hasta 3 ingredientes")
				.replace("Elige 1 ingrediente", "Elige hasta 3 ingredientes")
				.replace("Elige hasta 2 ingredientes", "Elige hasta 3 ingredientes")
				.replace("Elige hasta 3 ingredientes PZ", "Elige hasta 3 ingredientes")
				.replace("Elige hasta 3 ingredientes MD", "Elige hasta 3 ingredientes")
				.replace("Elige hasta 3 ingredientes GD", "Elige hasta 3 ingredientes")
				.replace("Elige hasta 3 ingredientes XL", "Elige hasta 3 ingredientes");
		return g;
	}

	private void procesarOpcion(
			JSONObject opt,
			MotorSolicitud.Linea linea,
			MotorSolicitud solicitud,
			int idProductoBaseCentral,
			String skuItem,
			String tamanoPizza,
			int totalSabores,
			int[] indiceMitad) {
		String optType = opt.get("type") != null ? opt.get("type").toString() : "";
		String grupo = opt.get("group_name") != null ? opt.get("group_name").toString().trim() : "";
		String nombre = opt.get("name") != null ? opt.get("name").toString().trim() : "";
		if (nombre.isEmpty()) {
			return;
		}
		String grupoNorm = normalizar(grupo);

		// Ignorar selector de tamaño ya aplicado al producto base
		if ("size".equalsIgnoreCase(optType) || "tamano".equals(grupoNorm) || "size".equals(grupoNorm)) {
			return;
		}

		double optPrice = 0.0;
		try {
			Object pObj = opt.get("price");
			if (pObj instanceof Number) {
				optPrice = ((Number) pObj).doubleValue();
			}
		} catch (Exception ignorada) {
		}
		double optQty = 1.0;
		try {
			Object qObj = opt.get("quantity");
			if (qObj instanceof Number) {
				optQty = ((Number) qObj).doubleValue();
			}
		} catch (Exception ignorada) {
		}

		String grupoLimpio = limpiarGrupoIngredientes(grupo);
		String grupoLimpioNorm = normalizar(grupoLimpio);

		// A. Sabores / especialidades / mitades
		if (esGrupoSabor(grupoNorm)) {
			int mitad = 0;
			if (grupoNorm.contains("mitad 1") || grupoNorm.contains("primera mitad") || grupoNorm.contains("half 1")) {
				mitad = 1;
			} else if (grupoNorm.contains("mitad 2") || grupoNorm.contains("segunda mitad") || grupoNorm.contains("half 2")) {
				mitad = 2;
			} else if (totalSabores >= 2) {
				mitad = indiceMitad[0] <= 2 ? indiceMitad[0] : 0;
			}

			int idEspCentral = obtenerIdCentral("E", skuItem + " " + nombre);
			if (idEspCentral <= 0) idEspCentral = obtenerIdCentral("E", nombre);
			if (idEspCentral <= 0) idEspCentral = obtenerIdCentral("E", "Mitad y Mitad " + nombre);
			if (idEspCentral <= 0) idEspCentral = obtenerIdCentral("E", "PIZZA " + nombre);

			int idEspPos = resolverEspecialidadPos(idProductoBaseCentral, idEspCentral);
			if (idEspPos > 0) {
				MotorSolicitud.Seleccion sel = new MotorSolicitud.Seleccion();
				sel.idproductoOpcion = idEspPos;
				sel.mitad = mitad;
				sel.cantidad = (mitad > 0 || totalSabores >= 2) ? 0.5 : 1.0;
				linea.selecciones.add(sel);
				indiceMitad[0]++;
				return;
			}
		}

		// B. Bebidas (usando regla de PedidoCtrl: grupo + nombre + tamano/PROMO, o alias T)
		if (grupoNorm.contains("bebida")) {
			String nomNorm = normalizar(nombre);
			if (nomNorm.contains("no desea") || nomNorm.contains("sin bebida") || nomNorm.equals("ninguna")) {
				return;
			}
			String sufijo = !tamanoPizza.isEmpty()
					? tamanoPizza
					: (normalizar(skuItem).contains("lasagna") ? "Pizzeta (4 porciones)" : "PROMO");
			int idSabor = obtenerIdCentral("T", grupo + " " + nombre + " " + sufijo);
			if (idSabor <= 0) idSabor = obtenerIdCentral("T", grupo + " " + nombre);
			if (idSabor <= 0) idSabor = obtenerIdCentral("T", nombre);

			int idGasCentral = 0;
			if (idSabor > 0 && saborAProductoCentral.containsKey(idSabor)) {
				idGasCentral = saborAProductoCentral.get(idSabor);
			} else if (saborLiquidoDirecto.containsKey(normalizar(nombre))) {
				idGasCentral = saborLiquidoDirecto.get(normalizar(nombre));
			}

			Integer idGasPos = idGasCentral > 0 ? eqProducto.get(String.valueOf(idGasCentral)) : null;
			if (idGasPos != null && idGasPos > 0) {
				TraductorPlataformaHelper.agregarBebidaEnLineaOPedido(
						catalogo, solicitud, linea, idGasPos, linea.cantidad * optQty, optPrice);
				return;
			}
		}

		// C. Condimentos y Productos Adicionales
		if (grupoNorm.contains("condimentos") || grupoNorm.contains("producto adicional")) {
			int idCentral = obtenerIdCentral("P", grupo + " " + nombre);
			if (idCentral <= 0) idCentral = obtenerIdCentral("P", nombre);
			Integer idPos = idCentral > 0 ? eqProducto.get(String.valueOf(idCentral)) : null;
			if (idPos != null && idPos > 0) {
				if (grupoNorm.contains("condimentos")) {
					MotorSolicitud.Modificador mod = new MotorSolicitud.Modificador();
					mod.tipo = "CON";
					mod.idproducto = idPos;
					mod.cantidad = optQty;
					mod.precio = optPrice > 0 ? optPrice : 0.0;
					linea.modificadores.add(mod);
				} else if (!esProductoIncluido(linea.idproducto, idPos)) {
					if (optPrice > 0 && (catalogo == null || catalogo.preguntaConPrecio(linea.idproducto, idPos, optPrice) == 0)) {
						MotorSolicitud.Linea lExtra = new MotorSolicitud.Linea();
						lExtra.idproducto = idPos;
						lExtra.cantidad = linea.cantidad * optQty;
						solicitud.lineas.add(lExtra);
					} else {
						MotorSolicitud.Seleccion sel = new MotorSolicitud.Seleccion();
						sel.idproductoOpcion = idPos;
						sel.cantidad = optQty;
						linea.selecciones.add(sel);
					}
				}
				return;
			}
		}

		// D. Adiciones pagadas ("Adicionar...")
		if (grupoNorm.contains("adicionar")) {
			int idAdiCentral = obtenerIdCentral("P", grupo + " " + nombre);
			if (idAdiCentral <= 0) idAdiCentral = obtenerIdCentral("P", nombre);
			Integer idAdiPos = idAdiCentral > 0 ? eqProducto.get(String.valueOf(idAdiCentral)) : null;
			if (idAdiPos != null && idAdiPos > 0) {
				MotorSolicitud.Seleccion sel = new MotorSolicitud.Seleccion();
				sel.idproductoOpcion = idAdiPos;
				sel.cantidad = optQty;
				linea.selecciones.add(sel);
				return;
			}
		}

		// E. Ingredientes de Arma tu Pizza o Promos ("Elige hasta 3 ingredientes...")
		if (grupoLimpioNorm.contains("elige hasta 3 ingredientes")) {
			String skuNorm = normalizar(skuItem);
			boolean esArmaTuPizza = skuNorm.contains("arma tu pizza");
			String tam = !tamanoPizza.isEmpty()
					? tamanoPizza
					: (skuNorm.contains("super combo medianas") ? "Mediana (6 porciones)" : "Grande (8 porciones)");
			int idIngCentral = obtenerIdCentral("P", grupoLimpio + " " + nombre + " " + tam);
			if (idIngCentral <= 0) idIngCentral = obtenerIdCentral("P", nombre);
			Integer idIngPos = idIngCentral > 0 ? eqProducto.get(String.valueOf(idIngCentral)) : null;
			if (idIngPos != null && idIngPos > 0) {
				MotorSolicitud.Modificador mod = new MotorSolicitud.Modificador();
				mod.tipo = esArmaTuPizza ? "ARMA" : "CON";
				mod.idproducto = idIngPos;
				mod.cantidad = optQty;
				mod.precio = esArmaTuPizza ? 0.0 : (optPrice > 0 ? optPrice : -1.0);
				linea.modificadores.add(mod);
				return;
			}
		}

		// F. Fallback generico (especialidad, producto o liquido directo)
		int idOpcionPos = resolverEspecialidadPos(idProductoBaseCentral, obtenerIdCentral("E", nombre));
		if (idOpcionPos == 0) {
			int idAdiCentral = obtenerIdCentral("P", nombre);
			if (idAdiCentral == 0) idAdiCentral = obtenerIdCentral("A", nombre);
			if (idAdiCentral > 0 && eqProducto.containsKey(String.valueOf(idAdiCentral))) {
				idOpcionPos = eqProducto.get(String.valueOf(idAdiCentral));
			}
		}
		if (idOpcionPos > 0) {
			MotorSolicitud.Seleccion sel = new MotorSolicitud.Seleccion();
			sel.idproductoOpcion = idOpcionPos;
			sel.cantidad = optQty;
			linea.selecciones.add(sel);
		} else {
			solicitud.avisosTraduccion.add("OPCION_NO_HOMOLOGADA: " + nombre + " (" + grupo + ")");
		}
	}

	private boolean esProductoIncluido(int idProductoPadrePos, int idProductoHijoPos) {
		if (catalogo == null || catalogo.incluidos == null) {
			return false;
		}
		List<CatalogoPos.Incluido> inc = catalogo.incluidos.get(idProductoPadrePos);
		if (inc == null) {
			return false;
		}
		for (CatalogoPos.Incluido i : inc) {
			if (i.idProductoQueSeAgrega == idProductoHijoPos) {
				return true;
			}
		}
		return false;
	}

	private int resolverEspecialidadPos(int idProdCentral, int idEspCentral) {
		if (idEspCentral <= 0) {
			return 0;
		}
		String clave = idProdCentral + "|" + idEspCentral;
		if (eqEspecialidad.containsKey(clave)) {
			return eqEspecialidad.get(clave);
		}
		if (espDirecta.containsKey(idEspCentral)) {
			return espDirecta.get(idEspCentral);
		}
		return 0;
	}

	private int obtenerIdCentral(String tipo, String texto) {
		if (texto == null || texto.trim().isEmpty()) return 0;
		Integer id = skus.get(tipo + "|" + normalizar(texto));
		return id != null ? id : 0;
	}
}
