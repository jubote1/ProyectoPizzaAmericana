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
}
