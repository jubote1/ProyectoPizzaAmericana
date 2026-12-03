package capaControladorCC.motor;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import java.text.Normalizer;
import java.util.Map;

import capaModeloCC.motor.MotorSolicitud;

/**
 * Utilidades compartidas entre los traductores de canales externos (Rappi, DiDi, Kuno)
 * para evitar duplicar normalizacion, homologacion de liquidos y bebidas en preguntas forzadas.
 */
final class TraductorPlataformaHelper {

	private static final int TIPO_LIQUIDO_NO_EXISTE = 8;

	private TraductorPlataformaHelper() {
	}

	static String normalizar(String texto) {
		if (texto == null) {
			return "";
		}
		String sinAcentos = Normalizer.normalize(texto.trim(), Normalizer.Form.NFD).replaceAll("\\p{M}", "");
		return sinAcentos.replaceAll("\\s+", " ").toLowerCase();
	}

	/**
	 * Carga tanto las descripciones directas de sabor_x_tipo_liquido como los alias activos
	 * de homologacion_producto_pedidovirtual (tipo = 'T'), omitiendo liquidos descontinuados.
	 */
	static void cargarLiquidosHomologados(Connection con, Map<String, Integer> destino) throws Exception {
		try (Statement st = con.createStatement();
				ResultSet rs = st.executeQuery(
						"select descripcion, idproducto, idtipo_liquido from pizzaamericana.sabor_x_tipo_liquido")) {
			while (rs.next()) {
				String desc = rs.getString(1);
				int idProd = rs.getInt(2);
				int idTipo = rs.getInt(3);
				if (desc != null && idProd > 0 && idTipo != TIPO_LIQUIDO_NO_EXISTE) {
					destino.put(normalizar(desc), idProd);
				}
			}
		}

		try (Statement st = con.createStatement();
				ResultSet rs = st.executeQuery(
						"select h.sku, s.idproducto, s.idtipo_liquido "
								+ "from pizzaamericana.homologacion_producto_pedidovirtual h "
								+ "join pizzaamericana.sabor_x_tipo_liquido s on s.idsabor_x_tipo_liquido = h.idinterno "
								+ "where h.tipo = 'T'")) {
			while (rs.next()) {
				String sku = rs.getString(1);
				int idProd = rs.getInt(2);
				int idTipo = rs.getInt(3);
				if (sku != null && idProd > 0 && idTipo != TIPO_LIQUIDO_NO_EXISTE) {
					String clave = normalizar(sku);
					if (!destino.containsKey(clave)) {
						destino.put(clave, idProd);
					}
				}
			}
		}
	}

	/**
	 * Agrega una bebida ligada a una linea padre: si es gratuita o coincide con el precio de
	 * una pregunta forzada del producto padre (ej. precio2 de Gaseosa 1.5), va como Seleccion;
	 * de lo contrario se agrega como linea independiente al pedido.
	 */
	static void agregarBebidaEnLineaOPedido(
			CatalogoPos catalogo,
			MotorSolicitud solicitud,
			MotorSolicitud.Linea lineaPadre,
			int idGasPos,
			double cantidadPadre,
			double precioCobrado) {
		if (precioCobrado <= 0) {
			MotorSolicitud.Seleccion sel = new MotorSolicitud.Seleccion();
			sel.idproductoOpcion = idGasPos;
			sel.mitad = 0;
			sel.cantidad = 1.0;
			lineaPadre.selecciones.add(sel);
			return;
		}
		int idPreg = (catalogo != null && lineaPadre != null)
				? catalogo.preguntaConPrecio(lineaPadre.idproducto, idGasPos, precioCobrado)
				: 0;
		if (idPreg > 0) {
			MotorSolicitud.Seleccion sel = new MotorSolicitud.Seleccion();
			sel.idpregunta = idPreg;
			sel.idproductoOpcion = idGasPos;
			sel.mitad = 0;
			sel.cantidad = 1.0;
			lineaPadre.selecciones.add(sel);
		} else {
			MotorSolicitud.Linea lineaGas = new MotorSolicitud.Linea();
			lineaGas.idproducto = idGasPos;
			lineaGas.cantidad = cantidadPadre;
			solicitud.lineas.add(lineaGas);
		}
	}
}
