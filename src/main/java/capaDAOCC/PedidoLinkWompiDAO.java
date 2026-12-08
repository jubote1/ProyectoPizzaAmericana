package capaDAOCC;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;

import org.apache.log4j.Logger;

import capaModeloCC.PedidoLinkWompi;
import capaModeloCC.TiendaFranquiciaWompi;
import conexionCC.ConexionBaseDatos;

public class PedidoLinkWompiDAO {
	
	public static PedidoLinkWompi obtenerPedidoLinkWompi(String link)
	{
		Logger logger = Logger.getLogger("log_file");
		ConexionBaseDatos con = new ConexionBaseDatos();
		Connection con1 = con.obtenerConexionBDPrincipal();
		PedidoLinkWompi respuesta = new PedidoLinkWompi("", 0, "", "");
		try
		{
			Statement stm = con1.createStatement();
			//Con parametro (?): link sale del JSON del webhook de Wompi (Mr. Tamal), que llega de internet.
			String consulta = "select * from pedido_link_wompi where link = ?";
			logger.info(consulta);
			PreparedStatement ps = con1.prepareStatement(consulta);
			ps.setString(1, link);
			ResultSet rs = ps.executeQuery();
			String tienda;
			int idTienda;
			String pedido;
			while(rs.next()){
				tienda = rs.getString("tienda");
				idTienda = rs.getInt("idtienda");
				pedido = rs.getString("pedido");
				respuesta = new PedidoLinkWompi(tienda, idTienda, pedido, link);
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
		return(respuesta);
	}
	
	public static void insertarPedidoLinkWompi(PedidoLinkWompi pedidoLink)
	{
		Logger logger = Logger.getLogger("log_file");
		ConexionBaseDatos con = new ConexionBaseDatos();
		Connection con1 = con.obtenerConexionBDPrincipal();
		String apiLlavePrivada = "";
		String apiLlavePublica = "";
		String correo = "";
		try
		{
			//2026-12-08: con parametros (?). La tienda y el pedido salen del JSON que manda la tienda en linea de
			//Mr. Tamal; antes iban pegados al SQL.
			String insertar = "insert into pedido_link_wompi (tienda, idtienda, pedido, link) values (?, ?, ?, ?)";
			logger.info(insertar);
			PreparedStatement stm = con1.prepareStatement(insertar);
			stm.setString(1, String.valueOf(pedidoLink.getTienda()));
			stm.setInt(2, pedidoLink.getIdTienda());
			stm.setString(3, String.valueOf(pedidoLink.getPedido()));
			stm.setString(4, String.valueOf(pedidoLink.getLink()));
			stm.executeUpdate();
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
	}

}
