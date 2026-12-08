package capaDAOCC;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;

import org.apache.log4j.Logger;

import com.mysql.cj.jdbc.result.ResultSetMetaData;

import capaModeloCC.EmpleadoVale;
import capaModeloCC.HorarioEmpleado;
import capaModeloPOS.Egreso;
import capaModeloPOS.EmpleadoEncuesta;
import conexionCC.ConexionBaseDatos;

public class EmpleadoValeDAO {
		
	public static int insertarEmpleadoVale(EmpleadoVale empleadoVale)
	{
		ConexionBaseDatos con = new ConexionBaseDatos();
		Connection con1 = con.obtenerConexionBDGeneral();
		//Con parametros (?) el 2026-12-08: la fecha y el descuadre llegan de la peticion.
		String insert  = "insert into empleado_vale (idempleado, fecha,valor,descuadre,idegreso) values(?, ?, ?, ?, ?)" ;
		java.sql.PreparedStatement stm;
		int idEmpleadoVale = 0;
		try
		{
			stm = con1.prepareStatement(insert, Statement.RETURN_GENERATED_KEYS);
			stm.setInt(1, empleadoVale.getIdEmpleado());
			stm.setString(2, String.valueOf(empleadoVale.getFecha()));
			stm.setDouble(3, empleadoVale.getValor());
			stm.setString(4, String.valueOf(empleadoVale.getDescuadre()));
			stm.setInt(5, empleadoVale.getIdEgreso());
			stm.executeUpdate();
			ResultSet rs = stm.getGeneratedKeys();
			if (rs.next()){
				idEmpleadoVale=rs.getInt(1);
	        }
			stm.close();
			rs.close();
			stm.close();
			con1.close();
		}catch(Exception e)
		{
			System.out.println(e.toString());
			try
			{
				con1.close();
				
			}catch(Exception e1)
			{
				
			}
		}
		return(idEmpleadoVale);
	}
	
	public static int validarEmpleadoValeNoDescuadre(String fechaInferior, String fechaSuperior, int idEmpleado)
	{
		ConexionBaseDatos con = new ConexionBaseDatos();
		Connection con1 = con.obtenerConexionBDGeneral();
		int cantidadVales = 0;
		//Con parametros (?) el 2026-12-08.
		String select  = "select count(*) from empleado_vale where idempleado = ? and fecha >= ? and fecha <= ? and descuadre = 'N'" ;
		java.sql.PreparedStatement stm;
		
		try
		{
			stm = con1.prepareStatement(select);
			stm.setInt(1, idEmpleado);
			stm.setString(2, String.valueOf(fechaInferior));
			stm.setString(3, String.valueOf(fechaSuperior));
			ResultSet rs = stm.executeQuery();
			while(rs.next())
			{
				cantidadVales = rs.getInt(1);
			}
			stm.close();
			rs.close();
			stm.close();
			con1.close();
		}catch(Exception e)
		{
			System.out.println(e.toString());
			try
			{
				con1.close();
				
			}catch(Exception e1)
			{
				
			}
		}
		return(cantidadVales);
	}
	
	public static boolean eliminarEmpleadoVale(int idEmpleado, String fecha, int idEgreso)
	{
		ConexionBaseDatos con = new ConexionBaseDatos();
		Connection con1 = con.obtenerConexionBDGeneral();
		//Con parametros (?) el 2026-12-08: la fecha llega de la peticion.
		String delete = "delete from empleado_vale where idempleado = ? and fecha = ? and idegreso = ?" ;
		java.sql.PreparedStatement stm;
		boolean respuesta = false;
		try
		{
			stm = con1.prepareStatement(delete);
			stm.setInt(1, idEmpleado);
			stm.setString(2, String.valueOf(fecha));
			stm.setInt(3, idEgreso);
			stm.executeUpdate();
			respuesta = true;
			stm.close();
			con1.close();
		}catch(Exception e)
		{
			System.out.println(e.toString());
			try
			{
				con1.close();
				
			}catch(Exception e1)
			{
				
			}
		}
		return(respuesta);
	}

	
}
