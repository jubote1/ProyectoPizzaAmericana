package capaDAOCC;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;

import org.apache.log4j.Logger;

import capaModeloCC.HomologacionSalesManago;
import capaModeloCC.TiendaFranquiciaWompi;
import conexionCC.ConexionBaseDatos;

public class HomologacionSalesManagoDAO {
	
	public static HomologacionSalesManago obtenerHomologacionSalesManago(HomologacionSalesManago homol)
	{
		HomologacionSalesManago homolResp = new HomologacionSalesManago();
		Logger logger = Logger.getLogger("log_file");
		ConexionBaseDatos con = new ConexionBaseDatos();
		Connection con1 = con.obtenerConexionBDPrincipal();
		String id = "";
		String nombre = "";
		try
		{
			//Con parametros (?) el 2026-12-07: los textos ya no van pegados al SQL.
			String consulta = "SELECT * FROM homologacion_sales_manago WHERE tamano = ? AND name = ? AND especialidad = ?";
			PreparedStatement stm = con1.prepareStatement(consulta);
			stm.setString(1, homol.getTamano());
			stm.setString(2, homol.getName());
			stm.setString(3, homol.getEspecialidad());
			logger.info(consulta);
			ResultSet rs = stm.executeQuery();
			while(rs.next()){
				id = rs.getString("id");
				nombre = rs.getString("nombre");
				break;
			}
			homolResp = new HomologacionSalesManago(id,nombre,homol.getTamano(), homol.getName(), homol.getEspecialidad());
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
		return(homolResp);
	}

}
