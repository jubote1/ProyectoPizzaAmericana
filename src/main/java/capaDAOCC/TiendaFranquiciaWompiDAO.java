package capaDAOCC;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;

import org.apache.log4j.Logger;

import capaModeloCC.TiendaFranquiciaWompi;
import conexionCC.ConexionBaseDatos;

public class TiendaFranquiciaWompiDAO {
	
	public static String obtenerTiendaFranquiciaWompiDAO(int idTienda)
	{
		Logger logger = Logger.getLogger("log_file");
		ConexionBaseDatos con = new ConexionBaseDatos();
		Connection con1 = con.obtenerConexionBDPrincipal();
		String apiLlavePrivada = "";
		try
		{
			Statement stm = con1.createStatement();
			String consulta = "select api_llave_privada from tienda_franquicia_wompi where idtienda = "+ idTienda+ "";
			logger.info(consulta);
			ResultSet rs = stm.executeQuery(consulta);
			while(rs.next()){
				apiLlavePrivada = rs.getString("api_llave_privada");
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
		return(apiLlavePrivada);
	}
	
	public static TiendaFranquiciaWompi obtenerTiendaFranquiciaWompi(int idTienda)
	{
		Logger logger = Logger.getLogger("log_file");
		ConexionBaseDatos con = new ConexionBaseDatos();
		Connection con1 = con.obtenerConexionBDPrincipal();
		String apiLlavePrivada = "";
		String apiLlavePublica = "";
		String correo = "";
		TiendaFranquiciaWompi retorno = new TiendaFranquiciaWompi(0,"", "", "");
		try
		{
			Statement stm = con1.createStatement();
			String consulta = "select * from tienda_franquicia_wompi where idtienda = "+ idTienda+ "";
			logger.info(consulta);
			ResultSet rs = stm.executeQuery(consulta);
			while(rs.next()){
				apiLlavePrivada = rs.getString("api_llave_privada");
				apiLlavePublica = rs.getString("api_llave_publica");
				correo = rs.getString("correo");
				retorno = new TiendaFranquiciaWompi(idTienda,apiLlavePublica, apiLlavePrivada, correo );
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
		return(retorno);
	}

	/**
	 * Llave (encabezado Authorization) con la que la tienda en linea de Mr. Tamal llama a
	 * /TratarPedidoMrTamalKuno para esta tienda. Columna tienda_franquicia_wompi.auth, llenada el
	 * 2026-12-08 con la que cada tienda ha mandado siempre (una sola por tienda desde 2024).
	 * Devuelve null si no hay o si falla la consulta.
	 */
	public static String obtenerLlaveTiendaEnLinea(int idTienda)
	{
		Logger logger = Logger.getLogger("log_file");
		ConexionBaseDatos con = new ConexionBaseDatos();
		Connection con1 = con.obtenerConexionBDPrincipal();
		String llave = null;
		try
		{
			java.sql.PreparedStatement ps = con1.prepareStatement("select auth from tienda_franquicia_wompi where idtienda = ?");
			ps.setInt(1, idTienda);
			ResultSet rs = ps.executeQuery();
			if (rs.next()) {
				llave = rs.getString(1);
			}
			rs.close();
			ps.close();
			con1.close();
		}catch (Exception e){
			logger.error("obtenerLlaveTiendaEnLinea: " + e.toString());
			llave = null;
			try
			{
				con1.close();
			}catch(Exception e1)
			{
			}
		}
		return(llave);
	}
}
