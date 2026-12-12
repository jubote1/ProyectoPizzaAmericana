package capaControladorCC.motor;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TimeZone;

/**
 * Copia en memoria del catalogo del POS (esquema pos_central) que necesita el motor: productos con sus
 * precios, preguntas forzadas con sus opciones, productos incluidos, horarios por dia y canal, y descuentos
 * generales. Se carga una vez y no se modifica; para refrescarlo se carga otra instancia.
 *
 * Las columnas de precio de cada opcion vienen como TEXTO ("precio10"); a veces traen saltos de linea
 * escondidos, por eso se limpian y se validan contra una lista fija antes de usarlas.
 */
public class CatalogoPos {

	public static class Producto {
		public int id;
		public String descripcion;
		public String tipo;
		public int precioPila;
		public int noVenta;
		public int idProductoDepende;
		public double precioPuntos;
		public String promocion;
		public String empleado;
		/** precio1..precio10 por nombre de columna. */
		public Map<String, Double> precios = new HashMap<String, Double>();
		/** Ids de las preguntas forzadas, en orden (0 = sin pregunta). */
		public int[] preguntas = new int[10];

		public double precio(String columna) {
			Double v = precios.get(columna);
			return v == null ? 0 : v;
		}
	}

	public static class Pregunta {
		public int id;
		public String titulo;
		public int obliga;
		public int minimo;
		public int maximo;
		public int permiteDividir;
		/** Opciones: id de producto -> nombre de la columna de precio. */
		public Map<Integer, String> opciones = new HashMap<Integer, String>();
	}

	public static class Incluido {
		/** Producto que se agrega. */
		public int idProductoQueSeAgrega;
		public double cantidad;
		public String columnaPrecio;
	}

	public static class Horario {
		private static final String[] NOMBRES_DIA = {
				"", "Domingo", "Lunes", "Martes", "Miércoles", "Jueves", "Viernes", "Sábado"
		};

		public int idproducto;
		public String canal = ""; // vacio = tienda / base
		/** indexado 1..7 (1=Domingo .. 7=Sabado), compatible con Calendar.DAY_OF_WEEK */
		public boolean[] activo = new boolean[8];
		public String[] horaInicial = new String[8];
		public String[] horaFinal = new String[8];

		private static boolean esTodoElDia(String ini, String fin) {
			if (ini == null || fin == null) {
				return true;
			}
			String i = ini.trim();
			String f = fin.trim();
			return i.isEmpty() || f.isEmpty()
					|| ("00:00".equals(i) && ("23:59".equals(f) || "00:00".equals(f)));
		}

		public boolean estaActivo(int diaCalendar, String horaHHmm) {
			if (diaCalendar < 1 || diaCalendar > 7) {
				return true;
			}
			if (!activo[diaCalendar]) {
				return false;
			}
			String ini = horaInicial[diaCalendar];
			String fin = horaFinal[diaCalendar];
			if (esTodoElDia(ini, fin)) {
				return true;
			}
			if (horaHHmm == null || horaHHmm.trim().isEmpty()) {
				return true;
			}
			String h = horaHHmm.trim();
			return h.compareTo(ini.trim()) >= 0 && h.compareTo(fin.trim()) <= 0;
		}

		/** Indica si el horario restringe al menos un día u hora frente a disponibilidad 24/7. */
		public boolean tieneRestriccion() {
			for (int d = 1; d <= 7; d++) {
				if (!activo[d] || !esTodoElDia(horaInicial[d], horaFinal[d])) {
					return true;
				}
			}
			return false;
		}

		/** Texto legible para mostrar al asesor el horario configurado para un día. */
		public String descripcionDia(int diaCalendar) {
			if (diaCalendar < 1 || diaCalendar > 7) {
				return "";
			}
			String nombre = NOMBRES_DIA[diaCalendar];
			if (!activo[diaCalendar]) {
				return "No disponible hoy (" + nombre + ")";
			}
			String ini = horaInicial[diaCalendar] == null ? "" : horaInicial[diaCalendar].trim();
			String fin = horaFinal[diaCalendar] == null ? "" : horaFinal[diaCalendar].trim();
			if (esTodoElDia(ini, fin)) {
				return nombre + " todo el día";
			}
			return nombre + " de " + ini + " a " + fin;
		}

		/** Serialización estructurada para exponer el horario y estado vigente al frontend. */
		public Map<String, Object> toMap(int diaCalendar, String horaHHmm) {
			Map<String, Object> res = new LinkedHashMap<String, Object>();
			res.put("idproducto", idproducto);
			res.put("tieneRestriccion", tieneRestriccion());
			res.put("enHorario", estaActivo(diaCalendar, horaHHmm));
			res.put("activoHoy", diaCalendar >= 1 && diaCalendar <= 7 && activo[diaCalendar]);
			res.put("horaInicialHoy", (diaCalendar >= 1 && diaCalendar <= 7 && horaInicial[diaCalendar] != null)
					? horaInicial[diaCalendar].trim() : "");
			res.put("horaFinalHoy", (diaCalendar >= 1 && diaCalendar <= 7 && horaFinal[diaCalendar] != null)
					? horaFinal[diaCalendar].trim() : "");
			res.put("mensajeHoy", descripcionDia(diaCalendar));

			Map<String, Map<String, Object>> dias = new LinkedHashMap<String, Map<String, Object>>();
			for (int d = 1; d <= 7; d++) {
				Map<String, Object> infoDia = new LinkedHashMap<String, Object>();
				infoDia.put("nombre", NOMBRES_DIA[d]);
				infoDia.put("activo", activo[d]);
				infoDia.put("inicio", horaInicial[d] == null ? "" : horaInicial[d].trim());
				infoDia.put("fin", horaFinal[d] == null ? "" : horaFinal[d].trim());
				dias.put(String.valueOf(d), infoDia);
			}
			res.put("dias", dias);
			return res;
		}
	}

	public static class DescuentoGeneral {
		public int idDescuento;
		public int idProducto;
		public int valorPorcentaje;
		public double valorPesos;
		public String tipoDescuento = "P";
		public String horaInicio = "00:00";
		public String horaFinal = "00:00";

		public boolean enHorario(String horaHHmm) {
			if (horaInicio == null || horaFinal == null) {
				return true;
			}
			String ini = horaInicio.trim();
			String fin = horaFinal.trim();
			if (ini.isEmpty() || fin.isEmpty() || (ini.equals("00:00") && fin.equals("00:00"))
					|| (ini.equals("00:00") && fin.equals("23:59"))) {
				return true;
			}
			if (horaHHmm == null || horaHHmm.trim().isEmpty()) {
				return true;
			}
			String h = horaHHmm.trim();
			return h.compareTo(ini) >= 0 && h.compareTo(fin) <= 0;
		}
	}

	public final Map<Integer, Producto> productos = new HashMap<Integer, Producto>();
	public final Map<Integer, Pregunta> preguntas = new HashMap<Integer, Pregunta>();
	/** Clave: producto que se vende; valor: lo que se agrega junto con el (tabla producto_incluido). */
	public final Map<Integer, List<Incluido>> incluidos = new HashMap<Integer, List<Incluido>>();
	/** Horario por defecto (tienda). */
	public final Map<Integer, Horario> horarios = new HashMap<Integer, Horario>();
	/** Horario especifico por canal. Clave: "CANAL|idproducto". */
	public final Map<String, Horario> horariosCanal = new HashMap<String, Horario>();
	public final List<DescuentoGeneral> descuentosGenerales = new ArrayList<DescuentoGeneral>();
	public final long cargadoEn = System.currentTimeMillis();

	private static final String[] COLUMNAS = { "precio1", "precio2", "precio3", "precio4", "precio5", "precio6", "precio7",
			"precio8", "precio9", "precio10" };

	/** Deja solo una columna de precio valida ("precio3"); si no es valida devuelve "precio1". */
	public static String limpiarColumna(String texto) {
		if (texto == null) {
			return "precio1";
		}
		String t = texto.replaceAll("[\\r\\n\\t ]", "").toLowerCase();
		for (String c : COLUMNAS) {
			if (c.equals(t)) {
				return c;
			}
		}
		return "precio1";
	}

	public Horario obtenerHorario(String canal, int idProducto) {
		return buscarHorario(horarios, horariosCanal, canal, idProducto);
	}

	/**
	 * Busca la primera pregunta forzada de {@code idProductoPadre} que tenga a {@code idProductoOpcion}
	 * como opcion con un precio coincidente con {@code precioEsperado}. Devuelve 0 si no coincide.
	 */
	public int preguntaConPrecio(int idProductoPadre, int idProductoOpcion, double precioEsperado) {
		Producto padre = productos.get(idProductoPadre);
		Producto opcion = productos.get(idProductoOpcion);
		if (padre == null || padre.preguntas == null || opcion == null) {
			return 0;
		}
		for (int idPreg : padre.preguntas) {
			if (idPreg <= 0) {
				continue;
			}
			Pregunta preg = preguntas.get(idPreg);
			if (preg != null && preg.opciones != null && preg.opciones.containsKey(idProductoOpcion)) {
				String col = preg.opciones.get(idProductoOpcion);
				if (Math.abs(opcion.precio(col) - precioEsperado) < 0.5) {
					return idPreg;
				}
			}
		}
		return 0;
	}

	private static Horario buscarHorario(Map<Integer, Horario> base, Map<String, Horario> porCanal, String canal,
			int idProducto) {
		if (canal != null && !canal.trim().isEmpty() && porCanal != null && !porCanal.isEmpty()) {
			String c = canal.trim().toUpperCase();
			Horario hCanal = porCanal.get(c + "|" + idProducto);
			if (hCanal != null) {
				return hCanal;
			}
			// El menú de Contact Center usa "CONTACT" y las cotizaciones del motor usan "C".
			if ("C".equals(c)) {
				hCanal = porCanal.get("CONTACT|" + idProducto);
			} else if ("CONTACT".equals(c)) {
				hCanal = porCanal.get("C|" + idProducto);
			}
			if (hCanal != null) {
				return hCanal;
			}
		}
		return base != null ? base.get(idProducto) : null;
	}

	/** Zona horaria oficial de operación para evaluar producto_horario en servidor. */
	public static final TimeZone ZONA_COLOMBIA = TimeZone.getTimeZone("America/Bogota");

	/** Fecha/hora actual en Colombia (yyyy-MM-dd HH:mm:ss). */
	public static String fechaHoraAhoraColombia() {
		SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
		sdf.setTimeZone(ZONA_COLOMBIA);
		return sdf.format(new Date());
	}

	/** Hora actual HH:mm en Colombia y Calendar seteado en America/Bogota. */
	public static Calendar calendarioAhoraColombia() {
		return Calendar.getInstance(ZONA_COLOMBIA);
	}

	/**
	 * El esquema del que se lee por defecto: el catalogo unificado del central.
	 * La tienda carga el suyo pasando "tiendaamericana", que tiene las MISMAS
	 * tablas y columnas porque pos_central es un espejo de ella.
	 */
	public static final String ESQUEMA_CENTRAL = "pos_central";

	/** Cuantas columnas idpreguntaforzadaN tiene <esquema>.producto: 5, o 10 con la migracion 2026_11_12_01. */
	public static int cantidadPreguntas(Connection con) {
		return cantidadPreguntas(con, ESQUEMA_CENTRAL);
	}

	/** Si una tabla opcional del catalogo esta o no en ese esquema. */
	public static boolean existeTabla(Connection con, String esquema, String tabla) {
		try (Statement st = con.createStatement();
				ResultSet rs = st.executeQuery("select count(*) from information_schema.tables "
						+ "where table_schema = '" + esquema + "' and table_name = '" + tabla + "'")) {
			return rs.next() && rs.getInt(1) > 0;
		} catch (Exception e) {
			return false;
		}
	}

	public static int cantidadPreguntas(Connection con, String esquema) {
		try (Statement st = con.createStatement(); ResultSet rs = st.executeQuery("select count(*) from information_schema.columns "
				+ "where table_schema = '" + esquema + "' and table_name = 'producto' and column_name in ('idpreguntaforzada6', "
				+ "'idpreguntaforzada7', 'idpreguntaforzada8', 'idpreguntaforzada9', 'idpreguntaforzada10')")) {
			if (rs.next() && rs.getInt(1) == 5) {
				return 10;
			}
		} catch (Exception e) {
			// si no se puede saber, se asume lo de siempre
		}
		return 5;
	}

	public static CatalogoPos cargar(Connection con) throws Exception {
		return cargar(con, ESQUEMA_CENTRAL);
	}

	/**
	 * Carga el catalogo desde el esquema que se le indique. Es lo unico que
	 * ataba el motor al central: la logica (MotorPedidoV1) no tiene SQL ni sabe
	 * de que base salieron los datos, asi que con esta sobrecarga el MISMO motor
	 * corre dentro de la tienda leyendo su base local, sin red de por medio.
	 */
	public static CatalogoPos cargar(Connection con, String esquema) throws Exception {
		CatalogoPos cat = new CatalogoPos();
		final int nPreg = cantidadPreguntas(con, esquema);
		StringBuilder sel = new StringBuilder("select idproducto, descripcion, tipo_producto, precio_pila, no_venta, "
				+ "id_producto_depende, precio_puntos, promocion, empleado");
		for (int i = 1; i <= nPreg; i++) {
			sel.append(", idpreguntaforzada").append(i);
		}
		for (String c : COLUMNAS) {
			sel.append(", ").append(c);
		}
		sel.append(" from " + esquema + ".producto");
		try (Statement st = con.createStatement(); ResultSet rs = st.executeQuery(sel.toString())) {
			while (rs.next()) {
				Producto p = new Producto();
				p.id = rs.getInt(1);
				p.descripcion = rs.getString(2);
				p.tipo = rs.getString(3);
				p.precioPila = rs.getInt(4);
				p.noVenta = rs.getInt(5);
				p.idProductoDepende = rs.getInt(6);
				p.precioPuntos = rs.getDouble(7);
				p.promocion = rs.getString(8);
				p.empleado = rs.getString(9);
				for (int i = 0; i < nPreg; i++) {
					p.preguntas[i] = rs.getInt(10 + i);
				}
				for (int i = 0; i < COLUMNAS.length; i++) {
					p.precios.put(COLUMNAS[i], rs.getDouble(10 + nPreg + i));
				}
				cat.productos.put(p.id, p);
			}
		}
		try (Statement st = con.createStatement();
				ResultSet rs = st.executeQuery("select idpregunta, titulopregunta, obliga_eleccion, numero_minimo_eleccion, "
						+ "numero_maximo_eleccion, permite_dividir from " + esquema + ".pregunta")) {
			while (rs.next()) {
				Pregunta q = new Pregunta();
				q.id = rs.getInt(1);
				q.titulo = rs.getString(2);
				q.obliga = rs.getInt(3);
				q.minimo = rs.getInt(4);
				q.maximo = rs.getInt(5);
				q.permiteDividir = rs.getInt(6);
				cat.preguntas.put(q.id, q);
			}
		}
		try (Statement st = con.createStatement();
				ResultSet rs = st.executeQuery("select idpregunta, idproducto, precio from " + esquema + ".eleccion_forzada "
						+ "where estado = 1 order by ideleccion_forzada")) {
			while (rs.next()) {
				Pregunta q = cat.preguntas.get(rs.getInt(1));
				if (q != null && !q.opciones.containsKey(rs.getInt(2))) {
					q.opciones.put(rs.getInt(2), limpiarColumna(rs.getString(3)));
				}
			}
		}
		try (Statement st = con.createStatement();
				ResultSet rs = st.executeQuery("select idproductoincluido, idproductoincluye, cantidad, precio "
						+ "from " + esquema + ".producto_incluido")) {
			while (rs.next()) {
				Incluido inc = new Incluido();
				inc.idProductoQueSeAgrega = rs.getInt(2);
				inc.cantidad = rs.getDouble(3);
				inc.columnaPrecio = limpiarColumna(rs.getString(4));
				List<Incluido> lista = cat.incluidos.get(rs.getInt(1));
				if (lista == null) {
					lista = new ArrayList<Incluido>();
					cat.incluidos.put(rs.getInt(1), lista);
				}
				lista.add(inc);
			}
		}
		cargarHorariosBase(con, esquema, cat.horarios);
		cargarHorariosCanal(con, esquema, cat.horariosCanal);
		try (Statement st = con.createStatement();
				ResultSet rs = st.executeQuery("select iddescuento, idproducto, valor_porcentaje, valor_pesos, "
						+ "tipo_descuento, hora_inicio, hora_final from " + esquema + ".descuentos_generales")) {
			while (rs.next()) {
				DescuentoGeneral dg = new DescuentoGeneral();
				dg.idDescuento = rs.getInt(1);
				dg.idProducto = rs.getInt(2);
				dg.valorPorcentaje = rs.getInt(3);
				dg.valorPesos = rs.getDouble(4);
				dg.tipoDescuento = rs.getString(5) == null ? "P" : rs.getString(5).trim();
				dg.horaInicio = rs.getString(6) == null ? "00:00" : rs.getString(6).trim();
				dg.horaFinal = rs.getString(7) == null ? "00:00" : rs.getString(7).trim();
				cat.descuentosGenerales.add(dg);
			}
		}
		return cat;
	}

	private static void cargarHorariosBase(Connection con, String esquema, Map<Integer, Horario> destino)
			throws Exception {
		try (Statement st = con.createStatement();
				ResultSet rs = st.executeQuery("select idproducto, lunes, hora_inicial_l, hora_final_l, "
						+ "martes, hora_inicial_m, hora_final_m, miercoles, hora_inicial_mi, hora_final_mi, "
						+ "jueves, hora_inicial_j, hora_final_j, viernes, hora_inicial_v, hora_final_v, "
						+ "sabado, hora_inicial_s, hora_final_s, domingo, hora_inicial_d, hora_final_d "
						+ "from " + esquema + ".producto_horario")) {
			while (rs.next()) {
				Horario h = new Horario();
				h.idproducto = rs.getInt(1);
				h.canal = "";
				leerFilaHorario(rs, h, 2);
				destino.put(h.idproducto, h);
			}
		}
	}

	private static void cargarHorariosCanal(Connection con, String esquema, Map<String, Horario> destino)
			throws Exception {
		// Los horarios POR CANAL son opcionales: la tabla existe en pos_central
		// -vacia- pero NO en las bases de las tiendas. Si falta, el motor sigue
		// con los horarios generales en vez de caerse; de otro modo no podria
		// cargar el catalogo local de ninguna tienda.
		if (!existeTabla(con, esquema, "producto_horario_canal")) {
			return;
		}
		try (Statement st = con.createStatement();
				ResultSet rs = st.executeQuery("select idproducto, canal, lunes, hora_inicial_l, hora_final_l, "
						+ "martes, hora_inicial_m, hora_final_m, miercoles, hora_inicial_mi, hora_final_mi, "
						+ "jueves, hora_inicial_j, hora_final_j, viernes, hora_inicial_v, hora_final_v, "
						+ "sabado, hora_inicial_s, hora_final_s, domingo, hora_inicial_d, hora_final_d "
						+ "from " + esquema + ".producto_horario_canal")) {
			while (rs.next()) {
				Horario h = new Horario();
				h.idproducto = rs.getInt(1);
				h.canal = rs.getString(2) == null ? "" : rs.getString(2).trim();
				leerFilaHorario(rs, h, 3);
				destino.put(h.canal.toUpperCase() + "|" + h.idproducto, h);
			}
		}
	}

	/** Carga el mapa efectivo de horarios (canal con fallback a producto_horario) para un canal dado. */
	public static Map<Integer, Horario> cargarHorariosEfectivos(Connection con, String canal) throws Exception {
		Map<Integer, Horario> base = new HashMap<Integer, Horario>();
		Map<String, Horario> porCanal = new HashMap<String, Horario>();
		cargarHorariosBase(con, ESQUEMA_CENTRAL, base);
		cargarHorariosCanal(con, ESQUEMA_CENTRAL, porCanal);

		Map<Integer, Horario> efectivos = new HashMap<Integer, Horario>(base);
		if (canal != null && !canal.trim().isEmpty()) {
			for (Horario h : porCanal.values()) {
				Horario elegido = buscarHorario(base, porCanal, canal, h.idproducto);
				if (elegido != null) {
					efectivos.put(h.idproducto, elegido);
				}
			}
		}
		return efectivos;
	}

	/** Consulta el horario efectivo (canal con fallback a producto_horario) de un producto puntual. */
	public static Horario obtenerHorarioEfectivo(Connection con, String canal, int idProducto) throws Exception {
		return cargarHorariosEfectivos(con, canal).get(idProducto);
	}

	private static void leerFilaHorario(ResultSet rs, Horario h, int offsetCol) throws Exception {
		int c = offsetCol;
		// lunes (Calendar.MONDAY = 2)
		h.activo[2] = "S".equalsIgnoreCase(rs.getString(c++));
		h.horaInicial[2] = rs.getString(c++);
		h.horaFinal[2] = rs.getString(c++);
		// martes (Calendar.TUESDAY = 3)
		h.activo[3] = "S".equalsIgnoreCase(rs.getString(c++));
		h.horaInicial[3] = rs.getString(c++);
		h.horaFinal[3] = rs.getString(c++);
		// miercoles (Calendar.WEDNESDAY = 4)
		h.activo[4] = "S".equalsIgnoreCase(rs.getString(c++));
		h.horaInicial[4] = rs.getString(c++);
		h.horaFinal[4] = rs.getString(c++);
		// jueves (Calendar.THURSDAY = 5)
		h.activo[5] = "S".equalsIgnoreCase(rs.getString(c++));
		h.horaInicial[5] = rs.getString(c++);
		h.horaFinal[5] = rs.getString(c++);
		// viernes (Calendar.FRIDAY = 6)
		h.activo[6] = "S".equalsIgnoreCase(rs.getString(c++));
		h.horaInicial[6] = rs.getString(c++);
		h.horaFinal[6] = rs.getString(c++);
		// sabado (Calendar.SATURDAY = 7)
		h.activo[7] = "S".equalsIgnoreCase(rs.getString(c++));
		h.horaInicial[7] = rs.getString(c++);
		h.horaFinal[7] = rs.getString(c++);
		// domingo (Calendar.SUNDAY = 1)
		h.activo[1] = "S".equalsIgnoreCase(rs.getString(c++));
		h.horaInicial[1] = rs.getString(c++);
		h.horaFinal[1] = rs.getString(c++);
	}

	// =====================================================================
	// CATALOGO VIGENTE: UNA SOLA COPIA PARA COTIZAR Y PARA DESPACHAR
	// =====================================================================
	//
	// Antes cada servicio resolvia esto por su cuenta: MotorCotizar guardaba una copia
	// durante 10 minutos y MotorFinalizarPedido cargaba el catalogo fresco en cada pedido.
	// Entre uno y otro cabia una ventana de hasta 10 minutos en la que la pantalla mostraba
	// un precio y el pedido se guardaba con otro, sin que nadie lo notara.
	//
	// Con esto los dos leen la MISMA copia: lo que el asesor vio es lo que se despacha.
	// El precio nuevo sigue tardando hasta 10 minutos en entrar, igual que antes al cotizar.

	private static final long VIGENCIA_MS = 10 * 60_000L;
	private static final Object CANDADO = new Object();
	private static volatile CatalogoPos vigente;

	/** El catalogo que deben usar TODOS los servicios del motor. */
	public static CatalogoPos obtenerVigente(Connection con) throws Exception {
		final long ahora = System.currentTimeMillis();
		if (vigente != null && (ahora - vigente.cargadoEn < VIGENCIA_MS)) {
			return vigente;
		}
		synchronized (CANDADO) {
			final long ahora2 = System.currentTimeMillis();
			if (vigente != null && (ahora2 - vigente.cargadoEn < VIGENCIA_MS)) {
				return vigente;
			}
			vigente = cargar(con);
			return vigente;
		}
	}

	/**
	 * Igual que el anterior, pero abriendo conexion SOLO si de verdad toca recargar.
	 * Lo usa quien no tiene una conexion a la mano (MotorCotizar): si el catalogo sigue
	 * vigente no se pide conexion ninguna.
	 */
	public static CatalogoPos obtenerVigente() throws Exception {
		final long ahora = System.currentTimeMillis();
		if (vigente != null && (ahora - vigente.cargadoEn < VIGENCIA_MS)) {
			return vigente;
		}
		synchronized (CANDADO) {
			final long ahora2 = System.currentTimeMillis();
			if (vigente != null && (ahora2 - vigente.cargadoEn < VIGENCIA_MS)) {
				return vigente;
			}
			try (Connection con = new conexionCC.ConexionBaseDatos().obtenerConexionBDPrincipal()) {
				vigente = cargar(con);
			}
			return vigente;
		}
	}
}
