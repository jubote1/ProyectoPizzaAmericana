package capaDAOCC;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;

import org.apache.log4j.Logger;

import capaModeloCC.LogEventoWompi;
import conexionCC.ConexionBaseDatos;

public class UbicacionDomiciliarioDAO {

	public static void insertarUbicacionDomiciliario(String claveDomiciliario, int idTienda, float latitud, float longitud)
	{
		Logger logger = Logger.getLogger("log_file");
		ConexionBaseDatos con = new ConexionBaseDatos();
		Connection con1 = con.obtenerConexionBDPrincipal();
		try
		{
			Statement stm = con1.createStatement();
			//Con parametros (?) desde el 2026-12-07: la clave llega de la app del domiciliario, sin sesion.
			String insert = "insert into ubicacion_domiciliario (clave_dom,idtienda,latitud,longitud) values (?, ?, ?, ?)";
			java.sql.PreparedStatement ps = con1.prepareStatement(insert);
			ps.setString(1, claveDomiciliario);
			ps.setInt(2, idTienda);
			ps.setFloat(3, latitud);
			ps.setFloat(4, longitud);
			ps.executeUpdate();
			ps.close();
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
	}

}
