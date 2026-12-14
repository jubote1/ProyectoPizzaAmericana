package capaDAOCC;

import java.sql.Connection;
import java.util.Date;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.sql.Types;
import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.time.format.ResolverStyle;
import java.util.ArrayList;
import java.util.Locale;
import java.sql.ResultSet;
import org.apache.log4j.Logger;
import capaModeloCC.Cliente;
import capaModeloCC.Tienda;
import conexionCC.ConexionBaseDatos;
import utilidadesCC.ContextoAuditoria;
/**
 * Clase que se encarga de todo lo relacionado con clientes y la interacci�n con la base de datos
 * @author JuanDavid
 *
 */
public class ClienteDAO {
	  private static final DateTimeFormatter FORMATTER = new DateTimeFormatterBuilder()
	            .appendOptional(DateTimeFormatter.ofPattern("dd/MM/yyyy"))
	            .appendOptional(DateTimeFormatter.ofPattern("MM-dd-yyyy"))
	            .appendOptional(DateTimeFormatter.ofPattern("yyyy/MM/dd"))
	            .appendOptional(DateTimeFormatter.ofPattern("yyyy-MM-dd"))
	            .appendOptional(DateTimeFormatter.ofPattern("dd-MM-yyyy"))
	            .toFormatter(Locale.getDefault())
	            .withResolverStyle(ResolverStyle.STRICT);
	/**
	 * 
	 * @param tel Dado el telef�no de un cliente se encarga de retornar en un array list de objetos tipo liente
	 * la informaci�n de los registros que coincidente con dicho tel�fono.
	 * @return ArrayList de tipo cliente con la informaci�n de clientes que coinciden con el tel�fono dado.
	 */
	public static ArrayList<Cliente> obtenerCliente(String tel)
	{
		Logger logger = Logger.getLogger("log_file");
		ArrayList<Cliente> clientes = new ArrayList();
		ConexionBaseDatos con = new ConexionBaseDatos();
		Connection con1 = con.obtenerConexionBDPrincipal();
		try
		{
			//Con parametros (?): el telefono llega de la tienda virtual (lo escribe el cliente) y de pantallas.
			String consulta = "select a.idcliente, b.nombre nombreTienda, a.idtienda, a.nombre, a.apellido, a.nombrecompania, a.direccion, a.zona, a.observacion, a.telefono, c.nombre nombremunicipio, a.latitud, a.longitud, a.distancia_tienda, a.memcode, a.idnomenclatura, a.num_nomencla1, a.num_nomencla2, a.num3, d.nomenclatura, a.activo, a.zona_tienda, a.telefono_celular, a.email, a.politica_datos, a.fecha_nacimiento, a.facturar_sin, a.email_facturacion, a.idtipopersona, a.identificacion from cliente a left outer join tienda b on a.idtienda = b.idtienda left outer join municipio c on a.idmunicipio = c.idmunicipio left outer join nomenclatura_direccion d on a.idnomenclatura = d.idnomenclatura where a.telefono = ? and activo = 1";
			PreparedStatement stm = con1.prepareStatement(consulta);
			stm.setString(1, tel);
			logger.info("ClienteDAO consulta por telefono");
			ResultSet rs = stm.executeQuery();
			int idcliente;
			String nombreTienda;
			String nombreCliente;
			String apellido;
			String nombreCompania;
			String direccion;
			String zona;
			String observacion;
			String telefono;
			String municipio;
			float latitud;
			float longitud;
			double distanciaTienda;
			int idTienda;
			int memcode;
			int idnomenclatura;
			String numNomenclatura1;
			String numNomenclatura2;
			String num3;
			String nomenclatura;
			String zonaTienda;
			String telefonoCelular;
			String email;
			String politicaDatos;
			String fechaNacimiento;
			String clienteSinIden;
			String emailFact;
			int idTipoPersona;
			String identificacion;
			while(rs.next()){
				idcliente = rs.getInt("idcliente");
				nombreTienda = rs.getString("nombreTienda");
				nombreCliente = rs.getString("nombre");
				apellido = rs.getString("apellido");
				nombreCompania = rs.getString("nombrecompania");
				direccion = rs.getString("direccion");
				zona = rs.getString("zona");
				observacion = rs.getString("observacion");
				telefono = rs.getString("telefono");
				municipio = rs.getString("nombremunicipio");
				latitud = rs.getFloat("latitud");
				longitud = rs.getFloat("longitud");
				idTienda = rs.getInt("idtienda");
				distanciaTienda = rs.getDouble("distancia_tienda");
				memcode = rs.getInt("memcode");
				idnomenclatura = rs.getInt("idnomenclatura");
				numNomenclatura1 = rs.getString("num_nomencla1");
				numNomenclatura2 = rs.getString("num_nomencla2");
				num3 = rs.getString("num3");
				nomenclatura = rs.getString("nomenclatura");
				zonaTienda = rs.getString("zona_tienda");
				telefonoCelular = rs.getString("telefono_celular");
				email = rs.getString("email");
				politicaDatos = rs.getString("politica_datos");
				fechaNacimiento = rs.getString("fecha_nacimiento");
				Cliente clien = new Cliente( idcliente, telefono, nombreCliente,apellido, nombreCompania, direccion,municipio,latitud, longitud, distanciaTienda, zona, observacion, nombreTienda, idTienda, memcode,idnomenclatura, numNomenclatura1, numNomenclatura2, num3, nomenclatura);
				clien.setZonaTienda(zonaTienda);
				clien.setTelefonoCelular(telefonoCelular);
				clien.setEmail(email);
				clien.setPoliticaDatos(politicaDatos);
				if(fechaNacimiento == null)
				{
					fechaNacimiento = "";
				}
				clienteSinIden = rs.getString("facturar_sin");
				emailFact = rs.getString("email_facturacion");
				if(emailFact == null)
				{
					emailFact = "";
				}
				idTipoPersona = rs.getInt("idtipopersona");
				identificacion = rs.getString("identificacion");
				if(identificacion == null)
				{
					identificacion = "";
				}
				clien.setFechaNacimiento(fechaNacimiento);
				clien.setClienteSinIden(clienteSinIden);
				clien.setEmailFacturacion(emailFact);
				clien.setIdTipoPersona(idTipoPersona);
				clien.setIdentificacion(identificacion);
				clientes.add(clien);
			}
			rs.close();
			stm.close();
			con1.close();
		}catch (Exception e){
			logger.error(e.toString());
			try
			{
				con1.close();
			}catch(Exception e1)
			{
			}
		}
		return(clientes);
		
	}
	
	
	/**
	 * 
	 * @param tel Dado el telef�no de un cliente se encarga de retornar en un array list de objetos tipo liente
	 * la informaci�n de los registros que coincidente con dicho tel�fono.
	 * @return ArrayList de tipo cliente con la informaci�n de clientes que coinciden con el tel�fono dado.
	 */
	public static ArrayList<Cliente> obtenerClienteIA(String tel)
	{
		Logger logger = Logger.getLogger("log_file");
		ArrayList<Cliente> clientes = new ArrayList();
		ConexionBaseDatos con = new ConexionBaseDatos();
		Connection con1 = con.obtenerConexionBDPrincipal();
		try
		{
			// El telefono viaja como PARAMETRO, no pegado a la consulta. Antes entraba concatenado
			// dos veces, y como GetClienteIA no exige autenticacion, cualquiera podia mandar SQL
			// en lugar de un numero y sacar la base de clientes.
			//
			// El ORDER BY tampoco es un adorno: con LIMIT 2 y sin orden, la base devolvia DOS
			// CUALESQUIERA de las direcciones. La descripcion del servicio dice que son las dos
			// mas recientes y hasta hoy no era cierto. Se ordena por el ultimo pedido de cada
			// registro, del mas reciente al mas viejo.
			String consulta = "select a.idcliente, b.nombre nombreTienda, a.idtienda, a.nombre, a.apellido, a.nombrecompania, a.direccion, a.zona, a.observacion, a.telefono, c.nombre nombremunicipio, a.latitud, a.longitud, a.distancia_tienda, a.memcode, a.idnomenclatura, a.num_nomencla1, a.num_nomencla2, a.num3, d.nomenclatura, a.activo, a.zona_tienda, a.telefono_celular, a.email, a.politica_datos, a.fecha_nacimiento, a.facturar_sin, a.email_facturacion, a.idtipopersona, a.identificacion"
					+ " from cliente a"
					+ " left outer join tienda b on a.idtienda = b.idtienda"
					+ " left outer join municipio c on a.idmunicipio = c.idmunicipio"
					+ " left outer join nomenclatura_direccion d on a.idnomenclatura = d.idnomenclatura"
					+ " join (SELECT z.idcliente, MAX(z.fechapedido) ultimo"
					+ "         FROM pedido z, cliente y"
					+ "        WHERE z.idcliente = y.idcliente"
					+ "          AND z.fechapedido >= DATE_SUB(CURDATE(), INTERVAL 365 DAY)"
					+ "          AND y.telefono = ?"
					+ "        GROUP BY z.idcliente) u on u.idcliente = a.idcliente"
					+ " where a.telefono = ? and a.activo = 1"
					+ " order by u.ultimo desc, a.idcliente desc"
					+ " LIMIT 2";
			logger.info(consulta);
			PreparedStatement stm = con1.prepareStatement(consulta);
			stm.setString(1, (tel == null) ? "" : tel.trim());
			stm.setString(2, (tel == null) ? "" : tel.trim());
			ResultSet rs = stm.executeQuery();
			int idcliente;
			String nombreTienda;
			String nombreCliente;
			String apellido;
			String nombreCompania;
			String direccion;
			String zona;
			String observacion;
			String telefono;
			String municipio;
			float latitud;
			float longitud;
			double distanciaTienda;
			int idTienda;
			int memcode;
			int idnomenclatura;
			String numNomenclatura1;
			String numNomenclatura2;
			String num3;
			String nomenclatura;
			String zonaTienda;
			String telefonoCelular;
			String email;
			String politicaDatos;
			String fechaNacimiento;
			String clienteSinIden;
			String emailFact;
			int idTipoPersona;
			String identificacion;
			while(rs.next()){
				idcliente = rs.getInt("idcliente");
				nombreTienda = rs.getString("nombreTienda");
				nombreCliente = rs.getString("nombre");
				apellido = rs.getString("apellido");
				nombreCompania = rs.getString("nombrecompania");
				direccion = rs.getString("direccion");
				zona = rs.getString("zona");
				observacion = rs.getString("observacion");
				telefono = rs.getString("telefono");
				municipio = rs.getString("nombremunicipio");
				latitud = rs.getFloat("latitud");
				longitud = rs.getFloat("longitud");
				idTienda = rs.getInt("idtienda");
				distanciaTienda = rs.getDouble("distancia_tienda");
				memcode = rs.getInt("memcode");
				idnomenclatura = rs.getInt("idnomenclatura");
				numNomenclatura1 = rs.getString("num_nomencla1");
				numNomenclatura2 = rs.getString("num_nomencla2");
				num3 = rs.getString("num3");
				nomenclatura = rs.getString("nomenclatura");
				zonaTienda = rs.getString("zona_tienda");
				telefonoCelular = rs.getString("telefono_celular");
				email = rs.getString("email");
				politicaDatos = rs.getString("politica_datos");
				fechaNacimiento = rs.getString("fecha_nacimiento");
				Cliente clien = new Cliente( idcliente, telefono, nombreCliente,apellido, nombreCompania, direccion,municipio,latitud, longitud, distanciaTienda, zona, observacion, nombreTienda, idTienda, memcode,idnomenclatura, numNomenclatura1, numNomenclatura2, num3, nomenclatura);
				clien.setZonaTienda(zonaTienda);
				clien.setTelefonoCelular(telefonoCelular);
				clien.setEmail(email);
				clien.setPoliticaDatos(politicaDatos);
				if(fechaNacimiento == null)
				{
					fechaNacimiento = "";
				}
				clienteSinIden = rs.getString("facturar_sin");
				emailFact = rs.getString("email_facturacion");
				if(emailFact == null)
				{
					emailFact = "";
				}
				idTipoPersona = rs.getInt("idtipopersona");
				identificacion = rs.getString("identificacion");
				if(identificacion == null)
				{
					identificacion = "";
				}
				clien.setFechaNacimiento(fechaNacimiento);
				clien.setClienteSinIden(clienteSinIden);
				clien.setEmailFacturacion(emailFact);
				clien.setIdTipoPersona(idTipoPersona);
				clien.setIdentificacion(identificacion);
				clientes.add(clien);
			}
			rs.close();
			stm.close();
			con1.close();
		}catch (Exception e){
			logger.error(e.toString());
			try
			{
				con1.close();
			}catch(Exception e1)
			{
			}
		}
		return(clientes);
		
	}
	
	/**
	 * M�todo que retorna el �ltimo cliente asociado a  un pedido por parte de este cliente
	 * con el fin de dar la informaci�n m�s actualizada posible
	 * @param tel
	 * @return
	 */
	public static Cliente obtenerClienteUltimoPedido(String tel)
	{
		Logger logger = Logger.getLogger("log_file");
		Cliente cliente = new Cliente();
		cliente.setIdcliente(0);
		ConexionBaseDatos con = new ConexionBaseDatos();
		Connection con1 = con.obtenerConexionBDPrincipal();
		try
		{
			Statement stm = con1.createStatement();
			String consulta = "select a.idcliente, b.nombre nombreTienda, a.idtienda, a.nombre, a.apellido, a.nombrecompania, a.direccion, a.zona, a.observacion, a.telefono, c.nombre nombremunicipio, a.latitud, a.longitud, a.distancia_tienda, a.memcode, a.idnomenclatura, a.num_nomencla1, a.num_nomencla2, a.num3, d.nomenclatura, a.activo, a.zona_tienda, a.telefono_celular, a.email, a.politica_datos from cliente a left outer join tienda b on a.idtienda = b.idtienda left outer join municipio c on a.idmunicipio = c.idmunicipio left outer join nomenclatura_direccion d on a.idnomenclatura = d.idnomenclatura left outer join pedido e on a.idcliente = e.idcliente where (a.telefono = '" + tel +"' or a.telefono_celular = '" + tel + "') and activo = 1 order by e.idpedido desc";
			logger.info(consulta);
			ResultSet rs = stm.executeQuery(consulta);
			int idcliente;
			String nombreTienda;
			String nombreCliente;
			String apellido;
			String nombreCompania;
			String direccion;
			String zona;
			String observacion;
			String telefono;
			String municipio;
			float latitud;
			float longitud;
			double distanciaTienda;
			int idTienda;
			int memcode;
			int idnomenclatura;
			String numNomenclatura1;
			String numNomenclatura2;
			String num3;
			String nomenclatura;
			String zonaTienda;
			String telefonoCelular;
			String email;
			String politicaDatos;
			while(rs.next()){
				idcliente = rs.getInt("idcliente");
				nombreTienda = rs.getString("nombreTienda");
				nombreCliente = rs.getString("nombre");
				apellido = rs.getString("apellido");
				nombreCompania = rs.getString("nombrecompania");
				direccion = rs.getString("direccion");
				zona = rs.getString("zona");
				observacion = rs.getString("observacion");
				telefono = rs.getString("telefono");
				municipio = rs.getString("nombremunicipio");
				latitud = rs.getFloat("latitud");
				longitud = rs.getFloat("longitud");
				idTienda = rs.getInt("idtienda");
				distanciaTienda = rs.getDouble("distancia_tienda");
				memcode = rs.getInt("memcode");
				idnomenclatura = rs.getInt("idnomenclatura");
				numNomenclatura1 = rs.getString("num_nomencla1");
				numNomenclatura2 = rs.getString("num_nomencla2");
				num3 = rs.getString("num3");
				nomenclatura = rs.getString("nomenclatura");
				zonaTienda = rs.getString("zona_tienda");
				telefonoCelular = rs.getString("telefono_celular");
				email = rs.getString("email");
				politicaDatos = rs.getString("politica_datos");
				cliente = new Cliente( idcliente, telefono, nombreCliente,apellido, nombreCompania, direccion,municipio,latitud, longitud, distanciaTienda, zona, observacion, nombreTienda, idTienda, memcode,idnomenclatura, numNomenclatura1, numNomenclatura2, num3, nomenclatura);
				cliente.setZonaTienda(zonaTienda);
				cliente.setTelefonoCelular(telefonoCelular);
				cliente.setEmail(email);
				cliente.setPoliticaDatos(politicaDatos);
				break;
			}
			rs.close();
			stm.close();
			con1.close();
		}catch (Exception e){
			logger.error(e.toString());
			try
			{
				con1.close();
			}catch(Exception e1)
			{
			}
		}
		return(cliente);
		
	}
	
	
	/**
	 * 
	 * @param tel Dado el telef�no de un cliente se encarga de retornar en un array list de objetos tipo liente
	 * la informaci�n de los registros que coincidente con dicho tel�fono.
	 * @return ArrayList de tipo cliente con la informaci�n de clientes que coinciden con el tel�fono dado.
	 */
	public static ArrayList<Cliente> obtenerClienteTodos(String tel)
	{
		Logger logger = Logger.getLogger("log_file");
		ArrayList<Cliente> clientes = new ArrayList();
		ConexionBaseDatos con = new ConexionBaseDatos();
		Connection con1 = con.obtenerConexionBDPrincipal();
		try
		{
			String consulta = "select a.idcliente, b.nombre nombreTienda, a.idtienda, a.nombre, a.apellido, a.nombrecompania, a.direccion, a.zona, a.observacion, a.telefono, c.nombre nombremunicipio, a.latitud, a.longitud, a.distancia_tienda, a.memcode, a.idnomenclatura, a.num_nomencla1, a.num_nomencla2, a.num3, d.nomenclatura, a.activo, a.telefono_celular, a.email, a.politica_datos, a.facturar_sin, a.email_facturacion, a.idtipopersona, a.identificacion from cliente a left outer join tienda b on a.idtienda = b.idtienda left outer join municipio c on a.idmunicipio = c.idmunicipio left outer join nomenclatura_direccion d on a.idnomenclatura = d.idnomenclatura where (a.telefono = ? or a.telefono_celular = ?) order by coalesce((select max(p.idpedido) from pedido p where p.idcliente = a.idcliente), 0) desc, a.idcliente desc";
			logger.info(consulta);
			PreparedStatement pst = con1.prepareStatement(consulta);
			String telTrim = tel == null ? "" : tel.trim();
			pst.setString(1, telTrim);
			pst.setString(2, telTrim);
			ResultSet rs = pst.executeQuery();
			int idcliente;
			String nombreTienda;
			String nombreCliente;
			String apellido;
			String nombreCompania;
			String direccion;
			String zona;
			String observacion;
			String telefono;
			String municipio;
			float latitud;
			float longitud;
			double distanciaTienda;
			int idTienda;
			int memcode;
			int idnomenclatura;
			String numNomenclatura1;
			String numNomenclatura2;
			String num3;
			String nomenclatura;
			int estado;
			String telefonoCelular;
			String email;
			String politicaDatos;
			while(rs.next()){
				idcliente = rs.getInt("idcliente");
				nombreTienda = rs.getString("nombreTienda");
				nombreCliente = rs.getString("nombre");
				apellido = rs.getString("apellido");
				nombreCompania = rs.getString("nombrecompania");
				direccion = rs.getString("direccion");
				zona = rs.getString("zona");
				observacion = rs.getString("observacion");
				telefono = rs.getString("telefono");
				municipio = rs.getString("nombremunicipio");
				latitud = rs.getFloat("latitud");
				longitud = rs.getFloat("longitud");
				distanciaTienda = rs.getDouble("distancia_tienda");
				idTienda = rs.getInt("idtienda");
				memcode = rs.getInt("memcode");
				idnomenclatura = rs.getInt("idnomenclatura");
				numNomenclatura1 = rs.getString("num_nomencla1");
				numNomenclatura2 = rs.getString("num_nomencla2");
				num3 = rs.getString("num3");
				nomenclatura = rs.getString("nomenclatura");
				estado = rs.getInt("activo");
				telefonoCelular = rs.getString("telefono_celular");
				email = rs.getString("email");
				politicaDatos = rs.getString("politica_datos");
				String clienteSinIden = rs.getString("facturar_sin");
				String emailFact = rs.getString("email_facturacion");
				int idTipoPersona = rs.getInt("idtipopersona");
				String identificacion = rs.getString("identificacion");
				Cliente clien = new Cliente( idcliente, telefono, nombreCliente,apellido, nombreCompania, direccion,municipio,latitud, longitud, distanciaTienda, zona, observacion, nombreTienda, idTienda, memcode,idnomenclatura, numNomenclatura1, numNomenclatura2, num3, nomenclatura);
				clien.setEstado(estado);
				clien.setTelefonoCelular(telefonoCelular);
				clien.setEmail(email);
				clien.setPoliticaDatos(politicaDatos);
				clien.setClienteSinIden(clienteSinIden != null ? clienteSinIden : "S");
				clien.setEmailFacturacion(emailFact != null ? emailFact : "");
				clien.setIdTipoPersona(idTipoPersona);
				clien.setIdentificacion(identificacion != null ? identificacion : "");
				clientes.add(clien);
			}
			rs.close();
			pst.close();
			con1.close();
		}catch (Exception e){
			logger.error(e.toString());
			try
			{
				con1.close();
			}catch(Exception e1)
			{
			}
		}
		return(clientes);
		
	}
	
	/**
	 * M�todo que se encarga de insertar en la base de datos un cliente
	 * @param clienteInsertar Se recibe como par�metro un objeto Modelo Cliente con base en el cual se inserta el cliente.
	 * @return  Se retorna un int con el valor del idcliente insertado en la base de datos.
	 */
	public static int insertarCliente(Cliente clienteInsertar) {
	    Logger logger = Logger.getLogger("log_file");
	    int idClienteInsertado = 0;

	    if (clienteInsertar.getFechaNacimiento() == null) clienteInsertar.setFechaNacimiento("");
	    if (clienteInsertar.getClienteSinIden() == null || clienteInsertar.getClienteSinIden().equals(""))
	        clienteInsertar.setClienteSinIden("S");
	    if (clienteInsertar.getEmailFacturacion() == null) clienteInsertar.setEmailFacturacion("");
	    if (clienteInsertar.getIdTipoPersona() == 0) clienteInsertar.setIdTipoPersona(2);
	    if (clienteInsertar.getIdentificacion() == null) clienteInsertar.setIdentificacion("");

	    java.sql.Date fechaNacimientoSql = null;
	    if (!clienteInsertar.getFechaNacimiento().equals("")) {
	        try {
	            Date fechaTemporal = new SimpleDateFormat("dd/MM/yyyy").parse(clienteInsertar.getFechaNacimiento());
	            fechaNacimientoSql = new java.sql.Date(fechaTemporal.getTime());
	        } catch (Exception e) {
	            logger.error("Fecha de nacimiento invalida al insertar cliente telefono="
	                    + clienteInsertar.getTelefono() + ": " + e.toString());
	        }
	    }

	    String sql = "INSERT INTO cliente (idtienda, nombre, apellido, nombrecompania, direccion, zona, "
	            + "telefono, observacion, idmunicipio, latitud, longitud, distancia_tienda, idnomenclatura, "
	            + "num_nomencla1, num_nomencla2, num3, telefono_celular, email, politica_datos, "
	            + "fecha_nacimiento, facturar_sin, email_facturacion, idtipopersona, identificacion) "
	            + "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)";

	    ConexionBaseDatos con = new ConexionBaseDatos();
	    try (Connection con1 = con.obtenerConexionBDPrincipal();
	         PreparedStatement ps = con1.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
			//Deja en la conexion de donde viene el cambio, para que el trigger del log lo registre.
			ContextoAuditoria.marcar(con1);

	        int i = 1;
	        ps.setInt(i++, clienteInsertar.getIdtienda());
	        ps.setString(i++, clienteInsertar.getNombres());
	        ps.setString(i++, clienteInsertar.getApellidos());
	        ps.setString(i++, clienteInsertar.getNombreCompania());
	        ps.setString(i++, clienteInsertar.getDireccion());
	        ps.setString(i++, clienteInsertar.getZonaDireccion());
	        ps.setString(i++, clienteInsertar.getTelefono());
	        ps.setString(i++, clienteInsertar.getObservacion());
	        ps.setInt(i++, clienteInsertar.getIdMunicipio());
	        ps.setFloat(i++, clienteInsertar.getLatitud());
	        ps.setFloat(i++, clienteInsertar.getLontitud());
	        ps.setDouble(i++, clienteInsertar.getDistanciaTienda());
	        ps.setInt(i++, clienteInsertar.getIdnomenclatura());
	        ps.setString(i++, clienteInsertar.getNumNomenclatura());
	        ps.setString(i++, clienteInsertar.getNumNomenclatura2());
	        ps.setString(i++, clienteInsertar.getNum3());
	        ps.setString(i++, clienteInsertar.getTelefonoCelular());
	        ps.setString(i++, clienteInsertar.getEmail());
	        ps.setString(i++, clienteInsertar.getPoliticaDatos());
	        if (fechaNacimientoSql != null) ps.setDate(i++, fechaNacimientoSql);
	        else ps.setNull(i++, Types.DATE);
	        ps.setString(i++, clienteInsertar.getClienteSinIden());
	        ps.setString(i++, clienteInsertar.getEmailFacturacion());
	        ps.setInt(i++, clienteInsertar.getIdTipoPersona());
	        ps.setString(i++, clienteInsertar.getIdentificacion());

	        logger.info("INSERT cliente telefono=" + clienteInsertar.getTelefono()
	                + " idtienda=" + clienteInsertar.getIdtienda());

	        ps.executeUpdate();

	        try (ResultSet rs = ps.getGeneratedKeys()) {
	            if (rs.next()) {
	                idClienteInsertado = rs.getInt(1);
	            }
	        }

	    } catch (Exception e) {
	        logger.error("Error insertando cliente telefono=" + clienteInsertar.getTelefono()
	                + " idtienda=" + clienteInsertar.getIdtienda() + ": " + e.toString());
	        e.printStackTrace();
	        idClienteInsertado = 0;
	    }

	    return idClienteInsertado;
	}
	/**
	 * M�todo que se encarga de retonar un objeto Modelo CLiente, con base en un id que env�a como par�metro.
	 * @param id Se recibe un id cliente y con base en este se busca en base de datos.
	 * @return Se retorna un objeto Modelo Cliente con la informaci�n del cliente.
	 */
	public static Cliente obtenerClienteporID(int id)
	{
		Logger logger = Logger.getLogger("log_file");
		Cliente clienteConsultado = new Cliente(); 
		ConexionBaseDatos con = new ConexionBaseDatos();
		Connection con1 = con.obtenerConexionBDPrincipal();
		try
		{
			Statement stm = con1.createStatement();
			String consulta = "select a.idcliente, b.nombre nombreTienda, a.idtienda, a.nombre, a.apellido, a.nombrecompania, a.direccion, a.zona, a.observacion, a.telefono, c.nombre nombremunicipio, c.idmunicipio, a.latitud, a.longitud, a.memcode, a.idnomenclatura, a.num_nomencla1, a.num_nomencla2, a.num3, d.nomenclatura, a.distancia_tienda, a.telefono_celular, a.email, a.politica_datos, a.observacion_virtual, a.email_facturacion, a.facturar_sin, a.idtipopersona, a.identificacion , a.direccion_proveedor from cliente a JOIN tienda b ON a.idtienda = b.idtienda JOIN municipio c ON a.idmunicipio = c.idmunicipio left join nomenclatura_direccion d on a.idnomenclatura = d.idnomenclatura  where a.idcliente = " + id +"";
			logger.info(consulta);

			ResultSet rs = stm.executeQuery(consulta);
			int idcliente;
			String nombreTienda;
			String nombreCliente;
			String apellido;
			String nombreCompania;
			String direccion;
			String zona;
			String observacion;
			String telefono;
			String municipio;
			int idMunicipio;
			float latitud;
			float longitud;
			int idTienda;
			int memcode;
			int idnomenclatura;
			String numNomenclatura1;
			String numNomenclatura2;
			String num3;
			String nomenclatura;
			double distanciaTienda;
			String telefonoCelular;
			String email; 
			String politicaDatos;
			String observacionVirtual;
			String emailFact;
			String clienteSinIden;
			int idTipoPersona;
			String identificacion;
			String direccion_proveedor;
			while(rs.next()){
				idcliente = rs.getInt("idcliente");
				nombreTienda = rs.getString("nombreTienda");
				nombreCliente = rs.getString("nombre");
				apellido = rs.getString("apellido");
				nombreCompania = rs.getString("nombrecompania");
				direccion = rs.getString("direccion");
				zona = rs.getString("zona");
				observacion = rs.getString("observacion");
				telefono = rs.getString("telefono");
				municipio = rs.getString("nombremunicipio");
				idMunicipio = rs.getInt("idmunicipio");
				latitud = rs.getFloat("latitud");
				longitud = rs.getFloat("longitud");
				idTienda = rs.getInt("idtienda");
				memcode = rs.getInt("memcode");
				idnomenclatura = rs.getInt("idnomenclatura");
				numNomenclatura1 = rs.getString("num_nomencla1");
				numNomenclatura2 = rs.getString("num_nomencla2");
				num3 = rs.getString("num3");
				nomenclatura = rs.getString("nomenclatura");
				distanciaTienda = rs.getDouble("distancia_tienda");
				email = rs.getString("email");
				telefonoCelular = rs.getString("telefono_celular");
				politicaDatos = rs.getString("politica_datos");
				observacionVirtual = rs.getString("observacion_virtual");
				emailFact = rs.getString("email_facturacion");
				clienteSinIden = rs.getString("facturar_sin");
				idTipoPersona = rs.getInt("idtipopersona");
				identificacion = rs.getString("identificacion");
				direccion_proveedor= rs.getString("direccion_proveedor");
				clienteConsultado = new Cliente( idcliente, telefono, nombreCliente, apellido, nombreCompania, direccion,municipio, latitud, longitud, distanciaTienda, zona, observacion, nombreTienda, idTienda,memcode,idnomenclatura, numNomenclatura1, numNomenclatura2, num3, nomenclatura);
				clienteConsultado.setIdMunicipio(idMunicipio);
				clienteConsultado.setEmail(email);
				clienteConsultado.setTelefonoCelular(telefonoCelular);
				clienteConsultado.setPoliticaDatos(politicaDatos);
				clienteConsultado.setObservacionVirtual(observacionVirtual);
				clienteConsultado.setEmailFacturacion(emailFact);
				clienteConsultado.setClienteSinIden(clienteSinIden);
				clienteConsultado.setIdTipoPersona(idTipoPersona);
				clienteConsultado.setIdentificacion(identificacion);
				clienteConsultado.setDireccionProveedor(direccion_proveedor);
			}
			rs.close();
			stm.close();
			con1.close();
		}catch (Exception e){
			logger.error(e.toString());
			try
			{
				con1.close();
			}catch(Exception e1)
			{
			}
		}
		return(clienteConsultado);
		
	}
	
	/**
	 * M�todo que busca actualizar la informaci�n de un cliente con base en un objeto Modelo Cliente enviado como par�metro.
	 * @param clienteAct Se env�a como par�metro un tipo de Modelo Cliente con base en el cual se hace la actualizaci�n.
	 * @return Se retorna un valor entero con el valor del id cliente actualizado en el sistema.
	 */
	public static int actualizarCliente(Cliente clienteAct) {
	    Logger logger = Logger.getLogger("log_file");
	    int idClienteActualizado = 0;

	    if (clienteAct.getIdcliente() <= 0) {
	        logger.info("No se pudo hacer actualizacion dado que el idCliente venia en ceros o vacio");
	        return 0;
	    }

	    // Mismas normalizaciones que ya tenian
	    if (clienteAct.getFechaNacimiento() == null) clienteAct.setFechaNacimiento("");
	    if (clienteAct.getClienteSinIden() == null || clienteAct.getClienteSinIden().equals(""))
	        clienteAct.setClienteSinIden("S");
	    if (clienteAct.getEmailFacturacion() == null) clienteAct.setEmailFacturacion("");
	    if (clienteAct.getIdTipoPersona() == 0) clienteAct.setIdTipoPersona(2);
	    if (clienteAct.getIdentificacion() == null) clienteAct.setIdentificacion("");

	    java.sql.Date fechaNacimientoSql = null;
	    if (!clienteAct.getFechaNacimiento().equals("")) {
	        try {
	            Date fechaTemporal = new SimpleDateFormat("dd/MM/yyyy").parse(clienteAct.getFechaNacimiento());
	            fechaNacimientoSql = new java.sql.Date(fechaTemporal.getTime());
	        } catch (Exception e) {
	            // Ya NO abortamos todo el update por una fecha mal formada: seguimos sin fecha
	            logger.error("Fecha de nacimiento invalida para idcliente " + clienteAct.getIdcliente()
	                    + ": " + e.toString());
	        }
	    }

	    String observacionVirtual = null;
	    if (clienteAct.getObservacionVirtual() != null && clienteAct.getObservacionVirtual().length() > 0) {
	        observacionVirtual = clienteAct.getObservacionVirtual();
	        if (observacionVirtual.length() > 3000) {
	            observacionVirtual = observacionVirtual.substring(0, 3000);
	        }
	    }

	    String sql = "UPDATE cliente SET telefono = ?, nombre = ?, direccion = ?, idmunicipio = ?, "
	            + "latitud = ?, longitud = ?, distancia_tienda = ?, zona = ?, observacion = ?, "
	            + "apellido = ?, nombrecompania = ?, idnomenclatura = ?, num_nomencla1 = ?, "
	            + "num_nomencla2 = ?, num3 = ?, telefono_celular = ?, email = ?, politica_datos = ?, "
	            + "observacion_virtual = ?, fecha_nacimiento = ?, facturar_sin = ?, email_facturacion = ?, "
	            + "idtipopersona = ?, identificacion = ?, idtienda = ? "
	            + "WHERE idcliente = ?";

	    ConexionBaseDatos con = new ConexionBaseDatos();
	    try (Connection con1 = con.obtenerConexionBDPrincipal();
	         PreparedStatement ps = con1.prepareStatement(sql)) {
			//Deja en la conexion de donde viene el cambio, para que el trigger del log lo registre.
			ContextoAuditoria.marcar(con1);

	        int i = 1;
	        ps.setString(i++, clienteAct.getTelefono());
	        ps.setString(i++, clienteAct.getNombres());
	        ps.setString(i++, clienteAct.getDireccion());
	        ps.setInt(i++, clienteAct.getIdMunicipio());
	        ps.setFloat(i++, clienteAct.getLatitud());
	        ps.setFloat(i++, clienteAct.getLontitud());
	        ps.setDouble(i++, clienteAct.getDistanciaTienda());
	        ps.setString(i++, clienteAct.getZonaDireccion());
	        ps.setString(i++, clienteAct.getObservacion());
	        ps.setString(i++, clienteAct.getApellidos());
	        ps.setString(i++, clienteAct.getNombreCompania());
	        ps.setInt(i++, clienteAct.getIdnomenclatura());
	        ps.setString(i++, clienteAct.getNumNomenclatura());
	        ps.setString(i++, clienteAct.getNumNomenclatura2());
	        ps.setString(i++, clienteAct.getNum3());
	        ps.setString(i++, clienteAct.getTelefonoCelular());
	        ps.setString(i++, clienteAct.getEmail());
	        ps.setString(i++, clienteAct.getPoliticaDatos());
	        ps.setString(i++, observacionVirtual);
	        if (fechaNacimientoSql != null) ps.setDate(i++, fechaNacimientoSql);
	        else ps.setNull(i++, Types.DATE);
	        ps.setString(i++, clienteAct.getClienteSinIden());
	        ps.setString(i++, clienteAct.getEmailFacturacion());
	        ps.setInt(i++, clienteAct.getIdTipoPersona());
	        ps.setString(i++, clienteAct.getIdentificacion());
	        ps.setInt(i++, clienteAct.getIdtienda());
	        ps.setInt(i++, clienteAct.getIdcliente());

	        logger.info("UPDATE cliente idcliente=" + clienteAct.getIdcliente()
	                + " telefono=" + clienteAct.getTelefono());

	        int filasAfectadas = ps.executeUpdate();

	        if (filasAfectadas == 0) {
	            // Aqui SI podemos distinguir el caso real: el idcliente ya no existe.
	            logger.error("UPDATE no afecto ninguna fila. idcliente=" + clienteAct.getIdcliente()
	                    + " probablemente ya no existe en la tabla cliente.");
	            idClienteActualizado = 0;
	        } else {
	            idClienteActualizado = clienteAct.getIdcliente();
	        }

	    } catch (Exception e) {
	        logger.error("Error actualizando cliente idcliente=" + clienteAct.getIdcliente()
	                + " telefono=" + clienteAct.getTelefono() + ": " + e.toString());
	        e.printStackTrace();
	        idClienteActualizado = 0;
	    }

	    logger.info("id cliente actualizado " + idClienteActualizado);
	    return idClienteActualizado;
	}
	
	/**
	 * El campo memcode corresponde al consecutivo cliente que tiene en la base de datos de la tienda, como la inserci�n
	 * es asincrona, se requiere que luego de insertado el cliente en nuestro sistema y luego de insertado el pedido en la tienda
	 * donde el cliente nuevo tiene un memcode, venimos y actualizamos el memcode en nuestro sistema.
	 * @param idCliente Se recibe como par�metro el idcliente al cual se le va a actualizar el memcode.
	 * @param memcode Valor de memcode a actualizar.
	 * @return Se retorna un entero con el idcliente actualizado.
	 */
	public static int actualizarClienteMemcode(int idCliente, int memcode)
	{
		Logger logger = Logger.getLogger("log_file");
		int idClienteActualizado = 0;
		ConexionBaseDatos con = new ConexionBaseDatos();
		Connection con1 = con.obtenerConexionBDPrincipal();
		//Deja en la conexion de donde viene el cambio, para el trigger del log.
		ContextoAuditoria.marcar(con1);
		try
		{
			//Para actualizar el cliente el idcliente debe ser diferente de vac�o.
			Statement stm = con1.createStatement();
			String update = "update cliente set memcode = " + memcode + "  where idcliente = " + idCliente; 
			logger.info(update);
			stm.executeUpdate(update);
			idClienteActualizado = idCliente;
			
			stm.close();
			con1.close();
		}
		catch (Exception e){
			logger.error(e.toString());
			try
			{
				con1.close();
			}catch(Exception e1)
			{
			}
			return(0);
		}
		logger.info("id cliente actualizado" + idClienteActualizado);
		return(idClienteActualizado);
	}
	
	/**
	 * Método que se encarga de enviar un email incorrecto en caso de que sea fallido un envio de correo
	 * @param idCliente
	 * @return
	 */
	public static int marcarCorreoIncorrecto(int idCliente)
	{
		Logger logger = Logger.getLogger("log_file");
		int idClienteActualizado = 0;
		ConexionBaseDatos con = new ConexionBaseDatos();
		Connection con1 = con.obtenerConexionBDPrincipal();
		//Deja en la conexion de donde viene el cambio, para el trigger del log.
		ContextoAuditoria.marcar(con1);
		try
		{
			//Para actualizar el cliente el idcliente debe ser diferente de vac�o.
			Statement stm = con1.createStatement();
			String update = "update cliente set email_correcto = 'N'  where idcliente = " + idCliente; 
			logger.info(update);
			stm.executeUpdate(update);
			idClienteActualizado = idCliente;
			
			stm.close();
			con1.close();
		}
		catch (Exception e){
			logger.error(e.toString());
			try
			{
				con1.close();
			}catch(Exception e1)
			{
			}
			return(0);
		}
		logger.info("id cliente actualizado" + idClienteActualizado);
		return(idClienteActualizado);
	}
	
	public static ArrayList<Cliente> ObtenerClientesTienda(int idtienda)
	{
		Logger logger = Logger.getLogger("log_file");
		ArrayList<Cliente> clientes = new ArrayList();
		ConexionBaseDatos con = new ConexionBaseDatos();
		Connection con1 = con.obtenerConexionBDPrincipal();
		try
		{
			Statement stm = con1.createStatement();
			String consulta = "select a.idcliente, b.nombre nombreTienda, a.idtienda, a.nombre, a.apellido, a.nombrecompania, a.direccion, a.zona, a.observacion, a.telefono, c.nombre nombremunicipio, a.latitud, a.longitud, a.distancia_tienda,  a.memcode, a.idnomenclatura, a.num_nomencla1, a.num_nomencla2, a.num3, d.nomenclatura from cliente a,tienda b, municipio c, nomenclatura_direccion d where a.idnomenclatura = d.idnomenclatura and a.idtienda = b.idtienda and a.idmunicipio = c.idmunicipio and a.idtienda = " + idtienda +" and a.idcliente not in (select b.idcliente from geolocaliza_masivo_tienda b )" ;
			logger.info(consulta);
			ResultSet rs = stm.executeQuery(consulta);
			int idcliente;
			String nombreTienda;
			String nombreCliente;
			String apellido;
			String nombreCompania;
			String direccion;
			String zona;
			String observacion;
			String telefono;
			String municipio;
			float latitud;
			float longitud;
			double distanciaTienda;
			int idTienda;
			int memcode;
			int idnomenclatura;
			String numNomenclatura1;
			String numNomenclatura2;
			String num3;
			String nomenclatura;
			while(rs.next()){
				idcliente = rs.getInt("idcliente");
				nombreTienda = rs.getString("nombreTienda");
				nombreCliente = rs.getString("nombre");
				apellido = rs.getString("apellido");
				nombreCompania = rs.getString("nombrecompania");
				direccion = rs.getString("direccion");
				zona = rs.getString("zona");
				observacion = rs.getString("observacion");
				telefono = rs.getString("telefono");
				municipio = rs.getString("nombremunicipio");
				latitud = rs.getFloat("latitud");
				longitud = rs.getFloat("longitud");
				distanciaTienda = rs.getDouble("distancia_tienda");
				idTienda = rs.getInt("idtienda");
				memcode = rs.getInt("memcode");
				idnomenclatura = rs.getInt("idnomenclatura");
				numNomenclatura1 = rs.getString("num_nomencla1");
				numNomenclatura2 = rs.getString("num_nomencla2");
				num3 = rs.getString("num3");
				nomenclatura = rs.getString("nomenclatura");
				Cliente clien = new Cliente( idcliente, telefono, nombreCliente,apellido, nombreCompania, direccion,municipio,latitud, longitud, distanciaTienda, zona, observacion, nombreTienda, idTienda, memcode, idnomenclatura, numNomenclatura1, numNomenclatura2, num3, nomenclatura);
				clientes.add(clien);
			}
			rs.close();
			stm.close();
			con1.close();
		}catch (Exception e){
			logger.error(e.toString());
			try
			{
				con1.close();
			}catch(Exception e1)
			{
			}
		}
		return(clientes);
		
	}
	
	public static boolean InsertarClienteGeolocalizado(int idcliente,  String direccion, String municipio, int idtiendaanterior, int idtiendaactual)
	{
		Logger logger = Logger.getLogger("log_file");
		ConexionBaseDatos con = new ConexionBaseDatos();
		Connection con1 = con.obtenerConexionBDPrincipal();
		//Deja en la conexion de donde viene el cambio, para el trigger del log.
		ContextoAuditoria.marcar(con1);
		try
		{
			//Con parametros (?) el 2026-12-08: direccion y municipio llegan de la peticion.
			String insert = "insert into geolocaliza_masivo_tienda (idcliente,direccionbuscada,municipio,idtiendaanterior,idtiendaactual) values (?, ?, ?, ?, ?)"; 
			logger.info(insert + " | cliente=" + idcliente + " anterior=" + idtiendaanterior + " actual=" + idtiendaactual);
			java.sql.PreparedStatement stm = con1.prepareStatement(insert, Statement.RETURN_GENERATED_KEYS);
			stm.setInt(1, idcliente);
			stm.setString(2, String.valueOf(direccion));
			stm.setString(3, String.valueOf(municipio));
			stm.setInt(4, idtiendaanterior);
			stm.setInt(5, idtiendaactual);
			stm.executeUpdate();
			ResultSet rs = stm.getGeneratedKeys();
			stm.close();
			rs.close();
			con1.close();
			return(true);
		}
		catch (Exception e){
			logger.error(e.toString());
			try
			{
				con1.close();
				return(false);
			}catch(Exception e1)
			{
				return(false);
			}
			
		}
		
	}
	
	
	/**
	 * M�todo en la capa DAO que se encarga de inactivar un cliente en caso de as� se requiera
	 * @param idCliente se recibe como par�metro el id del cliente, el cual es el identificador �nico.
	 * @return Se retorna un valor boolean que indica si el proceso fue o no exitoso.
	 */
	public static boolean inactivarCliente(int idCliente)
	{
		Logger logger = Logger.getLogger("log_file");
		ConexionBaseDatos con = new ConexionBaseDatos();
		Connection con1 = con.obtenerConexionBDPrincipal();
		//Deja en la conexion de donde viene el cambio, para el trigger del log.
		ContextoAuditoria.marcar(con1);
		try
		{
			//Para actualizar el cliente el idcliente debe ser diferente de vac�o.
			Statement stm = con1.createStatement();
			String update = "update cliente set activo = 0  where idcliente = " + idCliente; 
			logger.info(update);
			stm.executeUpdate(update);
			stm.close();
			con1.close();
		}
		catch (Exception e){
			logger.error(e.toString());
			try
			{
				con1.close();
			}catch(Exception e1)
			{
			}
			return(false);
		}
		return(true);
	}
	
	/**
	 * M�todo en la capa DAO que se encarga de activar un cliente en caso de as� se requiera
	 * @param idCliente se recibe como par�metro el id del cliente, el cual es el identificador �nico.
	 * @return Se retorna un valor boolean que indica si el proceso fue o no exitoso.
	 */
	public static boolean activarCliente(int idCliente)
	{
		Logger logger = Logger.getLogger("log_file");
		ConexionBaseDatos con = new ConexionBaseDatos();
		Connection con1 = con.obtenerConexionBDPrincipal();
		//Deja en la conexion de donde viene el cambio, para el trigger del log.
		ContextoAuditoria.marcar(con1);
		try
		{
			//Para actualizar el cliente el idcliente debe ser diferente de vac�o.
			Statement stm = con1.createStatement();
			String update = "update cliente set activo = 1  where idcliente = " + idCliente; 
			logger.info(update);
			stm.executeUpdate(update);
			stm.close();
			con1.close();
		}
		catch (Exception e){
			logger.error(e.toString());
			try
			{
				con1.close();
			}catch(Exception e1)
			{
			}
			return(false);
		}
		return(true);
	}
	
	/**
	 * M�todo que se encarga de retornar un cliente con base en el tel�fono y el idtienda, en teor�a esta es una combinaci�n que 
	 * deber�a ser �nica.
	 * @param tel
	 * @param idTienda
	 * @return Se retornar�a un objeto de tipo Cliente con la informaci�n.
	 */
	public static Cliente obtenerCliente(String tel, int idTienda)
	{
		Logger logger = Logger.getLogger("log_file");
		Cliente clien = new Cliente();
		ConexionBaseDatos con = new ConexionBaseDatos();
		Connection con1 = con.obtenerConexionBDPrincipal();
		try
		{
			//Con parametros (?): el telefono llega de la tienda virtual (lo escribe el cliente) y de pantallas.
			String consulta = "select a.idcliente, a.idmunicipio, b.nombre nombreTienda, a.idtienda, a.nombre, a.apellido, a.nombrecompania, a.direccion, a.zona, a.observacion, a.telefono, c.nombre nombremunicipio, a.latitud, a.longitud, a.distancia_tienda, a.memcode, a.idnomenclatura, a.num_nomencla1, a.num_nomencla2, a.num3, d.nomenclatura, a.activo, a.zona_tienda, a.telefono_celular, a.email, a.politica_datos from cliente a left outer join tienda b on a.idtienda = b.idtienda left outer join municipio c on a.idmunicipio = c.idmunicipio left outer join nomenclatura_direccion d on a.idnomenclatura = d.idnomenclatura where a.telefono = ? and a.idtienda = ? and activo = 1";
			PreparedStatement stm = con1.prepareStatement(consulta);
			stm.setString(1, tel);
			stm.setInt(2, idTienda);
			logger.info("ClienteDAO consulta por telefono");
			ResultSet rs = stm.executeQuery();
			int idcliente;
			int idMunicipio;
			String nombreTienda;
			String nombreCliente;
			String apellido;
			String nombreCompania;
			String direccion;
			String zona;
			String observacion;
			String telefono;
			String municipio;
			float latitud;
			float longitud;
			double distanciaTienda;
			int memcode;
			int idnomenclatura;
			String numNomenclatura1;
			String numNomenclatura2;
			String num3;
			String nomenclatura;
			String zonaTienda;
			String telefonoCelular;
			String email;
			String politicaDatos;
			while(rs.next()){
				idcliente = rs.getInt("idcliente");
				idMunicipio = rs.getInt("idmunicipio");
				nombreTienda = rs.getString("nombreTienda");
				nombreCliente = rs.getString("nombre");
				apellido = rs.getString("apellido");
				nombreCompania = rs.getString("nombrecompania");
				direccion = rs.getString("direccion");
				zona = rs.getString("zona");
				observacion = rs.getString("observacion");
				telefono = rs.getString("telefono");
				municipio = rs.getString("nombremunicipio");
				latitud = rs.getFloat("latitud");
				longitud = rs.getFloat("longitud");
				idTienda = rs.getInt("idtienda");
				distanciaTienda = rs.getDouble("distancia_tienda");
				memcode = rs.getInt("memcode");
				idnomenclatura = rs.getInt("idnomenclatura");
				numNomenclatura1 = rs.getString("num_nomencla1");
				if(numNomenclatura1 == null)
				{
					numNomenclatura1 = "";
				}
				numNomenclatura2 = rs.getString("num_nomencla2");
				if(numNomenclatura2 == null)
				{
					numNomenclatura2 = "";
				}
				num3 = rs.getString("num3");
				if(num3 == null)
				{
					num3 = "";
				}
				nomenclatura = rs.getString("nomenclatura");
				zonaTienda = rs.getString("zona_tienda");
				telefonoCelular = rs.getString("telefono_celular");
				email = rs.getString("email");
				politicaDatos = rs.getString("politica_datos");
				clien = new Cliente( idcliente, telefono, nombreCliente,apellido, nombreCompania, direccion,municipio,latitud, longitud, distanciaTienda, zona, observacion, nombreTienda, idTienda, memcode,idnomenclatura, numNomenclatura1, numNomenclatura2, num3, nomenclatura);
				clien.setIdMunicipio(idMunicipio);
				clien.setZonaTienda(zonaTienda);
				clien.setTelefonoCelular(telefonoCelular);
				clien.setEmail(email);
				clien.setPoliticaDatos(politicaDatos);
			}
			rs.close();
			stm.close();
			con1.close();
		}catch (Exception e){
			logger.error(e.toString());
			try
			{
				con1.close();
			}catch(Exception e1)
			{
			}
		}
		return(clien);
		
	}
	
	
	public static Cliente obtenerClienteTiendaVirtual(String tel, int idTienda)
	{
		Logger logger = Logger.getLogger("log_file");
		Cliente clien = new Cliente();
		ConexionBaseDatos con = new ConexionBaseDatos();
		Connection con1 = con.obtenerConexionBDPrincipal();
		try
		{
			//Con parametros (?): el telefono llega de la tienda virtual (lo escribe el cliente) y de pantallas.
			String consulta = "select a.idcliente, a.idmunicipio, b.nombre nombreTienda, a.idtienda, a.nombre, a.apellido, a.nombrecompania, a.direccion, a.zona, a.observacion, a.telefono, c.nombre nombremunicipio, a.latitud, a.longitud, a.distancia_tienda, a.memcode, a.idnomenclatura, a.num_nomencla1, a.num_nomencla2, a.num3, d.nomenclatura, a.activo, a.zona_tienda, a.telefono_celular, a.email, a.politica_datos from cliente a left outer join tienda b on a.idtienda = b.idtienda left outer join municipio c on a.idmunicipio = c.idmunicipio left outer join nomenclatura_direccion d on a.idnomenclatura = d.idnomenclatura where a.telefono = ? and a.idtienda = ? and activo = 1 and a.idcliente not in(select g.idcliente from pedido g where g.fechapedido = CURDATE())";
			PreparedStatement stm = con1.prepareStatement(consulta);
			stm.setString(1, tel);
			stm.setInt(2, idTienda);
			logger.info("ClienteDAO consulta por telefono");
			ResultSet rs = stm.executeQuery();
			int idcliente;
			int idMunicipio;
			String nombreTienda;
			String nombreCliente;
			String apellido;
			String nombreCompania;
			String direccion;
			String zona;
			String observacion;
			String telefono;
			String municipio;
			float latitud;
			float longitud;
			double distanciaTienda;
			int memcode;
			int idnomenclatura;
			String numNomenclatura1;
			String numNomenclatura2;
			String num3;
			String nomenclatura;
			String zonaTienda;
			String telefonoCelular;
			String email;
			String politicaDatos;
			while(rs.next()){
				idcliente = rs.getInt("idcliente");
				idMunicipio = rs.getInt("idmunicipio");
				nombreTienda = rs.getString("nombreTienda");
				nombreCliente = rs.getString("nombre");
				apellido = rs.getString("apellido");
				nombreCompania = rs.getString("nombrecompania");
				direccion = rs.getString("direccion");
				zona = rs.getString("zona");
				observacion = rs.getString("observacion");
				telefono = rs.getString("telefono");
				municipio = rs.getString("nombremunicipio");
				latitud = rs.getFloat("latitud");
				longitud = rs.getFloat("longitud");
				idTienda = rs.getInt("idtienda");
				distanciaTienda = rs.getDouble("distancia_tienda");
				memcode = rs.getInt("memcode");
				idnomenclatura = rs.getInt("idnomenclatura");
				numNomenclatura1 = rs.getString("num_nomencla1");
				if(numNomenclatura1 == null)
				{
					numNomenclatura1 = "";
				}
				numNomenclatura2 = rs.getString("num_nomencla2");
				if(numNomenclatura2 == null)
				{
					numNomenclatura2 = "";
				}
				num3 = rs.getString("num3");
				if(num3 == null)
				{
					num3 = "";
				}
				nomenclatura = rs.getString("nomenclatura");
				zonaTienda = rs.getString("zona_tienda");
				telefonoCelular = rs.getString("telefono_celular");
				email = rs.getString("email");
				politicaDatos = rs.getString("politica_datos");
				clien = new Cliente( idcliente, telefono, nombreCliente,apellido, nombreCompania, direccion,municipio,latitud, longitud, distanciaTienda, zona, observacion, nombreTienda, idTienda, memcode,idnomenclatura, numNomenclatura1, numNomenclatura2, num3, nomenclatura);
				clien.setIdMunicipio(idMunicipio);
				clien.setZonaTienda(zonaTienda);
				clien.setTelefonoCelular(telefonoCelular);
				clien.setEmail(email);
				clien.setPoliticaDatos(politicaDatos);
			}
			rs.close();
			stm.close();
			con1.close();
		}catch (Exception e){
			logger.error(e.toString());
			try
			{
				con1.close();
			}catch(Exception e1)
			{
			}
		}
		return(clien);
		
	}
	
	
	public static Cliente obtenerClienteCelular(String telefonoCelular, int idTienda)
	{
		Logger logger = Logger.getLogger("log_file");
		Cliente clien = new Cliente();
		ConexionBaseDatos con = new ConexionBaseDatos();
		Connection con1 = con.obtenerConexionBDPrincipal();
		try
		{
			//Con parametros (?): el telefono llega de la tienda virtual (lo escribe el cliente) y de pantallas.
			String consulta = "select a.idcliente , a.idmunicipio,  b.nombre nombreTienda, a.idtienda, a.nombre, a.apellido, a.nombrecompania, a.direccion, a.zona, a.observacion, a.telefono, c.nombre nombremunicipio, a.latitud, a.longitud, a.distancia_tienda, a.memcode, a.idnomenclatura, a.num_nomencla1, a.num_nomencla2, a.num3, d.nomenclatura, a.activo, a.zona_tienda, a.telefono_celular, a.email, a.politica_datos from cliente a left outer join tienda b on a.idtienda = b.idtienda left outer join municipio c on a.idmunicipio = c.idmunicipio left outer join nomenclatura_direccion d on a.idnomenclatura = d.idnomenclatura where a.telefono_celular = ? and a.idtienda = ? and activo = 1";
			PreparedStatement stm = con1.prepareStatement(consulta);
			stm.setString(1, telefonoCelular);
			stm.setInt(2, idTienda);
			logger.info("ClienteDAO consulta por telefono");
			ResultSet rs = stm.executeQuery();
			int idcliente;
			int idMunicipio;
			String nombreTienda;
			String nombreCliente;
			String apellido;
			String nombreCompania;
			String direccion;
			String zona;
			String observacion;
			String telefono;
			String municipio;
			float latitud;
			float longitud;
			double distanciaTienda;
			int memcode;
			int idnomenclatura;
			String numNomenclatura1;
			String numNomenclatura2;
			String num3;
			String nomenclatura;
			String zonaTienda;
			String email;
			String politicaDatos;
			while(rs.next()){
				idcliente = rs.getInt("idcliente");
				idMunicipio = rs.getInt("idmunicipio");
				nombreTienda = rs.getString("nombreTienda");
				nombreCliente = rs.getString("nombre");
				apellido = rs.getString("apellido");
				nombreCompania = rs.getString("nombrecompania");
				direccion = rs.getString("direccion");
				zona = rs.getString("zona");
				observacion = rs.getString("observacion");
				telefono = rs.getString("telefono");
				municipio = rs.getString("nombremunicipio");
				latitud = rs.getFloat("latitud");
				longitud = rs.getFloat("longitud");
				idTienda = rs.getInt("idtienda");
				distanciaTienda = rs.getDouble("distancia_tienda");
				memcode = rs.getInt("memcode");
				idnomenclatura = rs.getInt("idnomenclatura");
				numNomenclatura1 = rs.getString("num_nomencla1");
				numNomenclatura2 = rs.getString("num_nomencla2");
				num3 = rs.getString("num3");
				nomenclatura = rs.getString("nomenclatura");
				zonaTienda = rs.getString("zona_tienda");
				email = rs.getString("email");
				politicaDatos = rs.getString("politica_datos");
				clien = new Cliente( idcliente, telefono, nombreCliente,apellido, nombreCompania, direccion,municipio,latitud, longitud, distanciaTienda, zona, observacion, nombreTienda, idTienda, memcode,idnomenclatura, numNomenclatura1, numNomenclatura2, num3, nomenclatura);
				clien.setIdMunicipio(idMunicipio);
				clien.setZonaTienda(zonaTienda);
				clien.setTelefonoCelular(telefonoCelular);
				clien.setEmail(email);
				clien.setPoliticaDatos(politicaDatos);
			}
			rs.close();
			stm.close();
			con1.close();
		}catch (Exception e){
			logger.error(e.toString());
			try
			{
				con1.close();
			}catch(Exception e1)
			{
			}
		}
		return(clien);
		
	}
	
	
	public static Cliente obtenerClienteCelularTiendaVirtual(String telefonoCelular, int idTienda)
	{
		Logger logger = Logger.getLogger("log_file");
		Cliente clien = new Cliente();
		ConexionBaseDatos con = new ConexionBaseDatos();
		Connection con1 = con.obtenerConexionBDPrincipal();
		try
		{
			//Con parametros (?): el telefono llega de la tienda virtual (lo escribe el cliente) y de pantallas.
			String consulta = "select a.idcliente , a.idmunicipio,  b.nombre nombreTienda, a.idtienda, a.nombre, a.apellido, a.nombrecompania, a.direccion, a.zona, a.observacion, a.telefono, c.nombre nombremunicipio, a.latitud, a.longitud, a.distancia_tienda, a.memcode, a.idnomenclatura, a.num_nomencla1, a.num_nomencla2, a.num3, d.nomenclatura, a.activo, a.zona_tienda, a.telefono_celular, a.email, a.politica_datos from cliente a left outer join tienda b on a.idtienda = b.idtienda left outer join municipio c on a.idmunicipio = c.idmunicipio left outer join nomenclatura_direccion d on a.idnomenclatura = d.idnomenclatura where a.telefono_celular = ? and a.idtienda = ? and activo = 1 and a.idcliente not in(select g.idcliente from pedido g where g.fechapedido = CURDATE())";
			PreparedStatement stm = con1.prepareStatement(consulta);
			stm.setString(1, telefonoCelular);
			stm.setInt(2, idTienda);
			logger.info("ClienteDAO consulta por telefono");
			ResultSet rs = stm.executeQuery();
			int idcliente;
			int idMunicipio;
			String nombreTienda;
			String nombreCliente;
			String apellido;
			String nombreCompania;
			String direccion;
			String zona;
			String observacion;
			String telefono;
			String municipio;
			float latitud;
			float longitud;
			double distanciaTienda;
			int memcode;
			int idnomenclatura;
			String numNomenclatura1;
			String numNomenclatura2;
			String num3;
			String nomenclatura;
			String zonaTienda;
			String email;
			String politicaDatos;
			while(rs.next()){
				idcliente = rs.getInt("idcliente");
				idMunicipio = rs.getInt("idmunicipio");
				nombreTienda = rs.getString("nombreTienda");
				nombreCliente = rs.getString("nombre");
				apellido = rs.getString("apellido");
				nombreCompania = rs.getString("nombrecompania");
				direccion = rs.getString("direccion");
				zona = rs.getString("zona");
				observacion = rs.getString("observacion");
				telefono = rs.getString("telefono");
				municipio = rs.getString("nombremunicipio");
				latitud = rs.getFloat("latitud");
				longitud = rs.getFloat("longitud");
				idTienda = rs.getInt("idtienda");
				distanciaTienda = rs.getDouble("distancia_tienda");
				memcode = rs.getInt("memcode");
				idnomenclatura = rs.getInt("idnomenclatura");
				numNomenclatura1 = rs.getString("num_nomencla1");
				numNomenclatura2 = rs.getString("num_nomencla2");
				num3 = rs.getString("num3");
				nomenclatura = rs.getString("nomenclatura");
				zonaTienda = rs.getString("zona_tienda");
				email = rs.getString("email");
				politicaDatos = rs.getString("politica_datos");
				clien = new Cliente( idcliente, telefono, nombreCliente,apellido, nombreCompania, direccion,municipio,latitud, longitud, distanciaTienda, zona, observacion, nombreTienda, idTienda, memcode,idnomenclatura, numNomenclatura1, numNomenclatura2, num3, nomenclatura);
				clien.setIdMunicipio(idMunicipio);
				clien.setZonaTienda(zonaTienda);
				clien.setTelefonoCelular(telefonoCelular);
				clien.setEmail(email);
				clien.setPoliticaDatos(politicaDatos);
			}
			rs.close();
			stm.close();
			con1.close();
		}catch (Exception e){
			logger.error(e.toString());
			try
			{
				con1.close();
			}catch(Exception e1)
			{
			}
		}
		return(clien);
		
	}
	
	public static void actualizarClienteCoordenas(int idCliente, float latitud, float longitud, String direccionProveedor)
	{
	    Logger logger = Logger.getLogger("log_file");
	    ConexionBaseDatos con = new ConexionBaseDatos();
	    Connection con1 = con.obtenerConexionBDPrincipal();
	    //Deja en la conexion de donde viene el cambio, para el trigger del log.
	    ContextoAuditoria.marcar(con1);

	    try
	    {
	        Statement stm = con1.createStatement();

	        if(idCliente > 0)
	        {
	            String update = "UPDATE cliente SET latitud = " + latitud +
	                            ", longitud = " + longitud;

	            if(direccionProveedor != null && !direccionProveedor.trim().isEmpty())
	            {
	                update += ", direccion_proveedor = '" +
	                          direccionProveedor.replace("'", "''") + "'";
	            }

	            update += " WHERE idcliente = " + idCliente;

	            logger.info(update);
	            stm.executeUpdate(update);
	        }
	        else
	        {
	            logger.info("No se pudo hacer actualización dado que el idCliente venía en ceros o vacío");
	        }

	        stm.close();
	        con1.close();
	    }
	    catch (Exception e)
	    {
	        logger.error(e.toString());

	        try
	        {
	            if(con1 != null)
	            {
	                con1.close();
	            }
	        }
	        catch(Exception e1)
	        {
	            logger.error(e1.toString());
	        }
	    }
	}
	
	public static void actualizarClienteDireccionYCoordenadas(int idCliente, String direccion, float latitud, float longitud)
	{
	    Logger logger = Logger.getLogger("log_file");
	    ConexionBaseDatos con = new ConexionBaseDatos();
	    Connection con1 = con.obtenerConexionBDPrincipal();
	    ContextoAuditoria.marcar(con1);

	    try
	    {
	        if(idCliente > 0 && direccion != null && !direccion.trim().isEmpty())
	        {
	            String update = "UPDATE cliente SET direccion = '" + direccion.trim().replace("'", "''") + "'" +
	                            ", latitud = " + latitud +
	                            ", longitud = " + longitud +
	                            " WHERE idcliente = " + idCliente;

	            logger.info(update);
	            Statement stm = con1.createStatement();
	            stm.executeUpdate(update);
	            stm.close();
	        }
	        con1.close();
	    }
	    catch (Exception e)
	    {
	        logger.error("Error en actualizarClienteDireccionYCoordenadas: " + e.toString());
	        try
	        {
	            if(con1 != null) con1.close();
	        }
	        catch(Exception ignored) {}
	    }
	}
	
	public static boolean actualizarClienteDireccion(int idCliente, String direccion, int idMunicipio, float latitud, float longitud, String zona,  String observacion, int idnomenclatura, String numNomenclatura, String numNomenclatura2, String num3)
	{
		Logger logger = Logger.getLogger("log_file");
		boolean retorno = false;
		ConexionBaseDatos con = new ConexionBaseDatos();
		Connection con1 = con.obtenerConexionBDPrincipal();
		//Deja en la conexion de donde viene el cambio, para el trigger del log.
		ContextoAuditoria.marcar(con1);
		String sql = "update cliente set direccion = ?, idmunicipio = ?, latitud = ?, longitud = ?, zona = ?, observacion = ?, idnomenclatura = ?, num_nomencla1 = ?, num_nomencla2 = ?, num3 = ? where idcliente = ?";
		try (PreparedStatement pst = con1.prepareStatement(sql))
		{
			pst.setString(1, direccion != null ? direccion : "");
			pst.setInt(2, idMunicipio > 0 ? idMunicipio : 1);
			pst.setFloat(3, latitud);
			pst.setFloat(4, longitud);
			pst.setString(5, zona != null ? zona : "");
			pst.setString(6, observacion != null ? observacion : "");
			pst.setInt(7, idnomenclatura);
			pst.setString(8, numNomenclatura != null ? numNomenclatura : "");
			pst.setString(9, numNomenclatura2 != null ? numNomenclatura2 : "");
			pst.setString(10, num3 != null ? num3 : "");
			pst.setInt(11, idCliente);
			logger.info("actualizarClienteDireccion idcliente=" + idCliente + " dir=" + direccion);
			pst.executeUpdate();
			retorno = true;
		}
		catch (Exception e){
			logger.error(e.toString());
		} finally {
			try {
				if (con1 != null) con1.close();
			} catch (Exception e1) {
			}
		}
		return(retorno);
	}
	
	
	public static boolean actualizarInformacionFacturacion(int idCliente, int idTipoCliente, String identificacion, String nombreClienteFact, String correoFac)
	{
		Logger logger = Logger.getLogger("log_file");
		ConexionBaseDatos con = new ConexionBaseDatos();
		Connection con1 = con.obtenerConexionBDPrincipal();
		//Deja en la conexion de donde viene el cambio, para el trigger del log.
		ContextoAuditoria.marcar(con1);
		try
		{
			//Para actualizar el cliente el idcliente debe ser diferente de vac�o.
			Statement stm = con1.createStatement();
			String update = "update cliente set idtipopersona = " + idTipoCliente + ", identificacion = '" + identificacion + "' , nombrecompania = '" + nombreClienteFact + "' , email_facturacion = '" + correoFac + "' , facturar_sin = 'N'  where idcliente = " + idCliente; 
			logger.info(update);
			stm.executeUpdate(update);
			stm.close();
			con1.close();
		}
		catch (Exception e){
			logger.error(e.toString());
			System.out.println(e.toString());
			try
			{
				con1.close();
			}catch(Exception e1)
			{
			}
			return(false);
		}
		return(true);
	}
	

	public static Cliente obtenerClientePorCorreo(String correo) {
	    Logger logger = Logger.getLogger("log_file");
	    Cliente clien = null;
	    ConexionBaseDatos con = new ConexionBaseDatos();
	    Connection con1 = con.obtenerConexionBDPrincipal();

	    try {
	        String consulta = "SELECT " +
	                "    a.idcliente, " +
	                "    b.nombre AS nombreTienda, " +
	                "    a.idtienda, " +
	                "    a.nombre, " +
	                "    a.apellido, " +
	                "    a.telefono, " +
	                "    a.telefono_celular, " +
	                "    a.email, " +
	                "    a.politica_datos, " +
	                "    a.fecha_nacimiento " +
	                "FROM cliente a " +
	                "LEFT JOIN tienda b ON a.idtienda = b.idtienda " +
	                "WHERE a.email = ? " +
	                "AND a.activo = 1 " +
	                "ORDER BY a.idcliente DESC " +
	                "LIMIT 1;";

	        logger.info("Ejecutando consulta: " + consulta + " con correo: " + correo);

	        PreparedStatement pstmt = con1.prepareStatement(consulta);
	        pstmt.setString(1, correo);  // Asignamos el valor del correo

	        ResultSet rs = pstmt.executeQuery();

	        if (rs.next()) {
	            clien = new Cliente();
	            clien.setIdcliente(rs.getInt("idcliente"));
	            clien.setTienda(rs.getString("nombreTienda"));
	            clien.setIdtienda(rs.getInt("idtienda"));
	            clien.setNombres(rs.getString("nombre"));
	            clien.setApellidos(rs.getString("apellido"));
	            clien.setTelefono(rs.getString("telefono"));
	            clien.setTelefonoCelular(rs.getString("telefono_celular"));
	            clien.setEmail(rs.getString("email"));
	            clien.setPoliticaDatos(rs.getString("politica_datos"));
	        }

	        rs.close();
	        pstmt.close();
	        con1.close();
	    } catch (Exception e) {
	        logger.error("Error en obtenerClientePorCorreo: " + e.toString());
	        try {
	            con1.close();
	        } catch (Exception e1) {
	            logger.error("Error cerrando conexión: " + e1.toString());
	        }
	    }
	    return clien;
	}
	
	
	
	public static int insertarClienteWb(Cliente clienteInsertar) {
		
		Logger logger = Logger.getLogger("log_file");
	    int idClienteInsertado = 0;
	    ConexionBaseDatos con = new ConexionBaseDatos();
	    Connection con1 = con.obtenerConexionBDPrincipal();
	    //Deja en la conexion de donde viene el cambio, para el trigger del log.
	    ContextoAuditoria.marcar(con1);

	    String consulta = "INSERT INTO cliente (idtienda, nombre, apellido, telefono, telefono_celular, email, politica_datos, fecha_nacimiento) " +
	                      "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";

	    try (PreparedStatement pstmt = con1.prepareStatement(consulta, Statement.RETURN_GENERATED_KEYS)) {

	        java.sql.Date fechaSQL = convertirFecha(clienteInsertar.getFechaNacimiento());

	        // Asignar valores a la consulta
	        pstmt.setInt(1, clienteInsertar.getIdtienda());
	        pstmt.setString(2, clienteInsertar.getNombres());
	        pstmt.setString(3, clienteInsertar.getApellidos());
	        pstmt.setString(4, clienteInsertar.getTelefono());
	        pstmt.setString(5, clienteInsertar.getTelefonoCelular());
	        pstmt.setString(6, clienteInsertar.getEmail());
	        pstmt.setString(7, clienteInsertar.getPoliticaDatos());
	        pstmt.setDate(8, fechaSQL); // Puede ser `null` si no hay fecha

	        logger.info("Ejecutando consulta: " + pstmt.toString());	        
	        pstmt.executeUpdate();

	        // Obtener la clave generada
	        try (ResultSet rs = pstmt.getGeneratedKeys()) {
	            if (rs.next()) {
	                idClienteInsertado = rs.getInt(1);
	            }
	        }
	    } catch (Exception e) {
	        logger.error("Error en insertarClienteWb: " + e.toString());
	        return 0;
	    } finally {
	        try {
	            con1.close();
	        } catch (Exception e) {
	            logger.error("Error cerrando conexión: " + e.toString());
	        }
	    }
	    return idClienteInsertado;
	}
	
	
	public static boolean actualizarClienteWb(Cliente clienteActualizar) {

	    Logger logger = Logger.getLogger("log_file");
	    boolean actualizado = false;
	    ConexionBaseDatos con = new ConexionBaseDatos();
	    Connection con1 = con.obtenerConexionBDPrincipal();
	    //Deja en la conexion de donde viene el cambio, para el trigger del log.
	    ContextoAuditoria.marcar(con1);

	    String consulta = "UPDATE cliente SET idtienda = ?, nombre = ?, apellido = ?, telefono = ?, telefono_celular = ?, " +
	                      "email = ?, politica_datos = ?, fecha_nacimiento = ? WHERE idcliente = ?";

	    try (PreparedStatement pstmt = con1.prepareStatement(consulta)) {


	        java.sql.Date fechaSQL = convertirFecha(clienteActualizar.getFechaNacimiento());
	        // Asignar valores a la consulta
	        pstmt.setInt(1, clienteActualizar.getIdtienda());
	        pstmt.setString(2, clienteActualizar.getNombres());
	        pstmt.setString(3, clienteActualizar.getApellidos());
	        pstmt.setString(4, clienteActualizar.getTelefono());
	        pstmt.setString(5, clienteActualizar.getTelefonoCelular());
	        pstmt.setString(6, clienteActualizar.getEmail());
	        pstmt.setString(7, clienteActualizar.getPoliticaDatos());
	        pstmt.setDate(8, fechaSQL); // Puede ser `null` si no hay fecha
	        pstmt.setInt(9, clienteActualizar.getIdcliente()); // Identificador del cliente a actualizar

	        logger.info("Ejecutando consulta: " + pstmt.toString());

	        int filasActualizadas = pstmt.executeUpdate();
	        actualizado = (filasActualizadas > 0);
	        
	    } catch (Exception e) {
	        logger.error("Error en actualizarClienteWb: " + e.toString());
	        return false;
	    } finally {
	        try {
	            con1.close();
	        } catch (Exception e) {
	            logger.error("Error cerrando conexión: " + e.toString());
	        }
	    }
	    return actualizado;
	}
	
	 public static java.sql.Date convertirFecha(String fecha) {
	        if (fecha == null || fecha.trim().isEmpty()) {
	            return null;
	        }

	        // Intenta parsear usando varios formatos
	        DateTimeFormatter[] formatos = {
	            DateTimeFormatter.ofPattern("dd/MM/yyyy"),
	            DateTimeFormatter.ofPattern("yyyy/MM/dd"),
	            DateTimeFormatter.ofPattern("MM-dd-yyyy"),
	            DateTimeFormatter.ISO_LOCAL_DATE // yyyy-MM-dd
	        };

	        for (DateTimeFormatter formato : formatos) {
	            try {
	                LocalDate localDate = LocalDate.parse(fecha, formato);
	                return java.sql.Date.valueOf(localDate); // Retorna un java.sql.Date
	            } catch (Exception e) {
	                // Ignora y prueba con el siguiente formato
	            }
	        }

	        System.err.println("Formato de fecha no válido: " + fecha);
	        return null;
	    }

	 public static Cliente obtenerUltimoClientePorTelefono(String tel) {

		    Cliente cliente = null;
		    ConexionBaseDatos con = new ConexionBaseDatos();
		    Connection con1 = con.obtenerConexionBDPrincipal();

		    String consulta =
		            "SELECT a.idcliente, a.direccion, a.zona, a.latitud, a.longitud, a.observacion, a.direccion_proveedor, "
		          + "c.nombre AS nombremunicipio, d.nomenclatura, a.num_nomencla1, a.num_nomencla2, a.num3, "
		          + "b.idtienda, b.nombre AS nombreTienda "
		          + "FROM cliente a "
		          + "LEFT JOIN tienda b ON a.idtienda = b.idtienda "
		          + "LEFT JOIN municipio c ON a.idmunicipio = c.idmunicipio "
		          + "LEFT JOIN nomenclatura_direccion d ON a.idnomenclatura = d.idnomenclatura "
		          + "WHERE a.telefono = ? "
		          + "AND a.activo = 1 "
		          + "AND NOT EXISTS ( "
		          + "    SELECT 1 "
		          + "    FROM pedido p "
		          + "    JOIN pedido_anulado pa ON pa.idpedidotienda = p.numposheader "
		          + "    WHERE p.idcliente = a.idcliente "
		          + "    ORDER BY p.idpedido DESC "
		          + "    LIMIT 1 "
		          + ") "
		          + "ORDER BY a.idcliente DESC "
		          + "LIMIT 1";

		    try (PreparedStatement ps = con1.prepareStatement(consulta)) {

		        ps.setString(1, tel);
		        ResultSet rs = ps.executeQuery();

		        if (rs.next()) {

		            cliente = new Cliente();
		            cliente.setIdcliente(rs.getInt("idcliente"));
		            cliente.setDireccion(rs.getString("direccion"));
		            cliente.setZonaDireccion(rs.getString("zona"));
		            cliente.setMunicipio(rs.getString("nombremunicipio"));
		            cliente.setTienda(rs.getString("nombreTienda"));
		            cliente.setIdtienda(rs.getInt("idtienda"));
		            cliente.setLatitud(rs.getFloat("latitud"));
		            cliente.setLontitud(rs.getFloat("longitud"));
		            cliente.setObservacion(rs.getString("observacion"));
		            cliente.setDireccionProveedor(rs.getString("direccion_proveedor"));
		        }

		        rs.close();

		    } catch (Exception e) {
		        System.out.println("❌ Error al obtener cliente por teléfono: " + e.getMessage());
		        e.printStackTrace();
		    } finally {
		        try { if (con1 != null) con1.close(); } catch (Exception e) {}
		    }

		    return cliente;
		}



	 
	 
	 public static void main(String[] args) {
		    // 🔹 Prueba del método
		    Cliente cliente = obtenerUltimoClientePorTelefono("3148807773");

		    if (cliente != null) {
		        System.out.println("Cliente encontrado:");
		        System.out.println(cliente);
		    } else {
		        System.out.println("No se encontró cliente con ese teléfono.");
		    }
		}

	 
	 
	 
	
}
