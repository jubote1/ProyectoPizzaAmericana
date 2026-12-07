package capaDAOCC;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;

import org.apache.log4j.Logger;

import capaModeloCC.Tienda;
import conexionCC.ConexionBaseDatos;



public class GeneralDAO {
	
	public static ArrayList obtenerCorreosParametro(String parametro)
	{
		Logger logger = Logger.getLogger("log_file");
		ConexionBaseDatos con = new ConexionBaseDatos();
		Connection con1 = con.obtenerConexionBDGeneral();
		ArrayList correos = new ArrayList();
		try
		{
			Statement stm = con1.createStatement();
			//Con parametros (?) desde el 2026-12-07.
			String consulta = "select correo from parametros_correo where valorparametro = ?";
			logger.info(consulta);
			java.sql.PreparedStatement ps = con1.prepareStatement(consulta);
			ps.setString(1, parametro);
			ResultSet rs = ps.executeQuery();
			
			while(rs.next()){
				String correo = rs.getString("correo");
				correos.add(correo);
				
			}
			rs.close();
			stm.close();
			con1.close();
		}catch (Exception e){
			logger.info(e.toString());
			System.out.println(e.toString() + e.getMessage() +  e.getStackTrace());
			try
			{
				con1.close();
			}catch(Exception e1)
			{
			}
		}
		return(correos);
		
	}

}
