package capaDAOCC;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;

import org.apache.log4j.Logger;

import capaModeloCC.LogEventoWompi;
import capaModeloCC.PedidoPrecioEmpleado;
import conexionCC.ConexionBaseDatos;

public class EmpleadoRemotoValeDAO {

	public static void insertarEmpleadoRemotoVale(int idEmpleado, String fecha, String codigo)
	{
		Logger logger = Logger.getLogger("log_file");
		ConexionBaseDatos con = new ConexionBaseDatos();
		Connection con1 = con.obtenerConexionBDGeneral();
		try
		{
			//Con parametros (?) el 2026-12-08: la fecha llega de la peticion.
			String insert = "insert into empleado_remoto_vale (idempleado, fecha,codigo) values(?, ?, ?)" ;
			logger.info(insert + " | empleado=" + idEmpleado + " fecha=" + fecha);
			java.sql.PreparedStatement stm = con1.prepareStatement(insert);
			stm.setInt(1, idEmpleado);
			stm.setString(2, String.valueOf(fecha));
			stm.setString(3, String.valueOf(codigo));
			stm.executeUpdate();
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
		
	public static boolean validarExistenciaCodigo(String codigo)
	{
		Logger logger = Logger.getLogger("log_file");
		ConexionBaseDatos con = new ConexionBaseDatos();
		Connection con1 = con.obtenerConexionBDGeneral();
		boolean resultado = false;
		try
		{
			//Con parametros (?) el 2026-12-08: el codigo llega de la peticion.
			String select = "select * from empleado_remoto_vale  where codigo = ?"; 
			logger.info(select);
			java.sql.PreparedStatement stm = con1.prepareStatement(select);
			stm.setString(1, String.valueOf(codigo));
			ResultSet rs = stm.executeQuery();
			while(rs.next())
			{
				resultado = true;
			}
			stm.close();
			rs.close();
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
		return(resultado);
	}
	
}
