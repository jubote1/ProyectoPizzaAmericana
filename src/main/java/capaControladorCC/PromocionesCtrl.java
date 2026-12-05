package capaControladorCC;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import java.text.SimpleDateFormat;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.Random;

import org.apache.http.HttpEntity;
import org.apache.http.HttpResponse;
import org.apache.http.client.HttpClient;
import org.apache.http.client.methods.HttpPost;
import org.apache.http.entity.ByteArrayEntity;
import org.apache.http.impl.client.HttpClientBuilder;
import org.apache.http.util.EntityUtils;
import org.apache.log4j.Logger;
import org.json.simple.JSONArray;
import org.json.simple.JSONObject;

import capaDAOCC.ClienteDAO;
import capaDAOCC.CodigoRedencionPuntosDAO;
import capaDAOCC.EmpleadoRemotoValeDAO;
import capaDAOCC.ExcepcionPrecioDAO;
import capaDAOCC.GeneralDAO;
import capaDAOCC.LogRedencionCodigoDAO;
import capaDAOCC.OfertaClienteDAO;
import capaDAOCC.OfertaDAO;
import capaDAOCC.ParametrosDAO;
import capaDAOCC.PedidoPrecioEmpleadoDAO;
import capaModeloCC.Cliente;
import capaModeloCC.Correo;
import capaModeloCC.CorreoElectronico;
import capaModeloCC.ExcepcionPrecio;
import capaModeloCC.MensajeTexto;
import capaModeloCC.Oferta;
import capaModeloCC.OfertaCliente;
import conexionCC.ConexionBaseDatos;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import utilidadesCC.ControladorEnvioCorreo;
import utilidadesCC.CorreoOferta;

public class PromocionesCtrl {
	
	//ENTIDAD OFERTAS CLIENTE
	
	public String obtenerOfertasClienteGrid(int idCliente)
	{
		ArrayList<OfertaCliente> ofertas = OfertaClienteDAO.obtenerOfertasClienteGrid(idCliente);
		JSONArray listJSON = new JSONArray();
		for (OfertaCliente ofer : ofertas) 
		{
			JSONObject cadaOfertaJSON = new JSONObject();
			cadaOfertaJSON.put("idofertacliente", ofer.getIdOfertaCliente());
			cadaOfertaJSON.put("idcliente", ofer.getIdCliente());
			cadaOfertaJSON.put("idoferta", ofer.getIdOferta());
			cadaOfertaJSON.put("nombreoferta", ofer.getNombreOferta());
			cadaOfertaJSON.put("utilizada", ofer.getUtilizada());
			cadaOfertaJSON.put("ingresooferta", ofer.getIngresoOferta());
			cadaOfertaJSON.put("usooferta", ofer.getUsoOferta());
			cadaOfertaJSON.put("observacion", ofer.getObservacion());
			cadaOfertaJSON.put("pqrs", ofer.getPQRS());
			cadaOfertaJSON.put("codigopromocion", ofer.getCodigoPromocion());
			cadaOfertaJSON.put("fechacaducidad", ofer.getFechaCaducidad());
			cadaOfertaJSON.put("fechamensaje", ofer.getFechaMensaje());
			cadaOfertaJSON.put("saldo", ofer.getSaldo());
			listJSON.add(cadaOfertaJSON);
		}
		return(listJSON.toJSONString());
	}
	
	public  String obtenerOfertasVigenteCliente(int idCliente)
	{
		ArrayList<OfertaCliente> ofertas = OfertaClienteDAO.obtenerOfertasVigenteCliente(idCliente);
		JSONArray listJSON = new JSONArray();
		for (OfertaCliente ofer : ofertas) 
		{
			JSONObject cadaOfertaJSON = new JSONObject();
			cadaOfertaJSON.put("idofertacliente", ofer.getIdOfertaCliente());
			cadaOfertaJSON.put("idcliente", ofer.getIdCliente());
			cadaOfertaJSON.put("idoferta", ofer.getIdOferta());
			cadaOfertaJSON.put("nombreoferta", ofer.getNombreOferta());
			cadaOfertaJSON.put("utilizada", ofer.getUtilizada());
			cadaOfertaJSON.put("ingresooferta", ofer.getIngresoOferta());
			cadaOfertaJSON.put("usooferta", ofer.getUsoOferta());
			cadaOfertaJSON.put("observacion", ofer.getObservacion());
			cadaOfertaJSON.put("pqrs", ofer.getPQRS());
			cadaOfertaJSON.put("codigopromocion", ofer.getCodigoPromocion());
			cadaOfertaJSON.put("fechacaducidad", ofer.getFechaCaducidad());
			cadaOfertaJSON.put("fechamensaje", ofer.getFechaMensaje());
			cadaOfertaJSON.put("saldo", ofer.getSaldo());
			listJSON.add(cadaOfertaJSON);
		}
		return(listJSON.toJSONString());
	}
	
	/**
	 * Este m�todo debe realizar validaciones para mirar si la oferta maneja codigo promocional, en cuyo caso deber� asignar una
	 * @param ofer
	 * @return
	 */
	public String insertarOfertaCliente(OfertaCliente ofer)
	{
		return (insertarOfertaCliente(ofer, true));
	}

	/**
	 * Igual, pero pudiendo NO avisarle al cliente al crear la oferta.
	 *
	 * Lo necesita la dispersion de premios de la ruleta: ella manda su propio correo,
	 * con el nombre del premio y su plantilla, asi que el aviso generico de aqui salia
	 * ADEMAS del suyo. El cliente recibia dos correos por el mismo premio, y encima a
	 * direcciones distintas -el generico va a cliente.email y el de la ruleta al correo
	 * que el cliente escribio al jugar-. De paso duplicaba el trafico de la cuenta de
	 * Gmail, que es por donde salen los dos.
	 *
	 * @param avisarCliente false cuando quien llama se encarga del aviso
	 */
	public String insertarOfertaCliente(OfertaCliente ofer, boolean avisarCliente)
	{
		//Validamos si la oferta maneja c�digo promocional
		Oferta condicionesOferta = OfertaDAO.retornarOferta(ofer.getIdOferta());
		boolean manejaCodigo;
		if(condicionesOferta.getCodigoPromocional().equals(new String("S")))
		{
			manejaCodigo = true;
		}else
		{
			manejaCodigo = false;
		}
		//boolean manejaCodigo = OfertaDAO.manejaCodigoOferta(ofer.getIdOferta());
		
		//Incluimos l�gica para verificar si el campo de saldo en la oferta debe ser llenadod
		if(condicionesOferta.getRedParcial().equals(new String("S")))
		{
			if(condicionesOferta.getDescuentoFijoValor() > 0 )
			{
				ofer.setSaldo(condicionesOferta.getDescuentoFijoValor());
			}
		}else
		{
			ofer.setSaldo(0);
		}
		
		String codigoPromocional = "";
		if(manejaCodigo)
		{
			codigoPromocional = generarCodigoPromocional();
		}
		//Fijamos el valor de codigo promocional que puede ser vac�o o contener valor
		ofer.setCodigoPromocion(codigoPromocional);
		//Validamos si la oferta maneja caducidad y como la maneja
		
		//Validamos si la oferta tiene caducidad en caso afirmativo
		if(condicionesOferta.getDiasCaducidad() > 0)
		{
			//Validamos el tipo de caducidad de la oferta si es general o particular (por el momento la general no est� implementada)
			if(condicionesOferta.getTipoCaducidad().equals(new String("P")))
			{
				//Creamos el calendario y le sumamos a la fecha actual los d�as de caducidad
				Calendar calendarioActual = Calendar.getInstance();
				SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd");
				calendarioActual.add(Calendar.DAY_OF_YEAR, condicionesOferta.getDiasCaducidad());
				//Extraemos la fecha caducidad
				Date datFechaCaducidad = calendarioActual.getTime();
				String fechaCaducidad = dateFormat.format(datFechaCaducidad);
				ofer.setFechaCaducidad(fechaCaducidad);
			}
		}
		JSONArray listJSON = new JSONArray();
		JSONObject ResultadoJSON = new JSONObject();
		int respuesta = OfertaClienteDAO.insertarOfertaCliente(ofer);
		ResultadoJSON.put("idofertacliente", respuesta);
		//Aca se le avisa al cliente: el correo es el canal por defecto. El mensaje de
		//texto por Brevo quedo apagado por parametro porque es pago, y se controla con
		//el parametro en vez de borrando la llamada, para retomarlo sin recompilar.
		if (avisarCliente) {
			ResultadoJSON.put("avisocliente", this.notificarOfertaAsignada(respuesta));
			this.notificarOfertaPorSMS(ofer.getIdOferta());
		} else {
			//La ruleta manda su propio correo de premio; el generico de aqui seria el segundo.
			ResultadoJSON.put("avisocliente", "No se avisa desde aqui: avisa quien llamo.");
		}
		listJSON.add(ResultadoJSON);
		System.out.println(listJSON.toJSONString());
		return listJSON.toJSONString();
	}
	
	
	/**
	 * Método que inserta la oferta cliente futura para el cliente, luego de una compra
	 * @param ofer
	 * @return
	 */
	public String insertarOfertaClienteFuturo(OfertaCliente ofer)
	{
		String codigoPromocional = "";
		//Validamos si la oferta maneja c�digo promocional
		Oferta condicionesOferta = OfertaDAO.retornarOferta(ofer.getIdOferta());
		//Hacemos validación si la oferta si está bien configurada y tiene los parámetros correctos
		if(condicionesOferta.getDescuentoPorcentajeFuturo() == 0 && ofer.getBaseDescuento() == 0)
		{
			//Se termina porque no hay manera hacer el proceso
			JSONArray listJSON = new JSONArray();
			JSONObject ResultadoJSON = new JSONObject();
			ResultadoJSON.put("idofertacliente", 0);
			listJSON.add(ResultadoJSON);
			return listJSON.toJSONString();
		}
		boolean manejaCodigo;
		if(condicionesOferta.getCodigoPromocional().equals(new String("S")))
		{
			manejaCodigo = true;
		}else
		{
			manejaCodigo = false;
		}
		//boolean manejaCodigo = OfertaDAO.manejaCodigoOferta(ofer.getIdOferta());
		
		//Incluimos l�gica para verificar si el campo de saldo en la oferta debe ser llenadod
		if(condicionesOferta.getRedParcial().equals(new String("S")) && condicionesOferta.getDescuentoPorcentajeFuturo() == 0 && ofer.getBaseDescuento() == 0)
		{
			if(condicionesOferta.getDescuentoFijoValor() > 0 )
			{
				ofer.setSaldo(condicionesOferta.getDescuentoFijoValor());
			}
		}else if(condicionesOferta.getRedParcial().equals(new String("S")) && condicionesOferta.getDescuentoPorcentajeFuturo() > 0 && ofer.getBaseDescuento() > 0)
		{
			ofer.setSaldo((ofer.getBaseDescuento()*condicionesOferta.getDescuentoPorcentajeFuturo())/100);
		}else
		{
			ofer.setSaldo(0);
		}
		if(manejaCodigo)
		{
			codigoPromocional = generarCodigoPromocional();
		}
		//Fijamos el valor de codigo promocional que puede ser vac�o o contener valor
		ofer.setCodigoPromocion(codigoPromocional);
		//Validamos si la oferta maneja caducidad y como la maneja
		
		//Validamos si la oferta tiene caducidad en caso afirmativo
		if(condicionesOferta.getDiasCaducidad() > 0)
		{
			//Validamos el tipo de caducidad de la oferta si es general o particular (por el momento la general no est� implementada)
			if(condicionesOferta.getTipoCaducidad().equals(new String("P")))
			{
				//Creamos el calendario y le sumamos a la fecha actual los d�as de caducidad
				Calendar calendarioActual = Calendar.getInstance();
				SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd");
				calendarioActual.add(Calendar.DAY_OF_YEAR, condicionesOferta.getDiasCaducidad());
				//Extraemos la fecha caducidad
				Date datFechaCaducidad = calendarioActual.getTime();
				String fechaCaducidad = dateFormat.format(datFechaCaducidad);
				ofer.setFechaCaducidad(fechaCaducidad);
			}
		}
		JSONArray listJSON = new JSONArray();
		JSONObject ResultadoJSON = new JSONObject();
		int respuesta = OfertaClienteDAO.insertarOfertaCliente(ofer);
		ResultadoJSON.put("idofertacliente", respuesta);
		ResultadoJSON.put("codigopromocional", codigoPromocional);
		//Aca se le avisa al cliente: el correo es el canal por defecto. El mensaje de
		//texto por Brevo quedo apagado por parametro porque es pago, y se controla con
		//el parametro en vez de borrando la llamada, para retomarlo sin recompilar.
		ResultadoJSON.put("avisocliente", this.notificarOfertaAsignada(respuesta));
		this.notificarOfertaPorSMS(ofer.getIdOferta());
		listJSON.add(ResultadoJSON);
		return listJSON.toJSONString();
	}

	public String eliminarOfertaCliente(int idOfertaCliente)
	{
		JSONArray listJSON = new JSONArray();
		OfertaClienteDAO.eliminarOfertaCliente(idOfertaCliente);
		JSONObject ResultadoJSON = new JSONObject();
		ResultadoJSON.put("resultado", "exitoso");
		listJSON.add(ResultadoJSON);
		return listJSON.toJSONString();
	}

	public  String retornarOfertaCliente(int idOfertaCliente)
	{
		
		JSONArray listJSON = new JSONArray();
		OfertaCliente oferCliente = OfertaClienteDAO.retornarOfertaCliente(idOfertaCliente);
		JSONObject ResultadoJSON = new JSONObject();
		ResultadoJSON.put("idofertacliente", oferCliente.getIdOfertaCliente());
		ResultadoJSON.put("idcliente", oferCliente.getIdCliente());
		ResultadoJSON.put("idoferta", oferCliente.getIdOferta());
		ResultadoJSON.put("nombreoferta", oferCliente.getNombreOferta());
		ResultadoJSON.put("utilizada", oferCliente.getUtilizada());
		ResultadoJSON.put("ingresooferta", oferCliente.getIngresoOferta());
		ResultadoJSON.put("usooferta", oferCliente.getUsoOferta());
		ResultadoJSON.put("observacion", oferCliente.getObservacion());
		ResultadoJSON.put("pqrs", oferCliente.getPQRS());
		ResultadoJSON.put("nombrecliente", oferCliente.getNombreCliente());
		ResultadoJSON.put("codigopromocion", oferCliente.getCodigoPromocion());
		ResultadoJSON.put("redparcial", oferCliente.getRedParcial());
		ResultadoJSON.put("saldo", oferCliente.getSaldo());
		listJSON.add(ResultadoJSON);
		return(listJSON.toJSONString());
	}

	public String actualizarUsoOferta(int idOfertaCliente, String usuarioUso, double descuentoSobrante, double descuento)
	{
		JSONArray listJSON = new JSONArray();
		String respuesta = OfertaClienteDAO.actualizarUsoOferta(idOfertaCliente, usuarioUso, descuentoSobrante);
		//Solo queda en el log lo que de verdad se consumio; antes se registraba y se decia "exitoso" aunque el codigo ya estuviera usado.
		if(respuesta.equals("exitoso"))
		{
			LogRedencionCodigoDAO.insertarLogRedencionCodigo(idOfertaCliente, usuarioUso, descuentoSobrante, descuento);
		}
		JSONObject ResultadoJSON = new JSONObject();
		ResultadoJSON.put("resultado", respuesta.equals("exitoso") ? "exitoso" : "error");
		listJSON.add(ResultadoJSON);
		return listJSON.toJSONString();
	}
	
	public ArrayList<OfertaCliente> obtenerOfertasNuevasSemana(String fechaSuperior, String fechaInferior)
	{
		ArrayList<OfertaCliente> ofertasNuevasSemana =  OfertaClienteDAO.obtenerOfertasNuevasSemana(fechaSuperior, fechaInferior);
		return(ofertasNuevasSemana);
	}
	
	public ArrayList<OfertaCliente> obtenerOfertasRedimidasSemana(String fechaSuperior, String fechaInferior)
	{
		ArrayList<OfertaCliente> ofertasRedSemana =  OfertaClienteDAO.obtenerOfertasRedimidasSemana(fechaSuperior, fechaInferior);
		return(ofertasRedSemana );
	}
	
	//ENTIDAD OFERTA
	
	public String obtenerOfertas()
	{
		ArrayList<Oferta> ofertas = OfertaDAO.obtenerOfertas();
		JSONArray listJSON = new JSONArray();
		for (Oferta ofer : ofertas) 
		{
			JSONObject cadaOfertaJSON = new JSONObject();
			cadaOfertaJSON.put("idoferta", ofer.getIdOferta());
			cadaOfertaJSON.put("nombreoferta", ofer.getNombreOferta());
			cadaOfertaJSON.put("idexcepcion", ofer.getIdExcepcion());
			listJSON.add(cadaOfertaJSON);
		}
		return(listJSON.toJSONString());
		
	}
	
	public  String obtenerOfertasGrid()
	{
		ArrayList<Oferta> ofertas = OfertaDAO.obtenerOfertasGrid();
		JSONArray listJSON = new JSONArray();
		for (Oferta ofer : ofertas) 
		{
			JSONObject cadaOfertaJSON = new JSONObject();
			cadaOfertaJSON.put("idoferta", ofer.getIdOferta());
			cadaOfertaJSON.put("nombreoferta", ofer.getNombreOferta());
			cadaOfertaJSON.put("idexcepcion", ofer.getIdExcepcion());
			cadaOfertaJSON.put("nombreexcepcion", ofer.getNombreExcepcion());
			listJSON.add(cadaOfertaJSON);
		}
		return(listJSON.toJSONString());
	}
	
	public  String obtenerOfertasGridContact()
	{
		ArrayList<Oferta> ofertas = OfertaDAO.obtenerOfertasGridContact();
		JSONArray listJSON = new JSONArray();
		for (Oferta ofer : ofertas) 
		{
			JSONObject cadaOfertaJSON = new JSONObject();
			cadaOfertaJSON.put("idoferta", ofer.getIdOferta());
			cadaOfertaJSON.put("nombreoferta", ofer.getNombreOferta());
			cadaOfertaJSON.put("idexcepcion", ofer.getIdExcepcion());
			cadaOfertaJSON.put("nombreexcepcion", ofer.getNombreExcepcion());
			listJSON.add(cadaOfertaJSON);
		}
		return(listJSON.toJSONString());
	}
	
	public String insertarOferta(Oferta ofer)
	{
		JSONArray listJSON = new JSONArray();
		int respuesta = OfertaDAO.insertarOferta(ofer);
		JSONObject ResultadoJSON = new JSONObject();
		ResultadoJSON.put("idoferta", respuesta);
		listJSON.add(ResultadoJSON);
		return listJSON.toJSONString();
	}

	public String eliminarOferta(int idOferta)
	{
		JSONArray listJSON = new JSONArray();
		OfertaDAO.eliminarOferta(idOferta);
		JSONObject ResultadoJSON = new JSONObject();
		ResultadoJSON.put("resultado", "exitoso");
		listJSON.add(ResultadoJSON);
		return listJSON.toJSONString();
	}

	public String retornarOferta(int idOferta)
	{
		JSONArray listJSON = new JSONArray();
		Oferta oferta = OfertaDAO.retornarOferta(idOferta);
		JSONObject ResultadoJSON = new JSONObject();
		ResultadoJSON.put("idoferta", oferta.getIdOferta());
		ResultadoJSON.put("nombreoferta", oferta.getNombreOferta());
		ResultadoJSON.put("idexcepcion", oferta.getIdExcepcion());
		ResultadoJSON.put("descuentofijovalor", oferta.getDescuentoFijoValor());
		ResultadoJSON.put("descuentofijoporcentaje", oferta.getDescuentoFijoPorcentaje());
		ResultadoJSON.put("idexcepcion", oferta.getIdExcepcion());
		listJSON.add(ResultadoJSON);
		return(listJSON.toJSONString());
	}

	public String editarOferta(Oferta ofertaEdi)
	{
		JSONArray listJSON = new JSONArray();
		String resultado = OfertaDAO.editarOferta(ofertaEdi);
		JSONObject ResultadoJSON = new JSONObject();
		ResultadoJSON.put("resultado", resultado);
		listJSON.add(ResultadoJSON);
		return listJSON.toJSONString();
	}
	
	
/**M�todo que iterativamente se va a encargar de generar el c�digo de promoci�n lo validar� y lo retornar� una vez encuentre que si puede ser generado
 * A hoy el m�todo se genera con unas caracter�sticas
 * @return
 */
	public String generarCodigoPromocional()
	{
		//Antes: Math.random, 7 caracteres (unos 60 millones de combinaciones) y solo digitos del 0 al 8. Ahora: SecureRandom,
		//8 caracteres sin vocales ni 0/O/1/I (unos 500 mil millones). Los codigos ya emitidos siguen valiendo.
		conexionCC.ConexionBaseDatos con = new conexionCC.ConexionBaseDatos();
		java.sql.Connection cn = null;
		try
		{
			cn = con.obtenerConexionBDPrincipal();
			return capaDAOCC.CodigoPromoDAO.generarCodigo(cn);
		}catch(Exception e)
		{
			throw new RuntimeException("No se pudo generar el codigo promocional: " + e.getMessage(), e);
		}finally
		{
			try
			{
				if(cn != null)
				{
					cn.close();
				}
			}catch(Exception e1)
			{
			}
		}
	}
	
	/**
	 * M�todo que desde la capa de l�gica de negocio se encarga de retornar si una oferta existe y en caso positivo devuelve
	 * la informaci�n de la oferta
	 * @param codigoPromocional
	 * @return
	 */
	/**
	 * Si la hora de ahora cae dentro de la franja que la oferta permite.
	 *
	 * Una sola regla para los dos tipos de codigo -abierto y por persona- en vez
	 * de dos copias: la franja es inclusiva abajo y exclusiva arriba
	 * (hora_inicio 12 y hora_fin 18 = de 12:00 a 17:59), igual que como se venia
	 * validando para el codigo por persona.
	 *
	 * Sin controla_hora = 'S' no hay franja y siempre es true. Si la oferta dice
	 * que controla la hora pero las horas estan mal escritas, se deja PASAR: el
	 * dato malo es nuestro y no se le puede cobrar al cliente en el mostrador.
	 */
	private boolean horaDentroDeLaFranja(Oferta oferta)
	{
		if(oferta == null || oferta.getControlaHora() == null
				|| !oferta.getControlaHora().equals(new String("S")))
		{
			return(true);
		}
		try
		{
			int horaActual = new Date().getHours();
			int horaInicial = Integer.parseInt(oferta.getHoraInicio());
			int horaFinal = Integer.parseInt(oferta.getHoraFin());
			return(horaActual >= horaInicial && horaActual < horaFinal);
		}catch(Exception e)
		{
			Logger.getLogger("log_file").error("PromocionesCtrl.horaDentroDeLaFranja:"
					+ " la oferta " + oferta.getIdOferta() + " tiene mal la franja ("
					+ oferta.getHoraInicio() + " a " + oferta.getHoraFin() + "), se deja pasar: " + e);
			return(true);
		}
	}

	/**
	 * Si este canal NO puede redimir esta oferta, el motivo; si puede, null.
	 *
	 * Delega en CodigoPromoDAO.rechazoPorCanal para que la regla viva en un solo
	 * sitio: este camino -el viejo, el que usan el contact center y la tienda
	 * virtual- y el de reservar tienen que decidir igual, o el mismo codigo
	 * pasaria por un lado y no por el otro.
	 *
	 * Lee los canales de la oferta con una consulta propia porque el modelo
	 * Oferta de este camino no los trae.
	 */
	private String rechazoPorCanal(int idOferta, String canal)
	{
		String canales = OfertaDAO.obtenerCanalesOferta(idOferta);
		if(canales == null || canales.trim().length() == 0)
		{
			return(null);
		}
		capaDAOCC.CodigoPromoDAO.Codigo c = new capaDAOCC.CodigoPromoDAO.Codigo();
		c.canales = canales.trim().toUpperCase();
		return(capaDAOCC.CodigoPromoDAO.rechazoPorCanal(c, canal));
	}

	/** Sin canal: lo deja pasar por el filtro de canales. Para llamadores viejos. */
	public String retornarOfertaCodigoPromocional(String codigoPromocional)
	{
		return(this.retornarOfertaCodigoPromocional(codigoPromocional, ""));
	}

	/**
	 * @param canal de donde viene el pedido: V tienda virtual, C contact center,
	 *              M mostrador, P plataforma. Vacio = no se sabe y no se rechaza.
	 */
	public String retornarOfertaCodigoPromocional(String codigoPromocional, String canal)
	{
		//EL CODIGO LLEGA COMO VENGA: pegado del correo o del WhatsApp se trae
		//espacios y saltos de linea, y la consulta no los perdona ADELANTE.
		//Comprobado el 2026-12-05 contra el servicio en vivo con un codigo bueno:
		//  el codigo tal cual -> OK   minusculas -> OK   espacio al final -> OK
		//  espacio ADELANTE -> NOK   salto de linea -> NOK
		//Por eso un asesor que PEGA el codigo recibe "no existe" y quien lo ESCRIBE
		//a mano no. Se limpia aqui, que es por donde pasan todos los que llaman.
		if(codigoPromocional != null)
		{
			//trim() quita espacios, saltos de linea y tabuladores de los dos extremos.
			codigoPromocional = codigoPromocional.trim();
		}
		//UN CODIGO EN BLANCO NO ES UN CODIGO. Si se deja pasar, la consulta
		//encuentra las filas de oferta_cliente que tienen el codigo vacio -el
		//2026-12-05 habia cinco- y devuelve la oferta de OTRO cliente como valida.
		if(codigoPromocional == null || codigoPromocional.isEmpty())
		{
			JSONObject vacio = new JSONObject();
			vacio.put("respuesta", "NOK");
			vacio.put("motivo", "Escriba el codigo promocional.");
			return(vacio.toJSONString());
		}
		//Preparamos la respuesta del JSON
		JSONObject ofertaJSON = new JSONObject();

		//Se validar� primero si la oferta corresponde a un c�digo promocional abierto
		Oferta ofertaAbierta = OfertaDAO.obtenerOfertaCodigoPromocional(codigoPromocional);
		if(ofertaAbierta.getIdOferta() > 0)
		{
			//EL CODIGO ABIERTO TAMBIEN RESPETA LA HORA.
			//
			//Antes este camino devolvia OK de una, sin mirar nada: un codigo abierto
			//con controla_hora = 'S' y franja 12 a 18 servia a cualquier hora, porque
			//la unica validacion de hora vivia en la rama de abajo, la del codigo por
			//persona. Una oferta del 50% quedaba abierta todo el dia aunque la pantalla
			//dijera otra cosa, y quien la configuraba no tenia como enterarse.
			//
			//Las fechas desde/hasta ya las hace cumplir obtenerOfertaCodigoPromocional
			//en la consulta; lo que faltaba era la hora.
			Oferta ofertaHoraAbierta = OfertaDAO.retornarOfertaInfoHora(ofertaAbierta.getIdOferta());
			if(!horaDentroDeLaFranja(ofertaHoraAbierta))
			{
				ofertaJSON.put("respuesta", "NOK");
				ofertaJSON.put("motivo", "El codigo solo sirve entre las "
						+ ofertaHoraAbierta.getHoraInicio() + " y las "
						+ ofertaHoraAbierta.getHoraFin() + " horas.");
				return(ofertaJSON.toJSONString());
			}
			String rechazoCanalAbierto = this.rechazoPorCanal(ofertaAbierta.getIdOferta(), canal);
			if(rechazoCanalAbierto != null)
			{
				ofertaJSON.put("respuesta", "NOK");
				ofertaJSON.put("motivo", rechazoCanalAbierto);
				return(ofertaJSON.toJSONString());
			}
			ofertaJSON.put("respuesta", "OK");
			ofertaJSON.put("idoferta", ofertaAbierta.getIdOferta());
			ofertaJSON.put("idofertacliente", 0);
			ofertaJSON.put("idcliente", 0);
			ofertaJSON.put("utilizado", "N");
			ofertaJSON.put("observacion", ofertaAbierta.getNombreOferta());
			ofertaJSON.put("codigopromocional", codigoPromocional);
			ofertaJSON.put("tipooferta", "A");
			ofertaJSON.put("redparcial", "N");
			ofertaJSON.put("saldo", 0);
			ofertaJSON.put("descuentoporcentaje", ofertaAbierta.getDescuentoFijoPorcentaje());
			ofertaJSON.put("descuentovalor", ofertaAbierta.getDescuentoFijoValor());
			ofertaJSON.put("nombreoferta", ofertaAbierta.getNombreOferta());
		}else
		{
			OfertaCliente ofertaCliente = OfertaClienteDAO.retornarOfertaCodigoPromocional(codigoPromocional);
			//Variable en la que marcaremos si la oferta est� vigente
			boolean vigente = false;
			//Por que NO sirve, para que la pantalla lo diga en vez de "no existe".
			String motivoNoVigente = "";
			if(ofertaCliente.getIdOfertaCliente() == 0)
			{
				ofertaJSON.put("respuesta", "NOK");
				ofertaJSON.put("motivo", "El codigo no existe. Revise que este completo y sin espacios.");
			}
			else
			{
				//Recuperamos las condiciones de hora de la oferta
				Oferta ofertaHora = OfertaDAO.retornarOfertaInfoHora(ofertaCliente.getIdOferta());
				//Es necesario validar si la oferta esta vigente o no tiene fecha de caducidad o si esta caducada
				if(ofertaCliente.getFechaCaducidad().equals(null) || ofertaCliente.getFechaCaducidad().equals(new String("")))
				{
					vigente = true;
				}else
				{
					//Es porque hay fecha de caducidad entonces tendremos que transformarla y validarla
					SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd");
					//Traemos la fecha Actual
					Date fechaActual = new Date();
					Date fechaCaducidad = new Date();
					try
					{
						fechaCaducidad = dateFormat.parse(ofertaCliente.getFechaCaducidad());
					}catch(Exception e)
					{
						
					}
					//INCLUSIVA: la fecha de caducidad es el ultimo dia en que sirve, hasta el final del dia (antes vencia a las 00:00).
					if(fechaActual.compareTo(new Date(fechaCaducidad.getTime() + 86399999L)) > 0)
					{
						vigente = false;
						motivoNoVigente = "El codigo vencio el " + ofertaCliente.getFechaCaducidad() + ".";
					}else
					{
						//Posteriormente incluiremos la validaci�n de la hora si es que existe
						if(ofertaHora.getControlaHora().equals(new String("N")))
						{
							vigente = true;
						}else
						{
							int horaActual = fechaActual.getHours();
							int horaInicialOferta = Integer.parseInt(ofertaHora.getHoraInicio());
							int horaFinalOferta = Integer.parseInt(ofertaHora.getHoraFin());
							if((horaActual >= horaInicialOferta) && (horaActual < horaFinalOferta))
							{
								vigente = true;
							}else
							{
								vigente = false;
								motivoNoVigente = "El codigo solo sirve entre las " + horaInicialOferta
										+ " y las " + horaFinalOferta + " horas.";
							}
						}
						
					}
				}
				//El canal se mira DESPUES de la vigencia y antes de dar el OK, para que el
				//motivo que se le muestra a quien atiende sea el de verdad: si el codigo ya
				//vencio, decirle "no aplica para este canal" lo manda a buscar donde no es.
				String rechazoCanalPersona = this.rechazoPorCanal(ofertaCliente.getIdOferta(), canal);
				if(vigente && rechazoCanalPersona != null)
				{
					ofertaJSON.put("respuesta", "NOK");
					ofertaJSON.put("motivo", rechazoCanalPersona);
					return(ofertaJSON.toJSONString());
				}
				if(vigente && ofertaCliente.getUtilizada().equals(new String("N")))
				{
					ofertaJSON.put("respuesta", "OK");
					//En el caso de qeu la oferta este vigente y no est� actualizada retoremos un par de campos indicando el saldo y si maneja redenci�n parcial
					if(ofertaCliente.getSaldo() > 0 && ofertaHora.getRedParcial().equals(new String("S")))
					{
						ofertaJSON.put("redparcial", "S");
						ofertaJSON.put("saldo", ofertaCliente.getSaldo());
					}else
					{
						ofertaJSON.put("redparcial", "N");
						ofertaJSON.put("saldo", 0);
					}
				}else
				{
					ofertaJSON.put("redparcial", "N");
					ofertaJSON.put("saldo", 0);
					ofertaJSON.put("respuesta", "VEN");
					//VEN cubria dos cosas distintas -vencido y ya usado- y la pantalla
					//decia "esta vencido" en los dos casos. El motivo las separa.
					if(!ofertaCliente.getUtilizada().equals(new String("N")))
					{
						ofertaJSON.put("motivo", "Este codigo ya fue utilizado.");
					}else if(!motivoNoVigente.isEmpty())
					{
						ofertaJSON.put("motivo", motivoNoVigente);
					}
				}
				ofertaJSON.put("idoferta", ofertaCliente.getIdOferta());
				ofertaJSON.put("idofertacliente", ofertaCliente.getIdOfertaCliente());
				ofertaJSON.put("idcliente", ofertaCliente.getIdCliente());
				ofertaJSON.put("utilizado", ofertaCliente.getUtilizada());
				ofertaJSON.put("ingresooferta", ofertaCliente.getIngresoOferta());
				ofertaJSON.put("usooferta", ofertaCliente.getUsoOferta());
				ofertaJSON.put("observacion", ofertaCliente.getObservacion());
				ofertaJSON.put("pqrs", ofertaCliente.getPQRS());
				ofertaJSON.put("codigopromocional", ofertaCliente.getCodigoPromocion());
				ofertaJSON.put("fechacaducidad", ofertaCliente.getFechaCaducidad());
				ofertaJSON.put("tipooferta", "C");
				Oferta ofDetalle = OfertaDAO.retornarOferta(ofertaCliente.getIdOferta());
				if (ofDetalle != null) {
					ofertaJSON.put("descuentoporcentaje", ofDetalle.getDescuentoFijoPorcentaje());
					ofertaJSON.put("descuentovalor", ofDetalle.getDescuentoFijoValor());
					ofertaJSON.put("nombreoferta", ofDetalle.getNombreOferta());
				}
			}
		}
		return(ofertaJSON.toJSONString());
	}
	
	//M�todo para validar un c�digo de excepci�n cerrada
	public String validarExcepcionCerrada(String codigo, int idExcepcion)
	{
		//Preparamos la respuesta del JSON
		JSONObject respuestaJSON = new JSONObject();;
		String nombre = ExcepcionPrecioDAO.obtenerExcepcionCerrada(codigo, idExcepcion);
		respuestaJSON.put("nombre", nombre);
		return(respuestaJSON.toJSONString());
	}
	
	public String enviarMensajesOferta(int idOferta)
	{
		//Con el siguiente m�todo obtenemos las ofertas que tienen que enviar mensaje de texto y no lo han enviado
		//todav�a, por lo tanto se crear� un arreglo para enviarlo.
		ArrayList<MensajeTexto> mensajesTexto = OfertaClienteDAO.obtenerMensajesTextoEnviar(idOferta);
		//Posteriormente se realizar� un procesamiento del arreglo para el env�o del mensaje de texto
		String telTemp = "";
		String telCelTemp = "";
		int totalMensajesEnviados = mensajesTexto.size();
		//Tendremos una variable que nos indicar� que si se puede enviar mensaje de texto
		boolean enviarMensaje = false;
		//Varialbles Definitivas para el env�o del mensaje
		//Definimos variable con el telefono sobre el que enviaremos mensaje.
		String telEnviarMensaje = "";
		String mensaje1 = "";
		String mensaje2 = "";
		//Variable donde se almacenar� el resultado del env�o del mensaje
		String resultado = "";
		for(MensajeTexto mensaje : mensajesTexto)
		{
			telTemp = mensaje.getTelefono();
			if(telTemp == null)
			{
				telTemp = " ";
			}
			telCelTemp = mensaje.getNumeroCelular();
			if(telCelTemp == null)
			{
				telCelTemp = " ";
			}
			//Verificamos si el n�mero celular esta bien en cuanto a que el n�mero
			if(telCelTemp.length() > 1)
			{
				if ((telCelTemp.substring(0, 1).equals(new String("3"))) && (telCelTemp.length() == 10))
				{
					enviarMensaje = true;
					telEnviarMensaje = telCelTemp;
				}else if ((telTemp.substring(0, 1).equals(new String("3"))) && (telTemp.length() == 10))
				{
					enviarMensaje = true;
					telEnviarMensaje = telTemp;
				}//Sino se cumplio ninguna de las condiciones no se enviar� mensaje
			}//Sino se cumplen estas condiciones se evalua el telefono principal
			else if(telTemp.length() > 1)
			{
				if ((telTemp.substring(0, 1).equals(new String("3"))) && (telTemp.length() == 10))
				{
					enviarMensaje = true;
					telEnviarMensaje = telTemp;
				}//Sino se cumplio ninguna de las condiciones no se enviar� mensaje
			}
			
			
			if(enviarMensaje)
			{
				// Retornamos el mensaje para hacerle tratamiento mensaje 1
				mensaje1 = mensaje.getMensaje1();
				//Validamos el mensaje 1 que no sea nulo y que tenga longitud
				if((!mensaje1.equals(null)) && (mensaje1.trim().length() > 0))
				{
					//Buscamos dentro del caracter los comodines para reemplazarlos
					//#NOMBRECLIENTE  #APELLIDOCLIENTE #CODIGODESCUENTO
					mensaje1 = mensaje1.replace("#NOMBRECLIENTE", mensaje.getNombreCliente());
					mensaje1 = mensaje1.replace("#APELLIDOCLIENTE", mensaje.getApellidoCliente());
					mensaje1 = mensaje1.replace("#CODIGODESCUENTO", mensaje.getCodigoPromocion());
					//Validamos la longitud del mensaje y si cumple lo enviaremos
					if(mensaje1.length() <= 160)
					{
						//Realizar�amos el llamado al programa PHP
						resultado = ejecutarPHPEnvioMensaje( "57"+ telEnviarMensaje, mensaje1);
						//Adicionalmente por un momento enviaremos el mensaje de WhatsApp
						PedidoCtrl.enviarWhatsAppUltramsg(mensaje1, telEnviarMensaje);
					}
				}
				//Incluimos l�gica para env�o de correo electr�nico
				String email = mensaje.getEmail();
				if(email == null)
				{
					email = "";
				}
				//Intentar� enviar correo electr�nico
				if(email.trim().length() > 0)
				{
					String cuentaCorreo = ParametrosDAO.retornarValorAlfanumerico("CUENTACORREOWOMPI");
					String claveCorreo = ParametrosDAO.retornarValorAlfanumerico("CLAVECORREOWOMPI");
					Correo correo = new Correo();
					correo.setAsunto("Bono regalo Pizza Americana");
					ArrayList correos = new ArrayList();
					correos.add(email);
					correo.setContrasena(claveCorreo);
					correo.setUsuarioCorreo(cuentaCorreo);
					correo.setMensaje(mensaje1);
					ControladorEnvioCorreo contro = new ControladorEnvioCorreo(correo, correos);
					//Agregamos control para que verifique con que m�todo debe hacer el env�o
					if(cuentaCorreo.contains("@gmail.com"))
					{
						contro.enviarCorreo();
					}else
					{
						contro.enviarCorreo();
					}
				}
				
				// Retornamos el mensaje para hacerle tratamiento mensaje 2
				mensaje2 = mensaje.getMensaje2();
				if(mensaje2 != null)
				{
					//Validamos el mensaje 1 que no sea nulo y que tenga longitud
					if((!mensaje2.equals(null)) && (mensaje2.trim().length() > 0))
					{
						//Buscamos dentro del caracter los comodines para reemplazarlos
						//#NOMBRECLIENTE  #APELLIDOCLIENTE #CODIGODESCUENTO
						mensaje2 = mensaje2.replace("#NOMBRECLIENTE", mensaje.getNombreCliente());
						mensaje2 = mensaje2.replace("#APELLIDOCLIENTE", mensaje.getApellidoCliente());
						mensaje2 = mensaje2.replace("#CODIGODESCUENTO", mensaje.getCodigoPromocion());
						//Validamos la longitud del mensaje y si cumple lo enviaremos
						if(mensaje2.length() <= 160)
						{
							//Realizar�amos el llamado al programa PHP
							resultado =  ejecutarPHPEnvioMensaje( "57"+ telEnviarMensaje, mensaje2);
						}
					}
				}
				//Realizamos la marcaci�n de que ya se realizo el env�o del mensaje
				OfertaClienteDAO.actualizarMensajeOferta(mensaje.getIdOfertaCliente());
			}
		}
		//Si todo logro llegar  a este punto sin error, generaremos una respuesta de exitoso en un JSON
		JSONObject respuestaJSON = new JSONObject();
		respuestaJSON.put("respuesta", "exitoso");
		respuestaJSON.put("mensajes", totalMensajesEnviados);
		return(respuestaJSON.toJSONString());
	}
	
	
	/**
	 * Método creado exclusivamente para Brevo
	 * @param idOferta
	 * @return
	 */
	public String enviarMensajesOfertaBrevo(int idOferta)
	{
		//Con el siguiente m�todo obtenemos las ofertas que tienen que enviar mensaje de texto y no lo han enviado
		//todav�a, por lo tanto se crear� un arreglo para enviarlo.
		ArrayList<MensajeTexto> mensajesTexto = OfertaClienteDAO.obtenerMensajesTextoEnviar(idOferta);
		//Posteriormente se realizar� un procesamiento del arreglo para el env�o del mensaje de texto
		String telTemp = "";
		String telCelTemp = "";
		int totalMensajesEnviados = mensajesTexto.size();
		//Tendremos una variable que nos indicar� que si se puede enviar mensaje de texto
		boolean enviarMensaje = false;
		//Varialbles Definitivas para el env�o del mensaje
		//Definimos variable con el telefono sobre el que enviaremos mensaje.
		String telEnviarMensaje = "";
		String mensaje1 = "";
		String mensaje2 = "";
		//Variable donde se almacenar� el resultado del env�o del mensaje
		String resultado = "";
		for(MensajeTexto mensaje : mensajesTexto)
		{
			telTemp = mensaje.getTelefono();
			if(telTemp == null)
			{
				telTemp = " ";
			}
			telCelTemp = mensaje.getNumeroCelular();
			if(telCelTemp == null)
			{
				telCelTemp = " ";
			}
			//Verificamos si el n�mero celular esta bien en cuanto a que el n�mero
			if(telCelTemp.length() > 1)
			{
				if ((telCelTemp.substring(0, 1).equals(new String("3"))) && (telCelTemp.length() == 10))
				{
					enviarMensaje = true;
					telEnviarMensaje = telCelTemp;
				}else if ((telTemp.substring(0, 1).equals(new String("3"))) && (telTemp.length() == 10))
				{
					enviarMensaje = true;
					telEnviarMensaje = telTemp;
				}//Sino se cumplio ninguna de las condiciones no se enviar� mensaje
			}//Sino se cumplen estas condiciones se evalua el telefono principal
			else if(telTemp.length() > 1)
			{
				if ((telTemp.substring(0, 1).equals(new String("3"))) && (telTemp.length() == 10))
				{
					enviarMensaje = true;
					telEnviarMensaje = telTemp;
				}//Sino se cumplio ninguna de las condiciones no se enviar� mensaje
			}
			
			
			if(enviarMensaje)
			{
				// Retornamos el mensaje para hacerle tratamiento mensaje 1
				mensaje1 = mensaje.getMensaje1();
				//Validamos el mensaje 1 que no sea nulo y que tenga longitud
				if((!mensaje1.equals(null)) && (mensaje1.trim().length() > 0))
				{
					//Buscamos dentro del caracter los comodines para reemplazarlos
					//#NOMBRECLIENTE  #APELLIDOCLIENTE #CODIGODESCUENTO
					mensaje1 = mensaje1.replace("#NOMBRECLIENTE", mensaje.getNombreCliente());
					mensaje1 = mensaje1.replace("#APELLIDOCLIENTE", mensaje.getApellidoCliente());
					mensaje1 = mensaje1.replace("#CODIGODESCUENTO", mensaje.getCodigoPromocion());
					//Validamos la longitud del mensaje y si cumple lo enviaremos
					if(mensaje1.length() <= 160)
					{
						//Realizar�amos el llamado al programa PHP
						ejecutarMensajeTextoBrevo(telEnviarMensaje, mensaje1);
					}
				}
				//Realizamos la marcaci�n de que ya se realizo el env�o del mensaje
				OfertaClienteDAO.actualizarMensajeOferta(mensaje.getIdOfertaCliente());
			}
		}
		//Si todo logro llegar  a este punto sin error, generaremos una respuesta de exitoso en un JSON
		JSONObject respuestaJSON = new JSONObject();
		respuestaJSON.put("respuesta", "exitoso");
		respuestaJSON.put("mensajes", totalMensajesEnviados);
		return(respuestaJSON.toJSONString());
	}
	
	public void ejecutarMensajeTextoBrevo( String telefono, String mensaje) {
		{
			String API_URL = "https://api.brevo.com/v3/transactionalSMS/send";
			String API_KEY = ParametrosDAO.retornarValorAlfanumerico("APIKEYBREVO");
			if(API_KEY.equals(new String("")))
			{
				API_KEY = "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";
			}
		    
			// Crear el JSON con los datos del mensaje
	        JSONObject jsonPayload = new JSONObject();
	        jsonPayload.put("sender", "Americana");
	        jsonPayload.put("recipient", "+57"+telefono);
	        jsonPayload.put("content", mensaje);
	        jsonPayload.put("type", "marketing");
	        jsonPayload.put("unicodeEnabled", true);
	        jsonPayload.put("organisationPrefix", "!Pizza Americana!");
	        // Crear el cliente OkHttp
	        OkHttpClient client = utilidadesCC.ClientesHttp.ok();

	        Request request = new Request.Builder()
	                .url(API_URL)
	                .addHeader("accept", "application/json")
	                .addHeader("content-type", "application/json")
	                .addHeader("api-key", API_KEY)
	                .post(RequestBody.create(MediaType.get("application/json; charset=utf-8"), jsonPayload.toString()))
	                .build();
	        // Ejecutar la solicitud
	        try (Response response = client.newCall(request).execute()) {
	            if (!response.isSuccessful()) {
	                System.out.println("Error en la solicitud: " + response.code() + " - " + response.message());
	            } else {
	                System.out.println("Mensaje enviado con éxito: " + response.body().string());
	            }
	        } catch (IOException e) {
	            e.printStackTrace();
	        }
		}

	  }
	
	public String ejecutarPHPEnvioMensaje( String telefono, String mensaje) {
		StringBuilder output = new StringBuilder();
		try {
	      String line;
	      //Variable con ruta del script
	      String rutaPHPEnviarMensaje = ParametrosDAO.retornarValorAlfanumerico("RUTAPHPENVIARMENSAJE");
	      System.out.println("php " + rutaPHPEnviarMensaje + " " + telefono + " '" + mensaje + "'");
	      Process p = Runtime.getRuntime().exec(new String[]{"php",rutaPHPEnviarMensaje, telefono, mensaje});
	      //Process p = Runtime.getRuntime().exec("php " + rutaPHPEnviarMensaje + " " + telefono + " '" + mensaje + "'");
	      BufferedReader input =
	        new BufferedReader
	          (new InputStreamReader(p.getInputStream()));
	      while ((line = input.readLine()) != null) {
	          output.append(line);
	      }
	      input.close();
	    }
	    catch (Exception err) {
	      err.printStackTrace();
	    }
	    return output.toString();
	  }
	
	
	public String ejecutarPHPEnvioMensajeGet( String telefono, String mensaje) {
		StringBuilder output = new StringBuilder();
		try {
	      String line;
	      //Variable con ruta del script
	      String rutaPHPEnviarMensaje = ParametrosDAO.retornarValorAlfanumerico("RUTAPHPENVIARMENSAJE");
	      System.out.println("php " + rutaPHPEnviarMensaje + " " + telefono + " '" + mensaje + "'");
	      Process p = Runtime.getRuntime().exec("php " + rutaPHPEnviarMensaje + "?telefono=" + telefono + "&mensaje=" + mensaje + "");
	      BufferedReader input =
	        new BufferedReader
	          (new InputStreamReader(p.getInputStream()));
	      while ((line = input.readLine()) != null) {
	          output.append(line);
	      }
	      input.close();
	    }
	    catch (Exception err) {
	      err.printStackTrace();
	    }
	    return output.toString();
	  }
	
	//Hacemos la prueba de la creaci�n de un LEAD
	public static void crearLeadWhatsApp()
	{

	String jsonString = "{ " + 
			"   add: [ " + 
			"      { " + 
			"         name: \"Pencils purchase\", " + 
			"         created_at: \"1508101200\", " + 
			"         updated_at: \"1508274000\", " + 
			"         status_id: \"13670637\", " + 
			"         responsible_user_id: \"957083\", " + 
			"         sale: \"5000\", " + 
			"         tags: \"pencil, buy\", " + 
			"         contacts_id: [ " + 
			"            \"1099149\" " + 
			"            ], " + 
			"            company_id: \"1099148\", " + 
			"            custom_fields: [ " + 
			"               { " + 
			"                  id: \"4399649\", " + 
			"                  values: [ " + 
			"                     \"3691615\", " + 
			"                     \"3691616\", " + 
			"                     \"3691617\" " + 
			"                  ] " + 
			"               }, " + 
			"               { " + 
			"                  id: \"4399656\", " + 
			"                  values: [ " + 
			"                     { " + 
			"                        value: \"2017-10-26\" " + 
			"                     } " + 
			"                  ] " + 
			"               }, " + 
			"               { " + 
			"                  id: \"4399655\", " + 
			"                  values: [ " + 
			"                     { " + 
			"                        value: \"Madison st., 1\", " + 
			"                        subtype: \"address_line_1\" " + 
			"                     }, " + 
			"                     { " + 
			"                        value: \"Washington\", " + 
			"                        subtype: \"city\" " + 
			"                     }, " + 
			"                     { " + 
			"                        value: \"101010\", " + 
			"                        subtype: \"zip\" " + 
			"                     }, " + 
			"                     { " + 
			"                        value: \"US\", " + 
			"                        subtype: \"country\" " + 
			"                     } " + 
			"                  ] " + 
			"               } " + 
			"            ] " + 
			"      } " + 
			"   ] " + 
			"}";
			//Realizamos la invocaci�n mediante el uso de HTTPCLIENT
			HttpClient client = utilidadesCC.ClientesHttp.apache();
			String rutaURLNotif = "https://us-east1-bottapizzaamericana.cloudfunctions.net/fnBottaWhatsAppNotification";
			HttpPost request = new HttpPost(rutaURLNotif);
			try
			{
				request.setHeader("Accept", "application/json");
				request.setHeader("Content-type", "application/json");
				//Fijamos los parametros
				//pass the json string request in the entity
			    HttpEntity entity = new ByteArrayEntity(jsonString.getBytes("UTF-8"));
			    request.setEntity(entity);
				HttpResponse responseFinPed = client.execute(request);
				String respuestaServicio = "";
				try {
					if (responseFinPed.getEntity() != null) {
						respuestaServicio = EntityUtils.toString(responseFinPed.getEntity(), StandardCharsets.UTF_8);
					}
				} finally {
					EntityUtils.consumeQuietly(responseFinPed.getEntity());
				}
				if(respuestaServicio.equals(new String("ok : Mensaje Enviado correctamente")))
				{
					
				}else
				{
					//Recuperar la lista de distribucion para este correo
					ArrayList correos = GeneralDAO.obtenerCorreosParametro("REPORTEVIRTUALSINPAGO");
					Date fecha = new Date();
					Correo correo = new Correo();
					CorreoElectronico infoCorreo = ControladorEnvioCorreo.recuperarCorreo("CUENTACORREOREPORTES", "CLAVECORREOREPORTE");
					correo.setAsunto("OJO ERROR EN SERVICIO DE WHATSAPP CON BOTTA DESUSO " + fecha.toString());
					correo.setContrasena(infoCorreo.getClaveCorreo());
					correo.setUsuarioCorreo(infoCorreo.getCuentaCorreo());
					correo.setMensaje("Se presenta error en servicio de API de WhatsApp.");
					ControladorEnvioCorreo contro = new ControladorEnvioCorreo(correo, correos);
					contro.enviarCorreo();
				}
				//Traemos el valor del JSON con toda la info del pedido
				String datosJSON = respuestaServicio;
				System.out.println(datosJSON);
			}catch (Exception e2) {
		        e2.printStackTrace();
		        System.out.println(e2.toString());
		    }

	}
	
	public static void main(String args[])
	{
		PromocionesCtrl promoCtrl = new PromocionesCtrl();
		promoCtrl.retornarOfertaCodigoPromocional("1386HJV");
	}
	
	public String generarCodigoPrecioEmpleado()
	{
		String codigo = "";
		//variable para controlar que si hubo de generaci�n de c�digo �nico
		boolean bandera = true;
		while(bandera)
		{
			codigo = "";
			int a;
			 for (int i = 0; i < 7; i++) 
			 {
			        if (i < 4) {    // 0,1,2,3 posiciones de numeros
			            codigo = (int) (Math.random() * 9) + "" + codigo;

			        } else {       // 4,5,6 posiciones de letras
			            do {
			                a = (int) (Math.random() * 26 + 65);///
			            } while (a == 65 || a == 69 || a == 73 || a == 79 || a == 85);

			            char letra = (char) a;
			            if (i == 4) {
			                codigo = codigo  + letra;
			            } else {
			                codigo = codigo + "" + letra;
			            }

			        }
			 }
			 //Validamos si el c�digo promocional existe, en caso de que no exista regresar� un false y saldr� del ciclo while
			 bandera = PedidoPrecioEmpleadoDAO.validarExistenciaCodigo(codigo);
		}
			 
	    System.out.println(codigo);
		return(codigo);
	}
	
	public String generarCodigoRedencionPuntos()
	{
		String codigo = "";
		//variable para controlar que si hubo de generaci�n de c�digo �nico
		boolean bandera = true;
		while(bandera)
		{
			codigo = "";
			int a;
			 for (int i = 0; i < 7; i++) 
			 {
			        if (i < 4) {    // 0,1,2,3 posiciones de numeros
			            codigo = (int) (Math.random() * 9) + "" + codigo;

			        } else {       // 4,5,6 posiciones de letras
			            do {
			                a = (int) (Math.random() * 26 + 65);///
			            } while (a == 65 || a == 69 || a == 73 || a == 79 || a == 85);

			            char letra = (char) a;
			            if (i == 4) {
			                codigo = codigo  + letra;
			            } else {
			                codigo = codigo + "" + letra;
			            }

			        }
			 }
			 //Validamos si el c�digo promocional existe, en caso de que no exista regresar� un false y saldr� del ciclo while
			 bandera = CodigoRedencionPuntosDAO.validarExistenciaCodigo(codigo);
		}
		return(codigo);
	}
	
	public String generarCodigoEmpleadoRemotovale()
	{
		String codigo = "";
		//variable para controlar que si hubo de generaci�n de c�digo �nico
		boolean bandera = true;
		while(bandera)
		{
			codigo = "";
			int a;
			 for (int i = 0; i < 7; i++) 
			 {
			        if (i < 4) {    // 0,1,2,3 posiciones de numeros
			            codigo = (int) (Math.random() * 9) + "" + codigo;

			        } else {       // 4,5,6 posiciones de letras
			            do {
			                a = (int) (Math.random() * 26 + 65);///
			            } while (a == 65 || a == 69 || a == 73 || a == 79 || a == 85);

			            char letra = (char) a;
			            if (i == 4) {
			                codigo = codigo  + letra;
			            } else {
			                codigo = codigo + "" + letra;
			            }

			        }
			 }
			 //Validamos si el c�digo promocional existe, en caso de que no exista regresar� un false y saldr� del ciclo while
			 bandera = EmpleadoRemotoValeDAO.validarExistenciaCodigo(codigo);
		}
			 
	    System.out.println(codigo);
		return(codigo);
	}
	

	/** Parametro que enciende el correo de aviso de oferta. En 1 se envia. */
	private static final String PARAM_CORREO_OFERTA = "OFERTACORREOACTIVO";
	/** Parametro que enciende el mensaje de texto por Brevo. Se deja en 0: es pago. */
	private static final String PARAM_SMS_BREVO = "OFERTASMSBREVO";

	/**
	 * Le avisa al cliente por correo que tiene una oferta asignada.
	 *
	 * Este aviso no existia. Al asignar la oferta se le generaba el codigo y el
	 * cliente no se enteraba; la llamada que notificaba por mensaje de texto quedo
	 * comentada el 2026-09-01 y el correo que la iba a reemplazar nunca se escribio.
	 *
	 * No envia y deja constancia del motivo cuando el cliente no tiene correo, no
	 * acepto la politica de datos, o su correo esta marcado como incorrecto. En esos
	 * casos NO se marca fecha_mensaje, para que en la pantalla se vea que a ese
	 * cliente hay que decirle el codigo por telefono.
	 *
	 * El envio va en un hilo aparte para que la pantalla no quede esperando al
	 * servidor de correo, y fecha_mensaje se marca solo si el envio funciono.
	 *
	 * @param idOfertaCliente la asignacion, no la oferta
	 * @return una frase con lo que paso, para dejarla en el log
	 */
	public String notificarOfertaAsignada(final int idOfertaCliente) {
		Logger logger = Logger.getLogger("log_file");
		if (idOfertaCliente <= 0) {
			return ("No se notifica: la asignacion no quedo creada.");
		}
		if (ParametrosDAO.retornarValorNumerico(PromocionesCtrl.PARAM_CORREO_OFERTA) != 1) {
			String aviso = "Correo de oferta apagado por el parametro " + PromocionesCtrl.PARAM_CORREO_OFERTA + ".";
			System.out.println(aviso);
			return (aviso);
		}
		final OfertaClienteDAO.DatosCorreoOferta datos = OfertaClienteDAO
				.obtenerDatosCorreoOferta(idOfertaCliente);
		if (!datos.seLeyo) {
			String aviso = "No se notifica la oferta " + idOfertaCliente + ": no se pudieron leer sus datos.";
			logger.error(aviso);
			System.out.println(aviso);
			return (aviso);
		}
		if (!datos.puedeRecibirCorreo()) {
			String aviso = "No se envia el correo de la oferta " + idOfertaCliente + ": "
					+ datos.motivoNoEnvio() + ".";
			System.out.println(aviso);
			return (aviso);
		}
		//Se valida el formato con la misma regla que usa el resto del sistema. Intentar
		//enviarle a una direccion mal escrita gasta una conexion SMTP y termina en una
		//alarma de la que no hay nada que aprender.
		if (!ControladorEnvioCorreo.esDireccionValida(datos.correoCliente.trim())) {
			String aviso = "No se envia el correo de la oferta " + idOfertaCliente
					+ ": la direccion del cliente no tiene formato valido.";
			System.out.println(aviso);
			return (aviso);
		}
		try {
			CorreoElectronico credenciales = ControladorEnvioCorreo.recuperarCorreo("CUENTACORREOREPORTES",
					"CLAVECORREOREPORTE");
			Correo correo = new Correo();
			correo.setAsunto(CorreoOferta.armarAsunto(datos));
			correo.setMensaje(CorreoOferta.armarCuerpo(datos));
			correo.setUsuarioCorreo(credenciales.getCuentaCorreo());
			correo.setContrasena(credenciales.getClaveCorreo());
			ArrayList destinatarios = new ArrayList();
			destinatarios.add(datos.correoCliente.trim());
			final ControladorEnvioCorreo envio = new ControladorEnvioCorreo(correo, destinatarios);
			//En hilo aparte: el que asigna la oferta no tiene por que esperar al SMTP.
			//Y fecha_mensaje se marca solo si el envio funciono, para que la pantalla
			//no diga "enviado" cuando no salio.
			//
			//Se usa enviarConReintentos y no un solo intento porque un timeout no es
			//una direccion mala. Y el resultado es el que decide que hacer con la marca
			//email_correcto del cliente: se pone en N solo cuando el servidor rechaza
			//de verdad la direccion. Asi la marca se corrige sola en vez de quedar como
			//una lista negra permanente, que es lo que la volvio inservible antes.
			Thread hilo = new Thread(new Runnable() {
				public void run() {
					try {
						final ControladorEnvioCorreo.ResultadoEnvio resultado = envio.enviarConReintentos();
						if (resultado == ControladorEnvioCorreo.ResultadoEnvio.ENVIADO) {
							OfertaClienteDAO.marcarCorreoEnviado(idOfertaCliente);
							System.out.println("Correo de oferta " + idOfertaCliente + " enviado a "
									+ datos.correoCliente);
							return;
						}
						if (resultado == ControladorEnvioCorreo.ResultadoEnvio.DIRECCION_INVALIDA) {
							ClienteDAO.marcarCorreoIncorrecto(datos.idCliente);
							System.out.println("Correo de oferta " + idOfertaCliente + ": el servidor rechazo la "
									+ "direccion " + datos.correoCliente + ", se marca el cliente "
									+ datos.idCliente);
							return;
						}
						//Transitorio: no se toca al cliente ni se marca fecha_mensaje. La
						//pantalla va a mostrar "sin enviar" y se puede reenviar.
						System.out.println("Correo de oferta " + idOfertaCliente + ": no salio por algo pasajero ("
								+ resultado + "). Se puede reenviar.");
					} catch (Exception e) {
						//Que falle el correo no puede tumbar la asignacion, que ya quedo hecha.
						System.out.println("Fallo el correo de la oferta " + idOfertaCliente + ": " + e.toString());
					}
				}
			});
			hilo.setDaemon(true);
			hilo.setName("correo-oferta-" + idOfertaCliente);
			hilo.start();
			return ("Correo de la oferta " + idOfertaCliente + " en camino a " + datos.correoCliente + ".");
		} catch (Exception e) {
			String aviso = "Fallo al armar el correo de la oferta " + idOfertaCliente + ": " + e.toString();
			logger.error(aviso);
			System.out.println(aviso);
			return (aviso);
		}
	}

	/**
	 * Manda el mensaje de texto por Brevo solo si el parametro lo enciende.
	 *
	 * Brevo es pago y quedo apagado a proposito, pero se controla por parametro y no
	 * borrando la llamada, para poderlo retomar sin recompilar.
	 */
	public String notificarOfertaPorSMS(int idOferta) {
		if (ParametrosDAO.retornarValorNumerico(PromocionesCtrl.PARAM_SMS_BREVO) != 1) {
			return ("SMS por Brevo apagado por el parametro " + PromocionesCtrl.PARAM_SMS_BREVO + ".");
		}
		return (this.enviarMensajesOfertaBrevo(idOferta));
	}

	/**
	 * Todas las ofertas con su definicion completa, para la pantalla que las
	 * administra. Incluye las deshabilitadas, a diferencia de obtenerOfertasGrid.
	 */
	public String obtenerOfertasAdministracion()
	{
		ArrayList<Oferta> ofertas = OfertaDAO.obtenerOfertasAdministracion();
		JSONArray listJSON = new JSONArray();
		for (Oferta ofer : ofertas)
		{
			JSONObject cada = new JSONObject();
			cada.put("idoferta", ofer.getIdOferta());
			cada.put("nombreoferta", ofer.getNombreOferta());
			cada.put("idexcepcion", ofer.getIdExcepcion());
			cada.put("nombreexcepcion", ofer.getNombreExcepcion());
			cada.put("codigopromocional", ofer.getCodigoPromocional());
			cada.put("descuentofijoporcentaje", ofer.getDescuentoFijoPorcentaje());
			cada.put("descuentoporcentajefuturo", ofer.getDescuentoPorcentajeFuturo());
			cada.put("descuentofijovalor", ofer.getDescuentoFijoValor());
			cada.put("mensaje1", ofer.getMensaje1());
			cada.put("mensaje2", ofer.getMensaje2());
			cada.put("diascaducidad", ofer.getDiasCaducidad());
			cada.put("tipocaducidad", ofer.getTipoCaducidad());
			cada.put("controlahora", ofer.getControlaHora());
			cada.put("horainicio", ofer.getHoraInicio());
			cada.put("horafin", ofer.getHoraFin());
			cada.put("tipooferta", ofer.getTipoOferta());
			cada.put("fechadesde", ofer.getFechaDesde());
			cada.put("fechahasta", ofer.getFechaHasta());
			cada.put("codigogeneral", ofer.getCodigoGeneral());
			cada.put("contact", ofer.getContact());
			cada.put("redparcial", ofer.getRedParcial());
			cada.put("reintegro", ofer.getReintegro());
			cada.put("habilitado", ofer.getHabilitado());
			cada.put("asignadas", ofer.getAsignadas());
			cada.put("usadas", ofer.getUsadas());
			listJSON.add(cada);
		}
		return (listJSON.toJSONString());
	}
}
