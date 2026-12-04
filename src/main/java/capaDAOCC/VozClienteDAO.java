package capaDAOCC;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;

import org.apache.log4j.Logger;

import conexionCC.ConexionBaseDatos;

/**
 * Quien es el que esta llamando. Datos para VozBuscarCliente (familia /api/voz/v1).
 *
 * POR QUE NO SE REUSO obtenerClienteIA
 *
 * Ese metodo se arreglo el 3 de diciembre (consulta preparada y orden por ultimo pedido) y sigue
 * sirviendo para quien ya lo usa, pero para una llamada de voz le faltan tres cosas:
 *
 * 1. Solo busca en `telefono`. Si el numero esta guardado en `telefono_celular`, el cliente sale
 *    como nuevo y el agente lo vuelve a crear. Aqui se buscan los dos. La base resuelve el OR con
 *    index_merge sobre los dos indices (2 filas), no recorriendo las 274.000.
 * 2. Exige pedido en los ultimos 365 dias (es un JOIN, no un LEFT JOIN). A un cliente de hace 14
 *    meses lo trata como desconocido, y ese es justo el que termina duplicado. Aqui el pedido es
 *    opcional: si no pidio en el ano, igual aparece, con ultimo_pedido vacio.
 * 3. Devuelve 2 registros y no dice si habia mas. Aqui son 3 y se informa el total, que es lo que
 *    le permite al agente preguntar "tengo tres direcciones suyas, a cual le mandamos?" en vez de
 *    escoger por su cuenta.
 *
 * POR QUE 3
 *
 * Medido el 3 de diciembre sobre los clientes activos: 209.830 telefonos tienen un solo registro,
 * 27.811 tienen dos y 5.668 tienen tres. Con tres se cubre el 97,5% de los telefonos completo.
 * Por encima de eso casi siempre no es una persona sino un comodin: el campeon es 3225556677,
 * "CLIENTE RAPPI", con 340 registros inventados.
 *
 * SOLO LEE.
 */
public class VozClienteDAO {

	/** Cuantos registros se devuelven como maximo. */
	public static final int MAXIMO = 3;

	public static class ClienteDeVoz {
		public int idCliente;
		public String nombre = "";
		public String apellido = "";
		public String direccion = "";
		public String nomenclatura = "";
		public String barrio = "";
		public String municipio = "";
		public String referencia = "";
		public String telefono = "";
		public String telefonoCelular = "";
		public String email = "";
		public boolean autorizaDatos;
		public String fechaNacimiento = "";
		public int idTienda;
		public String tienda = "";
		public double latitud;
		public double longitud;
		public double distanciaTienda;
		public String ultimoPedido = "";
		public int pedidosUltimoAno;
	}

	/** Lo que encontro la busqueda: los registros que se devuelven y cuantos habia en total. */
	public static class Hallazgo {
		public final ArrayList<ClienteDeVoz> clientes = new ArrayList<ClienteDeVoz>();
		public int totalRegistros;
	}

	/**
	 * Se traen hasta 12 candidatos para poder ordenarlos por ultimo pedido antes de recortar a 3.
	 * Recortar en la base por idcliente seria mas barato pero devolveria el registro mas NUEVO, no
	 * el que el cliente usa, que son cosas distintas.
	 */
	private static final int CANDIDATOS = 12;

	public static Hallazgo buscarPorTelefono(final String telefono) {

		final Logger logger = Logger.getLogger("log_file");
		final Hallazgo hallazgo = new Hallazgo();

		if (telefono == null || telefono.trim().isEmpty()) {
			return (hallazgo);
		}

		final String tel = telefono.trim();
		final ConexionBaseDatos con = new ConexionBaseDatos();
		Connection con1 = null;

		try {
			con1 = con.obtenerConexionBDPrincipal();

			final String consulta = "select a.idcliente, a.nombre, a.apellido, a.direccion, a.zona,"
					+ " a.observacion, a.telefono, a.telefono_celular, a.email, a.politica_datos,"
					+ " a.fecha_nacimiento, a.latitud, a.longitud, a.distancia_tienda, a.idtienda,"
					+ " b.nombre nombretienda, c.nombre nombremunicipio, d.nomenclatura"
					+ " from cliente a"
					+ " left outer join tienda b on a.idtienda = b.idtienda"
					+ " left outer join municipio c on a.idmunicipio = c.idmunicipio"
					+ " left outer join nomenclatura_direccion d on a.idnomenclatura = d.idnomenclatura"
					+ " where (a.telefono = ? or a.telefono_celular = ?) and a.activo = 1"
					+ " order by a.idcliente desc"
					+ " limit " + CANDIDATOS;

			logger.info(consulta);

			final PreparedStatement stm = con1.prepareStatement(consulta);
			stm.setString(1, tel);
			stm.setString(2, tel);

			final ResultSet rs = stm.executeQuery();
			final ArrayList<ClienteDeVoz> candidatos = new ArrayList<ClienteDeVoz>();

			while (rs.next()) {
				final ClienteDeVoz c = new ClienteDeVoz();
				c.idCliente = rs.getInt("idcliente");
				c.nombre = texto(rs.getString("nombre"));
				c.apellido = texto(rs.getString("apellido"));
				c.direccion = texto(rs.getString("direccion"));
				c.nomenclatura = texto(rs.getString("nomenclatura"));
				c.barrio = texto(rs.getString("zona"));
				c.municipio = texto(rs.getString("nombremunicipio"));
				c.referencia = texto(rs.getString("observacion"));
				c.telefono = texto(rs.getString("telefono"));
				c.telefonoCelular = texto(rs.getString("telefono_celular"));
				c.email = texto(rs.getString("email"));
				c.autorizaDatos = "S".equalsIgnoreCase(texto(rs.getString("politica_datos")));
				c.fechaNacimiento = texto(rs.getString("fecha_nacimiento"));
				c.latitud = rs.getDouble("latitud");
				c.longitud = rs.getDouble("longitud");
				c.distanciaTienda = rs.getDouble("distancia_tienda");
				c.idTienda = rs.getInt("idtienda");
				c.tienda = texto(rs.getString("nombretienda"));
				candidatos.add(c);
			}

			rs.close();
			stm.close();

			hallazgo.totalRegistros = candidatos.size();

			if (!candidatos.isEmpty()) {
				ponerUltimoPedido(con1, candidatos);
			}

			con1.close();
			con1 = null;

			Collections.sort(candidatos, new Comparator<ClienteDeVoz>() {
				public int compare(final ClienteDeVoz a, final ClienteDeVoz b) {
					// El mas reciente primero. Los que no tienen pedido en el ano van al final,
					// pero van: son los que hoy se duplican.
					final int porFecha = b.ultimoPedido.compareTo(a.ultimoPedido);
					if (porFecha != 0) {
						return (porFecha);
					}
					return (b.idCliente - a.idCliente);
				}
			});

			for (int i = 0; i < candidatos.size() && i < MAXIMO; i++) {
				hallazgo.clientes.add(candidatos.get(i));
			}

		} catch (final Exception e) {
			logger.error("VozClienteDAO.buscarPorTelefono: " + e.toString());
		} finally {
			cerrar(con1);
		}

		return (hallazgo);
	}

	/**
	 * Una sola consulta para todos los candidatos, por idcliente (indice FK1_CLIENTES). No se hace
	 * dentro de la consulta de arriba a proposito: ahi seria una subconsulta por fila.
	 */
	private static void ponerUltimoPedido(final Connection con1, final ArrayList<ClienteDeVoz> candidatos)
			throws Exception {

		final StringBuilder huecos = new StringBuilder();
		for (int i = 0; i < candidatos.size(); i++) {
			huecos.append((i == 0) ? "?" : ",?");
		}

		final String consulta = "select idcliente, max(fechapedido) ultimo, count(*) cuantos"
				+ " from pedido"
				+ " where idcliente in (" + huecos + ")"
				+ "   and fechapedido >= DATE_SUB(CURDATE(), INTERVAL 365 DAY)"
				+ " group by idcliente";

		final PreparedStatement stm = con1.prepareStatement(consulta);
		for (int i = 0; i < candidatos.size(); i++) {
			stm.setInt(i + 1, candidatos.get(i).idCliente);
		}

		final ResultSet rs = stm.executeQuery();
		final HashMap<Integer, String> ultimos = new HashMap<Integer, String>();
		final HashMap<Integer, Integer> cuentas = new HashMap<Integer, Integer>();

		while (rs.next()) {
			final Integer id = Integer.valueOf(rs.getInt("idcliente"));
			ultimos.put(id, texto(rs.getString("ultimo")));
			cuentas.put(id, Integer.valueOf(rs.getInt("cuantos")));
		}

		rs.close();
		stm.close();

		for (final ClienteDeVoz c : candidatos) {
			final Integer id = Integer.valueOf(c.idCliente);
			if (ultimos.containsKey(id)) {
				c.ultimoPedido = ultimos.get(id);
				c.pedidosUltimoAno = cuentas.get(id).intValue();
			}
		}
	}

	private static String texto(final String valor) {
		return ((valor == null) ? "" : valor.trim());
	}

	private static void cerrar(final Connection con1) {
		if (con1 == null) {
			return;
		}
		try {
			con1.close();
		} catch (final Exception e) {
			// Si ya estaba cerrada no hay nada que hacer.
		}
	}
}
