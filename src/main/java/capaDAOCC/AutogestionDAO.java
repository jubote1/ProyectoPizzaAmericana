package capaDAOCC;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Map;

import org.apache.log4j.Logger;

import conexionCC.ConexionBaseDatos;

/**
 * Lecturas de la pantalla de Autogestion de pedidos.
 *
 * Todo es de SOLO LECTURA salvo registrarConsulta, que deja la auditoria de quien
 * consulto que pedido y quien escucho que llamada (hay datos personales y grabaciones).
 *
 * El enlace entre la tienda y el central es (idtienda, pedido.numposheader): el numero
 * de pedido de la tienda es exactamente numposheader. pedido.idpedidocontact de la tienda
 * viene siempre en cero y no sirve (medido el 2026-12-14).
 */
public class AutogestionDAO {

	private static final int ESPERA_CONSULTA_SEGUNDOS = 10;

	/** Una fila como mapa columna -> texto. Los nulos quedan como cadena vacia. */
	private static ArrayList<Map<String, String>> filas(final Connection con, final String sql,
			final Object... parametros) throws SQLException {
		final ArrayList<Map<String, String>> lista = new ArrayList<Map<String, String>>();
		final PreparedStatement ps = con.prepareStatement(sql);
		try {
			ps.setQueryTimeout(ESPERA_CONSULTA_SEGUNDOS);
			for (int i = 0; i < parametros.length; i++) {
				ps.setObject(i + 1, parametros[i]);
			}
			final ResultSet rs = ps.executeQuery();
			final ResultSetMetaData md = rs.getMetaData();
			while (rs.next()) {
				final Map<String, String> fila = new LinkedHashMap<String, String>();
				for (int c = 1; c <= md.getColumnCount(); c++) {
					final String valor = rs.getString(c);
					fila.put(md.getColumnLabel(c), valor == null ? "" : valor);
				}
				lista.add(fila);
			}
			rs.close();
		} finally {
			ps.close();
		}
		return lista;
	}

	/** Igual que filas, contra el central, abriendo y cerrando su propia conexion. */
	private static ArrayList<Map<String, String>> central(final String sql, final Object... parametros) {
		Connection con = null;
		try {
			con = new ConexionBaseDatos().obtenerConexionBDPrincipal();
			return filas(con, sql, parametros);
		} catch (final Exception e) {
			Logger.getLogger("log_file").error("AutogestionDAO: " + e.toString());
			return new ArrayList<Map<String, String>>();
		} finally {
			cerrar(con);
		}
	}

	private static void cerrar(final Connection con) {
		if (con != null) {
			try {
				con.close();
			} catch (final Exception e) {
				Logger.getLogger("log_file").error("AutogestionDAO cerrando: " + e.toString());
			}
		}
	}

	private static Map<String, String> primera(final ArrayList<Map<String, String>> lista) {
		return lista.isEmpty() ? null : lista.get(0);
	}

	/** True si alguno de los roles del usuario tiene la pantalla. Se pregunta a la base, no a la sesion. */
	public static boolean tieneAcceso(final int idUsuario) {
		return !central("select 1 from usuario_rol ur"
				+ " join rol_pantalla rp on rp.idrol = ur.idrol"
				+ " join pantalla p on p.idpantalla = rp.idpantalla and p.activo = 'S'"
				+ " where ur.idusuario = ? and p.url_html = 'Autogestion.html' limit 1", idUsuario).isEmpty();
	}

	public static ArrayList<Map<String, String>> tiendas() {
		return central("select idtienda, nombre, hosbd from tienda where funcional = 'S' order by nombre");
	}

	public static Map<String, String> tienda(final int idTienda) {
		return primera(central("select idtienda, nombre, hosbd from tienda where idtienda = ?", idTienda));
	}

	/** Tiendas donde la persona marco ingreso hoy: quien cubre otra tienda debe poder consultarla. */
	public static ArrayList<Integer> tiendasDondeMarcoHoy(final int idUsuario) {
		final ArrayList<Integer> lista = new ArrayList<Integer>();
		for (final Map<String, String> f : central("select distinct e.idtienda from general.empleado_evento e"
				+ " join usuario u on u.idempleado = e.id"
				+ " where u.id = ? and u.idempleado > 0 and e.fecha = curdate() and e.tipo_evento = 'INGRESO'",
				idUsuario)) {
			lista.add(Integer.valueOf(f.get("idtienda")));
		}
		return lista;
	}

	/** El pedido de HOY del central con ese numero de tienda. Puede venir mas de uno. */
	public static ArrayList<Map<String, String>> pedidosDeHoy(final int idTienda, final int numeroTienda) {
		return central("select p.idpedido, p.numposheader, p.idtienda, p.idcliente, p.idestadopedido,"
				+ " ifnull((select tp.nombre from tipo_pedido tp where tp.idtipopedido = p.idtipopedido),'') tipo_pedido,"
				+ " ifnull(e.descripcion,'') estado_central, ifnull(p.origen,'') origen,"
				+ " ifnull(p.fuentepedido,'') fuentepedido, p.idordencomercio, p.total_neto, p.total_bruto,"
				+ " p.descuento, p.impuesto, p.tiempopedido, p.idtipopedido, p.programado,"
				+ " ifnull(p.hora_programado,'') hora_programado, ifnull(p.usuariopedido,'') usuariopedido,"
				+ " ifnull(p.usuarioreenvio,'') usuarioreenvio,"
				+ " ifnull((select u.nombre_largo from usuario u where u.nombre = p.usuariopedido limit 1),'') agente,"
				+ " ifnull(date_format(p.fechainsercion,'%H:%i'),'') hora_ingreso,"
				+ " ifnull(date_format(p.fechafinalizacion,'%H:%i'),'') hora_finalizado,"
				+ " ifnull(date_format(p.fechaenviotienda,'%H:%i'),'') hora_envio,"
				+ " ifnull(date_format(p.fechapagovirtual,'%H:%i'),'') hora_pago,"
				+ " p.enviadopixel, ifnull(p.idlink,'') idlink,"
				+ " cast(p.cancelado as unsigned) cancelado,"
				+ " ifnull(date_format(p.fecha_cancelacion,'%H:%i'),'') hora_cancelacion,"
				+ " ifnull(p.retenido_motivo,'') retenido_motivo,"
				+ " ifnull(c.nombre,'') cli_nombre, ifnull(c.apellido,'') cli_apellido,"
				+ " ifnull(c.direccion,'') cli_direccion, ifnull(c.zona,'') cli_barrio,"
				+ " ifnull(c.observacion,'') cli_observacion,"
				+ " ifnull(c.observacion_virtual,'') cli_observacion_virtual,"
				+ " ifnull(c.telefono,'') cli_telefono, ifnull(c.telefono_celular,'') cli_celular"
				+ " from pedido p"
				+ " left join cliente c on c.idcliente = p.idcliente"
				+ " left join estado_pedido e on e.idestadopedido = p.idestadopedido"
				+ " where p.idtienda = ? and p.numposheader = ? and p.fechapedido = curdate()"
				+ " order by p.idpedido desc", idTienda, numeroTienda);
	}

	/** Pedidos de HOY de un telefono en una tienda: para el que solo existe en la tienda. */
	public static ArrayList<Map<String, String>> pedidosDeHoyPorTelefono(final String telefono, final int idTienda) {
		return central("select p.idpedido, p.numposheader, p.total_neto, ifnull(p.origen,'') origen,"
				+ " ifnull(date_format(p.fechainsercion,'%H:%i'),'') hora"
				+ " from pedido p join cliente c on c.idcliente = p.idcliente"
				+ " where p.fechapedido = curdate() and p.idtienda = ?"
				+ " and (c.telefono = ? or c.telefono_celular = ?) order by p.idpedido desc limit 6",
				idTienda, telefono, telefono);
	}

	/** Otros pedidos de HOY del mismo cliente: sirve para ver envios repetidos. */
	public static ArrayList<Map<String, String>> otrosPedidosDelCliente(final int idCliente, final int idPedido) {
		return central("select p.idpedido, p.numposheader, p.total_neto, ifnull(p.origen,'') origen,"
				+ " ifnull(t.nombre,'') tienda, ifnull(date_format(p.fechainsercion,'%H:%i'),'') hora"
				+ " from pedido p left join tienda t on t.idtienda = p.idtienda"
				+ " where p.idcliente = ? and p.fechapedido = curdate() and p.idpedido <> ?"
				+ " order by p.idpedido desc limit 6", idCliente, idPedido);
	}

	public static ArrayList<Map<String, String>> detalleCentral(final int idPedido) {
		return central("select d.cantidad, d.valorunitario, d.valortotal, ifnull(d.adicion,'') adicion,"
				+ " ifnull(d.observacion,'') observacion, ifnull(pr.nombre,'') producto,"
				+ " ifnull(e1.nombre,'') especialidad1, ifnull(e2.nombre,'') especialidad2,"
				+ " ifnull(s.descripcion,'') sabor"
				+ " from detalle_pedido d"
				+ " left join producto pr on pr.idproducto = d.idproducto"
				+ " left join especialidad e1 on e1.idespecialidad = d.idespecialidad1"
				+ " left join especialidad e2 on e2.idespecialidad = d.idespecialidad2"
				+ " left join sabor_x_tipo_liquido s on s.idsabor_x_tipo_liquido = d.idsabortipoliquido"
				+ " where d.idpedido = ? order by d.iddetalle_pedido", idPedido);
	}

	public static ArrayList<Map<String, String>> formasPagoCentral(final int idPedido) {
		return central("select f.idforma_pago, ifnull(fp.nombre,'') nombre, f.valortotal, f.valorformapago"
				+ " from pedido_forma_pago f left join forma_pago fp on fp.idforma_pago = f.idforma_pago"
				+ " where f.idpedido = ?", idPedido);
	}

	public static String nombreFormaPago(final int idFormaPago) {
		final Map<String, String> f = primera(
				central("select nombre from forma_pago where idforma_pago = ?", idFormaPago));
		return f == null ? "" : f.get("nombre");
	}

	// ---------------------------------------------------------------------------------
	// Lo que llego tal cual de cada plataforma.
	//
	// Las tablas log_pedido_* no tienen indice por orden ni por fecha, asi que se recorre
	// solo la cola por la llave primaria: unos dias de eventos, que sobra para un pedido de hoy.
	// ---------------------------------------------------------------------------------

	private static ArrayList<Map<String, String>> logsPorTexto(final String tabla, final int ventana,
			final String texto) {
		return central("select idlog, date_format(fecha_real,'%H:%i') hora, datos_json from " + tabla
				+ " where idlog > (select max(idlog) from " + tabla + ") - " + ventana
				+ " and datos_json like concat('%', ?, '%') order by idlog", texto);
	}

	public static ArrayList<Map<String, String>> logsDidi(final long idOrdenComercio) {
		return logsPorTexto("log_pedido_didi", 30000, String.valueOf(idOrdenComercio));
	}

	public static ArrayList<Map<String, String>> logsRappi(final long idOrdenComercio) {
		return logsPorTexto("log_pedido_rappi", 8000, String.valueOf(idOrdenComercio));
	}

	public static ArrayList<Map<String, String>> logsKuno(final long idOrdenComercio) {
		return logsPorTexto("log_pedido_virtual_kuno", 2500, String.valueOf(idOrdenComercio));
	}

	/** El bot de WhatsApp: el pedido armado queda en info_lead de la fila marcada con el idpedido. */
	public static Map<String, String> logBot(final int idPedido) {
		return primera(central("select date_format(fecha_real,'%H:%i') hora, info_lead from log_pedido_crmbot"
				+ " where idlog > (select max(idlog) from log_pedido_crmbot) - 20000 and idpedido = ?"
				+ " and length(info_lead) > 2 order by idlog desc limit 1", idPedido));
	}

	// ---------------------------------------------------------------------------------
	// La tienda
	// ---------------------------------------------------------------------------------

	/** Lo que sabe la tienda del pedido. conectada=false cuando no contesto. */
	public static class EnTienda {
		public boolean conectada;
		public Map<String, String> pedido;
		public ArrayList<Map<String, String>> historial = new ArrayList<Map<String, String>>();
		public ArrayList<Map<String, String>> detalle = new ArrayList<Map<String, String>>();
		public ArrayList<Map<String, String>> pagos = new ArrayList<Map<String, String>>();
		public ArrayList<Map<String, String>> novedades = new ArrayList<Map<String, String>>();
	}

	public static EnTienda leerTienda(final String hosbd, final int numero) {
		final EnTienda t = new EnTienda();
		if (hosbd == null || hosbd.trim().isEmpty()) {
			return t;
		}
		Connection con = null;
		try {
			con = new ConexionBaseDatos().obtenerConexionBDTiendaRemota(hosbd);
			if (con == null) {
				return t;
			}
			t.pedido = primera(filas(con, "select p.idpedidotienda, p.idestado, ifnull(e.descripcion,'') estado,"
					+ " p.total_neto, ifnull(p.estacion,'') estacion, ifnull(p.usuariopedido,'') usuariopedido,"
					+ " p.idmotivoanulacion, ifnull(m.descripcion,'') motivo_anulacion,"
					+ " ifnull(p.obs_anulacion,'') obs_anulacion,"
					+ " ifnull(p.usuario_aut_anulacion,'') autorizo_anulacion,"
					+ " p.iddomiciliario, ifnull(u.nombre_largo,'') domiciliario,"
					+ " ifnull(p.obs_domiciliario,'') obs_domiciliario, ifnull(p.observacion,'') observacion,"
					+ " p.programado, ifnull(p.hora_programado,'') hora_programado, p.tiempopedido,"
					+ " ifnull(date_format(p.fechainsercion,'%H:%i'),'') hora_ingreso,"
					+ " p.domicilio_tercerizado, ifnull(p.empresa_tercerizada,'') empresa_tercerizada,"
					+ " ifnull(c.nombre,'') cli_nombre, ifnull(c.apellido,'') cli_apellido,"
					+ " ifnull(c.direccion,'') cli_direccion, ifnull(c.zona,'') cli_barrio,"
					+ " ifnull(c.telefono,'') cli_telefono, ifnull(c.telefono_celular,'') cli_celular"
					+ " from pedido p"
					+ " left join estado e on e.idestado = p.idestado"
					+ " left join motivo_anulacion_pedido m on m.idmotivoanulacion = p.idmotivoanulacion"
					+ " left join usuario u on u.id = p.iddomiciliario"
					+ " left join cliente c on c.idcliente = p.idcliente"
					+ " where p.idpedidotienda = ? and p.fechapedido = curdate()", numero));
			t.conectada = true;
			if (t.pedido == null) {
				return t;
			}
			t.historial = filas(con, "select date_format(c.fechacambio,'%H:%i') hora, c.idestadoposterior,"
					+ " ifnull(e.descripcion,'') estado, c.usuario"
					+ " from cambios_estado_pedido c left join estado e on e.idestado = c.idestadoposterior"
					+ " where c.idpedidotienda = ? order by c.fechacambio, c.idcambioestado", numero);
			t.detalle = filas(con, "select d.cantidad, d.valortotal, ifnull(pr.descripcion,'') producto,"
					+ " ifnull(d.observacion,'') observacion, d.iddetalle_pedido_master,"
					+ " d.idmotivoanulacion"
					+ " from detalle_pedido d left join producto pr on pr.idproducto = d.idproducto"
					+ " where d.idpedidotienda = ? order by d.iddetalle_pedido", numero);
			t.pagos = filas(con, "select f.idforma_pago, ifnull(fp.nombre,'') nombre, f.valortotal,"
					+ " f.valorformapago from pedido_forma_pago f"
					+ " left join forma_pago fp on fp.idforma_pago = f.idforma_pago"
					+ " where f.idpedidotienda = ?", numero);
			// La tabla de novedades no existe en todas las tiendas: su falta no dana el resto.
			try {
				t.novedades = filas(con, "select date_format(fecha,'%H:%i') hora, novedad"
						+ " from pedido_novedad_plataforma where idpedidotienda = ? and date(fecha) = curdate()"
						+ " order by fecha", numero);
			} catch (final SQLException e) {
				Logger.getLogger("log_file").info("AutogestionDAO sin novedades: " + e.getMessage());
			}
		} catch (final Exception e) {
			Logger.getLogger("log_file").error("AutogestionDAO tienda " + hosbd + ": " + e.toString());
		} finally {
			cerrar(con);
		}
		return t;
	}

	// ---------------------------------------------------------------------------------
	// Auditoria
	// ---------------------------------------------------------------------------------

	public static void registrarConsulta(final int idUsuario, final String usuario, final String accion,
			final int idTienda, final int numeroTienda, final String detalle) {
		Connection con = null;
		try {
			con = new ConexionBaseDatos().obtenerConexionBDPrincipal();
			final PreparedStatement ps = con.prepareStatement("insert into autogestion_consulta"
					+ " (idusuario, usuario, accion, idtienda, numero_tienda, detalle) values (?, ?, ?, ?, ?, ?)");
			ps.setInt(1, idUsuario);
			ps.setString(2, usuario == null ? "" : usuario);
			ps.setString(3, accion);
			ps.setInt(4, idTienda);
			ps.setInt(5, numeroTienda);
			ps.setString(6, detalle == null ? "" : (detalle.length() > 200 ? detalle.substring(0, 200) : detalle));
			ps.executeUpdate();
			ps.close();
		} catch (final Exception e) {
			Logger.getLogger("log_file").error("AutogestionDAO auditoria: " + e.toString());
		} finally {
			cerrar(con);
		}
	}

	// ---------------------------------------------------------------------------------
	// Quien autoriza desde el POS
	// ---------------------------------------------------------------------------------

	/**
	 * El administrador que autorizo en la tienda con su huella, buscado en general.empleado.
	 *
	 * Devuelve null si no existe, si no esta activo o si no es administrador. Los usuarios
	 * creados localmente en una tienda (id >= 900000) no viven aqui y por eso no pueden
	 * autorizar: tampoco tendrian un correo donde recibir la grabacion.
	 *
	 * activo es binario y el valor "activo" es 0x31 -el caracter 1-, no el numero 1.
	 */
	public static Map<String, String> administrador(final int idEmpleado) {
		return primera(central("select id, nombre, nombre_largo, email from general.empleado"
				+ " where id = ? and administrador = 'S' and activo = 0x31", idEmpleado));
	}
}
