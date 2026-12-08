package capaDAOCC;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import org.apache.log4j.Logger;
import capaModeloCC.LogEventoWompi;
import conexionCC.ConexionBaseDatos;

public class LogEventoWompiDAO {
	
	public static int insertarLogEventoWompi(LogEventoWompi evento)
	{
		Logger logger = Logger.getLogger("log_file");
		int idEventoIns = 0;
		ConexionBaseDatos con = new ConexionBaseDatos();
		Connection con1 = con.obtenerConexionBDPrincipal();
		try
		{
			//Con parametros (?): este servicio lo llama Wompi desde internet y antes el link, el evento, el estado y el
			//cuerpo entero iban pegados al SQL, asi que quien mandara un JSON armado a mano podia inyectar SQL.
			String insert = "insert into log_evento_wompi (id_link, evento, estado, datos) values (?, ?, ?, ?)";
			//Ya no se escribe el cuerpo en el log de Tomcat: trae correo y telefono del cliente.
			logger.info("insertarLogEventoWompi: evento=" + evento.getEvento() + " estado=" + evento.getEstado());
			PreparedStatement stm = con1.prepareStatement(insert, Statement.RETURN_GENERATED_KEYS);
			stm.setString(1, evento.getIndLink());
			stm.setString(2, evento.getEvento());
			stm.setString(3, evento.getEstado());
			stm.setString(4, evento.getDatosJSON());
			stm.executeUpdate();
			ResultSet rs = stm.getGeneratedKeys();
			if (rs.next()){
				idEventoIns =rs.getInt(1);
				logger.info("Id forma evento en bd " + idEventoIns);
	        }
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
		return(idEventoIns);
	}

	public static ArrayList<LogEventoWompi> consultarLogEventoWompi(String idLink)
	{
		Logger logger = Logger.getLogger("log_file");
		ConexionBaseDatos con = new ConexionBaseDatos();
		Connection con1 = con.obtenerConexionBDPrincipal();
		ArrayList<LogEventoWompi> eventos = new ArrayList();
		try
		{
			//Con parametro (?): idlink llega por la URL de un servicio abierto a internet.
			String select = "SELECT * FROM log_evento_wompi WHERE id_link = ?";
			PreparedStatement stm = con1.prepareStatement(select);
			stm.setString(1, idLink);
			ResultSet rs = stm.executeQuery();
			LogEventoWompi eventoTemp;
			String fechaHora;
			String evento;
			String estado;
			while(rs.next())
			{
				fechaHora = rs.getString("fecha_hora");
				evento = rs.getString("evento");
				estado = rs.getString("estado");
				eventoTemp = new LogEventoWompi(idLink,evento,estado,"");
				eventoTemp.setFechaHora(fechaHora);
				eventos.add(eventoTemp);
			}
			rs.close();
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
		}
		return(eventos);
	}
	/**
	 * Valor que se esperaba cobrar con un link de pago de Wompi, para compararlo con lo que llega
	 * pagado en el webhook. Se busca en el mismo orden en que el webhook marca el pago:
	 * 1) pedido.idlink (contact center), 2) pedido_idlink (link recreado), 3) pagos de tienda
	 * (pedido_pago_virtual_consolidado.valor_pago_virtual).
	 *
	 * Devuelve null si el link no aparece o si hay error: quien llama NO debe tratar eso como
	 * diferencia de monto (el caso "no aparece en un pedido" ya tiene su propio correo).
	 *
	 * Creado el 2026-12-08 (seguridad del webhook de Wompi).
	 */
	public static Double valorEsperadoLink(String idLink)
	{
		if (idLink == null || idLink.trim().length() == 0) {
			return null;
		}
		Logger logger = Logger.getLogger("log_file");
		String[] consultas = {
				"select total_neto from pedido where idlink = ? limit 1",
				"select p.total_neto from pedido_idlink l join pedido p on p.idpedido = l.idpedido where l.idlink = ? limit 1",
				"select valor_pago_virtual from pedido_pago_virtual_consolidado where idlink = ? limit 1" };
		ConexionBaseDatos con = new ConexionBaseDatos();
		Connection con1 = con.obtenerConexionBDPrincipal();
		Double valor = null;
		try
		{
			for (int i = 0; i < consultas.length && valor == null; i++) {
				PreparedStatement ps = con1.prepareStatement(consultas[i]);
				ps.setString(1, idLink);
				ResultSet rs = ps.executeQuery();
				if (rs.next()) {
					valor = rs.getDouble(1);
				}
				rs.close();
				ps.close();
			}
			con1.close();
		}
		catch (Exception e){
			logger.error("valorEsperadoLink: " + e.toString());
			valor = null;
			try
			{
				con1.close();
			}catch(Exception e1)
			{
			}
		}
		return(valor);
	}
}
