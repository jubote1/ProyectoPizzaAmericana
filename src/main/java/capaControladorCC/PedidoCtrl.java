package capaControladorCC;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UnsupportedEncodingException;
import java.math.BigInteger;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URL;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.net.http.HttpRequest;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.text.DateFormat;
import java.text.DecimalFormat;
import java.text.SimpleDateFormat;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.GregorianCalendar;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.StringTokenizer;
import java.util.TimeZone;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import capaModeloCC.EncuestaServicio;
import capaModeloCC.EncuestaServicio.RespuestaServicio;

import javax.swing.JOptionPane;
import javax.ws.rs.client.Client;
import javax.ws.rs.client.ClientBuilder;
import javax.ws.rs.client.Entity;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;
import okio.Buffer;
import org.apache.http.HttpEntity;
import org.apache.http.HttpResponse;
import org.apache.http.NameValuePair;
import org.apache.http.message.BasicNameValuePair;
import org.apache.http.client.HttpClient;
import org.apache.http.client.config.RequestConfig;
import org.apache.http.client.entity.UrlEncodedFormEntity;
import org.apache.http.client.methods.HttpGet;
import org.apache.http.client.methods.HttpPost;
import org.apache.http.entity.ByteArrayEntity;
import org.apache.http.impl.client.HttpClientBuilder;
import java.nio.charset.StandardCharsets;
import org.apache.http.util.EntityUtils;
import org.json.simple.JSONArray;
import org.json.simple.JSONObject;
import org.json.simple.parser.JSONParser;
import org.json.simple.parser.ParseException;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.gson.Gson;

import capaDAOCC.AdicionDetallePedidoDAO;
import capaDAOCC.ClienteDAO;
import capaDAOCC.DescuentoGeneralDAO;
import capaDAOCC.DetallePedidoDAO;
import capaDAOCC.DomiciliarioPedidoDAO;
import capaDAOCC.EmpleadoEncuestaDAO;
import capaDAOCC.EmpleadoRemotoValeDAO;
import capaDAOCC.EspecialidadDAO;
import capaDAOCC.EstadisticaPromocionDAO;
import capaDAOCC.ExcepcionPrecioDAO;
import capaDAOCC.FormaPagoDAO;
import capaDAOCC.GeneralDAO;
import capaDAOCC.HomologacionProductoRappiDAO;
import capaDAOCC.HomologacionSalesManagoDAO;
import capaDAOCC.HomologacionTiendaTokenDAO;
import capaDAOCC.IntegracionCRMDAO;
import capaDAOCC.IntegracionCRMHomologaAsesorDAO;
import capaDAOCC.CorreoRebotadoDAO;
import capaDAOCC.LogEncuestaServicioDAO;
import capaDAOCC.LogEventoWompiDAO;
import capaDAOCC.LogPedidoVirtualDAO;
import capaDAOCC.LogPedidoVirtualKunoDAO;
import capaDAOCC.MarcacionPedidoDAO;
import capaDAOCC.ParametrosDAO;
import capaDAOCC.PedidoDAO;
import capaDAOCC.PedidoGestionLinkDAO;
import capaDAOCC.PedidoPagoVirtualConsolidadoDAO;
import capaDAOCC.PedidoPagoVirtualDAO;
import capaDAOCC.PedidoPrecioEmpleadoDAO;
import capaDAOCC.PedidoTiendaVirtualDAO;
import capaDAOCC.ProductoDAO;
import capaDAOCC.PromocionDAO;
import capaDAOCC.SaborTipoLiquidoDAO;
import capaDAOCC.SolicitudConciliacionDAO;
import capaDAOCC.SolicitudCumpleDAO;
import capaDAOCC.SolicitudCumpleImagenesDAO;
import capaDAOCC.SolicitudFacturaDAO;
import capaDAOCC.SolicitudFacturaImagenesDAO;
import capaDAOCC.SolicitudPQRSDAO;
import capaDAOCC.TercerizadoDomicilioEventoDAO;
import capaDAOCC.TiempoPedidoDAO;
import capaDAOCC.ConciliacionTiendaDAO;
import capaDAOCC.TiendaDAO;
import capaDAOCC.TmpPedidosPoligonoDAO;
import capaDAOPOS.EmpleadoEventoDAO;
import capaDAOPOS.EmpleadoTemporalDiaDAO;
import capaModeloCC.AdicionTiendaVirtual;
import capaModeloCC.AlertaEntregaDom;
import capaModeloCC.Cliente;
import capaModeloCC.CoberturaRequest;
import capaModeloCC.ComentarioPqrs;
import capaModeloCC.Correo;
import capaModeloCC.CorreoElectronico;
import capaModeloCC.DescuentoGeneral;
import capaModeloCC.DetallePedido;
import capaModeloCC.DetallePedidoAdicion;
import capaModeloCC.DetallePedidoPixel;
import capaModeloCC.DireccionFueraZona;
import capaModeloCC.DomiciliarioPedido;
import capaModeloCC.DomicilioTercerizado;
import capaModeloCC.EncuestaGenerica;
import capaModeloCC.EncuestaGenerica.RespuestaEncuestaGen;
import capaModeloCC.EncuestaPqrs;
import capaModeloCC.EncuestaPqrs.RespuestaEncuestaPqrs;
import capaModeloCC.Especialidad;
import capaModeloCC.Estadistica;
import capaModeloCC.EstadisticaPromocion;
import capaModeloCC.ExcepcionPrecio;
import capaModeloCC.FormaPago;
import capaModeloCC.HomologaGaseosaIncluida;
import capaModeloCC.HomologacionProductoRappi;
import capaModeloCC.HomologacionSalesManago;
import capaModeloCC.HomologacionTiendaToken;
import capaModeloCC.InsertarPedidoPixel;
import capaModeloCC.IntegracionCRM;
import capaModeloCC.LogEventoWompi;
import capaModeloCC.MarcacionPedido;
import capaModeloCC.ModificadorDetallePedido;
import capaModeloCC.NomenclaturaDireccion;
import capaModeloCC.Parametro;
import capaModeloCC.Pedido;
import capaModeloCC.PedidoCanceladoPlataforma;
import capaModeloCC.PedidoMonitoreoPagoVirtual;
import capaModeloCC.PedidoPagoVirtual;
import capaModeloCC.PedidoPlat;
import capaModeloCC.PedidoPlataformaMonitoreo;
import capaModeloCC.PedidoPrecioEmpleado;
import capaModeloCC.Producto;
import capaModeloCC.ProductoIncluido;
import capaModeloCC.Promocion;
import capaModeloCC.Resultado;
import capaModeloCC.ResumenVentaEmpresarial;
import capaModeloCC.SaborLiquido;
import capaModeloCC.SolicitudConciliacion;
import capaModeloCC.SolicitudCumple;
import capaModeloCC.SolicitudFactura;
import capaModeloCC.SolicitudFacturaImagenes;
import capaModeloCC.SolicitudImagenes;
import capaModeloCC.SolicitudPQRSImagenes;
import capaModeloCC.TercerizadoDomicilioEvento;
import capaModeloCC.TiempoPedido;
import capaModeloCC.Tienda;
import capaModeloCC.Ubicacion;
import capaModeloCC.Notificaciones;
import capaModeloPOS.RespFactura;
import capaServicioCC.NotificacionSocket;
import capaControladorPOS.BiometriaCtrl;
import capaControladorPOS.EmpleadoCtrl;
import capaControladorPOS.PedidoCtrl.ValidationResult;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import utilidadesCC.ControladorEnvioCorreo;
import utilidadesCC.PlantillaCorreoLinkPago;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

public class PedidoCtrl {

	boolean cobroVariosDomicilios = false;
	private final String BASE_URL = "http://172.19.0.25:8080/ProyectoPizzaAmericana/";
	private final String FIDELIZACION_SMG_URL = BASE_URL + "FidelizacionSalesManago";
	private final String CONTENT_TYPE = "Content-Type";
	private final String APPLICATION_JSON = "application/json";
	private final String ACCEPT = "Accept";

	public String obtenerEspecialidades(int idExcepcion, int idProducto) {
		JSONArray listJSON = new JSONArray();
		ArrayList<Especialidad> especialidades = PedidoDAO.obtenerEspecialidad(idExcepcion, idProducto);
		for (Especialidad espe : especialidades) {
			JSONObject cadaViajeJSON = new JSONObject();
			cadaViajeJSON.put("idespecialidad", espe.getIdespecialidad());
			cadaViajeJSON.put("nombre", espe.getNombre());
			cadaViajeJSON.put("abreviatura", espe.getAbreviatura());
			listJSON.add(cadaViajeJSON);
		}

		return listJSON.toJSONString();
	}

	public String obtenerNomenclaturaDireccion() {
		JSONArray listJSON = new JSONArray();
		ArrayList<NomenclaturaDireccion> nomenclaturas = PedidoDAO.obtenerNomenclaturaDireccion();
		for (NomenclaturaDireccion nomen : nomenclaturas) {
			JSONObject cadaNomenJSON = new JSONObject();
			cadaNomenJSON.put("idnomenclatura", nomen.getIdnomemclatura());
			cadaNomenJSON.put("nomenclatura", nomen.getNomenclatura());
			listJSON.add(cadaNomenJSON);
		}

		return listJSON.toJSONString();
	}

	public String actualizarEstadoNumeroPedidoPixel(int idpedido, int numPedidoPixel, boolean creaCliente,
			int membercode, int idcliente) {
		JSONArray listJSON = new JSONArray();
		boolean resp = PedidoDAO.actualizarEstadoNumeroPedidoPixel(idpedido, numPedidoPixel);
		JSONObject Respuesta = new JSONObject();
		Respuesta.put("resultado", resp);
		listJSON.add(Respuesta);
		if (creaCliente) {
			PedidoDAO.actualizarClienteMemcode(idcliente, membercode);
		}
		return (listJSON.toJSONString());

	}

	public String obtenerEstadoEnviadoPixel(int idpedido) {
		JSONArray listJSON = new JSONArray();
		int enviadoPixel = PedidoDAO.obtenerEstadoEnviadoPixel(idpedido);
		JSONObject Respuesta = new JSONObject();
		Respuesta.put("enviadopixel", enviadoPixel);
		listJSON.add(Respuesta);
		return (listJSON.toJSONString());

	}

	public String cancelarPedido(int idpedido) {
		JSONArray listJSON = new JSONArray();
		JSONObject Respuesta = new JSONObject();
		boolean resp = PedidoDAO.cancelarPedido(idpedido);
		Respuesta.put("resultado", resp);
		listJSON.add(Respuesta);
		return (listJSON.toJSONString());
	}

	public String actualizarMemcode(int membercode, int idcliente) {
		JSONArray listJSON = new JSONArray();
		JSONObject Respuesta = new JSONObject();
		PedidoDAO.actualizarClienteMemcode(idcliente, membercode);
		Respuesta.put("resultado", "OK");
		listJSON.add(Respuesta);
		return (listJSON.toJSONString());

	}

	public String obtenerTodosProductos() {
		JSONArray listJSON = new JSONArray();
		ArrayList<Producto> otrosProductos = PedidoDAO.obtenerTodosProductos();
		for (Producto produ : otrosProductos) {
			JSONObject cadaProductoJSON = new JSONObject();
			cadaProductoJSON.put("idproducto", produ.getIdProducto());
			cadaProductoJSON.put("idreceta", produ.getIdReceta());
			cadaProductoJSON.put("nombre", produ.getNombre());
			cadaProductoJSON.put("descripcion", produ.getDescripcion());
			cadaProductoJSON.put("impuesto", produ.getImpuesto());
			cadaProductoJSON.put("tipo", produ.getTipo());
			cadaProductoJSON.put("productoasociaadicion", produ.getProductoasociaadicion());
			cadaProductoJSON.put("preciogeneral", produ.getPreciogeneral());
			cadaProductoJSON.put("preciopuntos", produ.getPrecioPuntos());
			cadaProductoJSON.put("incluye_liquido", produ.getIncluye_liquido());
			cadaProductoJSON.put("idtipo_liquido", produ.getIdtipo_liquido());
			cadaProductoJSON.put("manejacantidad", produ.getManejacantidad());
			listJSON.add(cadaProductoJSON);
		}

		return listJSON.toJSONString();
	}

	public String GetProductosTienda(int idtienda) {
		JSONArray listJSON = new JSONArray();
		ArrayList<Producto> otrosProductos = ProductoDAO.GetProductosTienda(idtienda);
		for (Producto produ : otrosProductos) {
			JSONObject cadaProductoJSON = new JSONObject();
			cadaProductoJSON.put("idproducto", produ.getIdProducto());
			cadaProductoJSON.put("idreceta", produ.getIdReceta());
			cadaProductoJSON.put("nombre", produ.getNombre());
			cadaProductoJSON.put("descripcion", produ.getDescripcion());
			cadaProductoJSON.put("impuesto", produ.getImpuesto());
			cadaProductoJSON.put("tipo", produ.getTipo());
			cadaProductoJSON.put("productoasociaadicion", produ.getProductoasociaadicion());
			cadaProductoJSON.put("preciogeneral", produ.getPreciogeneral());
			cadaProductoJSON.put("incluye_liquido", produ.getIncluye_liquido());
			cadaProductoJSON.put("idtipo_liquido", produ.getIdtipo_liquido());
			cadaProductoJSON.put("manejacantidad", produ.getManejacantidad());
			cadaProductoJSON.put("controlaespecialidades", produ.getControlaEspecialidades());
			listJSON.add(cadaProductoJSON);
		}

		return listJSON.toJSONString();
	}

	/**
	 * Método que retorna los productos de una tienda teniendo en cuenta o no
	 * productos de plataforma
	 * 
	 * @param idtienda
	 * @param plataforma
	 * @return
	 */
	public String GetProductosTiendaPlat(int idtienda, String plataforma) {
		JSONArray listJSON = new JSONArray();
		ArrayList<Producto> otrosProductos = ProductoDAO.GetProductosTiendaPlat(idtienda, plataforma);
		for (Producto produ : otrosProductos) {
			JSONObject cadaProductoJSON = new JSONObject();
			cadaProductoJSON.put("idproducto", produ.getIdProducto());
			cadaProductoJSON.put("idreceta", produ.getIdReceta());
			cadaProductoJSON.put("nombre", produ.getNombre());
			cadaProductoJSON.put("descripcion", produ.getDescripcion());
			cadaProductoJSON.put("impuesto", produ.getImpuesto());
			cadaProductoJSON.put("tipo", produ.getTipo());
			cadaProductoJSON.put("productoasociaadicion", produ.getProductoasociaadicion());
			cadaProductoJSON.put("preciogeneral", produ.getPreciogeneral());
			cadaProductoJSON.put("preciopuntos", produ.getPrecioPuntos());
			cadaProductoJSON.put("incluye_liquido", produ.getIncluye_liquido());
			cadaProductoJSON.put("idtipo_liquido", produ.getIdtipo_liquido());
			cadaProductoJSON.put("manejacantidad", produ.getManejacantidad());
			cadaProductoJSON.put("controlaespecialidades", produ.getControlaEspecialidades());
			listJSON.add(cadaProductoJSON);
		}

		return listJSON.toJSONString();
	}

	public String obtenerHomologacionGaseosaIncluida() {
		JSONArray listJSON = new JSONArray();
		ArrayList<HomologaGaseosaIncluida> gaseosaHomologada = PedidoDAO.obtenerHomologacionGaseosaIncluida();
		for (HomologaGaseosaIncluida homologa : gaseosaHomologada) {
			JSONObject cadaGaseosaJSON = new JSONObject();
			cadaGaseosaJSON.put("idtienda", homologa.getIdtienda());
			cadaGaseosaJSON.put("idsabortipoliquido", homologa.getIdsabortipoliquido());
			listJSON.add(cadaGaseosaJSON);
		}

		return listJSON.toJSONString();
	}

	/**
	 * Método que se encarga de retornar las gaseosas como producto homologada para
	 * cada tienda
	 * 
	 * @return
	 */
	public String obtenerHomologacionProductoGaseosa(int idtienda) {
		JSONArray listJSON = new JSONArray();
		ArrayList<HomologaGaseosaIncluida> gaseosaHomologada = PedidoDAO.obtenerHomologacionProductoGaseosa(idtienda);
		for (HomologaGaseosaIncluida homologa : gaseosaHomologada) {
			JSONObject cadaGaseosaJSON = new JSONObject();
			cadaGaseosaJSON.put("idtienda", homologa.getIdtienda());
			cadaGaseosaJSON.put("idproducto", homologa.getIdsabortipoliquido());
			cadaGaseosaJSON.put("nombre", homologa.getNombre());
			cadaGaseosaJSON.put("preciogeneral", homologa.getPrecioGeneral());
			listJSON.add(cadaGaseosaJSON);
		}

		return listJSON.toJSONString();
	}

	/**
	 * Método en la capa controladora que se encarga de invocar a la capa DAO y
	 * obtener todos los productos incluidos posteriormente los formatea en el JSON
	 * y se los envía al servicio para ser retornados
	 * 
	 * @return Retorna un String en formato JSON con los productos incluidos
	 *         parametrizados en el sistema.
	 */
	public String obtenerProductosIncluidos() {
		JSONArray listJSON = new JSONArray();
		ArrayList<ProductoIncluido> productosIncluidos = PedidoDAO.obtenerProductosIncluidos();
		for (ProductoIncluido produ : productosIncluidos) {
			JSONObject cadaProductoJSON = new JSONObject();
			cadaProductoJSON.put("idproductoincluido", produ.getIdproductoincluido());
			cadaProductoJSON.put("idproductopadre", produ.getIdproductopadre());
			cadaProductoJSON.put("idproductohijo", produ.getIdproductohijo());
			cadaProductoJSON.put("cantidad", produ.getCantidad());
			cadaProductoJSON.put("nombre", produ.getNombre());
			cadaProductoJSON.put("preciogeneral", produ.getPreciogeneral());
			listJSON.add(cadaProductoJSON);
		}

		return listJSON.toJSONString();
	}

	public String InsertarEncabezadoPedido(String tienda, int idcliente, String fechaPedido, String user,
			String esProgramado, String programado, int idTipoPedido) {
		int idtienda = TiendaDAO.obteneridTienda(tienda);
		JSONArray listJSON = new JSONArray();
		int resultado = 0;
		if (idcliente != 0) {
			resultado = PedidoDAO.InsertarEncabezadoPedido(idtienda, idcliente, fechaPedido, user, esProgramado,
					programado, idTipoPedido);
		}
		JSONObject Respuesta = new JSONObject();
		Respuesta.put("idpedido", resultado);
		Respuesta.put("idcliente", idcliente);
		Respuesta.put("idestadopedido", "1");
		Respuesta.put("descripcionestadopedido", "En curso");
		listJSON.add(Respuesta);
		return (listJSON.toJSONString());
	}

	public String InsertarDetallePedido(int idproducto, int idpedido, double cantidad, String especialidad1,
			String especialidad2, double valorunitario, double valortotal, String adicion, String observacion,
			int idsabortipoliquido, int idexcepcion, String modespecialidad1, String modespecialidad2) {
		JSONArray listJSON = new JSONArray();
		// int idespecialidad1 = PedidoDAO.obtenerIdEspecialidad(especialidad1);
		// int idespecialidad2 = PedidoDAO.obtenerIdEspecialidad(especialidad2);
		int idespecialidad1;
		int idespecialidad2;
		try {
			idespecialidad1 = Integer.parseInt(especialidad1);
		} catch (Exception e) {
			idespecialidad1 = 0;
		}
		try {
			idespecialidad2 = Integer.parseInt(especialidad2);
		} catch (Exception e) {
			idespecialidad2 = 0;
		}
		DetallePedido detPedido = new DetallePedido(idproducto, idpedido, cantidad, idespecialidad1, idespecialidad2,
				valorunitario, valortotal, adicion, observacion, idsabortipoliquido, idexcepcion, modespecialidad1,
				modespecialidad2);
		int iddetallepedido = PedidoDAO.InsertarDetallePedido(detPedido);
		JSONObject Respuesta = new JSONObject();
		Respuesta.put("iddetallepedido", iddetallepedido);
		listJSON.add(Respuesta);
		return (listJSON.toJSONString());
	}

	public String InsertarDetalleAdicion(int iddetallepedidopadre, int iddetallepedidoadicion, int idespecialidad1,
			int idespecialidad2, double cantidad1, double cantidad2) {
		JSONArray listJSON = new JSONArray();
		DetallePedidoAdicion detPedidoAdicion = new DetallePedidoAdicion(iddetallepedidopadre, iddetallepedidoadicion,
				idespecialidad1, idespecialidad2, cantidad1, cantidad2);
		int idadicion = PedidoDAO.InsertarDetalleAdicion(detPedidoAdicion);
		JSONObject Respuesta = new JSONObject();
		Respuesta.put("idadicion", idadicion);
		listJSON.add(Respuesta);
		return (listJSON.toJSONString());
	}

	public String InsertarModificadorDetallePedido(int iddetallepedidopadre, int idproductoespecialidad1,
			int idproductoespecialidad2, double cantidad, int iddetallepedido) {
		JSONArray listJSON = new JSONArray();
		ModificadorDetallePedido modDetPedido = new ModificadorDetallePedido(0, iddetallepedidopadre,
				idproductoespecialidad1, idproductoespecialidad2, cantidad, iddetallepedido);
		int idmodificador = PedidoDAO.InsertarModificadorDetallePedido(modDetPedido);
		JSONObject Respuesta = new JSONObject();
		Respuesta.put("idmodificador", idmodificador);
		listJSON.add(Respuesta);
		return (listJSON.toJSONString());
	}

	public String InsertarMarcacionPedido(MarcacionPedido marPedido) {
		MarcacionPedidoDAO.InsertarMarcacionPedido(marPedido);
		JSONArray listJSON = new JSONArray();
		JSONObject Respuesta = new JSONObject();
		Respuesta.put("resultado", "OK");
		listJSON.add(Respuesta);
		return (listJSON.toJSONString());
	}

	public String obtenerTodosExcepciones() {
		JSONArray listJSON = new JSONArray();
		ArrayList<ExcepcionPrecio> excepcionesPrecio = ExcepcionPrecioDAO.obtenerExcepcionesPrecio();
		for (ExcepcionPrecio exc : excepcionesPrecio) {
			JSONObject cadaExcepcionJSON = new JSONObject();
			cadaExcepcionJSON.put("idexcepcion", exc.getIdExcepcion());
			cadaExcepcionJSON.put("idproducto", exc.getIdProducto());
			cadaExcepcionJSON.put("precio", exc.getPrecio());
			cadaExcepcionJSON.put("descripcion", exc.getDescripcion());
			cadaExcepcionJSON.put("controlacantidadingredientes", exc.getControlaCantidadIngredientes());
			cadaExcepcionJSON.put("cantidadingredientes", exc.getCantidadIngrediantes());
			cadaExcepcionJSON.put("partiradiciones", exc.getPartiradiciones());
			cadaExcepcionJSON.put("horainicial", exc.getHoraInicial());
			cadaExcepcionJSON.put("horafinal", exc.getHoraFinal());
			cadaExcepcionJSON.put("lunes", exc.getLunes());
			cadaExcepcionJSON.put("martes", exc.getMartes());
			cadaExcepcionJSON.put("miercoles", exc.getMiercoles());
			cadaExcepcionJSON.put("jueves", exc.getJueves());
			cadaExcepcionJSON.put("viernes", exc.getViernes());
			cadaExcepcionJSON.put("sabado", exc.getSabado());
			cadaExcepcionJSON.put("domingo", exc.getDomingo());
			cadaExcepcionJSON.put("controlaespecialidades", exc.getControlaEspecialidades());
			cadaExcepcionJSON.put("ofertaabierta", exc.getOfertaAbierta());
			cadaExcepcionJSON.put("manejaoferta", exc.getManejaOferta());
			cadaExcepcionJSON.put("idproductodepende", exc.getIdProductoDepende());
			cadaExcepcionJSON.put("preciopuntos", exc.getPrecioPuntos());
			listJSON.add(cadaExcepcionJSON);
		}

		return listJSON.toJSONString();
	}

	public String obtenerAdicionProductos() {
		JSONArray listJSON = new JSONArray();
		ArrayList<Producto> adicionProductos = PedidoDAO.obtenerAdicionProductos();
		for (Producto produ : adicionProductos) {
			JSONObject cadaProductoJSON = new JSONObject();
			cadaProductoJSON.put("idproducto", produ.getIdProducto());
			cadaProductoJSON.put("idreceta", produ.getIdReceta());
			cadaProductoJSON.put("nombre", produ.getNombre());
			cadaProductoJSON.put("descripcion", produ.getDescripcion());
			cadaProductoJSON.put("impuesto", produ.getImpuesto());
			cadaProductoJSON.put("tipo", produ.getTipo());
			cadaProductoJSON.put("preciogeneral", produ.getPreciogeneral());
			listJSON.add(cadaProductoJSON);
		}

		return listJSON.toJSONString();
	}

	public String ObtenerSaboresLiquidoProducto(int idProdu, int idtienda) {
		JSONArray listJSON = new JSONArray();
		ArrayList<SaborLiquido> saboresLiquidos = PedidoDAO.ObtenerSaboresLiquidoProducto(idProdu, idtienda);
		for (SaborLiquido sabor : saboresLiquidos) {
			JSONObject cadaSaborJSON = new JSONObject();
			cadaSaborJSON.put("idSaborTipoLiquido", sabor.getIdSaborTipoLiquido());
			cadaSaborJSON.put("descripcionSabor", sabor.getDescripcionSabor());
			cadaSaborJSON.put("idLiquido", sabor.getIdLiquido());
			cadaSaborJSON.put("descripcionLiquido", sabor.getDescripcionLiquido());
			cadaSaborJSON.put("idProducto", sabor.getIdProducto());
			cadaSaborJSON.put("nombreProducto", sabor.getNombreProducto());
			cadaSaborJSON.put("valorAdicional", sabor.getValorAdicional());
			listJSON.add(cadaSaborJSON);
		}
		return listJSON.toJSONString();
	}

	public String ObtenerSaboresLiquidoExcepcion(int idExcep, int idtienda) {
		JSONArray listJSON = new JSONArray();
		ArrayList<SaborLiquido> saboresLiquidos = PedidoDAO.ObtenerSaboresLiquidoExcepcion(idExcep, idtienda);
		for (SaborLiquido sabor : saboresLiquidos) {
			JSONObject cadaSaborJSON = new JSONObject();
			cadaSaborJSON.put("idSaborTipoLiquido", sabor.getIdSaborTipoLiquido());
			cadaSaborJSON.put("descripcionSabor", sabor.getDescripcionSabor());
			cadaSaborJSON.put("idLiquido", sabor.getIdLiquido());
			cadaSaborJSON.put("descripcionLiquido", sabor.getDescripcionLiquido());
			cadaSaborJSON.put("idExcepcion", sabor.getIdExcepcion());
			cadaSaborJSON.put("descripcionExcepcion", sabor.getDescripcionExcepcion());
			cadaSaborJSON.put("valorAdicional", sabor.getValorAdicional());
			listJSON.add(cadaSaborJSON);
		}
		return listJSON.toJSONString();
	}

	/**
	 * Método que se encarga de realizar las acciones para finalizar el pedido en el
	 * sistema de Contact Center, secuencialmente se finaliza el pedido en la BD de
	 * contact center, se totaliza el valor del pedido y se cambia el estado del
	 * pedido, adicionalmente se forma un json con la informaciónd del pedido, con
	 * la cual se invocará el servicio de tienda con los datos necesarios del
	 * pedido.
	 * 
	 * @param idpedido
	 * @param idformapago
	 * @param valorformapago
	 * @param valortotal
	 * @param idcliente
	 * @param insertado
	 * @param tiempopedido
	 * @return Se retorna un string en formato JSON con todos los valores que se
	 *         pasarán al servicio tienda para la creación del pedido en la tienda.
	 */
	/**
	 * La respuesta cuando NO se deja mandar el pedido a la tienda.
	 *
	 * Sale con la misma forma que la respuesta buena -un arreglo con un objeto-
	 * porque las ocho pantallas hacen data[0] sin preguntar, y cambiarles la
	 * forma las dejaria reventando en vez de mostrando el motivo.
	 *
	 * Va SIN el campo url a proposito: si una pantalla vieja no llegara a mirar
	 * el campo bloqueado, se queda sin a donde mandar y el pedido no se duplica
	 * igual. El control no depende de que las ocho esten al dia.
	 */
	@SuppressWarnings("unchecked")
	private String respuestaEnvioBloqueado(capaDAOCC.EnvioTiendaDAO.Turno turno) {
		JSONArray lista = new JSONArray();
		JSONObject o = new JSONObject();
		o.put("bloqueado", true);
		o.put("motivo", turno.motivo);
		o.put("mensaje", turno.mensaje);
		o.put("numpedidotienda", turno.numeroTienda);
		lista.add(o);
		org.apache.log4j.Logger.getLogger("log_file").info("Envio a tienda bloqueado: "
				+ turno.motivo + " - " + turno.mensaje);
		return (lista.toJSONString());
	}

	/**
	 * Le dice a la pantalla que este reenvio necesita que el asesor explique por que.
	 *
	 * Viaja con `bloqueado` ademas de `requiereexplicacion` a proposito: las pantallas
	 * que todavia no sepan preguntar leen `bloqueado`, muestran el mensaje y se
	 * detienen, en vez de seguir derecho con una respuesta que no entienden y mandarle
	 * a la tienda un pedido sin pago. Mismo formato que respuestaEnvioBloqueado.
	 */
	private String respuestaExplicacionRequerida(int idpedido) {
		JSONArray lista = new JSONArray();
		JSONObject o = new JSONObject();
		o.put("bloqueado", true);
		o.put("requiereexplicacion", true);
		o.put("motivo", "SIN_EXPLICACION");
		o.put("mensaje", capaDAOCC.PedidoReenvioDAO.MENSAJE_EXPLICACION);
		o.put("idpedido", idpedido);
		lista.add(o);
		org.apache.log4j.Logger.getLogger("log_file").info(
				"Reenvio detenido por falta de explicacion, pedido " + idpedido);
		return (lista.toJSONString());
	}

	@SuppressWarnings("unchecked")
	private String respuestaBloqueoReemplazo(String mensaje) {
		JSONArray lista = new JSONArray();
		JSONObject o = new JSONObject();
		o.put("bloqueado", true);
		o.put("motivo", "REEMPLAZO_INVALIDO");
		o.put("mensaje", mensaje != null ? mensaje : "No fue posible validar el reemplazo de pago virtual.");
		lista.add(o);
		return (lista.toJSONString());
	}

	public String FinalizarPedido(int idpedido, int idformapago, double valorformapago, double valortotal,
			int idcliente, int insertado, double tiempopedido, String validaDir, double descuento,
			String motivoDescuento, String esProgramado, String programado) {
		return FinalizarPedido(idpedido, idformapago, valorformapago, valortotal, idcliente, insertado, tiempopedido,
				validaDir, descuento, motivoDescuento, esProgramado, programado, 0, "", "");
	}

	@SuppressWarnings("unchecked")
	public String FinalizarPedido(int idpedido, int idformapago, double valorformapago, double valortotal,
			int idcliente, int insertado, double tiempopedido, String validaDir, double descuento,
			String motivoDescuento, String esProgramado, String programado, int idPedidoOrigenPago,
			String motivoReemplazo, String usuarioSesion) {
		Tienda tiendaPre = PedidoDAO.obtenerTiendaPedido(idpedido);
		capaDAOCC.ReemplazoPagoVirtualDAO.ResultadoValidacion valReemplazo = null;
		if (idPedidoOrigenPago > 0) {
			int idFormaTiendaPre = PedidoDAO.obtenerFormaPagoHomologadaTienda(
					tiendaPre != null ? tiendaPre.getIdTienda() : 0, idformapago);
			if (idFormaTiendaPre != capaDAOCC.PedidoReenvioDAO.FORMA_PAGO_VIRTUAL) {
				return respuestaBloqueoReemplazo(
						"El reemplazo de pago virtual solo aplica cuando la forma de pago es Pago Virtual.");
			}
			double montoValidar = valortotal > 0 ? valortotal : PedidoDAO.obtenerTotalPedido(idpedido);
			valReemplazo = capaDAOCC.ReemplazoPagoVirtualDAO.validarOrigen(
					null, idPedidoOrigenPago, montoValidar, idpedido);
			if (!valReemplazo.valido) {
				return respuestaBloqueoReemplazo(valReemplazo.mensaje);
			}
		}

		//EL TURNO VA PRIMERO QUE TODO. Ver EnvioTiendaDAO: si otro ya esta
		//mandando este pedido, o si la tienda ya lo tiene con numero, aqui se
		//corta y no se arma nada. Es el unico paso por donde pasan las ocho
		//pantallas con boton de reenviar y los tres procesos de Servicios.
		capaDAOCC.EnvioTiendaDAO.Turno turno = capaDAOCC.EnvioTiendaDAO.tomarTurno(idpedido);
		if (!turno.permitido) {
			return (respuestaEnvioBloqueado(turno));
		}
		Tienda tienda = tiendaPre != null && tiendaPre.getIdTienda() > 0
				? tiendaPre
				: PedidoDAO.obtenerTiendaPedido(idpedido);
		String tiendaPixel = tienda.getUrl();
		// Capturamos el parámetro de para que POS irá el destino del pedido, con base
		// en esto se formará la información para enviar
		int pos = tienda.getPos();
		String jsonMotorNuevo = generarJsonMotorNuevoSiAplica(idpedido, idcliente, tiempopedido, descuento,
				motivoDescuento, tienda, "");
		if (jsonMotorNuevo != null) {
			return jsonMotorNuevo;
		}
		// Validamos si el Pos es igual a 2 el envío será para PIXEL, en caso contrario
		// será para POS Pizza Americana
		InsertarPedidoPixel pedidoPixel = new InsertarPedidoPixel();
		if (pos == 2) {
			pedidoPixel = PedidoDAO.finalizarPedido(idpedido, idformapago, valorformapago, valortotal, idcliente,
					insertado, tiempopedido);
		} else if (pos == 1) {
			pedidoPixel = PedidoDAO.finalizarPedidoPOSPM(idpedido, idformapago, valorformapago, valortotal, idcliente,
					insertado, tiempopedido, descuento, esProgramado, programado);
		}
		if (valReemplazo != null) {
			try {
				String usrReg = (usuarioSesion != null && !usuarioSesion.trim().isEmpty())
						? usuarioSesion.trim()
						: "CONTACT";
				double montoFinal = valortotal > 0 ? valortotal : valReemplazo.valorOrigen;
				capaDAOCC.ReemplazoPagoVirtualDAO.registrarYAplicarReemplazo(
						null, idpedido, tienda.getIdTienda(), tienda.getNombreTienda(), montoFinal,
						valReemplazo, motivoReemplazo, usrReg, true, true);
			} catch (Exception exReemp) {
				return respuestaBloqueoReemplazo(
						"No fue posible registrar el reemplazo de pago virtual: " + exReemp.getMessage());
			}
		}
		JSONArray listJSON = new JSONArray();
		JSONArray listJSONCliente = new JSONArray();
		JSONObject respuesta = new JSONObject();
		respuesta.put("idpedido", idpedido);
		respuesta.put("valortotal", valortotal);
		respuesta.put("descuento", descuento);
		respuesta.put("motivodescuento", motivoDescuento);
		respuesta.put("insertado", "true");
		respuesta.put("url", tiendaPixel);
		respuesta.put("dsntienda", pedidoPixel.getDsnTienda());
		respuesta.put("memcode", pedidoPixel.getMemcode());
		respuesta.put("indicadoract", pedidoPixel.getIndicadorAct());
		respuesta.put("valorformapago", pedidoPixel.getValorformapago());
		respuesta.put("idformapagotienda", pedidoPixel.getIdformapagotienda());
		respuesta.put("pos", pos);
		if (valReemplazo != null) {
			respuesta.put("pagoVirtualReemplazado", true);
			respuesta.put("idPedidoOrigen", valReemplazo.idPedidoOrigen);
			respuesta.put("tiendaOrigenReemplazo", valReemplazo.nombreTiendaOrigen);
			respuesta.put("idLink", valReemplazo.idLinkOrigen);
		}
		respuesta.put("usuariopedido", "CONTACT");
		respuesta.put("tiempopedido", tiempopedido);
		respuesta.put("origen", pedidoPixel.getOrigen());
		respuesta.put("programado", pedidoPixel.getProgramado());
		respuesta.put("horaprogramado", pedidoPixel.getHoraProgramado());
		respuesta.put("idtipopedido", pedidoPixel.getIdTipoPedido());
		// Tomamos la información de Domicilio Tercerizado
		DomicilioTercerizado infoDomTerce = PedidoDAO.obtenerInfoDomTercerizadoPedido(idpedido);
		respuesta.put("domiciliotercerizado", infoDomTerce.getDomicilioTercerizado());
		respuesta.put("empresatercerizada", infoDomTerce.getEmpresaTercerizada());
		// Tomamos la información de la marcación del pedido
		MarcacionPedido marPedido = MarcacionPedidoDAO.obtenerMarcacionPedido(idpedido);
		if (marPedido.getMarketplace().equals(new String(""))) {
			respuesta.put("plataforma", marPedido.getNombreMarcacion());
			respuesta.put("idpedidoalt", marPedido.getObservacion());
		} else if (marPedido.getMarketplace().equals(new String("S"))) {
			respuesta.put("plataforma", marPedido.getNombreMarcacion() + " DOMI-Prop");
			respuesta.put("idpedidoalt", marPedido.getObservacion());
		} else if (marPedido.getMarketplace().equals(new String("N"))) {
			respuesta.put("plataforma", marPedido.getNombreMarcacion() + " DOMI-Plat");
			respuesta.put("idpedidoalt", marPedido.getObservacion());
		}

		ArrayList<DetallePedidoPixel> detPedPOS = new ArrayList();
		detPedPOS = pedidoPixel.getEnvioPixel();
		// Se realiza un ciclo For para obtener y formatear en json cada uno de los
		// detalles pedidos
		int contador = 1;
		// Validamos si que pos es para saber que datos enviamos
		if (pos == 2) {
			for (DetallePedidoPixel detPed : detPedPOS) {

				respuesta.put("idproductoext" + contador, detPed.getIdproductoext());
				respuesta.put("cantidad" + contador, detPed.getCantidad());
				respuesta.put("valor" + contador, (detPed.getValor() / detPed.getCantidad()));
				// System.out.println("idproductoext " + detPed.getIdproductoext() + " cantidad
				// " + detPed.getCantidad() );
				contador++;

			}
		} else if (pos == 1) {
			for (DetallePedidoPixel detPed : detPedPOS) {

				respuesta.put("idproductoext" + contador, detPed.getIdproductoext());
				respuesta.put("cantidad" + contador, detPed.getCantidad());
				respuesta.put("esmaster" + contador, detPed.isEsMaster());
				respuesta.put("idmaster" + contador, detPed.getIdMaster());
				respuesta.put("idmodificador" + contador, detPed.getIdModificador());
				respuesta.put("iddetalle" + contador, detPed.getIdDetallePedido());
				respuesta.put("valor" + contador, (detPed.getValor() / detPed.getCantidad()));
				// System.out.println("idproductoext " + detPed.getIdproductoext() + " cantidad
				// " + detPed.getCantidad() + " iddetalle " + detPed.getIdDetallePedido());
				contador++;

			}
		}
		contador--;
		respuesta.put("cantidaditempedido", contador);
		JSONObject clienteJSON = new JSONObject();
		// El objeto cliente del cual se extraen cada uno de los parámetros y se
		// formatea en JSON.
		String apellidosTemp = pedidoPixel.getCliente().getApellidos();
		if (apellidosTemp == null) {
			apellidosTemp = "";
		}
		clienteJSON.put("apellidos", apellidosTemp);
		String nombresTemp = pedidoPixel.getCliente().getNombres();
		if (nombresTemp == null) {
			nombresTemp = "";
		}
		clienteJSON.put("nombres", nombresTemp);
		clienteJSON.put("nombrecompania", pedidoPixel.getCliente().getNombreCompania());
		if (validaDir.equals(new String("S"))) {
			clienteJSON.put("direccion",
					pedidoPixel.getCliente().getNomenclatura() + " " + pedidoPixel.getCliente().getNumNomenclatura()
							+ " # " + pedidoPixel.getCliente().getNumNomenclatura2() + " - "
							+ pedidoPixel.getCliente().getNum3());
		} else {
			clienteJSON.put("direccion", pedidoPixel.getCliente().getDireccion());
		}
		clienteJSON.put("telefono", pedidoPixel.getCliente().getTelefono());
		clienteJSON.put("idcliente", pedidoPixel.getCliente().getIdcliente());
		clienteJSON.put("memcode", pedidoPixel.getCliente().getMemcode());
		clienteJSON.put("zonadireccion", pedidoPixel.getCliente().getZonaDireccion());
		String obsCliFin = pedidoPixel.getCliente().getObservacion();
		if (valReemplazo != null) {
			obsCliFin = ("[PAGO VIRTUAL HEREDADO PEDIDO #" + valReemplazo.idPedidoOrigen
					+ " (" + valReemplazo.nombreTiendaOrigen + ")] "
					+ (obsCliFin != null ? obsCliFin : "")).trim();
		}
		clienteJSON.put("observacion", obsCliFin);
		clienteJSON.put("memcode", pedidoPixel.getCliente().getMemcode());
		clienteJSON.put("idnomenclatura", pedidoPixel.getCliente().getIdnomenclatura());
		clienteJSON.put("nomenclatura", pedidoPixel.getCliente().getNomenclatura());
		clienteJSON.put("numnomenclatura", pedidoPixel.getCliente().getNumNomenclatura());
		clienteJSON.put("numnomenclatura2", pedidoPixel.getCliente().getNumNomenclatura2());
		clienteJSON.put("num3", pedidoPixel.getCliente().getNum3());
		clienteJSON.put("municipio", pedidoPixel.getCliente().getMunicipio());
		clienteJSON.put("idmunicipio", pedidoPixel.getCliente().getIdMunicipio());
		clienteJSON.put("latitud", pedidoPixel.getCliente().getLatitud());
		clienteJSON.put("longitud", pedidoPixel.getCliente().getLontitud());
		clienteJSON.put("distanciatienda", pedidoPixel.getCliente().getDistanciaTienda());
		clienteJSON.put("telefonocelular", pedidoPixel.getCliente().getTelefonoCelular());
		clienteJSON.put("email", pedidoPixel.getCliente().getEmail());
		clienteJSON.put("politicadatos", pedidoPixel.getCliente().getPoliticaDatos());
		clienteJSON.put("emailfact", pedidoPixel.getCliente().getEmailFacturacion());
		clienteJSON.put("clientesiniden", pedidoPixel.getCliente().getClienteSinIden());
		clienteJSON.put("idtipopersona", pedidoPixel.getCliente().getIdTipoPersona());
		clienteJSON.put("identificacion", pedidoPixel.getCliente().getIdentificacion());
		listJSONCliente.add(clienteJSON);
		respuesta.put("cliente", listJSONCliente.toString());
		listJSON.add(respuesta);
		// En este punto intervenimos para hacer el envío y validación en SalesManago
		String correo = pedidoPixel.getCliente().getEmail();
		if (correo == null) {
			correo = "";
		}
		if (!correo.equals(new String("")) && !correo.equals(new String("integration@rappi.com"))) {
			notificarEventoExternoSalesManago(correo, idpedido, pedidoPixel.getOrigen());
		}
		String respuestaJson = listJSON.toJSONString();
		PedidoDAO.actualizarJSONPedido(idpedido, respuestaJson, "");

		// Auditoria en sombra Nuevo Motor solo para pedidos propios de Contact Center (origen 'C')
		if ("C".equalsIgnoreCase(pedidoPixel.getOrigen())) {
			try {
				capaControladorCC.motor.EnrutadorCanalesMotor.auditarContactCenterParalelo(
						idpedido, tienda.getIdTienda(), valortotal, pedidoPixel.getIdTipoPedido(), detPedPOS,
						descuento, motivoDescuento);
			} catch (Throwable t) {
				// Jamas bloquear la finalizacion del pedido
			}
		}

		return (respuestaJson);
	}

	public double FinalizarPedidoTiendaVirtual(int idpedido, int idformapago, int idcliente, double tiempopedido,
			String validaDir, double descuento, String motivoDescuento, double valorFormaPago, String esProgramado,
			String horaProgramado, int idEstadoPedido) {

		InsertarPedidoPixel pedidoPixel = new InsertarPedidoPixel();
		double totalPedido = PedidoDAO.finalizarPedidoPOSPMTiendaVirtual(idpedido, idformapago, idcliente, tiempopedido,
				descuento, valorFormaPago, esProgramado, horaProgramado, idEstadoPedido);
		return (totalPedido);
	}

	/**
	 * Método que se encarga de finalizar un pedido en el modo reenvío, teniendo en
	 * cuenta que la información del pedido en el sistema contact center ya fue
	 * confirmado pero faltaría confirmarlo en el sistema de la tienda
	 * 
	 * @param idpedido
	 * @param idformapago
	 * @param valorformapago
	 * @param valortotal
	 * @param idcliente
	 * @param insertado
	 * @return
	 */
	public String FinalizarPedidoReenvio(int idpedido, int idformapago, double valorformapago, double valortotal,
			int idcliente, int insertado, double tiempoPedido, String userReenvio, boolean enviarTienda) {
		return (FinalizarPedidoReenvio(idpedido, idformapago, valorformapago, valortotal, idcliente, insertado,
				tiempoPedido, userReenvio, enviarTienda, ""));
	}

	public String FinalizarPedidoReenvio(int idpedido, int idformapago, double valorformapago, double valortotal,
			int idcliente, int insertado, double tiempoPedido, String userReenvio, boolean enviarTienda,
			String explicacion) {
		return FinalizarPedidoReenvio(idpedido, idformapago, valorformapago, valortotal, idcliente, insertado,
				tiempoPedido, userReenvio, enviarTienda, explicacion, 0, "");
	}

	@SuppressWarnings("unchecked")
	public String FinalizarPedidoReenvio(int idpedido, int idformapago, double valorformapago, double valortotal,
			int idcliente, int insertado, double tiempoPedido, String userReenvio, boolean enviarTienda,
			String explicacion, int idPedidoOrigenPago, String motivoReemplazo) {

		//LA EXPLICACION VA ANTES QUE TODO, incluso antes del turno: si el pedido no
		//va a salir, no tiene sentido apartarlo ni armar nada.
		//
		//Se exige solo cuando el pedido va A LA TIENDA, con forma de pago VIRTUAL y
		//SIN pago registrado: es el unico caso en que la cocina produce sin que
		//exista el dinero. Medido del 1-sep al 28-nov: 112 pedidos asi por
		//$7.211.430, y 109 de ellos sin un solo evento en log_evento_wompi, cerrados
		//igual en la tienda como PAG-VIRTUAL. Antes esto solo mandaba un correo a un
		//Gmail personal que disparaba en el 93,6% de los reenvios y que nadie leia.
		capaDAOCC.PedidoReenvioDAO.Estado estadoReenvio = capaDAOCC.PedidoReenvioDAO.obtenerEstado(idpedido);
		int idFormaPagoTienda = PedidoDAO.obtenerFormaPagoHomologadaTienda(estadoReenvio.idTienda, idformapago);
		capaDAOCC.ReemplazoPagoVirtualDAO.ResultadoValidacion valReemplazo = null;
		if (idPedidoOrigenPago > 0) {
			if (!enviarTienda || idFormaPagoTienda != capaDAOCC.PedidoReenvioDAO.FORMA_PAGO_VIRTUAL) {
				return respuestaBloqueoReemplazo(
						"El reemplazo de pago virtual solo aplica al enviar a tienda con forma de pago Pago Virtual.");
			}
			if (estadoReenvio.pagado) {
				return respuestaBloqueoReemplazo(
						"Este pedido ya registra pago virtual aprobado y no requiere reemplazo.");
			}
			double montoValidar = estadoReenvio.valor > 0 ? estadoReenvio.valor : valortotal;
			valReemplazo = capaDAOCC.ReemplazoPagoVirtualDAO.validarOrigen(
					null, idPedidoOrigenPago, montoValidar, idpedido);
			if (!valReemplazo.valido) {
				return respuestaBloqueoReemplazo(valReemplazo.mensaje);
			}
			if (explicacion == null || explicacion.trim().isEmpty()) {
				String mot = (motivoReemplazo != null && !motivoReemplazo.trim().isEmpty())
						? motivoReemplazo.trim()
						: "Tienda errada";
				explicacion = "PAGO VIRTUAL HEREDADO PEDIDO #" + idPedidoOrigenPago + " ("
						+ valReemplazo.nombreTiendaOrigen + ") - " + mot;
			}
		} else if (capaDAOCC.PedidoReenvioDAO.exigeExplicacion(estadoReenvio, enviarTienda, idFormaPagoTienda)
				&& (explicacion == null || explicacion.trim().isEmpty())) {
			return (respuestaExplicacionRequerida(idpedido));
		}

		//Solo se pide turno cuando de verdad se va a mandar a la tienda.
		//Con enviarTienda en false esto solo finaliza el pedido en el central y
		//no hay nada que duplicar; bloquearlo ahi seria impedir algo que nunca
		//fue el problema.
		if (enviarTienda) {
			capaDAOCC.EnvioTiendaDAO.Turno turno = capaDAOCC.EnvioTiendaDAO.tomarTurno(idpedido);
			if (!turno.permitido) {
				return (respuestaEnvioBloqueado(turno));
			}
		}

		if (valReemplazo != null) {
			try {
				utilidadesCC.LinkPagoWompi.desactivarLinksDelPedido(idpedido);
				java.sql.Connection conTmp = null;
				String nomTiendaDest = "";
				try {
					conTmp = new conexionCC.ConexionBaseDatos().obtenerConexionBDPrincipal();
					nomTiendaDest = capaDAOCC.ReemplazoPagoVirtualDAO.obtenerNombreTienda(
							conTmp, estadoReenvio.idTienda);
					double montoFinal = estadoReenvio.valor > 0 ? estadoReenvio.valor : valortotal;
					capaDAOCC.ReemplazoPagoVirtualDAO.registrarYAplicarReemplazo(
							conTmp, idpedido, estadoReenvio.idTienda, nomTiendaDest, montoFinal,
							valReemplazo, motivoReemplazo, userReenvio, false, true);
				} finally {
					if (conTmp != null) {
						try {
							conTmp.close();
						} catch (Exception ignorada) {
						}
					}
				}
				estadoReenvio.pagado = true;
				estadoReenvio.idLink = valReemplazo.idLinkOrigen;
			} catch (Exception exReemp) {
				return respuestaBloqueoReemplazo(
						"No fue posible aplicar el reemplazo de pago virtual: " + exReemp.getMessage());
			}
		}

		//La bitacora se escribe cuando el reenvio ya va en serio. Queda TODO reenvio,
		//no solo el que pide explicacion, para poder medir cuantos hay y quien los
		//hace: `pedido.usuarioreenvio` es una sola columna que se sobrescribe y no
		//sirve para eso.
		capaDAOCC.PedidoReenvioDAO.registrar(idpedido, estadoReenvio, userReenvio, enviarTienda,
				idFormaPagoTienda, explicacion);

		Tienda tienda = PedidoDAO.obtenerTiendaPedido(idpedido);
		// Hacemos una validación si el tiempo llegó en cero
		if (tiempoPedido == 0) {
			tiempoPedido = (double) TiempoPedidoDAO.retornarTiempoPedidoTienda(tienda.getIdTienda(), "CALL_CENTER");
		}
		String tiendaPixel = tienda.getUrl();
		// Capturamos el parámetro de para que POS irá el destino del pedido, con base
		// en esto se formará la información para enviar
		int pos = tienda.getPos();
		if (enviarTienda) {
			String jsonMotorNuevo = generarJsonMotorNuevoSiAplica(idpedido, idcliente, tiempoPedido, 0,
					"DESCUENTOS-GENERALES-DIARIOS", tienda, userReenvio);
			if (jsonMotorNuevo != null) {
				return jsonMotorNuevo;
			}
		}
		// Validamos si el Pos es igual a 2 el envío será para PIXEL, en caso contrario
		// será para POS Pizza Americana
		InsertarPedidoPixel pedidoPixel = new InsertarPedidoPixel();
		if (pos == 2) {
			pedidoPixel = PedidoDAO.finalizarPedidoReenvio(idpedido, idformapago, valorformapago, valortotal, idcliente,
					insertado);
		} else if (pos == 1) {
			pedidoPixel = PedidoDAO.finalizarPedidoReenvioPOSPM(idpedido, idformapago, valorformapago, valortotal,
					idcliente, insertado, userReenvio, enviarTienda);
		}

		JSONArray listJSON = new JSONArray();
		JSONArray listJSONCliente = new JSONArray();
		JSONObject respuesta = new JSONObject();
		respuesta.put("idpedido", idpedido);
		respuesta.put("valortotal", valortotal);
		respuesta.put("descuento", pedidoPixel.getDescuento());
		respuesta.put("motivodescuento", "DESCUENTOS-GENERALES-DIARIOS");
		respuesta.put("reintegro", "S");
		respuesta.put("insertado", "true");
		respuesta.put("url", tiendaPixel);
		respuesta.put("dsntienda", pedidoPixel.getDsnTienda());
		respuesta.put("memcode", pedidoPixel.getMemcode());
		respuesta.put("indicadoract", pedidoPixel.getIndicadorAct());
		respuesta.put("valorformapago", pedidoPixel.getValorformapago());
		respuesta.put("idformapagotienda", pedidoPixel.getIdformapagotienda());
		respuesta.put("pos", pos);
		if (valReemplazo != null) {
			respuesta.put("pagoVirtualReemplazado", true);
			respuesta.put("idPedidoOrigen", valReemplazo.idPedidoOrigen);
			respuesta.put("tiendaOrigenReemplazo", valReemplazo.nombreTiendaOrigen);
			respuesta.put("idLink", valReemplazo.idLinkOrigen);
		}
		respuesta.put("usuariopedido", "CONTACT");
		respuesta.put("tiempopedido", tiempoPedido);
		respuesta.put("origen", pedidoPixel.getOrigen());
		respuesta.put("programado", pedidoPixel.getProgramado());
		respuesta.put("horaprogramado", pedidoPixel.getHoraProgramado());
		respuesta.put("idtipopedido", pedidoPixel.getIdTipoPedido());
		// Tomamos la información de Domicilio Tercerizado
		DomicilioTercerizado infoDomTerce = PedidoDAO.obtenerInfoDomTercerizadoPedido(idpedido);
		respuesta.put("domiciliotercerizado", infoDomTerce.getDomicilioTercerizado());
		respuesta.put("empresatercerizada", infoDomTerce.getEmpresaTercerizada());
		// Tomamos la información de la marcación del pedido
		MarcacionPedido marPedido = MarcacionPedidoDAO.obtenerMarcacionPedido(idpedido);
		if (marPedido.getMarketplace().equals(new String(""))) {
			respuesta.put("plataforma", marPedido.getNombreMarcacion());
			respuesta.put("idpedidoalt", marPedido.getObservacion());
		} else if (marPedido.getMarketplace().equals(new String("S"))) {
			respuesta.put("plataforma", marPedido.getNombreMarcacion() + " DOMI-Prop");
			respuesta.put("idpedidoalt", marPedido.getObservacion());
		} else if (marPedido.getMarketplace().equals(new String("N"))) {
			respuesta.put("plataforma", marPedido.getNombreMarcacion() + " DOMI-Plat");
			respuesta.put("idpedidoalt", marPedido.getObservacion());
		}

		ArrayList<DetallePedidoPixel> detPedPixel = pedidoPixel.getEnvioPixel();
		// Se realiza un ciclo For para obtener y formatear en json cada uno de los
		// detalles pedidos
		int contador = 1;
		if (pos == 2) {
			for (DetallePedidoPixel detPed : detPedPixel) {

				respuesta.put("idproductoext" + contador, detPed.getIdproductoext());
				respuesta.put("cantidad" + contador, detPed.getCantidad());
				respuesta.put("valor" + contador, (detPed.getValor() / detPed.getCantidad()));
				contador++;

			}
		} else if (pos == 1) {
			for (DetallePedidoPixel detPed : detPedPixel) {

				respuesta.put("idproductoext" + contador, detPed.getIdproductoext());
				respuesta.put("cantidad" + contador, detPed.getCantidad());
				respuesta.put("esmaster" + contador, detPed.isEsMaster());
				respuesta.put("idmaster" + contador, detPed.getIdMaster());
				respuesta.put("idmodificador" + contador, detPed.getIdModificador());
				respuesta.put("iddetalle" + contador, detPed.getIdDetallePedido());
				respuesta.put("valor" + contador, (detPed.getValor() / detPed.getCantidad()));
				// System.out.println("idproductoext " + detPed.getIdproductoext() + " cantidad
				// " + detPed.getCantidad() + " iddetalle " + detPed.getIdDetallePedido());
				contador++;

			}
		}
		contador--;
		respuesta.put("cantidaditempedido", contador);
		JSONObject clienteJSON = new JSONObject();
		// El objeto cliente del cual se extraen cada uno de los parámetros y se
		// formatea en JSON.
		clienteJSON.put("apellidos", pedidoPixel.getCliente().getApellidos());
		clienteJSON.put("nombres", pedidoPixel.getCliente().getNombres());
		clienteJSON.put("nombrecompania", pedidoPixel.getCliente().getNombreCompania());
		clienteJSON.put("direccion", pedidoPixel.getCliente().getDireccion());
		clienteJSON.put("telefono", pedidoPixel.getCliente().getTelefono());
		clienteJSON.put("apellidos", pedidoPixel.getCliente().getApellidos());
		clienteJSON.put("idcliente", pedidoPixel.getCliente().getIdcliente());
		clienteJSON.put("memcode", pedidoPixel.getCliente().getMemcode());
		clienteJSON.put("zonadireccion", pedidoPixel.getCliente().getZonaDireccion());
		String obsCliFin = pedidoPixel.getCliente().getObservacion();
		if (valReemplazo != null) {
			obsCliFin = ("[PAGO VIRTUAL HEREDADO PEDIDO #" + valReemplazo.idPedidoOrigen
					+ " (" + valReemplazo.nombreTiendaOrigen + ")] "
					+ (obsCliFin != null ? obsCliFin : "")).trim();
		}
		clienteJSON.put("observacion", obsCliFin);
		clienteJSON.put("memcode", pedidoPixel.getCliente().getMemcode());
		clienteJSON.put("idnomenclatura", pedidoPixel.getCliente().getIdnomenclatura());
		clienteJSON.put("nomenclatura", pedidoPixel.getCliente().getNomenclatura());
		clienteJSON.put("numnomenclatura", pedidoPixel.getCliente().getNumNomenclatura());
		clienteJSON.put("numnomenclatura2", pedidoPixel.getCliente().getNumNomenclatura2());
		clienteJSON.put("num3", pedidoPixel.getCliente().getNum3());
		clienteJSON.put("municipio", pedidoPixel.getCliente().getMunicipio());
		clienteJSON.put("idmunicipio", pedidoPixel.getCliente().getIdMunicipio());
		clienteJSON.put("latitud", pedidoPixel.getCliente().getLatitud());
		clienteJSON.put("longitud", pedidoPixel.getCliente().getLontitud());
		clienteJSON.put("distanciatienda", pedidoPixel.getCliente().getDistanciaTienda());
		clienteJSON.put("telefonocelular", pedidoPixel.getCliente().getTelefonoCelular());
		clienteJSON.put("email", pedidoPixel.getCliente().getEmail());
		clienteJSON.put("politicadatos", pedidoPixel.getCliente().getPoliticaDatos());
		clienteJSON.put("emailfact", pedidoPixel.getCliente().getEmailFacturacion());
		clienteJSON.put("clientesiniden", pedidoPixel.getCliente().getClienteSinIden());
		clienteJSON.put("idtipopersona", pedidoPixel.getCliente().getIdTipoPersona());
		clienteJSON.put("identificacion", pedidoPixel.getCliente().getIdentificacion());
		listJSONCliente.add(clienteJSON);
		respuesta.put("cliente", listJSONCliente.toString());
		listJSON.add(respuesta);
		// En este punto intervenimos para hacer el envío y validación en SalesManago
		String correo = pedidoPixel.getCliente().getEmail();
		if (correo == null) {
			correo = "";
		}
		if (!correo.equals(new String("")) && !correo.equals(new String("integration@rappi.com"))) {
			notificarEventoExternoSalesManago(correo, idpedido, pedidoPixel.getOrigen());
		}
		String respuestaJson = listJSON.toJSONString();
		PedidoDAO.actualizarJSONPedido(idpedido, respuestaJson, userReenvio);
		return (respuestaJson);
	}

	/**
	 * Si el pedido proviene del Nuevo Motor (CC-NUEVO) con líneas persistidas en pos_central,
	 * arma el JSON nativo equivalente a ConectorTiendaPos para que el envío automático de pagos
	 * virtuales o reenvíos despache exactamente los códigos de pos_central sin re-traducir legacy.
	 */
	private String generarJsonMotorNuevoSiAplica(int idpedido, int idcliente, double tiempoPedido,
			double descuento, String motivoDescuento, Tienda tienda, String userReenvio) {
		if (tienda == null || tienda.getPos() != 1
				|| !capaControladorCC.motor.ConectorTiendaPos.esPedidoMotorNuevoEnPosCentral(idpedido)) {
			return null;
		}
		String respuestaJson = capaControladorCC.motor.ConectorTiendaPos.construirJsonArrayParaFinalizar(
				idpedido, tiempoPedido, descuento, motivoDescuento, tienda.getUrl(), tienda.getDsnTienda(),
				tienda.getPos());
		if (respuestaJson == null || respuestaJson.trim().isEmpty()) {
			return null;
		}
		try {
			Cliente c = idcliente > 0 ? ClienteDAO.obtenerClienteporID(idcliente) : null;
			String correo = c != null && c.getEmail() != null ? c.getEmail().trim() : "";
			if (!correo.isEmpty() && !correo.equals("integration@rappi.com")) {
				notificarEventoExternoSalesManago(correo, idpedido, "CC-NUEVO");
			}
		} catch (Exception ignorada) {
		}
		PedidoDAO.actualizarJSONPedido(idpedido, respuestaJson, userReenvio != null ? userReenvio : "");
		return respuestaJson;
	}

	public String eliminarPedidoSinConfirmar(int idpedido, String usuario) {
		int idcliente = PedidoDAO.obtenerIdClientePedido(idpedido);
		boolean resultado = PedidoDAO.eliminarPedidoSinConfirmar(idpedido, idcliente, usuario);
		JSONArray listJSON = new JSONArray();
		JSONObject Respuesta = new JSONObject();
		Respuesta.put("respuesta", resultado);
		listJSON.add(Respuesta);
		return (listJSON.toJSONString());
	}

	public String obtenerTotalPedido(int idpedido) {
		double valorTotal = PedidoDAO.obtenerTotalPedido(idpedido);
		JSONArray listJSON = new JSONArray();
		JSONObject Respuesta = new JSONObject();
		Respuesta.put("valortotal", valorTotal);
		listJSON.add(Respuesta);
		return (listJSON.toJSONString());
	}

	public String obtenerFormaPagoPedido(int idpedido) {
		FormaPago formapago = PedidoDAO.obtenerFormaPagoPedido(idpedido);
		JSONArray listJSON = new JSONArray();
		JSONObject Respuesta = new JSONObject();
		Respuesta.put("idformapago", formapago.getIdformapago());
		Respuesta.put("valortotal", formapago.getValortotal());
		Respuesta.put("valorformapago", formapago.getValorformapago());
		Respuesta.put("nombre", formapago.getNombre());
		Respuesta.put("descuento", formapago.getDescuento());
		Respuesta.put("virtual", formapago.getVirtual());
		listJSON.add(Respuesta);
		return (listJSON.toJSONString());
	}

	public String obtenerMarcacionesPedido(int idpedido) {
		ArrayList<MarcacionPedido> marcacionesPedido = PedidoDAO.obtenerMarcacionesPedido(idpedido);
		JSONArray listJSON = new JSONArray();
		JSONObject Respuesta = new JSONObject();
		for (MarcacionPedido cadaMarcacion : marcacionesPedido) {
			Respuesta.put("idpedido", cadaMarcacion.getIdPedido());
			Respuesta.put("idmarcacion", cadaMarcacion.getIdMarcacion());
			Respuesta.put("nombremarcacion", cadaMarcacion.getNombreMarcacion());
			Respuesta.put("observacion", cadaMarcacion.getObservacion());
			Respuesta.put("descuento", cadaMarcacion.getDescuento());
			Respuesta.put("motivo", cadaMarcacion.getMotivo());
			Respuesta.put("marketplace", cadaMarcacion.getMarketplace());
			Respuesta.put("descuentoplataforma", cadaMarcacion.getDescuentoPlataforma());
			Respuesta.put("tarifaadicional", cadaMarcacion.getTarifaAdicional());
			Respuesta.put("propina", cadaMarcacion.getPropina());
			Respuesta.put("log", cadaMarcacion.getLog());
			listJSON.add(Respuesta);
		}

		return (listJSON.toJSONString());
	}

	public String ConsultaIntegradaPedidos(String fechainicial, String fechafinal, String tienda, int numeropedido,
			int idEstadoPedido, int enviadoPixel, boolean pedProg) {
		JSONArray listJSON = new JSONArray();
		ArrayList<Pedido> consultaPedidos = PedidoDAO.ConsultaIntegradaPedidos(fechainicial, fechafinal, tienda,
				numeropedido, idEstadoPedido, enviadoPixel, pedProg);
		for (Pedido cadaPedido : consultaPedidos) {
			JSONObject cadaPedidoJSON = new JSONObject();
			cadaPedidoJSON.put("idpedido", cadaPedido.getIdpedido());
			cadaPedidoJSON.put("tienda", cadaPedido.getNombretienda());
			cadaPedidoJSON.put("totalneto", cadaPedido.getTotal_neto());
			cadaPedidoJSON.put("idcliente", cadaPedido.getIdcliente());
			cadaPedidoJSON.put("cliente", cadaPedido.getNombrecliente());
			cadaPedidoJSON.put("estadopedido", cadaPedido.getEstadopedido());
			cadaPedidoJSON.put("enviadopixel", cadaPedido.getEnviadoPixel());
			if (cadaPedido.getEnviadoPixel() == 1) {
				cadaPedidoJSON.put("estadoenviotienda", "ENVIADO A TIENDA");
			} else if (cadaPedido.getEnviadoPixel() == 0) {
				cadaPedidoJSON.put("estadoenviotienda", "PENDIENTE TIENDA");
			} else if (cadaPedido.getEnviadoPixel() == 2) {
				cadaPedidoJSON.put("estadoenviotienda", "PENDIENTE PAGO VIRTUAL");
			}
			cadaPedidoJSON.put("numposheader", cadaPedido.getNumposheader());
			cadaPedidoJSON.put("idtienda", cadaPedido.getTienda().getIdTienda());
			cadaPedidoJSON.put("urltienda", cadaPedido.getTienda().getUrl());
			cadaPedidoJSON.put("stringpixel", cadaPedido.getStringpixel());
			cadaPedidoJSON.put("fechainsercion", cadaPedido.getFechainsercion());
			cadaPedidoJSON.put("fechapedido", cadaPedido.getFechapedido());
			cadaPedidoJSON.put("usuariopedido", cadaPedido.getUsuariopedido());
			cadaPedidoJSON.put("direccion", cadaPedido.getDireccion());
			cadaPedidoJSON.put("telefono", cadaPedido.getTelefono());
			cadaPedidoJSON.put("formapago", cadaPedido.getFormapago());
			cadaPedidoJSON.put("idformapago", cadaPedido.getIdformapago());
			cadaPedidoJSON.put("tiempopedido", cadaPedido.getTiempopedido());
			cadaPedidoJSON.put("idlink", cadaPedido.getIdLink());
			cadaPedidoJSON.put("fechapagovirtual", cadaPedido.getFechaPagoVirtual());
			cadaPedidoJSON.put("fechafinalizacion", cadaPedido.getFechaFinalizacion());
			cadaPedidoJSON.put("programado", cadaPedido.getProgramado());
			cadaPedidoJSON.put("horaprogramado", cadaPedido.getHoraProgramado());
			cadaPedidoJSON.put("idtipopedido", cadaPedido.getIdTipoPedido());
			cadaPedidoJSON.put("usuarioreenvio", cadaPedido.getUsuarioReenvio());
			listJSON.add(cadaPedidoJSON);
		}
		return listJSON.toJSONString();
	}

	/**
	 * Método que retornará la información de un pedido dado el número de pedido del
	 * contact center
	 * 
	 * @param numeropedido
	 * @return
	 */
	public String ConsultaPedido(int numeropedido) {
		JSONObject respuesta = new JSONObject();
		Pedido consultaPedido = PedidoDAO.ConsultaPedido(numeropedido);
		if (consultaPedido.getIdpedido() == 0) {
			respuesta.put("idpedido", 0);
		} else {
			respuesta.put("idpedido", consultaPedido.getIdpedido());
			respuesta.put("tienda", consultaPedido.getNombretienda());
			respuesta.put("totalneto", consultaPedido.getTotal_neto());
			respuesta.put("idcliente", consultaPedido.getIdcliente());
			respuesta.put("cliente", consultaPedido.getNombrecliente());
			respuesta.put("estadopedido", consultaPedido.getEstadopedido());
			respuesta.put("enviadopixel", consultaPedido.getEnviadoPixel());
			if (consultaPedido.getEnviadoPixel() == 1) {
				respuesta.put("estadoenviotienda", "ENVIADO A TIENDA");
			} else if (consultaPedido.getEnviadoPixel() == 0) {
				respuesta.put("estadoenviotienda", "PENDIENTE TIENDA");
			} else if (consultaPedido.getEnviadoPixel() == 2) {
				respuesta.put("estadoenviotienda", "PENDIENTE PAGO VIRTUAL");
			}
			respuesta.put("numposheader", consultaPedido.getNumposheader());
			respuesta.put("idtienda", consultaPedido.getTienda().getIdTienda());
			respuesta.put("urltienda", consultaPedido.getTienda().getUrl());
			respuesta.put("stringpixel", consultaPedido.getStringpixel());
			respuesta.put("fechainsercion", consultaPedido.getFechainsercion());
			respuesta.put("usuariopedido", consultaPedido.getUsuariopedido());
			respuesta.put("direccion", consultaPedido.getDireccion());
			respuesta.put("telefono", consultaPedido.getTelefono());
			respuesta.put("formapago", consultaPedido.getFormapago());
			respuesta.put("idformapago", consultaPedido.getIdformapago());
			respuesta.put("tiempopedido", consultaPedido.getTiempopedido());
			respuesta.put("idlink", consultaPedido.getIdLink());
			respuesta.put("fechapagovirtual", consultaPedido.getFechaPagoVirtual());
			respuesta.put("fechafinalizacion", consultaPedido.getFechaFinalizacion());

		}
		return respuesta.toJSONString();
	}

	public String ConsultaIntegradaPedidosTienda(String fechainicial, String fechafinal, String tienda,
			int numeropedido, int idEstadoPedido, int enviadoPixel) {
		JSONArray listJSON = new JSONArray();
		ArrayList<Pedido> consultaPedidos = PedidoDAO.ConsultaIntegradaPedidosTienda(fechainicial, fechafinal, tienda,
				numeropedido, idEstadoPedido, enviadoPixel);
		for (Pedido cadaPedido : consultaPedidos) {
			JSONObject cadaPedidoJSON = new JSONObject();
			cadaPedidoJSON.put("idpedido", cadaPedido.getIdpedido());
			cadaPedidoJSON.put("tienda", cadaPedido.getNombretienda());
			cadaPedidoJSON.put("totalneto", cadaPedido.getTotal_neto());
			cadaPedidoJSON.put("idcliente", cadaPedido.getIdcliente());
			cadaPedidoJSON.put("cliente", cadaPedido.getNombrecliente());
			cadaPedidoJSON.put("estadopedido", cadaPedido.getEstadopedido());
			cadaPedidoJSON.put("enviadopixel", cadaPedido.getEnviadoPixel());
			if (cadaPedido.getEnviadoPixel() == 1) {
				cadaPedidoJSON.put("estadoenviotienda", "ENVIADO A TIENDA");
			} else if (cadaPedido.getEnviadoPixel() == 0) {
				cadaPedidoJSON.put("estadoenviotienda", "PENDIENTE TIENDA");
			} else if (cadaPedido.getEnviadoPixel() == 2) {
				cadaPedidoJSON.put("estadoenviotienda", "PENDIENTE PAGO VIRTUAL");
			}
			cadaPedidoJSON.put("numposheader", cadaPedido.getNumposheader());
			cadaPedidoJSON.put("idtienda", cadaPedido.getTienda().getIdTienda());
			cadaPedidoJSON.put("urltienda", cadaPedido.getTienda().getUrl());
			cadaPedidoJSON.put("stringpixel", cadaPedido.getStringpixel());
			cadaPedidoJSON.put("fechainsercion", cadaPedido.getFechainsercion());
			cadaPedidoJSON.put("usuariopedido", cadaPedido.getUsuariopedido());
			cadaPedidoJSON.put("direccion", cadaPedido.getDireccion());
			cadaPedidoJSON.put("telefono", cadaPedido.getTelefono());
			cadaPedidoJSON.put("formapago", cadaPedido.getFormapago());
			cadaPedidoJSON.put("idformapago", cadaPedido.getIdformapago());
			cadaPedidoJSON.put("tiempopedido", cadaPedido.getTiempopedido());
			cadaPedidoJSON.put("idlink", cadaPedido.getIdLink());
			cadaPedidoJSON.put("fechapagovirtual", cadaPedido.getFechaPagoVirtual());
			cadaPedidoJSON.put("fechafinalizacion", cadaPedido.getFechaFinalizacion());
			cadaPedidoJSON.put("idordencomercio", cadaPedido.getIdOrdenComercio());
			listJSON.add(cadaPedidoJSON);
		}
		return listJSON.toJSONString();
	}

	public String ConsultaIntegradaPedidosNuevaTienda(String fechainicial, String fechafinal, String tienda,
			int numeropedido, int idEstadoPedido, int enviadoPixel, String origenPedido) {
		JSONArray listJSON = new JSONArray();
		ArrayList<Pedido> consultaPedidos = PedidoDAO.ConsultaIntegradaPedidosNuevaTienda(fechainicial, fechafinal,
				tienda, numeropedido, idEstadoPedido, enviadoPixel, origenPedido);
		for (Pedido cadaPedido : consultaPedidos) {
			JSONObject cadaPedidoJSON = new JSONObject();
			cadaPedidoJSON.put("idpedido", cadaPedido.getIdpedido());
			cadaPedidoJSON.put("tienda", cadaPedido.getNombretienda());
			cadaPedidoJSON.put("totalneto", cadaPedido.getTotal_neto());
			cadaPedidoJSON.put("idcliente", cadaPedido.getIdcliente());
			cadaPedidoJSON.put("cliente", cadaPedido.getNombrecliente());
			cadaPedidoJSON.put("estadopedido", cadaPedido.getEstadopedido());
			cadaPedidoJSON.put("enviadopixel", cadaPedido.getEnviadoPixel());
			if (cadaPedido.getEnviadoPixel() == 1) {
				cadaPedidoJSON.put("estadoenviotienda", "ENVIADO A TIENDA");
			} else if (cadaPedido.getEnviadoPixel() == 0) {
				cadaPedidoJSON.put("estadoenviotienda", "PENDIENTE TIENDA");
			} else if (cadaPedido.getEnviadoPixel() == 2) {
				cadaPedidoJSON.put("estadoenviotienda", "PENDIENTE PAGO VIRTUAL");
			}
			cadaPedidoJSON.put("numposheader", cadaPedido.getNumposheader());
			cadaPedidoJSON.put("idtienda", cadaPedido.getTienda().getIdTienda());
			cadaPedidoJSON.put("urltienda", cadaPedido.getTienda().getUrl());
			cadaPedidoJSON.put("stringpixel", cadaPedido.getStringpixel());
			cadaPedidoJSON.put("fechainsercion", cadaPedido.getFechainsercion());
			cadaPedidoJSON.put("fechapedido", cadaPedido.getFechapedido());
			cadaPedidoJSON.put("usuariopedido", cadaPedido.getUsuariopedido());
			cadaPedidoJSON.put("direccion", cadaPedido.getDireccion());
			cadaPedidoJSON.put("telefono", cadaPedido.getTelefono());
			cadaPedidoJSON.put("formapago", cadaPedido.getFormapago());
			cadaPedidoJSON.put("idformapago", cadaPedido.getIdformapago());
			cadaPedidoJSON.put("tiempopedido", cadaPedido.getTiempopedido());
			cadaPedidoJSON.put("idlink", cadaPedido.getIdLink());
			cadaPedidoJSON.put("fechapagovirtual", cadaPedido.getFechaPagoVirtual());
			cadaPedidoJSON.put("fechafinalizacion", cadaPedido.getFechaFinalizacion());
			cadaPedidoJSON.put("idordencomercio", cadaPedido.getIdOrdenComercio());
			cadaPedidoJSON.put("grupovirtual", cadaPedido.getGrupoVirtual());
			cadaPedidoJSON.put("programado", cadaPedido.getProgramado());
			cadaPedidoJSON.put("horaprogramado", cadaPedido.getHoraProgramado());
			cadaPedidoJSON.put("idtipopedido", cadaPedido.getIdTipoPedido());
			cadaPedidoJSON.put("usuarioreenvio", cadaPedido.getUsuarioReenvio());
			listJSON.add(cadaPedidoJSON);
		}
		return listJSON.toJSONString();
	}

	public String ConsultaIntegradaPedidosDomicom(String fechainicial, String fechafinal, String tienda,
			int numeropedido, int idEstadoPedido, int enviadoPixel, int idPlataforma, int integracion) {
		JSONArray listJSON = new JSONArray();
		ArrayList<PedidoPlat> consultaPedidos = PedidoDAO.ConsultaIntegradaPedidosDomicom(fechainicial, fechafinal,
				tienda, numeropedido, idEstadoPedido, enviadoPixel, idPlataforma, integracion);
		for (PedidoPlat cadaPedido : consultaPedidos) {
			JSONObject cadaPedidoJSON = new JSONObject();
			cadaPedidoJSON.put("idpedido", cadaPedido.getIdpedido());
			cadaPedidoJSON.put("tienda", cadaPedido.getNombretienda());
			cadaPedidoJSON.put("totalneto", cadaPedido.getTotal_neto());
			cadaPedidoJSON.put("idcliente", cadaPedido.getIdcliente());
			cadaPedidoJSON.put("cliente", cadaPedido.getNombrecliente());
			cadaPedidoJSON.put("estadopedido", cadaPedido.getEstadopedido());
			cadaPedidoJSON.put("enviadopixel", cadaPedido.getEnviadoPixel());
			if (cadaPedido.getEnviadoPixel() == 1) {
				cadaPedidoJSON.put("estadoenviotienda", "ENVIADO A TIENDA");
			} else if (cadaPedido.getEnviadoPixel() == 0) {
				cadaPedidoJSON.put("estadoenviotienda", "PENDIENTE TIENDA");
			} else if (cadaPedido.getEnviadoPixel() == 2) {
				cadaPedidoJSON.put("estadoenviotienda", "PENDIENTE PAGO VIRTUAL");
			}
			cadaPedidoJSON.put("numposheader", cadaPedido.getNumposheader());
			cadaPedidoJSON.put("idtienda", cadaPedido.getTienda().getIdTienda());
			cadaPedidoJSON.put("urltienda", cadaPedido.getTienda().getUrl());
			cadaPedidoJSON.put("stringpixel", cadaPedido.getStringpixel());
			cadaPedidoJSON.put("fechainsercion", cadaPedido.getFechainsercion());
			cadaPedidoJSON.put("fechapedido", cadaPedido.getFechapedido());
			cadaPedidoJSON.put("usuariopedido", cadaPedido.getUsuariopedido());
			cadaPedidoJSON.put("direccion", cadaPedido.getDireccion());
			cadaPedidoJSON.put("telefono", cadaPedido.getTelefono());
			cadaPedidoJSON.put("formapago", cadaPedido.getFormapago());
			cadaPedidoJSON.put("idformapago", cadaPedido.getIdformapago());
			cadaPedidoJSON.put("tiempopedido", cadaPedido.getTiempopedido());
			cadaPedidoJSON.put("idlink", cadaPedido.getIdLink());
			cadaPedidoJSON.put("fechapagovirtual", cadaPedido.getFechaPagoVirtual());
			cadaPedidoJSON.put("fechafinalizacion", cadaPedido.getFechaFinalizacion());
			cadaPedidoJSON.put("idordencomercio", cadaPedido.getIdOrdenComercio().toString());
			cadaPedidoJSON.put("aceptadorappi", cadaPedido.getAceptadoRappi());
			listJSON.add(cadaPedidoJSON);
		}
		return listJSON.toJSONString();
	}
	
	
	/**
	 * Método que se encarga de retornar los pedidos que se han enviado por RAPPI CARGO según los filtros establecidos
	 * @param fechainicial
	 * @param fechafinal
	 * @param tienda
	 * @param idEstadoPedido
	 * @param enviadoPixel
	 * @return
	 */
	public String ConsultaIntegradaPedidosRAPPICARGO(String fechainicial, String fechafinal, String tienda,
			 int idEstadoPedido, int enviadoPixel) {
		JSONArray listJSON = new JSONArray();
		ArrayList<PedidoPlat> consultaPedidos = PedidoDAO.ConsultaIntegradaPedidosRAPPICARGO(fechainicial, fechafinal,
				tienda,  idEstadoPedido, enviadoPixel);
		for (PedidoPlat cadaPedido : consultaPedidos) {
			JSONObject cadaPedidoJSON = new JSONObject();
			cadaPedidoJSON.put("idpedido", cadaPedido.getIdpedido());
			cadaPedidoJSON.put("tienda", cadaPedido.getNombretienda());
			cadaPedidoJSON.put("totalneto", cadaPedido.getTotal_neto());
			cadaPedidoJSON.put("idcliente", cadaPedido.getIdcliente());
			cadaPedidoJSON.put("cliente", cadaPedido.getNombrecliente());
			cadaPedidoJSON.put("estadopedido", cadaPedido.getEstadopedido());
			cadaPedidoJSON.put("enviadopixel", cadaPedido.getEnviadoPixel());
			if (cadaPedido.getEnviadoPixel() == 1) {
				cadaPedidoJSON.put("estadoenviotienda", "ENVIADO A TIENDA");
			} else if (cadaPedido.getEnviadoPixel() == 0) {
				cadaPedidoJSON.put("estadoenviotienda", "PENDIENTE TIENDA");
			} else if (cadaPedido.getEnviadoPixel() == 2) {
				cadaPedidoJSON.put("estadoenviotienda", "PENDIENTE PAGO VIRTUAL");
			}
			cadaPedidoJSON.put("numposheader", cadaPedido.getNumposheader());
			cadaPedidoJSON.put("idtienda", cadaPedido.getTienda().getIdTienda());
			cadaPedidoJSON.put("urltienda", cadaPedido.getTienda().getUrl());
			cadaPedidoJSON.put("stringpixel", cadaPedido.getStringpixel());
			cadaPedidoJSON.put("fechainsercion", cadaPedido.getFechainsercion());
			cadaPedidoJSON.put("fechapedido", cadaPedido.getFechapedido());
			cadaPedidoJSON.put("usuariopedido", cadaPedido.getUsuariopedido());
			cadaPedidoJSON.put("direccion", cadaPedido.getDireccion());
			cadaPedidoJSON.put("telefono", cadaPedido.getTelefono());
			cadaPedidoJSON.put("formapago", cadaPedido.getFormapago());
			cadaPedidoJSON.put("idformapago", cadaPedido.getIdformapago());
			cadaPedidoJSON.put("tiempopedido", cadaPedido.getTiempopedido());
			cadaPedidoJSON.put("idlink", cadaPedido.getIdLink());
			cadaPedidoJSON.put("fechapagovirtual", cadaPedido.getFechaPagoVirtual());
			cadaPedidoJSON.put("fechafinalizacion", cadaPedido.getFechaFinalizacion());
			cadaPedidoJSON.put("idordencomercio", cadaPedido.getIdOrdenComercio().toString());
			cadaPedidoJSON.put("aceptadorappi", cadaPedido.getAceptadoRappi());
			listJSON.add(cadaPedidoJSON);
		}
		return listJSON.toJSONString();
	}

	public String ConsultaIntegradaPedidosEnCurso(String fechainicial, String fechafinal, String tienda,
			int numeropedido, int idEstadoPedido, int enviadoPixel) {
		JSONArray listJSON = new JSONArray();
		ArrayList<Pedido> consultaPedidos = PedidoDAO.ConsultaIntegradaPedidosEnCurso(fechainicial, fechafinal, tienda,
				numeropedido, idEstadoPedido, enviadoPixel);
		for (Pedido cadaPedido : consultaPedidos) {
			JSONObject cadaPedidoJSON = new JSONObject();
			cadaPedidoJSON.put("idpedido", cadaPedido.getIdpedido());
			cadaPedidoJSON.put("tienda", cadaPedido.getNombretienda());
			cadaPedidoJSON.put("totalneto", cadaPedido.getTotal_neto());
			cadaPedidoJSON.put("idcliente", cadaPedido.getIdcliente());
			cadaPedidoJSON.put("cliente", cadaPedido.getNombrecliente());
			cadaPedidoJSON.put("estadopedido", cadaPedido.getEstadopedido());
			cadaPedidoJSON.put("enviadopixel", cadaPedido.getEnviadoPixel());
			if (cadaPedido.getEnviadoPixel() == 1) {
				cadaPedidoJSON.put("estadoenviotienda", "ENVIADO A TIENDA");
			} else if (cadaPedido.getEnviadoPixel() == 0) {
				cadaPedidoJSON.put("estadoenviotienda", "PENDIENTE TIENDA");
			} else if (cadaPedido.getEnviadoPixel() == 2) {
				cadaPedidoJSON.put("estadoenviotienda", "PENDIENTE PAGO VIRTUAL");
			}
			cadaPedidoJSON.put("numposheader", cadaPedido.getNumposheader());
			cadaPedidoJSON.put("idtienda", cadaPedido.getTienda().getIdTienda());
			cadaPedidoJSON.put("urltienda", cadaPedido.getTienda().getUrl());
			cadaPedidoJSON.put("stringpixel", cadaPedido.getStringpixel());
			cadaPedidoJSON.put("fechainsercion", cadaPedido.getFechainsercion());
			cadaPedidoJSON.put("usuariopedido", cadaPedido.getUsuariopedido());
			cadaPedidoJSON.put("direccion", cadaPedido.getDireccion());
			cadaPedidoJSON.put("telefono", cadaPedido.getTelefono());
			cadaPedidoJSON.put("formapago", cadaPedido.getFormapago());
			cadaPedidoJSON.put("idformapago", cadaPedido.getIdformapago());
			cadaPedidoJSON.put("tiempopedido", cadaPedido.getTiempopedido());
			cadaPedidoJSON.put("idlink", cadaPedido.getIdLink());
			cadaPedidoJSON.put("fechapagovirtual", cadaPedido.getFechaPagoVirtual());
			cadaPedidoJSON.put("fechafinalizacion", cadaPedido.getFechaFinalizacion());
			listJSON.add(cadaPedidoJSON);
		}
		return listJSON.toJSONString();
	}

	/**
	 * Método que responde desde la capa controladora para la consulta del
	 * encabezado de los pedidos de un cliente.
	 * 
	 * @param idCliente, se recibe como parámetro el identificador del cliente para
	 *                   la consulta
	 * @return
	 */
	public String ConsultaUltimosPedidosCliente(int idCliente) {
		JSONArray listJSON = new JSONArray();
		ArrayList<Pedido> consultaPedidos = PedidoDAO.ConsultaUltimosPedidosCliente(idCliente);
		for (Pedido cadaPedido : consultaPedidos) {
			JSONObject cadaPedidoJSON = new JSONObject();
			cadaPedidoJSON.put("idpedido", cadaPedido.getIdpedido());
			cadaPedidoJSON.put("tienda", cadaPedido.getNombretienda());
			cadaPedidoJSON.put("totalneto", cadaPedido.getTotal_neto());
			cadaPedidoJSON.put("idcliente", cadaPedido.getIdcliente());
			cadaPedidoJSON.put("cliente", cadaPedido.getNombrecliente());
			cadaPedidoJSON.put("estadopedido", cadaPedido.getEstadopedido());
			cadaPedidoJSON.put("enviadopixel", cadaPedido.getEnviadoPixel());
			if (cadaPedido.getEnviadoPixel() == 1) {
				cadaPedidoJSON.put("estadoenviotienda", "ENVIADO A TIENDA");
			} else {
				cadaPedidoJSON.put("estadoenviotienda", "PENDIENTE TIENDA");
			}
			cadaPedidoJSON.put("numposheader", cadaPedido.getNumposheader());
			cadaPedidoJSON.put("idtienda", cadaPedido.getTienda().getIdTienda());
			cadaPedidoJSON.put("urltienda", cadaPedido.getTienda().getUrl());
			cadaPedidoJSON.put("stringpixel", cadaPedido.getStringpixel());
			cadaPedidoJSON.put("fechainsercion", cadaPedido.getFechainsercion());
			cadaPedidoJSON.put("usuariopedido", cadaPedido.getUsuariopedido());
			cadaPedidoJSON.put("direccion", cadaPedido.getDireccion());
			cadaPedidoJSON.put("telefono", cadaPedido.getTelefono());
			cadaPedidoJSON.put("formapago", cadaPedido.getFormapago());
			cadaPedidoJSON.put("idformapago", cadaPedido.getIdformapago());
			cadaPedidoJSON.put("tiempopedido", cadaPedido.getTiempopedido());
			listJSON.add(cadaPedidoJSON);
		}
		return listJSON.toJSONString();
	}

	public String ConsultarDetallePedido(int numeropedido) {
		JSONArray listJSON = new JSONArray();
		ArrayList<DetallePedido> consultaDetallePedido = PedidoDAO.ConsultarDetallePedido(numeropedido);
		for (DetallePedido cadaDetallePedido : consultaDetallePedido) {
			JSONObject cadaDetallePedidoJSON = new JSONObject();
			cadaDetallePedidoJSON.put("iddetallepedido", cadaDetallePedido.getIddetallepedido());
			cadaDetallePedidoJSON.put("nombreproducto", cadaDetallePedido.getNombreproducto());
			cadaDetallePedidoJSON.put("cantidad", cadaDetallePedido.getCantidad());
			cadaDetallePedidoJSON.put("especialidad1", cadaDetallePedido.getNombreespecialidad1());
			cadaDetallePedidoJSON.put("modespecialidad1", cadaDetallePedido.getModespecialidad1());
			cadaDetallePedidoJSON.put("especialidad2", cadaDetallePedido.getNombreespecialidad2());
			cadaDetallePedidoJSON.put("modespecialidad2", cadaDetallePedido.getModespecialidad2());
			cadaDetallePedidoJSON.put("valorunitario", cadaDetallePedido.getValorunitario());
			cadaDetallePedidoJSON.put("valortotal", cadaDetallePedido.getValortotal());
			cadaDetallePedidoJSON.put("adicion", cadaDetallePedido.getAdicion());
			cadaDetallePedidoJSON.put("observacion", cadaDetallePedido.getObservacion());
			cadaDetallePedidoJSON.put("liquido", cadaDetallePedido.getLiquido());
			cadaDetallePedidoJSON.put("excepcion", cadaDetallePedido.getExcepcion());
			listJSON.add(cadaDetallePedidoJSON);
		}
		return listJSON.toJSONString();
	}

	public String EliminarDetallePedido(int iddetallepedido) {
		JSONArray listJSON = new JSONArray();
		ArrayList<Integer> idPedidos = PedidoDAO.EliminarDetallePedido(iddetallepedido);
		for (Integer cadaInteger : idPedidos) {
			JSONObject cadaIdDetallePedidoJSON = new JSONObject();
			cadaIdDetallePedidoJSON.put("iddetallepedido", cadaInteger.intValue());
			listJSON.add(cadaIdDetallePedidoJSON);
		}
		return listJSON.toJSONString();
	}

	/**
	 * Método que se encarga de permitir duplicar un iddetallepedido, validando todo
	 * lo que tiene el id pedido padre y si es posible duplicar todo lo asociado a
	 * este.
	 * 
	 * @param iddetallepedido Se recibe como parámetro el iddetallepedido asociado a
	 *                        la duplicación, desde la capa de presentación se
	 *                        permite realizar la duplicación de productos
	 *                        diferentes a adiciones y modificadores.
	 * @return Se retorna un String en formato JSON con la respuesta de cada uno de
	 *         los detalles pedidos insertados y que se tomarán como bases para
	 *         pintar el DATATABLE.
	 */
	public String DuplicarDetallePedido(int iddetallepedido, int idPedido) {
		// Utilizamos método que se encarga de retonar todos los detalles pedido
		// asignado a un grupo de pedido
		// donde podría tenerse modificadores y adiciones, retornados en un ArrayList.
		ArrayList<DetallePedido> detallesPedido = PedidoDAO.ConsultarDetallePedidoPorPadre(iddetallepedido, idPedido);
		// Se instancia ArrayList en donde se insertaran los nuevos detalles pedidos
		// productos de la duplicación
		// de los iniciales.
		ArrayList<DetallePedido> detallesPedidoNuevos = new ArrayList();
		int idDetPedIns;
		// Se lleva el control del que será el detalle pedido padre, esto se detecta por
		// el tipo de pedido.
		boolean bandDetPedido = false;
		int idDetPedidoPadre = 0;
		// Se define arreglo donde se llevaran lo iddetallepedidos nuevo y viejos
		int[][] idDetsPeds = new int[20][2];
		int contDetPeds = 0;
		// Se recorren uno a uno los detalle de pedido para insertarse como duplicado
		for (DetallePedido detPed : detallesPedido) {
			// Se realiza la inserción de de pedido, no existe inconveniente debido a que no
			// se toma el iddetallepedido
			idDetsPeds[contDetPeds][0] = detPed.getIddetallepedido();
			// Antes de realizar la inserción del detalle pedido controlaremos si es un
			// producto incluido para cambiar la información
			if (detPed.getObservacion().equals(new String("Producto Incluido-" + iddetallepedido))) {
				detPed.setObservacion("Producto Incluido-" + idDetPedidoPadre);
			}
			// Se realiza la inserción del detallepedido
			idDetPedIns = PedidoDAO.InsertarDetallePedido(detPed);
			// Se lleva registro en el array del iddetallepedido recién insertado.
			idDetsPeds[contDetPeds][1] = idDetPedIns;
			// Se lleva control de si es el detalle pedido principal con la marcación de que
			// sea sola una vez, sea tipo de prodcutos OTROS o PIZZA y adicionalmente no sea
			// un producto incluido
			if (bandDetPedido == false
					&& (detPed.getTipoProducto().equals(new String("OTROS"))
							|| detPed.getTipoProducto().equals(new String("PIZZA")))
					&& !(detPed.getObservacion().equals(new String("Producto Incluido-" + iddetallepedido)))) {
				idDetPedidoPadre = idDetPedIns;
				bandDetPedido = true;
			}
			// Se clona el objeto para este ser editado y adicionarlo al ArrayList que se
			// responderá.
			DetallePedido detPedTemp = (DetallePedido) detPed.clone();
			detPedTemp.setIddetallepedido(idDetPedIns);
			// Se agrega el detallePedido al ArrayList de respuesta
			detallesPedidoNuevos.add(detPedTemp);
			// Se lleva contador de detalles pedidos adiciones/duplicados
			contDetPeds++;
		}
		// Obtenemos ArrayList con las adiciones dado un detallepedido
		ArrayList<DetallePedidoAdicion> adicionDetallePedido = PedidoDAO.ObtenerAdicionDetallePedido(iddetallepedido);
		// Recorremos los detalles de las adiciones
		for (DetallePedidoAdicion detPedAdi : adicionDetallePedido) {
			// Nos traemos el detalle de pedido padre que significa el producto detalle
			// pedido al cual
			// esta asociada la adición.
			int idDetPedAdiAnt = detPedAdi.getIddetallepedidoadicion();
			for (int i = 0; i < contDetPeds; i++) {
				// buscamos uno a uno el arreglo donde se guardan los detalles pedidos
				if (idDetsPeds[i][0] == idDetPedAdiAnt) {
					// Se realizan los cambios en el objeto para dejar la información correcta
					detPedAdi.setIddetallepedidoadicion(idDetsPeds[i][1]);
					detPedAdi.setIddetallepedidopadre(idDetPedidoPadre);
					// Se realiza la inserción del detalle pedido adición.
					PedidoDAO.InsertarDetalleAdicion(detPedAdi);
				}

			}
		}
		// Se extrae un Array List con los modificadores de detalle pedido
		ArrayList<ModificadorDetallePedido> modificadorDetallePedido = PedidoDAO
				.ObtenerModificadorDetallePedido(iddetallepedido);
		// Se recorren uno a uno los modificadores detalle pedido.
		for (ModificadorDetallePedido modDetPed : modificadorDetallePedido) {
			int idDetPedPadAnt = modDetPed.getIddetallepedidopadre();
			for (int i = 0; i < contDetPeds; i++) {
				if (idDetsPeds[i][0] == idDetPedPadAnt) {
					modDetPed.setIddetallepedidopadre(idDetPedidoPadre);
					// Cuando se tiene un modificador detalle pedido que en el campo
					// iddetallepedidoasociado
					// es diferente de cero se tiene que asociar el iddetallepedido insertado, esto
					// se da
					// cuando hay modificadores que traen un precio adicional para la pizza.
					if (modDetPed.getIddetallepedidoasociado() != 0) {
						int idDetPedAso = modDetPed.getIddetallepedidoasociado();
						for (int j = 0; j < contDetPeds; j++) {
							if (idDetsPeds[j][0] == idDetPedAso) {
								modDetPed.setIddetallepedidoasociado(idDetsPeds[j][1]);
								;
							}
						}
					}
					PedidoDAO.InsertarModificadorDetallePedido(modDetPed);
				}

			}
		}
		JSONArray listJSON = new JSONArray();
		// Se realiza el formateo en JSON para la respuesta de los detalles pedidos
		// duplicados para que sean
		// pintados en la capa de presentación.
		for (DetallePedido cadaDetallePedido : detallesPedidoNuevos) {
			JSONObject cadaDetallePedidoJSON = new JSONObject();
			cadaDetallePedidoJSON.put("iddetallepedido", cadaDetallePedido.getIddetallepedido());
			if (cadaDetallePedido.getTipoProducto().equals(new String("PIZZA"))) {
				cadaDetallePedidoJSON.put("pizza", cadaDetallePedido.getNombreproducto());
			} else {
				cadaDetallePedidoJSON.put("otroprod", cadaDetallePedido.getNombreproducto());
			}
			cadaDetallePedidoJSON.put("cantidad", cadaDetallePedido.getCantidad());
			cadaDetallePedidoJSON.put("especialidad1", cadaDetallePedido.getNombreespecialidad1());
			cadaDetallePedidoJSON.put("especialidad2", cadaDetallePedido.getNombreespecialidad2());
			cadaDetallePedidoJSON.put("liquido", cadaDetallePedido.getLiquido());
			cadaDetallePedidoJSON.put("observacion", cadaDetallePedido.getObservacion());
			cadaDetallePedidoJSON.put("adicion", cadaDetallePedido.getAdicion());
			cadaDetallePedidoJSON.put("valorunitario", cadaDetallePedido.getValorunitario());
			cadaDetallePedidoJSON.put("valortotal", cadaDetallePedido.getValortotal());
			cadaDetallePedidoJSON.put("tipo", cadaDetallePedido.getTipoProducto());
			listJSON.add(cadaDetallePedidoJSON);
		}
		return (listJSON.toJSONString());
	}

	/**
	 * Método de la capa controladora que se encarga de retornar en formato JSON el
	 * precio asociado a una excepción de precio de especialidad y producto.
	 * 
	 * @param idespecialidad Se recibe como parámetro el idespecialidad asociado a
	 *                       la excepción de precio especialidad.
	 * @param idproducto     Se recibe como parámetro el idproducto asociado a la
	 *                       excepción de precio especialidad.
	 * @return Se retorna en un String formato json el precio asociado según los
	 *         parámetros de entrada|
	 */
	public String obtenerPrecioExcepcionEspecialidad(int idespecialidad, int idproducto) {
		JSONArray listJSON = new JSONArray();
		double precio = EspecialidadDAO.obtenerPrecioExcepcionEspecialidad(idespecialidad, idproducto);
		JSONObject precioJSON = new JSONObject();
		precioJSON.put("precio", precio);
		listJSON.add(precioJSON);
		return listJSON.toJSONString();

	}

	/** Las ubicaciones de los pedidos de domicilio de una tienda, para el mapa de calor. Ver PedidoDAO.consultarDireccionesDomicilio. */
	@SuppressWarnings("unchecked")
	public String consultarDireccionesDomicilio(String fechainicial, String fechafinal, int idTienda) {
		ArrayList<DireccionFueraZona> dirsPedido = PedidoDAO.consultarDireccionesDomicilio(fechainicial, fechafinal,
				idTienda);
		JSONArray listJSON = new JSONArray();
		for (DireccionFueraZona dirTemp : dirsPedido) {
			JSONObject resultadoJSON = new JSONObject();
			resultadoJSON.put("idpedido", dirTemp.getId());
			resultadoJSON.put("direccion", dirTemp.getDireccion());
			resultadoJSON.put("municipio", dirTemp.getMunicipio());
			resultadoJSON.put("latitud", dirTemp.getLatitud());
			resultadoJSON.put("longitud", dirTemp.getLongitud());
			resultadoJSON.put("nombre", dirTemp.getNombre());
			resultadoJSON.put("apellido", dirTemp.getApellido());
			resultadoJSON.put("fechapedido", dirTemp.getFechaIngreso());
			resultadoJSON.put("valor", dirTemp.getValor());
			listJSON.add(resultadoJSON);
		}
		return listJSON.toJSONString();
	}

	public String ConsultarDireccionesPedido(String fechainicial, String fechafinal, String idMunicipio,
			String idTienda, String horaIni, String horaFin) {
		ArrayList<DireccionFueraZona> dirsPedido = PedidoDAO.ConsultarDireccionesPedido(fechainicial, fechafinal,
				idMunicipio, idTienda, horaIni, horaFin);
		JSONArray listJSON = new JSONArray();
		JSONObject ResultadoJSON = new JSONObject();
		for (DireccionFueraZona dirTemp : dirsPedido) {
			ResultadoJSON = new JSONObject();
			ResultadoJSON.put("idpedido", dirTemp.getId());
			ResultadoJSON.put("direccion", dirTemp.getDireccion());
			ResultadoJSON.put("municipio", dirTemp.getMunicipio());
			ResultadoJSON.put("idcliente", dirTemp.getIdCliente());
			ResultadoJSON.put("latitud", dirTemp.getLatitud());
			ResultadoJSON.put("longitud", dirTemp.getLongitud());
			ResultadoJSON.put("telefono", dirTemp.getTelefono());
			ResultadoJSON.put("nombre", dirTemp.getNombre());
			ResultadoJSON.put("apellido", dirTemp.getApellido());
			ResultadoJSON.put("fechapedido", dirTemp.getFechaIngreso());
			ResultadoJSON.put("valor", dirTemp.getValor());
			listJSON.add(ResultadoJSON);
		}
		// Tendremos una tabla temporal para reportes clientes y pedidos dentro de un
		// poligono
		TmpPedidosPoligonoDAO.limpiarTabla();
		return listJSON.toJSONString();

	}

	public String insertarTmpPedidoPoligono(int idPedido, int idCliente) {
		int respuesta = TmpPedidosPoligonoDAO.insertarTmpPedidoPoligono(idPedido, idCliente);
		JSONObject ResultadoJSON = new JSONObject();
		if (respuesta > 0) {
			ResultadoJSON.put("resultado", "OK");
		} else {
			ResultadoJSON.put("resultado", "NOK");
		}
		return (ResultadoJSON.toJSONString());
	}

	public ArrayList<Pedido> ConsultarPedidosPendientes(String fechaPed) {
		ArrayList<Pedido> pedidosPendientes = PedidoDAO.ConsultarPedidosPendientes(fechaPed);
		return (pedidosPendientes);

	}

	/**
	 * Canales desde los que puede nacer un pedido con Pago Virtual. Determinan
	 * como se le avisa al cliente el link de pago.
	 */
	private static final String CANAL_CONTACT = "CONTACT";
	private static final String CANAL_APP = "APP";
	private static final String CANAL_BOT = "BOT";

	/**
	 * Notificacion del link de pago para los pedidos del contact center.
	 *
	 * @param idLink      identificador del link en Wompi
	 * @param idCliente   cliente al que se le avisa
	 * @param linkPago    URL de pago
	 * @param idFormaPago forma de pago, para recuperar el texto configurable
	 * @param idPedido    numero del pedido
	 * @return JSON con la respuesta
	 */
	public String realizarNotificacionWompi(String idLink, int idCliente, String linkPago, int idFormaPago,
			int idPedido) {
		return (notificarLinkPago(idLink, idCliente, linkPago, idFormaPago, idPedido, CANAL_CONTACT));
	}

	/**
	 * Notificacion del link de pago indicando de que canal viene el pedido.
	 *
	 * El ultimo parametro cambio de significado el 2026-09-02: antes recibia el
	 * valor del parametro WHATSAPPEXTERNO ("S" o "N") y ahora recibe el canal
	 * ("APP" o "BOT"). El cambio es a proposito: quien llama no tiene por que saber
	 * cual parametro se consulta, y teniendo el canal el metodo decide bien.
	 *
	 * @param idLink      identificador del link en Wompi
	 * @param idCliente   cliente al que se le avisa
	 * @param linkPago    URL de pago
	 * @param idFormaPago forma de pago, para recuperar el texto configurable
	 * @param idPedido    numero del pedido
	 * @param canal       CANAL_APP o CANAL_BOT
	 * @return JSON con la respuesta
	 */
	public String realizarNotificacionWompiParametrico(String idLink, int idCliente, String linkPago,
			int idFormaPago, int idPedido, String canal) {
		return (notificarLinkPago(idLink, idCliente, linkPago, idFormaPago, idPedido, canal));
	}

	/**
	 * Avisa al cliente su link de pago: correo siempre, y WhatsApp segun el canal.
	 *
	 * POR QUE ESTE METODO EXISTE. Antes habia dos copias de esta logica,
	 * realizarNotificacionWompi y realizarNotificacionWompiParametrico, identicas
	 * linea por linea salvo el trozo del WhatsApp. Y ahi estaba el problema: la
	 * version del contact center tenia el camino alterno -avisar por Kommo o por
	 * Brevo cuando el envio directo esta apagado- y la version de la tienda virtual
	 * y el BOT nunca lo tuvo. Como el parametro WHATSAPPEXTERNO esta en "N", esos
	 * dos canales entraban a un if que no se cumplia y salian sin hacer nada: el
	 * WhatsApp no se enviaba, no fallaba y no quedaba registro. Con una sola copia
	 * eso no puede volver a pasar.
	 *
	 * COMO SE AVISA POR CANAL:
	 *
	 *  - CONTACT y APP: se avisa por WhatsApp. Si el parametro del canal esta en
	 *    "S" sale directo por Ultramsg; si esta en "N" sale por Kommo -un correo a
	 *    la lista PARSERLINKDEPAGO que Kommo convierte en mensaje- o por Brevo,
	 *    segun CONTINGENCIALINKPAGO.
	 *  - BOT: NO se manda WhatsApp. El link ya se le muestra al cliente dentro de la
	 *    conversacion del bot con actualizarLinkPagoLeadCRMBOT, asi que mandarlo
	 *    tambien por WhatsApp se lo entregaria dos veces.
	 *
	 * @param idLink      identificador del link en Wompi
	 * @param idCliente   cliente al que se le avisa
	 * @param linkPago    URL de pago
	 * @param idFormaPago forma de pago, para recuperar el texto configurable
	 * @param idPedido    numero del pedido
	 * @param canal       CANAL_CONTACT, CANAL_APP o CANAL_BOT
	 * @return JSON con la respuesta
	 */
	private String notificarLinkPago(String idLink, int idCliente, String linkPago, int idFormaPago,
			int idPedido, String canal) {

		Cliente clienteNoti = ClienteDAO.obtenerClienteporID(idCliente);
		String telefonoCelular = clienteNoti.getTelefonoCelular();

		// El mensaje de texto quedo desactivado el 2026-09-02: el canal de SMS no se
		// esta usando. Ademas esta llamada sale a un PHP externo en plena creacion
		// del pedido, asi que si ese servicio se pone lento demora la respuesta al
		// cliente por un mensaje que nadie recibe. Se deja comentada y no se borra,
		// por si se retoma el canal.
		//
		// FormaPago formaPagoTexto = FormaPagoDAO.retornarFormaPago(idFormaPago);
		// PromocionesCtrl promoCtrl = new PromocionesCtrl();
		// String mensajeTexto = formaPagoTexto.getMensajeTexto().replace("#VINCULO", linkPago);
		// promoCtrl.ejecutarPHPEnvioMensaje("57" + telefonoCelular, mensajeTexto);

		/*
		 * El mensaje del log distingue las tres situaciones. Antes decia "el cliente
		 * no tiene correo valido" en cualquier fallo, y eso era falso justo en el
		 * caso mas comun: el correo del cliente estaba bien y lo que fallo fue el
		 * servidor. Ese mensaje queda guardado en pedido_pago_virtual, asi que la
		 * mentira quedaba archivada.
		 */
		final ResultadoCorreoLinkPago envioCorreo = enviarCorreoLinkPago(clienteNoti, idCliente, idPedido,
				linkPago, idFormaPago);
		String emailEnvio = envioCorreo.email;
		String observacionLog;
		if (emailEnvio.length() > 0) {
			observacionLog = "Se envio el correo con el link de pago a " + emailEnvio + ".";
		} else if (envioCorreo.motivoBloqueo.length() > 0) {
			// No hubo envio y no fue por un fallo: se decidio no intentarlo. El
			// motivo ya viene redactado y queda guardado tal cual, porque es lo
			// que necesita leer quien atienda al cliente despues.
			observacionLog = envioCorreo.motivoBloqueo;
		} else if (envioCorreo.resultado == ControladorEnvioCorreo.ResultadoEnvio.DIRECCION_INVALIDA) {
			observacionLog = "El correo del cliente es invalido, no se envio correo.";
		} else if (envioCorreo.resultado == null) {
			observacionLog = "El cliente no tiene correo registrado, no se envio correo.";
		} else {
			observacionLog = "No se pudo enviar el correo por una falla del servidor de correo;"
					+ " quedo reintentandose en segundo plano.";
		}

		observacionLog = observacionLog + " "
				+ avisarWhatsAppLinkPago(clienteNoti, idPedido, idCliente, linkPago, canal);

		PedidoPagoVirtual pedPagVirtual = new PedidoPagoVirtual(idPedido, emailEnvio, telefonoCelular,
				observacionLog);
		PedidoPagoVirtualDAO.insertarPedidoPagoVirtual(pedPagVirtual);
		// Al pedido le adicionamos el campo de idLink para el pago
		PedidoDAO.actualizarLinkPagoPedido(idPedido, idLink);

		JSONArray listJSON = new JSONArray();
		JSONObject precioJSON = new JSONObject();
		precioJSON.put("respuesta", "OK");
		listJSON.add(precioJSON);
		return listJSON.toJSONString();
	}

	/**
	 * Envia al cliente el correo con el link de pago.
	 *
	 * El correo anterior tenia un problema que no se veia: el unico enlace era la
	 * imagen de medios de pago. Como Gmail y Outlook bloquean imagenes por defecto
	 * cuando el remitente no esta en contactos, el cliente recibia un saludo y nada
	 * en que hacer clic. La plantilla nueva pone el enlace en un boton de texto y
	 * repite la URL escrita debajo, asi que hay como pagar sin una sola imagen.
	 *
	 * @param clienteNoti cliente destinatario
	 * @param idCliente   id del cliente, para marcar el correo si rebota
	 * @param idPedido    numero del pedido
	 * @param linkPago    URL de pago
	 * @param idFormaPago forma de pago, de donde sale el texto configurable
	 * @return el correo al que se envio y el motivo, si no se pudo
	 */
	private ResultadoCorreoLinkPago enviarCorreoLinkPago(Cliente clienteNoti, int idCliente, int idPedido,
			String linkPago, int idFormaPago) {

		/*
		 * Si el cliente no tiene correo, o lo que tiene no sirve, no se intenta el
		 * envio. Antes la revision era solo que contuviera una arroba, asi que
		 * direcciones como "juan perez@gmail.com" o "juan@gmail" pasaban, se
		 * gastaba una conexion SMTP y el fallo terminaba generando una alarma por
		 * algo que se sabia desde el principio.
		 *
		 * Se separan las dos situaciones porque no significan lo mismo. Sin correo
		 * no hay nada que reprocharle al dato; con un correo mal escrito si, y por
		 * eso ese caso si marca el cliente.
		 */
		String correoCliente = clienteNoti.getEmail();
		if (correoCliente == null || correoCliente.trim().length() == 0) {
			// resultado en null: el cliente no tiene correo, no es que algo fallara
			return (new ResultadoCorreoLinkPago("", null));
		}
		correoCliente = correoCliente.trim();

		if (!ControladorEnvioCorreo.esDireccionValida(correoCliente)) {
			ClienteDAO.marcarCorreoIncorrecto(idCliente);
			System.out.println("Link de pago del pedido " + idPedido + ": no se intenta el envio, la direccion \""
					+ correoCliente + "\" del cliente " + idCliente + " no es valida.");
			return (new ResultadoCorreoLinkPago("",
					ControladorEnvioCorreo.ResultadoEnvio.DIRECCION_INVALIDA));
		}

		/*
		 * Una direccion bien escrita puede no existir, y eso no se sabe al enviar:
		 * el servidor SMTP acepta el correo y el rebote llega minutos despues. Por
		 * eso aqui se consulta lo que ya se aprendio de rebotes anteriores en vez
		 * de volver a averiguarlo a costa del cliente.
		 */
		final String motivoBloqueo = motivoNoEnviarLinkPago(idPedido, correoCliente);
		if (motivoBloqueo.length() > 0) {
			System.out.println("Link de pago del pedido " + idPedido + ": no se intenta el envio a \""
					+ correoCliente + "\". " + motivoBloqueo);
			return (new ResultadoCorreoLinkPago("", null, motivoBloqueo));
		}

		try {
			String cuentaCorreo = ParametrosDAO.retornarValorAlfanumerico("CUENTACORREOWOMPI");
			String claveCorreo = ParametrosDAO.retornarValorAlfanumerico("CLAVECORREOWOMPI");
			String imagenPago = ParametrosDAO.retornarValorAlfanumerico("IMAGENPAGOWOMPI");
			String urlLogo = ParametrosDAO.retornarValorAlfanumerico("IMAGENLOGOCORREO");

			// El texto de presentacion sigue saliendo de forma_pago.mensaje_correo para
			// que se pueda cambiar sin desplegar. Se le quita el token #VINCULO porque
			// el link ya va en el boton: dejarlo pondria la URL cruda en la mitad de
			// una frase.
			String mensajeIntro = "";
			FormaPago formaPagoNoti = FormaPagoDAO.retornarFormaPago(idFormaPago);
			if (formaPagoNoti != null && formaPagoNoti.getMensajeCorreo() != null) {
				mensajeIntro = formaPagoNoti.getMensajeCorreo().replace("#VINCULO", "").trim();
			}

			Correo correo = new Correo();
			correo.setUsuarioCorreo(cuentaCorreo);
			correo.setContrasena(claveCorreo);
			correo.setAsunto(PlantillaCorreoLinkPago.asunto(idPedido));
			correo.setMensaje(PlantillaCorreoLinkPago.cuerpo(
					clienteNoti.getNombres() + " " + clienteNoti.getApellidos(),
					idPedido, linkPago, mensajeIntro, urlLogo, imagenPago));

			ArrayList correos = new ArrayList();
			correos.add(correoCliente);

			/*
			 * Solo se marca el correo del cliente como incorrecto cuando de verdad
			 * lo es. Antes se marcaba ante cualquier fallo del envio, y eso
			 * significaba que un timeout del SMTP -cinco segundos de lentitud de
			 * Gmail- dejaba marcado como incorrecto el correo de un cliente que
			 * estaba perfecto. El campo email_correcto es un dato del cliente, no
			 * un registro de que la red se puso lenta.
			 *
			 * Una falla transitoria no toca al cliente: el correo queda
			 * reintentandose en segundo plano y la direccion no es el problema.
			 *
			 * Se usa enviarConReintentos y no un solo intento. El primer intento
			 * sigue siendo rapido, con la espera corta, porque esto se dispara con
			 * un asesor mirando la pantalla y desde el ciclo de la tienda virtual.
			 * Si ese intento falla por algo pasajero, los reintentos siguen aparte
			 * con espera larga, y el cliente recibe su link unos segundos despues
			 * en vez de nunca.
			 */
			final ControladorEnvioCorreo.ResultadoEnvio resultado =
					new ControladorEnvioCorreo(correo, correos).enviarConReintentos();

			if (resultado == ControladorEnvioCorreo.ResultadoEnvio.DIRECCION_INVALIDA) {
				ClienteDAO.marcarCorreoIncorrecto(idCliente);
				System.out.println("Link de pago del pedido " + idPedido + ": la direccion " + correoCliente
						+ " es invalida, se marca el cliente " + idCliente);
				return (new ResultadoCorreoLinkPago("", resultado));
			}
			if (resultado != ControladorEnvioCorreo.ResultadoEnvio.ENVIADO) {
				System.out.println("Link de pago del pedido " + idPedido + ": el primer intento a " + correoCliente
						+ " fallo por " + resultado + ". Quedo reintentandose en segundo plano."
						+ " No se marca el cliente, la direccion no es el problema.");
				return (new ResultadoCorreoLinkPago("", resultado));
			}
			return (new ResultadoCorreoLinkPago(correoCliente, resultado));

		} catch (Exception e) {
			System.out.println("Error enviando el correo del link de pago del pedido " + idPedido
					+ ": " + e.toString());
			return (new ResultadoCorreoLinkPago("",
					ControladorEnvioCorreo.ResultadoEnvio.FALLA_TRANSITORIA));
		}
	}

	/** Tope de envios del link del mismo pedido a la misma direccion, si no hay parametro. */
	private static final int TOPE_ENVIOS_LINK_PAGO_POR_DEFECTO = 3;

	/**
	 * Por que NO se le debe mandar el link de pago a esta direccion, o cadena
	 * vacia si si se puede.
	 *
	 * POR QUE EXISTE ESTE METODO, Y POR QUE UNO SOLO
	 *
	 * El link de pago sale por tres caminos -la creacion del pedido, la
	 * recreacion del link y el reenvio manual- y los tres mandan el mismo correo
	 * a la misma persona. Si la revision viviera en cada uno, bastaria con que a
	 * uno se le olvidara para que el control no sirviera: ya paso con el
	 * WhatsApp, donde habia dos copias del aviso y a una le faltaba el camino
	 * alterno. La decision vive aqui y los tres preguntan.
	 *
	 * SON DOS CONTROLES DISTINTOS, no dos formas del mismo:
	 *
	 *  1. La direccion ya reboto DURO antes: se sabe que no existe o que no
	 *     recibe. Insistir no la va a revivir, y de paso quema la reputacion del
	 *     dominio, que es lo que mira Gmail para mandar a spam. Ahi no se pierde
	 *     este correo: se pierden los que si importan.
	 *  2. Ya se le mando varias veces a esa misma direccion el link de ESTE
	 *     pedido. Esto atrapa el caso que el control anterior no puede ver,
	 *     que es el comun: una direccion que rebota por primera vez y de la que
	 *     todavia no se ha aprendido nada.
	 *
	 * El tope sale del parametro TOPEENVIOSLINKPAGOCORREO para poder subirlo o
	 * bajarlo sin desplegar; si no esta, son 3.
	 *
	 * @param idPedido pedido del link
	 * @param email    direccion a la que se quiere enviar
	 * @return el motivo para no enviar, listo para mostrar y para el log, o ""
	 */
	private String motivoNoEnviarLinkPago(int idPedido, String email) {

		if (CorreoRebotadoDAO.esRebotadoDuro(email)) {
			String motivo = CorreoRebotadoDAO.motivoRebote(email);
			return ("La direccion " + email + " ya reboto antes y no esta recibiendo correo"
					+ (motivo.length() > 0 ? " (" + motivo + ")" : "")
					+ ". No se intento el envio.");
		}

		int tope = ParametrosDAO.retornarValorNumerico("TOPEENVIOSLINKPAGOCORREO");
		if (tope <= 0) {
			tope = TOPE_ENVIOS_LINK_PAGO_POR_DEFECTO;
		}
		int yaEnviados = PedidoPagoVirtualDAO.contarEnviosACorreo(idPedido, email);
		if (yaEnviados >= tope) {
			return ("Ya se le envio " + yaEnviados + " veces el link de este pedido a " + email
					+ ". No se intento el envio otra vez.");
		}

		return ("");
	}

	/**
	 * Resultado del envio del correo del link de pago.
	 *
	 * Hacen falta los dos datos juntos. El correo, para guardarlo en
	 * pedido_pago_virtual, y el motivo, para poder decir en el log que fue lo que
	 * paso. Antes el metodo retornaba solo una cadena vacia en cualquier fallo, y
	 * quien llamaba lo traducia a "el cliente no tiene correo valido", que era
	 * falso justo en el caso mas comun: el correo estaba bien y fallo el servidor.
	 *
	 * Se resuelve con este objeto y no con un campo de la clase porque PedidoCtrl
	 * atiende peticiones concurrentes, y un campo compartido se pisaria entre
	 * hilos.
	 */
	private static class ResultadoCorreoLinkPago {

		/** Correo al que se envio, o cadena vacia si no salio. */
		private final String email;

		/** Motivo del fallo, o null si el cliente no tenia correo registrado. */
		private final ControladorEnvioCorreo.ResultadoEnvio resultado;

		/**
		 * Por que ni siquiera se intento, ya redactado; vacio si se intento.
		 *
		 * Va como texto y no como un valor mas de ResultadoEnvio a proposito: ese
		 * enum describe cosas que le pasan al ENVIO, y aqui no hubo envio. Meterlo
		 * ahi obligaria a revisar cada sitio que lo consulta, que son varios y
		 * ninguno tiene que ver con el link de pago.
		 */
		private final String motivoBloqueo;

		private ResultadoCorreoLinkPago(String email, ControladorEnvioCorreo.ResultadoEnvio resultado) {
			this(email, resultado, "");
		}

		private ResultadoCorreoLinkPago(String email, ControladorEnvioCorreo.ResultadoEnvio resultado,
				String motivoBloqueo) {
			this.email = email;
			this.resultado = resultado;
			this.motivoBloqueo = (motivoBloqueo == null) ? "" : motivoBloqueo;
		}
	}

	/**
	 * Avisa el link de pago por WhatsApp, segun el canal del pedido.
	 *
	 * @param clienteNoti cliente destinatario
	 * @param idPedido    numero del pedido
	 * @param idCliente   id del cliente
	 * @param linkPago    URL de pago
	 * @param canal       CANAL_CONTACT, CANAL_APP o CANAL_BOT
	 * @return texto para la observacion del log, describiendo que se hizo
	 */
	private String avisarWhatsAppLinkPago(Cliente clienteNoti, int idPedido, int idCliente,
			String linkPago, String canal) {

		// En el BOT el link ya se le muestra al cliente en la conversacion, asi que
		// mandarlo tambien por WhatsApp se lo entregaria dos veces.
		if (CANAL_BOT.equals(canal)) {
			return ("Canal BOT: el link se muestra en la conversacion, no se envia WhatsApp.");
		}

		// Cada canal tiene su propio interruptor. Antes cada llamador leia el
		// parametro y se lo pasaba a este metodo, y por eso la tienda virtual acabo
		// consultando el del contact center: ahora la decision vive en un solo lugar.
		String nombreParametro = CANAL_CONTACT.equals(canal)
				? "WHATSAPPEXTERNOCONTACT"
				: "WHATSAPPEXTERNO";

		String envioDirecto = ParametrosDAO.retornarValorAlfanumerico(nombreParametro);
		if (envioDirecto == null || envioDirecto.trim().length() == 0) {
			envioDirecto = "S";
		}

		String nombreCliente = clienteNoti.getNombres() + " " + clienteNoti.getApellidos();

		if (envioDirecto.equals("S")) {
			notificarWhatsAppUltramsg(nombreCliente, idPedido, idCliente, linkPago);
			return ("WhatsApp enviado directo por Ultramsg.");
		}

		// Con el envio directo apagado se usa el tercero: Kommo por correo, o Brevo.
		String contingencia = ParametrosDAO.retornarValorAlfanumerico("CONTINGENCIALINKPAGO");
		if (contingencia == null) {
			contingencia = "N";
		}

		if (contingencia.equals("N")) {
			// Kommo recibe un correo con los datos y lo convierte en el mensaje de
			// WhatsApp. Este correo NO va al cliente: va a la lista PARSERLINKDEPAGO.
			try {
				String cuentaCorreo = ParametrosDAO.retornarValorAlfanumerico("CUENTACORREOWOMPI");
				String claveCorreo = ParametrosDAO.retornarValorAlfanumerico("CLAVECORREOWOMPI");
				Correo correo = new Correo();
				correo.setAsunto("Pizza Americana link de pago pedido # " + idPedido);
				correo.setContrasena(claveCorreo);
				correo.setUsuarioCorreo(cuentaCorreo);
				// El formato de este cuerpo lo parsea Kommo: no se debe cambiar sin
				// ajustar alla, o el mensaje al cliente sale incompleto.
				correo.setMensaje("Cordial Saludo \n <br>"
						+ "Nombre Cliente:" + nombreCliente + " \n <br>"
						+ "Link de pago:" + linkPago + " \n <br>"
						+ "Numero Telefono:" + clienteNoti.getTelefonoCelular() + " \n <br>"
						+ "email:" + clienteNoti.getEmail() + " \n <br>");
				ArrayList correos = GeneralDAO.obtenerCorreosParametro("PARSERLINKDEPAGO");
				boolean enviado = new ControladorEnvioCorreo(correo, correos).enviarCorreo();
				return (enviado
						? "WhatsApp solicitado a Kommo por correo."
						: "No se pudo avisar a Kommo, el cliente quedo sin WhatsApp.");
			} catch (Exception e) {
				System.out.println("Error avisando a Kommo el link de pago del pedido " + idPedido
						+ ": " + e.toString());
				return ("Error avisando a Kommo, el cliente quedo sin WhatsApp.");
			}
		}

		try {
			Map<String, Object> params = Map.of("link", linkPago);
			enviarMensajeWhatsAppBrevo(38, clienteNoti.getTelefonoCelular(), params);
			return ("WhatsApp enviado por Brevo.");
		} catch (Exception e) {
			System.out.println("Error enviando el WhatsApp por Brevo del pedido " + idPedido
					+ ": " + e.toString());
			return ("Error enviando por Brevo, el cliente quedo sin WhatsApp.");
		}
	}

	/**
	 * Método que tendrá como objetivo realizar una renotificación al cliente
	 * despues de 20 minutos con el fin de recordar a este el pago
	 * 
	 * @param idLink
	 * @param idCliente
	 * @param linkPago
	 * @param idFormaPago
	 * @param idPedido
	 * @return
	 */
	public String realizarRenotificacionWompi(String idLink, int idCliente, String linkPago, int idPedido) {
		String observacionLog = "";
		String emailEnvio = "";
		// Comenzamos por consultar al cliente para recuperar la información de correo
		// electrónico y número celular
		Cliente clienteNoti = ClienteDAO.obtenerClienteporID(idCliente);
		// Obtenemos la forma de pago
		PromocionesCtrl promoCtrl = new PromocionesCtrl();
		// Procesamos los mensajes de texto y correo electrónico
		//El tiempo sale del parametro, no de un numero en medio de la frase: antes
		//aqui decia 20, en el correo 10, y el pedido se cancelaba a los 30. Tres
		//cifras distintas para el mismo cliente.
		int minutosRestantes = utilidadesCC.TiemposPagoVirtual.minutosRestantes();
		String mensajeTexto = "Pizza Americana: aun no registramos el pago de tu pedido #" + idPedido
				+ ". Te quedan " + minutosRestantes + " minutos para pagarlo aqui: "
				+ linkPago;
		String telefonoCelular = clienteNoti.getTelefonoCelular();
		// Envío del mensaje de Texto
		promoCtrl.ejecutarPHPEnvioMensaje("57" + telefonoCelular, mensajeTexto);

		// ENVIAREMOS MENSAJE DE WHATSAPP
		OkHttpClient client = utilidadesCC.ClientesHttp.ok();

		okhttp3.MediaType mediaType = okhttp3.MediaType.parse("application/x-www-form-urlencoded");
		String mensajeEvidencia = "token=tjjy9tki646vwazi&to=+57" + telefonoCelular + "&body=" + mensajeTexto
				+ " &priority=1&referenceId=";
		RequestBody body = RequestBody.create(mediaType, "token=tjjy9tki646vwazi&to=+57" + telefonoCelular + "&body="
				+ mensajeTexto + " &priority=1&referenceId=");
		Request request = new Request.Builder().post(body)
				.addHeader("content-type", "application/x-www-form-urlencoded").build();
		try (okhttp3.Response response = client.newCall(request).execute()) {
			// Solicitud completada y socket cerrado automáticamente
		} catch (Exception e) {
			System.out.println("ERROR " + e.toString());
			// Recuperar la lista de distribución para este correo
			ArrayList correos = GeneralDAO.obtenerCorreosParametro("REPORTEVIRTUALSINPAGO");
			Date fecha = new Date();
			Correo correo = new Correo();
			CorreoElectronico infoCorreo = ControladorEnvioCorreo.recuperarCorreo("CUENTACORREOREPORTES",
					"CLAVECORREOREPORTE");
			correo.setAsunto("Ojo error en servicio de Whatsapp  " + fecha.toString());
			correo.setContrasena(infoCorreo.getClaveCorreo());
			correo.setUsuarioCorreo(infoCorreo.getCuentaCorreo());
			correo.setMensaje("Se presenta error en servicio de API de WhatsApp. " + e.toString() + mensajeEvidencia);
			ControladorEnvioCorreo contro = new ControladorEnvioCorreo(correo, correos);
			contro.enviarCorreo();
		}
		//

		observacionLog = "Se envio mensaje de texto.";
		// Vamos a verificar si el cliente tiene correo electrónico para enviarlo si es
		// el caso
		if (clienteNoti.getEmail() != null) {
			if (clienteNoti.getEmail().length() > 0) {
				observacionLog = observacionLog + " Se tiene email para enviar.";
				String cuentaCorreo = ParametrosDAO.retornarValorAlfanumerico("CUENTACORREOWOMPI");
				String claveCorreo = ParametrosDAO.retornarValorAlfanumerico("CLAVECORREOWOMPI");
				String urlLogo = ParametrosDAO.retornarValorAlfanumerico("URLLOGOCORREO");
				String imagenPago = ParametrosDAO.retornarValorAlfanumerico("IMAGENMEDIOSPAGO");
				//El recordatorio usa la misma plantilla del primer correo del link.
				//Antes se armaba a mano y lo unico en que se podia hacer clic era una
				//IMAGEN: Gmail bloquea las imagenes remotas por defecto, asi que al
				//cliente le llegaba un correo sin nada donde pulsar, justo cuando lo
				//que se le esta pidiendo es que pague.
				String mensajeIntro = "Todavia no hemos registrado el pago de tu pedido. Te quedan "
						+ minutosRestantes + " minutos para completarlo y que empecemos a prepararlo.";
				Correo correo = new Correo();
				correo.setAsunto("Tu pedido #" + idPedido + " esta esperando el pago");
				ArrayList correos = new ArrayList();
				String correoEle = clienteNoti.getEmail();
				emailEnvio = correoEle;
				correos.add(correoEle);
				correo.setContrasena(claveCorreo);
				correo.setUsuarioCorreo(cuentaCorreo);
				correo.setMensaje(utilidadesCC.PlantillaCorreoLinkPago.cuerpo(
						clienteNoti.getNombres() + " " + clienteNoti.getApellidos(),
						idPedido, linkPago, mensajeIntro, urlLogo, imagenPago));
				ControladorEnvioCorreo contro = new ControladorEnvioCorreo(correo, correos);
				// Agregamos control para que verifique con que método debe hacer el envío
				if (cuentaCorreo.contains("@gmail.com")) {
					contro.enviarCorreo();
				} else {
					contro.enviarCorreo();
				}
				observacionLog = observacionLog + " Se intento realizar el envío del correo electrónico.";
			}
		}
		PedidoPagoVirtual pedPagVirtual = new PedidoPagoVirtual(idPedido, emailEnvio, telefonoCelular, observacionLog);
		PedidoPagoVirtualDAO.insertarPedidoPagoVirtual(pedPagVirtual);
		// Al pedido le adicionamos el campo de idLink para el pago
		PedidoDAO.actualizarLinkPagoPedido(idPedido, idLink);
		JSONArray listJSON = new JSONArray();
		JSONObject precioJSON = new JSONObject();
		precioJSON.put("respuesta", "OK");
		listJSON.add(precioJSON);
		return listJSON.toJSONString();
	}

	public boolean notificarWhatsAppPagorVirtual() {
		return (true);
	}

	public String realizarCancelacionWompi(int idCliente, int idPedido) {
		String observacionLog = "";
		String emailEnvio = "";
		//Lo primero: cerrarle los links de pago, antes de avisarle nada a nadie. El
		//vencimiento que lleva el link no se ve por ninguna parte -la pantalla de
		//Wompi abre igual y el API sigue diciendo "active": true-, asi que el unico
		//candado que se puede comprobar despues es este. Son todos los links del
		//pedido, no el ultimo: el aviso de los 20 minutos vuelve a crear el link.
		//Si Wompi no contesta, la cancelacion sigue: nunca puede quedar un pedido a
		//medio cancelar por una llamada a un tercero.
		int linksCerrados = utilidadesCC.LinkPagoWompi.desactivarLinksDelPedido(idPedido);
		observacionLog = "Links de pago desactivados: " + linksCerrados + ". ";
		// Comenzamos por consultar al cliente para recuperar la información de correo
		// electrónico y número celular
		Cliente clienteNoti = ClienteDAO.obtenerClienteporID(idCliente);
		// Obtenemos la forma de pago
		PromocionesCtrl promoCtrl = new PromocionesCtrl();
		// Procesamos los mensajes de texto y correo electrónico
		//El tiempo sale del parametro: antes decia 40 y el pedido se cancelaba a
		//los 50. Al cliente se le daba una cifra que no era.
		int minutosEspera = utilidadesCC.TiemposPagoVirtual.minutosCancela();
		//El mensaje corto tambien invita a recuperar el pedido. Antes solo avisaba
		//que se habia cancelado: cerraba la puerta en el mismo momento en que la
		//venta se estaba perdiendo.
		String mensajeTexto = "Pizza Americana: no alcanzamos a recibir el pago de tu pedido #" + idPedido
				+ ". Tu pedido sigue guardado, llamanos al 604 4444553 y lo reactivamos.";
		String telefonoCelular = clienteNoti.getTelefonoCelular();
		// Envío del mensaje de Texto
		promoCtrl.ejecutarPHPEnvioMensaje("57" + telefonoCelular, mensajeTexto);
		observacionLog = observacionLog + "Se envio mensaje de texto.";
		// Vamos a verificar si el cliente tiene correo electrónico para enviarlo si es
		// el caso
		if (clienteNoti.getEmail() != null) {
			if (clienteNoti.getEmail().length() > 0) {
				observacionLog = observacionLog + " Se tiene email para enviar.";
				String cuentaCorreo = ParametrosDAO.retornarValorAlfanumerico("CUENTACORREOWOMPI");
				String claveCorreo = ParametrosDAO.retornarValorAlfanumerico("CLAVECORREOWOMPI");
				Correo correo = new Correo();
				correo.setAsunto(utilidadesCC.PlantillaCorreoPedidoCancelado.asunto(idPedido));
				ArrayList correos = new ArrayList();
				String correoEle = clienteNoti.getEmail();
				emailEnvio = correoEle;
				correos.add(correoEle);
				correo.setContrasena(claveCorreo);
				correo.setUsuarioCorreo(cuentaCorreo);
				correo.setMensaje(utilidadesCC.PlantillaCorreoPedidoCancelado.cuerpo(
						clienteNoti.getNombres() + " " + clienteNoti.getApellidos(), idPedido, minutosEspera));
				ControladorEnvioCorreo contro = new ControladorEnvioCorreo(correo, correos);
				// Agregamos control para que verifique con que método debe hacer el envío
				if (cuentaCorreo.contains("@gmail.com")) {
					contro.enviarCorreo();
				} else {
					contro.enviarCorreo();
				}
				observacionLog = observacionLog + " Se intento realizar el envío del correo electrónico.";
			}
		}
		PedidoPagoVirtual pedPagVirtual = new PedidoPagoVirtual(idPedido, emailEnvio, telefonoCelular, observacionLog);
		PedidoPagoVirtualDAO.insertarPedidoPagoVirtual(pedPagVirtual);
		JSONArray listJSON = new JSONArray();
		JSONObject precioJSON = new JSONObject();
		precioJSON.put("respuesta", "OK");
		listJSON.add(precioJSON);
		return listJSON.toJSONString();
	}

	public String capturarEventoPagoWompi(String stringJSON) {
		// Debemos de procesar todo datos para extraer todo los datos requeridos
		JSONParser parser = new JSONParser();
		try {
			// De acuerdo a la definición de como se envian los eventos, extraremos
			Object objParser = parser.parse(stringJSON);
			JSONObject jsonPedido = (JSONObject) objParser;
			String evento = (String) jsonPedido.get("event");

			// Vamos extraer la informacion de DATA
			String dataJSON = (String) jsonPedido.get("data").toString();
			Object objParserData = parser.parse(dataJSON);
			JSONObject jsonTransaction = (JSONObject) objParserData;
			String dataFinal = (String) jsonTransaction.get("transaction").toString();
			// Convertimos el JSON de Data
			Object objParserTransaction = parser.parse(dataFinal);
			JSONObject jsonTransaccion = (JSONObject) objParserTransaction;
			String idLink = (String) jsonTransaccion.get("payment_link_id");
			String estado = (String) jsonTransaccion.get("status");
			String tipoPago = (String) jsonTransaccion.get("payment_method_type");
			// Posteriormente de capturada la información realizaremos un guardado de log de
			// eventos WOMPI
			if (stringJSON.length() > 5000) {
				stringJSON = stringJSON.substring(0, 5000);
			}
			LogEventoWompi logEvento = new LogEventoWompi(idLink, evento, estado, stringJSON);
			int idLogEvento = LogEventoWompiDAO.insertarLogEventoWompi(logEvento);
			// Posteriormente verificaremos si es un transacción de aprobado, y
			// verificaremos el estado del idlink
			if (evento.equals(new String("transaction.updated"))) {
				// En este punto es porque hubo el pago de una transacción
				if (estado.equals(new String("APPROVED"))) {

					// Haremos una validación de que el pago viene del datáfono virtual de WOMPI
					if (idLink.equals(new String("VPOS_MmLnoT"))) {
						long valorPagoCent = (long) jsonTransaccion.get("amount_in_cents");
						double valorPago = ((double) valorPagoCent) / 100;
						// Realizaremos la inserción del registro de lo que se pago en el datáfono
						// virtual
						PedidoPagoVirtualConsolidadoDAO.insertarPedidoPagoVirtualPagado(131313, 13, valorPago,
								valorPago, idLink, tipoPago);
					}
					// 2026-12-08: antes de marcar el pedido como pagado se compara lo pagado con lo que valia
					// el pedido. Por defecto solo registra (WOMPIMONTOMODO != 'ENFORCE'). El datafono virtual
					// (VPOS_) no tiene pedido detras: se cobra lo que el cajero digite.
					if (!idLink.startsWith("VPOS_") && !montoPagoAceptado(idLink, jsonTransaccion)) {
						JSONArray listRechazo = new JSONArray();
						JSONObject okRechazo = new JSONObject();
						okRechazo.put("respuesta", "OK");
						listRechazo.add(okRechazo);
						return listRechazo.toJSONString();
					}
					// Si el pedido asociado está en enviadoPixel = 2 es decir PENDIENTE PAGO
					// VIRTUAL, realizaremos envío del pedido a la tienda
					// y actualizaremos el estado a 1 que significa ENVIADO A TIENDA.

					// Realizaremos el llenado del campo de fechapagovirtual
					int idPedido = PedidoDAO.actualizarFechaPagoVirtual(idLink, tipoPago);
					Correo correo = new Correo();
					CorreoElectronico infoCorreo = ControladorEnvioCorreo.recuperarCorreo("CUENTACORREOWOMPI",
							"CLAVECORREOWOMPI");
					ArrayList correos = new ArrayList();
					if (idPedido > 0) {
						// Realizamos labor de envío de notificación por WhatsApp para un número de
						// pedido
						Pedido pedPagado = PedidoDAO.ConsultaPedido(idPedido);
						// Enviamos mensaje ultramsg
						if (pedPagado.getTelefono() != null) {
							if (!pedPagado.getTelefono().equals(new String(""))) {
								// #PENDIENTE REEMPLAZO HERRAMIENTA WHATSAPP
								// PedidoCtrl.enviarWhatsAppUltramsg("Querido " + pedPagado.getNombrecliente() +
								// " hemos acabado de recibir la notificación de tu pago, a partir de este
								// momento tu pedido será enviado a elaboración en una de nuestras tiendas!",
								// pedPagado.getTelefono());
							}
						}
						// Enviaremos un correo en la etapa de piloto
						correo.setAsunto("Pago idlink  " + idLink);
						String correoEle = "jubote1@gmail.com";
						correos.add(correoEle);
						correo.setContrasena(infoCorreo.getClaveCorreo());
						correo.setUsuarioCorreo(infoCorreo.getCuentaCorreo());
						correo.setMensaje(" Se realizó pago con el inLink en cuestión " + idLink);
						// ControladorEnvioCorreo contro = new ControladorEnvioCorreo(correo, correos);
						// contro.enviarCorreo();
					} else {
						// En este punto sabemos que el pago no es del contact center posiblemente, por
						// lo tanto posiblemente es de tienda
						boolean actualizaTienda = PedidoPagoVirtualConsolidadoDAO.validarPagoWompiTienda(idLink,
								tipoPago);
						if (!actualizaTienda) {
							// Controlamos el caso de que no encontró un idLink para actualizar debería de
							// notificarlo
							// Enviaremos un correo en la etapa de piloto
							correo.setAsunto("Atencion pago idlink  " + idLink + " dicho link no aparece en un pedido");
							correos = GeneralDAO.obtenerCorreosParametro("REPORTEVIRTUALSINPAGO");
							correo.setContrasena(infoCorreo.getClaveCorreo());
							correo.setUsuarioCorreo(infoCorreo.getCuentaCorreo());
							correo.setMensaje(" Se realizó pago con el inLink en cuestión " + idLink
									+ ", sin embargo en estos momentos no hay un pedido con dicho link por favor revisar.");
							ControladorEnvioCorreo contro = new ControladorEnvioCorreo(correo, correos);
							contro.enviarCorreo();
						}
					}

					// En este punto vamos a revisar el tema de como enviar el pedido a la tienda y
					// actualizar la trazabilidad del pedido DE PAGO VIRTUAL

				}
			}

		} catch (Exception e) {
			e.printStackTrace();
		}
		JSONArray listJSON = new JSONArray();
		JSONObject precioJSON = new JSONObject();
		precioJSON.put("respuesta", "OK");
		listJSON.add(precioJSON);
		return listJSON.toJSONString();
	}

	/**
	 * Compara el monto que Wompi reporta pagado con el valor del pedido del link.
	 *
	 * Veredictos: IGUAL (diferencia menor a $1), MENOR, MAYOR, MONEDA_DISTINTA. Se escribe una linea
	 * WOMPIMONTO|... por cada pago aprobado. MENOR y MONEDA_DISTINTA avisan por correo (lista del
	 * parametro REPORTEVIRTUALSINPAGO, la misma del "link sin pedido").
	 *
	 * Solo devuelve false (el pedido NO se marca pagado) si WOMPIMONTOMODO = 'ENFORCE' y el veredicto
	 * es MENOR o MONEDA_DISTINTA. Si el link no aparece, el JSON no trae el monto, o algo falla, deja
	 * pasar: esta revision nunca puede dejar de registrar un pago real.
	 *
	 * Medido del 1-sep al 7-dic-2026: 12.154 pagos con pedido, 2 con monto distinto (un pedido editado
	 * el dia del aumento de precios y uno que pago de mas).
	 */
	private boolean montoPagoAceptado(String idLink, JSONObject transaccion) {
		try {
			Object centavos = transaccion.get("amount_in_cents");
			if (!(centavos instanceof Number)) {
				return true;
			}
			Double esperado = LogEventoWompiDAO.valorEsperadoLink(idLink);
			if (esperado == null) {
				return true;
			}
			double pagado = ((Number) centavos).doubleValue() / 100;
			String moneda = (String) transaccion.get("currency");
			String veredicto;
			if (moneda != null && !moneda.equalsIgnoreCase("COP")) {
				veredicto = "MONEDA_DISTINTA";
			} else if (pagado < esperado - 1) {
				veredicto = "MENOR";
			} else if (pagado > esperado + 1) {
				veredicto = "MAYOR";
			} else {
				veredicto = "IGUAL";
			}
			String modo = ParametrosDAO.retornarValorAlfanumerico("WOMPIMONTOMODO");
			boolean enforce = modo != null && modo.trim().equalsIgnoreCase("ENFORCE");
			boolean rechaza = enforce && (veredicto.equals("MENOR") || veredicto.equals("MONEDA_DISTINTA"));
			System.out.println("WOMPIMONTO|" + new java.sql.Timestamp(System.currentTimeMillis()) + "|" + veredicto
					+ "|link=" + idLink + "|pagado=" + (long) pagado + "|esperado=" + esperado.longValue()
					+ "|moneda=" + moneda + "|modo=" + (enforce ? "ENFORCE" : "LOG") + "|"
					+ (rechaza ? "NO_MARCADO_PAGADO" : "procesado"));
			if (veredicto.equals("MENOR") || veredicto.equals("MONEDA_DISTINTA")) {
				try {
					DecimalFormat pesos = new DecimalFormat("$#,##0");
					CorreoElectronico infoCorreo = ControladorEnvioCorreo.recuperarCorreo("CUENTACORREOWOMPI",
							"CLAVECORREOWOMPI");
					Correo correo = new Correo();
					correo.setAsunto("Atencion pago Wompi con monto distinto al del pedido, link " + idLink);
					correo.setUsuarioCorreo(infoCorreo.getCuentaCorreo());
					correo.setContrasena(infoCorreo.getClaveCorreo());
					correo.setMensaje("Wompi reporto aprobado el link " + idLink + " por " + pesos.format(pagado)
							+ (moneda != null ? " " + moneda : "") + ", pero el pedido vale " + pesos.format(esperado)
							+ ". " + (rechaza
									? "El pedido NO se marco como pagado: revisar con el cliente antes de despacharlo."
									: "El pedido se marco como pagado igual (modo de solo registro): revisar."));
					new ControladorEnvioCorreo(correo, GeneralDAO.obtenerCorreosParametro("REPORTEVIRTUALSINPAGO"))
							.enviarCorreoAsincrono();
				} catch (Exception eCorreo) {
					System.out.println("WOMPIMONTO|no se pudo avisar por correo|" + eCorreo.toString());
				}
			}
			return !rechaza;
		} catch (Throwable t) {
			return true;
		}
	}

	public String capturarEventoPagoEpayco(int idOrdenComercio, int codRespuesta, String tipoPago) {
		// Dejamos un log de la operación
		LogPedidoVirtualDAO.insertarLogPedidoEpayco(
				"idOrdenComercio " + idOrdenComercio + " codRespuesta " + codRespuesta + " tipoPago " + tipoPago);
		// Debemos de procesar todo datos para extraer todo los datos requeridos
		JSONParser parser = new JSONParser();
		try {

		} catch (Exception e) {
			e.printStackTrace();
		}
		JSONArray listJSON = new JSONArray();
		JSONObject precioJSON = new JSONObject();
		precioJSON.put("respuesta", "OK");
		listJSON.add(precioJSON);
		return listJSON.toJSONString();
	}

	/**
	 * Avisa que llegó de la tienda virtual un pedido que no se creó, con lo que se
	 * necesita para llamar al cliente. Si la orden ya tenía un pedido (programado,
	 * o aceptado y cancelado después) lo dice, pero no lo anula.
	 *
	 * Nunca lanza: un aviso que falla no puede cortar el resto de la llamada. El
	 * correo sale en otro hilo para no demorar la respuesta a la plataforma.
	 */
	private void avisarPedidoKunoNoCreado(JSONObject orden, long idOrdenComercio, String estado) {
		System.out.println("Tienda virtual: orden " + idOrdenComercio + " en estado " + estado + ", no se crea pedido.");
		try {
			Pedido existente = PedidoDAO.ConsultaPedidoXOrden(BigInteger.valueOf(idOrdenComercio));
			CorreoElectronico infoCorreo = ControladorEnvioCorreo.recuperarCorreo("CUENTACORREOERROR",
					"CLAVECORREOERROR");
			ArrayList correos = new ArrayList();
			correos.add("jubote1@gmail.com");
			correos.add("lidercontactcenter@pizzaamericana.com.co");
			Correo correo = new Correo();
			correo.setAsunto(ReglasPedidoKuno.asuntoAviso(estado, idOrdenComercio));
			correo.setUsuarioCorreo(infoCorreo.getCuentaCorreo());
			correo.setContrasena(infoCorreo.getClaveCorreo());
			correo.setMensaje(ReglasPedidoKuno.cuerpoAviso(orden, existente.getIdpedido(),
					existente.getNumposheader() > 0));
			new ControladorEnvioCorreo(correo, correos).enviarCorreoAsincrono();
		} catch (Exception e) {
			System.out.println("No se pudo avisar el pedido no creado " + idOrdenComercio + ": " + e.toString());
		}
	}

	/**
	 * Método que se encargará de tener toda la lógica para la descomposición del
	 * JSON enviado para tomar el pedido desde el sistema de tienda virtual de KUNO.
	 * 
	 * @param stringJSON
	 * @return
	 */
	public String insertarPedidoTiendaVirtualKuno(String stringJSON, String authHeader) {
		// Realizamos la inserción de log con el JSON recibido
		LogPedidoVirtualKunoDAO.insertarLogPedidoVirtualKuno(stringJSON, authHeader);
		// El primer paso a validar es la autorización para la utilización del servicio
		// 2026-12-07: se quito el atajo authorization = "PRUEBA", que saltaba la validacion. Cualquiera en
		// internet que mandara ese encabezado podia crear pedidos reales en las tiendas. Para probar, se agrega
		// una llave de prueba en la tabla auth_kuno y se borra al terminar.
		{
			AutenticacionCtrl autCtrl = new AutenticacionCtrl();
			boolean respuesta = autCtrl.validarAuthKuno(authHeader);
			if (!respuesta) {
				Correo correo = new Correo();
				CorreoElectronico infoCorreo = ControladorEnvioCorreo.recuperarCorreo("CUENTACORREOERROR",
						"CLAVECORREOERROR");
				ArrayList correos = new ArrayList();
				correo.setAsunto("Atencion posible ataque a servicio kuno " + authHeader);
				String correoEle = "jubote1@gmail.com";
				correos.add(correoEle);
				correo.setContrasena(infoCorreo.getClaveCorreo());
				correo.setUsuarioCorreo(infoCorreo.getCuentaCorreo());
				correo.setMensaje(" Se tiene una invocación al servicio con Authorization no autorizado, el cual es  "
						+ authHeader);
				ControladorEnvioCorreo contro = new ControladorEnvioCorreo(correo, correos);
				contro.enviarCorreoAsincrono();
				return ("");
			}
		}

		// Varibles para el procesamiento del pedido
		// Variable donde quedará almacenada el idPedido creado
		int idPedidoCreado = 0;
		long idOrdenComercio = 0;
		// Variable que le asignará un id único al pedido de tienda virtual que llega
		int idInterno = 0;
		// Variable donde almacenaremos el idCliente
		int idCliente = 0;
		// Variable para almacenar el precio total
		long valorTotal = 0;
		long valorTotalContact = 0;
		String estadoPedido = "";
		boolean esProgramado = false;
		// Variable donde se almacenará la hora de programado del pedido con S o N y la
		// hora de programado
		// Inicializamos ambas variables con los valores
		String programado = "N";
		String horaProgramado = "AHORA";
		// Variable donde almacenaremos el tipoPedido
		String tipoPedido = "";
		int idTipoPedido = 1;
		// Formamos la fecha del pedido que podrá cambiar si el pedido es posfechado
		Date fechaPedido = new Date();
		DateFormat formatoFinal = new SimpleDateFormat("dd/MM/yyyy");
		String strFechaFinal = formatoFinal.format(fechaPedido);

		// Comenzaremos a parsear el JSON que nos llego
		JSONParser parser = new JSONParser();
		try {
			// Realizamos el parseo del primer nivel del JSON
			Object objParser = parser.parse(stringJSON);
			JSONObject jsonGeneral = (JSONObject) objParser;
			// Descomponemos la información de orders que es donde está agrupado toda la
			// info del pedido
			String ordersJSON = (String) jsonGeneral.get("orders").toString();
			Object objParserOrders = parser.parse(ordersJSON);
			JSONArray jsonOrdersArray = (JSONArray) objParserOrders;
			// Recorremos el arreglo
			for (int i = 0; i < jsonOrdersArray.size(); i++) {
				// Tomamos el elemento para procesar
				JSONObject objTemp = (JSONObject) jsonOrdersArray.get(i);
				// Comenzamos capturando la información del cliente del pedido
				// Capturamos el número de orden en el ecommerce
				idOrdenComercio = (long) objTemp.get("id");
				valorTotal = (long) objTemp.get("total_price");
				// Agregamos análisis para programación de pedidos y si el pedido está aceptado
				esProgramado = (boolean) objTemp.get("for_later");
				estadoPedido = (String) objTemp.get("status");
				// Solo crea pedido lo que la tienda virtual da por bueno ("accepted", o el
				// programado que llega "pending"). Un "timed_out" o un "rejected" no crea
				// nada y se avisa. Ver ReglasPedidoKuno.
				ReglasPedidoKuno.Accion accion = ReglasPedidoKuno.decidir(estadoPedido, esProgramado);
				if (accion == ReglasPedidoKuno.Accion.IGNORAR) {

				} else if (accion == ReglasPedidoKuno.Accion.AVISAR_SIN_CREAR) {
					// A propósito NO se anota en pedido_tienda_virtual: si la misma orden
					// llega después como "accepted", tiene que crearse.
					avisarPedidoKunoNoCreado(objTemp, idOrdenComercio, estadoPedido);
				} else {
					// Definimos variable que nos indicará para que estado va el pedido la
					// inicializamos el 2
					int idEstadoPedido = 2;
					// Insertamos la traza inicial del pedido y retornamos el id
					idInterno = PedidoTiendaVirtualDAO.insertarPedidoTiendaVirtual(((Long) idOrdenComercio).intValue());
					// Controlaremos si idInterno es cero para no continuar con la inserción
					if (idInterno == 0 && !esProgramado) {
						Correo correo = new Correo();
						CorreoElectronico infoCorreo = ControladorEnvioCorreo.recuperarCorreo("CUENTACORREOERROR",
								"CLAVECORREOERROR");
						ArrayList correos = new ArrayList();
						correo.setAsunto("Tienda virtual kuno intento pedido duplicado   " + idOrdenComercio);
						String correoEle = "jubote1@gmail.com";
						correos.add(correoEle);
						correo.setContrasena(infoCorreo.getClaveCorreo());
						correo.setUsuarioCorreo(infoCorreo.getCuentaCorreo());
						correo.setMensaje(" Se tuvo problema creando el pedido   " + idOrdenComercio
								+ " dado que ya esta creado y se estaba intentando duplicar.");
						ControladorEnvioCorreo contro = new ControladorEnvioCorreo(correo, correos);
						contro.enviarCorreoAsincrono();
					} else if (idInterno == 0 && esProgramado && estadoPedido.equals(new String("accepted"))) {
						// Deberíamos de incluir la lógica para decir que es un pedido programado y fue
						// aceptado
						PedidoDAO.actualizarProgramadoFinalizado((int) idOrdenComercio);
					} else {
						// Vamos a revisar si el pedido es programado
						if (esProgramado) {
							idEstadoPedido = 5;
							programado = "S";
							// En este punto vamos a tener la lógica para extraer la fecha del pedido
							// programado requerimos tomar
							// para cuando está programado el pedido
							// Tenemos en cuenta que esto viene según la fecha ZULU
							String strFechaPreparacionZulu = (String) objTemp.get("fulfill_at");
							// otra prueba
							DateFormat utcFormato = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'");
							utcFormato.setTimeZone(TimeZone.getTimeZone("UTC"));
							Date fechaUTC = utcFormato.parse(strFechaPreparacionZulu);
							DateFormat localFormato = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS");
							Calendar calendar = Calendar.getInstance();
							localFormato.setTimeZone(calendar.getTimeZone());
							String strFechaLocal = localFormato.format(fechaUTC);
							Date fechaLocal = localFormato.parse(strFechaLocal);
							// Ya tenemos la fecha para la cual es el pedido vamos a sacar la hora con
							// minutos
							calendar.setTime(fechaLocal);
							int hora = calendar.get(Calendar.HOUR_OF_DAY);
							int minutos = calendar.get(Calendar.MINUTE);
							if (hora < 10) {
								horaProgramado = "0" + Integer.toString(hora);
							} else {
								horaProgramado = Integer.toString(hora);
							}
							if (minutos < 10) {
								horaProgramado = horaProgramado + ":" + "0" + Integer.toString(minutos);
							} else {
								horaProgramado = horaProgramado + ":" + Integer.toString(minutos);
							}
							int mes = calendar.get(Calendar.MONTH) + 1;
							int ano = calendar.get(Calendar.YEAR);
							int dia = calendar.get(Calendar.DAY_OF_MONTH);
							String fechaPedidoPro = "";
							if (dia < 10) {
								fechaPedidoPro = "0" + Integer.toString(dia);
							} else {
								fechaPedidoPro = Integer.toString(dia);
							}
							if (mes < 10) {
								fechaPedidoPro = fechaPedidoPro + "/" + "0" + Integer.toString(mes);
							} else {
								fechaPedidoPro = fechaPedidoPro + "/" + Integer.toString(mes);
							}
							fechaPedidoPro = fechaPedidoPro + "/" + Integer.toString(ano);

							// Se hace la diferenciación que la fecha final será la del pedido programado
							strFechaFinal = fechaPedidoPro;
						}

						// Continuamos con el procesamiento del pedido
						String telefono = (String) objTemp.get("client_phone");
						String telefonoCelular = "";
						// El telefono le quitaremos el indicativo del país
						if (telefono.substring(0, 3).equals(new String("+57"))) {
							telefono = telefono.substring(3);
						}
						// Para el caso del teléfono validaremos si es un fijo
						if (telefono.trim().length() == 7) {
							// En este caso al ser un número fijo, le agregaremos el 604 que es como es
							// almacenado en el sistema de
							// contact center.
							telefono = "604" + telefono;
						} else {
							telefonoCelular = telefono;
						}
						String nombres;
						try {
							nombres = (String) objTemp.get("client_first_name");
							nombres = nombres.replaceAll("'", " ");
						} catch (Exception enombre) {
							nombres = "NO SE PUDO EXTRAR EL NOMBRE";
						}
						String apellidos;
						try {
							apellidos = (String) objTemp.get("client_last_name");
							apellidos = apellidos.replaceAll("'", " ");
						} catch (Exception enombre) {
							apellidos = "NO SE PUDO EXTRAR EL APELLIDO";
						}
						// Tendremos un trato diferencial para la dirección
						String dirRes = "";
						String ciudad = "";
						String dirAdicional = "";
						// Trabajamos sobre la dirección resumida
						// Debemos de crear otro objeto JSON
						JSONObject infoAdiDir = (JSONObject) objTemp.get("client_address_parts");
						try {
							dirRes = (String) infoAdiDir.get("street");
							dirRes = dirRes.replaceAll("'", " ");
							if (dirRes == null) {
								dirRes = "";
							}
						} catch (Exception e) {
							dirRes = "";
						}
						// Trabajamos sobre la ciudad
						try {
							ciudad = (String) infoAdiDir.get("city");
							ciudad = ciudad.replaceAll("'", " ");
							if (ciudad == null) {
								ciudad = "";
							}
						} catch (Exception e) {
							ciudad = "";
						}
						// Trabajamos sobre la info adicional
						try {
							dirAdicional = (String) infoAdiDir.get("more_address");
							dirAdicional = dirAdicional.replaceAll("'", " ");
							if (dirAdicional == null) {
								dirAdicional = "";
							}
						} catch (Exception e) {
							dirAdicional = "";
						}

						// Trabajamos sobre el campo Instrucciones
						String instrucciones = "";
						try {
							instrucciones = (String) objTemp.get("instructions");
							instrucciones = instrucciones.replaceAll("'", " ");
							if (instrucciones == null) {
								instrucciones = "";
							}
						} catch (Exception e) {
							instrucciones = "";
						}

						String direccion = (String) objTemp.get("client_address");
						direccion = direccion.replaceAll("'", " ");
						// Pendiente revisar como incorporaremos estas informaciones
						String zonaBarrio = "";
						String obsDireccion = "";
						// Tendremos unas reglas para conformar la dirección
						if (dirAdicional.equals(new String(""))) {

						} else {
							direccion = dirRes + " " + ciudad;
							obsDireccion = dirAdicional;
						}

						String email = (String) objTemp.get("client_email");
						//La plataforma manda las coordenadas como NUMERO cuando las tiene, y como
						//texto vacio cuando no. Por eso se convierten desde toString() y no
						//casteando a String: ese cast fallaba justamente con las coordenadas
						//buenas, las dejaba en cero, y el pedido se iba por la geocodificacion de
						//respaldo perdiendo la ubicacion real que la plataforma si habia enviado.
						//Se veian 2.034 ClassCastException en tres semanas por esta causa.
						double latitud = 0, longitud = 0;
						try {
							latitud = Double.parseDouble(objTemp.get("latitude").toString());
						} catch (Exception e) {
							latitud = 0;
							System.out.println("Pedido de plataforma: latitud no utilizable (" + objTemp.get("latitude") + "): " + e);
						}
						try {
							longitud = Double.parseDouble(objTemp.get("longitude").toString());
						} catch (Exception e) {
							longitud = 0;
							System.out.println("Pedido de plataforma: longitud no utilizable (" + objTemp.get("longitude") + "): " + e);
						}
						// Realizamos la intervención para tratar en el momentoen que la ubicación viene
						// en cero
						if (latitud == 0 && longitud == 0) {
							// Cambiamos para el llamado del método el resume
							UbicacionCtrl ubicacion = new UbicacionCtrl();
							Ubicacion ubicaResp = ubicacion.ubicarDireccionEnTiendaBatch(direccion, ciudad, null);
							latitud = ubicaResp.getLatitud();
							longitud = ubicaResp.getLongitud();

//							//Realizaremos el intengo de realizar el llamado para la dirección
//							try
//							{
//							String resultado = "";
//					        String apikey ="GsNtuVVEgGawtZDJwrcB_YcNs0lQ0JcMa5UXYQZN3wU";
//					        if(ciudad.equals(new String("")))
//					        {
//					        	ciudad = "Medellín";
//					        }
//					        String dirBuscar= direccion+",Colombia,"+ ciudad +",Antioquia";
//					        String connstr = "https://geocoder.ls.hereapi.com/6.2/geocode.json?apiKey="+apikey+"&searchtext="+ URLEncoder.encode(dirBuscar,"UTF-8");
//					        //Realizamos la invocación mediante el uso de HTTPCLIENT
//							HttpClient client = utilidadesCC.ClientesHttp.apache();
//							HttpGet request = new HttpGet(connstr);
//							
//								StringBuffer retorno = new StringBuffer();
//								HttpResponse responseFinPed = client.execute(request);
//								BufferedReader rd = new BufferedReader
//									    (new InputStreamReader(
//									    		responseFinPed.getEntity().getContent()));
//								String line = "";
//								while ((line = rd.readLine()) != null) {
//									    retorno.append(line);
//									}
//								resultado = retorno.toString();
//								//Posteriormente realizamos la conversión del objeto JSON para tener la latitud y la longitud
//								Object objParserServicio = parser.parse(resultado);
//								JSONObject jsonObjectGeojsonGeneral = (JSONObject) objParserServicio;
//								String strResponse = jsonObjectGeojsonGeneral.get("Response").toString();
//								objParserServicio = parser.parse(strResponse);
//								jsonObjectGeojsonGeneral = (JSONObject) objParserServicio;
//								String strView = (String)jsonObjectGeojsonGeneral.get("View").toString();
//								objParserServicio = parser.parse(strView);
//								JSONArray View = (JSONArray) objParserServicio;
//					            JSONObject coodernadas =  new JSONObject();
//					            if (View.toString().length() > 0) {
//					            	JSONObject objTempServicio = (JSONObject) View.get(0);
//					            	String strResult = (String)objTempServicio.get("Result").toString();
//					            	objParserServicio = parser.parse(strResult);
//					            	JSONArray result = (JSONArray) objParserServicio;
//					            	objTempServicio = (JSONObject) result.get(0);
//					            	JSONObject location = (JSONObject) objTempServicio.get("Location");
//					            	String strNavigationPosition = (String)location.get("NavigationPosition").toString();
//					            	objParserServicio = parser.parse(strNavigationPosition);
//					            	JSONArray navigationPosition  = (JSONArray) objParserServicio;
//					            	objTempServicio = (JSONObject) navigationPosition.get(0);
//					            	latitud = (Double)objTempServicio.get("Latitude");
//					            	longitud = (Double)objTempServicio.get("Longitude");
//					            	//coodernadas =  View.getJSONObject(0).getJSONArray("Result").getJSONObject(0).getJSONObject("Location").getJSONArray("NavigationPosition").getJSONObject(0);
//					            } 
//
//							}catch (Exception e2) {
//						        e2.printStackTrace();
//						        System.out.println("ERROR " + e2.toString());
//						    }
						}
						tipoPedido = (String) objTemp.get("type");
						if (tipoPedido.equals(new String("delivery"))) {
							idTipoPedido = 1;
						} else if (tipoPedido.equals(new String("pickup"))) {
							idTipoPedido = 2;
						}
						// El servicio de Kuno permite identificar el restaurante con el campo
						// restaurante token

						// Capturamos el token del restaurante para conocer la tienda y el origen
						int token = Integer.parseInt(objTemp.get("restaurant_token").toString());
						HomologacionTiendaToken homoTiendaToken = HomologacionTiendaTokenDAO
								.obtenerHomologacionTiendaToken(token);
						int idTienda = homoTiendaToken.getIdtienda();
						String origenPedido = homoTiendaToken.getOrigen();

						// Vamos por la forma de pago en su homologación
						// Realizamos la captura del método de pago
						String formPagVirtual = (String) objTemp.get("payment");
						// Realizamos la homologación de la formad de pago
						ParametrosCtrl parCtrl = new ParametrosCtrl();
						int idFormaPago = parCtrl.realizarHomologacionFormaPagoTiendaVirtual(formPagVirtual);
						// Realizamos la creación de cliente y su procesamiento
						// Creamos un objeto de la clase cliente y creamos un método de se encargue de
						// procesar el cliente
						Cliente clienteVirtual = new Cliente(0, telefono, nombres, direccion, zonaBarrio, obsDireccion,
								"", idTienda);
						clienteVirtual.setApellidos(apellidos);
						clienteVirtual.setEmail(email);
						clienteVirtual.setIdtienda(idTienda);
						clienteVirtual.setLatitud((float) latitud);
						clienteVirtual.setLontitud((float) longitud);
						clienteVirtual.setTelefonoCelular(telefonoCelular);
						clienteVirtual.setPoliticaDatos("S");

						// Realizamos la validación del cliente con toda la lógica en la capa
						// Controladora de Cliente
						ClienteCtrl clienteCtrl = new ClienteCtrl();
						// Aprovecharemos que los objetos se pasan como valores por referencia por lo
						// tanto las modificaciones realizadas al objeto tendrán mucho que ver
						idCliente = clienteCtrl.validarClienteTiendaVirtualKuno(clienteVirtual, instrucciones);
						if (idCliente == 0) {
							Correo correo = new Correo();
							CorreoElectronico infoCorreo = ControladorEnvioCorreo.recuperarCorreo("CUENTACORREOERROR",
									"CLAVECORREOERROR");
							ArrayList correos = new ArrayList();
							correo.setAsunto("Error grave cliente no creado actualizado  " + idOrdenComercio);
							String correoEle = "jubote1@gmail.com";
							correos.add(correoEle);
							correos.add("lidercontactcenter@pizzaamericana.com.co");
							correo.setContrasena(infoCorreo.getClaveCorreo());
							correo.setUsuarioCorreo(infoCorreo.getCuentaCorreo());
							correo.setMensaje(
									" Se tiene un problema creando el cliente en el pedido número  " + idOrdenComercio);
							ControladorEnvioCorreo contro = new ControladorEnvioCorreo(correo, correos);
							contro.enviarCorreoAsincrono();
						}
						// Vamos a proceder a realizar el procesamiento del pedido

						// Continuamos con el procesamiento de la orden con los productos
						String ItemsJSON = (String) objTemp.get("items").toString();
						Object objParserLineItems = parser.parse(ItemsJSON);
						JSONArray jsonItemsArray = (JSONArray) objParserLineItems;

						// Vamos a proceser la fuente del pedido
						String fuentePedido = (String) objTemp.get("source");

						// Enrutador Multicanal: evalua si el pedido corre por LEGACY, PARALELO o NUEVO
						String canalPedido = (fuentePedido != null && fuentePedido.toLowerCase().contains("app")) ? "APP" : "KUNO";
						capaControladorCC.motor.EnrutadorCanalesMotor.ModoMotor modoMotor = 
								capaControladorCC.motor.EnrutadorCanalesMotor.obtenerModo(null, canalPedido, idTienda);

						boolean procesadoNuevo = false;
						if (modoMotor == capaControladorCC.motor.EnrutadorCanalesMotor.ModoMotor.NUEVO) {
							try {
								capaControladorCC.motor.KunoNuevoMotorService.ResultadoProceso resNuevo = 
										capaControladorCC.motor.KunoNuevoMotorService.procesarPedidoNuevo(
												jsonItemsArray, idTienda, clienteVirtual, strFechaFinal, idOrdenComercio,
												idTipoPedido, origenPedido, fuentePedido, idFormaPago, programado,
												horaProgramado, idEstadoPedido);
								if (resNuevo != null && resNuevo.exito && resNuevo.idPedido > 0) {
									idPedidoCreado = resNuevo.idPedido;
									valorTotalContact = (long) resNuevo.total;
									procesadoNuevo = true;
								} else {
									System.out.println("FALLO NUEVO MOTOR KUNO (" + (resNuevo != null ? resNuevo.mensaje : "nulo") 
											+ "), ejecutando FALLBACK AUTOMATICO a flujo tradicional...");
								}
							} catch (Throwable tNuevo) {
								System.out.println("EXCEPCION NUEVO MOTOR KUNO (" + tNuevo.getMessage() 
										+ "), ejecutando FALLBACK AUTOMATICO a flujo tradicional...");
								tNuevo.printStackTrace();
							}
						}

						if (!procesadoNuevo) {
							// Camino tradicional (LEGACY o Fallback de seguridad)
							// Creamos un arreglo para traer los descuentos de cupones
							ArrayList<Double> cupones = new ArrayList();
							idPedidoCreado = ingresarPedidoTiendaVirtualKuno(jsonItemsArray, idTienda, idCliente,
									strFechaFinal, idOrdenComercio, idTipoPedido, cupones, origenPedido, fuentePedido);
							// Calculamos el descuento del pedido luego de ingresado
							Double descuentoPedido = obtenerDescuentoDiarioPedidoVal(idPedidoCreado, "T");
							// En caso de que no se tenga descuento por % en lo ya establecido, revisamos si
							// hay descuento con cupón
							if (descuentoPedido == 0) {
								if (cupones.size() > 0) {
									for (int z = 0; z < cupones.size(); z++) {
										descuentoPedido = descuentoPedido + (double) cupones.get(z);
									}
								}
							}
							// Posteriormente realizamos los pasos para la finalización del pedido
							int tiempoPedido = TiempoPedidoDAO.retornarTiempoPedidoTienda(idTienda, "TIENDA_VIRTUAL");
							// Consultaremos el tiempo que la tienda está dando en el momento
							valorTotalContact = PedidoDAO.calcularTotalNetoPedido(idPedidoCreado);
							long longDescuento = descuentoPedido.longValue();
							valorTotalContact = valorTotalContact - longDescuento;
							// Realizamos un cambio temporal para evitar las diferencias pero igual seguirán
							// llegando los correos
							FinalizarPedidoTiendaVirtual(idPedidoCreado, idFormaPago, idCliente, tiempoPedido, "S",
									descuentoPedido, "DESCUENTOS GENERALES DIARIOS", (valorTotalContact), programado,
									horaProgramado, idEstadoPedido);

							// Si el modo es PARALELO, disparar auditoria en sombra de forma asincrona
							if (modoMotor == capaControladorCC.motor.EnrutadorCanalesMotor.ModoMotor.PARALELO) {
								capaControladorCC.motor.KunoNuevoMotorService.auditarParalelo(
										jsonItemsArray, idTienda, idCliente, idTipoPedido, fuentePedido,
										esProgramado, horaProgramado, idPedidoCreado, idOrdenComercio, (double) valorTotalContact);
							}
						}

						if (valorTotalContact != valorTotal) {
							// Realizamos un control para verificar si la diferencia proviene de una
							// diferencia del valor del domicilio
							if (!cobroVariosDomicilios) {
								// Realizamos la división por el valor del domicilio y si da un número entero
								Correo correo = new Correo();
								CorreoElectronico infoCorreo = ControladorEnvioCorreo
										.recuperarCorreo("CUENTACORREOERROR", "CLAVECORREOERROR");
								ArrayList correos = new ArrayList();
								correo.setAsunto("Ojo total pedido tienda virtual tiene errores en los totales  "
										+ idOrdenComercio + " PEDIDO " + idPedidoCreado);
								String correoEle = "jubote1@gmail.com";
								correos.add(correoEle);
								correo.setContrasena(infoCorreo.getClaveCorreo());
								correo.setUsuarioCorreo(infoCorreo.getCuentaCorreo());
								correo.setMensaje(" Se tiene un problema con el pedido   " + idOrdenComercio
										+ " dado que los totales no coinciden entre lo que venía en la tienda virtual y lo que arrojo la creación en el sistema de contact center.");
								ControladorEnvioCorreo contro = new ControladorEnvioCorreo(correo, correos);
								contro.enviarCorreoAsincrono();
							}
						}

						// Intervenimos cuando el idFormaPago es igual a 4 es porque es WOMPI y
						// realizaremos el envío del link del pedido para pago al cliente
						if (idFormaPago == 4) {
							// El canal define como se avisa el link. Ya no se lee aqui el
							// parametro del WhatsApp: eso lo decide notificarLinkPago, que
							// sabe cual corresponde a cada canal.
							verificarEnvioLinkPagosParametrico(idPedidoCreado, clienteVirtual, (valorTotal), idTienda,
									CANAL_APP);
						}

						// Actualizamos la fecha de procesamiento
						PedidoTiendaVirtualDAO.actualizarPedidoTiendaVirtual(idInterno, "PRO");

					}
				}
			}
		} catch (Exception e) {
			System.out.println(e.toString());
			PedidoTiendaVirtualDAO.actualizarPedidoTiendaVirtual(idInterno, "ERR");
			Correo correo = new Correo();
			CorreoElectronico infoCorreo = ControladorEnvioCorreo.recuperarCorreo("CUENTACORREOERROR",
					"CLAVECORREOERROR");
			ArrayList correos = new ArrayList();
			correo.setAsunto("Tienda virtual error creando orden   " + idOrdenComercio);
			String correoEle = "jubote1@gmail.com";
			correos.add(correoEle);
			correo.setContrasena(infoCorreo.getClaveCorreo());
			correo.setUsuarioCorreo(infoCorreo.getCuentaCorreo());
			correo.setMensaje(" Se tuvo problema creando la orden del cliente  " + idOrdenComercio);
			ControladorEnvioCorreo contro = new ControladorEnvioCorreo(correo, correos);
			contro.enviarCorreoAsincrono();
		}

		return ("");
	}

	/**
	 * Método base para la descomposición del JSON con el objetivo de extraer todos
	 * los datos necesarios para traspasar el pedido desde el ecommerce hacia el
	 * sistema de pedidos del contact center.
	 * 
	 * @param stringJSON
	 * @return
	 */
	public String insertarPedidoTiendaVirtual(String stringJSON) {
		// Formamos la fecha del pedido
		Date fechaPedido = new Date();
		DateFormat formatoFinal = new SimpleDateFormat("dd/MM/yyyy");
		String strFechaFinal = formatoFinal.format(fechaPedido);

		// Realizamos la inserción de log con el JSON recibido
		LogPedidoVirtualDAO.insertarLogPedidoVirtual(stringJSON);
		JSONParser parser = new JSONParser();
		// Variable que le asignará un id único al pedido de tienda virtual que llega
		int idInterno = 0;
		// Variable donde almacenaremos el idCliente
		int idCliente = 0;
		// Variable donde quedará almacenada el idPedido creado
		int idPedidoCreado = 0;
		long idOrdenComercio = 0;
		try {
			// Realizamos el parseo del primer nivel del JSON
			Object objParser = parser.parse(stringJSON);
			JSONObject jsonGeneral = (JSONObject) objParser;

			// Capturamos el número de orden en el ecommerce
			idOrdenComercio = (long) jsonGeneral.get("id");

			// Insertamos la traza inicial del pedido y retornamos el id
			idInterno = PedidoTiendaVirtualDAO.insertarPedidoTiendaVirtual(((Long) idOrdenComercio).intValue());

			// Comenzamos la captura de información del cliente que está agrupada en billing
			String billingJSON = (String) jsonGeneral.get("billing").toString();
			Object objParserBilling = parser.parse(billingJSON);
			JSONObject jsonBilling = (JSONObject) objParserBilling;
			String telefono = (String) jsonBilling.get("phone");
			// Para el caso del teléfono validaremos si es un fijo
			if (telefono.trim().length() == 7) {
				// En este caso al ser un número fijo, le agregaremos el 604 que es como es
				// almacenado en el sistema de
				// contact center.
				telefono = "604" + telefono;
			}
			String nombres = (String) jsonBilling.get("first_name");
			String apellidos = (String) jsonBilling.get("last_name");
			String direccion = (String) jsonBilling.get("address_1");
			String email = (String) jsonBilling.get("email");

			// Realizamos la extracción de la tienda o sitio donde se realizó la venta
			String tiendaVenta = "";
			String zonaBarrio = "";
			String obsDireccion = "";
			String strTiempoPedido = "";
			String metaDataJSON = (String) jsonGeneral.get("meta_data").toString();
			Object objParserMetaData = parser.parse(metaDataJSON);
			JSONArray jsonMetaData = (JSONArray) objParserMetaData;
			// Variable donde se almacenará como se va a pagar el pedido
			double valorFormaPago = 0;
			for (int i = 0; i < jsonMetaData.size(); i++) {
				JSONObject objTemp = (JSONObject) jsonMetaData.get(i);
				String key = (String) objTemp.get("key");
				if (key.equals(new String("_billing_sede"))) {
					tiendaVenta = (String) objTemp.get("value");
				}
				if (key.equals(new String("additional_Zona/Barrio"))) {
					zonaBarrio = (String) objTemp.get("value");
				}
				if (key.equals(new String("additional_Observación_dirección"))
						|| key.equals(new String("additional_Observacion_direccion"))) {
					obsDireccion = (String) objTemp.get("value");
				}
				if (key.equals(new String("_billing_cantidad_pago"))) {
					try {
						valorFormaPago = Double.parseDouble(objTemp.get("value").toString());
					} catch (Exception e) {
						valorFormaPago = 0;
					}
					zonaBarrio = (String) objTemp.get("value");
				}
				if (key.equals(new String("_billing_tiempo"))) {
					try {
						strTiempoPedido = (String) objTemp.get("value");
					} catch (Exception e) {
						strTiempoPedido = "50 minutos";
					}
				}
			}

			// Realizamos una serie de validaciones para poder revisar las acciones a tomar
			if (zonaBarrio.length() > 100) {
				obsDireccion = obsDireccion + " " + zonaBarrio;
				zonaBarrio = zonaBarrio.substring(0, 100);
			}

			if (obsDireccion.length() > 200) {
				obsDireccion = obsDireccion.substring(0, 200);
			}

			// Realizamos la captura del método de pago
			String formPagVirtual = (String) jsonGeneral.get("payment_method");

			// Realizamos la homologación de la formad de pago
			ParametrosCtrl parCtrl = new ParametrosCtrl();
			int idFormaPago = parCtrl.realizarHomologacionFormaPagoTiendaVirtual(formPagVirtual);

			// Realizamos la homologación de la tienda
			TiendaCtrl tiendaCtrl = new TiendaCtrl();
			int idTiendaContact = tiendaCtrl.realizarHomologacionTiendaVirtual(tiendaVenta);

			// Creamos un objeto de la clase cliente y creamos un método de se encargue de
			// procesar el cliente
			Cliente clienteVirtual = new Cliente(0, telefono, nombres, direccion, zonaBarrio, obsDireccion, "",
					idTiendaContact);
			clienteVirtual.setApellidos(apellidos);
			clienteVirtual.setEmail(email);
			clienteVirtual.setIdtienda(idTiendaContact);
			clienteVirtual.setPoliticaDatos("S");
			// Controlaremos que el teléfono tenga +57
			if (telefono.substring(0, 3).equals(new String("+57"))) {
				telefono = telefono.substring(3);
			}
			// Controlaremos que el teléfono tenga 57
			if (telefono.substring(0, 3).equals(new String("57"))) {
				telefono = telefono.substring(2);
			}

			// Realizamos modificacion para ver si podemos fijar el numero celular
			if (telefono.substring(0, 1).equals(new String("3"))) {
				clienteVirtual.setTelefonoCelular(telefono);
			}

			// Vamos a realizar la notificación del correo electrónico al cliente indicando
			// que tomamos su pedido
			notificarCorreoCliente(email, nombres + " " + apellidos, direccion, zonaBarrio, obsDireccion, telefono,
					idOrdenComercio);

			// Realizamos la validación del cliente con toda la lógica en la capa
			// Controladora de Cliente
			ClienteCtrl clienteCtrl = new ClienteCtrl();
			// Aprovecharemos que los objetos se pasan como valores por referencia por lo
			// tanto las modificaciones realizadas al objeto tendrán mucho que ver
			idCliente = clienteCtrl.validarClienteTiendaVirtual(clienteVirtual);

			// Continuamos con el procesamiento de la orden con los productos
			String lineItemsJSON = (String) jsonGeneral.get("line_items").toString();
			// Reazliamos la conversion se shipping_lines para extraer la info del domicilio
			String shippingLinesJSON = (String) jsonGeneral.get("shipping_lines").toString();
			Object objParserLineItems = parser.parse(lineItemsJSON);
			Object objParserShippingLines = parser.parse(shippingLinesJSON);
			JSONArray jsonLineItems = (JSONArray) objParserLineItems;
			JSONArray jsonShippingLines = (JSONArray) objParserShippingLines;
			idPedidoCreado = ingresarPedidoTiendaVirtual(jsonLineItems, idTiendaContact, idCliente, strFechaFinal,
					jsonShippingLines, (int) idOrdenComercio);
			// Calculamos el descuento del pedido luego de ingresado
			Double descuentoPedido = obtenerDescuentoDiarioPedidoVal(idPedidoCreado, "T");
			// Posteriormente realizamos los pasos para la finalización del pedido
			// Realizamos el procesamiento del tiempo pedido para enviarlo como parámetro
			StringTokenizer strTokenTiempo = new StringTokenizer(strTiempoPedido, " ");
			Double tiempoPedido = 0.0;
			while (strTokenTiempo.hasMoreTokens()) {
				try {
					strTiempoPedido = strTokenTiempo.nextToken();
					break;
				} catch (Exception e) {
					strTiempoPedido = "55";
				}

			}
			try {
				tiempoPedido = Double.parseDouble(strTiempoPedido);
			} catch (Exception ex) {
				tiempoPedido = 55.0;
			}
			FinalizarPedidoTiendaVirtual(idPedidoCreado, idFormaPago, idCliente, tiempoPedido, "S", descuentoPedido,
					"DESCUENTOS GENERALES DIARIOS", valorFormaPago, "N", "AHORA", 2);

			// Actualizamos la fecha de procesamiento
			PedidoTiendaVirtualDAO.actualizarPedidoTiendaVirtual(idInterno, "PRO");

		} catch (Exception e) {

			System.out.println(e.toString());
			// Actualizamos la fecha de procesamiento
			PedidoTiendaVirtualDAO.actualizarPedidoTiendaVirtual(idInterno, "ERR");
			// En fase de piloto envíamos un correo electrónico porque hubo error
			// Enviaremos un correo en la etapa de piloto
			Correo correo = new Correo();
			CorreoElectronico infoCorreo = ControladorEnvioCorreo.recuperarCorreo("CUENTACORREOERROR",
					"CLAVECORREOERROR");
			ArrayList correos = new ArrayList();
			correo.setAsunto("Tienda virtual error creando orden   " + idOrdenComercio);
			String correoEle = "jubote1@gmail.com";
			correos.add(correoEle);
			correo.setContrasena(infoCorreo.getClaveCorreo());
			correo.setUsuarioCorreo(infoCorreo.getCuentaCorreo());
			correo.setMensaje(" Se tuvo problema creando la orden del cliente  " + idOrdenComercio);
			ControladorEnvioCorreo contro = new ControladorEnvioCorreo(correo, correos);
			contro.enviarCorreo();
		}

		JSONArray listJSON = new JSONArray();
		JSONObject precioJSON = new JSONObject();
		precioJSON.put("idpedido", idPedidoCreado);
		listJSON.add(precioJSON);
		return listJSON.toJSONString();
	}

	/**
	 * Método que se encargará de todo el proceso de inserción del pedido y sus
	 * detalles de lo que viene del sistema de tienda virtual.
	 * 
	 * @param detallePedido
	 * @param idTienda
	 * @param idCliente
	 * @param fechaPedido
	 * @return
	 */
	public int ingresarPedidoTiendaVirtual(JSONArray detallePedido, int idTienda, int idCliente, String fechaPedido,
			JSONArray infoCobroDomi, int idOrdenComercio) {
		// Manejaremos una variable que nos indicará si ya cobramos domicilio para
		// cobrarlo una sola vez
		boolean cobradoDomicilio = false;
		ParametrosCtrl parCtrl = new ParametrosCtrl();
		// Procesaremos inicial el cobro o no del domicilio
		// Con la siguiente variable deberemos de validar si se debe cobrar domicilio y
		// cual sería el producto para este fin.
		int idProductoDomicilio = 0;
		String strHomDomicilio = "";
		long valorDomicilio = 0;
		// 1. Debemos extraer la información de el cobro del domicilio para el pedido
		for (int i = 0; i < infoCobroDomi.size(); i++) {
			JSONObject infoDomicilioTemp = (JSONObject) infoCobroDomi.get(i);
			// Extraremos el total del item
			strHomDomicilio = (String) infoDomicilioTemp.get("method_title");
			if (strHomDomicilio.contains("Valor del domicilio")) {
				// Sabiendo que estamos en el campo que queremos conocer, verificamos y traemos
				// el valor de domicilio
				valorDomicilio = Long.parseLong(infoDomicilioTemp.get("total").toString());
				// Si el valor de domicilio es mayor a cero deberemos de recuperar el producto
				// para agregarlo posteriormente finalizando el pedido
				if (valorDomicilio > 0) {
					idProductoDomicilio = parCtrl.homologarProductoTiendaVirtual(strHomDomicilio);
				}
				break;
			}
		}

		// 2. Traemos los productos incluidos para validación
		ArrayList<ProductoIncluido> productosIncluidos = PedidoDAO.obtenerProductosIncluidos();
		// IdPedido valor a devolver con la creación del pedido
		int idPedido = 0;
		// 3. Realizaremos la inserción del ENCABEZADO PEDIDO
		idPedido = PedidoDAO.InsertarEncabezadoPedidoTiendaVirtual(idTienda, idCliente, fechaPedido, "TIENDA VIRTUAL",
				idOrdenComercio);
		// Realizamos el recorrido de uno a uno los detalles del pedido
		// Tendremos un valor para el idPedido que crearemos una vez

		long valorTotalItemJSON = 0;
		// Definimos las variables que nos serviran para obtener el código de producto y
		// las especialidades
		int idProducto = 0;
		// Variable donde almacenaremos el idAdicion
		int idProductoAdicion = 0;
		// Variable para almacenar el tipo de liquido
		int idSaborTipoLiquido = 0;
		// Variable para almacenar el producto condimento
		int idProductoCond = 0;
		// Variable para almacenar el producto con
		int idProductoCon = 0;
		// Variable donde almacenamos el String de las adiciones
		String strAdiciones = "";
		// Variable donde almacenamos el String de modificador con
		String strModCon = "";
		int idEspecialidad = 0;
		// Agregamos la especialidad2 en caso de ser mitad y mitad
		int idEspecialidad2 = 0;
		// Tendremos una homologación del excepción de precio
		int idExcepcion = 0;
		double valorExcepcion = 0;
		// Tendremos dos variables para controlar cual mitad es la que estamos
		// procesando
		boolean mitad1, mitad2;
		boolean sel1, sel2;
		double valorUnitario = 0;
		// Variable donde extraeremos la cantidad de lo que estamos pidiendo
		double cantidad = 0;
		String sku = "";
		// Variable del detalle Pedido insertado
		int idDetInser = 0;
		// Definimos el idDetallePadre
		int idDetallepedido = 0;
		// Esta variable es para el tema del tamaño
		String tamanoPizza = "";
		for (int i = 0; i < detallePedido.size(); i++) {
			strAdiciones = "";
			strModCon = "";
			// Iniciamos la variable de control de mitades
			mitad1 = true;
			mitad2 = false;
			sel1 = true;
			sel2 = false;
			// Tendremos un arreglo con las adiciones para este line_items
			ArrayList<AdicionTiendaVirtual> adiciones = new ArrayList();
			// Tendremos un arreglo con los condimentos
			ArrayList<AdicionTiendaVirtual> modificadoresCon = new ArrayList();
			// Creamos objeto de AdicionTiendaVirtual temporal
			AdicionTiendaVirtual adiTemp = new AdicionTiendaVirtual();
			// Extraemos uno a uno los items del pedido
			JSONObject detallePedidoTemp = (JSONObject) detallePedido.get(i);
			// Extraremos el total del item
			valorTotalItemJSON = Long.parseLong(detallePedidoTemp.get("subtotal").toString());
			// Extreamos la cantidad
			long tmp = (long) detallePedidoTemp.get("quantity");
			Long lngCantidad = Long.valueOf(tmp);
			cantidad = lngCantidad.doubleValue();
			// Extraemos el código SKU que nos dará pistas de lo que tiene el item
			sku = (String) detallePedidoTemp.get("sku");
			// Una vez obtenido el SKU podemos detectar varias cosas
			// Si la longitud es igual a 3 significa que es un producto de los solos
			// Llevamos a cero ambos valores
			idProducto = 0;
			idEspecialidad = 0;
			idEspecialidad2 = 0;
			idExcepcion = 0;
			valorExcepcion = 0;
			if (sku.length() == 3) {
				idProducto = parCtrl.homologarProductoTiendaVirtual(sku);
				// En este caso es una pizza de tamaño y especialidad
			} else if (sku.length() >= 6 && sku.length() <= 9) {
				if (sku.length() == 6) {
					tamanoPizza = sku.substring(3, 6);
					idProducto = parCtrl.homologarProductoTiendaVirtual(tamanoPizza);
					idEspecialidad = parCtrl.homologarEspecialidadTiendaVirtual(sku.substring(0, 3));
				} else if (sku.length() == 9) {
					tamanoPizza = sku.substring(6, 9);
					idProducto = parCtrl.homologarProductoTiendaVirtual(tamanoPizza);
					idEspecialidad = parCtrl.homologarEspecialidadTiendaVirtual(sku.substring(0, 6));
					// Vamos para el caso en donde será una promoción, estas tendrán 11 caracteres
				}
			} else if (sku.length() == 11) {
				if (sku.substring(0, 5).equals(new String("PROMO"))) {
					// Traemos la excepción de precio con el SKU recuperado
					ExcepcionPrecio excepcion = parCtrl.homologarExcepcionTiendaVirtual(sku);
					// Recuperamos el idExcepción y el idProducto
					idExcepcion = excepcion.getIdExcepcion();
					idProducto = excepcion.getIdProducto();
					valorExcepcion = excepcion.getPrecio();
				}
			}

			// 7. En este punto ya tenemos un producto por llamarlo encabezado, inicialmente
			// pensamos en tener el producto principal y
			// la especialidad, necesitamos conocer las adiciones y la gaseosa con la que va
			// la pizza
			// Debemos de procesar la metadata que viene del pedido con sus adiciones,
			// selección de bebida y otras cosas
			JSONArray metaDataDetalle = (JSONArray) detallePedidoTemp.get("meta_data");
			String keyDetPedido = "";
			String valueDetPedido = "";
			idSaborTipoLiquido = 0;
			for (int j = 0; j < metaDataDetalle.size(); j++) {
				// Clareamos las variables para llevar las variables
				idProductoAdicion = 0;
				idProductoCond = 0;
				idProductoCon = 0;
				// Extraemos cada una de las meta data del detalle del pedido
				JSONObject metaDataTemp = (JSONObject) metaDataDetalle.get(j);
				keyDetPedido = (String) metaDataTemp.get("key");
				valueDetPedido = (String) metaDataTemp.get("value");
				// Ya comenzamos a tratar por cada uno, validamos si es tamaño en cuyo caso
				// Validaremos si es tamaño, si es gaseosa o si es adicion
				if (keyDetPedido.equals(new String("pa_tamanos"))) {
					// El tamaño como tal no nos presta ningún valor,
					// por lo tanto no hacemos nada.
				} else if (keyDetPedido.contains("Adiciones") || keyDetPedido.contains("bebida")
						|| keyDetPedido.contains("Condimentos") || keyDetPedido.contains("Mitad y Mitad")
						|| keyDetPedido.contains("Con") || keyDetPedido.contains("Elige la especialidad")
						|| keyDetPedido.contains("Producto adicional")
						|| keyDetPedido.contains("Selecciona la especialidad 1")
						|| keyDetPedido.contains("Selecciona la especialidad 2")) {
					/**
					 * Para el caso de la adición deberemos de tener una lógica determinada en donde
					 * deberemos de conformar la adición en texto y posteriormente hacer la
					 * homologación y realizar la adición en el arreglo.
					 */
					StringTokenizer keyTemp = new StringTokenizer(keyDetPedido, "(");
					// Realizamos la separación de la primera parte del String siempre y cuando
					// tenga información adicional
					while (keyTemp.hasMoreTokens()) {
						// Sacamos la parte inicial del String.
						keyDetPedido = keyTemp.nextToken();
						// Realizamos un trim para limpiar el inicial y final del String.
						keyDetPedido = keyDetPedido.trim();
						break;
					}
					keyDetPedido = keyDetPedido + " " + valueDetPedido;
					// Con el Key formado validamos el tipo de key que tenemos
					if (keyDetPedido.contains("Adiciones")) {
						idProductoAdicion = parCtrl.homologarProductoTiendaVirtual(keyDetPedido);
						strAdiciones = strAdiciones + " " + idProductoAdicion + "-" + keyDetPedido;
						/**
						 * Realizamos la inserción y cobro de la adición
						 * 
						 */
						valorUnitario = ProductoDAO.retornarProducto(idProductoAdicion).getPreciogeneral();
						DetallePedido detPedidoAdicion = new DetallePedido(idProductoAdicion, idPedido, cantidad, 0, 0,
								valorUnitario, valorUnitario * cantidad, keyDetPedido, "" /* observacion */,
								0 /* idSaborTipoLiquido */, 0 /* idexcepcion */, "", "");
						idDetInser = PedidoDAO.InsertarDetallePedido(detPedidoAdicion);
						adiTemp = new AdicionTiendaVirtual();
						adiTemp.setCantidad(cantidad);
						adiTemp.setIdProductoAdicion(idProductoAdicion);
						adiTemp.setIdDetallePedido(idDetInser);
						adiciones.add(adiTemp);

					} else if (keyDetPedido.contains("bebida")) {
						if (tamanoPizza.equals(new String(""))) {
							if (sku.substring(0, 5).equals(new String("PROMO"))) {
								idSaborTipoLiquido = parCtrl
										.homologarLiquidoTiendaVirtual(keyDetPedido + " " + "PROMO");
							} else if (keyDetPedido.equals(new String("LAS"))) {
								idSaborTipoLiquido = parCtrl.homologarLiquidoTiendaVirtual(keyDetPedido + " " + "PIZ");
							}
						} else {
							idSaborTipoLiquido = parCtrl
									.homologarLiquidoTiendaVirtual(keyDetPedido + " " + tamanoPizza);
						}
					} else if (keyDetPedido.contains("Condimentos") || keyDetPedido.contains("Producto adicional")) {
						idProductoCond = parCtrl.homologarProductoTiendaVirtual(keyDetPedido);
						/*
						 * Realizamos la inserción de los condimentos
						 */
						valorUnitario = ProductoDAO.retornarProducto(idProductoCond).getPreciogeneral();
						DetallePedido detPedidoCond = new DetallePedido(idProductoCond, idPedido, cantidad, 0, 0,
								valorUnitario, valorUnitario * cantidad, keyDetPedido, "" /* observacion */,
								0 /* idSaborTipoLiquido */, 0 /* idexcepcion */, "", "");
						int idDetalleAdicional = PedidoDAO.InsertarDetallePedido(detPedidoCond);
						// Revisaremos si hay productos incluidos para agregar
						for (int z = 0; z < productosIncluidos.size(); z++) {
							ProductoIncluido proIncTemp = productosIncluidos.get(z);
							if (proIncTemp.getIdproductopadre() == idProductoCond) {
								DetallePedido detPedidoInc = new DetallePedido(proIncTemp.getIdproductohijo(), idPedido,
										proIncTemp.getCantidad(), 0, 0, 0, 0, "",
										"Producto Incluido-" + idDetalleAdicional, 0, 0 /* idexcepcion */, "", "");
								PedidoDAO.InsertarDetallePedido(detPedidoInc);
							}
						}

					} else if (keyDetPedido.contains("Mitad y Mitad")
							|| keyDetPedido.contains("Elige la especialidad")) {
						// Si se tiene Elige la especialidad que es la que viene en promociones vamos a
						// hacer el cambio por mitad y mitad
						keyDetPedido = keyDetPedido.replace("Elige la especialidad", "Mitad y Mitad");
						// Preguntamos si es la mitad1 o la mitad2, para saber cual especialidad
						// deberemos de homologar
						if (mitad1) {
							idEspecialidad = parCtrl.homologarEspecialidadTiendaVirtual(keyDetPedido);
							mitad1 = false;
							mitad2 = true;
						} else if (mitad2) {
							idEspecialidad2 = parCtrl.homologarEspecialidadTiendaVirtual(keyDetPedido);
						}
					} else if (keyDetPedido.contains("Selecciona la especialidad 1")
							|| keyDetPedido.contains("Selecciona la especialidad 2")) {
						// Si se tiene Elige la especialidad que es la que viene en promociones vamos a
						// hacer el cambio por mitad y mitad
						keyDetPedido = keyDetPedido.replace("Selecciona la especialidad 1", "Mitad y Mitad");
						keyDetPedido = keyDetPedido.replace("Selecciona la especialidad 2", "Mitad y Mitad");
						// Preguntamos si es la mitad1 o la mitad2, para saber cual especialidad
						// deberemos de homologar
						if (sel1) {
							idEspecialidad = parCtrl.homologarEspecialidadTiendaVirtual(keyDetPedido);
							sel1 = false;
							sel2 = true;
						} else if (sel2) {
							idEspecialidad2 = parCtrl.homologarEspecialidadTiendaVirtual(keyDetPedido);
						}
					} else if (keyDetPedido.contains("Con ")) {
						// Le agregamos el tamaño al tema del Con + ingrediente + tamaño de Pizza para
						// buscar la homologación
						keyDetPedido = keyDetPedido + " " + tamanoPizza;
						idProductoCon = parCtrl.homologarProductoTiendaVirtual(keyDetPedido);
						strModCon = strModCon + " " + idProductoCon + "-" + keyDetPedido + " / ";
						// Capturamos el valor unitario asociado al ModificadorCon
						valorUnitario = ProductoDAO.retornarProducto(idProductoCon).getPreciogeneral();
						valorUnitario = ProductoDAO.retornarProducto(idProductoAdicion).getPreciogeneral();
						idDetInser = 0;
						// Controlamos si el valor Unitario es mayor a cero hacemos la inserción del
						// detalle pedido
						if (valorUnitario > 0) {
							DetallePedido detPedidoCon = new DetallePedido(idProductoCon, idPedido, cantidad, 0, 0,
									valorUnitario, valorUnitario * cantidad, keyDetPedido, "" /* observacion */,
									0 /* idSaborTipoLiquido */, 0 /* idexcepcion */, "", "");
							idDetInser = PedidoDAO.InsertarDetallePedido(detPedidoCon);
						}
						adiTemp = new AdicionTiendaVirtual();
						adiTemp.setCantidad(1);
						adiTemp.setIdProductoAdicion(idProductoCon);
						adiTemp.setIdDetallePedido(idDetInser);
						modificadoresCon.add(adiTemp);
					}
				}

			}
			// Luego de procesar la meta_data
			// En este punto comenzamos a realizar la inserción del detalle del pedido
			// Validamos en caso de que no sea excepción es el precio full
			if (idExcepcion == 0) {
				valorUnitario = ProductoDAO.retornarProducto(idProducto).getPreciogeneral();
			} else {
				// En el caso contrario el precio será el de la excepción de precio
				valorUnitario = valorExcepcion;
			}

			// Deberemos revisar si la especialidad en cuestión tiene un sobrecosto
			double valorAdicional = 0;
			double valorAdicional2 = 0;

			// Recordar que los valores adicionales se dan si no estan dentro de promociones
			if (idExcepcion == 0) {
				if (idEspecialidad > 0 && idEspecialidad2 == 0) {
					valorAdicional = EspecialidadDAO.obtenerPrecioExcepcionEspecialidad(idEspecialidad, idProducto);
				} else if (idEspecialidad > 0 && idEspecialidad2 > 0) {
					valorAdicional = (EspecialidadDAO.obtenerPrecioExcepcionEspecialidad(idEspecialidad, idProducto))
							/ 2;
					valorAdicional2 = (EspecialidadDAO.obtenerPrecioExcepcionEspecialidad(idEspecialidad2, idProducto))
							/ 2;
				}
				valorUnitario = valorUnitario + valorAdicional + valorAdicional2;
			}
			// EN este punto vamos a realizar una diferenciación de PROMODOS, dado que
			// tendremos que hacer dos inserciones
			if ((sku.contains("PROMODOS")) || (sku.contains("PROMOPIZ2X1"))) {
				DetallePedido detPedido = new DetallePedido(idProducto, idPedido, cantidad, idEspecialidad, 0,
						valorUnitario, valorUnitario * cantidad, strAdiciones, "" /* observacion */, idSaborTipoLiquido,
						idExcepcion, strModCon, "");
				idDetallepedido = PedidoDAO.InsertarDetallePedido(detPedido);
				detPedido = new DetallePedido(idProducto, idPedido, cantidad, idEspecialidad2, 0, valorUnitario,
						valorUnitario * cantidad, strAdiciones, "" /* observacion */, 0, idExcepcion, strModCon, "");
				idDetallepedido = PedidoDAO.InsertarDetallePedido(detPedido);
			} else {
				DetallePedido detPedido = new DetallePedido(idProducto, idPedido, cantidad, idEspecialidad,
						idEspecialidad2, valorUnitario, valorUnitario * cantidad, strAdiciones, "" /* observacion */,
						idSaborTipoLiquido, idExcepcion, strModCon, "");
				idDetallepedido = PedidoDAO.InsertarDetallePedido(detPedido);
			}
			// Revisaremos si hay productos incluidos para agregar
			for (int j = 0; j < productosIncluidos.size(); j++) {
				ProductoIncluido proIncTemp = productosIncluidos.get(j);
				if (proIncTemp.getIdproductopadre() == idProducto) {
					// Realizamos una modificación para que la cantidad a incluir se debe
					// multiplicar por la cantidad de productos adicionados
					DetallePedido detPedidoInc = new DetallePedido(proIncTemp.getIdproductohijo(), idPedido,
							proIncTemp.getCantidad() * cantidad, 0, 0, 0, 0, "", "Producto Incluido-" + idDetallepedido,
							0, 0 /* idexcepcion */, "", "");
					PedidoDAO.InsertarDetallePedido(detPedidoInc);
				}
			}
			// Posteriormente realizamos la inserción de las adiciones
			for (int j = 0; j < adiciones.size(); j++) {
				AdicionTiendaVirtual adiTempIns = adiciones.get(j);
				// Creamos el objeto DetalleAdicion y hacemos la inserción
				// Validamos si es una sola mitad
				if (idEspecialidad > 0 && idEspecialidad2 == 0) {
					DetallePedidoAdicion detPedidoAdicion = new DetallePedidoAdicion(idDetallepedido,
							adiTempIns.getIdDetallePedido(), idEspecialidad, 0, 0.5, 0);
					PedidoDAO.InsertarDetalleAdicion(detPedidoAdicion);
					detPedidoAdicion = new DetallePedidoAdicion(idDetallepedido, adiTempIns.getIdDetallePedido(), 0,
							idEspecialidad, 0, 0.5);
					PedidoDAO.InsertarDetalleAdicion(detPedidoAdicion);
				} else {
					// Este sería el caso de que es mitad y mitad
					DetallePedidoAdicion detPedidoAdicion = new DetallePedidoAdicion(idDetallepedido,
							adiTempIns.getIdDetallePedido(), idEspecialidad, 0, 0.5, 0);
					PedidoDAO.InsertarDetalleAdicion(detPedidoAdicion);
					detPedidoAdicion = new DetallePedidoAdicion(idDetallepedido, adiTempIns.getIdDetallePedido(), 0,
							idEspecialidad2, 0, 0.5);
					PedidoDAO.InsertarDetalleAdicion(detPedidoAdicion);
				}
			}
			// Posteriormente realizamos la inserción de los modificadores
			for (int j = 0; j < modificadoresCon.size(); j++) {
				AdicionTiendaVirtual modTempIns = modificadoresCon.get(j);
				ModificadorDetallePedido modDetPedido = new ModificadorDetallePedido(0, idDetallepedido,
						modTempIns.getIdProductoAdicion(), 0, modTempIns.getCantidad(),
						modTempIns.getIdDetallePedido());
				PedidoDAO.InsertarModificadorDetallePedido(modDetPedido);
			}
			// Agregamos el domicilio si es el caso que hay que agregar y verificamos
			// que no hayamos insertado el domicilio antes
			if (idProductoDomicilio > 0 && !cobradoDomicilio) {
				DetallePedido detPedidoDomi = new DetallePedido(idProductoDomicilio, idPedido, 1, 0, 0, 1500, 1500 * 1,
						"", "" /* observacion */, 0, 0, "", "");
				PedidoDAO.InsertarDetallePedido(detPedidoDomi);
				// Prendemos el indicador de que se cobro el domicilio
				cobradoDomicilio = true;
			}
		}
		// Realizamos ahora el retorno del id del pedido que ya es el identificador
		// único del pedido en el sistema
		// de contact center.
		return (idPedido);
	}

	public int ingresarPedidoTiendaVirtualKuno(JSONArray producto, int idTienda, int idCliente, String fechaPedido,
			long idOrdenComercio, int idTipoPedido, ArrayList<Double> cupones, String origenPedido,
			String fuentePedido) {
		ParametrosCtrl parCtrl = new ParametrosCtrl();
		int idPedido = 0;

		// 1. Información de los domicilios
		int idProductoDomicilio = 0;
		long valorDomicilio = 0;
		boolean cobradoDomicilio = false;
		// 2. Traemos los productos incluidos para validación
		ArrayList<ProductoIncluido> productosIncluidos = PedidoDAO.obtenerProductosIncluidos();
		// IdPedido valor a devolver con la creación del pedido
		String usuarioPedido = "";
		if (fuentePedido.contains("web")) {
			usuarioPedido = "TIENDA VIRTUAL";
		} else {
			usuarioPedido = "APP";
		}
		// 3. Realizaremos la inserción del ENCABEZADO PEDIDO
		idPedido = PedidoDAO.InsertarEncabezadoPedidoTiendaVirtualKuno(idTienda, idCliente, fechaPedido, usuarioPedido,
				idOrdenComercio, idTipoPedido, origenPedido, fuentePedido);
		// Realizamos el recorrido de uno a uno los detalles del pedido
		// Tendremos un valor para el idPedido que crearemos una vez
		long valorTotalItemJSON = 0;
		// Definimos las variables que nos serviran para obtener el código de producto y
		// las especialidades
		int idProducto = 0;
		// Variable donde almacenaremos el idAdicion
		int idProductoAdicion = 0;
		// Variable para almacenar el tipo de liquido
		int idSaborTipoLiquido = 0;
		// Variable para almacenar el producto condimento
		int idProductoCond = 0;
		// Variable para almacenar el producto con
		int idProductoCon = 0;
		// Variable donde almacenamos el String de las adiciones
		String strAdiciones = "";
		String strAdicionesSegunda = "";
		// Variable donde almacenamos el String de modificador con
		String strModCon = "";
		String strModConSegunda = "";
		int idEspecialidad = 0;
		// Agregamos la especialidad2 en caso de ser mitad y mitad
		int idEspecialidad2 = 0;
		// Tendremos una homologación del excepción de precio
		int idExcepcion = 0;
		double valorExcepcion = 0;
		String controlaEspecialidadExc = "N";
		// Tendremos dos variables para controlar cual mitad es la que estamos
		// procesando
		boolean mitad1, mitad2;
		boolean sel1, sel2;
		double valorUnitario = 0;
		double valorUnitario2 = 0;
		// Variable donde extraeremos la cantidad de lo que estamos pidiendo
		double cantidad = 0;
		String sku = "";
		// Variable del detalle Pedido insertado
		int idDetInser = 0;
		// Definimos el idDetallePadre
		int idDetallepedido = 0;
		int idDetPedido1 = 0;
		int idDetPedido2 = 0;
		// Esta variable es para el tema del tamaño
		String tamanoPizza = "";
		// Variable que indicará si es promoción y la cantidad del producto se deberá
		// tomar de allí
		// por ejemplo si es una promoción del 20%
		boolean esPromocion = false;
		boolean indPrimerCon = false;
		boolean indSegundoCon = false;
		for (int i = 0; i < producto.size(); i++) {
			// 1. Extraemos uno a uno los items generales del pedido
			JSONObject productoTemp = (JSONObject) producto.get(i);

			strAdiciones = "";
			strAdicionesSegunda = "";
			strModCon = "";
			strModConSegunda = "";
			// Iniciamos la variable de control de mitades
			mitad1 = true;
			mitad2 = false;
			sel1 = true;
			sel2 = false;
			idProductoDomicilio = 0;
			tamanoPizza = "";
			// Tendremos un arreglo con las adiciones para este line_items
			ArrayList<AdicionTiendaVirtual> adiciones = new ArrayList();
			// Tendremos un arreglo con los condimentos
			ArrayList<AdicionTiendaVirtual> modificadoresCon = new ArrayList();
			// Creamos objeto de AdicionTiendaVirtual temporal
			AdicionTiendaVirtual adiTemp = new AdicionTiendaVirtual();
			// Extraemos uno a uno los items del pedido

			// Hacemos una validacion específica si es el caso de un descuento de
			// acompañante gratis
			String tipo = (String) productoTemp.get("type");
			String cupon = "";
			Double descuento = 0.0;
			if (tipo.equals(new String("promo_item")) || tipo.equals(new String("promo_cart"))
					|| tipo.equals(new String("promo_cart_item"))) {
				try {
					cupon = (String) productoTemp.get("coupon");
					if (cupon == null) {
						cupon = (String) productoTemp.get("name");
					}
					if (cupon == null) {
						cupon = "";
					}
					long tmp = 0;
					if (tipo.equals(new String("promo_item")) || tipo.equals(new String("promo_cart_item"))) {
						tmp = (long) productoTemp.get("item_discount");
					} else if (tipo.equals(new String("promo_cart"))) {
						tmp = (long) productoTemp.get("price");
					}
					Long longDesc = Long.valueOf(tmp);
					descuento = longDesc.doubleValue();
				} catch (Exception e) {
					cupon = "";
					descuento = 0.0;

				}
				Double tmpDouble = Double.valueOf(descuento);
				cupones.add(tmpDouble);
				if (cupon.equals(new String("FESTIVAL")) || cupon.equals(new String("40000GRACIAS"))
						|| cupon.equals(new String("DIADEPIZZA20")) || cupon.equals(new String("DOMIGRATIS"))
						|| cupon.equals(new String("DEDITOS2024")) || cupon.equals(new String("Deditos"))) {
					continue;
				}
			}

			// Extraremos el total del item
			valorTotalItemJSON = (long) productoTemp.get("total_item_price");
			if (esPromocion) {
				// Conservaremos la cantidad como venía en la anterior interacción y apagaremos
				// la variable
				esPromocion = false;
			} else {
				// Extreamos la cantidad
				Long tmp = (long) productoTemp.get("quantity");
				Long lngCantidad = Long.valueOf(tmp);
				cantidad = lngCantidad.doubleValue();
			}
			// Extraemos el código SKU que nos dará pistas de lo que tiene el item
			sku = (String) productoTemp.get("name");

			// Validamos si es un SKU de promoción
			// Las 4 Estaciones (17-dic-2026): el combo se parte en 3 pizzetas + acompanante (+ gaseosa
			// opcional) con su propia clase; no pasa por la logica de mitades de las demas promociones.
			if (CuatroEstacionesKuno.esItem(sku)) {
				long totalCuatroEst = CuatroEstacionesKuno.procesarModeloViejo(productoTemp, idPedido, productosIncluidos);
				if (totalCuatroEst < 0) {
					System.out.println("LAS 4 ESTACIONES: no se pudo armar el combo del pedido " + idPedido);
				}
				continue;
			}
			esPromocion = parCtrl.esPromocionTiendaVirtual(sku);
			ExcepcionPrecio excepcionPrecioTemp = parCtrl.homologarExcepcionTiendaVirtual(sku);
			// Si lo es iremos al siguiente item de iteración dado que solo nos interesará
			// la cantidad
			if (esPromocion) {
				continue;
			}

			// Incluiremos una lógica para procesar en caso de que sea domicilio
			if (sku.equals(new String("DELIVERY_FEE"))) {
				idProductoDomicilio = parCtrl.homologarProductoTiendaVirtual("Valor del domicilio");
				valorDomicilio = (Long) productoTemp.get("price");
				DetallePedido detPedidoDomi = new DetallePedido(idProductoDomicilio, idPedido, 1, 0, 0, valorDomicilio,
						valorDomicilio * 1, "", "" /* observacion */, 0, 0, "", "");
				PedidoDAO.InsertarDetallePedido(detPedidoDomi);
				idProductoDomicilio = 0;
				valorDomicilio = 0;
			}

			// Extraeremos el valor del tamano de la pizza
			JSONArray metaDataDetalle = (JSONArray) productoTemp.get("options");
			// Realizamos un recorrido para tomar el tamaño si existe
			for (int j = 0; j < metaDataDetalle.size(); j++) {
				JSONObject metaDataTemp = (JSONObject) metaDataDetalle.get(j);
				if (((String) metaDataTemp.get("group_name")).trim().equals(new String("Tamaño"))
						|| ((String) metaDataTemp.get("group_name")).trim().equals(new String("Size"))) {
					tamanoPizza = (String) metaDataTemp.get("name");
					break;
				}
			}

			// Valores inicializados para trabajar
			idProducto = 0;
			idEspecialidad = 0;
			idEspecialidad2 = 0;
			idExcepcion = 0;
			valorExcepcion = 0;
			controlaEspecialidadExc = "N";
			indPrimerCon = false;
			indSegundoCon = false;
			// En caso de que tamanoPizza tenga un valor diferente a vacío significa que fue
			// un producto del menú
			if (tamanoPizza.length() > 0 && excepcionPrecioTemp.getIdExcepcion() == 0) {
				idProducto = parCtrl.homologarProductoTiendaVirtual(tamanoPizza);
				idEspecialidad = parCtrl.homologarEspecialidadTiendaVirtual(sku);
				// Tendremos una marcación especial cuando la pizza es mitad y mitad
				if (idEspecialidad == -1) {
					String strmitad1 = "";
					String strmitad2 = "";
					for (int j = 0; j < metaDataDetalle.size(); j++) {
						JSONObject metaDataTemp = (JSONObject) metaDataDetalle.get(j);
						if (((String) metaDataTemp.get("group_name")).trim()
								.contains(new String("Elige uno o dos sabor de tu pizza"))) {
							if (strmitad1.equals(new String(""))) {
								strmitad1 = sku + " " + (String) metaDataTemp.get("name");
								idEspecialidad = parCtrl.homologarEspecialidadTiendaVirtual(strmitad1);
							} else if (strmitad2.equals(new String(""))) {
								strmitad2 = sku + " " + (String) metaDataTemp.get("name");
								idEspecialidad2 = parCtrl.homologarEspecialidadTiendaVirtual(strmitad2);
								break;
							}
						}
					}
					// Quiere decir que la pizza es mitad y mitad.
				}
			} else // Este será el caso o de una promoción o de un producto incluido
			{
				// Intentaremos primero como un producto acompañante
				idProducto = parCtrl.homologarProductoTiendaVirtual(sku);
				// En caso de que el idProducto sea cero es porque no encontró homologación.
				if (idProducto == 0) {
					ExcepcionPrecio excepcion = parCtrl.homologarExcepcionTiendaVirtual(sku);
					// Recuperamos el idExcepción y el idProducto
					idExcepcion = excepcion.getIdExcepcion();
					idProducto = excepcion.getIdProducto();
					valorExcepcion = excepcion.getPrecio();
					controlaEspecialidadExc = excepcion.getControlaEspecialidades();
					if (idExcepcion > 0) {
						sku = sku + " " + "PROMO";
					}
				}
			}

			// La idea es procesar los adicionales de la pizza que estarían dentro de los
			// detalles y estos serían
			// las adiciones, los condimentos y la gaseosa.
			String keyDetPedido = "";
			String valueDetPedido = "";
			idSaborTipoLiquido = 0;
			double precioItem = 0;
			double precioGaseosa = 0;
			for (int j = 0; j < metaDataDetalle.size(); j++) {
				// Extraemos cada una de las meta data del detalle del pedido
				JSONObject metaDataTemp = (JSONObject) metaDataDetalle.get(j);
				// Clareamos las variables para llevar las variables
				idProductoAdicion = 0;
				idProductoCond = 0;
				idProductoCon = 0;
				keyDetPedido = (String) metaDataTemp.get("group_name");
				valueDetPedido = (String) metaDataTemp.get("name");
				precioItem = (long) metaDataTemp.get("price");
				// Ya comenzamos a tratar por cada uno, validamos si es tamaño en cuyo caso
				// Validaremos si es tamaño, si es gaseosa o si es adicion
				// Realizaremos un replace con el fin de evitar para las pizzas un solo
				// ingrediente realizar una homologación
				keyDetPedido = keyDetPedido.replace("Elige 1 ingrediente Primera Pizza", "Elige hasta 3 ingredientes");
				keyDetPedido = keyDetPedido.replace("Elige 1 ingrediente Segunda Pizza", "Elige hasta 3 ingredientes");
				keyDetPedido = keyDetPedido.replace("Elige 1 ingrediente Segunda Mitad", "Elige hasta 3 ingredientes");
				keyDetPedido = keyDetPedido.replace("Elige 1 ingrediente Primera Mitad", "Elige hasta 3 ingredientes");
				keyDetPedido = keyDetPedido.replace("Elige 1 ingrediente", "Elige hasta 3 ingredientes");
				keyDetPedido = keyDetPedido.replace("Elige hasta 2 ingredientes", "Elige hasta 3 ingredientes");
				// Agregamos el cambio para el tema de agregar diferencias de precio del
				// pepperoni
				keyDetPedido = keyDetPedido.replace("Elige hasta 3 ingredientes PZ", "Elige hasta 3 ingredientes");
				keyDetPedido = keyDetPedido.replace("Elige hasta 3 ingredientes MD", "Elige hasta 3 ingredientes");
				keyDetPedido = keyDetPedido.replace("Elige hasta 3 ingredientes GD", "Elige hasta 3 ingredientes");
				keyDetPedido = keyDetPedido.replace("Elige hasta 3 ingredientes XL", "Elige hasta 3 ingredientes");

				if(keyDetPedido.contains("Adicionar") || keyDetPedido.contains("bebida") || keyDetPedido.contains("Condimentos") || keyDetPedido.contains("Mitad y Mitad") || keyDetPedido.contains("Elige hasta 3 ingredientes") || keyDetPedido.contains("Elige la especialidad") || keyDetPedido.contains("Producto Adicional") || keyDetPedido.contains("Elige uno o dos sabores para tu promoción") || keyDetPedido.contains("Elige uno o dos sabor de tu pizza")  || keyDetPedido.contains("Envío (obligatorio)") || keyDetPedido.contains("Selecciona la especialidad 1") || keyDetPedido.contains("Selecciona la especialidad 2") || keyDetPedido.contains("Quieres el balon edicion limitada?"))
				{


					keyDetPedido = keyDetPedido + " " + valueDetPedido;
					// Con el Key formado validamos el tipo de key que tenemos
					if (keyDetPedido.contains("Adicionar")) {
						// Agregamos tomar la cantidad de la adición dado que puede ser diferente de 1
						double cantidadAdicion = 0;
						long tmp = (long) metaDataTemp.get("quantity");
						Long lngCantidadAdi = Long.valueOf(tmp);
						cantidadAdicion = lngCantidadAdi.doubleValue();
						// En este punto vamos a multiplicar las adiciones para hacerlo de la manera
						// correcta
						cantidadAdicion = cantidadAdicion * cantidad;

						// En este punto realizaremos un tema comportamiento diferencial para la
						// promoción SUPER COMBO MEDIANAS
						if (sku.contains("Super Combo Medianas")) {
							int posicionPizza = 1;
							String keyDetPedidoTemp = "";
							if (indPrimerCon && !indSegundoCon) {
								keyDetPedidoTemp = keyDetPedido.replaceFirst("Adicionar a tu Mediana 1",
										"Adicionar a tu Mediana");
							} else if (indPrimerCon && indSegundoCon) {
								keyDetPedidoTemp = keyDetPedido.replaceFirst("Adicionar a tu Mediana 2",
										"Adicionar a tu Mediana");
							}
							idProductoAdicion = parCtrl.homologarProductoTiendaVirtual(keyDetPedidoTemp);
							if (indPrimerCon && !indSegundoCon) {
								strAdiciones = strAdiciones + " " + idProductoAdicion + "-" + keyDetPedido;
								posicionPizza = 1;
							} else if (indPrimerCon && indSegundoCon) {
								strAdicionesSegunda = strAdicionesSegunda + " " + idProductoAdicion + "-"
										+ keyDetPedido;
								posicionPizza = 2;
							}
							valorUnitario = ProductoDAO.retornarProducto(idProductoAdicion).getPreciogeneral();
							DetallePedido detPedidoAdicion = new DetallePedido(idProductoAdicion, idPedido,
									cantidadAdicion, 0, 0, valorUnitario, valorUnitario * cantidadAdicion, keyDetPedido,
									"" /* observacion */, 0 /* idSaborTipoLiquido */, 0 /* idexcepcion */, "", "");
							idDetInser = PedidoDAO.InsertarDetallePedido(detPedidoAdicion);
							adiTemp = new AdicionTiendaVirtual();
							adiTemp.setCantidad(cantidadAdicion);
							adiTemp.setIdProductoAdicion(idProductoAdicion);
							adiTemp.setIdDetallePedido(idDetInser);
							adiTemp.setPosicionPizza(posicionPizza);
							adiciones.add(adiTemp);
						} else {
							idProductoAdicion = parCtrl.homologarProductoTiendaVirtual(keyDetPedido);
							strAdiciones = strAdiciones + " " + idProductoAdicion + "-" + keyDetPedido;
							/**
							 * Realizamos la inserción y cobro de la adición
							 * 
							 */
							valorUnitario = ProductoDAO.retornarProducto(idProductoAdicion).getPreciogeneral();
							// La idea es adicionar la adición del ingrediente cuantas veces esté
							int cantAdicionCiclo = (int) cantidadAdicion;
							for (int z = 1; z <= cantAdicionCiclo; z++) {
								DetallePedido detPedidoAdicion = new DetallePedido(idProductoAdicion, idPedido, 1, 0, 0,
										valorUnitario, valorUnitario, keyDetPedido, "" /* observacion */,
										0 /* idSaborTipoLiquido */, 0 /* idexcepcion */, "", "");
								idDetInser = PedidoDAO.InsertarDetallePedido(detPedidoAdicion);
								adiTemp = new AdicionTiendaVirtual();
								adiTemp.setCantidad(1);
								adiTemp.setIdProductoAdicion(idProductoAdicion);
								adiTemp.setIdDetallePedido(idDetInser);
								adiciones.add(adiTemp);
							}
						}
					} else if (keyDetPedido.contains("bebida")) {
						precioGaseosa = precioItem;
						if (tamanoPizza.equals(new String(""))) {
							if (sku.contains(new String("PROMO"))) {
								idSaborTipoLiquido = parCtrl
										.homologarLiquidoTiendaVirtual(keyDetPedido + " " + "PROMO");
							} else if (sku.contains(new String("LASAGNA"))) {
								idSaborTipoLiquido = parCtrl
										.homologarLiquidoTiendaVirtual(keyDetPedido + " " + "Pizzeta (4 porciones)");
							}
						} else {
							idSaborTipoLiquido = parCtrl
									.homologarLiquidoTiendaVirtual(keyDetPedido + " " + tamanoPizza);
						}

					}else if(keyDetPedido.contains("Condimentos") || keyDetPedido.contains("Producto Adicional") || keyDetPedido.contains("Quieres el balon edicion limitada?"))
					{

						idProductoCond = parCtrl.homologarProductoTiendaVirtual(keyDetPedido);
						/*
						 * Realizamos la inserción de los condimentos
						 */
						valorUnitario = ProductoDAO.retornarProducto(idProductoCond).getPreciogeneral();
						DetallePedido detPedidoCond = new DetallePedido(idProductoCond, idPedido, cantidad, 0, 0,
								valorUnitario, valorUnitario * cantidad, keyDetPedido, "" /* observacion */,
								0 /* idSaborTipoLiquido */, 0 /* idexcepcion */, "", "");
						int idDetalleAdicional = PedidoDAO.InsertarDetallePedido(detPedidoCond);
						// Revisaremos si hay productos incluidos para agregar
						for (int z = 0; z < productosIncluidos.size(); z++) {
							ProductoIncluido proIncTemp = productosIncluidos.get(z);
							if (proIncTemp.getIdproductopadre() == idProductoCond) {
								DetallePedido detPedidoInc = new DetallePedido(proIncTemp.getIdproductohijo(), idPedido,
										proIncTemp.getCantidad(), 0, 0, 0, 0, "",
										"Producto Incluido-" + idDetalleAdicional, 0, 0 /* idexcepcion */, "", "");
								PedidoDAO.InsertarDetallePedido(detPedidoInc);
							}
						}

					} else if (keyDetPedido.contains("Elige hasta 3 ingredientes")) {

						// CONTROLAMOS QUE SI NO TIENE TAMAÑO SE LO PONEMOS PERO DEBERÍA YA DE VENIR
						// Le agregamos el tamaño al tema del Con + ingrediente + tamaño de Pizza para
						// buscar la homologación
						// Colocaremos un condicional para poder manejar la promoción de 1 ingrediente
						// que manejamos
						if (tamanoPizza.equals(new String(""))) {
							if (sku.contains("Super Combo Medianas")) {
								tamanoPizza = "Mediana (6 porciones)";
							} else {
								// Para promoción de Grande 1 Ingrediente 19900
								tamanoPizza = "Grande (8 porciones)";
							}

						}

						// Se realiza la identificación del CON
						keyDetPedido = keyDetPedido + " " + tamanoPizza;
						idProductoCon = parCtrl.homologarProductoTiendaVirtual(keyDetPedido);
						// Hacemos diferenciación si es una promoción o no
						if (idExcepcion > 0) {
							if (sku.contains("Super Combo Medianas")) {
								if (!indPrimerCon && !indSegundoCon) {
									strModCon = strModCon + " " + idProductoCon + "-" + keyDetPedido + " / ";
									indPrimerCon = true;
									// Capturamos el valor unitario asociado al ModificadorCon
									valorUnitario = ProductoDAO.retornarProducto(idProductoCon).getPreciogeneral();
									// 2021-02-27 Comentamos siguiente linea pues no tiene sentido si estamos
									// hablando es del idproductoCon
									// valorUnitario =
									// ProductoDAO.retornarProducto(idProductoAdicion).getPreciogeneral();
									idDetInser = 0;
									// Controlamos si el valor Unitario es mayor a cero hacemos la inserción del
									// detalle pedido
									if (valorUnitario > 0) {
										DetallePedido detPedidoCon = new DetallePedido(idProductoCon, idPedido,
												cantidad, 0, 0, valorUnitario, valorUnitario * cantidad, keyDetPedido,
												"" /* observacion */, 0 /* idSaborTipoLiquido */, 0 /* idexcepcion */,
												"", "");
										idDetInser = PedidoDAO.InsertarDetallePedido(detPedidoCon);
									}
									adiTemp = new AdicionTiendaVirtual();
									adiTemp.setCantidad(1);
									adiTemp.setIdProductoAdicion(idProductoCon);
									adiTemp.setIdDetallePedido(idDetInser);
									adiTemp.setPosicionPizza(1);
									modificadoresCon.add(adiTemp);
								} else if (indPrimerCon && !indSegundoCon) {
									strModConSegunda = strModConSegunda + " " + idProductoCon + "-" + keyDetPedido
											+ " / ";
									indSegundoCon = true;
									// Capturamos el valor unitario asociado al ModificadorCon
									valorUnitario = ProductoDAO.retornarProducto(idProductoCon).getPreciogeneral();
									// 2021-02-27 Comentamos siguiente linea pues no tiene sentido si estamos
									// hablando es del idproductoCon
									// valorUnitario =
									// ProductoDAO.retornarProducto(idProductoAdicion).getPreciogeneral();
									idDetInser = 0;
									// Controlamos si el valor Unitario es mayor a cero hacemos la inserción del
									// detalle pedido
									if (valorUnitario > 0) {
										DetallePedido detPedidoCon = new DetallePedido(idProductoCon, idPedido,
												cantidad, 0, 0, valorUnitario, valorUnitario * cantidad, keyDetPedido,
												"" /* observacion */, 0 /* idSaborTipoLiquido */, 0 /* idexcepcion */,
												"", "");
										idDetInser = PedidoDAO.InsertarDetallePedido(detPedidoCon);
									}
									adiTemp = new AdicionTiendaVirtual();
									adiTemp.setCantidad(1);
									adiTemp.setIdProductoAdicion(idProductoCon);
									adiTemp.setIdDetallePedido(idDetInser);
									adiTemp.setPosicionPizza(2);
									modificadoresCon.add(adiTemp);
								}
							} else {
								if (!indPrimerCon && !indSegundoCon) {
									strModCon = strModCon + " " + idProductoCon + "-" + keyDetPedido + " / ";
									indPrimerCon = true;
									// Capturamos el valor unitario asociado al ModificadorCon
									valorUnitario = ProductoDAO.retornarProducto(idProductoCon).getPreciogeneral();
									// 2021-02-27 Comentamos siguiente linea pues no tiene sentido si estamos
									// hablando es del idproductoCon
									// valorUnitario =
									// ProductoDAO.retornarProducto(idProductoAdicion).getPreciogeneral();
									idDetInser = 0;
									// Controlamos si el valor Unitario es mayor a cero hacemos la inserción del
									// detalle pedido
									if (valorUnitario > 0) {
										DetallePedido detPedidoCon = new DetallePedido(idProductoCon, idPedido,
												cantidad, 0, 0, valorUnitario, valorUnitario * cantidad, keyDetPedido,
												"" /* observacion */, 0 /* idSaborTipoLiquido */, 0 /* idexcepcion */,
												"", "");
										idDetInser = PedidoDAO.InsertarDetallePedido(detPedidoCon);
									}
									adiTemp = new AdicionTiendaVirtual();
									adiTemp.setCantidad(1);
									adiTemp.setIdProductoAdicion(idProductoCon);
									adiTemp.setIdDetallePedido(idDetInser);
									adiTemp.setPosicionPizza(1);
									modificadoresCon.add(adiTemp);
								} else if (indPrimerCon && !indSegundoCon) {
									strModCon = strModCon + " " + idProductoCon + "-" + keyDetPedido;
									indSegundoCon = true;
									// Capturamos el valor unitario asociado al ModificadorCon
									valorUnitario = ProductoDAO.retornarProducto(idProductoCon).getPreciogeneral();
									// 2021-02-27 Comentamos siguiente linea pues no tiene sentido si estamos
									// hablando es del idproductoCon
									// valorUnitario =
									// ProductoDAO.retornarProducto(idProductoAdicion).getPreciogeneral();
									idDetInser = 0;
									// Controlamos si el valor Unitario es mayor a cero hacemos la inserción del
									// detalle pedido
									if (valorUnitario > 0) {
										DetallePedido detPedidoCon = new DetallePedido(idProductoCon, idPedido,
												cantidad, 0, 0, valorUnitario, valorUnitario * cantidad, keyDetPedido,
												"" /* observacion */, 0 /* idSaborTipoLiquido */, 0 /* idexcepcion */,
												"", "");
										idDetInser = PedidoDAO.InsertarDetallePedido(detPedidoCon);
									}
									adiTemp = new AdicionTiendaVirtual();
									adiTemp.setCantidad(1);
									adiTemp.setIdProductoAdicion(idProductoCon);
									adiTemp.setIdDetallePedido(idDetInser);
									adiTemp.setPosicionPizza(2);
									modificadoresCon.add(adiTemp);
								}
							}
						} else if (idExcepcion == 0) {
							// Aqui debería venir la lógica cuando la pizza es ARMA TU PIZZA
							strModCon = strModCon + " " + idProductoCon + "-" + keyDetPedido;
							// Capturamos el valor unitario asociado al ModificadorCon
							valorUnitario = ProductoDAO.retornarProducto(idProductoCon).getPreciogeneral();
							// 2021-02-27 Comentamos siguiente linea pues no tiene sentido si estamos
							// hablando es del idproductoCon
							// valorUnitario =
							// ProductoDAO.retornarProducto(idProductoAdicion).getPreciogeneral();
							idDetInser = 0;
							// Controlamos si el valor Unitario es mayor a cero hacemos la inserción del
							// detalle pedido
							if (valorUnitario > 0) {
								DetallePedido detPedidoCon = new DetallePedido(idProductoCon, idPedido, cantidad, 0, 0,
										valorUnitario, valorUnitario * cantidad, keyDetPedido, "" /* observacion */,
										0 /* idSaborTipoLiquido */, 0 /* idexcepcion */, "", "");
								idDetInser = PedidoDAO.InsertarDetallePedido(detPedidoCon);
							}
							adiTemp = new AdicionTiendaVirtual();
							adiTemp.setCantidad(1);
							adiTemp.setIdProductoAdicion(idProductoCon);
							adiTemp.setIdDetallePedido(idDetInser);
							modificadoresCon.add(adiTemp);
						}

					} else if (keyDetPedido.contains("Elige uno o dos sabores para tu promoción")) {
						// Si se tiene Elige la especialidad que es la que viene en promociones vamos a
						// hacer el cambio por mitad y mitad
						keyDetPedido = keyDetPedido.replace("Elige uno o dos sabores para tu promoción",
								"Mitad y Mitad");
						// Preguntamos si es la mitad1 o la mitad2, para saber cual especialidad
						// deberemos de homologar
						if (mitad1) {
							idEspecialidad = parCtrl.homologarEspecialidadTiendaVirtual(keyDetPedido);
							mitad1 = false;
							mitad2 = true;
						} else if (mitad2) {
							idEspecialidad2 = parCtrl.homologarEspecialidadTiendaVirtual(keyDetPedido);
						}
					} else if (keyDetPedido.contains("Elige uno o dos sabor de tu pizza")) {
						if (!keyDetPedido.equals("Elige uno o dos sabor de tu pizza")) {
							keyDetPedido = keyDetPedido.replace("Elige uno o dos sabor de tu pizza PZ",
									"Mitad y Mitad");
							keyDetPedido = keyDetPedido.replace("Elige uno o dos sabor de tu pizza MD",
									"Mitad y Mitad");
							keyDetPedido = keyDetPedido.replace("Elige uno o dos sabor de tu pizza GD",
									"Mitad y Mitad");
							keyDetPedido = keyDetPedido.replace("Elige uno o dos sabor de tu pizza XL",
									"Mitad y Mitad");
							// Preguntamos si es la mitad1 o la mitad2, para saber cual especialidad
							// deberemos de homologar
							if (mitad1) {
								idEspecialidad = parCtrl.homologarEspecialidadTiendaVirtual(keyDetPedido);
								mitad1 = false;
								mitad2 = true;
							} else if (mitad2) {
								idEspecialidad2 = parCtrl.homologarEspecialidadTiendaVirtual(keyDetPedido);
							}
						}
					} else if (keyDetPedido.contains("Envío (obligatorio)")) {
						if (cantidad > 1) {
							cobroVariosDomicilios = true;
						}
						valorDomicilio = 2000;
						if (valorDomicilio > 0) {
							idProductoDomicilio = parCtrl.homologarProductoTiendaVirtual("Valor del domicilio");
						}
						break;
					} else if (keyDetPedido.contains("Selecciona la especialidad 1")
							|| keyDetPedido.contains("Selecciona la especialidad 2")) {
						// Si se tiene Elige la especialidad que es la que viene en promociones vamos a
						// hacer el cambio por mitad y mitad
						keyDetPedido = keyDetPedido.replace("Selecciona la especialidad 1", "Mitad y Mitad");
						keyDetPedido = keyDetPedido.replace("Selecciona la especialidad 2", "Mitad y Mitad");
						// Preguntamos si es la mitad1 o la mitad2, para saber cual especialidad
						// deberemos de homologar
						if (sel1) {
							idEspecialidad = parCtrl.homologarEspecialidadTiendaVirtual(keyDetPedido);
							sel1 = false;
							sel2 = true;
						} else if (sel2) {
							idEspecialidad2 = parCtrl.homologarEspecialidadTiendaVirtual(keyDetPedido);
						}
					}
				}

			}
			// Luego de procesar la meta_data
			// En este punto comenzamos a realizar la inserción del detalle del pedido
			// Validamos en caso de que no sea excepción es el precio full
			if (idExcepcion == 0) {
				valorUnitario = ProductoDAO.retornarProducto(idProducto).getPreciogeneral();
			} else {
				// En el caso contrario el precio será el de la excepción de precio
				valorUnitario = valorExcepcion;
				valorUnitario2 = valorExcepcion;
			}

			// Deberemos revisar si la especialidad en cuestión tiene un sobrecosto
			double valorAdicional = 0;
			double valorAdicional2 = 0;

			// Recordar que los valores adicionales se dan si no estan dentro de promociones
			if (idExcepcion == 0) {
				if (idEspecialidad > 0 && idEspecialidad2 == 0) {
					valorAdicional = EspecialidadDAO.obtenerPrecioExcepcionEspecialidad(idEspecialidad, idProducto);
				} else if (idEspecialidad > 0 && idEspecialidad2 > 0) {
					valorAdicional = (EspecialidadDAO.obtenerPrecioExcepcionEspecialidad(idEspecialidad, idProducto))
							/ 2;
					valorAdicional2 = (EspecialidadDAO.obtenerPrecioExcepcionEspecialidad(idEspecialidad2, idProducto))
							/ 2;
				}
				valorUnitario = valorUnitario + valorAdicional + valorAdicional2;
			} else if (idExcepcion > 0) {
				if (idEspecialidad > 0 && idEspecialidad2 == 0) {
					valorAdicional = EspecialidadDAO.obtenerPrecioExcepcionEspecialidad(idEspecialidad, idProducto);
					valorUnitario = valorUnitario + valorAdicional;
				} else if (idEspecialidad > 0 && idEspecialidad2 > 0) {
					if ((sku.contains("Combo 2 Medianas")) || (sku.contains("Pizzeta 2 x 1"))) {
						valorAdicional = (EspecialidadDAO.obtenerPrecioExcepcionEspecialidad(idEspecialidad,
								idProducto));
						valorAdicional2 = (EspecialidadDAO.obtenerPrecioExcepcionEspecialidad(idEspecialidad2,
								idProducto));
						valorUnitario = valorUnitario + valorAdicional;
						valorUnitario2 = valorUnitario2 + valorAdicional2;
					} else {
						valorAdicional = (EspecialidadDAO.obtenerPrecioExcepcionEspecialidad(idEspecialidad,
								idProducto)) / 2;
						valorAdicional2 = (EspecialidadDAO.obtenerPrecioExcepcionEspecialidad(idEspecialidad2,
								idProducto)) / 2;
						valorUnitario = valorUnitario + valorAdicional + valorAdicional2;
					}
				}

			}
			// EN este punto vamos a realizar una diferenciación de PROMODOS, dado que
			// tendremos que hacer dos inserciones
			if ((sku.contains("Combo 2 Medianas")) || (sku.contains("Pizzeta 2 x 1"))) {
				if (sku.contains("Combo 2 Medianas")) {
					if ((idSaborTipoLiquido == 0) || (idSaborTipoLiquido > 0 && precioGaseosa == 0)) {
						DetallePedido detPedido = new DetallePedido(idProducto, idPedido, cantidad, idEspecialidad, 0,
								valorUnitario, valorUnitario * cantidad, strAdiciones, "" /* observacion */,
								idSaborTipoLiquido, idExcepcion, strModCon, "");
						idDetPedido1 = PedidoDAO.InsertarDetallePedido(detPedido);
						detPedido = new DetallePedido(idProducto, idPedido, cantidad, idEspecialidad2, 0,
								valorUnitario2, valorUnitario2 * cantidad, strAdicionesSegunda, "" /* observacion */, 0,
								idExcepcion, strModConSegunda, "");
						idDetPedido2 = PedidoDAO.InsertarDetallePedido(detPedido);
					} else if (idSaborTipoLiquido > 0 && precioGaseosa > 0) {
						DetallePedido detPedido = new DetallePedido(idProducto, idPedido, cantidad, idEspecialidad, 0,
								valorUnitario, valorUnitario * cantidad, strAdiciones, "" /* observacion */, 0,
								idExcepcion, strModCon, "");
						idDetPedido1 = PedidoDAO.InsertarDetallePedido(detPedido);
						detPedido = new DetallePedido(idProducto, idPedido, cantidad, idEspecialidad2, 0,
								valorUnitario2, valorUnitario2 * cantidad, strAdicionesSegunda, "" /* observacion */, 0,
								idExcepcion, strModConSegunda, "");
						idDetPedido2 = PedidoDAO.InsertarDetallePedido(detPedido);
						// Hacemos la adición de la gaseosa
						int idProductoGas = SaborTipoLiquidoDAO.retornarProductoSaborTipoLiquido(idSaborTipoLiquido);
						DetallePedido detPedidoGaseosaAdi = new DetallePedido(idProductoGas, idPedido, cantidad, 0, 0,
								precioGaseosa, precioGaseosa * cantidad, "" /* strAdiciones */ , "" /* observacion */,
								0/* idSaborTipoLiquido */, 0/* idExcepcion */, "" /* strCON */, "");
					}

				} else if ((sku.contains("Pizzeta 2 x 1"))) {

					if ((idSaborTipoLiquido == 0) || (idSaborTipoLiquido > 0 && precioGaseosa == 0)) {
						DetallePedido detPedido = new DetallePedido(idProducto, idPedido, cantidad, idEspecialidad, 0,
								valorUnitario, valorUnitario * cantidad, strAdiciones, "" /* observacion */,
								idSaborTipoLiquido, idExcepcion, strModCon, "");
						idDetallepedido = PedidoDAO.InsertarDetallePedido(detPedido);
						detPedido = new DetallePedido(idProducto, idPedido, cantidad, idEspecialidad2, 0,
								valorUnitario2, valorUnitario2 * cantidad, strAdiciones, "" /* observacion */, 0,
								idExcepcion, strModCon, "");
						idDetallepedido = PedidoDAO.InsertarDetallePedido(detPedido);
					} else if (idSaborTipoLiquido > 0 && precioGaseosa > 0) {
						DetallePedido detPedido = new DetallePedido(idProducto, idPedido, cantidad, idEspecialidad, 0,
								valorUnitario, valorUnitario * cantidad, strAdiciones, "" /* observacion */, 0,
								idExcepcion, strModCon, "");
						idDetallepedido = PedidoDAO.InsertarDetallePedido(detPedido);
						detPedido = new DetallePedido(idProducto, idPedido, cantidad, idEspecialidad2, 0,
								valorUnitario2, valorUnitario2 * cantidad, strAdiciones, "" /* observacion */, 0,
								idExcepcion, strModCon, "");
						idDetallepedido = PedidoDAO.InsertarDetallePedido(detPedido);
						// Hacemos la adición de la gaseosa
						int idProductoGas = SaborTipoLiquidoDAO.retornarProductoSaborTipoLiquido(idSaborTipoLiquido);
						DetallePedido detPedidoGaseosaAdi = new DetallePedido(idProductoGas, idPedido, cantidad, 0, 0,
								precioGaseosa, precioGaseosa * cantidad, "" /* strAdiciones */ , "" /* observacion */,
								0/* idSaborTipoLiquido */, 0/* idExcepcion */, "" /* strCON */, "");
					}

				}
			} else {
				if ((idSaborTipoLiquido == 0) || (idSaborTipoLiquido > 0 && precioGaseosa == 0)) {
					DetallePedido detPedido = new DetallePedido(idProducto, idPedido, cantidad, idEspecialidad,
							idEspecialidad2, valorUnitario, valorUnitario * cantidad, strAdiciones,
							"" /* observacion */, idSaborTipoLiquido, idExcepcion, strModCon, "");
					idDetallepedido = PedidoDAO.InsertarDetallePedido(detPedido);
				} else if (idSaborTipoLiquido > 0 && precioGaseosa > 0) {
					DetallePedido detPedido = new DetallePedido(idProducto, idPedido, cantidad, idEspecialidad,
							idEspecialidad2, valorUnitario, valorUnitario * cantidad, strAdiciones,
							"" /* observacion */, 0, idExcepcion, strModCon, "");
					idDetallepedido = PedidoDAO.InsertarDetallePedido(detPedido);
					// Hacemos la adición de la gaseosa
					int idProductoGas = SaborTipoLiquidoDAO.retornarProductoSaborTipoLiquido(idSaborTipoLiquido);
					DetallePedido detPedidoGaseosaAdi = new DetallePedido(idProductoGas, idPedido, cantidad, 0, 0,
							precioGaseosa, precioGaseosa * cantidad, "" /* strAdiciones */ , "" /* observacion */,
							0/* idSaborTipoLiquido */, 0/* idExcepcion */, "" /* strCON */, "");
					PedidoDAO.InsertarDetallePedido(detPedidoGaseosaAdi);
				}

			}
			// Revisaremos si hay productos incluidos para agregar
			for (int j = 0; j < productosIncluidos.size(); j++) {
				ProductoIncluido proIncTemp = productosIncluidos.get(j);
				if (proIncTemp.getIdproductopadre() == idProducto) {
					// Realizamos una modificación para que la cantidad a incluir se debe
					// multiplicar por la cantidad de productos adicionados
					DetallePedido detPedidoInc = new DetallePedido(proIncTemp.getIdproductohijo(), idPedido,
							proIncTemp.getCantidad() * cantidad, 0, 0, 0, 0, "", "Producto Incluido-" + idDetallepedido,
							0, 0 /* idexcepcion */, "", "");
					PedidoDAO.InsertarDetallePedido(detPedidoInc);
				}
			}
			// Posteriormente realizamos la inserción de los modificadores
			for (int j = 0; j < modificadoresCon.size(); j++) {
				if ((indPrimerCon && indSegundoCon) || (indPrimerCon && !indSegundoCon)) {
					AdicionTiendaVirtual modTempIns = modificadoresCon.get(j);
					if (idDetPedido1 != 0 && idDetPedido2 != 0) {
						if (modTempIns.getPosicionPizza() == 1) {
							ModificadorDetallePedido modDetPedido = new ModificadorDetallePedido(0, idDetPedido1,
									modTempIns.getIdProductoAdicion(), 0, modTempIns.getCantidad(),
									modTempIns.getIdDetallePedido());
							PedidoDAO.InsertarModificadorDetallePedido(modDetPedido);
						} else if (modTempIns.getPosicionPizza() == 2) {
							ModificadorDetallePedido modDetPedido = new ModificadorDetallePedido(0, idDetPedido2,
									modTempIns.getIdProductoAdicion(), 0, modTempIns.getCantidad(),
									modTempIns.getIdDetallePedido());
							PedidoDAO.InsertarModificadorDetallePedido(modDetPedido);
						}
					} else {
						if (modTempIns.getPosicionPizza() == 1) {
							ModificadorDetallePedido modDetPedido = new ModificadorDetallePedido(0, idDetallepedido,
									modTempIns.getIdProductoAdicion(), 0, modTempIns.getCantidad(),
									modTempIns.getIdDetallePedido());
							PedidoDAO.InsertarModificadorDetallePedido(modDetPedido);
						} else if (modTempIns.getPosicionPizza() == 2) {
							ModificadorDetallePedido modDetPedido = new ModificadorDetallePedido(0, idDetallepedido, 0,
									modTempIns.getIdProductoAdicion(), modTempIns.getCantidad(),
									modTempIns.getIdDetallePedido());
							PedidoDAO.InsertarModificadorDetallePedido(modDetPedido);
						}
					}

				} else {
					AdicionTiendaVirtual modTempIns = modificadoresCon.get(j);
					ModificadorDetallePedido modDetPedido = new ModificadorDetallePedido(0, idDetallepedido,
							modTempIns.getIdProductoAdicion(), 0, modTempIns.getCantidad(),
							modTempIns.getIdDetallePedido());
					PedidoDAO.InsertarModificadorDetallePedido(modDetPedido);
				}

			}
			// Posteriormente realizamos la inserción de las adiciones
			for (int j = 0; j < adiciones.size(); j++) {
				AdicionTiendaVirtual adiTempIns = adiciones.get(j);
				if ((indPrimerCon && indSegundoCon) || (indPrimerCon && !indSegundoCon)) {
					if (idDetPedido1 != 0 && idDetPedido2 != 0) {
						if (adiTempIns.getPosicionPizza() == 1) {
							DetallePedidoAdicion detPedidoAdicion = new DetallePedidoAdicion(idDetPedido1,
									adiTempIns.getIdDetallePedido(), 0, 0, 1, 0);
							PedidoDAO.InsertarDetalleAdicion(detPedidoAdicion);
						} else if (adiTempIns.getPosicionPizza() == 2) {
							DetallePedidoAdicion detPedidoAdicion = new DetallePedidoAdicion(idDetPedido2,
									adiTempIns.getIdDetallePedido(), 0, 0, 1, 0);
							PedidoDAO.InsertarDetalleAdicion(detPedidoAdicion);
						}
					} else {
						DetallePedidoAdicion detPedidoAdicion = new DetallePedidoAdicion(idDetallepedido,
								adiTempIns.getIdDetallePedido(), 0, 0, 1, 0);
						PedidoDAO.InsertarDetalleAdicion(detPedidoAdicion);
					}

				} else {
					// Creamos el objeto DetalleAdicion y hacemos la inserción
					// Validamos si es una sola mitad
					if (idEspecialidad > 0 && idEspecialidad2 == 0) {
						DetallePedidoAdicion detPedidoAdicion = new DetallePedidoAdicion(idDetallepedido,
								adiTempIns.getIdDetallePedido(), idEspecialidad, 0, 0.5, 0);
						PedidoDAO.InsertarDetalleAdicion(detPedidoAdicion);
						detPedidoAdicion = new DetallePedidoAdicion(idDetallepedido, adiTempIns.getIdDetallePedido(), 0,
								idEspecialidad, 0, 0.5);
						PedidoDAO.InsertarDetalleAdicion(detPedidoAdicion);
					} else if (idEspecialidad > 0 && idEspecialidad2 > 0) {
						// Este sería el caso de que es mitad y mitad
						DetallePedidoAdicion detPedidoAdicion = new DetallePedidoAdicion(idDetallepedido,
								adiTempIns.getIdDetallePedido(), idEspecialidad, 0, 0.5, 0);
						PedidoDAO.InsertarDetalleAdicion(detPedidoAdicion);
						detPedidoAdicion = new DetallePedidoAdicion(idDetallepedido, adiTempIns.getIdDetallePedido(), 0,
								idEspecialidad2, 0, 0.5);
						PedidoDAO.InsertarDetalleAdicion(detPedidoAdicion);
					} else if (idEspecialidad == 0 && idEspecialidad2 == 0) {
						DetallePedidoAdicion detPedidoAdicion = new DetallePedidoAdicion(idDetallepedido,
								adiTempIns.getIdDetallePedido(), 0, 0, 1, 0);
						PedidoDAO.InsertarDetalleAdicion(detPedidoAdicion);
					}
				}
			}
			// Agregamos el domicilio si es el caso que hay que agregar y verificamos
			// que no hayamos insertado el domicilio antes
			if (idProductoDomicilio > 0 && !cobradoDomicilio) {
				DetallePedido detPedidoDomi = new DetallePedido(idProductoDomicilio, idPedido, 1, 0, 0, valorDomicilio,
						valorDomicilio * 1, "", "" /* observacion */, 0, 0, "", "");
				PedidoDAO.InsertarDetallePedido(detPedidoDomi);
				// Prendemos el indicador de que se cobro el domicilio
				cobradoDomicilio = true;
			} else if (idProductoDomicilio > 0 && cobradoDomicilio) {
				cobroVariosDomicilios = true;
			}
		}
		return (idPedido);
	}

	// Método para la generación y envío de link de pago con tienda virtual
	/**
	 * Método que se encargará de la creación del link de pago y del envío de la
	 * notificaciókn al correo y mensaje para notificar al cliente
	 * 
	 * @param idPedidoTienda
	 * @param clienteVirtual
	 * @param totalPedido
	 * @param idTienda
	 */
	public String verificarEnvioLinkPagos(int idPedidoTienda, Cliente clienteVirtual, double totalPedido,
			int idTienda) {
		String respuesta;
		String idLink = "";
		String token = ParametrosDAO.retornarValorAlfanumerico("WOMPIPRODUCCIONPRI");
		String wompiUrl = ParametrosDAO.retornarValorAlfanumerico("WOMPIURL");
		String wompiEndPoint = ParametrosDAO.retornarValorAlfanumerico("WOMPIENDPOINTP");

		PromocionesCtrl promoCtrl = new PromocionesCtrl();
		// Se debe hacer la creación del link y la inserción en la tabla
		// Obtenemos la tienda
		Tienda tienda = TiendaDAO.retornarTienda(idTienda);
		// Creamos el JSON para consumir el servicio
		String jsonLinkPago = '{' + "\"amount_in_cents\":" + (int) totalPedido * 100 + "," + "\"currency\": \"COP\","
				+ "\"taxes\": [" + "      {" + "\"type\": \"CONSUMPTION\", " + "\"amount_in_cents\":"
				+ (int) ((totalPedido * 100) * 0.08 / 1.08) + "}" + "]," + "\"name\": \"Pizza Americana" + " "
				+ tienda.getNombreTienda() + "\" ," + "\"description\": \"Pedido #" + idPedidoTienda + "\","
				+ "\"expires_at\": \"" + utilidadesCC.VencimientoLinkPago.calcular(idPedidoTienda) + "\","
				+ "\"redirect_url\": \"https://pizzaamericana.co\"," + "\"single_use\": true," + "\"sku\": \""
				+ idPedidoTienda + "\"," + "\"collect_shipping\": false" + "}";
		// Realizamos la invocación mediante el uso de HTTPCLIENT
		HttpClient client = utilidadesCC.ClientesHttp.apache();
		String rutaURLWOMPI = wompiEndPoint + "payment_links";
		HttpPost request = new HttpPost(rutaURLWOMPI);
		try {
			// Fijamos el header con el token

			request.setHeader("Authorization", "Bearer " + token);
			request.setHeader("Accept", "application/json");
			request.setHeader("Content-type", "application/json");
			// Fijamos los parámetros
			// pass the json string request in the entity
			HttpEntity entity = new ByteArrayEntity(jsonLinkPago.getBytes("UTF-8"));
			request.setEntity(entity);
			// request.setEntity(new UrlEncodedFormEntity(postParameters, "UTF-8"));
			HttpResponse responseFinPed = client.execute(request);
			String datosJSON = "";
			try {
				if (responseFinPed.getEntity() != null) {
					datosJSON = EntityUtils.toString(responseFinPed.getEntity(), StandardCharsets.UTF_8);
				}
			} finally {
				EntityUtils.consumeQuietly(responseFinPed.getEntity());
			}

			// Los datos vienen en un arreglo, debemos de tomar el primer valor como lo
			// hacemos en la parte gráfica
			JSONParser parser = new JSONParser();
			Object objParser = parser.parse(datosJSON);
			JSONObject jsonGeneral = (JSONObject) objParser;
			String dataJSON = (String) jsonGeneral.get("data").toString();
			Object objParserData = parser.parse(dataJSON);
			JSONObject jsonData = (JSONObject) objParserData;
			idLink = (String) jsonData.get("id");
			// En la parte de arriba ya tenemos la generación del link la idea en este punto
			// es realizar

			// reutilización de la lógica del resto para el envío de la notificación
			realizarNotificacionWompi(idLink, clienteVirtual.getIdcliente(), wompiUrl + idLink, 4, idPedidoTienda);
		} catch (Exception e2) {
			e2.printStackTrace();
			System.out.println(e2.toString());
		}
		return (wompiUrl + idLink);
	}

	/**
	 * Método que realiza la gereneración del link de pago y hará envío del link de
	 * pago por WhatsApp de manera paramétrica
	 * 
	 * @param idPedidoTienda
	 * @param clienteVirtual
	 * @param totalPedido
	 * @param idTienda
	 * @return
	 */
	public JSONObject verificarEnvioLinkPagosParametrico(int idPedidoTienda, Cliente clienteVirtual, double totalPedido,
			int idTienda, String canal) {

		String idLink = "";
		JSONObject resp = new JSONObject();

		try {

			// 🔹 1. Obtener tienda
			Tienda tienda = TiendaDAO.retornarTienda(idTienda);
			if (tienda == null) {

				resp.put("success", false);
				resp.put("urlPago", null);
				resp.put("mensaje", "Tienda no encontrada");

				return resp;
			}

			int amountInCents = (int) Math.round(totalPedido * 100);
			int taxInCents = (int) Math.round((amountInCents * 0.08) / 1.08);

			// 🔹 3. Construir JSON correctamente
			JSONObject json = new JSONObject();
			json.put("amount_in_cents", amountInCents);
			json.put("currency", "COP");

			JSONArray taxes = new JSONArray();
			JSONObject tax = new JSONObject();
			tax.put("type", "CONSUMPTION");
			tax.put("amount_in_cents", taxInCents);
			taxes.add(tax);

			json.put("taxes", taxes);
			json.put("name", "Pizza Americana " + tienda.getNombreTienda());
			json.put("description", "Pedido #" + idPedidoTienda);
			json.put("expires_at", utilidadesCC.VencimientoLinkPago.calcular(idPedidoTienda));
			json.put("redirect_url", "https://pizzaamericana.co");
			json.put("single_use", true);
			json.put("sku", String.valueOf(idPedidoTienda));
			json.put("collect_shipping", false);

			// 🔹 4. Preparar request HTTP
			String token = ParametrosDAO.retornarValorAlfanumerico("WOMPIPRODUCCIONPRI");
			if (token == null || token.isEmpty()) {

				resp.put("success", false);
				resp.put("urlPago", null);
				resp.put("mensaje", "Token Wompi no configurado");
				return resp;
			}

			HttpClient client = utilidadesCC.ClientesHttp.apache();
			String wompiEndpoint = ParametrosDAO.retornarValorAlfanumerico("WOMPIENDPOINTP");
			HttpPost request = new HttpPost(wompiEndpoint + "payment_links");

			request.setHeader("Authorization", "Bearer " + token);
			request.setHeader("Accept", "application/json");
			request.setHeader("Content-Type", "application/json");

			request.setEntity(new ByteArrayEntity(json.toJSONString().getBytes("UTF-8")));

			// 🔹 5. Ejecutar
			HttpResponse response = client.execute(request);

			int statusCode = response.getStatusLine().getStatusCode();
			String retorno = "";
			try {
				if (response.getEntity() != null) {
					retorno = EntityUtils.toString(response.getEntity(), StandardCharsets.UTF_8);
				}
			} finally {
				EntityUtils.consumeQuietly(response.getEntity());
			}

			if (statusCode != 200 && statusCode != 201) {

				resp.put("success", false);
				resp.put("urlPago", null);
				resp.put("mensaje", "Wompi respondió con código HTTP: " + statusCode);
				return resp;
			}

			// 🔹 7. Parsear JSON
			JSONParser parser = new JSONParser();
			JSONObject jsonGeneral = (JSONObject) parser.parse(retorno);
			JSONObject jsonData = (JSONObject) jsonGeneral.get("data");

			if (jsonData == null) {
				resp.put("success", false);
				resp.put("urlPago", null);
				resp.put("mensaje", "Respuesta inválida de Wompi");
				return resp;

			}

			idLink = (String) jsonData.get("id");

			if (idLink == null || idLink.isEmpty()) {
				resp.put("success", false);
				resp.put("urlPago", null);
				resp.put("mensaje", "No se recibió ID de link");
				return resp;

			}

			String wompiUrl = ParametrosDAO.retornarValorAlfanumerico("WOMPIURL");

			String urlPago = wompiUrl + idLink;

			// 🔹 8. Notificación (igual que tu código original)
			realizarNotificacionWompiParametrico(idLink, clienteVirtual.getIdcliente(), urlPago, 4, idPedidoTienda,
					canal);
			resp.put("success", true);
			resp.put("urlPago", urlPago);
			resp.put("mensaje", "Link generado correctamente");
			return resp;

		} catch (Exception e) {

			e.printStackTrace();
			resp.put("success", false);
			resp.put("urlPago", null);
			resp.put("mensaje", "Error generando link: " + e.getMessage());
			return resp;
		}
	}

	public void verificarEnvioLinkPagosProcesoWompi(int idPedidoTienda, int idCliente, double totalPedido,
			int idTienda) {

		String token = ParametrosDAO.retornarValorAlfanumerico("WOMPIPRODUCCIONPRI");
		String wompiUrl = ParametrosDAO.retornarValorAlfanumerico("WOMPIURL");
		String wompiEndPoint = ParametrosDAO.retornarValorAlfanumerico("WOMPIENDPOINTP");

		PromocionesCtrl promoCtrl = new PromocionesCtrl();
		// Se debe hacer la creación del link y la inserción en la tabla
		// Obtenemos la tienda
		Tienda tienda = TiendaDAO.retornarTienda(idTienda);
		// Creamos el JSON para consumir el servicio
		String jsonLinkPago = '{' + "\"amount_in_cents\":" + (int) totalPedido * 100 + "," + "\"currency\": \"COP\","
				+ "\"currency\": \"COP\"," + "\"taxes\": [" + "      {" + "\"type\": \"CONSUMPTION\", "
				+ "\"amount_in_cents\":" + (int) ((totalPedido * 100) * 0.08 / 1.08) + "}" + "],"
				+ "\"name\": \"Pizza Americana" + " " + tienda.getNombreTienda() + "\" ,"
				+ "\"description\": \"Pedido #" + idPedidoTienda + "\"," + "\"expires_at\": \""
				+ utilidadesCC.VencimientoLinkPago.calcular(idPedidoTienda)
				+ "\"," + "\"redirect_url\": \"https://pizzaamericana.co\"," + "\"single_use\": true,"
				+ "\"sku\": \"" + idPedidoTienda + "\"," + "\"collect_shipping\": false" + "}";
		// Realizamos la invocación mediante el uso de HTTPCLIENT
		HttpClient client = utilidadesCC.ClientesHttp.apache();
		String rutaURLWOMPI = wompiEndPoint + "payment_links";
		HttpPost request = new HttpPost(rutaURLWOMPI);
		try {
			// Fijamos el header con el token
			request.setHeader("Authorization", "Bearer " + token);
			request.setHeader("Accept", "application/json");
			request.setHeader("Content-type", "application/json");
			// Fijamos los parámetros
			// pass the json string request in the entity
			HttpEntity entity = new ByteArrayEntity(jsonLinkPago.getBytes("UTF-8"));
			request.setEntity(entity);
			// request.setEntity(new UrlEncodedFormEntity(postParameters, "UTF-8"));
			HttpResponse responseFinPed = client.execute(request);
			String datosJSON = "";
			try {
				if (responseFinPed.getEntity() != null) {
					datosJSON = EntityUtils.toString(responseFinPed.getEntity(), StandardCharsets.UTF_8);
				}
			} finally {
				EntityUtils.consumeQuietly(responseFinPed.getEntity());
			}

			// Los datos vienen en un arreglo, debemos de tomar el primer valor como lo
			// hacemos en la parte gráfica
			JSONParser parser = new JSONParser();
			Object objParser = parser.parse(datosJSON);
			JSONObject jsonGeneral = (JSONObject) objParser;
			String dataJSON = (String) jsonGeneral.get("data").toString();
			Object objParserData = parser.parse(dataJSON);
			JSONObject jsonData = (JSONObject) objParserData;
			String idLink = (String) jsonData.get("id");
			// En la parte de arriba ya tenemos la generación del link la idea en este punto
			// es realizar

			// reutilización de la lógica del resto para el envío de la notificación
			realizarNotificacionWompi(idLink, idCliente, wompiUrl + idLink, 4, idPedidoTienda);
		} catch (Exception e2) {
			e2.printStackTrace();
			System.out.println(e2.toString());
		}
	}

	public void notificarCorreoCliente(String email, String nombres, String direccion, String zona,
			String observacionAdicional, String telefono, long idOrdenComercio) {
		Correo correo = new Correo();
		CorreoElectronico infoCorreo = ControladorEnvioCorreo.recuperarCorreo("CUENTACORREOVIRTUAL",
				"CLAVECORREOVIRTUAL");
		ArrayList correos = new ArrayList();
		correo.setAsunto("Hemos recibido tu pedido #   " + idOrdenComercio);
		correos.add(email);
		correo.setContrasena(infoCorreo.getClaveCorreo());
		correo.setUsuarioCorreo(infoCorreo.getCuentaCorreo());
		String mensaje = obtenerStrCreacionPedido(nombres, direccion, zona, observacionAdicional, telefono,
				(int) idOrdenComercio);
		// correo.setMensaje(" Estimado Cliente " + nombres + " hemos tenido el gusto de
		// recibir tu pedido para ser entregado en " + direccion + " en la zona " + zona
		// + " con la información adicional " + observacionAdicional + ". El teléfono de
		// contacto que has dejado es el " + telefono + ". Por favor si alguno de estos
		// datos es incorrecto por favor comunicate con nosotros a los números
		// 4444553-4442525-4804660. \n Recuerda si tu pago es en linea y no has
		// realizado el pago estaremos esperando que el pago se refleje para iniciar la
		// elaboración de tu pedido.");
		correo.setMensaje(mensaje);
		ControladorEnvioCorreo contro = new ControladorEnvioCorreo(correo, correos);
		contro.enviarCorreo();
	}

	public String obtenerStrCreacionPedido(String nombres, String direccion, String zona, String observacionAdicional,
			String telefonoContacto, int idOrdenComercio) {
		String htmlTemplate = "<!DOCTYPE html\n"
				+ "	PUBLIC \"-//W3C//DTD XHTML 1.0 Transitional //EN\" \"http://www.w3.org/TR/xhtml1/DTD/xhtml1-transitional.dtd\">\n"
				+ "<html xmlns=\"http://www.w3.org/1999/xhtml\" xmlns:v=\"urn:schemas-microsoft-com:vml\"\n"
				+ "	xmlns:o=\"urn:schemas-microsoft-com:office:office\">\n" + "\n" + "<head>\n"
				+ "	<meta http-equiv=\"Content-Type\" content=\"text/html; charset=utf-8\">\n"
				+ "	<meta name=\"viewport\" content=\"width=device-width\">\n"
				+ "	<meta http-equiv=\"X-UA-Compatible\" content=\"IE=edge\">\n" + "	<title></title>\n" + "	<link\n"
				+ "		href=\"https://fonts.googleapis.com/css2?family=Montserrat:wght@100;200;300;400;500;600;700;800;900&display=swap\"\n"
				+ "		rel=\"stylesheet\" type=\"text/css\">\n" + "	<style type=\"text/css\">\n"
				+ "		body {\n" + "			margin: 0;\n" + "			padding: 0;\n" + "		}\n" + "\n"
				+ "		table,\n" + "		td,\n" + "		tr {\n" + "			vertical-align: top;\n"
				+ "			border-collapse: collapse;\n" + "		}\n" + "\n" + "		* {\n"
				+ "			line-height: inherit;\n" + "		}\n" + "\n" + "		a[x-apple-data-detectors=true] {\n"
				+ "			color: inherit !important;\n" + "			text-decoration: none !important;\n"
				+ "		}\n" + "\n" + "		.tioSam {\n" + "			float: left;\n" + "		}\n" + "\n"
				+ "		.estadoPedido {\n" + "			margin-top: -10px;\n" + "		}\n" + "\n"
				+ "		.contDirTel {\n" + "			border: 1px solid #909090;\n" + "		}\n" + "\n"
				+ "		.conTel {\n" + "			padding-top: 100px;\n" + "		}\n" + "\n" + "		.icoLeft {\n"
				+ "			float: left;\n" + "			width: 6%;\n" + "			padding: 2%;\n" + "		}\n" + "\n"
				+ "		.icoRight {\n" + "			float: left;\n" + "			width: 86%;\n"
				+ "			margin-top: 3px;\n" + "			padding: 15px 0 10px 15px;\n"
				+ "			font-size: 12px;\n" + "			font-family: 'Montserrat', sans-serif;\n"
				+ "			color: #555555;\n" + "		}\n" + "\n" + "		.txtInfoLineas {\n"
				+ "			text-align: justify;\n" + "		}\n" + "\n" + "		.contPolitica {\n"
				+ "			text-align: center;\n" + "			margin-top: 10px;\n" + "		}\n" + "\n"
				+ "		.btnPolitica {\n" + "			border: 1px solid #909090;\n" + "			cursor: pointer;\n"
				+ "			font-size: 16px;\n" + "			padding: 5px 10px 5px 10px;\n"
				+ "			text-decoration: none;\n" + "			color: #505050;\n" + "		}\n" + "\n"
				+ "		.btnPolitica:hover {\n" + "			background-color: hsl(0, 0%, 87%);\n" + "\n" + "\n"
				+ "		}\n" + "\n" + "		.footer {\n" + "			margin-top: 40px;\n" + "		}\n" + "\n"
				+ "		@media only screen and (max-width: 560px) {\n" + "			.btnPolitica {\n"
				+ "				font-size: 12px;\n" + "			}\n" + "		}\n" + "\n"
				+ "		@media only screen and (max-width: 420px) {\n" + "			.btnPolitica {\n"
				+ "				font-size: 10px;\n" + "			}\n" + "		}\n" + "\n"
				+ "		@media only screen and (max-width: 360px) {\n" + "			.btnPolitica {\n"
				+ "				font-size: 8px;\n" + "			}\n" + "		}\n" + "	</style>\n"
				+ "	<style type=\"text/css\" id=\"media-query\">\n" + "		@media (max-width: 620px) {\n" + "\n"
				+ "			.block-grid,\n" + "			.col {\n" + "				min-width: 320px !important;\n"
				+ "				max-width: 100% !important;\n" + "				display: block !important;\n"
				+ "			}\n" + "\n" + "			.block-grid {\n" + "				width: 100% !important;\n"
				+ "			}\n" + "\n" + "			.col {\n" + "				width: 100% !important;\n"
				+ "			}\n" + "\n" + "			.col>div {\n" + "				margin: 0 auto;\n" + "			}\n"
				+ "\n" + "			img.fullwidth,\n" + "			img.fullwidthOnMobile {\n"
				+ "				max-width: 100% !important;\n" + "			}\n" + "\n" + "			.no-stack .col {\n"
				+ "				min-width: 0 !important;\n" + "				display: table-cell !important;\n"
				+ "			}\n" + "\n" + "			.no-stack.two-up .col {\n"
				+ "				width: 50% !important;\n" + "			}\n" + "\n" + "			.no-stack .col.num4 {\n"
				+ "				width: 33% !important;\n" + "			}\n" + "\n" + "			.no-stack .col.num8 {\n"
				+ "				width: 66% !important;\n" + "			}\n" + "\n" + "			.no-stack .col.num4 {\n"
				+ "				width: 33% !important;\n" + "			}\n" + "\n" + "			.no-stack .col.num3 {\n"
				+ "				width: 25% !important;\n" + "			}\n" + "\n" + "			.no-stack .col.num6 {\n"
				+ "				width: 50% !important;\n" + "			}\n" + "\n" + "			.no-stack .col.num9 {\n"
				+ "				width: 75% !important;\n" + "			}\n" + "\n" + "			.video-block {\n"
				+ "				max-width: none !important;\n" + "			}\n" + "\n" + "			.mobile_hide {\n"
				+ "				min-height: 0px;\n" + "				max-height: 0px;\n"
				+ "				max-width: 0px;\n" + "				display: none;\n"
				+ "				overflow: hidden;\n" + "				font-size: 0px;\n" + "			}\n" + "\n"
				+ "			.desktop_hide {\n" + "				display: block !important;\n"
				+ "				max-height: none !important;\n" + "			}\n" + "		}\n" + "	</style>\n"
				+ "</head>\n" + "\n"
				+ "<body class=\"clean-body\" style=\"margin: 0; padding: 0; -webkit-text-size-adjust: 100%; background-color: #ffffff;\">\n"
				+ "	<table class=\"nl-container\"\n"
				+ "		style=\"table-layout: fixed; vertical-align: top; min-width: 320px; Margin: 0 auto; border-spacing: 0; border-collapse: collapse; mso-table-lspace: 0pt; mso-table-rspace: 0pt; background-color: #ffffff; width: 100%;\"\n"
				+ "		cellpadding=\"0\" cellspacing=\"0\" role=\"presentation\" width=\"100%\" bgcolor=\"#ffffff\" valign=\"top\">\n"
				+ "		<tbody>\n" + "			<tr style=\"vertical-align: top;\" valign=\"top\">\n"
				+ "				<td style=\"word-break: break-word; vertical-align: top;\" valign=\"top\">\n" + "\n"
				+ "					<!--Header-->\n" + "					<div style=\"background-color:#db2824;\">\n"
				+ "						<div class=\"block-grid \"\n"
				+ "							style=\"Margin: 0 auto; min-width: 320px; max-width: 600px; overflow-wrap: break-word; word-wrap: break-word; word-break: break-word; background-color: transparent;\">\n"
				+ "							<div\n"
				+ "								style=\"border-collapse: collapse;display: table;width: 100%;background-color:transparent;\">\n"
				+ "								<div class=\"col num12\"\n"
				+ "									style=\"min-width: 320px; max-width: 600px; display: table-cell; vertical-align: top; width: 600px;\">\n"
				+ "									<div style=\"width:100% !important;\">\n"
				+ "										<div\n"
				+ "											style=\"border-top:0px solid transparent; border-left:0px solid transparent; border-bottom:0px solid transparent; border-right:0px solid transparent; padding-top:10px; padding-bottom:6px; padding-right: 0px; padding-left: 0px;\">\n"
				+ "											<div class=\"img-container center fixedwidth\" align=\"center\"\n"
				+ "												style=\"padding-right: 0px;padding-left: 0px;\">\n"
				+ "												<a href=\"https://pizzaamericana.co/\"><img class=\"center fixedwidth\"\n"
				+ "														align=\"center\" border=\"0\"\n"
				+ "														src=\"https://pizzaamericana.co/wp-content/uploads/2020/08/Asset-3-8.png\"\n"
				+ "														alt=\"\"\n"
				+ "														style=\"text-decoration: none; -ms-interpolation-mode: bicubic; height: auto; border: 0; width: 100%; max-width: 180px; display: block;\"\n"
				+ "														width=\"120\"></a>\n"
				+ "											</div>\n"
				+ "										</div>\n" + "									</div>\n"
				+ "								</div>\n" + "							</div>\n"
				+ "						</div>\n" + "					</div>\n" + "\n" + "\n"
				+ "					<div style=\"background-color:#ffffff;\">\n"
				+ "						<div class=\"block-grid \"\n"
				+ "							style=\"Margin: 0 auto; min-width: 320px; max-width: 600px; overflow-wrap: break-word; word-wrap: break-word; word-break: break-word; background-color: transparent;\">\n"
				+ "							<div\n"
				+ "								style=\"border-collapse: collapse;display: table;width: 100%;background-color:transparent;\">\n"
				+ "								<div class=\"col num12\"\n"
				+ "									style=\"min-width: 320px; max-width: 600px; display: table-cell; vertical-align: top; width: 600px;\">\n"
				+ "									<div style=\"width:100% !important;\">\n"
				+ "										<div\n"
				+ "											style=\"border-top:0px solid transparent; border-left:0px solid transparent; border-bottom:0px solid transparent; border-right:0px solid transparent; padding-top:0px; padding-bottom:0px; padding-right: 0px; padding-left: 0px;\">\n"
				+ "											<table class=\"divider\" border=\"0\" cellpadding=\"0\" cellspacing=\"0\"\n"
				+ "												width=\"100%\"\n"
				+ "												style=\"table-layout: fixed; vertical-align: top; border-spacing: 0; border-collapse: collapse; mso-table-lspace: 0pt; mso-table-rspace: 0pt; min-width: 100%; -ms-text-size-adjust: 100%; -webkit-text-size-adjust: 100%;\"\n"
				+ "												role=\"presentation\" valign=\"top\">\n"
				+ "												<tbody>\n"
				+ "													<tr style=\"vertical-align: top;\" valign=\"top\">\n"
				+ "														<td class=\"divider_inner\"\n"
				+ "															style=\"word-break: break-word; vertical-align: top; min-width: 100%; -ms-text-size-adjust: 100%; -webkit-text-size-adjust: 100%; padding-top: 0px; padding-right: 0px; padding-bottom: 0px; padding-left: 0px;\"\n"
				+ "															valign=\"top\">\n"
				+ "															<table class=\"divider_content\" border=\"0\" cellpadding=\"0\"\n"
				+ "																cellspacing=\"0\" width=\"100%\"\n"
				+ "																style=\"table-layout: fixed; vertical-align: top; border-spacing: 0; border-collapse: collapse; mso-table-lspace: 0pt; mso-table-rspace: 0pt; border-top: 0px solid transparent; height: 15px; width: 100%;\"\n"
				+ "																align=\"center\" role=\"presentation\" height=\"15\"\n"
				+ "																valign=\"top\">\n"
				+ "																<tbody>\n"
				+ "																	<tr style=\"vertical-align: top;\" valign=\"top\">\n"
				+ "																		<td style=\"word-break: break-word; vertical-align: top; -ms-text-size-adjust: 100%; -webkit-text-size-adjust: 100%;\"\n"
				+ "																			height=\"15\" valign=\"top\"><span></span></td>\n"
				+ "																	</tr>\n"
				+ "																</tbody>\n"
				+ "															</table>\n"
				+ "														</td>\n"
				+ "													</tr>\n"
				+ "												</tbody>\n"
				+ "											</table>\n"
				+ "										</div>\n" + "									</div>\n"
				+ "								</div>\n" + "							</div>\n"
				+ "						</div>\n" + "					</div>\n" + "\n" + "\n" + "\n" + "\n" + "\n"
				+ "\n" + "\n" + "					<!--Seccion 2-->\n"
				+ "					<div style=\"background-color:transparent;\">\n"
				+ "						<div class=\"block-grid mixed-two-up\"\n"
				+ "							style=\"Margin: 0 auto; min-width: 320px; max-width: 600px; overflow-wrap: break-word; word-wrap: break-word; word-break: break-word; background-color: transparent;\">\n"
				+ "							<div\n"
				+ "								style=\"border-collapse: collapse;display: table;width: 100%;background-color:transparent;\">\n"
				+ "								<div class=\"col num12\"\n"
				+ "									style=\"display: table-cell; vertical-align: top; min-width: 320px; max-width: 400px; width: 400px;\">\n"
				+ "									<div style=\"width:100% !important;\">\n"
				+ "										<div\n"
				+ "											style=\"border-top:0px solid transparent; border-left:0px solid transparent; border-bottom:0px solid transparent; border-right:0px solid transparent; padding-top:5px; padding-right: 0px; padding-left: 0px;\">\n"
				+ "											<div\n"
				+ "												style=\"color:#000000;font-family: 'Montserrat', sans-serif; line-height:1.5;padding-top:13px;padding-right:3px;padding-left:3px;\">\n"
				+ "												<div class=\"tioSam\">\n"
				+ "													<img src=\"https://pizzaamericana.co/wp-content/uploads/2020/08/Asset-4-8.png\"\n"
				+ "														alt=\"\" title=\"Alternate text\"\n"
				+ "														style=\"text-decoration: none; -ms-interpolation-mode: bicubic; height: auto; border: 0; width: 100%; max-width: 155px; display: block;\"\n"
				+ "														width=\"140\">\n"
				+ "												</div>\n"
				+ "												<div class=\"contSeccion2\"\n"
				+ "													style=\"text-align:center; line-height: 1.5; font-size: 12px; color: #000000; font-family: 'Montserrat', sans-serif; mso-line-height-alt: 18px;\">\n"
				+ "\n" + "													<p\n"
				+ "														style=\"text-align: center; line-height: 1.5; word-break: break-word; font-size: 22px; mso-line-height-alt: 33px; margin: 0;\">\n"
				+ "													<p style=\"font-size: 30px; margin-bottom: -6px;\">\n"
				+ "														<strong>Hola,</strong></p>\n"
				+ "													</p>\n"
				+ "													<a\n"
				+ "														style=\"text-decoration:none;color:#ffffff;background-color:#1f376d;border-radius:6px;-webkit-border-radius:6px;-moz-border-radius:6px;width:auto; width:auto; \n"
				+ "														padding:10px 90px 10px 90px;font-family: 'Montserrat', sans-serif; mso-border-alt:none;word-break:keep-all; font-size: 18px;\">"
				+ nombres + "</a>\n" + "												</div>\n"
				+ "											</div>\n"
				+ "										</div>\n" + "									</div>\n"
				+ "								</div>\n" + "							</div>\n"
				+ "						</div>\n" + "					</div>\n" + "\n" + "\n" + "\n" + "\n" + "\n"
				+ "\n" + "					<!--Hemos recibido tu pedido-->\n"
				+ "					<div style=\"background-color:transparent;\">\n"
				+ "						<div class=\"block-grid \"\n"
				+ "							style=\"Margin: 0 auto; min-width: 320px; max-width: 600px; overflow-wrap: break-word; word-wrap: break-word; word-break: break-word; background-color: #ffffff;\">\n"
				+ "							<div style=\"border-collapse: collapse;display: table;width: 100%;background-color:#ffffff;\">\n"
				+ "								<div class=\"col num12\"\n"
				+ "									style=\"min-width: 320px; max-width: 600px; display: table-cell; vertical-align: top; width: 600px;\">\n"
				+ "									<div style=\"width:100% !important;\">\n" + "\n"
				+ "										<div\n"
				+ "											style=\"border-top:0px solid transparent; border-left:0px solid transparent; border-bottom:0px solid transparent; border-right:0px solid transparent; padding-top:0px; padding-bottom:0px; padding-right: 0px; padding-left: 0px;\">\n"
				+ "											<div\n"
				+ "												style=\"color:#555555;font-family: 'Montserrat', sans-serif; line-height:1.5;padding-top:0px;padding-right:40px;padding-left:15px;\">\n"
				+ "												<div class=\"estadoPedido\"\n"
				+ "													style=\"font-size: 14px; line-height: 1.5; font-family: 'Montserrat', sans-serif; color: #555555; mso-line-height-alt: 21px;\">\n"
				+ "													<p\n"
				+ "														style=\"font-size: 16px; line-height: 1.5; word-break: break-word; text-align: center; font-family: 'Montserrat', sans-serif; mso-line-height-alt: 24px; margin: 0;\">\n"
				+ "														<span style=\"font-size: 16px;\"><strong>Hemos recibido tu pedido\n"
				+ "																# " + idOrdenComercio
				+ "</strong></span></p>\n" + "												</div>\n"
				+ "											</div>\n" + "\n"
				+ "											<table class=\"divider\" border=\"0\" cellpadding=\"0\" cellspacing=\"0\"\n"
				+ "												width=\"100%\"\n"
				+ "												style=\"table-layout: fixed; vertical-align: top; border-spacing: 0; border-collapse: collapse; mso-table-lspace: 0pt; mso-table-rspace: 0pt; min-width: 100%; -ms-text-size-adjust: 100%; -webkit-text-size-adjust: 100%;\"\n"
				+ "												role=\"presentation\" valign=\"top\">\n"
				+ "												<tbody>\n"
				+ "													<tr style=\"vertical-align: top;\" valign=\"top\">\n"
				+ "														<td class=\"divider_inner\"\n"
				+ "															style=\"word-break: break-word; vertical-align: top; min-width: 100%; -ms-text-size-adjust: 100%; -webkit-text-size-adjust: 100%; padding-top: 10px; padding-right: 15px; padding-bottom: 10px; padding-left: 15px;\"\n"
				+ "															valign=\"top\">\n"
				+ "															<table class=\"divider_content\" border=\"0\" cellpadding=\"0\"\n"
				+ "																cellspacing=\"0\" width=\"100%\"\n"
				+ "																style=\"table-layout: fixed; vertical-align: top; border-spacing: 0; border-collapse: collapse; mso-table-lspace: 0pt; mso-table-rspace: 0pt; border-top: 1px solid #E9EBEB; width: 100%;\"\n"
				+ "																align=\"center\" role=\"presentation\" valign=\"top\">\n"
				+ "																<tbody>\n"
				+ "																	<tr style=\"vertical-align: top;\" valign=\"top\">\n"
				+ "																		<td style=\"word-break: break-word; vertical-align: top; -ms-text-size-adjust: 100%; -webkit-text-size-adjust: 100%;\"\n"
				+ "																			valign=\"top\"><span></span></td>\n"
				+ "																	</tr>\n"
				+ "																</tbody>\n"
				+ "															</table>\n"
				+ "														</td>\n"
				+ "													</tr>\n"
				+ "												</tbody>\n"
				+ "											</table>\n" + "\n"
				+ "										</div>\n" + "\n"
				+ "									</div>\n" + "								</div>\n"
				+ "							</div>\n" + "						</div>\n"
				+ "					</div>\n" + "\n" + "\n" + "\n" + "\n" + "\n"
				+ "					<!--Contacto Direcciones y telefono-->\n"
				+ "					<div style=\"background-color:transparent;\">\n"
				+ "						<div class=\"block-grid mixed-two-up\"\n"
				+ "							style=\"Margin: 0 auto; min-width: 320px; max-width: 600px; overflow-wrap: break-word; word-wrap: break-word; word-break: break-word; background-color: transparent;\">\n"
				+ "							<div class=\"contDirTel\"\n"
				+ "								style=\"border-collapse: collapse;display: table;width: 100%;background-color:transparent;\">\n"
				+ "								<div class=\"col num12\"\n"
				+ "									style=\"display: table-cell; vertical-align: top; min-width: 320px; max-width: 400px; width: 400px;\">\n"
				+ "									<div>\n" + "										<div>\n"
				+ "											<div class=\"icoLeft\">\n"
				+ "												<img class=\"center autowidth\" align=\"center\" border=\"0\"\n"
				+ "													src=\"https://pizzaamericana.co/wp-content/uploads/2020/08/Asset-9-8.png\"\n"
				+ "													alt=\"\"\n"
				+ "													style=\"text-decoration: none; -ms-interpolation-mode: bicubic; height: auto; border: 0; width: 100%; max-width: 17px;\"\n"
				+ "													width=\"17\">\n"
				+ "											</div>\n"
				+ "											<div class=\"icoRight\">\n"
				+ "												<p\n"
				+ "													style=\"font-size: 16px; line-height: 1.2; text-align: left; word-break: break-word; font-family: 'Montserrat', sans-serif; mso-line-height-alt: 19px; margin: 0;\">\n"
				+ "													Para ser entregado en " + direccion
				+ " En la zona\n" + "													 " + zona + ".</p>\n"
				+ "												<p\n"
				+ "													style=\"font-size: 16px; line-height: 1.2; text-align: left; word-break: break-word; font-family: 'Montserrat', sans-serif; mso-line-height-alt: 19px; margin: 0;\">\n"
				+ "													Con la información adicional "
				+ observacionAdicional + ".</p>\n" + "											</div>\n"
				+ "										</div>\n"
				+ "										<div class=\"conTel\">\n"
				+ "											<div class=\"icoLeft\">\n"
				+ "												<img class=\"center autowidth\" align=\"center\" border=\"0\"\n"
				+ "													src=\"https://pizzaamericana.co/wp-content/uploads/2020/08/Asset-10-8.png\"\n"
				+ "													alt=\"\"\n"
				+ "													style=\"text-decoration: none; -ms-interpolation-mode: bicubic; height: auto; border: 0; width: 100%; max-width: 17px;\"\n"
				+ "													width=\"17\">\n"
				+ "											</div>\n"
				+ "											<div class=\"icoRight\"\">\n"
				+ "												<p\n"
				+ "													style=\" font-size: 16px; line-height: 1.2; text-align: left; word-break: break-word;\n"
				+ "												font-family: 'Montserrat' , sans-serif; mso-line-height-alt: 19px;\n"
				+ "												margin: 0;\">\n"
				+ "												El teléfono que has dejado es " + telefonoContacto
				+ ".</p>\n" + "											</div>\n"
				+ "										</div>\n" + "									</div>\n"
				+ "								</div>\n" + "							</div>\n"
				+ "						</div>\n" + "					</div>\n" + "					</div>\n" + "\n"
				+ "\n" + "\n" + "\n" + "\n" + "\n" + "\n" + "\n"
				+ "					<!--Informacion de lineas telefonicas-->\n"
				+ "					<div style=\"background-color:transparent;\">\n"
				+ "						<div class=\"block-grid \"\n"
				+ "							style=\"Margin: 0 auto; min-width: 320px; max-width: 600px; overflow-wrap: break-word; word-wrap: break-word; word-break: break-word; background-color: transparent;\">\n"
				+ "							<div\n"
				+ "								style=\"border-collapse: collapse;display: table;width: 100%;background-color:transparent;\">\n"
				+ "								<div class=\"col num12\"\n"
				+ "									style=\"min-width: 320px; max-width: 600px; display: table-cell; vertical-align: top; width: 600px;\">\n"
				+ "									<div style=\"width:100% !important;\">\n"
				+ "										<div\n"
				+ "											style=\"border-top:0px solid transparent; border-left:0px solid transparent; border-bottom:0px solid transparent; border-right:0px solid transparent; padding-top:20px; padding-bottom:0px; padding-right: 0px; padding-left: 0px;\">\n"
				+ "											<div\n"
				+ "												style=\"color:#555555;font-family: 'Montserrat', sans-serif; line-height:1.5;padding-top:0px;padding-right:0px;padding-bottom:0px;padding-left:0px;\">\n"
				+ "												<div\n"
				+ "													style=\"font-size: 14px; line-height: 1.5; font-family: 'Montserrat', sans-serif; color: #555555; mso-line-height-alt: 21px;\">\n"
				+ "													<p class=\"txtInfoLineas\"\n"
				+ "														style=\"font-size: 14px; line-height: 1.5; word-break: break-word; font-family: 'Montserrat', sans-serif; mso-line-height-alt: 21px; margin: 0;\">\n"
				+ "														Por favor si alguno de estos datos es incorrecto comunícate con\n"
				+ "														nosotros a los números 4444553 - 4442525 -4804660. Recuerda si\n"
				+ "														tu pago es en línea y no has realizado el pago estaremos\n"
				+ "														esperando que el pago se refleje para iniciar la elaboración de\n"
				+ "														tu pedido.</p>\n"
				+ "												</div>\n"
				+ "											</div>\n" + "\n" + "\n" + "\n"
				+ "											<!--Boton de politicas de tratamiento de datos-->\n"
				+ "											<div\n"
				+ "												style=\"color:#555555;font-family: 'Montserrat', sans-serif; line-height:1.5;padding-top:20px;padding-right:10px;padding-bottom:0px;padding-left:10px;\">\n"
				+ "												<div class=\"contPolitica\"\n"
				+ "													style=\"font-size: 14px; line-height: 1.5; color: #555555; font-family: 'Montserrat', sans-serif; mso-line-height-alt: 21px;\">\n"
				+ "													<a href=\"https://pizzaamericana.co/politica-de-tratamiento-de-datos\"\n"
				+ "														class=\"btnPolitica\">Conoce nuestras Políticas de tratamientos de\n"
				+ "														datos personales</a>\n"
				+ "												</div>\n"
				+ "											</div>\n"
				+ "										</div>\n" + "									</div>\n"
				+ "								</div>\n" + "							</div>\n"
				+ "						</div>\n" + "					</div>\n" + "\n" + "\n" + "\n" + "\n" + "\n"
				+ "\n" + "\n" + "\n" + "\n" + "\n" + "					<!--Footer-->\n"
				+ "					<div class=\"footer\" style=\"background-color:#db2824;\">\n"
				+ "						<div class=\"block-grid\"\n"
				+ "							style=\"Margin: 0 auto; min-width: 320px; max-width: 600px; overflow-wrap: break-word; word-wrap: break-word; word-break: break-word; background-color: transparent;\">\n"
				+ "							<div\n"
				+ "								style=\"border-collapse: collapse;display: table;width: 100%;background-color:transparent;\">\n"
				+ "								<div class=\"col num12\"\n"
				+ "									style=\"min-width: 320px; max-width: 600px; display: table-cell; vertical-align: top; width: 600px;\">\n"
				+ "									<div style=\"width:100% !important;\">\n"
				+ "										<div\n"
				+ "											style=\"border-top:0px solid transparent; border-left:0px solid transparent; border-bottom:0px solid transparent; border-right:0px solid transparent; padding-top:20px; padding-bottom:20px; padding-right: 0px; padding-left: 0px;\">\n"
				+ "											<div\n"
				+ "												style=\"color:#555555;font-family: 'Montserrat', sans-serif; line-height:1.2;padding-top:10px;padding-right:10px;padding-bottom:10px;padding-left:10px;\">\n"
				+ "												<div\n"
				+ "													style=\"line-height: 1; font-size: 12px; font-family: 'Montserrat', sans-serif; color: #555555; mso-line-height-alt: 14px;\">\n"
				+ "													<p\n"
				+ "														style=\"font-size: 18px; line-height: 1; text-align: center; font-family: 'Montserrat', sans-serif; word-break: break-word; mso-line-height-alt: 22px; margin: 0;\">\n"
				+ "														<span style=\"font-size: 24px; color: #ffffff;\">¡Gracias por\n"
				+ "															comprar en PizzaAmericana.co!</span></p>\n"
				+ "												</div>\n"
				+ "											</div>\n"
				+ "											<div class=\"img-container center autowidth\" align=\"center\"\n"
				+ "												style=\"text-align:center; padding-right: 0px;padding-left: 0px;\">\n"
				+ "												<p>\n"
				+ "													<a href=\"https://www.facebook.com/pizzaamericana.co\">\n"
				+ "														<img class=\"center autowidth\" align=\"center\" border=\"0\"\n"
				+ "															src=\"https://pizzaamericana.co/wp-content/uploads/2020/08/Asset-8-8.png\"\n"
				+ "															alt=\"\" title=\"\"\n"
				+ "															style=\"text-decoration: none; -ms-interpolation-mode: bicubic; height: auto; border: 0; width: 100%; max-width: 25px;\"\n"
				+ "															width=\"26\"></a>\n"
				+ "													<a href=\"https://www.instagram.com/pizzaamericana.co/\"><img\n"
				+ "															class=\"center autowidth\" align=\"center\" border=\"0\"\n"
				+ "															src=\"https://pizzaamericana.co/wp-content/uploads/2020/08/Asset-7-8.png\"\n"
				+ "															alt=\"\" title=\"\"\n"
				+ "															style=\"text-decoration: none; -ms-interpolation-mode: bicubic; height: auto; border: 0; width: 100%; max-width: 27px;\"\n"
				+ "															width=\"26\"></a>\n"
				+ "													<a href=\"https://pizzaamericana.co/\"><img class=\"center autowidth\"\n"
				+ "															align=\"center\" border=\"0\"\n"
				+ "															src=\"https://pizzaamericana.co/wp-content/uploads/2020/08/Asset-5-8.png\"\n"
				+ "															alt=\"\" title=\"\"\n"
				+ "															style=\"text-decoration: none; -ms-interpolation-mode: bicubic; height: auto; border: 0; width: 100%; max-width: 26px;\"\n"
				+ "															width=\"26\"></a>\n"
				+ "													<a href=\"https://pizzaamericana.co/\"\n"
				+ "														style=\"font-family: 'Montserrat', sans-serif; color: #ffffff; font-size: 18px; text-decoration: none;\">PizzaAmericana.co</a>\n"
				+ "												</p>\n"
				+ "											</div>\n"
				+ "										</div>\n" + "									</div>\n"
				+ "								</div>\n" + "							</div>\n"
				+ "						</div>\n" + "					</div>\n" + "				</td>\n"
				+ "			</tr>\n" + "		</tbody>\n" + "	</table>\n" + "</body>\n" + "\n" + "</html>";
		return (htmlTemplate);
	}

	/**
	 * Método en la capa controladora que se encarga del cambio de un pedido en
	 * cuanto al cambio de tienda
	 * 
	 * @param idTienda
	 * @param idPedido
	 * @param idCliente
	 * @return
	 */
	public String realizarCambioPedido(int idTienda, int idPedido, int idCliente) {
		JSONObject respuesta = new JSONObject();
		boolean resultado = PedidoDAO.realizarCambioPedido(idTienda, idPedido, idCliente);
		if (resultado) {
			respuesta.put("resultado", "OK");
		} else {
			respuesta.put("resultado", "NOK");
		}
		return (respuesta.toJSONString());
	}

	public String actualizarFormaPago(int idPedido, int idFormaPagoNueva, double valorFormaPagoNueva, double valorTotal,
			boolean virtualOrigen, boolean virtualDestino) {
		JSONObject respuesta = new JSONObject();
		boolean resultado = PedidoDAO.actualizarFormaPago(idPedido, idFormaPagoNueva, valorFormaPagoNueva, valorTotal,
				virtualOrigen, virtualDestino);
		if (resultado) {
			respuesta.put("resultado", "OK");
		} else {
			respuesta.put("resultado", "NOK");
		}
		return (respuesta.toJSONString());
	}

	public void registrarPagoVirtualTienda(int idPedidoTienda, int idTienda, double valorPagoVirtual,
			double valorPedido, String idLink) {
		PedidoPagoVirtualConsolidadoDAO.insertarPedidoPagoVirtual(idPedidoTienda, idTienda, valorPagoVirtual,
				valorPedido, idLink);
	}

	public String obtenerDescuentoDiarioPedido(int idPedido) {
		JSONObject respuesta = new JSONObject();
		// Definimos la variable donde iremos almacenando el descuento
		double valorDescuento = obtenerDescuentoDiarioPedidoVal(idPedido, "C");
		respuesta.put("descuento", valorDescuento);
		respuesta.put("motivodescuento", "DESCUENTOS GENERALES DIARIOS");
		return (respuesta.toJSONString());
	}

	public double obtenerDescuentoDiarioPedidoVal(int idPedido, String canal) {
		double valorDescuento = 0;
		double descuentoTemp = 0;
		// Recuperamos los descuentos que aplican para el día en cuestión como un
		// arrayList
		ArrayList<DescuentoGeneral> descuentos = DescuentoGeneralDAO.obtenerDescuentosGenerales(canal);
		// Recuperamos el detalle pedido del pedido en cuestión
		ArrayList<DetallePedido> detallesPedido = capaDAOCC.DetallePedidoDAO.obtenerDetallesPedidoResumido(idPedido);
		// Comenzamos a recorrer cada uno de los descuentos y recorriendo cada uno de
		// los detalle pedido
		for (int i = 0; i < descuentos.size(); i++) {
			DescuentoGeneral descTemp = descuentos.get(i);
			// Colocamos condicional si el descuento es tipo producto
			if (descTemp.getTipoDescuento().equals(new String("P"))) {
				for (int j = 0; j < detallesPedido.size(); j++) {
					DetallePedido detPedidoTemp = detallesPedido.get(j);
					// Validamos si el producto es sujeto a descuento
					if (detPedidoTemp.getIdproducto() == descTemp.getIdProducto()) {
						// En caso de que coincidan los productos tendremos dos situaciones en las que
						// aplica el descuento
						// Si el idExcepción es diferente de cero y aplica Excepcion es S o idExcepcion
						// es cero
						if ((detPedidoTemp.getIdexcepcion() > 0
								&& descTemp.getAplicaExcepcion().equals(new String("S")))
								|| (detPedidoTemp.getIdexcepcion() == 0)) {
							// Verificamos si el descuento es en pesos o en caso contrario si es en
							// porcentaje.
							if (descTemp.getValorPesos() > 0) {
								descuentoTemp = (descTemp.getValorPesos());
							} else {
								double totalDetallePedido = capaDAOCC.DetallePedidoDAO.obtenerTotalDetallePedidoPadre(
										detPedidoTemp.getIdpedido(), detPedidoTemp.getIddetallepedido());
								descuentoTemp = totalDetallePedido * (((double) descTemp.getValorPorcentaje()) / 100);
							}
							// acumulamos el valor de descuento en la variable dispuesta para tal fin
							valorDescuento = valorDescuento + descuentoTemp;
						}
					}
				}
			} else if (descTemp.getTipoDescuento().equals(new String("I"))) {
				// Cuando es por ingredientes la idea es que el descuento se maneja en pesos
				double descuentoDisponible = 0;
				double valorMaximoDescuento = descTemp.getValorPesos();
				// La lógica consiste en mirar cada detalle pedido ver si el producto le aplica
				// la promoción de Ingredientes
				// Si le aplica ir y revisar las adiciones y sumar el valor su costo y hacerle
				// el descuento pertinente
				for (int j = 0; j < detallesPedido.size(); j++) {
					DetallePedido detPedidoTemp = detallesPedido.get(j);
					if (detPedidoTemp.getIdproducto() == descTemp.getIdProducto()) {
						// En caso de que coincidan los productos tendremos dos situaciones en las que
						// aplica el descuento
						// Si el idExcepción es diferente de cero y aplica Excepcion es S o idExcepcion
						// es cero
						if ((detPedidoTemp.getIdexcepcion() > 0
								&& descTemp.getAplicaExcepcion().equals(new String("S")))
								|| (detPedidoTemp.getIdexcepcion() == 0)) {
							descuentoDisponible = valorMaximoDescuento;
							// Validamos que la oferta si tenga un descuento disponible
							if (valorMaximoDescuento > 0) {
								// Recuperamos los idDetallePedido que corresponden a las adiciones del producto
								// principal y vamos a realizar el cálculo
								ArrayList<Integer> adicionesDetalle = AdicionDetallePedidoDAO
										.ObtenerIdAdicionDetallePedido(detPedidoTemp.getIddetallepedido());
								for (int z = 0; z < adicionesDetalle.size(); z++) {
									// Comenzamos a procesar las adiciones que tiene el detalle Pedido
									Integer detPedido = (Integer) adicionesDetalle.get(z);
									DetallePedido detPedAdi = capaDAOCC.DetallePedidoDAO
											.obtenerDetallePedido(detPedido.intValue());
									if ((descuentoDisponible - detPedAdi.getValortotal()) > 0) {
										valorDescuento = valorDescuento + detPedAdi.getValortotal();
										descuentoDisponible = descuentoDisponible - detPedAdi.getValortotal();
									} else {
										valorDescuento = valorDescuento + descuentoDisponible;
										descuentoDisponible = 0;
										break;
									}
								}
							}
						}
					}
				}
			}

		}
		return (valorDescuento);
	}

//	public static void main(String args[])
//	{
//		PedidoCtrl PedidoCtrl = new PedidoCtrl();
//		PedidoCtrl.verificarEnvioLinkPagosProcesoWompi(435653, 275623, 10000, 1);
//	}

	// TIENDA VIRTUAL WORDPRESS
//	public static void main(String[] args)
//	{
//		String strInicial = "{\"id\":15294,\"parent_id\":0,\"number\":\"15294\",\"order_key\":\"wc_order_63kFblzevMDiC\",\"created_via\":\"checkout\",\"version\":\"4.0.1\",\"status\":\"processing\",\"currency\":\"COP\",\"date_created\":\"2020-11-09T14:11:55\",\"date_created_gmt\":\"2020-11-09T19:11:55\",\"date_modified\":\"2020-11-09T14:11:55\",\"date_modified_gmt\":\"2020-11-09T19:11:55\",\"discount_total\":\"0\",\"discount_tax\":\"0\",\"shipping_total\":\"0\",\"shipping_tax\":\"0\",\"cart_tax\":\"0\",\"total\":\"30000\",\"total_tax\":\"0\",\"prices_include_tax\":false,\"customer_id\":6,\"customer_ip_address\":\"200.122.197.98\",\"customer_user_agent\":\"Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/86.0.4240.183 Safari/537.36\",\"customer_note\":\"\",\"billing\":{\"first_name\":\"Juan David\",\"last_name\":\"Botero\",\"company\":\"\",\"address_1\":\"Calle 63A # 47 - 27 Medellin\",\"address_2\":\"\",\"city\":\"\",\"state\":\"\",\"postcode\":\"\",\"country\":\"CO\",\"email\":\"jubote1@gmail.com\",\"phone\":\"3148807777\"},\"shipping\":{\"first_name\":\"Juan David\",\"last_name\":\"Botero\",\"company\":\"\",\"address_1\":\"\",\"address_2\":\"\",\"city\":\"\",\"state\":\"\",\"postcode\":\"\",\"country\":\"CO\"},\"payment_method\":\"cod\",\"payment_method_title\":\"Pago en efectivo\",\"transaction_id\":\"\",\"date_paid\":null,\"date_paid_gmt\":null,\"date_completed\":null,\"date_completed_gmt\":null,\"cart_hash\":\"c1461c74dbe59f9fa33fd33a1113cd23\",\"meta_data\":[{\"id\":540163,\"key\":\"_billing_Confirmar_Direcciu00f3n\",\"value\":\"\"},{\"id\":540164,\"key\":\"_billing_cantidad_pago\",\"value\":\"50000\"},{\"id\":540165,\"key\":\"_billing_sede\",\"value\":\"Sede Manrique Piloto\"},{\"id\":540166,\"key\":\"_billing_tiempo\",\"value\":\"30 minutos\"},{\"id\":540167,\"key\":\"is_vat_exempt\",\"value\":\"no\"},{\"id\":540168,\"key\":\"additional_Zona/Barrio\",\"value\":\"prueba\"},{\"id\":540169,\"key\":\"additional_Observaciu00f3n_direcciu00f3n\",\"value\":\"prueba\"},{\"id\":540170,\"key\":\"_wc_facebook_for_woocommerce_order_placed\",\"value\":\"yes\"},{\"id\":540175,\"key\":\"_wc_facebook_for_woocommerce_purchase_tracked\",\"value\":\"yes\"}],\"line_items\":[{\"id\":24157,\"name\":\"Mitad Mitad!\",\"product_id\":3638,\"variation_id\":3641,\"quantity\":1,\"tax_class\":\"\",\"subtotal\":\"30000\",\"subtotal_tax\":\"0\",\"total\":\"30000\",\"total_tax\":\"0\",\"taxes\":[],\"meta_data\":[{\"id\":238495,\"key\":\"pa_tamanos\",\"value\":\"grande\"},{\"id\":238496,\"key\":\"Mitad y Mitad\",\"value\":\"Paisa\"},{\"id\":238497,\"key\":\"Mitad y Mitad\",\"value\":\"Mexicana\"},{\"id\":238498,\"key\":\"Adiciones de Grande (&#36;1.600)\",\"value\":\"Mau00edz\"},{\"id\":238499,\"key\":\"Adiciones de Grande (&#36;1.600)\",\"value\":\"Salamy\"},{\"id\":238500,\"key\":\"Selecciona tu bebida\",\"value\":\"Colombiana\"}],\"sku\":\"MITMITGRA\",\"price\":30000}],\"tax_lines\":[],\"shipping_lines\":[{\"id\":24158,\"method_title\":\"Valor del domicilio\",\"method_id\":\"flat_rate\",\"instance_id\":\"4\",\"total\":\"0\",\"total_tax\":\"0\",\"taxes\":[],\"meta_data\":[{\"id\":238506,\"key\":\"Artu00edculos\",\"value\":\"Mitad Mitad! &times; 1\"}]}],\"fee_lines\":[],\"coupon_lines\":[],\"refunds\":[],\"currency_symbol\":\"$\",\"_links\":{\"self\":[{\"href\":\"https://pizzaamericana.co/sede/wp-json/wc/v3/orders/15294\"}],\"collection\":[{\"href\":\"https://pizzaamericana.co/sede/wp-json/wc/v3/orders\"}],\"customer\":[{\"href\":\"https://pizzaamericana.co/sede/wp-json/wc/v3/customers/6\"}]}}";
//		byte[] byteText = null;
//		try {
//			byteText = strInicial.getBytes("UTF-8");
//		} catch (UnsupportedEncodingException e1) {
//			e1.printStackTrace();
//		}
//		//To get original string from byte.
//		String strJSON = "";
//		try {
//			strJSON = new String(byteText , "UTF-8");
//		} catch (UnsupportedEncodingException e) {
//			e.printStackTrace();
//		}
//		PedidoCtrl pedCtrl = new PedidoCtrl();
//		pedCtrl.insertarPedidoTiendaVirtual(strJSON);
//	}

	// TIENDA VIRTUAL KUNO
	public static void main2(String[] args) throws IOException {
		PedidoCtrl pedCtrl = new PedidoCtrl();
		/*
		 * String strInicial =
		 * "{\"count\":1,\"orders\":[{\"instructions\":\"\",\"coupons\":[492832],\"tax_list\":[],\"missed_reason\":null,\"billing_details\":null,\"fulfillment_option\":null,\"table_number\":null,\"ready\":false,\"updated_at\":\"2024-07-10T16:41:38.000Z\",\"id\":891094316,\"total_price\":42000,\"sub_total_price\":39000,\"tax_value\":0,\"persons\":0,\"latitude\":\"6.2596580486090545\",\"longitude\":\"-75.55999257605743\",\"client_first_name\":\"Pedido\",\"client_last_name\":\"PRUEBAA\",\"client_email\":\"pedidopruebaAA@gmail.com\",\"client_phone\":\"+573124066229\",\"restaurant_name\":\"Pizza Americana Manrique Piloto\",\"currency\":\"COP\",\"type\":\"delivery\",\"status\":\"accepted\",\"source\":\"website\",\"pin_skipped\":false,\"accepted_at\":\"2024-07-10T16:41:38.000Z\",\"tax_type\":\"GROSS\",\"tax_name\":\"Sales Tax\",\"fulfill_at\":\"2024-07-10T17:41:38.000Z\",\"client_language\":\"es\",\"integration_payment_provider\":null,\"integration_payment_amount\":0,\"reference\":null,\"restaurant_id\":267607,\"client_id\":68478556,\"restaurant_phone\":\"+5744444553\",\"restaurant_timezone\":\"America/Bogota\",\"delivery_zone_name\":\"Piloto\",\"outside_delivery_area\":null,\"card_type\":null,\"used_payment_methods\":[\"CASH\"],\"company_account_id\":993823,\"pos_system_id\":29888,\"restaurant_key\":\"r1RkYFNQZzaCk9yxTgqOdQjHsJiFnPTbR\",\"restaurant_country\":\"Colombia\",\"restaurant_city\":\"Medellin\",\"restaurant_zipcode\":\"050011\",\"restaurant_street\":\"Calle 68 #43-05\",\"restaurant_latitude\":\"6.263416100000011\",\"restaurant_longitude\":\"-75.55329222209016\",\"client_marketing_consent\":true,\"restaurant_token\":\"11\",\"gateway_transaction_id\":null,\"gateway_type\":null,\"client_order_count\":0,\"api_version\":2,\"payment\":\"CASH\",\"for_later\":false,\"client_address\":\"Cra. 48 #63A-35, Medellín\",\"client_address_parts\":{\"street\":\"Cra. 48 #63A-35\",\"city\":\"Medellín\"},\"items\":[{\"id\":1184916042,\"name\":\"Deditos\",\"total_item_price\":11000,\"price\":0,\"quantity\":1,\"instructions\":null,\"type\":\"promo_cart_item\",\"type_id\":492832,\"tax_rate\":0,\"tax_value\":0,\"parent_id\":null,\"item_discount\":11000,\"cart_discount_rate\":0,\"cart_discount\":0,\"tax_type\":\"GROSS\",\"options\":[]},{\"id\":1184916093,\"name\":\"DEDITOS DE MASA CON QUESO\",\"total_item_price\":11000,\"price\":11000,\"quantity\":1,\"instructions\":\"\",\"type\":\"item\",\"type_id\":8655698,\"tax_rate\":0,\"tax_value\":0,\"parent_id\":1184916042,\"item_discount\":11000,\"cart_discount_rate\":0,\"cart_discount\":0,\"tax_type\":\"GROSS\",\"options\":[]},{\"id\":1184916585,\"name\":\"DELIVERY_FEE\",\"total_item_price\":3000,\"price\":3000,\"quantity\":1,\"instructions\":null,\"type\":\"delivery_fee\",\"type_id\":565857,\"tax_rate\":0,\"tax_value\":0,\"parent_id\":null,\"item_discount\":0,\"cart_discount_rate\":0,\"cart_discount\":0,\"tax_type\":\"GROSS\",\"options\":[]},{\"id\":1184917115,\"name\":\"PIZZA AMERICANA\",\"total_item_price\":39000,\"price\":19000,\"quantity\":1,\"instructions\":\"\",\"type\":\"item\",\"type_id\":8655672,\"tax_rate\":0,\"tax_value\":0,\"parent_id\":null,\"item_discount\":0,\"cart_discount_rate\":0,\"cart_discount\":0,\"tax_type\":\"GROSS\",\"options\":[{\"id\":1028538629,\"name\":\"Mediana (6 porciones)\",\"price\":16000,\"group_name\":\"Tamaño\",\"quantity\":1,\"type\":\"size\",\"type_id\":6982284},{\"id\":1028538630,\"name\":\"Coca Cola Zero\",\"price\":4000,\"group_name\":\"Selecciona tu bebida 1.5 Litros\",\"quantity\":1,\"type\":\"option\",\"type_id\":8680737},{\"id\":1028538631,\"name\":\"Sal de Ajo\",\"price\":0,\"group_name\":\"Condimentos\",\"quantity\":1,\"type\":\"option\",\"type_id\":8680744}]}]}]}"
		 * ; byte[] byteText = null; try { byteText = strInicial.getBytes("UTF-8"); }
		 * catch (UnsupportedEncodingException e1) { e1.printStackTrace(); } //To get
		 * original string from byte. String strJSON = ""; try { strJSON = new
		 * String(byteText , "UTF-8"); } catch (UnsupportedEncodingException e) {
		 * e.printStackTrace(); } PedidoCtrl pedCtrl = new PedidoCtrl();
		 * pedCtrl.insertarPedidoTiendaVirtualKuno(strJSON, "PRUEBA");
		 */

		pedCtrl.obtenerInformacionLeadCRM("25210311");
//		Cliente clien=  new Cliente();
//		clien.setNombres("Maria Lopera");
//		clien.setApellidos("Gomez");
//		clien.setDireccion("calle 20");
//		clien.setTelefonoCelular("3004577639");
//		clien.setEmail("a.desarrollosi@gmail.com");
//	    System.out.println(pedCtrl.ClienteSalesManago(clien,false));
//	    pedCtrl.procesarSolFacturaPedidoWebBOT(1, "8060972", "PRUEBAS SAS","jubote3@gmail.com", "123");

	}

//	public static void main(String[] args)
//	{
//		String respuesta = "{\n" + 
//				"  \"event\": \"transaction.updated\",\n" + 
//				"  \"data\": {\n" + 
//				"    \"transaction\": {\n" + 
//				"        \"id\": \"1234-1610641025-49201\",\n" + 
//				"        \"amount_in_cents\": 4490000,\n" + 
//				"        \"reference\": \"MZQ3X2DE2SMX\",\n" + 
//				"        \"customer_email\": \"juan.perez@gmail.com\",\n" + 
//				"        \"currency\": \"COP\",\n" + 
//				"        \"payment_method_type\": \"NEQUI\",\n" + 
//				"        \"redirect_url\": \"https://mitienda.com.co/pagos/redireccion\",\n" + 
//				"        \"status\": \"APPROVED\",\n" + 
//				"        \"shipping_address\": null,\n" + 
//				"        \"payment_link_id\": \"VPOS_MmLnoT\",\n" + 
//				"        \"payment_source_id\": null\n" + 
//				"      }\n" + 
//				"  },\n" + 
//				"  \"environment\": \"prod\",\n" + 
//				"  \"signature\": {\n" + 
//				"    \"properties\": [\n" + 
//				"      \"transaction.id\",\n" + 
//				"      \"transaction.status\",\n" + 
//				"      \"transaction.amount_in_cents\"\n" + 
//				"    ],\n" + 
//				"    \"checksum\": \"3476DDA50F64CD7CBD160689640506FEBEA93239BC524FC0469B2C68A3CC8BD0\"\n" + 
//				"  },\n" + 
//				"  \"timestamp\": 1530291411,\n" + 
//				"  \"sent_at\":  \"2018-07-20T16:45:05.000Z\"\n" + 
//				"}";
//		PedidoCtrl pedCtrl = new PedidoCtrl();
//		pedCtrl.capturarEventoPagoWompi(respuesta);
//	}

	public String avanzarEstadoPedidoDomicilioLog(int idPedidoTienda, int idTienda, String claveUsuario,
			String observacion) {
		String respuesta = "";
		// Realizamos la invocación mediante el uso de HTTPCLIENT
		HttpClient client = utilidadesCC.ClientesHttp.apache();
		// Recuperamos la tienda que requerimos trabajar con el servicio
		Tienda tienda = TiendaDAO.obtenerTienda(idTienda);
		if (tienda != null) {
			// Realizar invocación de servicio en tienda
			String rutaURL = tienda.getUrl() + "DarEntregaDomicilio?idpedidotienda=" + idPedidoTienda + "&claveusuario="
					+ claveUsuario + "&idtienda=" + idTienda + "&observacion=" + observacion;
			HttpGet request = new HttpGet(rutaURL);
			try {
				// Se realiza la ejecución del servicio de finalizar pedido
				HttpResponse responseFinPed = client.execute(request);
				try {
					if (responseFinPed.getEntity() != null) {
						respuesta = EntityUtils.toString(responseFinPed.getEntity(), StandardCharsets.UTF_8);
					}
				} finally {
					EntityUtils.consumeQuietly(responseFinPed.getEntity());
				}
				System.out.println(respuesta);
			} catch (Exception e) {
				System.out.println(e.toString());
			}
		}
		if (respuesta.equals(new String(""))) {
			JSONObject resultado = new JSONObject();
			resultado.put("resultado", "error");
			resultado.put("tipo_error", "error servicio tienda");
		}
		return (respuesta);
	}

	// CambiarFormaPagoPedidoApp
	public String cambiarFormaPagoPedidoApp(int idPedidoTienda, int idTienda, String claveUsuario, String observacion,
			int idFormaPago) {
		JSONObject resultado = new JSONObject();

		// ⛔ Validar forma de pago
		if (idFormaPago == 0) {
			resultado.put("resultado", "error");
			resultado.put("tipo_error", "idformapago_invalido");
			return resultado.toString();
		}

		HttpClient client = utilidadesCC.ClientesHttp.apache();
		Tienda tienda = TiendaDAO.obtenerTienda(idTienda);

		if (tienda == null) {
			resultado.put("resultado", "error");
			resultado.put("tipo_error", "tienda_no_encontrada");
			return resultado.toString();
		}

		try {
			// Codificar observación para URL
			String obsEncoded = URLEncoder.encode(observacion, "UTF-8");

			// Construir URL del servicio
			String rutaURL = tienda.getUrl() + "CambiarFormaPagoPedidoApp?idpedidotienda=" + idPedidoTienda
					+ "&claveusuario=" + claveUsuario + "&idtienda=" + idTienda + "&observacion=" + obsEncoded
					+ "&idformapago=" + idFormaPago;

			HttpGet request = new HttpGet(rutaURL);

			HttpResponse responseFinPed = client.execute(request);
			String respuesta = "";
			try {
				if (responseFinPed.getEntity() != null) {
					respuesta = EntityUtils.toString(responseFinPed.getEntity(), StandardCharsets.UTF_8);
				}
			} finally {
				EntityUtils.consumeQuietly(responseFinPed.getEntity());
			}

			// Si servicio de tienda respondió vacío → error
			if (respuesta.trim().isEmpty()) {
				resultado.put("resultado", "error");
				resultado.put("tipo_error", "sin_respuesta_tienda");
				return resultado.toString();
			}

			return respuesta;

		} catch (Exception e) {

			resultado.put("resultado", "error");
			resultado.put("tipo_error", "excepcion_llamando_tienda");
			resultado.put("detalle", e.toString());
			return resultado.toString();
		}
	}

	// CambiarFormaPagoPedidoApp
	public String obtenerResumenDomiciliarioApp(int idTienda, String claveUsuario) {
		String respuesta = "";
		// Realizamos la invocación mediante el uso de HTTPCLIENT
		HttpClient client = utilidadesCC.ClientesHttp.apache();
		// Recuperamos la tienda que requerimos trabajar con el servicio
		Tienda tienda = TiendaDAO.obtenerTienda(idTienda);
		if (tienda != null) {
			// Realizar invocación de servicio en tienda
			String rutaURL = tienda.getUrl() + "ObtenerResumenDomiciliarioApp?claveusuario=" + claveUsuario
					+ "&idtienda=" + idTienda;
			HttpGet request = new HttpGet(rutaURL);
			try {
				// Se realiza la ejecución del servicio de finalizar pedido
				HttpResponse responseFinPed = client.execute(request);
				try {
					if (responseFinPed.getEntity() != null) {
						respuesta = EntityUtils.toString(responseFinPed.getEntity(), StandardCharsets.UTF_8);
					}
				} finally {
					EntityUtils.consumeQuietly(responseFinPed.getEntity());
				}
				System.out.println(respuesta);
			} catch (Exception e) {
				System.out.println(e.toString());
			}
		}
		if (respuesta.equals(new String(""))) {
			JSONObject resultado = new JSONObject();
			resultado.put("resultado", "error");
			resultado.put("tipo_error", "error servicio tienda");
		}
		return (respuesta);
	}

	public String obtenerResumenDomiciliarioAppV2(int idTienda, String claveUsuario) {
		String respuesta = "";
		// Realizamos la invocación mediante el uso de HTTPCLIENT
		HttpClient client = utilidadesCC.ClientesHttp.apache();
		// Recuperamos la tienda que requerimos trabajar con el servicio
		Tienda tienda = TiendaDAO.obtenerTienda(idTienda);
		if (tienda != null) {
			// Realizar invocación de servicio en tienda
			String rutaURL = tienda.getUrl() + "ObtenerResumenDomiciliarioAppV2?claveusuario=" + claveUsuario
					+ "&idtienda=" + idTienda;
			HttpGet request = new HttpGet(rutaURL);
			try {
				// Se realiza la ejecución del servicio de finalizar pedido
				HttpResponse responseFinPed = client.execute(request);
				try {
					if (responseFinPed.getEntity() != null) {
						respuesta = EntityUtils.toString(responseFinPed.getEntity(), StandardCharsets.UTF_8);
					}
				} finally {
					EntityUtils.consumeQuietly(responseFinPed.getEntity());
				}
				System.out.println(respuesta);
			} catch (Exception e) {
				System.out.println(e.toString());
			}
		}
		if (respuesta.equals(new String(""))) {
			JSONObject resultado = new JSONObject();
			resultado.put("resultado", "error");
			resultado.put("tipo_error", "error servicio tienda");
		}
		return (respuesta);
	}

	public String consultarConteoPedidosDomiciliario(int idTienda, String claveUsuario) {
		String respuesta = "";
		HttpClient client = utilidadesCC.ClientesHttp.apache();
		Tienda tienda = TiendaDAO.obtenerTienda(idTienda);
		if (tienda != null) {
			String rutaURL = tienda.getUrl() + "ConsultarConteoPedidosDomiciliario?claveusuario=" + claveUsuario
					+ "&idtienda=" + idTienda;
			HttpGet request = new HttpGet(rutaURL);
			try {
				HttpResponse responseFinPed = client.execute(request);
				try {
					if (responseFinPed.getEntity() != null) {
						respuesta = EntityUtils.toString(responseFinPed.getEntity(), StandardCharsets.UTF_8);
					}
				} finally {
					EntityUtils.consumeQuietly(responseFinPed.getEntity());
				}
			} catch (Exception e) {
				System.out.println("Error consultarConteoPedidosDomiciliario: " + e.toString());
			}
		}
		if (respuesta.equals("")) {
			JSONObject resultado = new JSONObject();
			resultado.put("resultado", "error");
			resultado.put("tipo_error", "error servicio tienda");
			return resultado.toJSONString();
		}
		return (respuesta);
	}

	public void insertarDomiciliarioPedido(DomiciliarioPedido domPedido) {
		DomiciliarioPedidoDAO.insertarDomiciliarioPedido(domPedido);
	}

	public static void notificarWhatsAppUltramsg(String nombre, int idPedido, int idCliente, String linkPago) {
		String telefonoCelular = "";
		String respuestaServicio = "";
		Cliente clienteNotif = ClienteDAO.obtenerClienteporID(idCliente);
		// Revisamos la lógica para obtener el telefono
		if (clienteNotif.getTelefonoCelular() != null) {
			if (!clienteNotif.getTelefonoCelular().equals(new String(""))) {
				if (clienteNotif.getTelefonoCelular().length() == 10) {
					if (clienteNotif.getTelefonoCelular().substring(0, 1).equals(new String("3"))) {
						telefonoCelular = clienteNotif.getTelefonoCelular();
					}
				}
			}
		}

		if (telefonoCelular.equals(new String(""))) {
			if (clienteNotif.getTelefono() != null) {
				if (!clienteNotif.getTelefono().equals(new String(""))) {
					if (clienteNotif.getTelefono().length() == 10) {
						if (clienteNotif.getTelefono().substring(0, 1).equals(new String("3"))) {
							telefonoCelular = clienteNotif.getTelefono();
						}
					}
				}
			}
		}

		// Validaremos que el telefono celular si se hubiese podido tomar
		if (!telefonoCelular.equals(new String(""))) {
			OkHttpClient client = utilidadesCC.ClientesHttp.ok();
			IntegracionCRM intWhat = IntegracionCRMDAO.obtenerInformacionIntegracion("ULTRAMSG");
			okhttp3.MediaType mediaType = okhttp3.MediaType.parse("application/x-www-form-urlencoded");
			String mensajeEvidencia = "token=" + intWhat.getAccessToken() + "&to=+57" + telefonoCelular
					+ "&body=Estimado " + nombre + ", este es tu link de pago " + linkPago
					+ " . Ingresa y realiza el proceso de pago. Una vez efectuado el pago,iniciaremos la elaboración de tu pedido. ¡Para que el link sea habilitado en este mensaje, deberás guardar este contacto, pero ten en cuenta que a este número no deberás escribir dado que no tendrás respuesta! &priority=1&referenceId=";
			RequestBody body = RequestBody.create(mediaType, "token=" + intWhat.getAccessToken() + "&to=+57"
					+ telefonoCelular + "&body=Estimado " + nombre + ", este es tu link de pago " + linkPago
					+ " . Ingresa y realiza el proceso de pago. Una vez efectuado el pago,iniciaremos la elaboración de tu pedido. ¡Para que el link sea habilitado en este mensaje, deberás guardar este contacto, pero ten en cuenta que a este número no deberás escribir dado que no tendrás respuesta! &priority=1&referenceId=");
			Request request = new Request.Builder()
					.url("https://api.ultramsg.com/" + intWhat.getClientID() + "/messages/chat").post(body)
					.addHeader("content-type", "application/x-www-form-urlencoded").build();
			try (okhttp3.Response response = client.newCall(request).execute()) {
				String resultado = response.toString();
				System.out.println(resultado);
			} catch (Exception e) {
				System.out.println("ERROR " + e.toString());
				// Recuperar la lista de distribución para este correo
				ArrayList correos = GeneralDAO.obtenerCorreosParametro("REPORTEVIRTUALSINPAGO");
				Date fecha = new Date();
				Correo correo = new Correo();
				CorreoElectronico infoCorreo = ControladorEnvioCorreo.recuperarCorreo("CUENTACORREOREPORTES",
						"CLAVECORREOREPORTE");
				correo.setAsunto("Ojo error en servicio de Whatsapp  " + fecha.toString());
				correo.setContrasena(infoCorreo.getClaveCorreo());
				correo.setUsuarioCorreo(infoCorreo.getCuentaCorreo());
				correo.setMensaje(
						"Se presenta error en servicio de API de WhatsApp. " + e.toString() + mensajeEvidencia);
				ControladorEnvioCorreo contro = new ControladorEnvioCorreo(correo, correos);
				contro.enviarCorreo();
			}

		}
	}

	/**
	 * MÉTODO EN DESUSO PRODUCTO DE QUE NO TENEMOS RELACIÓN CON BOTTA SOFTWARE
	 * 
	 * @param nombre
	 * @param idPedido
	 * @param idCliente
	 * @param linkPago
	 */
	public static void notificarWhatsApp(String nombre, int idPedido, int idCliente, String linkPago) {
		String telefonoCelular = "";
		String respuestaServicio = "";
		Cliente clienteNotif = ClienteDAO.obtenerClienteporID(idCliente);
		// Revisamos la lógica para obtener el telefono
		if (clienteNotif.getTelefonoCelular() != null) {
			if (!clienteNotif.getTelefonoCelular().equals(new String(""))) {
				if (clienteNotif.getTelefonoCelular().length() == 10) {
					if (clienteNotif.getTelefonoCelular().substring(0, 1).equals(new String("3"))) {
						telefonoCelular = clienteNotif.getTelefonoCelular();
					}
				}
			}
		}

		if (telefonoCelular.equals(new String(""))) {
			if (clienteNotif.getTelefono() != null) {
				if (!clienteNotif.getTelefono().equals(new String(""))) {
					if (clienteNotif.getTelefono().length() == 10) {
						if (clienteNotif.getTelefono().substring(0, 1).equals(new String("3"))) {
							telefonoCelular = clienteNotif.getTelefono();
						}
					}
				}
			}
		}

		// Validaremos que el telefono celular si se hubiese podido tomar
		if (!telefonoCelular.equals(new String(""))) {
			String jsonString = "{" + "\"templateId\": \"link_pago\"," + "\"customerNumber\": \"whatsapp:+57"
					+ telefonoCelular + "\"," + "\"inputs\": [\"" + nombre + " - " + idPedido + "\" , \"" + linkPago
					+ "\"]" + "}";
			// Realizamos la invocación mediante el uso de HTTPCLIENT
			HttpClient client = utilidadesCC.ClientesHttp.apache();
			String rutaURLNotif = "https://us-east1-bottapizzaamericana.cloudfunctions.net/fnBottaWhatsAppNotification";
			HttpPost request = new HttpPost(rutaURLNotif);
			try {
				// Fijamos el header con el token
				// NO HAY SEGURIDAD TODAVÍA

				request.setHeader("Accept", "application/json");
				request.setHeader("Content-type", "application/json");
				// Fijamos los parámetros
				// pass the json string request in the entity
				HttpEntity entity = new ByteArrayEntity(jsonString.getBytes("UTF-8"));
				request.setEntity(entity);
				// request.setEntity(new UrlEncodedFormEntity(postParameters, "UTF-8"));
				HttpResponse responseFinPed = client.execute(request);
				try {
					if (responseFinPed.getEntity() != null) {
						respuestaServicio = EntityUtils.toString(responseFinPed.getEntity(), StandardCharsets.UTF_8);
					}
				} finally {
					EntityUtils.consumeQuietly(responseFinPed.getEntity());
				}
				if (respuestaServicio.equals(new String("ok : Mensaje Enviado correctamente"))) {

				} else {
					// Recuperar la lista de distribución para este correo
					ArrayList correos = GeneralDAO.obtenerCorreosParametro("REPORTEVIRTUALSINPAGO");
					Date fecha = new Date();
					Correo correo = new Correo();
					CorreoElectronico infoCorreo = ControladorEnvioCorreo.recuperarCorreo("CUENTACORREOREPORTES",
							"CLAVECORREOREPORTE");
					correo.setAsunto("Ojo error en servicio de Whatsapp CON BOTTA OJO DESUSO " + fecha.toString());
					correo.setContrasena(infoCorreo.getClaveCorreo());
					correo.setUsuarioCorreo(infoCorreo.getCuentaCorreo());
					correo.setMensaje("Se presenta error en servicio de API de WhatsApp.");
					ControladorEnvioCorreo contro = new ControladorEnvioCorreo(correo, correos);
					contro.enviarCorreo();
				}
				// Traemos el valor del JSON con toda la info del pedido
				String datosJSON = respuestaServicio;
				System.out.println(datosJSON);
			} catch (Exception e2) {
				e2.printStackTrace();
				System.out.println(e2.toString());
			}
		}
	}

	public static void enviarWhatsAppUltramsg(String mensaje, String telefonoCelular) {

		// Validaremos que el telefono celular si se hubiese podido tomar
		if (!telefonoCelular.equals(new String(""))) {
			OkHttpClient client = utilidadesCC.ClientesHttp.ok();
			IntegracionCRM intWhat = IntegracionCRMDAO.obtenerInformacionIntegracion("ULTRAMSG");
			okhttp3.MediaType mediaType = okhttp3.MediaType.parse("application/x-www-form-urlencoded");
			String mensajeEvidencia = "token=" + intWhat.getAccessToken() + "&to=+57" + telefonoCelular + "&body="
					+ mensaje + "&priority=1&referenceId=";
			RequestBody body = RequestBody.create(mediaType, "token=" + intWhat.getAccessToken() + "&to=+57"
					+ telefonoCelular + "&body=" + mensaje + "&priority=1&referenceId=");
			Request request = new Request.Builder()
					.url("https://api.ultramsg.com/" + intWhat.getClientID() + "/messages/chat").post(body)
					.addHeader("content-type", "application/x-www-form-urlencoded").build();
			try (okhttp3.Response response = client.newCall(request).execute()) {
			} catch (Exception e) {
				System.out.println("ERROR " + e.toString());
				// Recuperar la lista de distribución para este correo
				ArrayList correos = GeneralDAO.obtenerCorreosParametro("ERROR");
				Date fecha = new Date();
				Correo correo = new Correo();
				CorreoElectronico infoCorreo = ControladorEnvioCorreo.recuperarCorreo("CUENTACORREOREPORTES",
						"CLAVECORREOREPORTE");
				correo.setAsunto("Ojo error en servicio de Whatsapp  " + fecha.toString() + mensajeEvidencia);
				correo.setContrasena(infoCorreo.getClaveCorreo());
				correo.setUsuarioCorreo(infoCorreo.getCuentaCorreo());
				correo.setMensaje("Se presenta error en servicio de API de WhatsApp." + e.toString());
				ControladorEnvioCorreo contro = new ControladorEnvioCorreo(correo, correos);
				contro.enviarCorreo();
			}
		}
	}

	public String obtenerPromociones() {
		JSONArray listJSON = new JSONArray();
		ArrayList<Promocion> promociones = PromocionDAO.obtenerPromociones();
		for (Promocion pro : promociones) {
			JSONObject cadaPromoJSON = new JSONObject();
			cadaPromoJSON.put("idpromocion", pro.getIdPromocion());
			cadaPromoJSON.put("descripcion", pro.getDescripcion());
			listJSON.add(cadaPromoJSON);
		}

		return listJSON.toJSONString();
	}

	public String obtenerEstadisticasPromocion(String fecha) {
		JSONArray listJSON = new JSONArray();
		ArrayList<EstadisticaPromocion> estadisticas = EstadisticaPromocionDAO.obtenerEstadisticasPromocion(fecha);
		for (EstadisticaPromocion est : estadisticas) {
			JSONObject cadaEstJSON = new JSONObject();
			cadaEstJSON.put("fecha", est.getFecha());
			cadaEstJSON.put("idtienda", est.getIdTienda());
			cadaEstJSON.put("idpromocion", est.getIdPromocion());
			cadaEstJSON.put("contact", est.getContact());
			cadaEstJSON.put("tiendavirtual", est.getTiendaVirtual());
			cadaEstJSON.put("total", est.getTotal());
			listJSON.add(cadaEstJSON);
		}

		return listJSON.toJSONString();
	}

	public static void probarHere() {
		try {
			String result = "";
			String apikey = "GsNtuVVEgGawtZDJwrcB_YcNs0lQ0JcMa5UXYQZN3wU";
			String searchtext = "Cra. 76 #96-50 a 96-102,Colombia,Medellín,Antioquia";
			String connstr = "https://geocoder.ls.hereapi.com/6.2/geocode.json?apiKey=" + apikey + "&searchtext="
					+ URLEncoder.encode(searchtext, "UTF-8");
			// Realizamos la invocación mediante el uso de HTTPCLIENT
			HttpClient client = utilidadesCC.ClientesHttp.apache();
			HttpGet request = new HttpGet(connstr);

			HttpResponse responseFinPed = client.execute(request);
			String datosJSON = "";
			try {
				if (responseFinPed.getEntity() != null) {
					datosJSON = EntityUtils.toString(responseFinPed.getEntity(), StandardCharsets.UTF_8);
				}
			} finally {
				EntityUtils.consumeQuietly(responseFinPed.getEntity());
			}
			System.out.println(datosJSON);
		} catch (Exception e2) {
			e2.printStackTrace();
			System.out.println("ERROR " + e2.toString());
		}

	}

	public static void crearTareaTookan() {
		Client client = ClientBuilder.newClient();
		Entity payload = Entity.json(
				"{  \"api_key\": \"53606981f44403105f187a7e121077471ae2c0ff28d97d365f1808c6\",  \"order_id\": \"654321\",  \"job_description\": \"groceries delivery\",  \"job_pickup_phone\": \"+1201555555\",  \"job_pickup_name\": \"7 Eleven Store\",  \"job_pickup_email\": \"\",  \"job_pickup_address\": \"114, sansome street, San Francisco\",  \"job_pickup_latitude\": \"30.7188978\",  \"job_pickup_longitude\": \"76.810296\",  \"job_pickup_datetime\": \"2022-09-30 13:00:00\",  \"pickup_custom_field_template\": \"Template_1\",  \"pickup_meta_data\": [    {      \"label\": \"Price\",      \"data\": \"100\"    },    {      \"label\": \"Quantity\",      \"data\": \"100\"    }  ],  \"team_id\": \"\",  \"auto_assignment\": \"0\",  \"has_pickup\": \"1\",  \"has_delivery\": \"0\",  \"layout_type\": \"0\",  \"tracking_link\": 1,  \"timezone\": \"+300\",  \"fleet_id\": \"\",  \"p_ref_images\": [    \"http://tookanapp.com/wp-content/uploads/2015/11/logo_dark.png\"  ],  \"notify\": 1,  \"tags\": \"\",  \"geofence\": 0}");
		Response response = client.target("https://api.tookanapp.com/v2/create_task")
				.request(MediaType.APPLICATION_JSON_TYPE).post(payload);

		System.out.println("status: " + response.getStatus());
		System.out.println("headers: " + response.getHeaders());
		System.out.println("body:" + response.readEntity(String.class));
	}

//	public static void main(String args[])
//	{
//		//crearTareaTookan();
//	}

	public String insertarPedidoPrecioEmpleado(PedidoPrecioEmpleado pedPrecio) {
		JSONObject respuestaJSON = new JSONObject();
		PromocionesCtrl promoCtrl = new PromocionesCtrl();
		String codigo = promoCtrl.generarCodigoPrecioEmpleado();
		pedPrecio.setCodigo(codigo);
		// Incluimos la validación del código para asignar
		PedidoPrecioEmpleadoDAO.insertarPedidoPrecioEmpleado(pedPrecio);
		respuestaJSON.put("codigo", codigo);
		return (codigo);
	}

	public String generarCodigoValeEmpleadoRemoto(int idEmpleado, String fecha) {
		JSONObject respuestaJSON = new JSONObject();
		PromocionesCtrl promoCtrl = new PromocionesCtrl();
		String codigo = promoCtrl.generarCodigoEmpleadoRemotovale();
		// Incluimos la validación del código para asignar
		EmpleadoRemotoValeDAO.insertarEmpleadoRemotoVale(idEmpleado, fecha, codigo);
		respuestaJSON.put("codigo", codigo);
		return (codigo);
	}

	public boolean validarFrecuenciaPedidoPrecioEmpleado(int idEmpleado) {
		boolean respuesta = false;
		String fechaActual = "";
		// Variables donde manejaremos la fecha anerior con el fin realizar los cálculos
		// de ventas
		Date datFechaAnterior;
		String fechaAnterior = "";
		Calendar calendarioActual = Calendar.getInstance();
		SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd");
		try {
			fechaActual = dateFormat.format(calendarioActual.getTime());
		} catch (Exception exc) {
			System.out.println(exc.toString());
		}
		int diaActual = calendarioActual.get(Calendar.DAY_OF_WEEK);

		// Domingo
		if (diaActual == 1) {
			calendarioActual.add(Calendar.DAY_OF_YEAR, -6);
		} else if (diaActual == 2) {
			calendarioActual.add(Calendar.DAY_OF_YEAR, -0);
		} else if (diaActual == 3) {
			// Si es martes se resta uno solo
			calendarioActual.add(Calendar.DAY_OF_YEAR, -1);
		} else if (diaActual == 4) {
			// Si es miercoles se resta dos
			calendarioActual.add(Calendar.DAY_OF_YEAR, -2);
		} else if (diaActual == 5) {
			// Si es jueves se resta tres
			calendarioActual.add(Calendar.DAY_OF_YEAR, -3);
		} else if (diaActual == 6) {
			// Si es viernes se resta cuatro
			calendarioActual.add(Calendar.DAY_OF_YEAR, -4);
		} else if (diaActual == 7) {
			// Si es sabado se resta cinco
			calendarioActual.add(Calendar.DAY_OF_YEAR, -5);
		}
		// Llevamos a un string la fecha anterior para el cálculo de la venta
		datFechaAnterior = calendarioActual.getTime();
		fechaAnterior = dateFormat.format(datFechaAnterior);
		// Fija las fechas tenemos un método para validar cuantas pizzas tiene el
		// empleado para dicha semana
		int cantPedidos = PedidoPrecioEmpleadoDAO.validarFrecuenciaPedidoPrecioEmpleado(idEmpleado, fechaAnterior,
				fechaActual);
		if (cantPedidos > 0) {
			respuesta = true;
		}
		return (respuesta);
	}

	public void marcarAutorizadoPedidoPrecioEmpleado(String codigo) {
		PedidoPrecioEmpleadoDAO.marcarAutorizadoPedidoPrecioEmpleado(codigo);

	}

	public Ubicacion obtenerUbicacionPedido(String direccion, String ciudad) {
		Ubicacion ubicaResp = new Ubicacion(0, 0);
		JSONParser parser = new JSONParser();
		// Realizaremos el intengo de realizar el llamado para la dirección
		try {
			String resultado = "";
			String apikey = "GsNtuVVEgGawtZDJwrcB_YcNs0lQ0JcMa5UXYQZN3wU";
			if (ciudad.equals(new String(""))) {
				ciudad = "Medellín";
			}
			String dirBuscar = direccion + ",Colombia," + ciudad + ",Antioquia";
			String connstr = "https://geocoder.ls.hereapi.com/6.2/geocode.json?apiKey=" + apikey + "&searchtext="
					+ URLEncoder.encode(dirBuscar, "UTF-8");
			// Realizamos la invocación mediante el uso de HTTPCLIENT
			HttpClient client = utilidadesCC.ClientesHttp.apache();
			HttpGet request = new HttpGet(connstr);

			HttpResponse responseFinPed = client.execute(request);
			try {
				if (responseFinPed.getEntity() != null) {
					resultado = EntityUtils.toString(responseFinPed.getEntity(), StandardCharsets.UTF_8);
				}
			} finally {
				EntityUtils.consumeQuietly(responseFinPed.getEntity());
			}
			// Posteriormente realizamos la conversión del objeto JSON para tener la latitud
			// y la longitud
			Object objParserServicio = parser.parse(resultado);
			JSONObject jsonObjectGeojsonGeneral = (JSONObject) objParserServicio;
			String strResponse = jsonObjectGeojsonGeneral.get("Response").toString();
			objParserServicio = parser.parse(strResponse);
			jsonObjectGeojsonGeneral = (JSONObject) objParserServicio;
			String strView = (String) jsonObjectGeojsonGeneral.get("View").toString();
			objParserServicio = parser.parse(strView);
			JSONArray View = (JSONArray) objParserServicio;
			JSONObject coodernadas = new JSONObject();
			if (View.toString().length() > 0) {
				JSONObject objTempServicio = (JSONObject) View.get(0);
				String strResult = (String) objTempServicio.get("Result").toString();
				objParserServicio = parser.parse(strResult);
				JSONArray result = (JSONArray) objParserServicio;
				objTempServicio = (JSONObject) result.get(0);
				JSONObject location = (JSONObject) objTempServicio.get("Location");
				String strNavigationPosition = (String) location.get("NavigationPosition").toString();
				objParserServicio = parser.parse(strNavigationPosition);
				JSONArray navigationPosition = (JSONArray) objParserServicio;
				objTempServicio = (JSONObject) navigationPosition.get(0);
				ubicaResp.setLatitud((Double) objTempServicio.get("Latitude"));
				ubicaResp.setLongitud((Double) objTempServicio.get("Longitude"));
				// coodernadas =
				// View.getJSONObject(0).getJSONArray("Result").getJSONObject(0).getJSONObject("Location").getJSONArray("NavigationPosition").getJSONObject(0);
			}

		} catch (Exception e2) {
			e2.printStackTrace();
			System.out.println("ERROR " + e2.toString());
		}
		return (ubicaResp);
	}

	/**
	 * Método que desde la capa controladora se encarga de procesar la solicitud de
	 * una factura electrónica
	 * 
	 * @param solFactura
	 * @return
	 */
	public String insertarSolicitudFactura(SolicitudFactura solFactura) {
		int idsolicitud = SolicitudFacturaDAO.insertarSolicitudFactura(solFactura);
		if (idsolicitud > 0) {
			// Incluimos un envío de correo electrónico
			// Recuperar la lista de distribución para este correo
			ArrayList correos = GeneralDAO.obtenerCorreosParametro("SOLFACTURAELECTRONICA");
			Date fecha = new Date();
			Correo correo = new Correo();
			CorreoElectronico infoCorreo = ControladorEnvioCorreo.recuperarCorreo("CUENTACORREOREPORTES",
					"CLAVECORREOREPORTE");
			correo.setAsunto(
					"SOLICITUD FACTURA ELECTRONICA DESDE CONTACT CENTER  " + fecha.toString() + " - " + idsolicitud);
			correo.setContrasena(infoCorreo.getClaveCorreo());
			correo.setUsuarioCorreo(infoCorreo.getCuentaCorreo());
			correo.setMensaje(
					"Se realizó ingreso de solicitud de factura electrónica desde el Contact Center, favor revisar el id de la solicitud es "
							+ idsolicitud);
			ControladorEnvioCorreo contro = new ControladorEnvioCorreo(correo, correos);
			contro.enviarCorreo();
		}

		JSONObject respuestaJSON = new JSONObject();
		respuestaJSON.put("idsolicitud", idsolicitud);
		if (idsolicitud > 0) {
			// Mandaremos mensaje de WhatsApp con la generación de la factura
			// #PENDIENTE REEMPLAZO HERRAMIENTA WHATSAPP
			// notificarWhatsAppUltramsgSolFactura(solFactura);
		}
		return (respuestaJSON.toJSONString());
	}

	public String consultarSolicitudesFacturaElectronica(String fechaInicial, String fechaFinal, String estado) {
		ArrayList<SolicitudFactura> solicitudes = SolicitudFacturaDAO
				.consultarSolicitudesFacturaElectronica(fechaInicial, fechaFinal, estado);
		JSONObject cadaRespuestaJSON = new JSONObject();
		JSONArray respuestaJSON = new JSONArray();
		System.out.println("longitud del arreglo  " + solicitudes.size());
		for (SolicitudFactura solTemp : solicitudes) {
			cadaRespuestaJSON = new JSONObject();
			cadaRespuestaJSON.put("idsolicitud", solTemp.getIdSolicitud());
			cadaRespuestaJSON.put("idpedidocontact", solTemp.getIdPedidoContact());
			cadaRespuestaJSON.put("idpedidotienda", solTemp.getIdPedidoTienda());
			cadaRespuestaJSON.put("valor", solTemp.getValor());
			cadaRespuestaJSON.put("nit", solTemp.getNit());
			cadaRespuestaJSON.put("correo", solTemp.getCorreo());
			cadaRespuestaJSON.put("empresa", solTemp.getEmpresa());
			cadaRespuestaJSON.put("telefono", solTemp.getTelefono());
			cadaRespuestaJSON.put("fechapedido", solTemp.getFechaPedido());
			cadaRespuestaJSON.put("fechasolicitud", solTemp.getFechaSolicitud());
			cadaRespuestaJSON.put("usuario", solTemp.getUsuario());
			cadaRespuestaJSON.put("estado", solTemp.getEstado());
			respuestaJSON.add(cadaRespuestaJSON);
		}

		return (respuestaJSON.toString());
	}

	public String ConsultarPedidosVentasCorporativas(String fechaIni, String fechaFin) {
		ArrayList<Pedido> pedidos = PedidoDAO.ConsultarPedidosVentasCorporativas(fechaIni, fechaFin);
		JSONObject cadaRespuestaJSON = new JSONObject();
		JSONArray respuestaJSON = new JSONArray();
		for (Pedido pedTemp : pedidos) {
			cadaRespuestaJSON = new JSONObject();
			cadaRespuestaJSON.put("idpedido", pedTemp.getIdpedido());
			cadaRespuestaJSON.put("idpedidotienda", pedTemp.getNumposheader());
			cadaRespuestaJSON.put("valor", pedTemp.getTotal_neto());
			cadaRespuestaJSON.put("cliente", pedTemp.getNombrecliente());
			cadaRespuestaJSON.put("fecha", pedTemp.getFechapedido());
			cadaRespuestaJSON.put("asesor", pedTemp.getUsuariopedido());
			cadaRespuestaJSON.put("nombrecompania", pedTemp.getNombreCompania());
			respuestaJSON.add(cadaRespuestaJSON);
		}

		return (respuestaJSON.toString());
	}

	public String ConsultarResumenVentasCorporativas(String fechaIni, String fechaFin) {
		ArrayList<ResumenVentaEmpresarial> resumenes = PedidoDAO.ConsultarResumenVentasCorporativas(fechaIni, fechaFin);
		JSONObject cadaRespuestaJSON = new JSONObject();
		JSONArray respuestaJSON = new JSONArray();
		for (ResumenVentaEmpresarial resTemp : resumenes) {
			cadaRespuestaJSON = new JSONObject();
			cadaRespuestaJSON.put("asesor", resTemp.getAsesor());
			cadaRespuestaJSON.put("totalventa", resTemp.getTotalVenta());
			cadaRespuestaJSON.put("comision", resTemp.getComision());
			respuestaJSON.add(cadaRespuestaJSON);
		}

		return (respuestaJSON.toString());
	}

	public void notificarWhatsAppUltramsgSolFactura(SolicitudFactura solFactura) {
		OkHttpClient client = utilidadesCC.ClientesHttp.ok();
		IntegracionCRM intWhat = IntegracionCRMDAO.obtenerInformacionIntegracion("ULTRAMSG");
		okhttp3.MediaType mediaType = okhttp3.MediaType.parse("application/x-www-form-urlencoded");
		String mensajeEvidencia = "token=" + intWhat.getAccessToken() + "&to=+57" + "3148807773"
				+ "&body=*SE HA RADICADO UNA NUEVA SOLICITUD DE FACTURA ELECTRÓNICA*, # Pedido Contact "
				+ solFactura.getIdPedidoContact() + ", # pedido tienda " + solFactura.getIdPedidoTienda()
				+ " , por un valor de  $" + solFactura.getValor() + ", para la empresa " + solFactura.getEmpresa()
				+ ", de una fecha de pedido " + solFactura.getFechaPedido()
				+ " ¡No te tardes en generarla.! &priority=1&referenceId=";
		RequestBody body = RequestBody.create(mediaType,
				"token=" + intWhat.getAccessToken() + "&to=+57" + "3148807773"
						+ "&body=*SE HA RADICADO UNA NUEVA SOLICITUD DE FACTURA ELECTRÓNICA*, # Pedido Contact "
						+ solFactura.getIdPedidoContact() + ", # pedido tienda " + solFactura.getIdPedidoTienda()
						+ " , por un valor de  $" + solFactura.getValor() + ", para la empresa "
						+ solFactura.getEmpresa() + ", de una fecha de pedido " + solFactura.getFechaPedido()
						+ " ¡No te tardes en generarla.! &priority=1&referenceId=");
		Request request = new Request.Builder()
				.url("https://api.ultramsg.com/" + intWhat.getClientID() + "/messages/chat").post(body)
				.addHeader("content-type", "application/x-www-form-urlencoded").build();
		try (okhttp3.Response response = client.newCall(request).execute()) {
		} catch (Exception e) {
			System.out.println("ERROR " + e.toString());
			// Recuperar la lista de distribución para este correo
			ArrayList correos = GeneralDAO.obtenerCorreosParametro("REPORTEVIRTUALSINPAGO");
			Date fecha = new Date();
			Correo correo = new Correo();
			CorreoElectronico infoCorreo = ControladorEnvioCorreo.recuperarCorreo("CUENTACORREOREPORTES",
					"CLAVECORREOREPORTE");
			correo.setAsunto("Ojo error en servicio de Whatsapp  " + fecha.toString() + mensajeEvidencia);
			correo.setContrasena(infoCorreo.getClaveCorreo());
			correo.setUsuarioCorreo(infoCorreo.getCuentaCorreo());
			correo.setMensaje("Se presenta error en servicio de API de WhatsApp." + e.toString());
			ControladorEnvioCorreo contro = new ControladorEnvioCorreo(correo, correos);
			contro.enviarCorreo();
		}
	}

	public String generarStringHTMLReporteOperacionVenta() {
		// Requerimos primero que todo obtener el rango de fechas con el fin de tener
		// dicho rango para las consultas
		// Definimos el formato como manejaremos las fechas
		SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd");
		SimpleDateFormat dateFormatHora = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
		DecimalFormat formatea = new DecimalFormat("###,###");
		// Traemos la fechaActual en Blanco
		String fechaActual = "";
		// Traemos la fecha actual en un date
		Date datFechaActual = new Date();
		// Comenzamos a traer la fecha actual como un String
		fechaActual = dateFormat.format(datFechaActual);
		// Con la fecha actual vamos a realizar la consulta de los pedidos

		// Necesitamos obtener la fecha hora actual menos una hora en el formato para
		// consultar en mysql
		Calendar calendario = Calendar.getInstance();
		calendario.setTime(datFechaActual);
		calendario.add(Calendar.HOUR, -1);
		Date datFechaMenosHora = calendario.getTime();
		String fechaActualMenosHora = dateFormatHora.format(datFechaMenosHora);

		// Realizamos la extracción de los tiempos pedidos
		String respuesta = "";
		boolean indicadorCorreo = false;
		// Recuperaremos las tiendas y empezaremos a ir consultando una a una las
		// tiendas para extraer la información
		ArrayList<Tienda> tiendas = TiendaDAO.obtenerTiendasFuncionales();
		String cantMinutos = "";
		String strPedidosProg = "";
		for (Tienda tien : tiendas) {
			strPedidosProg = "(";
			if (!tien.getHosbd().equals(new String(""))) {
				// Incluimos validación del internet
				String dirIp = tien.getHosbd();
				StringTokenizer tokenDirIp = new StringTokenizer(dirIp, ".");
				dirIp = tokenDirIp.nextToken() + "." + tokenDirIp.nextToken() + "." + tokenDirIp.nextToken() + "."
						+ "254";
				boolean resultado = isReachableByPing(dirIp);
				if (!resultado) {
					// Si no hay conectividad lo que hacemos es saltar a la siguiente interacción
					continue;
				}
				// Vamos a agregar los pedidos programados
				respuesta = respuesta + "<table border='2'><tr><td colspan='4'>" + tien.getNombreTienda()
						+ "</td></tr>";
				respuesta = respuesta + "<tr>" + "<td><strong>PEDIDO</strong></td>"
						+ "<td><strong>FACTURA TIENDA</strong></td>" + "<td><strong>VALOR PEDIDO</strong></td>"
						+ "<td><strong>HORA PROGRAMADO</strong></td>" + "</tr>";
				ArrayList pedidosProgramados = PedidoDAO.obtenerPedidosProgramadosTienda(tien.getIdTienda());
				for (int i = 0; i < pedidosProgramados.size(); i++) {
					String[] pedTemp = (String[]) pedidosProgramados.get(i);
					respuesta = respuesta + "<tr>" + "<td>" + pedTemp[0] + "</td>" + "<td>" + pedTemp[1] + "</td>"
							+ "<td>" + formatea.format(Double.parseDouble(pedTemp[2])) + "</td>" + "<td>" + pedTemp[3]
							+ "</td>" + "</tr>";
					if (i == 0) {
						strPedidosProg = strPedidosProg + pedTemp[0];
					} else {
						strPedidosProg = strPedidosProg + " , " + pedTemp[0];
					}

				}
				strPedidosProg = strPedidosProg + ")";
				System.out.println(strPedidosProg);
				respuesta = respuesta + "</table> <br/>";

				// Generamos una segunda tabla por tienda
				respuesta = respuesta + "<table border='2'><tr><td colspan='3'>" + tien.getNombreTienda()
						+ "</td></tr>";
				respuesta = respuesta + "<tr>" + "<td><strong>VENTA</strong></td>"
						+ "<td><strong>Cant Domiciliario Interno</strong></td>"
						+ "<td><strong>Cant Domiciliario Externos</strong></td>" + "</tr>";
				// En este punto verificamos vendido de la tienda hasta el momento
				capaControladorPOS.PedidoCtrl pedCtrl = new capaControladorPOS.PedidoCtrl(false);
				double totalVentaDia = pedCtrl.obtenerTotalesPedidosDia(fechaActual, tien.getHosbd());
				BiometriaCtrl bioCtrl = new BiometriaCtrl(false);
				int cantDomInt = bioCtrl.cantidadEmpleadoDomiciliario(fechaActual, tien.getIdTienda());
				EmpleadoCtrl empCtrl = new EmpleadoCtrl(false);
				int cantDomExt = empCtrl.consultarCantEmpleadoTempDia(fechaActual, tien.getHosbd());
				respuesta = respuesta + "<tr>" + "<td>" + formatea.format(totalVentaDia) + "</td>" + "<td>" + cantDomInt
						+ "</td>" + "<td>" + cantDomExt + "</td>" + "</tr>";
				respuesta = respuesta + "</table> <br/>";

			}
		}
		return (respuesta);
	}

	public String generarStringHTMLReporteOperacion() {
		// Requerimos primero que todo obtener el rango de fechas con el fin de tener
		// dicho rango para las consultas
		// Definimos el formato como manejaremos las fechas
		SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd");
		SimpleDateFormat dateFormatHora = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
		DecimalFormat formatea = new DecimalFormat("###,###");
		// Traemos la fechaActual en Blanco
		String fechaActual = "";
		// Traemos la fecha actual en un date
		Date datFechaActual = new Date();
		// Comenzamos a traer la fecha actual como un String
		fechaActual = dateFormat.format(datFechaActual);
		// Con la fecha actual vamos a realizar la consulta de los pedidos

		// Necesitamos obtener la fecha hora actual menos una hora en el formato para
		// consultar en mysql
		Calendar calendario = Calendar.getInstance();
		calendario.setTime(datFechaActual);
		calendario.add(Calendar.HOUR, -1);
		Date datFechaMenosHora = calendario.getTime();
		String fechaActualMenosHora = dateFormatHora.format(datFechaMenosHora);

		// Realizamos la extracción de los tiempos pedidos
		String respuesta = "";
		boolean indicadorCorreo = false;
		// Recuperaremos las tiendas y empezaremos a ir consultando una a una las
		// tiendas para extraer la información
		ArrayList<Tienda> tiendas = TiendaDAO.obtenerTiendasFuncionales();
		// Vamos a recuperar de manera centralizada los valores de las variables de
		// pedido en espera y pedido en ruta
		int pedidoEmpacado = ParametrosDAO.retornarValorNumerico("EMPACADODOMICILIO");
		int pedidoEnRuta = ParametrosDAO.retornarValorNumerico("ENRUTADOMICILIO");
		int tipoPedidoDomicilio = ParametrosDAO.retornarValorNumerico("TIPOPEDIDODOMICILIO");
		// Con los valores recuperados con anterioridad se realizará la consulta a cada
		// una de las tiendas
		int cantPedCoc = 0;
		int cantPedEmp = 0;
		int cantPedPen = 0;
		int cantPedHoraDom = 0;
		int cantPedHoraNoDom = 0;
		String cantMinutos = "";
		String strPedidosProg = "";
		for (Tienda tien : tiendas) {
			// Incluimos validación del internet
			String dirIp = tien.getHosbd();
			StringTokenizer tokenDirIp = new StringTokenizer(dirIp, ".");
			dirIp = tokenDirIp.nextToken() + "." + tokenDirIp.nextToken() + "." + tokenDirIp.nextToken() + "." + "254";
			boolean resultado = isReachableByPing(dirIp);
			if (!resultado) {
				// Si no hay conectividad lo que hacemos es saltar a la siguiente interacción
				continue;
			}
			strPedidosProg = "(";
			if (!tien.getHosbd().equals(new String(""))) {
				respuesta = respuesta + "<table border='2'><tr><td colspan='6'>" + tien.getNombreTienda()
						+ "</td></tr>";
				respuesta = respuesta + "<tr>" + "<td><strong>Pedidos en COCINA</strong></td>"
						+ "<td><strong>Ped Pend Salir Tienda</strong></td>"
						+ "<td><strong>Cant de Ped Últ Hora Domicilio</strong></td>"
						+ "<td><strong>Cant de Ped Últ Hora No Domicilio</strong></td>"
						+ "<td><strong>Tiempo último Ped Pend</strong></td>" + "<td><strong>Cant Domi</strong></td>"
						+ "</tr>";
				// Comenzamos a validar los parámetros de cada tienda
				// LA MEJOR ESTRATEGIA SERÍA TENER UN SOLO MÉTODO PARA MEJORAR EL PERFORMANCE
				// Cantidad de pedidos en Cocina
				cantPedCoc = capaDAOPOS.PedidoDAO.obtenerCantidadPedidoCocina(fechaActual, tien.getHosbd());
				// Cantidad de pedidos pendientes por salir de la tienda
				cantPedEmp = capaDAOPOS.PedidoDAO.obtenerCantidadPedidoPorEstado(fechaActual, pedidoEmpacado,
						tien.getHosbd());
				// Cantidad de pedidos pendientes de la tienda
				cantPedPen = cantPedEmp + capaDAOPOS.PedidoDAO.obtenerCantidadPedidoPorEstado(fechaActual, pedidoEnRuta,
						tien.getHosbd());
				// Cantidad de pedidos de la última hora Domicilio
				cantPedHoraDom = capaDAOPOS.PedidoDAO.obtenerCantidadPedidoDespuesHoraDomicilio(fechaActual,
						fechaActualMenosHora, tien.getHosbd(), tipoPedidoDomicilio);
				// Cantidad de pedidos de la última hora Domicilio
				cantPedHoraNoDom = capaDAOPOS.PedidoDAO.obtenerCantidadPedidoDespuesHoraNoDomicilio(fechaActual,
						fechaActualMenosHora, tien.getHosbd(), tipoPedidoDomicilio);
				// Tiempo del último pedimo por salir
				cantMinutos = capaDAOPOS.PedidoDAO.obtenerTiempoUltimoPedidoEstado(fechaActual, pedidoEmpacado,
						strPedidosProg, tien.getHosbd());
				// Obtenemos los domiciliarios de la tienda
				int domInternos = capaDAOPOS.EmpleadoEventoDAO.cantidadEmpleadoDomiciliario(fechaActual,
						tien.getIdTienda(), false);
				int domExternos = capaDAOPOS.EmpleadoTemporalDiaDAO.consultarCantEmpleadoTempDia(fechaActual,
						tien.getHosbd(), false);
				// Luego de obtenidos los datos pintamos el html
				respuesta = respuesta + "<tr>" + "<td>" + cantPedCoc + "</td>" + "<td>" + cantPedEmp + "</td>" + "<td>"
						+ cantPedHoraDom + "</td>" + "<td>" + cantPedHoraNoDom + "</td>" + "<td>" + cantMinutos
						+ "</td>" + "<td>" + (domInternos + domExternos) + "</td>" + "</tr>";
				respuesta = respuesta + "</table> <br/>";

				// Agregar el tema de pedidos programados
				respuesta = respuesta + "<table border='2'><tr><td colspan='4'>" + tien.getNombreTienda()
						+ "</td></tr>";
				respuesta = respuesta + "<tr>" + "<td><strong>PEDIDO</strong></td>"
						+ "<td><strong>FACTURA TIENDA</strong></td>" + "<td><strong>VALOR PEDIDO</strong></td>"
						+ "<td><strong>HORA PROGRAMADO</strong></td>" + "</tr>";
				ArrayList pedidosProgramados = PedidoDAO.obtenerPedidosProgramadosTienda(tien.getIdTienda());
				for (int i = 0; i < pedidosProgramados.size(); i++) {
					String[] pedTemp = (String[]) pedidosProgramados.get(i);
					respuesta = respuesta + "<tr>" + "<td>" + pedTemp[0] + "</td>" + "<td>" + pedTemp[1] + "</td>"
							+ "<td>" + formatea.format(Double.parseDouble(pedTemp[2])) + "</td>" + "<td>" + pedTemp[3]
							+ "</td>" + "</tr>";
				}
				respuesta = respuesta + "</table> <br/>";
			}
		}
		return (respuesta);
	}

	public void actualizarTokenIntegracionCRM(String crm) throws IOException {
		IntegracionCRM intCRM = IntegracionCRMDAO.obtenerInformacionIntegracion(crm);
		String strBody = "{\"client_id\": \"9a76a134-0966-4642-a16b-f953b40dfae9\",\n"
				+ "\"client_secret\": \"1Pp5phe3j9TbLInhGL39rrKDj0y3ZdbOzQPki86XD1IOOgC9HT2FAVc58086QqwU\",\n"
				+ "  \"grant_type\": \"refresh_token\",\n" + "  \"refresh_token\": \"" + intCRM.getFreshToken()
				+ "\",\n"
				+ "  \"redirect_uri\": \"https://tiendapizzaamericana.co/ProyectoPizzaAmericana/InsertarPedidoCRMBOT\"\n"
				+ "}";
		OkHttpClient client = utilidadesCC.ClientesHttp.ok();
		okhttp3.MediaType mediaType = okhttp3.MediaType.parse("application/json");
		RequestBody body = RequestBody.create(mediaType, strBody);
		Request request = new Request.Builder().url("https://pizzaamericana.kommo.com/oauth2/access_token").post(body)
				.build();
		try {
			okhttp3.Response response = client.newCall(request).execute();
			String respuestaJSON = response.body().string();
			System.out.println(response.toString());
			JSONParser parser = new JSONParser();
			Object objParser = parser.parse(respuestaJSON);
			JSONObject jsonGeneral = (JSONObject) objParser;
			String refreshToken = (String) jsonGeneral.get("refresh_token").toString();
			String accessToken = (String) jsonGeneral.get("access_token").toString();
			IntegracionCRMDAO.actualizarTokenIntegracionCRM(crm, accessToken, refreshToken);
		} catch (Exception e) {
			System.out.println(e.toString());
		}
	}

	/**
	 * Método que se ejecutará cada 8 días y actualizará el token de acceso a la API
	 * de Matias API
	 * 
	 * @param integracion
	 * @throws IOException
	 */
	public void actualizarAccesoMatiasAPI(String integracion) throws IOException {
		IntegracionCRM intMatias = IntegracionCRMDAO.obtenerInformacionIntegracion(integracion);
		String strBodyLogout = "";
		String resultado = "";
		boolean respuestaLogout = logoutAPIMatias(intMatias.getAccessToken());
		if (respuestaLogout) {
			IntegracionCRMDAO.actualizarTokenIntegracionCRM(integracion, "", intMatias.getFreshToken());
			String access_token = loginAPIMatias(intMatias.getFreshToken(), intMatias.getClientID());
			if (!access_token.equals(new String(""))) {
				IntegracionCRMDAO.actualizarTokenIntegracionCRM(integracion, access_token, intMatias.getFreshToken());
			}
		}
	}

	/**
	 * Método que se encarga de hacer el login en la api y de guardar el access
	 * Token vigente.
	 * 
	 * @param usuario
	 * @param contrasena
	 * @return
	 */
	public String loginAPIMatias(String usuario, String contrasena) {
		String accessToken = "";
		try {
			// Las credenciales NO van en el codigo: vienen de la fila MATIAS de
			// integracion_crm (fresh_token = correo, client_id = clave). Quien llama las lee
			// de ahi (IntegracionCRMDAO.obtenerInformacionIntegracion("MATIAS")).
			if (usuario == null || usuario.trim().isEmpty() || contrasena == null || contrasena.isEmpty()) {
				System.out.println("Error: login a Matias sin credenciales (revise la fila MATIAS de integracion_crm)");
				return "";
			}
			JSONObject cuerpo = new JSONObject();
			cuerpo.put("email", usuario.trim());
			cuerpo.put("password", contrasena);
			cuerpo.put("remember_me", 0);
			String strBody = cuerpo.toJSONString();
			OkHttpClient client = utilidadesCC.ClientesHttp.ok();
			okhttp3.MediaType mediaType = okhttp3.MediaType.parse("application/json");
			RequestBody body = RequestBody.create(mediaType, strBody);
			Request request = new Request.Builder().url("https://api-v2.matias-api.com/api/ubl2.1/auth/login")
					.post(body).addHeader("Accept", "application/json").addHeader("Content-type", "application/json")
					.build();
			try {
				okhttp3.Response response = client.newCall(request).execute();
				String respuestaJSON = response.body().string();
				JSONParser parser = new JSONParser();
				Object objParser = parser.parse(respuestaJSON);
				JSONObject jsonGeneral = (JSONObject) objParser;
				accessToken = (String) jsonGeneral.get("access_token").toString();
			} catch (Exception e) {
				System.out.println(e.toString());
			}
		} catch (Exception e) {
			System.out.println("Error: " + e.getMessage());
			accessToken = "";
		}
		return (accessToken);
	}

	/**
	 * Método que realiza el logout de la API con el token pasado como parámetro
	 * 
	 * @param token
	 * @return
	 */
	public boolean logoutAPIMatias(String token) {
		boolean respuesta = false;

		try {
			URL url = new URL("https://api-v2.matias-api.com/api/ubl2.1/auth/logout");
			HttpURLConnection connection = (HttpURLConnection) url.openConnection();

			connection.setRequestMethod("GET");

			connection.setRequestProperty("Accept", "application/json");
			connection.setRequestProperty("Content-Type", "application/json");
			connection.setRequestProperty("Authorization", "Bearer " + token);

			BufferedReader reader = new BufferedReader(new InputStreamReader(connection.getInputStream()));
			StringBuilder response = new StringBuilder();
			String line;
			while ((line = reader.readLine()) != null) {
				response.append(line);
			}
			reader.close();
			connection.disconnect();
			String respuestaJSON = response.toString();
			JSONParser parser = new JSONParser();
			Object objParser = parser.parse(respuestaJSON);
			JSONObject jsonGeneral = (JSONObject) objParser;
			respuesta = Boolean.parseBoolean((String) jsonGeneral.get("success").toString());
		} catch (Exception e) {
			System.out.println("Error: " + e.getMessage());
			respuesta = false;
		}
		return (respuesta);
	}

	public static Map<String, String> separarURL(String query) throws UnsupportedEncodingException {
		Map<String, String> valores = new LinkedHashMap<String, String>();
		String[] pairs = query.split("&");
		for (String pair : pairs) {
			int idx = pair.indexOf("=");
			valores.put(URLDecoder.decode(pair.substring(0, idx), "UTF-8"),
					URLDecoder.decode(pair.substring(idx + 1), "UTF-8"));
		}
		return valores;
	}

	public String insertarPedidoCRMBOT(String datos, String authHeader) throws IOException {

	    String respuesta = "";

	    try {

	        // Decode
	        String parametrosDecode = java.net.URLDecoder.decode(
	                datos,
	                StandardCharsets.UTF_8.name()
	        );

	        System.out.println("PARAMETROS DECODE: " + parametrosDecode);

	        Map parSep = separarURL(parametrosDecode);

	        System.out.println("MAP: " + parSep);

	        String lead = (String) parSep.get("leads[status][0][id]");

	        System.out.println("LEAD RAW: " + lead);

	        // Validación básica
	        if (lead == null || lead.trim().isEmpty()) {

	            System.out.println("❌ Lead inválido");

	            return respuesta;
	        }

	        lead = lead.trim();

	        System.out.println("LEAD LIMPIO: " + lead);

	        // Validar que el lead sea numérico
	        int leadNum;

	        try {

	            leadNum = Integer.parseInt(lead);

	        } catch (NumberFormatException e) {

	            System.out.println(
	                    "❌ Lead no numérico: " + lead
	            );

	            return respuesta;
	        }

	        // Parámetro configurable con fallback
	        int minutos = ParametrosDAO.retornarValorNumerico(
	                "VENTANA_MINUTOS_CRMBOT"
	        );

	        System.out.println(
	                "MINUTOS DESDE BD: " + minutos
	        );

	        if (minutos <= 0 || minutos > 1440) {

	            minutos = 30;

	            System.out.println(
	                    "⚠️ MINUTOS AJUSTADO A DEFAULT: " + minutos
	            );
	        }

	        /*
	         * =========================================================
	         * VALIDACIÓN E INSERCIÓN DEL PEDIDO
	         * =========================================================
	         *
	         * La validación de duplicados solamente aplica
	         * para el webhook de tipo "I".
	         *
	         * Los webhook "LI" pueden ejecutarse varias veces.
	         *
	         * El synchronized utiliza una clave diferente para
	         * cada lead, por lo que no bloquea todos los pedidos.
	         *
	         * Ejemplo:
	         *
	         * CRMBOT_I_30161293
	         * CRMBOT_I_30161294
	         *
	         * Son bloqueos independientes.
	         *
	         * El bloqueo solamente dura durante:
	         *
	         *     SELECT de duplicado
	         *             +
	         *     INSERT del log
	         *
	         * NO incluye llamadas al CRM ni procesamiento del pedido.
	         * =========================================================
	         */

	        int idLog;

	        synchronized (("CRMBOT_I_" + lead).intern()) {

	            // VALIDAR DUPLICADO
	            boolean existeDuplicado =
	                    LogPedidoVirtualKunoDAO.existePedidoRecienteCRMBOT(
	                            lead,
	                            "I",
	                            minutos
	                    );

	            System.out.println(
	                    "¿EXISTE DUPLICADO?: " + existeDuplicado
	            );

	            // Si ya existe un I reciente, no crear otro pedido
	            if (existeDuplicado) {

	                System.out.println(
	                        "🚫 Se detecta duplicado para lead: "
	                        + lead
	                );

	                return respuesta;
	            }

	            /*
	             * Insertar el log.
	             *
	             * IMPORTANTE:
	             * El lead_id se guarda desde este momento.
	             *
	             * Ya no se inserta primero con lead_id = 0.
	             */
	            idLog =
	                    LogPedidoVirtualKunoDAO.insertarLogCRMBOT(
	                            datos,
	                            authHeader,
	                            "I",
	                            leadNum
	                    );

	            System.out.println(
	                    "ID LOG GENERADO: " + idLog
	            );

	            // Si falló la inserción del log, no continuar
	            if (idLog == 0) {

	                System.out.println(
	                        "❌ No fue posible insertar el log CRMBOT"
	                );

	                return respuesta;
	            }
	        }

	        /*
	         * =========================================================
	         * AQUÍ YA TERMINÓ EL synchronized
	         * =========================================================
	         *
	         * El lead ya fue registrado como "I".
	         *
	         * Por lo tanto, otro webhook I del mismo lead que llegue
	         * después encontrará este registro y será considerado
	         * duplicado durante la ventana configurada.
	         *
	         * A partir de aquí NO tenemos ningún bloqueo.
	         */

	        // Obtener información del lead
	        System.out.println(
	                "🔎 Consultando info del lead..."
	        );

	        String infLead = obtenerInformacionLeadCRM(lead);

	        System.out.println(
	                "INF LEAD: " + infLead
	        );

	        // Actualizar log con la información obtenida
	        System.out.println(
	                "✏️ Actualizando log..."
	        );

	        LogPedidoVirtualKunoDAO.actualizarLogCRMBOT(
	                idLog,
	                infLead,
	                lead,
	                "I"
	        );

	        // Procesar pedido
	        System.out.println(
	                "⚙️ Procesando pedido..."
	        );

	        boolean ok = procesarPedidoBOTCRM(
	                infLead,
	                lead,
	                idLog
	        );

	        // Actualizar resultado del pedido
	        actualizarPedidoInsertadoLeadCRMBOT(
	                lead,
	                ok
	        );

	    } catch (Exception e) {

	        System.out.println(
	                "❌ Error en insertarPedidoCRMBOT: "
	                + e.toString()
	        );

	        e.printStackTrace();
	    }

	    return respuesta;
	}

	/**
	 * Método para atender desde el Servlet la consulta del estado de un pedido en
	 * el BOT CRM
	 * 
	 * @param datos
	 * @param authHeader
	 * @return
	 * @throws IOException
	 */
	public String consultarPedidoCRMBOT(String datos, String authHeader) throws IOException {
		String respuesta = "";
		// El primer paso a validar es la autorización para la utilización del servicio
		if (authHeader.equals(new String("PRUEBA"))) {
			// Si viene el valor de prueba omitimos la validación
		} else {

		}

		// Vamos a realizar la extracción del parámetro
		String parametrosDecode = java.net.URLDecoder.decode(datos, StandardCharsets.UTF_8.name());
		Map parSep = separarURL(parametrosDecode);
		String lead = (String) parSep.get("leads[status][0][id]");
		// Ya tenemos la información del LEAD, por lo tanto realizaremos la consulta de
		// la información
		
        int leadNum;

        try {

            leadNum = Integer.parseInt(lead);

        } catch (NumberFormatException e) {

        	leadNum = 0;
        }
        
		// Realizamos la inserción de log con el JSON recibido
		int idLog = LogPedidoVirtualKunoDAO.insertarLogCRMBOT(datos, authHeader, "C",leadNum);
		
		String infLead = obtenerInformacionLeadCRM(lead);
		// System.out.println("información " + infLead);
		LogPedidoVirtualKunoDAO.actualizarLogCRMBOT(idLog, infLead, lead, "C");
		consultarPedidoCRMBOT(infLead, lead, idLog);
		return (respuesta);
	}

	/**
	 * Método para atender desde el Servlet la consulta del cobertura en el BOT CRM
	 * 
	 * @param datos
	 * @param authHeader
	 * @return
	 * @throws IOException
	 */
	public String consultarCoberturaCRMBOT(String datos, String authHeader) throws IOException {
		String respuesta = "";
		// El primer paso a validar es la autorización para la utilización del servicio
		if (authHeader.equals(new String("PRUEBA"))) {
			// Si viene el valor de prueba omitimos la validación
		} else {

		}
		// ArcGISRuntimeEnvironment.setInstallDirectory("C:\\Program
		// Files\\POSPM\\arcgis-runtime-sdk-java-100.15.0");
		// Realizamos la inserción de log con el JSON recibido

		// Vamos a realizar la extracción del parámetro
		String parametrosDecode = java.net.URLDecoder.decode(datos, StandardCharsets.UTF_8.name());
		Map parSep = separarURL(parametrosDecode);
		String lead = (String) parSep.get("leads[status][0][id]");
		System.out.println("1. REVISIÓN LEAD " + lead);
		// Ya tenemos la información del LEAD, por lo tanto realizaremos la consulta de
		// la información
		
        int leadNum;

        try {

            leadNum = Integer.parseInt(lead);

        } catch (NumberFormatException e) {

        	leadNum = 0;
        }
        
		int idLog = LogPedidoVirtualKunoDAO.insertarLogCRMBOT(datos, authHeader, "T" ,leadNum);
		
		String infLead = obtenerInformacionLeadCRM(lead);
		System.out.println("2. OBTUVIMOS EL LEAD  " + infLead);
		// System.out.println("información " + infLead);
		LogPedidoVirtualKunoDAO.actualizarLogCRMBOT(idLog, infLead, lead, "T");
		consultarCoberturaCRMBOT(infLead, lead, idLog);
		return (respuesta);
	}

	/**
	 * Método que ejecuta el servicio para validar la cobertura de un pedido.
	 * 
	 * @param datosJSON
	 * @param lead
	 * @param idLog
	 */
	public void consultarCoberturaCRMBOT(String datosJSON, String lead, int idLog) {
		String resultadoProceso = "";
		String direccion = "";
		String Municipio = "";
		String Barrio = "";
		String tipo_cliente = "";
		String referencia = "";
		// Para realizar el último parseo
		JSONParser parserFinal = new JSONParser();
		Object objParserFinal;
		// Aqui estamos verificando la utilización del valor
		JSONObject valor = new JSONObject();
		JSONArray valorArreglo = new JSONArray();
		String strValor = "";
		try {
			JSONParser parser = new JSONParser();
			Object objParser = parser.parse(datosJSON);
			JSONObject jsonGeneral = (JSONObject) objParser;
			JSONArray customFieldsArray = new JSONArray();
			try {
				String customFieldsValues = (String) jsonGeneral.get("custom_fields_values").toString();
				Object objcustomFieldsValues = parser.parse(customFieldsValues);
				customFieldsArray = (JSONArray) objcustomFieldsValues;
			} catch (Exception e1) {
				resultadoProceso = resultadoProceso
						+ " Se tiene error dado que el LEAD no tiene los datos de pedido, posiblemente no es un LEAD de pedido de BOT o no están llenos los campos.";
				// Tratar problema de no tener campos adicionales
			}
			// Continuamos con la recolección de la información para el pedido
			for (int i = 0; i < customFieldsArray.size(); i++) {
				// Tomamos el elemento para procesar
				JSONObject objTemp = (JSONObject) customFieldsArray.get(i);
				String clave = objTemp.get("field_name").toString().toLowerCase();
				String values = objTemp.get("values").toString();
				Object objValues = parser.parse(values);
				JSONArray valuesArray = (JSONArray) objValues;
				objParserFinal = parserFinal.parse(valuesArray.get(0).toString());
				valor = (JSONObject) objParserFinal;
				strValor = valor.get("value").toString();
				strValor = strValor.replaceAll("'", " ");
				// Dependiendo del campos se tendrá la recuperación del mismo
				if (clave.equals(new String("dirección de envío")) || clave.contains("direcci")) {
					direccion = strValor;
				} else if (clave.equals(new String("barrio"))) {
					Barrio = strValor;
				} else if (clave.equals(new String("municipio"))) {
					Municipio = strValor;
				} else if (clave.equals(new String("tipo de cliente"))) {
					tipo_cliente = strValor;
				} else if (clave.equals(new String("referencia"))) {
					referencia = strValor;
				}
			}
		} catch (Exception e) {

		}
		//
		UbicacionCtrl ubicaCtrl = new UbicacionCtrl();
		
		CoberturaRequest coberturaRequest = new CoberturaRequest();
		coberturaRequest.setDireccion(direccion);
		coberturaRequest.setBarrio(Barrio);
		coberturaRequest.setMunicipio(Municipio);
		coberturaRequest.setLead(lead);
		coberturaRequest.setTipoCliente(tipo_cliente);
		
		Resultado resultado = ubicaCtrl.ubicarDireccionEnTienda(coberturaRequest);
		System.out.println("3. RESULTADO DEL PROCESO " + resultado);
		actualizarCoberturaLeadCRMBOT(lead, resultado, tipo_cliente);
		System.out.println("6. TERMINO DEL PROCESO ");
	}

	public String consultarClienteRecurrenteCRMBOT(String datos, String authHeader)

	{
		String respuesta = "Exitoso";
		try {
		
			String parametrosDecode = java.net.URLDecoder.decode(datos, StandardCharsets.UTF_8.name());
			Map parSep = separarURL(parametrosDecode);
			String lead = (String) parSep.get("leads[status][0][id]");
	        int leadNum;

	        try {

	            leadNum = Integer.parseInt(lead);

	        } catch (NumberFormatException e) {

	        	leadNum = 0;
	        }
	        
	    	int idLog = LogPedidoVirtualKunoDAO.insertarLogCRMBOT(datos, authHeader, "CR",leadNum);
	    	
			String infLead = obtenerInformacionLeadCRM(lead);
			// System.out.println("información " + infLead);
			LogPedidoVirtualKunoDAO.actualizarLogCRMBOT(idLog, infLead, lead, "CR");

			String telefono = "";
			String tipo_cliente = "";

			// Para realizar el último parseo
			JSONParser parserFinal = new JSONParser();
			Object objParserFinal;
			// Aqui estamos verificando la utilización del valor
			JSONObject valor = new JSONObject();
			JSONArray valorArreglo = new JSONArray();
			String strValor = "";
			try {
				JSONParser parser = new JSONParser();
				Object objParser = parser.parse(infLead);
				JSONObject jsonGeneral = (JSONObject) objParser;
				JSONArray customFieldsArray = new JSONArray();

				System.out.println("Custom fields: " + jsonGeneral);
				try {
					Object cf = jsonGeneral.get("custom_fields_values");

					if (cf == null) {
						System.out.println("No hay custom_fields_values");
					} else if (cf instanceof JSONArray) {
						customFieldsArray = (JSONArray) cf;
					} else if (cf instanceof String) {
						customFieldsArray = (JSONArray) parser.parse((String) cf);
					} else {
						System.out.println("Formato inesperado para custom_fields_values: " + cf);
					}

				} catch (Exception e1) {
					System.out.println("Error customFieldsArray: " + e1.getMessage());
					respuesta = "Error";
					// Tratar problema de no tener campos adicionales
				}
				// Continuamos con la recolección de la información para el pedido
				for (int i = 0; i < customFieldsArray.size(); i++) {
					// Tomamos el elemento para procesar
					JSONObject objTemp = (JSONObject) customFieldsArray.get(i);
					String clave = objTemp.get("field_name").toString().toLowerCase();
					String values = objTemp.get("values").toString();
					Object objValues = parser.parse(values);
					JSONArray valuesArray = (JSONArray) objValues;
					objParserFinal = parserFinal.parse(valuesArray.get(0).toString());
					valor = (JSONObject) objParserFinal;
					strValor = valor.get("value").toString();
					strValor = strValor.replaceAll("'", " ");
					// Dependiendo del campos se tendrá la recuperación del mismo
					if (clave.equals(new String("numero de teléfono"))) {
						telefono = strValor;
					} else if (clave.equals(new String("tipo de cliente"))) {
						tipo_cliente = strValor;
					}

				}
			} catch (Exception e) {
				respuesta = "Error";
				System.out.println("Error: " + e.getMessage());
			}
			ClienteCtrl clienteCtrl = new ClienteCtrl();

			actualizarClienteRecurrenteCRMBOT(lead, clienteCtrl.ValidarExistenciaClienteCRM(telefono), tipo_cliente);
			
			
		} catch (Exception e) {
			System.out.println("Error: " + e.getMessage());
			respuesta = "Error";
		}

		return respuesta;

	}

	public String consultarLinkPagoVirtualCRM(String datos, String authHeader) throws IOException {
		String respuesta = "";
		// El primer paso a validar es la autorización para la utilización del servicio
		if (authHeader.equals(new String("PRUEBA"))) {
			// Si viene el valor de prueba omitimos la validación
		} else {

		}
		// ArcGISRuntimeEnvironment.setInstallDirectory("C:\\Program
		// Files\\POSPM\\arcgis-runtime-sdk-java-100.15.0");
		// Realizamos la inserción de log con el JSON recibido

		// Vamos a realizar la extracción del parámetro
		String parametrosDecode = java.net.URLDecoder.decode(datos, StandardCharsets.UTF_8.name());
		Map parSep = separarURL(parametrosDecode);
		String lead = (String) parSep.get("leads[status][0][id]");
		System.out.println("1. REVISIÓN LEAD " + lead);
		// Ya tenemos la información del LEAD, por lo tanto realizaremos la consulta de
		// la información
        int leadNum;

        try {

            leadNum = Integer.parseInt(lead);

        } catch (NumberFormatException e) {

        	leadNum = 0;
        }
        
		int idLog = LogPedidoVirtualKunoDAO.insertarLogCRMBOT(datos, authHeader, "LP",leadNum);
		
		String infLead = obtenerInformacionLeadCRM(lead);
		System.out.println("2. OBTUVIMOS EL LEAD  " + infLead);
		// System.out.println("información " + infLead);
		LogPedidoVirtualKunoDAO.actualizarLogCRMBOT(idLog, infLead, lead, "LP");
		consultarLink(infLead, lead, idLog);
		return (respuesta);
	}

	public void consultarLink(String datosJSON, String lead, int idLog) throws IOException

	{
		String resultadoProceso = "";
		String numordenkunno = "";

		// Para realizar el último parseo
		JSONParser parserFinal = new JSONParser();
		Object objParserFinal;
		// Aqui estamos verificando la utilización del valor
		JSONObject valor = new JSONObject();
		JSONArray valorArreglo = new JSONArray();
		String strValor = "";
		try {
			JSONParser parser = new JSONParser();
			Object objParser = parser.parse(datosJSON);
			JSONObject jsonGeneral = (JSONObject) objParser;
			JSONArray customFieldsArray = new JSONArray();
			try {
				String customFieldsValues = (String) jsonGeneral.get("custom_fields_values").toString();
				Object objcustomFieldsValues = parser.parse(customFieldsValues);
				customFieldsArray = (JSONArray) objcustomFieldsValues;
			} catch (Exception e1) {
				resultadoProceso = resultadoProceso
						+ " Se tiene error dado que el LEAD no tiene los datos de pedido, posiblemente no es un LEAD de pedido de BOT o no están llenos los campos.";
				// Tratar problema de no tener campos adicionales
			}
			// Continuamos con la recolección de la información para el pedido
			for (int i = 0; i < customFieldsArray.size(); i++) {
				// Tomamos el elemento para procesar
				JSONObject objTemp = (JSONObject) customFieldsArray.get(i);
				String clave = objTemp.get("field_name").toString().toLowerCase();
				String values = objTemp.get("values").toString();
				Object objValues = parser.parse(values);
				JSONArray valuesArray = (JSONArray) objValues;
				objParserFinal = parserFinal.parse(valuesArray.get(0).toString());
				valor = (JSONObject) objParserFinal;
				strValor = valor.get("value").toString();
				strValor = strValor.replaceAll("'", " ");
				// Dependiendo del campos se tendrá la recuperación del mismo
				if (clave != null && clave.trim().equalsIgnoreCase("# factura web")) {
					numordenkunno = strValor != null ? strValor.trim() : "";
					break;
				}
			}

			// Validar si viene un número de orden web
			if (numordenkunno == null || numordenkunno.trim().isEmpty()) {
				System.out.println("consultarLinkPagoVirtualCRM: Lead " + lead + " no tiene '# factura web'. Se omite consulta.");
				return;
			}

			BigInteger idOrdenComercio = null;
			HttpClient client = utilidadesCC.ClientesHttp.apache();
			try {
				BigInteger valorOrden = new BigInteger(numordenkunno.trim());
				if (valorOrden.signum() > 0) {
					idOrdenComercio = valorOrden;
				}
			} catch (Exception e) {
				System.out.println("consultarLinkPagoVirtualCRM: numero de orden no numerico (" + numordenkunno + "): " + e);
			}

			if (idOrdenComercio == null) {
				System.out.println("consultarLinkPagoVirtualCRM: Lead " + lead + " con orden invalida (" + numordenkunno + "). Se omite consulta.");
				return;
			}

			Pedido infoPedido = PedidoDAO.ConsultaPedidoXOrden(idOrdenComercio);
			if (infoPedido.getIdcliente() > 0) {

				String wompiUrl = ParametrosDAO.retornarValorAlfanumerico("WOMPIURL");
				String id_link = infoPedido.getIdLink();
				String linkpago = "ERROR";

				if (id_link != null && !id_link.isEmpty()) {
					linkpago = wompiUrl + id_link;
				}

				actualizarLinkPagoLeadCRMBOT(lead, linkpago, "pedidoweb");
			}

		} catch (Exception e) {
			System.out.println("ERROR CONSULTAR LINK CRM: " + e);
		}
		//

	}

	public String insertarPedidoCRMBOTPoblado(String datos, String authHeader) throws IOException {
		String respuesta = "";
		// El primer paso a validar es la autorización para la utilización del servicio
		if (authHeader.equals(new String("PRUEBA"))) {
			// Si viene el valor de prueba omitimos la validación
		} else {

		}

		// Vamos a realizar la extracción del parámetro
		String parametrosDecode = java.net.URLDecoder.decode(datos, StandardCharsets.UTF_8.name());
		Map parSep = separarURL(parametrosDecode);
		String lead = (String) parSep.get("leads[status][0][id]");
		
        int leadNum;

        try {

            leadNum = Integer.parseInt(lead);

        } catch (NumberFormatException e) {

        	leadNum = 0;
        }
        
		// Realizamos la inserción de log con el JSON recibido
		int idLog = LogPedidoVirtualKunoDAO.insertarLogCRMBOT(datos, authHeader, "I",leadNum);
		// Ya tenemos la información del LEAD, por lo tanto realizaremos la consulta de
		// la información
		String infLead = obtenerInformacionLeadCRM(lead);
		// System.out.println("información " + infLead);
		LogPedidoVirtualKunoDAO.actualizarLogCRMBOT(idLog, infLead, lead, "I");
		procesarPedidoBOTCRMPoblado(infLead, lead, idLog);
		return (respuesta);
	}

	public String limpiarLeadCRMBOT(String datos, String authHeader) throws IOException {
		String respuesta = "";
		// El primer paso a validar es la autorización para la utilización del servicio
		if (authHeader.equals(new String("PRUEBA"))) {
			// Si viene el valor de prueba omitimos la validación
		} else {

		}

		// Vamos a realizar la extracción del parámetro
		String parametrosDecode = java.net.URLDecoder.decode(datos, StandardCharsets.UTF_8.name());
		Map parSep = separarURL(parametrosDecode);
		String lead = (String) parSep.get("leads[status][0][id]");
		
        int leadNum;

        try {

            leadNum = Integer.parseInt(lead);

        } catch (NumberFormatException e) {

        	leadNum = 0;
        }
        
		// Realizamos la inserción de log con el JSON recibido
		int idLog = LogPedidoVirtualKunoDAO.insertarLogCRMBOT(datos, authHeader, "LI",leadNum);
		
		// Ya tenemos la información del LEAD, por lo tanto realizaremos la consulta de
		// la información
		limpiarLeadCRM(lead);
		return (respuesta);
	}

	public String insertarPQRSCRMBOT(String datos, String authHeader) throws IOException {
		String respuesta = "";

		//El primer paso a validar es la autorización para la utilización del servicio
		if(authHeader.equals(new String("PRUEBA")))
		{
			//Si viene el valor de prueba omitimos la validación
		}else
		{
			
		}
		// Decode
        String parametrosDecode = java.net.URLDecoder.decode(datos, StandardCharsets.UTF_8.name());
        System.out.println("PARAMETROS DECODE: " + parametrosDecode);

        Map parSep = separarURL(parametrosDecode);
        System.out.println("MAP: " + parSep);

        String lead = (String) parSep.get("leads[status][0][id]");
        System.out.println("LEAD RAW: " + lead);

        // Validacion basica
        if (lead == null || lead.trim().isEmpty()) {
            System.out.println("❌ Lead inválido");
            return respuesta;
        }

        lead = lead.trim();
        System.out.println("LEAD LIMPIO: " + lead);
        
        int leadNum;

        try {

            leadNum = Integer.parseInt(lead);

        } catch (NumberFormatException e) {

        	leadNum = 0;
        }

        // Parametro configurable con fallback
        int minutos = ParametrosDAO.retornarValorNumerico("VENTANA_MINUTOS_CRMBOT");
        System.out.println("MINUTOS DESDE BD: " + minutos);

        if (minutos <= 0 || minutos > 1440) {
            minutos = 60;
            System.out.println("⚠️ MINUTOS AJUSTADO A DEFAULT: " + minutos);
        }

        // VALIDAR DUPLICADO
        boolean existeDuplicado = LogPedidoVirtualKunoDAO
                .existePedidoRecienteCRMBOT(lead, "P", minutos);
		
        System.out.println("¿EXISTE DUPLICADO?: " + existeDuplicado);

        if (existeDuplicado) {
            System.out.println("🚫 Se detecta duplicado, se detiene flujo");
            return respuesta;
        }

        System.out.println("✅ Pasa validación de duplicado");
        
		//Realizamos la inserción de log con el JSON recibido
		int idLog = LogPedidoVirtualKunoDAO.insertarLogCRMBOT(datos, authHeader,"P",leadNum);
		//Ya tenemos la información del LEAD, por lo tanto realizaremos la consulta de la información

		String infLead = obtenerInformacionLeadCRM(lead);
		LogPedidoVirtualKunoDAO.actualizarLogCRMBOT(idLog, infLead, lead, "P");
		procesarPQRSBOTCRM(infLead, lead, idLog);
		return (respuesta);
	}

	public String insertarFACCRMBOT(String datos, String authHeader) throws IOException {
		String respuesta = "";
		// El primer paso a validar es la autorización para la utilización del servicio
		if (authHeader.equals(new String("PRUEBA"))) {
			// Si viene el valor de prueba omitimos la validación
		} else {

		}

		// Vamos a realizar la extracción del parámetro
		String parametrosDecode = java.net.URLDecoder.decode(datos, StandardCharsets.UTF_8.name());
		Map parSep = separarURL(parametrosDecode);
		String lead = (String) parSep.get("leads[status][0][id]");
		
        int leadNum;

        try {

            leadNum = Integer.parseInt(lead);

        } catch (NumberFormatException e) {

        	leadNum = 0;
        }
        
		// Realizamos la inserción de log con el JSON recibido
		int idLog = LogPedidoVirtualKunoDAO.insertarLogCRMBOT(datos, authHeader, "SF",leadNum);
		
		// Ya tenemos la información del LEAD, por lo tanto realizaremos la consulta de
		// la información
		String infLead = obtenerInformacionLeadCRM(lead);
		LogPedidoVirtualKunoDAO.actualizarLogCRMBOT(idLog, infLead, lead, "SF");
		procesarFACBOTCRM(infLead, lead, idLog);
		return (respuesta);
	}

	/**
	 * Método creado para tomar los datos del JSON y crear el pedido en el sistema
	 * proveniente de RAPPI.
	 * 
	 * @param datos
	 * @param authHeader
	 * @return
	 * @throws IOException
	 */
	public String insertarPedidoRAPPI(String datos, String authHeader) throws IOException {
		String respuesta = "";
		// El primer paso a validar es la autorización para la utilización del servicio
		if (authHeader.equals(new String("PRUEBA"))) {
			// Si viene el valor de prueba omitimos la validación
		} else {

		}
		// Realizamos la inserción de log con el JSON recibido
		int idLog = LogPedidoVirtualKunoDAO.insertarLogRAPPI(datos, authHeader);
		// Realizamos el procesamiento del Pedido
		insertarPedidoRAPPI(datos, idLog);
		return (respuesta);
	}

	public void procesarEventoRappi(String json) {

		try {

			org.json.JSONObject obj = new org.json.JSONObject(json);

			if (!obj.has("event") || !obj.has("order_id")) {
				System.out.println("JSON inválido: falta event u order_id");
				return;
			}

			String event = obj.getString("event");
			String orderId = obj.getString("order_id");

			BigInteger idOrdenComercio = new BigInteger(orderId);

			System.out.println("Evento recibido: " + event + " | Orden: " + orderId);

			switch (event) {

			case "hand_to_domiciliary":

				Pedido pedEvento = PedidoDAO.ConsultaPedidoXOrden(idOrdenComercio);

				if (pedEvento != null  && pedEvento.getIdpedido() != 0) {

					String respuesta = "";
					HttpClient client = utilidadesCC.ClientesHttp.apache();

					Tienda tienda = TiendaDAO.obtenerTienda(pedEvento.getTienda().getIdTienda());

					if (tienda != null) {

						String rutaURL = tienda.getUrl() + "DarSalidaDomicilioPlataforma?idpedido="
								+ pedEvento.getNumposheader() + "&idusuario=180&usuario=Caja";

						HttpGet request = new HttpGet(rutaURL);

						try {
							HttpResponse response = client.execute(request);
							try {
								if (response.getEntity() != null) {
									respuesta = EntityUtils.toString(response.getEntity(), StandardCharsets.UTF_8);
								}
							} finally {
								EntityUtils.consumeQuietly(response.getEntity());
							}

							// 🔹 Marcar entregado al domiciliario
							PedidoDAO.marcarDomiciliarioPlataforma(idOrdenComercio);

						} catch (Exception e) {
							System.out.println(e.toString());
						}
					}

					if (respuesta.equals("")) {
						System.out.println("Error servicio tienda (hand_to_domiciliary)");
					}
				}

				break;

			case "close_order":

				Pedido pedEvento2 = PedidoDAO.ConsultaPedidoXOrden(idOrdenComercio);

				if (pedEvento2 != null && pedEvento2.getIdpedido() != 0) {

					String respuesta = "";
					HttpClient client = utilidadesCC.ClientesHttp.apache();

					Tienda tienda = TiendaDAO.obtenerTienda(pedEvento2.getTienda().getIdTienda());

					if (tienda != null) {

						String rutaURL = tienda.getUrl() + "DarEntregaDomicilio?idpedidotienda="
								+ pedEvento2.getNumposheader() + "&claveusuario=2&idtienda=" + tienda.getIdTienda()
								+ "&observacion=PedidoEntregadoPorRappi";

						HttpGet request = new HttpGet(rutaURL);

						try {
							HttpResponse response = client.execute(request);
							try {
								if (response.getEntity() != null) {
									respuesta = EntityUtils.toString(response.getEntity(), StandardCharsets.UTF_8);
								}
							} finally {
								EntityUtils.consumeQuietly(response.getEntity());
							}

							// 🔹 Marcar entregado en sistema
							PedidoDAO.marcarEntregadoPlataforma(idOrdenComercio);

						} catch (Exception e) {
							System.out.println(e.toString());
						}
					}

					if (respuesta.equals("")) {
						System.out.println("Error servicio tienda (close_order)");
					}
				}

				break;

			default:

				if (event.startsWith("cancel") || event.startsWith("canceled")) {

					boolean ordenCancelada = PedidoDAO.validarCancelacionPlataforma(idOrdenComercio);
					
					if (!ordenCancelada) {
						// Se debe marcar la orden como cancelada
						PedidoDAO.marcarCancelacionPlataforma(idOrdenComercio);

						Pedido pedEvento3 = PedidoDAO.ConsultaPedidoXOrden(idOrdenComercio);
						System.out.println("Pedido cancelado en Rappi: " + event + " | Orden: " + orderId);

						String mensaje = ParametrosDAO.retornarValorAlfanumerico("MSG_CANCELACION");
						String nombreOrigen = "RAPPI";
						mensaje = mensaje.replace("{nombreOrigen}", nombreOrigen);
						mensaje = mensaje.replace("{orderComercio}", orderId);
						mensaje = mensaje.replace("{orderInterno}", String.valueOf(pedEvento3.getIdpedido()));
						
						Notificaciones notificacion = new Notificaciones(mensaje);
						notificacion.setOrigen(nombreOrigen);
						notificacion.setIdpedido(pedEvento3.getIdpedido());
						int idNotificacion = PedidoDAO.insertarNotificacion(notificacion);

						if (idNotificacion > 0) {
						    notificacion.setId(idNotificacion);
						    notificacion.setFechaHora(new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new java.util.Date()));
						    NotificacionSocket.enviarATodos(notificacion);
						}
						//guardar notificacion en la BD de la tienda
						notificacion.setIdpedido(pedEvento3.getNumposheader());
						registrarNotificacionATiendaAsync(pedEvento3.getIdtienda(), notificacion);

					}

				} else {
					System.out.println("Evento: " + event + " - No se maneja");
				}

				break;
			}

		} catch (Exception e) {
			System.out.println("Error procesando JSON Rappi: " + e.getMessage());
		}
	}

	public String insertarPedidoDIDI(String datos, String authHeader) throws IOException {
		String respuesta = "";
		// El primer paso a validar es la autorización para la utilización del servicio
		if (authHeader.equals(new String("PRUEBA"))) {
			// Si viene el valor de prueba omitimos la validación
		} else {

		}
		// Realizamos la inserción de log con el JSON recibido
		int idLog = LogPedidoVirtualKunoDAO.insertarLogDIDI(datos, authHeader);
		// Realizamos el procesamiento del Pedido y asignamos la respuesta para DiDi
		respuesta = insertarPedidoDIDI(datos, idLog);
		return (respuesta);
	}

	public String obtenerInformacionLeadCRM(String lead) throws IOException {
		String datosLead = "";
		IntegracionCRM intCRM = IntegracionCRMDAO.obtenerInformacionIntegracion("KOMMO");
		HttpClient client = utilidadesCC.ClientesHttp.apache();
		String rutaURL = "https://pizzaamericana.kommo.com/api/v4/leads/" + lead;
		HttpGet request = new HttpGet(rutaURL);
		try {
			// Fijamos el header con el token
			request.setHeader("Authorization", "Bearer " + intCRM.getAccessToken());
			request.setHeader("Accept", "application/json");
			request.setHeader("Content-type", "application/json");
			HttpResponse responseFinPed = client.execute(request);
			int statusCode = responseFinPed.getStatusLine().getStatusCode();
			System.out.println("Código de estado: " + statusCode);
			try {
				if (responseFinPed.getEntity() != null) {
					datosLead = EntityUtils.toString(responseFinPed.getEntity(), StandardCharsets.UTF_8);
				}
			} finally {
				EntityUtils.consumeQuietly(responseFinPed.getEntity());
			}

			if (statusCode != 200) {
				Correo correo = new Correo();
				CorreoElectronico infoCorreo = ControladorEnvioCorreo.recuperarCorreo("CUENTACORREOERROR",
						"CLAVECORREOERROR");
				ArrayList correos = new ArrayList();
				correo.setAsunto("ERROR AL OBTENER INFORMACION DEL LEAD - WEBHOOK CRM:  #" + lead);
				String correoEle = "jubote1@gmail.com";
				correos.add(correoEle);
				correos.add("pizzaamericana.co@gmail.com");
				correo.setContrasena(infoCorreo.getClaveCorreo());
				correo.setUsuarioCorreo(infoCorreo.getCuentaCorreo());
				String mensaje_correo = "<strong>RESPUESTA DE LA SOLICITUD :</strong> " + datosLead + "<br>"
						+ "<strong>ESTADO :</strong> " + statusCode;
				if (statusCode == 401) {
					mensaje_correo = mensaje_correo
							+ " (Problemas de autenticación con el <strong>token de acceso</strong>)";
				}
				correo.setMensaje(mensaje_correo);
				ControladorEnvioCorreo contro = new ControladorEnvioCorreo(correo, correos);
				contro.enviarCorreo();

			}

		} catch (Exception e2) {
			e2.printStackTrace();
			System.out.println(e2.toString());
		}
		return (datosLead);
	}

	public String obtenerInfoCampoLeadCRM(String idcampo) throws IOException {
		String datosLead = "";
		IntegracionCRM intCRM = IntegracionCRMDAO.obtenerInformacionIntegracion("KOMMO");
		HttpClient client = utilidadesCC.ClientesHttp.apache();
		String rutaURL = "https://pizzaamericana.kommo.com/api/v4/leads/custom_fields/" + idcampo;
		HttpGet request = new HttpGet(rutaURL);
		try {
			// Fijamos el header con el token
			request.setHeader("Authorization", "Bearer " + intCRM.getAccessToken());
			request.setHeader("Accept", "application/json");
			request.setHeader("Content-type", "application/json");
			HttpResponse responseFinPed = client.execute(request);
			try {
				if (responseFinPed.getEntity() != null) {
					datosLead = EntityUtils.toString(responseFinPed.getEntity(), StandardCharsets.UTF_8);
				}
			} finally {
				EntityUtils.consumeQuietly(responseFinPed.getEntity());
			}

		} catch (Exception e2) {
			e2.printStackTrace();
			System.out.println(e2.toString());
		}
		return (datosLead);
	}

	public static String limpiarLeadCRM(String lead) throws IOException {
		String datosLead = "";

		IntegracionCRM intCRM = IntegracionCRMDAO.obtenerInformacionIntegracion("KOMMO");

		// Lista única de field_ids a limpiar
		Set<Integer> fieldIds = new LinkedHashSet<>(Arrays.asList(861855, 862081, 857712, 861771, 861775, 862087,
				858274, 858276, 862091, 862089, 873233, 857714, 862847, 862901, 862155, 862153, 861773, 862083, 864379,
				863191, 863427, 865067, 865069, 866919, 867885, 867887, 868227, 868045, 868051, 868231, 868233, 868055,
				868057, 868059, 868061, 868063, 868065, 870325, 870327, 865679, 870399, 872191, 872193, 872195, 872197,
				872199, 872201, 862673, 862675, 872069, 872639, 872641, 872705, 872707, 872709, 872711, 872713, 872717,
				873301, 873303, 875939, 875631, 876709));

		// Construimos la estructura JSON
		List<Map<String, Object>> customFields = new ArrayList<>();
		for (Integer id : fieldIds) {
			Map<String, Object> field = new HashMap<>();
			field.put("field_id", id);

			Map<String, Object> valueMap = new HashMap<>();
			// Algunos campos usan enum_id null, puedes ajustar según necesidad
			if (id.equals(862153) || id.equals(862155) || id.equals(873233) || id.equals(873301)) {
				valueMap.put("enum_id", null);
			} else {
				valueMap.put("value", "");
			}

			field.put("values", Collections.singletonList(valueMap));
			customFields.add(field);
		}

		Map<String, Object> leadData = new HashMap<>();
		leadData.put("id", Integer.parseInt(lead));
		leadData.put("custom_fields_values", customFields);

		String jsonBody = new ObjectMapper().writeValueAsString(Collections.singletonList(leadData));

		// Enviar petición
		OkHttpClient client = utilidadesCC.ClientesHttp.ok();
		RequestBody body = RequestBody.create(okhttp3.MediaType.parse("application/json"), jsonBody);
		System.out.println("body: " + body);
		Request request = new Request.Builder().url("https://pizzaamericana.kommo.com/api/v4/leads").patch(body)
				.addHeader("Authorization", "Bearer " + intCRM.getAccessToken()).build();

		try (okhttp3.Response response = client.newCall(request).execute()) {
			if (response.body() != null) {
				datosLead = response.body().string();
				System.out.println("respuesta: " + datosLead);
			} else {
				System.out.println("Respuesta vacía del servidor.");
			}
			System.out.println("Respuesta: " + response);
		} catch (Exception e) {
			e.printStackTrace();
		}

		return datosLead;
	}

	/**
	 * Método que recibe la información capturada en el CRM BOT y realiza una
	 * inserción del pedido, teniendo las características propias del CRM en donde
	 * solo hay un producto y un posible acompañante.
	 * 
	 * @param idPedido
	 * @param nombreDelCombo
	 * @param sabor1
	 * @param sabor2
	 * @param adicion
	 * @param bebida
	 * @param acompanamiento
	 * @param bebida2
	 * @param detalle
	 */
	public String insertarProductoBOTCRM(int idPedido, String nombreDelCombo, String sabor1, String sabor2,
			String adicion, String bebida, String acompanamiento, String bebida2, String detalle, int idTipoPedido,
			String condimentos, String balon) {
		ParametrosCtrl parCtrl = new ParametrosCtrl();
		// Información del domicilio
		int idProductoDomicilio = 0;
		double valorDomicilio = 0;
		int idEspecialidad = 0;
		int idEspecialidad2 = 0;
		int idSaborTipoLiquido = 0;
		int idSaborTipoLiquido2 = 0;
		int idProductoCondimentos = 0;
		int idProductoBalon = 0;
		double valorBalon = 0;
		// Realizamos la inserción del domicilio en caso de que el tipo pedido sea
		// domicilio
		if (idTipoPedido == 1) {
			idProductoDomicilio = parCtrl.homologarProductoTiendaVirtual("Valor del domicilio");
			// Se interviene para recuperar el valor del domicilio
			valorDomicilio = ProductoDAO.retornarProducto(idProductoDomicilio).getPreciogeneral();
			DetallePedido detPedidoDomi = new DetallePedido(idProductoDomicilio, idPedido, 1, 0, 0, valorDomicilio,
					valorDomicilio * 1, "", "" /* observacion */, 0, 0, "", "");
			PedidoDAO.InsertarDetallePedido(detPedidoDomi);
		}
		// Se realiza el tratamiento para agregar el deseo de los condimentos
		if (!condimentos.equals(new String(""))) {
			idProductoCondimentos = parCtrl.homologarProductoTiendaVirtual(condimentos);
			if (idProductoCondimentos > 0) {
				DetallePedido detPedidoCondi = new DetallePedido(idProductoCondimentos, idPedido, 1, 0, 0, 0, 0 * 1, "",
						"" /* observacion */, 0, 0, "", "");
				PedidoDAO.InsertarDetallePedido(detPedidoCondi);
			}
		}
		//Se realiza validacion del balon
		if (!balon.equals(new String(""))) {
			idProductoBalon = parCtrl.homologarProductoTiendaVirtual(balon);
			if (idProductoBalon > 0) {
				valorBalon = ProductoDAO.retornarProducto(idProductoBalon).getPreciogeneral();
				DetallePedido detPedidoBalon = new DetallePedido(idProductoBalon, idPedido, 1, 0, 0, valorBalon,
						valorBalon * 1, "", "" /* observacion */, 0, 0, "", "");
				PedidoDAO.InsertarDetallePedido(detPedidoBalon);
			}
		}
		// Tendremos un arreglo con las adiciones para este line_items
		ArrayList<AdicionTiendaVirtual> adiciones = new ArrayList();
		// Tendremos un arreglo con los condimentos
		ArrayList<AdicionTiendaVirtual> modificadoresCon = new ArrayList();
		// Creamos objeto de AdicionTiendaVirtual temporal
		AdicionTiendaVirtual adiTemp = new AdicionTiendaVirtual();
		ArrayList<ProductoIncluido> productosIncluidos = PedidoDAO.obtenerProductosIncluidos();
		// Procesamos nombre del combo
		int idProducto = 0;
		int idProductoCon = 0;
		String strCON = "";
		int idProductoAcompa = 0;
		int cantidad = 1;
		boolean esPromocion = false;
		int idProductoAdicion = 0;
		String strAdiciones = "";
		int idDetInser = 0;
		double valorUnitarioAdicion = 0;
		double valorUnitarioCon = 0;
		double valorUnitario = 0;
		double valorUnitario2 = 0;
		double valorAdicional = 0;
		double valorAdicional2 = 0;
		int idDetallePedido = 0;
		ExcepcionPrecio excepcionPrecioTemp = parCtrl.homologarExcepcionTiendaVirtual(nombreDelCombo);
		int idExcepcion = excepcionPrecioTemp.getIdExcepcion();
		double valorExcepcion = excepcionPrecioTemp.getPrecio();
		String log = "";
		// Hacemos la validación de si no se logró identificar dentro de los productos
		// de precio menú
		if (excepcionPrecioTemp.getIdExcepcion() != 0) {
			idProducto = excepcionPrecioTemp.getIdProducto();
			valorUnitario = valorExcepcion;
			esPromocion = true;
		} else {
			idProducto = parCtrl.homologarProductoTiendaVirtual(nombreDelCombo);
			valorUnitario = ProductoDAO.retornarProducto(idProducto).getPreciogeneral();
		}
		if (detalle.equals(new String(""))) {
			// Procesamos cuando es la pizza Burger
			// validaremos si nombre del combo tiene la palabra combo
			String sinMod = "";
			int idProductoSin = 0;
			if (nombreDelCombo.contains("burger")) {
				if (sabor1.equals("con todo") || sabor1.equals("")) {

				} else {
					// Separamos por el caracter,
					StringTokenizer strTokenTiempo = new StringTokenizer(sabor1, ",");
					while (strTokenTiempo.hasMoreTokens()) {
						try {
							sinMod = strTokenTiempo.nextToken().trim();
							idProductoSin = parCtrl.homologarProductoTiendaVirtual(sinMod + " burger");
							strCON = strCON + " " + "SIN " + sinMod;
							adiTemp = new AdicionTiendaVirtual();
							adiTemp.setCantidad(1);
							adiTemp.setIdProductoAdicion(idProductoSin);
							adiTemp.setIdDetallePedido(0);
							adiTemp.setPosicionPizza(1);
							modificadoresCon.add(adiTemp);
						} catch (Exception e) {
						}

					}
				}
			}
		} else if (detalle.equals(new String("una sola especialidad"))
				|| detalle.equals(new String("pizza una sola especialidad"))) {
			idEspecialidad = parCtrl.homologarEspecialidadTiendaVirtual("Pizza " + sabor1);
			idEspecialidad2 = idEspecialidad;
			if (!sabor1.equals(new String(""))) {
				if (idEspecialidad == 0) {
					log = log + " Problema al homologar " + "Pizza " + sabor1 + "-";
				}
			}
		} else if (detalle.equals(new String("mitad y mitad")) || detalle.equals(new String("pizza mitad y mitad"))) {
			idEspecialidad = parCtrl.homologarEspecialidadTiendaVirtual("Pizza " + sabor1);
			idEspecialidad2 = parCtrl.homologarEspecialidadTiendaVirtual("Pizza " + sabor2);
			if (!sabor1.equals(new String(""))) {
				if (idEspecialidad == 0) {
					log = log + " Problema al homologar " + "Pizza " + sabor1 + "-";
				}
			}
			if (!sabor2.equals(new String(""))) {
				if (idEspecialidad2 == 0) {
					log = log + " Problema al homologar " + "Pizza " + sabor1 + "-";
				}
			}
		}
		// Procesamos las adiciones
		if (ReglasPedidoBOT.esPedidoDeVerdad(adicion)) {
			idProductoAdicion = parCtrl.homologarProductoTiendaVirtual(adicion);
			strAdiciones = strAdiciones + " " + idProductoAdicion + "-" + adicion;
			if (idProductoAdicion > 0) {
				valorUnitarioAdicion = ProductoDAO.retornarProducto(idProductoAdicion).getPreciogeneral();
				DetallePedido detPedidoAdicion = new DetallePedido(idProductoAdicion, idPedido, 1, 0, 0,
						valorUnitarioAdicion, valorUnitarioAdicion, adicion, "" /* observacion */,
						0 /* idSaborTipoLiquido */, 0 /* idexcepcion */, "", "");
				idDetInser = PedidoDAO.InsertarDetallePedido(detPedidoAdicion);
				adiTemp = new AdicionTiendaVirtual();
				adiTemp.setCantidad(1);
				adiTemp.setIdProductoAdicion(idProductoAdicion);
				adiTemp.setIdDetallePedido(idDetInser);
				adiciones.add(adiTemp);
			} else {
				//Una adicion que no se homologa NO se inserta. Antes se insertaba
				//igual con idproducto 0, y al enviar el pedido a la tienda ese cero
				//caia en RetornarIdproductoExterno, que lo cruzaba contra las filas
				//de bebidas de homologacion_producto -todas con idproductoint 0- y
				//devolvia la primera: el sabor 1, que es Manzana 1.5 Lts. Asi nacio
				//la gaseosa fantasma en las comandas.
				log = log + " Problema al homologar " + adicion + "-";
			}
		}
		// Procesamos los modificadores CON solo se hará en promociones, dado que en
		// precio menú no tenemos arma tu pizza
		if (esPromocion && idEspecialidad == 0) {
			// Realizamos la labor con el Sabor1
			idProductoCon = parCtrl.homologarProductoTiendaVirtual(ReglasPedidoBOT.skuModificadorCon(sabor1, nombreDelCombo));
			if (idProductoCon != 0) {
				strCON = strCON + " " + "CON " + sabor1;
				valorUnitarioCon = ProductoDAO.retornarProducto(idProductoCon).getPreciogeneral();
				if (valorUnitarioCon > 0) {
					DetallePedido detPedidoCon = new DetallePedido(idProductoCon, idPedido, cantidad, 0, 0,
							valorUnitarioCon, valorUnitarioCon * cantidad, "CON " + sabor1, "" /* observacion */,
							0 /* idSaborTipoLiquido */, 0 /* idexcepcion */, "", "");
					idDetInser = PedidoDAO.InsertarDetallePedido(detPedidoCon);
				}
				adiTemp = new AdicionTiendaVirtual();
				adiTemp.setCantidad(1);
				adiTemp.setIdProductoAdicion(idProductoCon);
				adiTemp.setIdDetallePedido(idDetInser);
				adiTemp.setPosicionPizza(1);
				modificadoresCon.add(adiTemp);
			}
			// Realizamos la labor cn el Sabor 2
			idProductoCon = parCtrl.homologarProductoTiendaVirtual(ReglasPedidoBOT.skuModificadorCon(sabor2, nombreDelCombo));
			if (idProductoCon != 0) {
				strCON = strCON + " " + "CON " + sabor2;
				valorUnitarioCon = ProductoDAO.retornarProducto(idProductoCon).getPreciogeneral();
				if (valorUnitarioCon > 0) {
					DetallePedido detPedidoCon = new DetallePedido(idProductoCon, idPedido, cantidad, 0, 0,
							valorUnitarioCon, valorUnitarioCon * cantidad, "CON " + sabor2, "" /* observacion */,
							0 /* idSaborTipoLiquido */, 0 /* idexcepcion */, "", "");
					idDetInser = PedidoDAO.InsertarDetallePedido(detPedidoCon);
				}
				adiTemp = new AdicionTiendaVirtual();
				adiTemp.setCantidad(1);
				adiTemp.setIdProductoAdicion(idProductoCon);
				adiTemp.setIdDetallePedido(idDetInser);
				adiTemp.setPosicionPizza(1);
				modificadoresCon.add(adiTemp);
			}
		}
		// Recordar que los valores adicionales se dan si no estan dentro de promociones
		if (idExcepcion == 0) {
			if (idEspecialidad > 0 && idEspecialidad2 == 0) {
				valorAdicional = EspecialidadDAO.obtenerPrecioExcepcionEspecialidad(idEspecialidad, idProducto);
			} else if (idEspecialidad > 0 && idEspecialidad2 > 0) {
				valorAdicional = (EspecialidadDAO.obtenerPrecioExcepcionEspecialidad(idEspecialidad, idProducto)) / 2;
				valorAdicional2 = (EspecialidadDAO.obtenerPrecioExcepcionEspecialidad(idEspecialidad2, idProducto)) / 2;
			}
			valorUnitario = valorUnitario + valorAdicional + valorAdicional2;
		} else if (idExcepcion > 0) {
			if (idEspecialidad > 0 && idEspecialidad2 == 0) {
				valorAdicional = EspecialidadDAO.obtenerPrecioExcepcionEspecialidad(idEspecialidad, idProducto);
				valorUnitario = valorUnitario + valorAdicional;
			} else if (idEspecialidad > 0 && idEspecialidad2 > 0) {

				valorAdicional = (EspecialidadDAO.obtenerPrecioExcepcionEspecialidad(idEspecialidad, idProducto)) / 2;
				valorAdicional2 = (EspecialidadDAO.obtenerPrecioExcepcionEspecialidad(idEspecialidad2, idProducto)) / 2;
				valorUnitario = valorUnitario + valorAdicional + valorAdicional2;
			}
		}
		// Homologamos la bebida
		if (esPromocion) {
			idSaborTipoLiquido = parCtrl
					.homologarLiquidoTiendaVirtual("Selecciona tu bebida " + bebida + " Extragrande (12 porciones)");
		} else {
			idSaborTipoLiquido = parCtrl
					.homologarLiquidoTiendaVirtual("Selecciona tu bebida " + bebida + " " + nombreDelCombo);
		}
		DetallePedido detPedidoGaseosaAdi = new DetallePedido();
		detPedidoGaseosaAdi.setIdproducto(0);
		if (idSaborTipoLiquido > 0) {
			int idProductoGas = SaborTipoLiquidoDAO.retornarProductoSaborTipoLiquido(idSaborTipoLiquido);
			Producto prodGas = ProductoDAO.retornarProducto(idProductoGas);
			// Intevenimos si debemos o no de cobrar el liquido
			if (((esPromocion) && (excepcionPrecioTemp.getIncluyeliquido().equals(new String("S"))))
					|| (nombreDelCombo.contains("burger"))) {
				detPedidoGaseosaAdi = new DetallePedido(idProductoGas, idPedido, cantidad, 0, 0, 0, 0 * cantidad,
						"" /* strAdiciones */ , "" /* observacion */, 0/* idSaborTipoLiquido */, 0/* idExcepcion */,
						"" /* strCON */, "");
			} else {
				detPedidoGaseosaAdi = new DetallePedido(idProductoGas, idPedido, cantidad, 0, 0,
						(prodGas.getPrecioOferta()), (prodGas.getPrecioOferta()) * cantidad, "" /* strAdiciones */ ,
						"" /* observacion */, 0/* idSaborTipoLiquido */, 0/* idExcepcion */, "" /* strCON */, "");
			}
		}
		DetallePedido detPedido = new DetallePedido(idProducto, idPedido, cantidad, idEspecialidad, idEspecialidad2,
				valorUnitario, valorUnitario * cantidad, strAdiciones, "" /* observacion */, 0 /* idSaborTipoLiquido */,
				idExcepcion, strCON, "");
		idDetallePedido = PedidoDAO.InsertarDetallePedido(detPedido);
		if (detPedidoGaseosaAdi.getIdproducto() > 0) {
			PedidoDAO.InsertarDetallePedido(detPedidoGaseosaAdi);
		}
		// Revisaremos si hay productos incluidos para agregar
		for (int j = 0; j < productosIncluidos.size(); j++) {
			ProductoIncluido proIncTemp = productosIncluidos.get(j);
			if (proIncTemp.getIdproductopadre() == idProducto) {
				// Realizamos una modificación para que la cantidad a incluir se debe
				// multiplicar por la cantidad de productos adicionados
				DetallePedido detPedidoInc = new DetallePedido(proIncTemp.getIdproductohijo(), idPedido,
						proIncTemp.getCantidad() * cantidad, 0, 0, 0, 0, "", "Producto Incluido-" + idDetallePedido, 0,
						0 /* idexcepcion */, "", "");
				PedidoDAO.InsertarDetallePedido(detPedidoInc);
			}
		}
		// Revisaremos los modificadores con
		for (int j = 0; j < modificadoresCon.size(); j++) {
			AdicionTiendaVirtual modTempIns = modificadoresCon.get(j);
			ModificadorDetallePedido modDetPedido = new ModificadorDetallePedido(0, idDetallePedido,
					modTempIns.getIdProductoAdicion(), 0, modTempIns.getCantidad(), modTempIns.getIdDetallePedido());
			PedidoDAO.InsertarModificadorDetallePedido(modDetPedido);
		}
		// Revisaremos las adiciones
		for (int j = 0; j < adiciones.size(); j++) {
			if (idEspecialidad > 0 && idEspecialidad2 > 0) {
				AdicionTiendaVirtual adiTempIns = adiciones.get(j);
				DetallePedidoAdicion detPedidoAdiTemp = new DetallePedidoAdicion(idDetallePedido,
						adiTempIns.getIdDetallePedido(), idEspecialidad, 0, 0.5, 0);
				PedidoDAO.InsertarDetalleAdicion(detPedidoAdiTemp);
				detPedidoAdiTemp = new DetallePedidoAdicion(idDetallePedido, adiTempIns.getIdDetallePedido(), 0,
						idEspecialidad2, 0, 0.5);
				PedidoDAO.InsertarDetalleAdicion(detPedidoAdiTemp);
			} else {
				AdicionTiendaVirtual adiTempIns = adiciones.get(j);
				DetallePedidoAdicion detPedidoAdiTemp = new DetallePedidoAdicion(idDetallePedido,
						adiTempIns.getIdDetallePedido(), 0, 0, 1, 0);
				PedidoDAO.InsertarDetalleAdicion(detPedidoAdiTemp);
			}
		}
		// Verificamos el estado del acompañante si se pidió
		if (acompanamiento.equals(new String(""))) {

		} else {
			// No necesariamente si solo es promoción también se debe validar si es combo
			// para todos
			idProductoAcompa = parCtrl.homologarProductoTiendaVirtual(
					ReglasPedidoBOT.skuAcompanante(esPromocion, nombreDelCombo, acompanamiento));
			if (idProductoAcompa != 0) {
				double valorUnitarioAco = ProductoDAO.retornarProducto(idProductoAcompa).getPreciogeneral();
				idSaborTipoLiquido2 = parCtrl
						.homologarLiquidoTiendaVirtual("Selecciona tu bebida " + bebida2 + " Pizzeta (4 porciones)");
				// Realizamos el procesamiento en caso de que el liquido 2 sea diferente de cero
				detPedidoGaseosaAdi = new DetallePedido();
				detPedidoGaseosaAdi.setIdproducto(0);
				if (idSaborTipoLiquido2 > 0) {
					int idProductoGas = SaborTipoLiquidoDAO.retornarProductoSaborTipoLiquido(idSaborTipoLiquido2);
					Producto prodGas = ProductoDAO.retornarProducto(idProductoGas);
					detPedidoGaseosaAdi = new DetallePedido(idProductoGas, idPedido, 1, 0, 0,
							(prodGas.getPrecioOferta()), (prodGas.getPrecioOferta()) * 1, "" /* strAdiciones */ ,
							"" /* observacion */, 0/* idSaborTipoLiquido */, 0/* idExcepcion */, "" /* strCON */, "");
				}
				DetallePedido detPedidoAcom = new DetallePedido(idProductoAcompa, idPedido, 1, 0, 0, valorUnitarioAco,
						valorUnitarioAco, "", "" /* observacion */, 0 /* idSaborTipoLiquido2 */, 0, "", "");
				idDetallePedido = PedidoDAO.InsertarDetallePedido(detPedidoAcom);
				if (detPedidoGaseosaAdi.getIdproducto() > 0) {
					PedidoDAO.InsertarDetallePedido(detPedidoGaseosaAdi);
				}

				// Realizamos ciclo de productos incluidos
				for (int j = 0; j < productosIncluidos.size(); j++) {
					ProductoIncluido proIncTemp = productosIncluidos.get(j);
					if (proIncTemp.getIdproductopadre() == idProductoAcompa) {
						// Realizamos una modificación para que la cantidad a incluir se debe
						// multiplicar por la cantidad de productos adicionados
						DetallePedido detPedidoInc = new DetallePedido(proIncTemp.getIdproductohijo(), idPedido,
								proIncTemp.getCantidad(), 0, 0, 0, 0, "", "Producto Incluido-" + idDetallePedido, 0,
								0 /* idexcepcion */, "", "");
						PedidoDAO.InsertarDetallePedido(detPedidoInc);
					}
				}
			}
		}
		return (log);
	}

	/**
	 * Método que se encarga pizzas o productos adicionales dentro de un pedido del
	 * CRMBOT
	 */

	public String insertarProductoBOTCRMMultiple(int idPedido, String nombreDelCombo, String sabor1, String sabor2, String adicion, String bebida, String detalle, String acompanamiento2)
	{

		ParametrosCtrl parCtrl = new ParametrosCtrl();
		// Información del domicilio
		int idProductoDomicilio = 0;
		double valorDomicilio = 0;
		int idEspecialidad = 0;
		int idEspecialidad2 = 0;
		int idSaborTipoLiquido = 0;
		int idSaborTipoLiquido2 = 0;
		// Tendremos un arreglo con las adiciones para este line_items
		ArrayList<AdicionTiendaVirtual> adiciones = new ArrayList();
		// Tendremos un arreglo con los condimentos
		ArrayList<AdicionTiendaVirtual> modificadoresCon = new ArrayList();
		// Creamos objeto de AdicionTiendaVirtual temporal
		AdicionTiendaVirtual adiTemp = new AdicionTiendaVirtual();
		ArrayList<ProductoIncluido> productosIncluidos = PedidoDAO.obtenerProductosIncluidos();
		// Procesamos nombre del combo
		int idProducto = 0;
		int idProductoCon = 0;
		String strCON = "";
		int idProductoAcompa = 0;
		int cantidad = 1;
		boolean esPromocion = false;
		int idProductoAdicion = 0;
		String strAdiciones = "";
		int idDetInser = 0;
		double valorUnitarioAdicion = 0;
		double valorUnitarioCon = 0;
		double valorUnitario = 0;
		double valorUnitario2 = 0;
		double valorAdicional = 0;
		double valorAdicional2 = 0;
		int idDetallePedido = 0;
		ExcepcionPrecio excepcionPrecioTemp = parCtrl.homologarExcepcionTiendaVirtual(nombreDelCombo);
		int idExcepcion = excepcionPrecioTemp.getIdExcepcion();
		double valorExcepcion = excepcionPrecioTemp.getPrecio();
		String log = "";
		// Hacemos la validación de si no se logró identificar dentro de los productos
		// de precio menú
		if (excepcionPrecioTemp.getIdExcepcion() != 0) {
			idProducto = excepcionPrecioTemp.getIdProducto();
			valorUnitario = valorExcepcion;
			esPromocion = true;
		} else {
			idProducto = parCtrl.homologarProductoTiendaVirtual(nombreDelCombo);
			valorUnitario = ProductoDAO.retornarProducto(idProducto).getPreciogeneral();
		}
		if (detalle.equals(new String(""))) {
			// Procesamos cuando es la pizza Burger
			// validaremos si nombre del combo tiene la palabra combo
			String sinMod = "";
			int idProductoSin = 0;
			if (nombreDelCombo.contains("burger")) {
				if (sabor1.equals("con todo") || sabor1.equals("")) {

				} else {
					// Separamos por el caracter,
					StringTokenizer strTokenTiempo = new StringTokenizer(sabor1, ",");
					while (strTokenTiempo.hasMoreTokens()) {
						try {
							sinMod = strTokenTiempo.nextToken().trim();
							idProductoSin = parCtrl.homologarProductoTiendaVirtual(sinMod + " burger");
							strCON = strCON + " " + "SIN " + sinMod;
							adiTemp = new AdicionTiendaVirtual();
							adiTemp.setCantidad(1);
							adiTemp.setIdProductoAdicion(idProductoSin);
							adiTemp.setIdDetallePedido(0);
							adiTemp.setPosicionPizza(1);
							modificadoresCon.add(adiTemp);
						} catch (Exception e) {
						}

					}
				}
			}
		} else if (detalle.equals(new String("una sola especialidad"))
				|| detalle.equals(new String("pizza una sola especialidad"))) {
			idEspecialidad = parCtrl.homologarEspecialidadTiendaVirtual("Pizza " + sabor1);
			idEspecialidad2 = idEspecialidad;
			if (!sabor1.equals(new String(""))) {
				if (idEspecialidad == 0) {
					log = log + " Problema al homologar " + "Pizza " + sabor1 + "-";
				}
			}
		} else if (detalle.equals(new String("mitad y mitad")) || detalle.equals(new String("pizza mitad y mitad"))) {
			idEspecialidad = parCtrl.homologarEspecialidadTiendaVirtual("Pizza " + sabor1);
			idEspecialidad2 = parCtrl.homologarEspecialidadTiendaVirtual("Pizza " + sabor2);
			if (!sabor1.equals(new String(""))) {
				if (idEspecialidad == 0) {
					log = log + " Problema al homologar " + "Pizza " + sabor1 + "-";
				}
			}
			if (!sabor2.equals(new String(""))) {
				if (idEspecialidad2 == 0) {
					log = log + " Problema al homologar " + "Pizza " + sabor1 + "-";
				}
			}
		}
		// Procesamos las adiciones
		if (ReglasPedidoBOT.esPedidoDeVerdad(adicion)) {
			idProductoAdicion = parCtrl.homologarProductoTiendaVirtual(adicion);
			strAdiciones = strAdiciones + " " + idProductoAdicion + "-" + adicion;
			if (idProductoAdicion > 0) {
				valorUnitarioAdicion = ProductoDAO.retornarProducto(idProductoAdicion).getPreciogeneral();
				DetallePedido detPedidoAdicion = new DetallePedido(idProductoAdicion, idPedido, 1, 0, 0,
						valorUnitarioAdicion, valorUnitarioAdicion, adicion, "" /* observacion */,
						0 /* idSaborTipoLiquido */, 0 /* idexcepcion */, "", "");
				idDetInser = PedidoDAO.InsertarDetallePedido(detPedidoAdicion);
				adiTemp = new AdicionTiendaVirtual();
				adiTemp.setCantidad(1);
				adiTemp.setIdProductoAdicion(idProductoAdicion);
				adiTemp.setIdDetallePedido(idDetInser);
				adiciones.add(adiTemp);
			} else {
				//Una adicion que no se homologa NO se inserta. Antes se insertaba
				//igual con idproducto 0, y al enviar el pedido a la tienda ese cero
				//caia en RetornarIdproductoExterno, que lo cruzaba contra las filas
				//de bebidas de homologacion_producto -todas con idproductoint 0- y
				//devolvia la primera: el sabor 1, que es Manzana 1.5 Lts. Asi nacio
				//la gaseosa fantasma en las comandas.
				log = log + " Problema al homologar " + adicion + "-";
			}
		}
		// Procesamos los modificadores CON solo se hará en promociones, dado que en
		// precio menú no tenemos arma tu pizza
		if (esPromocion && idEspecialidad == 0) {
			// Realizamos la labor con el Sabor1
			idProductoCon = parCtrl.homologarProductoTiendaVirtual(ReglasPedidoBOT.skuModificadorCon(sabor1, nombreDelCombo));
			if (idProductoCon != 0) {
				strCON = strCON + " " + "CON " + sabor1;
				valorUnitarioCon = ProductoDAO.retornarProducto(idProductoCon).getPreciogeneral();
				if (valorUnitarioCon > 0) {
					DetallePedido detPedidoCon = new DetallePedido(idProductoCon, idPedido, cantidad, 0, 0,
							valorUnitarioCon, valorUnitarioCon * cantidad, "CON " + sabor1, "" /* observacion */,
							0 /* idSaborTipoLiquido */, 0 /* idexcepcion */, "", "");
					idDetInser = PedidoDAO.InsertarDetallePedido(detPedidoCon);
				}
				adiTemp = new AdicionTiendaVirtual();
				adiTemp.setCantidad(1);
				adiTemp.setIdProductoAdicion(idProductoCon);
				adiTemp.setIdDetallePedido(idDetInser);
				adiTemp.setPosicionPizza(1);
				modificadoresCon.add(adiTemp);
			}
			// Realizamos la labor cn el Sabor 2
			idProductoCon = parCtrl.homologarProductoTiendaVirtual(ReglasPedidoBOT.skuModificadorCon(sabor2, nombreDelCombo));
			if (idProductoCon != 0) {
				strCON = strCON + " " + "CON " + sabor2;
				valorUnitarioCon = ProductoDAO.retornarProducto(idProductoCon).getPreciogeneral();
				if (valorUnitarioCon > 0) {
					DetallePedido detPedidoCon = new DetallePedido(idProductoCon, idPedido, cantidad, 0, 0,
							valorUnitarioCon, valorUnitarioCon * cantidad, "CON " + sabor2, "" /* observacion */,
							0 /* idSaborTipoLiquido */, 0 /* idexcepcion */, "", "");
					idDetInser = PedidoDAO.InsertarDetallePedido(detPedidoCon);
				}
				adiTemp = new AdicionTiendaVirtual();
				adiTemp.setCantidad(1);
				adiTemp.setIdProductoAdicion(idProductoCon);
				adiTemp.setIdDetallePedido(idDetInser);
				adiTemp.setPosicionPizza(1);
				modificadoresCon.add(adiTemp);
			}
		}
		// Recordar que los valores adicionales se dan si no estan dentro de promociones
		if (idExcepcion == 0) {
			if (idEspecialidad > 0 && idEspecialidad2 == 0) {
				valorAdicional = EspecialidadDAO.obtenerPrecioExcepcionEspecialidad(idEspecialidad, idProducto);
			} else if (idEspecialidad > 0 && idEspecialidad2 > 0) {
				valorAdicional = (EspecialidadDAO.obtenerPrecioExcepcionEspecialidad(idEspecialidad, idProducto)) / 2;
				valorAdicional2 = (EspecialidadDAO.obtenerPrecioExcepcionEspecialidad(idEspecialidad2, idProducto)) / 2;
			}
			valorUnitario = valorUnitario + valorAdicional + valorAdicional2;
		} else if (idExcepcion > 0) {
			if (idEspecialidad > 0 && idEspecialidad2 == 0) {
				valorAdicional = EspecialidadDAO.obtenerPrecioExcepcionEspecialidad(idEspecialidad, idProducto);
				valorUnitario = valorUnitario + valorAdicional;
			} else if (idEspecialidad > 0 && idEspecialidad2 > 0) {

				valorAdicional = (EspecialidadDAO.obtenerPrecioExcepcionEspecialidad(idEspecialidad, idProducto)) / 2;
				valorAdicional2 = (EspecialidadDAO.obtenerPrecioExcepcionEspecialidad(idEspecialidad2, idProducto)) / 2;
				valorUnitario = valorUnitario + valorAdicional + valorAdicional2;
			}
		}
		// Homologamos la bebida
		if (esPromocion) {
			idSaborTipoLiquido = parCtrl
					.homologarLiquidoTiendaVirtual("Selecciona tu bebida " + bebida + " Extragrande (12 porciones)");
		} else {
			idSaborTipoLiquido = parCtrl
					.homologarLiquidoTiendaVirtual("Selecciona tu bebida " + bebida + " " + nombreDelCombo);
		}
		DetallePedido detPedidoGaseosaAdi = new DetallePedido();
		detPedidoGaseosaAdi.setIdproducto(0);
		if (idSaborTipoLiquido > 0) {
			int idProductoGas = SaborTipoLiquidoDAO.retornarProductoSaborTipoLiquido(idSaborTipoLiquido);
			Producto prodGas = ProductoDAO.retornarProducto(idProductoGas);
			// Intevenimos si debemos o no de cobrar el liquido
			if (((esPromocion) && (excepcionPrecioTemp.getIncluyeliquido().equals(new String("S"))))
					|| (nombreDelCombo.contains("burger"))) {
				detPedidoGaseosaAdi = new DetallePedido(idProductoGas, idPedido, cantidad, 0, 0, 0, 0 * cantidad,
						"" /* strAdiciones */ , "" /* observacion */, 0/* idSaborTipoLiquido */, 0/* idExcepcion */,
						"" /* strCON */, "");
			} else {
				detPedidoGaseosaAdi = new DetallePedido(idProductoGas, idPedido, cantidad, 0, 0,
						(prodGas.getPrecioOferta()), (prodGas.getPrecioOferta()) * cantidad, "" /* strAdiciones */ ,
						"" /* observacion */, 0/* idSaborTipoLiquido */, 0/* idExcepcion */, "" /* strCON */, "");
			}
		}
		DetallePedido detPedido = new DetallePedido(idProducto, idPedido, cantidad, idEspecialidad, idEspecialidad2,
				valorUnitario, valorUnitario * cantidad, strAdiciones, "" /* observacion */, 0 /* idSaborTipoLiquido */,
				idExcepcion, strCON, "");
		idDetallePedido = PedidoDAO.InsertarDetallePedido(detPedido);
		if (detPedidoGaseosaAdi.getIdproducto() > 0) {
			PedidoDAO.InsertarDetallePedido(detPedidoGaseosaAdi);
		}
		// Revisaremos si hay productos incluidos para agregar
		for (int j = 0; j < productosIncluidos.size(); j++) {
			ProductoIncluido proIncTemp = productosIncluidos.get(j);
			if (proIncTemp.getIdproductopadre() == idProducto) {
				// Realizamos una modificación para que la cantidad a incluir se debe
				// multiplicar por la cantidad de productos adicionados
				DetallePedido detPedidoInc = new DetallePedido(proIncTemp.getIdproductohijo(), idPedido,
						proIncTemp.getCantidad() * cantidad, 0, 0, 0, 0, "", "Producto Incluido-" + idDetallePedido, 0,
						0 /* idexcepcion */, "", "");
				PedidoDAO.InsertarDetallePedido(detPedidoInc);
			}
		}
		// Revisaremos los modificadores con
		for (int j = 0; j < modificadoresCon.size(); j++) {
			AdicionTiendaVirtual modTempIns = modificadoresCon.get(j);
			ModificadorDetallePedido modDetPedido = new ModificadorDetallePedido(0, idDetallePedido,
					modTempIns.getIdProductoAdicion(), 0, modTempIns.getCantidad(), modTempIns.getIdDetallePedido());
			PedidoDAO.InsertarModificadorDetallePedido(modDetPedido);
		}
		// Revisaremos las adiciones
		for (int j = 0; j < adiciones.size(); j++) {
			if (idEspecialidad > 0 && idEspecialidad2 > 0) {
				AdicionTiendaVirtual adiTempIns = adiciones.get(j);
				DetallePedidoAdicion detPedidoAdiTemp = new DetallePedidoAdicion(idDetallePedido,
						adiTempIns.getIdDetallePedido(), idEspecialidad, 0, 0.5, 0);
				PedidoDAO.InsertarDetalleAdicion(detPedidoAdiTemp);
				detPedidoAdiTemp = new DetallePedidoAdicion(idDetallePedido, adiTempIns.getIdDetallePedido(), 0,
						idEspecialidad2, 0, 0.5);
				PedidoDAO.InsertarDetalleAdicion(detPedidoAdiTemp);
			} else {
				AdicionTiendaVirtual adiTempIns = adiciones.get(j);
				DetallePedidoAdicion detPedidoAdiTemp = new DetallePedidoAdicion(idDetallePedido,
						adiTempIns.getIdDetallePedido(), 0, 0, 1, 0);
				PedidoDAO.InsertarDetalleAdicion(detPedidoAdiTemp);
			}
		}

		//Verificamos el estado del acompañante si se pidió
		if(acompanamiento2.equals(new String("")))
		{
			
		}else
		{
			//No necesariamente si solo es promoción también se debe validar si es combo para todos
			idProductoAcompa = parCtrl.homologarProductoTiendaVirtual(
					ReglasPedidoBOT.skuAcompanante(esPromocion, nombreDelCombo, acompanamiento2));
			if(idProductoAcompa != 0)
			{
				double valorUnitarioAco = ProductoDAO.retornarProducto(idProductoAcompa).getPreciogeneral();
				DetallePedido detPedidoAcom = new DetallePedido(idProductoAcompa,idPedido,1,0,0,valorUnitarioAco,valorUnitarioAco, "" , "" /*observacion*/, 0 /*idSaborTipoLiquido2*/, 0, "", "");
				idDetallePedido = PedidoDAO.InsertarDetallePedido(detPedidoAcom);
			}
		}
		return(log);

	}

	/**
	 * Método para realizar la inserción del pedido en el sistem proveniente del CRM
	 * 
	 * @param datosJSON
	 * @param lead
	 * @param idLog
	 */
	public boolean procesarPedidoBOTCRM(String datosJSON, String lead, int idLog) {
		boolean pedidoInsertado = false; 	
		String resultadoProceso = "";
		boolean clienteSinValidar = false; // <<< NUEVO
		String obserProceso = "";
		String asesor = "";
		String nombreCliente = "";
		String telefono = "";
		String correo = "";
		String nombreDelCombo = "";
		String detalles = "";
		String sabor1 = "";
		String sabor2 = "";
		String adicion = "";
		String bebida = "";
		String acompanamiento = "";
		String acompanamiento2 = "";
		String bebida2 = "";
		String formaPago = "";
		String direccion = "";
		String referencia = "";
		String barrio = "";
		String municipio = "";
		String tienda = "";
		int idTienda = 0;
		String horaPedido = "";
		String fechaProgramado = "";
		String balon = "";
		// Agregamos otros campos para el tema de factura electrónica
		int tipoClienteFAC = 2;
		String identificacion = "";
		String nombreClienteFactura = "";
		String correoElecFactura = "";
		// Hacemos inclusión de control para los condimentos
		String condimentos = "";
		// Incluimos campo para trabajar la devuelta
		double devuelta = 0;
		// Agregamos campos para segunda Pizza
		String nombreDelCombo_2 = "";
		String detalles_2 = "";
		String sabor1_2 = "";
		String sabor2_2 = "";
		String adicion_2 = "";
		String bebida_2 = "";
		double latitud = 0, longitud = 0;
		// Para realizar el último parseo
		JSONParser parserFinal = new JSONParser();
		Object objParserFinal;
		// Aqui estamos verificando la utilización del valor
		JSONObject valor = new JSONObject();
		JSONArray valorArreglo = new JSONArray();
		String strValor = "";
		try {
			JSONParser parser = new JSONParser();
			Object objParser = parser.parse(datosJSON);
			JSONObject jsonGeneral = (JSONObject) objParser;
			JSONArray customFieldsArray = new JSONArray();
			try {
				String customFieldsValues = (String) jsonGeneral.get("custom_fields_values").toString();
				Object objcustomFieldsValues = parser.parse(customFieldsValues);
				customFieldsArray = (JSONArray) objcustomFieldsValues;
			} catch (Exception e1) {
				resultadoProceso = resultadoProceso
						+ " Se tiene error dado que el LEAD no tiene los datos de pedido, posiblemente no es un LEAD de pedido de BOT o no están llenos los campos.";
				// Tratar problema de no tener campos adicionales
			}
			// Continuamos con la recolección de la información para el pedido
			for (int i = 0; i < customFieldsArray.size(); i++) {
				// Tomamos el elemento para procesar
				JSONObject objTemp = (JSONObject) customFieldsArray.get(i);
				String clave = objTemp.get("field_name").toString().toLowerCase();
				String values = objTemp.get("values").toString();
				Object objValues = parser.parse(values);
				JSONArray valuesArray = (JSONArray) objValues;
				if (clave.equals(new String("adicion"))) {
					objParserFinal = parserFinal.parse(valuesArray.get(0).toString());
					// Necesitamos probar una pedido con varias adiciones
					// valorArreglo = (JSONArray) objParserFinal;
					valor = (JSONObject) objParserFinal;
				} else {
					objParserFinal = parserFinal.parse(valuesArray.get(0).toString());
					valor = (JSONObject) objParserFinal;
				}
				strValor = valor.get("value").toString();
				strValor = strValor.replaceAll("'", " ");
				// Dependiendo del campos se tendrá la recuperación del mismo
				if (clave.equals(new String("asesor que atiende"))) {
					asesor = strValor;
					asesor = IntegracionCRMHomologaAsesorDAO.obtenerHomologacionAsesorCRM(asesor);
				} else if (clave.equals(new String("nombre cliente"))
						|| clave.equals(new String("Nombre del cliente"))) {
					nombreCliente = strValor;
				} else if (clave.equals(new String("numero de teléfono"))) {
					telefono = strValor;
				} else if (clave.equals(new String("correo electrónico"))
						|| clave.equals(new String("correo electrónico pqrs"))) {
					correo = strValor;
				} else if (clave.equals(new String("nombre del combo"))) {
					nombreDelCombo = strValor;
				} else if (clave.equals(new String("nombre del combo  #2"))) {
					nombreDelCombo_2 = strValor;
				} else if (clave.equals(new String("detalles"))) {
					detalles = strValor.toLowerCase();
				} else if (clave.equals(new String("detalles #2"))) {
					detalles_2 = strValor.toLowerCase();
				} else if (clave.equals(new String("sabor 1"))) {
					sabor1 = strValor;
				} else if (clave.equals(new String("sabor 1 #2"))) {
					sabor1_2 = strValor;
				} else if (clave.equals(new String("sabor 2"))) {
					sabor2 = strValor;
				} else if (clave.equals(new String("sabor 2 #2"))) {
					sabor2_2 = strValor;
				} else if (clave.equals(new String("adicion"))) {
					// En este punto si podrán ser varios
					adicion = strValor;

				} else if (clave.equals(new String("adicion #2"))) {
					// En este punto si podrán ser varios
					adicion_2 = strValor;

				} else if (clave.equals(new String("bebida"))) {
					bebida = strValor;
				} else if (clave.equals(new String("bebida #2"))) {
					bebida_2 = strValor;
				} else if (clave.equals(new String("acompañamiento"))) {
					acompanamiento = strValor;

				}else if(clave.equals(new String("acompañante #2")))
				{
					acompanamiento2 = strValor;
				}else if(clave.equals(new String("bebida 2")))
				{

					bebida2 = strValor;
				} else if (clave.equals(new String("forma de pago"))) {
					formaPago = strValor;
				} else if (clave.equals(new String("dirección de envío"))) {
					direccion = strValor;
				} else if (clave.equals(new String("referencia"))) {
					referencia = strValor;
				} else if (clave.equals(new String("barrio"))) {
					barrio = strValor;
				} else if (clave.equals(new String("municipio"))) {
					municipio = strValor;
				} else if (clave.equals(new String("tienda"))) {
					tienda = strValor;
					TiendaCtrl tiendaCtrl = new TiendaCtrl();
					idTienda = TiendaDAO.obteneridTienda(tienda);

				} else if (clave.equals(new String("hora pedido"))) {
					horaPedido = strValor;
				} else if (clave.equals(new String("fecha pedido"))) {
					fechaProgramado = strValor;
				} else if (clave.equals(new String("# tipo de cliente fac"))) {
					try {
						tipoClienteFAC = Integer.parseInt(strValor);
					} catch (Exception e) {
						tipoClienteFAC = 2;
					}

				} else if (clave.equals(new String("# nit o cc"))) {
					identificacion = strValor;
				} else if (clave.equals(new String("# nombre empresa o cliente"))) {
					nombreClienteFactura = strValor;
				} else if (clave.equals(new String("# correo electrónico fac"))) {
					correoElecFactura = strValor;
				} else if (clave.equals(new String("condimentos"))) {
					// Hacemos el tratamiento de los condimentos para traerlos y si no hay deseo de
					// ellos blanquear la variable
					condimentos = strValor;
					if (condimentos == null) {
						condimentos = "";
					} else if (condimentos.equals(new String("No desea"))) {
						condimentos = "";
					}
				} else if (clave.equals(new String("devuelta"))) {
					try {
						strValor = strValor.trim();
						strValor = strValor.replace(".", "");
						devuelta = Double.parseDouble(strValor);
					} catch (Exception e) {
						devuelta = 0;
					}

				} else if (clave.equals(new String("latitud"))) {
					try {
						latitud = Double.parseDouble(strValor);
					} catch (Exception e) {
						latitud = 0;
					}

				} else if (clave.equals(new String("longitud"))) {
					try {
						longitud = Double.parseDouble(strValor);
					} catch (Exception e) {
						longitud = 0;
					}

				} else if (clave.equals(new String("balon mundial"))) {
					try {
						balon = strValor;
					} catch (Exception e) {
						balon = "";
					}

				}

			}
			if (idTienda == 0) {
				idTienda = 1;
			}
			// Realizamos procesamiento de telefono
			telefono = telefono.replace(" ", "");
			telefono = telefono.replace("-", "");
			// Procedemos a crear el pedido en el sistema con base en como lo hemos creado
			// para la tienda virtual
			String telefonoCelular = "";
			// El telefono le quitaremos el indicativo del país
			if (telefono.substring(0, 3).equals(new String("+57"))) {
				telefono = telefono.substring(3);
			}
			// Para el caso del teléfono validaremos si es un fijo
			if (telefono.trim().length() == 7) {
				// En este caso al ser un número fijo, le agregaremos el 604 que es como es
				// almacenado en el sistema de
				// contact center.
				telefono = "604" + telefono;
			} else {
				telefonoCelular = telefono;
			}

			if (latitud == 0 && longitud == 0) {
				UbicacionCtrl ubicacion = new UbicacionCtrl();
				Ubicacion ubicaResp = ubicacion.ubicarDireccionEnTiendaBatch(direccion, municipio, barrio);
				latitud = ubicaResp.getLatitud();
				longitud = ubicaResp.getLongitud();
			}
			ParametrosCtrl parCtrl = new ParametrosCtrl();
			int idFormaPago = parCtrl.realizarHomologacionFormaPagoTiendaVirtual(formaPago);
			if (idFormaPago == 0) {
				idFormaPago = 1;
				obserProceso = obserProceso + " " + "No se logro homologar la forma de pago del bot, por favor revisar";
			}
			Cliente clienteVirtual = new Cliente(0, telefono, nombreCliente, direccion, barrio + " " + municipio,
					referencia, "", idTienda);
			clienteVirtual.setEmail(correo);
			clienteVirtual.setIdtienda(idTienda);
			clienteVirtual.setLatitud((float) latitud);
			clienteVirtual.setLontitud((float) longitud);
			clienteVirtual.setTelefonoCelular(telefonoCelular);
			clienteVirtual.setPoliticaDatos("S");
			// Ponemos un condicional para ver si guardamos los campos de factura
			// electrónica
			if (identificacion != null && nombreClienteFactura != null && correoElecFactura != null) {
				if ((identificacion.length() >= 0) && (nombreClienteFactura.length() > 0)
						&& (correoElecFactura.length() > 0)) {
					clienteVirtual.setIdTipoPersona(tipoClienteFAC);
					clienteVirtual.setClienteSinIden("N");
					clienteVirtual.setIdentificacion(identificacion);
					clienteVirtual.setNombreCompania(nombreClienteFactura);
					clienteVirtual.setEmailFacturacion(correoElecFactura);
				}
			}
			// Realizamos la validación del cliente con toda la lógica en la capa
			// Controladora de Cliente
			ClienteCtrl clienteCtrl = new ClienteCtrl();
			// Aprovecharemos que los objetos se pasan como valores por referencia por lo
			// tanto las modificaciones realizadas al objeto tendrán mucho que ver
			int idCliente = clienteCtrl.validarClienteTiendaVirtualKuno(clienteVirtual, "");
	        // <<< CAMBIO: en vez de idCliente = 1 fijo, buscar/crear cliente generico y marcar el pedido
			
			String resumenCliente = ""; // <<< NUEVO
			
			if (idCliente == 0) {
			    obserProceso = obserProceso + " "
			            + "No se logro crear o actualizar el cliente con sus datos originales.";

			    resumenCliente = construirResumenClienteParaRevision(nombreCliente, telefono, telefonoCelular, correo,
			            direccion, referencia, barrio, municipio, tienda, idTienda, identificacion,
			            nombreClienteFactura, correoElecFactura, tipoClienteFAC, formaPago, asesor);

			    idCliente = clienteCtrl.obtenerOCrearClienteGenerico(idTienda);
			    clienteSinValidar = true;

			    if (idCliente == 0) {
			        obserProceso = obserProceso + " CRITICO: tampoco fue posible obtener/crear el cliente generico.";
			        alertarPedidoConClienteSinValidar(lead, idLog, 0, resumenCliente, "fallo total de creacion de cliente - NO SE CREO PEDIDO");
			        return false;
			    }
		
			}
			
	        // >>> FIN CAMBIO
			// Vamos a proceser la fuente del pedido
			String fuentePedido = "CRM-BOT";
			// Validamos la fecha del pedido si es programado
			Date fechaPedido = new Date();
			DateFormat formatoFinal = new SimpleDateFormat("dd/MM/yyyy");
			String strFechaFinal = formatoFinal.format(fechaPedido);
			fechaPedido = formatoFinal.parse(strFechaFinal);
			// Validamos la fecha del pedido si es programado
			if (fechaProgramado.equals(new String("PROGRAMADO"))) {
				// En caso de la programación del pedido tener en cuenta la hora para no
				// permitir que se programe pedido fuera de horario
				Calendar calendario = Calendar.getInstance();
				int horaActual;
				horaActual = calendario.get(Calendar.HOUR_OF_DAY);
				// La hora escogida para la validación será después de las 8:00 pm
				if (horaActual >= 21) {
					Correo correoError = new Correo();
					CorreoElectronico infoCorreo = ControladorEnvioCorreo.recuperarCorreo("CUENTACORREOERROR",
							"CLAVECORREOERROR");
					ArrayList correos = new ArrayList();
					correoError.setAsunto(
							"Tu pedido no puede ser programado para HOY, ya nuestras tiendas están CERRADAS");
					String correoEle = "jubote1@gmail.com";
					correos.add(correoEle);
					correos.add("pqrs@pizzaamericana.com.co");
					correos.add("lidercontactcenter@pizzaamericana.com.co");
					correos.add(correo);
					correoError.setContrasena(infoCorreo.getClaveCorreo());
					correoError.setUsuarioCorreo(infoCorreo.getCuentaCorreo());
					correoError.setMensaje(" Querido Cliente " + nombreCliente
							+ " sabemos que tienes la intención de pedir nuestros productos, sin embargo nuestros puntos de venta ya están cerrados, te esperamos a partir de mañana!");
					ControladorEnvioCorreo contro = new ControladorEnvioCorreo(correoError, correos);
					contro.enviarCorreo();
					return false;
				}
			}
			int idTipoPedido = 1;
			int idPedido = PedidoDAO.InsertarEncabezadoPedidoTiendaVirtualKuno(idTienda, idCliente, strFechaFinal,
					asesor, Integer.parseInt(lead), idTipoPedido, "CRM", fuentePedido);

			// Asociar inmediatamente el idpedido con la auditoria en sombra del BOT si existe
			try {
				capaControladorCC.motor.MotorSombraBot.asociarPedido(Long.parseLong(lead), idPedido);
			} catch (Throwable ignorada) {
			}
			
			 if (idPedido > 0) {
			        pedidoInsertado = true; // aquí sí sabemos que se insertó
			        LogPedidoVirtualKunoDAO.actualizarLogCRMBOTIdPedido(idLog, idPedido);
			   }
			 
			 if (clienteSinValidar) {
				    alertarPedidoConClienteSinValidar(lead, idLog, idPedido, resumenCliente, obserProceso); // <<< NUEVO lugar
			  }
			 
			 
			 	String prefijoResumen = clienteSinValidar ? (resumenCliente + "\n--- LOG PRODUCTOS ---\n") : "";
		       // Realizamos la inserción del producto ordenado

			 	String log = insertarProductoBOTCRM(idPedido, nombreDelCombo, sabor1, sabor2, adicion, bebida, acompanamiento, bebida2, detalles, idTipoPedido, condimentos, balon);
			 	LogPedidoVirtualKunoDAO.actualizarLogCRMBOTInfLog(idLog, prefijoResumen + (log == null ? "" : log));

			 	if (!nombreDelCombo_2.equals(new String(""))) {
			 	    String log2 = insertarProductoBOTCRMMultiple(idPedido, nombreDelCombo_2, sabor1_2, sabor2_2, adicion_2, bebida_2, detalles_2, acompanamiento2);
			 	    if (log2 != null && log2.trim().length() > 0) {
			 	        LogPedidoVirtualKunoDAO.actualizarLogCRMBOTInfLog(idLog, prefijoResumen + (log == null ? "" : log) + " " + log2);
			 	    }
			 	}

			// Luego de insertar el pedido haremos las últimas validaciones
			// Posteriormente realizamos los pasos para la finalización del pedido
			int tiempoPedido = TiempoPedidoDAO.retornarTiempoPedidoTienda(idTienda, "BOT");
			// Consultaremos el tiempo que la tienda está dando en el momento
			long valorTotalContact = PedidoDAO.calcularTotalNetoPedido(idPedido);
			long valorTotalPedido = valorTotalContact;
			// Deberemos de desglosar si se toma el valor de devuelta
			// Si el pedido es efectivo y se ingreso un valor de devuelta
			if (idFormaPago == 1 && devuelta > 0) {
				// Si el valor de devuelta es mayor o igual al total del pedido
				if (devuelta >= valorTotalContact) {
					valorTotalContact = (long) devuelta;
				}
			}
			String horaProgramado = "AHORA";
			String pedidoProgramado = "N";
			if (!horaPedido.equals(new String(""))) {
				horaProgramado = horaPedido;
				pedidoProgramado = "S";
			}
			int idEstadoPedido = 2;
			// Realizamos un cambio temporal para evitar las diferencias pero igual seguirán
			// llegando los correos

	        FinalizarPedidoTiendaVirtual(idPedido, idFormaPago, idCliente, tiempoPedido, "S", 0,
	                "DESCUENTOS GENERALES DIARIOS", (valorTotalContact), pedidoProgramado, horaProgramado,
	                idEstadoPedido);

	        
			// Intervenimos cuando el idFormaPago es igual a 4 es porque es WOMPI y
			// realizaremos el envío del link del pedido para pago al cliente
			if (idFormaPago == 4) {
				// Se hace validación si esta activo el envio de mensajería con Tercero
				// CANAL_BOT: no se manda WhatsApp. El link se le muestra al cliente en la
				// conversacion con actualizarLinkPagoLeadCRMBOT, unas lineas mas abajo, y
				// mandarlo tambien por WhatsApp se lo entregaria dos veces.
				JSONObject js_link = verificarEnvioLinkPagosParametrico(idPedido, clienteVirtual, valorTotalContact,
						idTienda, CANAL_BOT);

				boolean existe_link = (boolean) js_link.get("success");
				String mensaje = "ERROR";

				if (existe_link) {
					mensaje = (String) js_link.get("urlPago");
				}
				if (mensaje.equals("ERROR")) {
					PedidoDAO.cancelarPedido(idPedido);
					 pedidoInsertado = false;
				}
				// Se actualiza lead con el link de pago
				actualizarLinkPagoLeadCRMBOT(lead, mensaje, "pedidobot");
			
			} else if ((idFormaPago == 1) || (idFormaPago == 2))

			{
				// Al final de la creación de todo el pedido vamos a verificar si hay envió
				// automático
				String automaticoCRM = ParametrosDAO.retornarValorAlfanumerico("AUTOMATICOCRM");
				if (automaticoCRM.equals(new String(""))) {
					automaticoCRM = "N";
				}
				if (automaticoCRM.equals(new String("S"))) {
					if (devuelta >= valorTotalPedido) {
						enviarPedidoTiendaBatchPlataforma(idPedido, idFormaPago, valorTotalPedido, devuelta, idCliente,
								0, tiempoPedido, 0, "DESCUENTOS-GENERALES-DIARIOS", horaProgramado, "S", idTienda);
					} else {
						enviarPedidoTiendaBatchPlataforma(idPedido, idFormaPago, valorTotalPedido, valorTotalPedido,
								idCliente, 0, tiempoPedido, 0, "DESCUENTOS-GENERALES-DIARIOS", horaProgramado, "S",
								idTienda);
					}
				}
			}
			// Confirmacion al cliente por correo: solo para pedidos del bot. Nunca tumba el pedido (hilo aparte, dentro de try).
			if (pedidoInsertado) {
				ConfirmacionBotCorreoCtrl.enviar(idPedido, nombreCliente, correo, direccion, idFormaPago == 4);
			}
			return pedidoInsertado;
		} catch (Exception e) {
			resultadoProceso = resultadoProceso
					+ " Se tiene error dado que el LEAD no tiene los datos de pedido, posiblemente no es un LEAD de pedido de BOT o no estan llenos los campos.";
			return false;
		}
	}
	
	private String construirResumenClienteParaRevision(String nombreCliente, String telefono, String telefonoCelular,
	        String correo, String direccion, String referencia, String barrio, String municipio, String tienda,
	        int idTienda, String identificacion, String nombreClienteFactura, String correoElecFactura,
	        int tipoClienteFAC, String formaPago, String asesor) {

	    StringBuilder resumen = new StringBuilder();
	    resumen.append("=== DATOS DEL CLIENTE RECIBIDOS DEL BOT (para registro manual) ===\n");
	    resumen.append("Nombre: ").append(vacio(nombreCliente)).append("\n");
	    resumen.append("Telefono: ").append(vacio(telefono)).append("\n");
	    resumen.append("Telefono celular: ").append(vacio(telefonoCelular)).append("\n");
	    resumen.append("Correo: ").append(vacio(correo)).append("\n");
	    resumen.append("Direccion: ").append(vacio(direccion)).append("\n");
	    resumen.append("Referencia: ").append(vacio(referencia)).append("\n");
	    resumen.append("Barrio: ").append(vacio(barrio)).append("\n");
	    resumen.append("Municipio: ").append(vacio(municipio)).append("\n");
	    resumen.append("Tienda: ").append(vacio(tienda)).append(" (idTienda=").append(idTienda).append(")\n");
	    resumen.append("Asesor que atiende: ").append(vacio(asesor)).append("\n");
	    resumen.append("Forma de pago (texto original del bot): ").append(vacio(formaPago)).append("\n");
	    resumen.append("--- Datos de facturacion electronica ---\n");
	    resumen.append("Identificacion (NIT/CC): ").append(vacio(identificacion)).append("\n");
	    resumen.append("Nombre empresa/cliente factura: ").append(vacio(nombreClienteFactura)).append("\n");
	    resumen.append("Correo facturacion: ").append(vacio(correoElecFactura)).append("\n");
	    resumen.append("Tipo de cliente FAC: ").append(tipoClienteFAC).append("\n");

	    return resumen.toString();
	}

	private String vacio(String valor) {
	    return (valor == null || valor.trim().isEmpty()) ? "(no informado)" : valor;
	}
	
	
	// <<< NUEVO metodo, agregalo en la misma clase (ya usa Correo/ControladorEnvioCorreo que aqui ya estan importados)
	private void alertarPedidoConClienteSinValidar(String lead, int idLog, int idPedido, String infoLead, String motivo) {
	    String refPedido = (idPedido > 0) ? ("Pedido #" + idPedido) : "SIN PEDIDO CREADO";
	    String asuntoAlerta = "URGENTE - " + refPedido + " con cliente sin validar - Lead " + lead;
	    String mensajeAlerta = "El lead " + lead + " (log id " + idLog + ") genero " + refPedido
	            + " pero no se pudo crear/actualizar el cliente real. Motivo: " + motivo
	            + ". Se uso el cliente generico de respaldo. Revisar y confirmar datos de entrega con el "
	            + "cliente antes de despachar. Info del lead: " + infoLead;

	    System.out.println("🚨🚨🚨 CLIENTE_SIN_VALIDAR - " + asuntoAlerta + " 🚨🚨🚨");
	    System.out.println(mensajeAlerta);

	    try {
	        Correo correoAlerta = new Correo();
	        CorreoElectronico infoCorreo = ControladorEnvioCorreo.recuperarCorreo("CUENTACORREOERROR", "CLAVECORREOERROR");
	        ArrayList correos = new ArrayList();
	        correos.add("pqrs@pizzaamericana.com.co");
	        correos.add("lidercontactcenter@pizzaamericana.com.co");
	        correos.add("a.desarrollosi@gmail.com");
	        correos.add("tecnologia@pizzaamericana.com.co");
	        correoAlerta.setAsunto(asuntoAlerta);
	        correoAlerta.setContrasena(infoCorreo.getClaveCorreo());
	        correoAlerta.setUsuarioCorreo(infoCorreo.getCuentaCorreo());
	        correoAlerta.setMensaje(mensajeAlerta);
	        ControladorEnvioCorreo contro = new ControladorEnvioCorreo(correoAlerta, correos);
	        contro.enviarCorreo();
	    } catch (Exception e) {
	        System.out.println("No se pudo enviar alerta de cliente sin validar, lead " + lead + ": " + e.toString());
	        e.printStackTrace();
	    }
	}

	/**
	 * Método inicial que es llamado por el servicio, obtiene la información del
	 * lead y trae la información del pedido
	 * 
	 * @param datosJSON
	 * @param lead
	 * @param idLog
	 */
	public void consultarPedidoCRMBOT(String datosJSON, String lead, int idLog) {
		String resultadoProceso = "";
		String telefono = "";
		// Para realizar el último parseo
		JSONParser parserFinal = new JSONParser();
		Object objParserFinal;
		// Aqui estamos verificando la utilización del valor
		JSONObject valor = new JSONObject();
		JSONArray valorArreglo = new JSONArray();
		String strValor = "";
		try {
			JSONParser parser = new JSONParser();
			Object objParser = parser.parse(datosJSON);
			JSONObject jsonGeneral = (JSONObject) objParser;
			JSONArray customFieldsArray = new JSONArray();
			try {
				String customFieldsValues = (String) jsonGeneral.get("custom_fields_values").toString();
				Object objcustomFieldsValues = parser.parse(customFieldsValues);
				customFieldsArray = (JSONArray) objcustomFieldsValues;
			} catch (Exception e1) {
				resultadoProceso = resultadoProceso
						+ " Se tiene error dado que el LEAD no tiene los datos de pedido, posiblemente no es un LEAD de pedido de BOT o no están llenos los campos.";
				// Tratar problema de no tener campos adicionales
			}
			// Continuamos con la recolección de la información para el pedido
			for (int i = 0; i < customFieldsArray.size(); i++) {
				// Tomamos el elemento para procesar
				JSONObject objTemp = (JSONObject) customFieldsArray.get(i);
				String clave = objTemp.get("field_name").toString().toLowerCase();
				String values = objTemp.get("values").toString();
				Object objValues = parser.parse(values);
				JSONArray valuesArray = (JSONArray) objValues;
				objParserFinal = parserFinal.parse(valuesArray.get(0).toString());
				valor = (JSONObject) objParserFinal;
				strValor = valor.get("value").toString();
				strValor = strValor.replaceAll("'", " ");
				// Dependiendo del campos se tendrá la recuperación del mismo
				if (clave.equals(new String("numero de teléfono")) || clave.contains("numero de tel")) {
					telefono = strValor;
				}
			}
		} catch (Exception e) {

		}
		//
		JSONObject informacion = obtenerMensajePedidoBOTCRM(telefono);
		actualizarEstadoPedidoLeadCRMBOT(lead, informacion);
	}

	/**
	 * Método que con el télefono se encargará de devolver el texto indicando el
	 * estado del pedido que se viene consultando.
	 * 
	 * @param telefono
	 * @return
	 */
	public JSONObject obtenerMensajePedidoBOTCRM(String telefono) {
		JSONObject informacion = new JSONObject();
		String mensaje = "";
		String estadopedidotienda = "No se encontraron datos.";
		String nombre_tienda = "";
		String origen = "";
		// Una vez recuperado el teléfono realizamos las acciones correspondientes
		SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd");
		// Con el número de teléfono y fecha realizamos la consulta del pedido
		int cantPedidos = PedidoDAO.validarTelefonoPedido(telefono);
		if (cantPedidos > 1) {
			mensaje = "Para el día de hoy, hay más de un pedido registrado con este número.";
		} else if (cantPedidos == 0) {

			mensaje = "Estimado Cliente! Para el día de hoy, no hay ningún pedido registrado con este número teléfonico ("
					+ telefono + ")";

		} else if (cantPedidos == 1) {
			// Realizamos la consulta del pedido para saber de que tienda
			// Deberemos de conocer si es pago virtual por las diferentes condiciones
			boolean esPagoVirtual = false;
			Pedido pedConsultado = PedidoDAO.ConsultaPedido(telefono);

			if (pedConsultado.getIdformapago() == 4) {
				esPagoVirtual = true;
			}
			// Teniendo la información del pedido deberemos de consultar el estado del
			// pedido para lo cual vamos a consumir servicio a la tienda
			// Recuperamos la tienda que requerimos trabajar con el servicio
			HttpClient client = utilidadesCC.ClientesHttp.apache();
			if (pedConsultado.getNumposheader() > 0) {
				Tienda tienda = TiendaDAO.obtenerTienda(pedConsultado.getTienda().getIdTienda());
				if (tienda != null) {
					// Realizar invocación de servicio en tienda
					String rutaURL = tienda.getUrl() + "ConsultarEstadoPedido?idpedidotienda="
							+ pedConsultado.getNumposheader();
					HttpGet request = new HttpGet(rutaURL);
					try {
						HttpResponse responseFinPed = client.execute(request);
						String strRetorno = "";
						try {
							if (responseFinPed.getEntity() != null) {
								strRetorno = EntityUtils.toString(responseFinPed.getEntity(), StandardCharsets.UTF_8);
							}
						} finally {
							EntityUtils.consumeQuietly(responseFinPed.getEntity());
						}
						System.out.println(strRetorno);
						JSONParser parser = new JSONParser();
						Object objParser = parser.parse(strRetorno);
						JSONObject jsonResServicio = (JSONObject) objParser;
						String estado = (String) jsonResServicio.get("estadopedido");
						estadopedidotienda = String.valueOf(pedConsultado.getNumposheader());
						nombre_tienda = tienda.getNombreTienda();
						origen = pedConsultado.getUsuariopedido();

						if (estado.contains("En Espera")) {
							estado = "ya está listo y en espera de un domiciliario.";
						} else if (estado.contains("En Elaboración")) {
							estado = "ya fue aceptado en tienda y en unos minutos ingresará a nuestros hornos.";
						} else if (estado.contains("En Ruta")) {
							estado = "ya está con tu domiciliario y se encuentra en ruta.";
						} else if (estado.contains("Entregado")) {
							estado = "ya fue entregado en la dirección " + pedConsultado.getDireccion();
						}
						String fechaDesde = (String) jsonResServicio.get("fechadesde");
						// Cuando el mensaje esta vacio en ambos es porque no encontró
						if (estado.equals(new String("")) && fechaDesde.equals(new String(""))) {

							mensaje = "No se encontrá información del pedido, por favor llama a nuestras lineas de atención 604 4444553";
						} else {
							if (estado.contains("En Espera")) {
								mensaje = "*Su pedido número " + pedConsultado.getIdpedido() + " a nombre de "
										+ pedConsultado.getNombrecliente() + ". " + estado + ".*";
							} else {
								mensaje = "*Su pedido número " + pedConsultado.getIdpedido() + " a nombre de "
										+ pedConsultado.getNombrecliente() + ". " + estado
										+ " desde la siguiente fecha y hora " + fechaDesde + ".*";
							}

						}
					} catch (Exception e) {
						mensaje = "No se encontró información para su solicitud por favor contactar a un asesor.";
						System.out.println(e.toString());
					}
				}
			}
			// Validamos si el pago es virtual para incluir más información al mensaje
			String mensajePagoVirtual = "";
			if (esPagoVirtual) {
				mensajePagoVirtual = " Recuerde que su forma de pago es PAGO VIRTUAL y su pedido es enviado a elaborar una vez recibimos notificación automática de su pago. Su pedido ingresó a las "
						+ pedConsultado.getFechainsercion();
				if (pedConsultado.getFechaPagoVirtual() == null
						|| pedConsultado.getFechaPagoVirtual().equals(new String(""))
						|| pedConsultado.getFechaPagoVirtual().equals(new String("null"))) {
					mensajePagoVirtual = mensajePagoVirtual + " y aún no ha sido pagado.";
				} else {
					mensajePagoVirtual = mensajePagoVirtual + " y fue pagado a las "
							+ pedConsultado.getFechaPagoVirtual() + " y enviado a elaborar a las "
							+ pedConsultado.getFechaFinalizacion();
				}
				mensaje = mensaje + mensajePagoVirtual;
			}
		}
		informacion.put("estadopedido", estadopedidotienda);
		informacion.put("tienda", nombre_tienda);
		informacion.put("mensaje", mensaje);
		informacion.put("origen", origen);

		return (informacion);
	}

	/**
	 * Método que se encarga de realizar la actualización de la información de los
	 * datos adicionales del lead para mostrar en el bot el resultado de la
	 * información
	 * 
	 * @param lead
	 * @param mensaje
	 * @throws IOException
	 */
	public void actualizarEstadoPedidoLeadCRMBOT(String lead, JSONObject informacion) {
		String datosLead = "";
		String mensaje = (String) informacion.get("mensaje");
		String estadopedido = (String) informacion.get("estadopedido");
		String tienda = (String) informacion.get("tienda");
		String origen = (String) informacion.get("origen");

		IntegracionCRM intCRM = IntegracionCRMDAO.obtenerInformacionIntegracion("KOMMO");
		// Para revisar
		String datos = "[\r\n" + "    {   \"id\": " + lead + ",\n" + "        \"custom_fields_values\": [\r\n"
				+ "          {\r\n" + "             \"field_id\": 864379,\r\n" + "            \"values\": [\r\n"
				+ "                {\r\n" + "                    \"value\": \" " + mensaje + "\"\n"
				+ "                }\r\n" + "            ]\r\n" + "        },\r\n" + "            {\r\n"
				+ "             \"field_id\": 867885,\r\n" + "            \"values\": [\r\n" + "                {\r\n"
				+ "                    \"value\": \" " + estadopedido + "\"\n" + "                }\r\n"
				+ "            ]\r\n" + "        },\r\n" + "            {\r\n"
				+ "             \"field_id\": 867887,\r\n" + "            \"values\": [\r\n" + "                {\r\n"
				+ "                    \"value\": \" " + tienda + "\"\n" + "                }\r\n" + "            ]\r\n"
				+ "        },\r\n" + "            {\r\n" + "             \"field_id\": 868045,\r\n"
				+ "            \"values\": [\r\n" + "                {\r\n" + "                    \"value\": \" "
				+ origen + "\"\n" + "                }\r\n" + "            ]\r\n" + "        }\r\n" + "    ]\r\n"
				+ "    }\r\n" + "]";
		OkHttpClient client = utilidadesCC.ClientesHttp.ok();
		okhttp3.MediaType mediaType = okhttp3.MediaType.parse("application/json");
		RequestBody body = RequestBody.create(mediaType, datos);
		Request request = new Request.Builder().url("https://pizzaamericana.kommo.com/api/v4/leads").patch(body)
				.addHeader("Authorization", "Bearer " + intCRM.getAccessToken()).build();
		try {
			okhttp3.Response response = client.newCall(request).execute();
			String respuestaJSON = response.body().string();
			System.out.println("1 " + response.toString());
			datosLead = respuestaJSON;
		} catch (Exception e2) {
			e2.printStackTrace();
			System.out.println(e2.toString());
		}

	}

	public void actualizarLinkPagoLeadCRMBOT(String lead, String mensaje, String tipo_pedido) {

		IntegracionCRM intCRM = IntegracionCRMDAO.obtenerInformacionIntegracion("KOMMO");
		int idcampo = 868227;
		if (tipo_pedido.toLowerCase().equals("pedidoweb")) {
			idcampo = 868233;
		}
		// Para revisar
		String datos = "[\r\n" + "    {   \"id\": " + lead + ",\n" + "        \"custom_fields_values\": [\r\n"
				+ "          {\r\n" + "             \"field_id\": " + idcampo + ",\r\n"
				+ "            \"values\": [\r\n" + "                {\r\n" + "                    \"value\": \" "
				+ mensaje + "\"\n" + "                }\r\n" + "            ]\r\n" + "        }\r\n" + "    ]\r\n"
				+ "    }\r\n" + "]\r\n" + "    ";
		OkHttpClient client = utilidadesCC.ClientesHttp.ok();
		okhttp3.MediaType mediaType = okhttp3.MediaType.parse("application/json");
		RequestBody body = RequestBody.create(mediaType, datos);
		Request request = new Request.Builder().url("https://pizzaamericana.kommo.com/api/v4/leads").patch(body)
				.addHeader("Authorization", "Bearer " + intCRM.getAccessToken()).build();
		try {
			okhttp3.Response response = client.newCall(request).execute();
			String respuestaJSON = response.body().string();
		} catch (Exception e2) {
			e2.printStackTrace();
			System.out.println(e2.toString());
		}

	}

	public void actualizarCoberturaLeadCRMBOT(String lead, Resultado mensaje, String tipo_cliente) {
		IntegracionCRM intCRM = IntegracionCRMDAO.obtenerInformacionIntegracion("KOMMO");

		String tienda = mensaje.getInfoAdicional();
		if (!mensaje.isSuccess()) {
			tienda = "SIN VALIDAR";
		}

		// Constantes de IDs de campos
		final int FIELD_RESULTADO = 863191;
		final int FIELD_TIENDA = 862153;
		final int FIELD_ASESOR = 862155;
		final int FIELD_ESTADO_TIENDA = 870325;
		final int FIELD_LATITUD = 872641;
		final int FIELD_LONGITUD = 872639;

		// Construcción segura del JSON usando Maps
		List<Map<String, Object>> customFields = new ArrayList<>();

		// Campo Resultado
		customFields
				.add(Map.of("field_id", FIELD_RESULTADO, "values", List.of(Map.of("value", mensaje.getResultado()))));

		// Campo Tienda (manejo de enum_id o value)
		String tiendaId = obtenerCampoSeleccionCRM(String.valueOf(FIELD_TIENDA), tienda);
		if (tiendaId != null) {
			customFields.add(
					Map.of("field_id", FIELD_TIENDA, "values", List.of(Map.of("enum_id", Integer.parseInt(tiendaId)))));
		} else {
			customFields.add(Map.of("field_id", FIELD_TIENDA, "values", List.of(Map.of("value", tienda))));
		}

		// Campos coordenadas
		customFields.add(Map.of("field_id", FIELD_LATITUD, "values",
				List.of(Map.of("value", String.valueOf(mensaje.getLatitud())))));

		customFields.add(Map.of("field_id", FIELD_LONGITUD, "values",
				List.of(Map.of("value", String.valueOf(mensaje.getLongitud())))

		));

		// Campo Asesor o Estado Tienda
		if ("programado".equalsIgnoreCase(tipo_cliente)) {
			String asesorId = obtenerCampoSeleccionCRM(String.valueOf(FIELD_ASESOR), "PROGRAMADO BOT SAM");
			if (asesorId != null) {
				customFields.add(Map.of("field_id", FIELD_ASESOR, "values",
						List.of(Map.of("enum_id", Integer.parseInt(asesorId)))));
			} else {
				customFields.add(
						Map.of("field_id", FIELD_ASESOR, "values", List.of(Map.of("value", "PROGRAMADO BOT SAM"))));
			}
		} else {
			customFields.add(Map.of("field_id", FIELD_ESTADO_TIENDA, "values",
					List.of(Map.of("value", mensaje.getEstadoTienda()))));
		}

		// Validación del lead
		int leadId;
		try {
			leadId = Integer.parseInt(lead);
		} catch (NumberFormatException e) {
			System.out.println("Lead inválido, no es un número: " + lead);
			return;
		}

		Map<String, Object> leadData = Map.of("id", leadId, "custom_fields_values", customFields);

		// Convertir a JSON
		Gson gson = new Gson();
		String datos = gson.toJson(List.of(leadData));

		System.out.println("Datos enviados para actualización del lead: " + datos);

		// Envío HTTP
		OkHttpClient client = utilidadesCC.ClientesHttp.ok();
		okhttp3.MediaType mediaType = okhttp3.MediaType.parse("application/json; charset=utf-8");
		RequestBody body = RequestBody.create(mediaType, datos);

		Request request = new Request.Builder().url("https://pizzaamericana.kommo.com/api/v4/leads").patch(body)
				.addHeader("Authorization", "Bearer " + intCRM.getAccessToken()).build();

		try (okhttp3.Response response = client.newCall(request).execute()) {
			String respuestaJSON = response.body() != null ? response.body().string() : "";
			System.out.println("Response Code: " + response.code());
			System.out.println("Response Headers: " + response.headers());
			System.out.println("Response Body: " + respuestaJSON);

			if (!response.isSuccessful()) {
				System.out.println("Error en actualización de CRM. Código: " + response.code());
			}
		} catch (Exception e) {
			System.out.println("Error en request a CRM: " + e.getMessage());
		}
	}
	
	
	

	public void actualizarClienteRecurrenteCRMBOT(String lead, Resultado resultado, String tipo_cliente) {

		IntegracionCRM intCRM = IntegracionCRMDAO.obtenerInformacionIntegracion("KOMMO");

		final int FIELD_CLIENTE_RECURRENTE = 873303;
		final int FIELD_TIENDA = 862153;
		final int FIELD_ASESOR = 862155;
		final int FIELD_ESTADO_TIENDA = 870325;
		final int FIELD_LATITUD = 872641;
		final int FIELD_LONGITUD = 872639;
		final int FIELD_DIRECCION = 858274;
		final int FIELD_BARRIO = 858276;
		final int FIELD_MUNICIPIO = 863427;
		final int FIELD_REFERENCIA = 866919;

		List<Map<String, Object>> customFields = new ArrayList<>();

		// Campo resultado principal
		String clienteRecurrente = resultado.getClienteRecurrente();
		String tienda = resultado.getInfoAdicional();
		String direccion = resultado.getDireccion();

		
		
		customFields.add(
				Map.of("field_id", FIELD_CLIENTE_RECURRENTE, "values", List.of(Map.of("value", clienteRecurrente))));

		if (!"NEGATIVO".equalsIgnoreCase(clienteRecurrente)) {

			// Tienda

			String tiendaId = obtenerCampoSeleccionCRM(String.valueOf(FIELD_TIENDA), tienda);
			if (tiendaId != null) {
				customFields.add(Map.of("field_id", FIELD_TIENDA, "values",
						List.of(Map.of("enum_id", Integer.parseInt(tiendaId)))));
			} else {
				customFields.add(Map.of("field_id", FIELD_TIENDA, "values", List.of(Map.of("value", tienda))));
			}

			// Coordenadas
			customFields.add(Map.of("field_id", FIELD_LATITUD, "values",
				    List.of(Map.of("value", String.valueOf(resultado.getLatitud())))));
				customFields.add(Map.of("field_id", FIELD_LONGITUD, "values",
				    List.of(Map.of("value", String.valueOf(resultado.getLongitud())))));

			// Asesor / Estado tienda
			if ("programado".equalsIgnoreCase(tipo_cliente)) {
				String asesorId = obtenerCampoSeleccionCRM(String.valueOf(FIELD_ASESOR), "PROGRAMADO BOT SAM");
				if (asesorId != null) {
					customFields.add(Map.of("field_id", FIELD_ASESOR, "values",
							List.of(Map.of("enum_id", Integer.parseInt(asesorId)))));
				} else {
					customFields.add(
							Map.of("field_id", FIELD_ASESOR, "values", List.of(Map.of("value", "PROGRAMADO BOT SAM"))));
				}
			} else {
				customFields.add(Map.of("field_id", FIELD_ESTADO_TIENDA, "values",
						List.of(Map.of("value", resultado.getEstadoTienda()))));
			}

			// Datos del cliente
			customFields.add(Map.of("field_id", FIELD_DIRECCION, "values", List.of(Map.of("value", direccion))));
			customFields.add(Map.of("field_id", FIELD_BARRIO, "values",
					List.of(Map.of("value", resultado.getBarrio()))));
			customFields.add(Map.of("field_id", FIELD_MUNICIPIO, "values",
					List.of(Map.of("value", resultado.getMunicipioOriginal()))));
			
			if(resultado.getReferencia() != null && !resultado.getReferencia().isEmpty()) {			
				customFields.add(Map.of("field_id", FIELD_REFERENCIA, "values",
						List.of(Map.of("value", resultado.getReferencia()))

				));
			}
			
		}

		// Validación de Lead
		int leadId;
		try {
			leadId = Integer.parseInt(lead);
		} catch (NumberFormatException e) {
			System.out.println("Lead inválido, no es numérico: " + lead);
			return;
		}

		Map<String, Object> leadData = Map.of("id", leadId, "custom_fields_values", customFields);

		Gson gson = new Gson();
		String datos = gson.toJson(List.of(leadData));

		System.out.println("Datos enviados a CRM: " + datos);

		// HTTP PATCH
		OkHttpClient client = utilidadesCC.ClientesHttp.ok();
		okhttp3.MediaType mediaType = okhttp3.MediaType.parse("application/json; charset=utf-8");
		RequestBody body = RequestBody.create(mediaType, datos);
		Request request = new Request.Builder().url("https://pizzaamericana.kommo.com/api/v4/leads").patch(body)
				.addHeader("Authorization", "Bearer " + intCRM.getAccessToken()).build();

		try (okhttp3.Response response = client.newCall(request).execute()) {
			String respuestaJSON = response.body() != null ? response.body().string() : "";
			System.out.println("CRM Response: " + respuestaJSON);

			if (!response.isSuccessful()) {
				System.out.println("Error en actualización de CRM. Código: " + response.code());
			}

		} catch (Exception e) {
			System.out.println("Error en request a CRM: " + e.getMessage());
		}
	}

	public String obtenerCampoSeleccionCRM(String idcampo, String valorDeseado) {
		String id = null;
		try {
			String infoCamp = obtenerInfoCampoLeadCRM(idcampo);
			ObjectMapper objectMapper = new ObjectMapper();
			// Convertir el string JSON a un objeto JsonNode
			JsonNode jsonNode = objectMapper.readTree(infoCamp);
			// Obtener el valor de "enums"
			if (jsonNode.has("enums")) {
				JsonNode enumsNode = jsonNode.get("enums");
				// Verificar si "enums" no es nulo
				if (enumsNode != null) {
					// Imprimir el valor de "enums"
					for (JsonNode enumNode : enumsNode) {
						// Obtener el valor de "value"
						String value = enumNode.get("value").asText();

						if (valorDeseado == null) {
							break;
						}

						if (value.toLowerCase().equals(valorDeseado.toLowerCase())) {
							id = enumNode.get("id").asText();
							break; // Puedes salir del bucle si encuentras la coincidencia
						}
					}
				}
			}

		} catch (IOException e) {
			System.out.println(e.toString());
			e.printStackTrace();
		}

		return id;

	}

	/**
	 * Método para la inserción directa del pedido proveneinte del CRM con la
	 * integración particular de Poblado
	 * 
	 * @param datosJSON
	 * @param lead
	 * @param idLog
	 */
	public void procesarPedidoBOTCRMPoblado(String datosJSON, String lead, int idLog) {
		DateFormat formatoFinal = new SimpleDateFormat("dd/MM/yyyy");
		String resultadoProceso = "";
		String obserProceso = "";
		String asesor = "";
		String nombreCliente = "";
		String telefono = "";
		String correo = "";
		String nombreDelCombo = "";
		String detalles = "";
		String sabor1 = "";
		String sabor2 = "";
		String adicion = "";
		String bebida = "";
		String acompanamiento = "";
		String acompanamiento2 = "";
		String bebida2 = "";
		String formaPago = "";
		String direccion = "";
		String referencia = "";
		String tienda = "";
		int idTienda = 0;
		String horaPedido = "";
		String fechaProgramado = "";
		// Para realizar el último parseo
		JSONParser parserFinal = new JSONParser();
		Object objParserFinal;
		// Aqui estamos verificando la utilización del valor
		JSONObject valor = new JSONObject();
		JSONArray valorArreglo = new JSONArray();
		String strValor = "";
		try {
			JSONParser parser = new JSONParser();
			Object objParser = parser.parse(datosJSON);
			JSONObject jsonGeneral = (JSONObject) objParser;
			JSONArray customFieldsArray = new JSONArray();
			try {
				String customFieldsValues = (String) jsonGeneral.get("custom_fields_values").toString();
				Object objcustomFieldsValues = parser.parse(customFieldsValues);
				customFieldsArray = (JSONArray) objcustomFieldsValues;
			} catch (Exception e1) {
				resultadoProceso = resultadoProceso
						+ " Se tiene error dado que el LEAD no tiene los datos de pedido, posiblemente no es un LEAD de pedido de BOT o no están llenos los campos.";
				// Tratar problema de no tener campos adicionales
			}
			// Continuamos con la recolección de la información para el pedido
			for (int i = 0; i < customFieldsArray.size(); i++) {
				// Tomamos el elemento para procesar
				JSONObject objTemp = (JSONObject) customFieldsArray.get(i);
				String clave = objTemp.get("field_name").toString().toLowerCase();
				String values = objTemp.get("values").toString();
				Object objValues = parser.parse(values);
				JSONArray valuesArray = (JSONArray) objValues;
				if (clave.equals(new String("adicion"))) {
					objParserFinal = parserFinal.parse(valuesArray.get(0).toString());
					// Necesitamos probar una pedido con varias adiciones
					// valorArreglo = (JSONArray) objParserFinal;
					valor = (JSONObject) objParserFinal;
				} else {
					objParserFinal = parserFinal.parse(valuesArray.get(0).toString());
					valor = (JSONObject) objParserFinal;
				}
				strValor = valor.get("value").toString();
				strValor = strValor.replaceAll("'", " ");
				// Dependiendo del campos se tendrá la recuperación del mismo
				if (clave.equals(new String("asesor que atiende"))) {
					asesor = strValor;
					// asesor =
					// IntegracionCRMHomologaAsesorDAO.obtenerHomologacionAsesorCRM(asesor);
				} else if (clave.equals(new String("nombre cliente"))
						|| clave.equals(new String("Nombre del cliente"))) {
					nombreCliente = strValor;
				} else if (clave.equals(new String("numero de teléfono"))) {
					telefono = strValor;
				} else if (clave.equals(new String("correo electrónico"))
						|| clave.equals(new String("correo electrónico pqrs"))) {
					correo = strValor;
				} else if (clave.equals(new String("nombre del combo"))) {
					nombreDelCombo = strValor;
				} else if (clave.equals(new String("detalles"))) {
					detalles = strValor.toLowerCase();
				} else if (clave.equals(new String("sabor 1"))) {
					sabor1 = strValor;
				} else if (clave.equals(new String("sabor 2"))) {
					sabor2 = strValor;
				} else if (clave.equals(new String("adicion"))) {
					// En este punto si podrán ser varios
					adicion = strValor;

				} else if (clave.equals(new String("bebida"))) {
					bebida = strValor;
				} else if (clave.equals(new String("acompañamiento"))) {
					acompanamiento = strValor;

				}else if(clave.equals(new String("acompañante #2")))
				{
					acompanamiento2 = strValor;
				}else if(clave.equals(new String("bebida 2")))
				{

					bebida2 = strValor;
				} else if (clave.equals(new String("forma de pago"))) {
					formaPago = strValor;
				} else if (clave.equals(new String("dirección de envío"))) {
					direccion = strValor;
				} else if (clave.equals(new String("referencia"))) {
					referencia = strValor;
				} else if (clave.equals(new String("tienda"))) {
					tienda = strValor;
					TiendaCtrl tiendaCtrl = new TiendaCtrl();
					idTienda = TiendaDAO.obteneridTienda(tienda);

				} else if (clave.equals(new String("hora pedido"))) {
					horaPedido = strValor;
				} else if (clave.equals(new String("fecha pedido"))) {
					fechaProgramado = strValor;
					fechaProgramado = fechaProgramado.toLowerCase();
				}
			}
			if (idTienda == 0) {
				// Fijamos la tienda del poblado
				idTienda = 6;
			}
			// Procedemos a crear el pedido en el sistema con base en como lo hemos creado
			// para la tienda virtual
			String telefonoCelular = "";
			// El telefono le quitaremos el indicativo del país
			if (telefono.substring(0, 3).equals(new String("+57"))) {
				telefono = telefono.substring(3);
			}
			// Para el caso del teléfono validaremos si es un fijo
			if (telefono.trim().length() == 7) {
				// En este caso al ser un número fijo, le agregaremos el 604 que es como es
				// almacenado en el sistema de
				// contact center.
				telefono = "604" + telefono;
			} else {
				telefonoCelular = telefono;
			}

			// INCLUSIÓN DE LÓGICA
			// Validamos la hora del pedido para poder realizar la validación del mismo
			Date fechaActual = new Date();
			// Requerimos saber si es viernes o Sábado
			Calendar calendarioActual = Calendar.getInstance();
			int diaActual = calendarioActual.get(Calendar.DAY_OF_WEEK);
			// Solo dejaremos pedir si es un jueves, viernes o sabado
			if ((diaActual == 5) || (diaActual == 6) || (diaActual == 7)) {
				// Se podría continuar con el pedido
			} else {
				// En caso de que se esté pidiendo un día diferente se enviará un mensaje al
				// WhatsApp y al correo informando esta anomlia
				String mensaje = "Querido Cliente " + nombreCliente
						+ " el pedido programado para Poblado solo se puede realizar los días jueves (para viernes y sabado), viernes (para viernes y sabado) y sabado (para sabado)";
				// #PENDIENTE REEMPLAZO HERRAMIENTA WHATSAPP
				// enviarWhatsAppUltramsg( mensaje , telefono);
				envioCorreoNotificacion(correo, "INCONVENIENTE FECHA PEDIDO-PEDIDO RECHAZADO", mensaje);
				return;
			}
			// Realizamos validación de si es sabado no se programe para el viernes
			if (diaActual == 7 && fechaProgramado.equals(new String("viernes"))) {
				// En caso de que se esté pidiendo un día sabado para día viernes al WhatsApp y
				// al correo informando esta anomlia
				String mensaje = "Querido Cliente " + nombreCliente
						+ " el pedido programado para Poblado solo se puede realizar los días jueves (para viernes y sabado), viernes (para viernes y sabado) y sabado (para sabado),en tu caso estamos a día sabado y estas intentando programarlo para el día viernes.";
				// #PENDIENTE REEMPLAZO HERRAMIENTA WHATSAPP
				// enviarWhatsAppUltramsg( mensaje , telefono);
				envioCorreoNotificacion(correo, "INCONVENIENTE FECHA PEDIDO-PEDIDO RECHAZADO", mensaje);
				return;
			}
			// Por último hacemos validaciones de las horas de los pedidos vs la fecha del
			// pedido
			LocalDateTime locaDate = LocalDateTime.now();
			int hora = locaDate.getHour();
			int minutos = locaDate.getMinute();
			if (diaActual == 6 && fechaProgramado.equals(new String("viernes"))) {
				if (hora > 16 || (hora == 16 && minutos > 45)) {
					String mensaje = "Querido Cliente " + nombreCliente
							+ " el pedido programado para Poblado para hoy viernes ya no se puede programar, dado que lo puedes programar máximo para las 4:45pm.";
					// #PENDIENTE REEMPLAZO HERRAMIENTA WHATSAPP
					// enviarWhatsAppUltramsg( mensaje , telefono);
					envioCorreoNotificacion(correo, "INCONVENIENTE FECHA PEDIDO-PEDIDO RECHAZADO", mensaje);
					return;
				}
			}
			if (diaActual == 7 && fechaProgramado.equals(new String("sabado"))) {
				if (hora > 15 || (hora == 15 && minutos > 45)) {
					String mensaje = "Querido Cliente " + nombreCliente
							+ " el pedido programado para Poblado para hoy sabado ya no se puede programar, dado que lo puedes programar máximo para las 3:45pm.";
					// #PENDIENTE REEMPLAZO HERRAMIENTA WHATSAPP
					// enviarWhatsAppUltramsg( mensaje , telefono);
					envioCorreoNotificacion(correo, "INCONVENIENTE FECHA PEDIDO-PEDIDO RECHAZADO", mensaje);
					return;
				}
			}

			double latitud = 0, longitud = 0;
			ParametrosCtrl parCtrl = new ParametrosCtrl();
			int idFormaPago = parCtrl.realizarHomologacionFormaPagoTiendaVirtual(formaPago);
			if (idFormaPago == 0) {
				idFormaPago = 1;
				obserProceso = obserProceso + " " + "No se logro homologar la forma de pago del bot, por favor revisar";
			}
			Cliente clienteVirtual = new Cliente(0, telefono, nombreCliente, direccion, "", referencia, "", idTienda);
			clienteVirtual.setEmail(correo);
			clienteVirtual.setIdtienda(idTienda);
			clienteVirtual.setLatitud((float) latitud);
			clienteVirtual.setLontitud((float) longitud);
			clienteVirtual.setTelefonoCelular(telefonoCelular);
			clienteVirtual.setPoliticaDatos("S");

			// Realizamos la validación del cliente con toda la lógica en la capa
			// Controladora de Cliente
			ClienteCtrl clienteCtrl = new ClienteCtrl();
			// Aprovecharemos que los objetos se pasan como valores por referencia por lo
			// tanto las modificaciones realizadas al objeto tendrán mucho que ver
			int idCliente = clienteCtrl.validarClienteTiendaVirtualKuno(clienteVirtual, "");
			if (idCliente == 0) {
				idCliente = 1;
				obserProceso = obserProceso + " "
						+ "No se logro crear o actualizar el cliente, se debe revisar el pedido para asignar el cliente correctamente.";
			}
			// Vamos a proceser la fuente del pedido
			String fuentePedido = "CRM-BOT";
			// Validamos la fecha del pedido si es programado
			LocalDateTime fechaHoy = LocalDateTime.now();

			// Validamos la fecha del pedido si es programado
			if (!fechaProgramado.equals(new String(""))) {
				if (diaActual == 5 && fechaProgramado.equals(new String("viernes"))) {
					fechaHoy = fechaHoy.plusDays(1);
				} else if (diaActual == 5 && fechaProgramado.equals(new String("sabado"))) {
					fechaHoy = fechaHoy.plusDays(2);
				} else if (diaActual == 6 && fechaProgramado.equals(new String("sabado"))) {
					fechaHoy = fechaHoy.plusDays(1);
				}
			}
			Date fechaFinalPedido = Date.from(fechaHoy.atZone(ZoneId.systemDefault()).toInstant());
			String strFechaFinal = formatoFinal.format(fechaFinalPedido);
			int idTipoPedido = 4;
			int idPedido = PedidoDAO.InsertarEncabezadoPedidoTiendaVirtualKuno(idTienda, idCliente, strFechaFinal,
					asesor, Integer.parseInt(lead), idTipoPedido, "CRM", fuentePedido);

			// Asociar inmediatamente el idpedido con la auditoria en sombra del BOT si existe
			try {
				capaControladorCC.motor.MotorSombraBot.asociarPedido(Long.parseLong(lead), idPedido);
			} catch (Throwable ignorada) {
			}
			
			// Realizamos la inserción del producto ordenado
			String log = insertarProductoBOTCRM(idPedido, nombreDelCombo, sabor1, sabor2, adicion, bebida,
					acompanamiento, bebida2, detalles, idTipoPedido, "", "");
			LogPedidoVirtualKunoDAO.actualizarLogCRMBOTInfLog(idLog, log);
			// Luego de insertar el pedido haremos las últimas validaciones
			// Posteriormente realizamos los pasos para la finalización del pedido
			int tiempoPedido = TiempoPedidoDAO.retornarTiempoPedidoTienda(idTienda, "BOT");
			// Consultaremos el tiempo que la tienda está dando en el momento
			long valorTotalContact = PedidoDAO.calcularTotalNetoPedido(idPedido);
			String horaProgramado = "AHORA";
			String pedidoProgramado = "N";
			if (!horaPedido.equals(new String(""))) {
				horaProgramado = horaPedido;
				pedidoProgramado = "S";
			}
			int idEstadoPedido = 2;
			// Realizamos un cambio temporal para evitar las diferencias pero igual seguirán
			// llegando los correos
			FinalizarPedidoTiendaVirtual(idPedido, idFormaPago, idCliente, tiempoPedido, "S", 0,
					"DESCUENTOS GENERALES DIARIOS", (valorTotalContact), pedidoProgramado, horaProgramado,
					idEstadoPedido);
			// Intervenimos cuando el idFormaPago es igual a 4 es porque es WOMPI y
			// realizaremos el envío del link del pedido para pago al cliente
			if (idFormaPago == 4) {
				// Se hace validación si esta activo el envio de mensajería con Tercero
				// CANAL_BOT: no se manda WhatsApp. El link se le muestra al cliente en la
				// conversacion con actualizarLinkPagoLeadCRMBOT, unas lineas mas abajo, y
				// mandarlo tambien por WhatsApp se lo entregaria dos veces.
				JSONObject js_link = verificarEnvioLinkPagosParametrico(idPedido, clienteVirtual, valorTotalContact,
						idTienda, CANAL_BOT);

				boolean existe_link = (boolean) js_link.get("success");
				String mensaje = "ERROR";

				if (existe_link) {
					mensaje = (String) js_link.get("urlPago");
				}

				// Se actualiza lead con el link de pago
				actualizarLinkPagoLeadCRMBOT(lead, mensaje, "pedidobot");
			}
			// Confirmacion al cliente por correo (plantilla de la casa). El aviso de abajo queda solo para uso interno:
			// el cliente ya recibe la confirmacion, con el recordatorio del pago en linea.
			ConfirmacionBotCorreoCtrl.enviar(idPedido, nombreCliente, correo, direccion, idFormaPago == 4);
			try {
				// Enviamos notificación de creación del pedido
				ArrayList correos = new ArrayList();
				String correoEle = "jubote1@gmail.com";
				correos.add(correoEle);
				Correo correoNoti = new Correo();
				CorreoElectronico infoCorreo = ControladorEnvioCorreo.recuperarCorreo("CUENTACORREOREPORTES",
						"CLAVECORREOREPORTE");
				correoNoti.setAsunto("CREACIÓN DE PEDIDO BOT   # " + idPedido);
				correoNoti.setContrasena(infoCorreo.getClaveCorreo());
				correoNoti.setUsuarioCorreo(infoCorreo.getCuentaCorreo());
				// Construimos el mensaje
				String mensaje = "<table border='2'> <tr> DATOS DE CREACIÓN DEL PEDIDO </tr>";
				mensaje = mensaje + "<tr><td><strong>Cliente</strong></td><td>" + nombreCliente + "</td></tr>"
						+ "<tr><td><strong>Telefono</strong></td><td>" + telefono + "</td></tr>"
						+ "<tr><td><strong>Fecha Pedido</strong></td><td>" + strFechaFinal + "</td></tr>"
						+ "<tr><td><strong>Hora Programado</strong></td><td>" + horaProgramado + "</td></tr>"
						+ "<tr><td><strong>IMPORTANTE</strong></td><td>DEBE REALIZAR EL PAGO PARA QUE SU PEDIDO QUEDE PROGRAMADO</td></tr>";

				correoNoti.setMensaje(mensaje);
				// correo.setMensaje("Se ha radicado una pqrs por intermedio del BOT con los
				// siguientes datos. Tipo Atención: " + tipoAtencion + " Punto de Venta PQRS: "
				// + puntoVentaPQRS + " Nombre del Cliente: " + nombreCliente + " Telefono: " +
				// telefono + " descrición del problema: " + descripcionProblema );
				ControladorEnvioCorreo contro = new ControladorEnvioCorreo(correoNoti, correos);
				contro.enviarCorreo();

			} catch (Exception e) {

			}

		} catch (Exception e) {
			// Trabajar excepción de que no se pudo obtener información del LEAD y no se
			// pudo crear
			resultadoProceso = resultadoProceso
					+ " Se tiene error dado que el LEAD no tiene los datos de pedido, posiblemente no es un LEAD de pedido de BOT o no están llenos los campos.";
		}
	}

	public void procesarPQRSBOTCRM(String datosJSON, String lead, int idLog) {
		String tipoAtencion = "";
		String puntoVentaPQRS = "";
		String nombreCliente = "";
		String telefono = "";
		String descripcionProblema = "";
		String correoCliente = "";
		// Para realizar el último parseo
		JSONParser parserFinal = new JSONParser();
		Object objParserFinal;
		// Aqui estamos verificando la utilización del valor
		JSONObject valor = new JSONObject();
		JSONArray valorArreglo = new JSONArray();
		String strValor = "";
		ClienteCtrl clienteCtrl = new ClienteCtrl();
		try {
			JSONParser parser = new JSONParser();
			Object objParser = parser.parse(datosJSON);
			JSONObject jsonGeneral = (JSONObject) objParser;
			JSONArray customFieldsArray = new JSONArray();
			try {
				String customFieldsValues = (String) jsonGeneral.get("custom_fields_values").toString();
				Object objcustomFieldsValues = parser.parse(customFieldsValues);
				customFieldsArray = (JSONArray) objcustomFieldsValues;
			} catch (Exception e1) {
			}
			// Continuamos con la recolección de la información para el pedido
			for (int i = 0; i < customFieldsArray.size(); i++) {
				// Tomamos el elemento para procesar
				JSONObject objTemp = (JSONObject) customFieldsArray.get(i);
				String clave = objTemp.get("field_name").toString().toLowerCase();
				String values = objTemp.get("values").toString();
				Object objValues = parser.parse(values);
				JSONArray valuesArray = (JSONArray) objValues;
				objParserFinal = parserFinal.parse(valuesArray.get(0).toString());
				valor = (JSONObject) objParserFinal;
				strValor = valor.get("value").toString();
				strValor = strValor.replaceAll("'", " ");
				// Dependiendo del campos se tendrá la recuperación del mismo
				if (clave.equals(new String("tipo de atención"))) {
					tipoAtencion = strValor;
				} else if (clave.equals(new String("punto de venta pqrs"))) {
					puntoVentaPQRS = strValor;
				} else if (clave.equals(new String("nombre cliente pqrs"))) {
					nombreCliente = strValor;
				} else if (clave.equals(new String("teléfono cliente pqrs"))) {
					telefono = strValor.trim();
					telefono = telefono.replaceAll(" ", "");
				} else if (clave.equals(new String("descripción del problema"))) {
					descripcionProblema = strValor;
				} else if (clave.equals(new String("Correo PQRS"))) {
					correoCliente = strValor;
				}
			}
			// Realizamos envío de CORREO
			// Recuperar la lista de distribución para este correo
			ArrayList correos = GeneralDAO.obtenerCorreosParametro("REPORTEPQRSBOT");
			Date fecha = new Date();
			SimpleDateFormat dateFormat = new SimpleDateFormat("dd/MM/yyyy");
			String strFechaSol = dateFormat.format(fecha);
			Correo correo = new Correo();
			CorreoElectronico infoCorreo = ControladorEnvioCorreo.recuperarCorreo("CUENTACORREOREPORTES",
					"CLAVECORREOREPORTE");
			correo.setAsunto("RADICIÓN DE PQRS POR BOT  " + lead);
			correo.setContrasena(infoCorreo.getClaveCorreo());
			correo.setUsuarioCorreo(infoCorreo.getCuentaCorreo());
			// Construimos el mensaje
			String mensaje = "<table border='2'> <tr> RADICACIÓN DE PQRS POR SISTEMA CRM FUENTE BOT </tr>";
			mensaje = mensaje + "<tr><td><strong>Tipo Atención</strong></td><td>" + tipoAtencion + "</td></tr>"
					+ "<tr><td><strong>Punto Venta PQRS</strong></td><td>" + puntoVentaPQRS + "</td></tr>"
					+ "<tr><td><strong>Nombre Cliente</strong></td><td>" + nombreCliente + "</td></tr>"
					+ "<tr><td><strong>Teléfono</strong></td><td>" + telefono + "</td></tr>"
					+ "<tr><td><strong>Descripción problema</strong></td><td>" + descripcionProblema + "</td></tr>";
			correo.setMensaje(mensaje);
			// correo.setMensaje("Se ha radicado una pqrs por intermedio del BOT con los
			// siguientes datos. Tipo Atención: " + tipoAtencion + " Punto de Venta PQRS: "
			// + puntoVentaPQRS + " Nombre del Cliente: " + nombreCliente + " Telefono: " +
			// telefono + " descrición del problema: " + descripcionProblema );
			ControladorEnvioCorreo contro = new ControladorEnvioCorreo(correo, correos);
			contro.enviarCorreo();

			// Posteriormente realizaremos un tratamiento para crear la PQRS y que esta sea
			// creada en nuestro sistema y se notifique a
			// Isabel y Mónica
			Cliente cliente = clienteCtrl.obtenerClienteUltimoPedido(telefono);
			// Validamos si el idcliente es cero significa que el cliente no existe
			if (cliente.getIdcliente() == 0) {
				cliente = clienteCtrl.obtenerClienteporIDObj(1);
			}
			SolicitudPQRSCtrl solicitudCtrl = new SolicitudPQRSCtrl();
			List<ComentarioPqrs> listaComentarios = new ArrayList<>();
			SimpleDateFormat dateFormatComent = new SimpleDateFormat("yyyy-MM-dd");
			String fechaComent = dateFormatComent.format(fecha);
			ComentarioPqrs comentPqrs = new ComentarioPqrs(0, 0, descripcionProblema, fechaComent);
			listaComentarios.add(comentPqrs);
			String respuesta = solicitudCtrl.insertarSolicitudPQRS(strFechaSol, "peticion", cliente.getIdcliente(),
					cliente.getIdtienda(), nombreCliente, "", telefono, cliente.getDireccion(),
					cliente.getZonaDireccion(), cliente.getIdMunicipio(), descripcionProblema, 3, 2, "externa",
					"tienda", 0, 0, 0, 0, false, 0, listaComentarios, 0, 0, 1, 2, 0, false, correoCliente);
			// Realizar notificación WhatsApp
			String notificacion = "Ha ingreasado una PQRS por el BOT Pizza Americana, por favor revisar con el LEAD # "
					+ lead;
			// Recuperaremos los celulares para notificar de la situación de la queja
			ArrayList telNotifica = GeneralDAO.obtenerCorreosParametro("NOTIFICAPQRSBOT");
			for (int i = 0; i < telNotifica.size(); i++) {
				String telTemp = (String) telNotifica.get(i);
				// #PENDIENTE REEMPLAZO HERRAMIENTA WHATSAPP
				// notificarWhatsAppUltramsg(telTemp, notificacion);
			}
		} catch (Exception e) {
			System.out.println(e.toString());
		}
	}

	/**
	 * Método para enviar de manera general un mensaje de WhatsApp con el celular y
	 * el texto.
	 * 
	 * @param telefono
	 * @param mensaje
	 */
	public void notificarWhatsAppUltramsg(String telefono, String mensaje) {
		OkHttpClient client = utilidadesCC.ClientesHttp.ok();
		IntegracionCRM intWhat = IntegracionCRMDAO.obtenerInformacionIntegracion("ULTRAMSG");
		okhttp3.MediaType mediaType = okhttp3.MediaType.parse("application/x-www-form-urlencoded");
		RequestBody body = RequestBody.create(mediaType, "token=" + intWhat.getAccessToken() + "&to=+57" + telefono
				+ "&body=*" + mensaje + "* &priority=1&referenceId=");
		Request request = new Request.Builder()
				.url("https://api.ultramsg.com/" + intWhat.getClientID() + "/messages/chat").post(body)
				.addHeader("content-type", "application/x-www-form-urlencoded").build();
		try (okhttp3.Response response = client.newCall(request).execute()) {
		} catch (Exception e) {
		}
	}

	/**
	 * Método que realiza el procesamiento de la solicitud de factura electrónica
	 * 
	 * @param datosJSON
	 * @param lead
	 * @param idLog
	 */
	public void procesarFACBOTCRM(String datosJSON, String lead, int idLog) {
		String tipoClienteFAC = "";
		String facturaVenta = "";
		String identificacion = "";
		String nombreCliente = "";
		String telefono = "";
		String correoElec = "";
		String fechaFactura = "";
		// Para realizar el último parseo
		JSONParser parserFinal = new JSONParser();
		Object objParserFinal;
		// Aqui estamos verificando la utilización del valor
		JSONObject valor = new JSONObject();
		JSONArray valorArreglo = new JSONArray();
		String strValor = "";
		try {
			JSONParser parser = new JSONParser();
			Object objParser = parser.parse(datosJSON);
			JSONObject jsonGeneral = (JSONObject) objParser;
			JSONArray customFieldsArray = new JSONArray();
			try {
				String customFieldsValues = (String) jsonGeneral.get("custom_fields_values").toString();
				Object objcustomFieldsValues = parser.parse(customFieldsValues);
				customFieldsArray = (JSONArray) objcustomFieldsValues;
			} catch (Exception e1) {
			}
			// Continuamos con la recolección de la información para el pedido
			for (int i = 0; i < customFieldsArray.size(); i++) {
				// Tomamos el elemento para procesar
				JSONObject objTemp = (JSONObject) customFieldsArray.get(i);
				String clave = objTemp.get("field_name").toString().toLowerCase();
				String values = objTemp.get("values").toString();
				Object objValues = parser.parse(values);
				JSONArray valuesArray = (JSONArray) objValues;
				objParserFinal = parserFinal.parse(valuesArray.get(0).toString());
				valor = (JSONObject) objParserFinal;
				strValor = valor.get("value").toString();
				strValor = strValor.replaceAll("'", " ");
				// Dependiendo del campos se tendrá la recuperación del mismo
				if (clave.equals(new String("# tipo de cliente fac"))) {
					tipoClienteFAC = strValor;
				} else if (clave.equals(new String("# factura de venta"))) {
					facturaVenta = strValor;
				} else if (clave.equals(new String("# nit o cc"))) {
					identificacion = strValor;
				} else if (clave.equals(new String("# nombre empresa o cliente"))) {
					nombreCliente = strValor;
				} else if (clave.equals(new String("# teléfono fac"))) {
					telefono = strValor;
				} else if (clave.equals(new String("# correo electrónico fac"))) {
					correoElec = strValor;
				} else if (clave.equals(new String("# fecha factura"))) {
					fechaFactura = strValor;
				}
			}
			// Realizamos envío de CORREO
			// Recuperar la lista de distribución para este correo
			ArrayList correos = GeneralDAO.obtenerCorreosParametro("REPORTEPQRSBOT");
			Date fecha = new Date();
			Correo correo = new Correo();
			CorreoElectronico infoCorreo = ControladorEnvioCorreo.recuperarCorreo("CUENTACORREOREPORTES",
					"CLAVECORREOREPORTE");
			correo.setAsunto("SOLICITUD FACTURA ELECTRÓNICA  " + lead);
			correo.setContrasena(infoCorreo.getClaveCorreo());
			correo.setUsuarioCorreo(infoCorreo.getCuentaCorreo());
			// Construimos el mensaje
			String mensaje = "<table border='2'> <tr> SOLICITUD FACTURA ELECTRÓNICA </tr>";
			mensaje = mensaje + "<tr><td><strong>Tipo de Cliente FAC</strong></td><td>" + tipoClienteFAC + "</td></tr>"
					+ "<tr><td><strong>Factura de venta</strong></td><td>" + facturaVenta + "</td></tr>"
					+ "<tr><td><strong>NIT o CC</strong></td><td>" + identificacion + "</td></tr>"
					+ "<tr><td><strong>Nombre Empresa o Cliente</strong></td><td>" + nombreCliente + "</td></tr>"
					+ "<tr><td><strong>Teléfono FAC</strong></td><td>" + telefono + "</td></tr>"
					+ "<tr><td><strong>Correo electrónico FAC</strong></td><td>" + correoElec + "</td></tr>"
					+ "<tr><td><strong>Fecha Factura Pedido</strong></td><td>" + fechaFactura + "</td></tr>";
			correo.setMensaje(mensaje);
			// correo.setMensaje("Se ha radicado una pqrs por intermedio del BOT con los
			// siguientes datos. Tipo Atención: " + tipoAtencion + " Punto de Venta PQRS: "
			// + puntoVentaPQRS + " Nombre del Cliente: " + nombreCliente + " Telefono: " +
			// telefono + " descrición del problema: " + descripcionProblema );
			ControladorEnvioCorreo contro = new ControladorEnvioCorreo(correo, correos);
			contro.enviarCorreo();
			// REVISAR TEMA DE GENERAR LA SOLICITUD DE FACTURA ELECTRÓNICA EN NUESTRO
			// SISTEMA
			Date fechaActual = new Date();
			SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd");
			String strFechaAct = dateFormat.format(fechaActual);
			// Realizamos un pequeño tratamiento al telefono
			telefono = telefono.replace("+57", "");
			telefono = telefono.replace(" ", "");
			int intFacturaVenta = 0;
			try {
				intFacturaVenta = Integer.parseInt(facturaVenta);
			} catch (Exception e) {

			}
			SolicitudFactura solFactura = new SolicitudFactura(0, intFacturaVenta, intFacturaVenta, 0.0, identificacion,
					correoElec, nombreCliente, telefono, strFechaAct, "", "", "BOT");
			PedidoCtrl pedCtrl = new PedidoCtrl();
			String respuesta = pedCtrl.insertarSolicitudFactura(solFactura);
		} catch (Exception e) {
			System.out.println(e.toString());
		}
	}

	/**
	 * MAIN PARA PROBAR DEVOPS
	 * 
	 * @param args
	 * @throws IOException
	 */
	public static void main(String args[]) throws IOException {
		ClienteCtrl clienteCtrl = new ClienteCtrl();
		// System.out.println(clienteCtrl.ValidarExistenciaClienteCRM("3146895157"));

		// PedidoCtrl.actualizarAccesoMatiasAPI("MATIAS");
		// PedidoCtrl.verificacionExistenciaClienteSalesManago("jubote1@gmail.com");

		// PedidoCtrl.consultarCoberturaCRMBOT("{\"id\":21100107,\"name\":\"Lead
		// #21100107\",\"price\":0,\"responsible_user_id\":7785881,\"group_id\":0,\"status_id\":58812344,\"pipeline_id\":5421266,\"loss_reason_id\":null,\"created_by\":0,\"updated_by\":0,\"created_at\":1697835183,\"updated_at\":1697835320,\"closed_at\":null,\"closest_task_at\":null,\"is_deleted\":false,\"custom_fields_values\":[{\"field_id\":858274,\"field_name\":\"Dirección
		// de
		// envío\",\"field_code\":null,\"field_type\":\"text\",\"values\":[{\"value\":\"calle
		// 63a # 47 -27\"}]},{\"field_id\":863427,\"field_name\":\"Barrio y
		// Municipio\",\"field_code\":null,\"field_type\":\"text\",\"values\":[{\"value\":\"prado
		// centro ,
		// medellin\"}]}],\"score\":null,\"account_id\":29918165,\"labor_cost\":null,\"_links\":{\"self\":{\"href\":\"https://pizzaamericana.kommo.com/api/v4/leads/21100107?page=1&limit=250\"}},\"_embedded\":{\"tags\":[],\"companies\":[]}}",
		// "21100107", 0);

		// PedidoCtrl.insertarPedidoDIDI("{\"app_id\":5764607613466051225,\"app_shop_id\":\"2\",\"type\":\"orderNew\",\"timestamp\":1744075453,\"data\":{\"order_id\":5764640909379570480,\"order_info\":{\"order_id\":5764640909379570480,\"status\":100,\"order_index\":162006,\"order_channel\":\"DiDi
		// Food\",\"remark\":\"\",\"country\":\"CO\",\"city_id\":57010100,\"timezone\":\"America/Bogota\",\"pay_type\":2,\"pay_method\":2,\"pay_channel\":153,\"delivery_type\":1,\"delivery_eta\":0,\"expected_cook_eta\":0,\"expected_arrived_eta\":1744078679,\"create_time\":1744075452,\"pay_time\":1744075453,\"complete_time\":0,\"cancel_time\":0,\"shop_confirm_time\":0,\"c_cancel_preference\":7,\"price\":{\"order_price\":6950000,\"items_discount\":0,\"delivery_discount\":0,\"shop_paid_money\":0,\"refund_price\":0,\"store_charged_delivery_price\":720900},\"shop\":{\"shop_id\":5764607591205045162,\"app_shop_id\":\"2\",\"shop_addr\":\"Carrera
		// 53 #23-102 bello antioquia\",\"shop_name\":\"Pizza Americana -
		// Bello\",\"shop_phone\":[{\"calling_code\":57,\"phone\":6044444553,\"type\":\"1\"}]},\"receive_address\":{\"uid\":0,\"name\":\"privacy
		// protection\",\"first_name\":\"privacy
		// protection\",\"last_name\":\"\",\"calling_code\":\"+57\",\"phone\":\"311***6027\",\"city\":\"Medellu00edn\",\"country_code\":\"CO\",\"poi_address\":\"privacy
		// protection\",\"house_number\":\"privacy
		// protection\",\"poi_lat\":6,\"poi_lng\":-76,\"coordinate_type\":\"wgs84\",\"poi_display_name\":\"privacy
		// protection\"},\"order_items\":[{\"mdu_id\":\"23B6EF642ABDFC0A7913D0584EB972AC\",\"app_item_id\":\"\",\"app_external_id\":\"\",\"name\":\"Gaseosa
		// Coca Cola Zero 1.5
		// L\",\"total_price\":800000,\"sku_price\":800000,\"amount\":1,\"remark\":\"\",\"sub_item_list\":[],\"promo_type\":0,\"real_price\":800000,\"promotion_detail\":{\"promo_type\":0,\"promo_discount\":0,\"shop_subside_price\":0}},{\"mdu_id\":\"71737BB9E564AD7EDB7B61A5CCBCDA13\",\"app_item_id\":\"\",\"app_external_id\":\"\",\"name\":\"Pizzas
		// Estofadas
		// Grande\",\"total_price\":6150000,\"sku_price\":5300000,\"amount\":1,\"remark\":\"\",\"sub_item_list\":[{\"app_item_id\":\"\",\"app_external_id\":\"\",\"name\":\"Pizza
		// Estofada Pepperoni y Queso
		// Grande\",\"total_price\":350000,\"sku_price\":350000,\"amount\":1,\"app_content_id\":\"\",\"content_name\":\"Escoge
		// tu sabor de Pizza Estofada
		// GD\",\"content_app_external_id\":\"\",\"sub_item_list\":[]},{\"app_item_id\":\"\",\"app_external_id\":\"\",\"name\":\"Coca
		// Cola Zero 1.5
		// L\",\"total_price\":500000,\"sku_price\":500000,\"amount\":1,\"app_content_id\":\"\",\"content_name\":\"Elige
		// el sabor de tu bebida 1.5
		// L\",\"content_app_external_id\":\"\",\"sub_item_list\":[]}],\"promo_type\":0,\"real_price\":6150000,\"promotion_detail\":{\"promo_type\":0,\"promo_discount\":0,\"shop_subside_price\":0}}]}}}",
		// "revisar");

		// PedidoCtrl.procesarFACBOTCRM("{\"id\":20617795,\"name\":\"Pizza Americana
		// Manrique Piloto - Order #744528864
		// confirmed\",\"price\":34,\"responsible_user_id\":7785881,\"group_id\":0,\"status_id\":59471960,\"pipeline_id\":5421266,\"loss_reason_id\":null,\"created_by\":0,\"updated_by\":0,\"created_at\":1692742678,\"updated_at\":1694608827,\"closed_at\":null,\"closest_task_at\":null,\"is_deleted\":false,\"custom_fields_values\":[{\"field_id\":491608,\"field_name\":\"Tienda
		// web:\",\"field_code\":null,\"field_type\":\"text\",\"values\":[{\"value\":\"Pizza
		// Americana Manrique
		// Piloto\"}]},{\"field_id\":491706,\"field_name\":\"Tipo:\",\"field_code\":null,\"field_type\":\"text\",\"values\":[{\"value\":\"DELIVERY\"}]},{\"field_id\":492800,\"field_name\":\"Metodo
		// de
		// Pago\",\"field_code\":null,\"field_type\":\"text\",\"values\":[{\"value\":\"CASH\"}]},{\"field_id\":849448,\"field_name\":\"Llego\",\"field_code\":null,\"field_type\":\"multiselect\",\"values\":[{\"value\":\"Si\",\"enum_id\":537026,\"enum_code\":null}]},{\"field_id\":849440,\"field_name\":\"Conforme
		// con
		// producto\",\"field_code\":null,\"field_type\":\"numeric\",\"values\":[{\"value\":\"0\"}]},{\"field_id\":863599,\"field_name\":\"#
		// Factura de
		// venta\",\"field_code\":null,\"field_type\":\"text\",\"values\":[{\"value\":\"192993\"}]},{\"field_id\":863607,\"field_name\":\"#
		// Tipo de cliente
		// FAC\",\"field_code\":null,\"field_type\":\"text\",\"values\":[{\"value\":\"Empresa\"}]},{\"field_id\":863601,\"field_name\":\"#
		// NIT o
		// CC\",\"field_code\":null,\"field_type\":\"text\",\"values\":[{\"value\":\"901290745\"}]},{\"field_id\":863603,\"field_name\":\"#
		// Nombre empresa o
		// cliente\",\"field_code\":null,\"field_type\":\"text\",\"values\":[{\"value\":\"Pizza
		// Americana SAS\"}]},{\"field_id\":863609,\"field_name\":\"# Correo electrónico
		// FAC\",\"field_code\":null,\"field_type\":\"text\",\"values\":[{\"value\":\"jubote1@gmail.com\"}]},{\"field_id\":863605,\"field_name\":\"#
		// Teléfono
		// FAC\",\"field_code\":null,\"field_type\":\"text\",\"values\":[{\"value\":\"3148807773\"}]},{\"field_id\":863701,\"field_name\":\"#
		// Documento
		// FAC\",\"field_code\":null,\"field_type\":\"file\",\"values\":[{\"value\":{\"file_uuid\":\"044ffe1f-dd92-46d0-b866-f0c52b51d804\",\"version_uuid\":\"9afb3f07-7eb7-4510-aab3-aecbb1dc5c6e\",\"file_name\":\"_SOLICITUD
		// PIEZAS GRÁFICAS junio
		// 2023.pdf\",\"file_size\":529070,\"is_deleted\":false}}]}],\"score\":null,\"account_id\":29918165,\"labor_cost\":null,\"_links\":{\"self\":{\"href\":\"https://pizzaamericana.kommo.com/api/v4/leads/20617795?page=1&limit=250\"}},\"_embedded\":{\"tags\":[{\"id\":6000,\"name\":\"VENTA
		// ONLINE\",\"color\":null}],\"companies\":[]}}", "20617795", 0);
		// int idOrdenRappi = (int)(Math.random()*10000 + 1);
		PedidoCtrl pedidoCtrl = new PedidoCtrl();
		try {

			System.out.print(pedidoCtrl.validarPedidoEncuesta(23, 1));

		} catch (Exception e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
		// pedidoCtrl.insertarPedidoRAPPI("{\"order_detail\":{\"discounts\":[{\"value\":0.0,\"description\":\"T
		// - 20% OFF SF PRIME - Rests ($9900 MOV)\",\"title\":\"T - 20% OFF SF PRIME -
		// Rests ($9900
		// MOV)\",\"product_id\":null,\"type\":\"service_fee\",\"raw_value\":20,\"value_type\":\"percentage\",\"max_value\":171000.0,\"includes_toppings\":false,\"percentage_by_rappi\":100.0,\"percentage_by_partners\":0.0,\"amount_by_rappi\":0.0,\"amount_by_partner\":0.0,\"discount_product_units\":0,\"discount_product_unit_value\":null,\"sku\":null}],\"order_id\":\""+
		// idOrdenRappi
		// +"\",\"cooking_time\":15,\"delivery_operation_type\":\"regular\",\"min_cooking_time\":15,\"max_cooking_time\":15,\"created_at\":\"2026-02-04
		// 19:42:45\",\"delivery_method\":\"pickup\",\"payment_method\":\"cc\",\"billing_information\":null,\"delivery_information\":{\"complementary_street_without_meter\":\"80
		// \",\"complete_main_street_number\":\"48
		// \",\"main_street_number_letter\":\"\",\"complementary_street_quadrant\":null,\"city\":\"Medellín\",\"meter\":\"68\",\"complete_address\":\"Calle
		// 48 # 80 68 Detalles adicionales opcional Apto 302 Nombre de edificio o lugar
		// opcional Edificio
		// Calima\",\"complementary_street_prefix\":null,\"complete_main_street\":\"Calle
		// 48
		// \",\"main_street_type\":\"Calle\",\"main_street_number_or_name\":\"48\",\"complementary_street_letter\":\"\",\"main_street_prefix_letter\":null,\"main_street_prefix\":null,\"complete_complementary_street\":\"80
		// 68
		// \",\"complementary_street_number\":\"80\",\"complementary_street_prefix_letter\":null,\"neighborhood\":null,\"complement\":\"Detalles
		// adicionales opcional Apto 302 Nombre de edificio o lugar opcional Edificio
		// Calima\",\"postal_code\":\"050035\",\"main_street_quadrant\":null},\"totals\":{\"total_products\":31000.0,\"total_discounts\":0.0,\"total_products_with_discount\":31000,\"total_products_without_discount\":31000,\"total_other_discounts\":0,\"total_order\":31000,\"total_to_pay\":0,\"discount_by_support\":0.0,\"total_discount_by_partner\":0.0,\"charges\":{\"shipping\":0},\"other_totals\":{\"total_rappi_credits\":10470,\"total_rappi_pay\":0,\"tip\":0}},\"items\":[{\"price\":31000,\"toppingId\":null,\"categoryDescription\":null,\"sku\":\"2135092189\",\"id\":\"2097865173\",\"name\":\"Pizza
		// Pepperoni Y Queso
		// Pequeña\",\"type\":\"product\",\"comments\":null,\"unit_price_with_discount\":31000,\"unit_price_without_discount\":31000,\"percentage_discount\":0,\"quantity\":1,\"toppingCategoryId\":null,\"subitems\":[{\"price\":0,\"toppingId\":\"15148553\",\"categoryDescription\":\"Elige
		// tu bebida\",\"sku\":\"1000000007\",\"id\":\"36092333\",\"name\":\"Sin
		// bebida\",\"type\":\"topping\",\"comments\":null,\"unit_price_with_discount\":0,\"unit_price_without_discount\":0,\"percentage_discount\":0,\"quantity\":1,\"toppingCategoryId\":\"15148553\",\"subitems\":[]}]}],\"delivery_discount\":{\"total_percentage_discount\":0.0,\"total_value_discount\":0.0}},\"customer\":null,\"store\":{\"internal_id\":\"900171989\",\"external_id\":\"900171989\",\"name\":\"Pizza
		// Americana Calasanz\"}}", "");
//		idOrdenRappi = (int)(Math.random()*10000 + 1);
//		PedidoCtrl.insertarPedidoRAPPI("{\"order_detail\":{\"discounts\":[{\"value\":4500.0,\"description\":\"Aprovecha envío GRATIS cerca a ti\",\"title\":\"DESCUENTOS CERCANOS\",\"product_id\":null,\"type\":\"free_shipping\",\"raw_value\":100,\"value_type\":\"percentage\",\"max_value\":171000.0,\"includes_toppings\":false,\"percentage_by_rappi\":100.0,\"percentage_by_partners\":0.0,\"\":4500.0,\"amount_by_partner\":0.0,\"discount_product_units\":0,\"discount_product_unit_value\":null,\"sku\":null}],\"order_id\":\""+idOrdenRappi+"\",\"cooking_time\":20,\"min_cooking_time\":14,\"max_cooking_time\":26,\"created_at\":\"2023-08-22 16:18:11\",\"delivery_method\":\"marketplace\",\"payment_method\":\"nequi\",\"billing_information\":null,\"delivery_information\":{\"complementary_street_without_meter\":\"43 A \",\"complete_main_street_number\":\"48 C SUR\",\"main_street_number_letter\":\"C\",\"complementary_street_quadrant\":null,\"city\":\"Envigado\",\"meter\":\"50\",\"complete_address\":\"CL 48 C SUR # 43 A 50\",\"complementary_street_prefix\":null,\"complete_main_street\":\"CL 48 C SUR\",\"main_street_type\":\"CL\",\"main_street_number_or_name\":\"48\",\"complementary_street_letter\":\"A\",\"main_street_prefix_letter\":null,\"main_street_prefix\":null,\"complete_complementary_street\":\"43 A 50\",\"complementary_street_number\":\"43\",\"complementary_street_prefix_letter\":null,\"neighborhood\":\"Primavera\",\"complement\":\"casa 170 cuidadela real\",\"postal_code\":\"055422\",\"main_street_quadrant\":\"SUR\"},\"totals\":{\"total_products\":46000.0,\"total_discounts\":4500.0,\"total_products_with_discount\":46000,\"total_products_without_discount\":46000,\"total_other_discounts\":0,\"total_order\":50500,\"total_to_pay\":0,\"discount_by_support\":0.0,\"total_discount_by_partner\":0.0,\"charges\":{\"shipping\":4500},\"other_totals\":{\"total_rappi_credits\":0,\"total_rappi_pay\":0,\"tip\":0}},\"items\":[{\"price\":46000,\"sku\":\"2135092234\",\"id\":\"2095543663\",\"name\":\"Pizza Hawaiana Extra Grande\",\"type\":\"product\",\"comments\":null,\"unit_price_with_discount\":46000,\"unit_price_without_discount\":46000,\"percentage_discount\":0,\"quantity\":1,\"subitems\":[{\"price\":3500,\"sku\":\"2135092232\",\"id\":\"21584967\",\"name\":\"Colombiana 1.5 l\",\"type\":\"topping\",\"comments\":null,\"unit_price_with_discount\":0,\"unit_price_without_discount\":0,\"percentage_discount\":0,\"quantity\":1,\"subitems\":[]}]}],\"delivery_discount\":{\"total_percentage_discount\":0.0,\"total_value_discount\":0.0}},\"customer\":{\"first_name\":\"Pablo\",\"last_name\":\"Hernández \",\"phone_number\":\"3238060575\",\"email\":\"integration@rappi.com\",\"document_type\":\"1\",\"document_number\":\"1020404113\"},\"store\":{\"internal_id\":\"900171988\",\"external_id\":\"900171988\",\"name\":\"Pizza Americana Envigado  (Solo maleta grande)\"}}", "");
//		int idOrdenDidi = (int)(Math.random()*10000 + 1);
//		PedidoCtrl.insertarPedidoDIDI("{\"app_id\":5764607613466051220,\"app_shop_id\":\"11\",\"type\":\"orderNew\",\"timestamp\":1692580650,\"data\":{\"order_id\":"+ idOrdenDidi +",\"order_info\":{\"order_id\":"+ idOrdenDidi +",\"status\":100,\"order_index\":938010,\"remark\":\"\",\"country\":\"CO\",\"city_id\":57010100,\"timezone\":\"America/Bogota\",\"pay_type\":2,\"pay_method\":2,\"pay_channel\":153,\"delivery_type\":1,\"delivery_eta\":0,\"expected_cook_eta\":0,\"expected_arrived_eta\":1692583124,\"create_time\":1692580650,\"pay_time\":1692580650,\"complete_time\":0,\"cancel_time\":0,\"shop_confirm_time\":0,\"price\":{\"order_price\":1900000,\"items_discount\":0,\"delivery_discount\":0,\"shop_paid_money\":0,\"refund_price\":0},\"shop\":{\"shop_id\":5764607772705162938,\"app_shop_id\":\"11\",\"shop_addr\":\"Calle 68 # 43 u2013 05 medellin, Medellu00edn, Antioquia, Colombia\",\"shop_name\":\"Pizza Americana - Manrique Piloto\",\"shop_phone\":[{\"calling_code\":57,\"phone\":6044444553,\"type\":\"1\"}]},\"receive_address\":{\"uid\":0,\"name\":\"privacy protection\",\"first_name\":\"privacy protection\",\"last_name\":\"\",\"calling_code\":\"+57\",\"phone\":\"310***3910\",\"city\":\"Medellu00edn\",\"country_code\":\"CO\",\"poi_address\":\"privacy protection\",\"house_number\":\"privacy protection\",\"poi_lat\":6,\"poi_lng\":-76,\"coordinate_type\":\"wgs84\",\"poi_display_name\":\"privacy protection\"},\"order_items\":[{\"app_item_id\":\"\",\"app_external_id\":\"\",\"name\":\"Pizzeta por Mitades\",\"total_price\":1900000,\"sku_price\":1900000,\"amount\":1,\"remark\":\"\",\"sub_item_list\":[{\"app_item_id\":\"\",\"app_external_id\":\"\",\"name\":\"Manzana 400ml\",\"total_price\":0,\"sku_price\":0,\"amount\":1,\"app_content_id\":\"\",\"content_app_external_id\":\"\",\"sub_item_list\":[]},{\"app_item_id\":\"\",\"app_external_id\":\"\",\"name\":\"Americana\",\"total_price\":0,\"sku_price\":0,\"amount\":1,\"app_content_id\":\"\",\"content_app_external_id\":\"\",\"sub_item_list\":[]},{\"app_item_id\":\"\",\"app_external_id\":\"\",\"name\":\"Hawaiana\",\"total_price\":0,\"sku_price\":0,\"amount\":1,\"app_content_id\":\"\",\"content_app_external_id\":\"\",\"sub_item_list\":[]}],\"promo_type\":0,\"real_price\":1900000,\"promotion_detail\":{\"promo_type\":0,\"promo_discount\":0,\"shop_subside_price\":0}}]}}}", "revisar");
//		idOrdenDidi = (int)(Math.random()*10000 + 1);
//		PedidoCtrl.insertarPedidoDIDI("{\"app_id\":5764607613466051220,\"app_shop_id\":\"11\",\"type\":\"orderNew\",\"timestamp\":1692580650,\"data\":{\"order_id\":"+ idOrdenDidi +",\"order_info\":{\"order_id\":"+ idOrdenDidi +",\"status\":100,\"order_index\":938010,\"remark\":\"\",\"country\":\"CO\",\"city_id\":57010100,\"timezone\":\"America/Bogota\",\"pay_type\":2,\"pay_method\":2,\"pay_channel\":153,\"delivery_type\":1,\"delivery_eta\":0,\"expected_cook_eta\":0,\"expected_arrived_eta\":1692583124,\"create_time\":1692580650,\"pay_time\":1692580650,\"complete_time\":0,\"cancel_time\":0,\"shop_confirm_time\":0,\"price\":{\"order_price\":1900000,\"items_discount\":0,\"delivery_discount\":0,\"shop_paid_money\":0,\"refund_price\":0},\"shop\":{\"shop_id\":5764607772705162938,\"app_shop_id\":\"11\",\"shop_addr\":\"Calle 68 # 43 u2013 05 medellin, Medellu00edn, Antioquia, Colombia\",\"shop_name\":\"Pizza Americana - Manrique Piloto\",\"shop_phone\":[{\"calling_code\":57,\"phone\":6044444553,\"type\":\"1\"}]},\"receive_address\":{\"uid\":0,\"name\":\"privacy protection\",\"first_name\":\"privacy protection\",\"last_name\":\"\",\"calling_code\":\"+57\",\"phone\":\"310***3910\",\"city\":\"Medellu00edn\",\"country_code\":\"CO\",\"poi_address\":\"privacy protection\",\"house_number\":\"privacy protection\",\"poi_lat\":6,\"poi_lng\":-76,\"coordinate_type\":\"wgs84\",\"poi_display_name\":\"privacy protection\"},\"order_items\":[{\"app_item_id\":\"\",\"app_external_id\":\"\",\"name\":\"Pizzeta por Mitades\",\"total_price\":1900000,\"sku_price\":1900000,\"amount\":1,\"remark\":\"\",\"sub_item_list\":[{\"app_item_id\":\"\",\"app_external_id\":\"\",\"name\":\"Manzana 400ml\",\"total_price\":200000,\"sku_price\":0,\"amount\":1,\"app_content_id\":\"\",\"content_app_external_id\":\"\",\"sub_item_list\":[]},{\"app_item_id\":\"\",\"app_external_id\":\"\",\"name\":\"Americana\",\"total_price\":0,\"sku_price\":0,\"amount\":1,\"app_content_id\":\"\",\"content_app_external_id\":\"\",\"sub_item_list\":[]},{\"app_item_id\":\"\",\"app_external_id\":\"\",\"name\":\"Hawaiana\",\"total_price\":0,\"sku_price\":0,\"amount\":1,\"app_content_id\":\"\",\"content_app_external_id\":\"\",\"sub_item_list\":[]}],\"promo_type\":0,\"real_price\":1900000,\"promotion_detail\":{\"promo_type\":0,\"promo_discount\":0,\"shop_subside_price\":0}}]}}}", "revisar");

		// OTROS TEMAS DE PRUEBAS
		// limpiarLeadCRM("27579239");
		// procesarEncuestaGenerica(null,null);
		// PedidoCtrl.consultarCoberturaCRMBOT("leads%5Bstatus%5D%5B0%5D%5Bid%5D=20424793&leads%5Bstatus%5D%5B0%5D%5Bstatus_id%5D=58822804&leads%5Bstatus%5D%5B0%5D%5Bpipeline_id%5D=5421266&leads%5Bstatus%5D%5B0%5D%5Bold_status_id%5D=58812344&leads%5Bstatus%5D%5B0%5D%5Bold_pipeline_id%5D=5421266&account%5Bid%5D=29918165&account%5Bsubdomain%5D=pizzaamericana",
		// "HTTP Authorization header: No authorization header");
		// PedidoCtrl.obtenerMensajePedidoBOTCRM("3003861204");
		// PedidoCtrl.capturarEventoPagoWompi("{\"event\":\"transaction.updated\",\"data\":{\"transaction\":{\"id\":\"17415-1690508372-39946\",\"created_at\":\"2023-07-28T01:39:32.482Z\",\"finalized_at\":\"2023-07-28T02:24:43.627Z\",\"amount_in_cents\":4100000,\"reference\":\"o7uauu_1690508299_xwdlTld0Y\",\"customer_email\":\"erikazapata7193@gmail.com\",\"currency\":\"COP\",\"payment_method_type\":\"NEQUI\",\"payment_method\":{\"type\":\"NEQUI\",\"extra\":{\"is_three_ds\":false,\"transaction_id\":\"350-123-200774-1690508373TD3e\",\"external_identifier\":\"1690508373TD3e\",\"nequi_transaction_id\":\"350-123-200774-1690508373TD3e\"},\"phone_number\":\"3012630615\"},\"status\":\"APPROVED\",\"status_message\":\"La
		// transacción
		// caducó\",\"shipping_address\":null,\"redirect_url\":\"https://pizzaamericana.co\",\"payment_source_id\":null,\"payment_link_id\":\"o7uauu\",\"customer_data\":{\"full_name\":\"Erika
		// Zapata
		// \",\"phone_number\":\"+573012630615\"},\"billing_data\":null}},\"sent_at\":\"2023-07-28T02:24:43.676Z\",\"timestamp\":1690511083,\"signature\":{\"checksum\":\"e9575a0dfbb7ded7b8bf30e028458fcf459e2426e4624259a1b7f700b2776527\",\"properties\":[\"transaction.id\",\"transaction.status\",\"transaction.amount_in_cents\"]},\"environment\":\"prod\"}");
		// PedidoCtrl.procesarPedidoBOTCRM("{\"id\":26514227,\"name\":\"Lead
		// #26514227\",\"price\":0,\"responsible_user_id\":7785881,\"group_id\":0,\"status_id\":58812344,\"pipeline_id\":5421266,\"loss_reason_id\":null,\"created_by\":0,\"updated_by\":0,\"created_at\":1744142803,\"updated_at\":1744143065,\"closed_at\":null,\"closest_task_at\":null,\"is_deleted\":false,\"custom_fields_values\":[{\"field_id\":861855,\"field_name\":\"Nombre
		// del
		// combo\",\"field_code\":null,\"field_type\":\"text\",\"values\":[{\"value\":\"Extragrande
		// (12
		// porciones)\"}],\"is_computed\":false},{\"field_id\":862081,\"field_name\":\"Detalles\",\"field_code\":null,\"field_type\":\"text\",\"values\":[{\"value\":\"Una
		// sola
		// especialidad\"}],\"is_computed\":false},{\"field_id\":857712,\"field_name\":\"Sabor
		// 1\",\"field_code\":null,\"field_type\":\"text\",\"values\":[{\"value\":\"Hawaiana\"}],\"is_computed\":false},{\"field_id\":861771,\"field_name\":\"Adicion\",\"field_code\":null,\"field_type\":\"text\",\"values\":[{\"value\":\"Adiciones
		// de Extragrande
		// Tocineta\"}],\"is_computed\":false},{\"field_id\":861775,\"field_name\":\"Bebida\",\"field_code\":null,\"field_type\":\"text\",\"values\":[{\"value\":\"Coca
		// Cola\"}],\"is_computed\":false},{\"field_id\":868055,\"field_name\":\"Nombre
		// del combo
		// #2\",\"field_code\":null,\"field_type\":\"text\",\"values\":[{\"value\":\"Pizzeta
		// (4
		// porciones)\"}],\"is_computed\":false},{\"field_id\":868057,\"field_name\":\"Detalles
		// #2\",\"field_code\":null,\"field_type\":\"text\",\"values\":[{\"value\":\"Pizza
		// Mitad y
		// Mitad\"}],\"is_computed\":false},{\"field_id\":868059,\"field_name\":\"sabor
		// 1
		// #2\",\"field_code\":null,\"field_type\":\"text\",\"values\":[{\"value\":\"Vegetariana\"}],\"is_computed\":false},{\"field_id\":868061,\"field_name\":\"sabor
		// 2
		// #2\",\"field_code\":null,\"field_type\":\"text\",\"values\":[{\"value\":\"Mexicana\"}],\"is_computed\":false},{\"field_id\":868065,\"field_name\":\"Bebida
		// #2\",\"field_code\":null,\"field_type\":\"text\",\"values\":[{\"value\":\"Coca
		// Cola\"}],\"is_computed\":false},{\"field_id\":867749,\"field_name\":\"Condimentos\",\"field_code\":null,\"field_type\":\"text\",\"values\":[{\"value\":\"sal
		// de
		// ajo\"}],\"is_computed\":false},{\"field_id\":861773,\"field_name\":\"Acompañamiento\",\"field_code\":null,\"field_type\":\"text\",\"values\":[{\"value\":\"Madurito\"}],\"is_computed\":false},{\"field_id\":862087,\"field_name\":\"nombre
		// cliente\",\"field_code\":null,\"field_type\":\"text\",\"values\":[{\"value\":\"Sebas\"}],\"is_computed\":false},{\"field_id\":865679,\"field_name\":\"TIPO
		// DE
		// CLIENTE\",\"field_code\":null,\"field_type\":\"text\",\"values\":[{\"value\":\"INFORMACION\"}],\"is_computed\":false},{\"field_id\":862089,\"field_name\":\"numero
		// de
		// teléfono\",\"field_code\":null,\"field_type\":\"text\",\"values\":[{\"value\":\"3185020068\"}],\"is_computed\":false},{\"field_id\":862091,\"field_name\":\"correo
		// electrónico\",\"field_code\":null,\"field_type\":\"text\",\"values\":[{\"value\":\"Sbotero0601@gmail.com\"}],\"is_computed\":false},{\"field_id\":858274,\"field_name\":\"Dirección
		// de
		// envío\",\"field_code\":null,\"field_type\":\"text\",\"values\":[{\"value\":\"Calle
		// 63a # 47
		// -27\"}],\"is_computed\":false},{\"field_id\":863427,\"field_name\":\"Municipio\",\"field_code\":null,\"field_type\":\"text\",\"values\":[{\"value\":\"Medellin\"}],\"is_computed\":false},{\"field_id\":858276,\"field_name\":\"Barrio\",\"field_code\":null,\"field_type\":\"text\",\"values\":[{\"value\":\"Prado
		// centro\"}],\"is_computed\":false},{\"field_id\":866919,\"field_name\":\"Referencia\",\"field_code\":null,\"field_type\":\"text\",\"values\":[{\"value\":\"Casa
		// blanca\"}],\"is_computed\":false},{\"field_id\":870325,\"field_name\":\"ESTADO
		// TIENDA\",\"field_code\":null,\"field_type\":\"text\",\"values\":[{\"value\":\"SIN
		// VALIDAR\"}],\"is_computed\":false}],\"score\":null,\"account_id\":29918165,\"labor_cost\":null,\"is_price_computed\":true,\"_links\":{\"self\":{\"href\":\"https://pizzaamericana.kommo.com/api/v4/leads/26514227?page=1&limit=250\"}},\"_embedded\":{\"tags\":[],\"companies\":[]}}",
		// "26514227", 0);
		// PedidoCtrl.consultarPedidoCRMBOT("leads%5Bstatus%5D%5B0%5D%5Bid%5D=20017019&leads%5Bstatus%5D%5B0%5D%5Bstatus_id%5D=53955335&leads%5Bstatus%5D%5B0%5D%5Bpipeline_id%5D=5064734&leads%5Bstatus%5D%5B0%5D%5Bold_status_id%5D=142&leads%5Bstatus%5D%5B0%5D%5Bold_pipeline_id%5D=5064734&account%5Bid%5D=29918165&account%5Bsubdomain%5D=pizzaamericana","prueba");
		// PedidoCtrl.limpiarLeadCRMBOT("leads%5Bstatus%5D%5B0%5D%5Bid%5D=19895821&leads%5Bstatus%5D%5B0%5D%5Bstatus_id%5D=47301113&leads%5Bstatus%5D%5B0%5D%5Bpipeline_id%5D=5010344&leads%5Bstatus%5D%5B0%5D%5Bold_status_id%5D=53365371&leads%5Bstatus%5D%5B0%5D%5Bold_pipeline_id%5D=5010344&account%5Bid%5D=29918165&account%5Bsubdomain%5D=pizzaamericana",
		// "");
		// PedidoCtrl.procesarPQRSBOTCRM("{\"id\":20780873,\"name\":\"Lead
		// #20780873\",\"price\":0,\"responsible_user_id\":7785881,\"group_id\":0,\"status_id\":58728028,\"pipeline_id\":5421266,\"loss_reason_id\":null,\"created_by\":0,\"updated_by\":0,\"created_at\":1694391557,\"updated_at\":1694391802,\"closed_at\":null,\"closest_task_at\":null,\"is_deleted\":false,\"custom_fields_values\":[{\"field_id\":862681,\"field_name\":\"Tipo
		// de
		// atención\",\"field_code\":null,\"field_type\":\"text\",\"values\":[{\"value\":\"Punto
		// de venta\"}]},{\"field_id\":862683,\"field_name\":\"punto de venta
		// pqrs\",\"field_code\":null,\"field_type\":\"text\",\"values\":[{\"value\":\"Envigado\"}]},{\"field_id\":862673,\"field_name\":\"Nombre
		// cliente
		// PQRS\",\"field_code\":null,\"field_type\":\"text\",\"values\":[{\"value\":\"Arley
		// Eduardo Palacio Cardona\"}]},{\"field_id\":862675,\"field_name\":\"Teléfono
		// cliente
		// PQRS\",\"field_code\":null,\"field_type\":\"text\",\"values\":[{\"value\":\"312
		// 7038619\"}]},{\"field_id\":862677,\"field_name\":\"descripción del
		// problema\",\"field_code\":null,\"field_type\":\"textarea\",\"values\":[{\"value\":\"Pedí
		// unos palitos con queso y arequipe y no me enviaron el
		// arequipe\"}]}],\"score\":null,\"account_id\":29918165,\"labor_cost\":null,\"_links\":{\"self\":{\"href\":\"https://pizzaamericana.kommo.com/api/v4/leads/20780873?page=1&limit=250\"}},\"_embedded\":{\"tags\":[],\"companies\":[]}}",
		// "20780873", 0);
		// PedidoCtrl.envioCorreoTarjetaRegalo();
	}

	/**
	 * MAIN PARA PROBAR LA CREACIÓN DE UN PEDIDO DE RAPPI
	 * 
	 * @param args
	 * @throws IOException
	 */
//	public static void main(String args[]) throws IOException
//	{
//		PedidoCtrl PedidoCtrl = new PedidoCtrl();
//		//PedidoCtrl.aceptarPedidoIntegracionRAPPI(357382552);
//		PedidoCtrl.insertarPedidoRAPPI("{"order_detail":{"discounts":[{"value":4500.0,"description":null,"title":null,"product_id":null,"type":"prime_discount_shipping","raw_value":0.0,"value_type":"percentage","max_value":null,"includes_toppings":false,"percentage_by_rappi":100,"percentage_by_partners":0,"amount_by_rappi":4500.0,"amount_by_partner":0.0,"discount_product_units":0,"discount_product_unit_value":null,"sku":null}],"order_id":"2155573457","cooking_time":20,"min_cooking_time":14,"max_cooking_time":26,"created_at":"2023-08-14 18:56:42","delivery_method":"marketplace","payment_method":"cc","billing_information":null,"delivery_information":{"complementary_street_without_meter":"74 ","complete_main_street_number":"31 ","main_street_number_letter":"","complementary_street_quadrant":null,"city":"Medellín","meter":"19","complete_address":"Calle 31 # 74 19","complementary_street_prefix":null,"complete_main_street":"Calle 31 ","main_street_type":"Calle","main_street_number_or_name":"31","complementary_street_letter":"","main_street_prefix_letter":null,"main_street_prefix":null,"complete_complementary_street":"74 19","complementary_street_number":"74","complementary_street_prefix_letter":null,"neighborhood":"Belén","complement":"","postal_code":"050030","main_street_quadrant":null},"totals":{"total_products":35000.0,"total_discounts":4500.0,"total_products_with_discount":35000,"total_products_without_discount":35000,"total_other_discounts":0,"total_order":39500,"total_to_pay":0,"discount_by_support":0.0,"total_discount_by_partner":0.0,"charges":{"shipping":4500},"other_totals":{"total_rappi_credits":0,"total_rappi_pay":0,"tip":0}},"items":[{"price":35000,"sku":"2135092188","id":"2095543677","name":"Pizza Americana Mediana","type":"product","comments":null,"unit_price_with_discount":35000,"unit_price_without_discount":35000,"percentage_discount":0,"quantity":1,"subitems":[{"price":0,"sku":"2135092185","id":"21585022","name":"Manzana 1.5 l","type":"topping","comments":null,"unit_price_with_discount":0,"unit_price_without_discount":0,"percentage_discount":0,"quantity":1,"subitems":[]}]}],"delivery_discount":{"total_percentage_discount":0.0,"total_value_discount":0.0}},"customer":{"first_name":"Alejandro","last_name":"Arbeláez","phone_number":"3054316759","email":"integration@rappi.com","document_type":"1","document_number":"1017270642"},"store":{"internal_id":"900171987","external_id":"900171987","name":"Pizza Americana La América"}}", "PRUEBA");
//	}

	public String insertarSolicitudFacturaImagen(SolicitudFacturaImagenes solicitud) {
		int idImagen = SolicitudFacturaImagenesDAO.insertarSolicitudFacturaImagen(solicitud);
		JSONObject resultadoJSON = new JSONObject();
		resultadoJSON.put("idimagen", idImagen);
		return (resultadoJSON.toJSONString());
	}

	public String procesarSolicitudFactura(int idSolicitud) {
		SolicitudFacturaDAO.procesarSolicitudFactura(idSolicitud);
		JSONObject resultadoJSON = new JSONObject();
		resultadoJSON.put("respuesta", "exitoso");
		return (resultadoJSON.toJSONString());
	}

	public String consultarSolicitudFacturaImagenes(int idSolicitud) {
		ArrayList<String> imagenes = SolicitudFacturaImagenesDAO.consultarSolicitudFacturaImagenes(idSolicitud);
		JSONArray resultadoJSON = new JSONArray();
		for (int i = 0; i < imagenes.size(); i++) {
			JSONObject cadaImagen = new JSONObject();
			String imagen = (String) imagenes.get(i);
			cadaImagen.put("rutaimagen", imagen);
			resultadoJSON.add(cadaImagen);

		}
		return (resultadoJSON.toJSONString());
	}

	public String consultarEstadosPedidoTienda(int idTienda) {
		String respuesta = "";
		// Realizamos la invocación mediante el uso de HTTPCLIENT
		HttpClient client = utilidadesCC.ClientesHttp.apache();
		// Recuperamos la tienda que requerimos trabajar con el servicio
		Tienda tienda = TiendaDAO.obtenerTienda(idTienda);
		if (tienda != null) {
			// Realizar invocación de servicio en tienda
			String rutaURL = tienda.getUrl() + "ConsultarEstadosPedidoTienda?dsnodbc=" + tienda.getDsnTienda() + "&pos="
					+ tienda.getPos();
			HttpGet request = new HttpGet(rutaURL);
			try {
				// Se realiza la ejecución del servicio de finalizar pedido
				HttpResponse responseFinPed = client.execute(request);
				try {
					if (responseFinPed.getEntity() != null) {
						respuesta = EntityUtils.toString(responseFinPed.getEntity(), StandardCharsets.UTF_8);
					}
				} finally {
					EntityUtils.consumeQuietly(responseFinPed.getEntity());
				}
				System.out.println(respuesta);
			} catch (Exception e) {
				System.out.println(e.toString());
			}
		}
		if (respuesta.equals(new String(""))) {
			JSONObject resultado = new JSONObject();
			resultado.put("resultado", "error");
			resultado.put("tipo_error", "error servicio tienda");
		}
		return (respuesta);
	}

	public String obtenerEgresosServicio(int idTienda, String fecha) {
		String respuesta = "";
		// Realizamos la invocación mediante el uso de HTTPCLIENT
		HttpClient client = utilidadesCC.ClientesHttp.apache();
		// Recuperamos la tienda que requerimos trabajar con el servicio
		Tienda tienda = TiendaDAO.obtenerTienda(idTienda);
		if (tienda != null) {
			// Realizar invocación de servicio en tienda
			String rutaURL = tienda.getUrl() + "ObtenerEgresosServicio?fecha=" + fecha;
			HttpGet request = new HttpGet(rutaURL);
			try {
				// Se realiza la ejecución del servicio de finalizar pedido
				HttpResponse responseFinPed = client.execute(request);
				try {
					if (responseFinPed.getEntity() != null) {
						respuesta = EntityUtils.toString(responseFinPed.getEntity(), StandardCharsets.UTF_8);
					}
				} finally {
					EntityUtils.consumeQuietly(responseFinPed.getEntity());
				}
				System.out.println(respuesta);
			} catch (Exception e) {
				System.out.println(e.toString());
			}
		}
		if (respuesta.equals(new String(""))) {
			JSONObject resultado = new JSONObject();
			resultado.put("resultado", "error");
			resultado.put("tipo_error", "error servicio tienda");
		}
		return (respuesta);
	}

	public String consultaResumidaEstadoTienda(int idTienda, String fecha) {
		String respuesta = "";
		// Realizamos la invocación mediante el uso de HTTPCLIENT
		HttpClient client = utilidadesCC.ClientesHttp.apache();
		// Recuperamos la tienda que requerimos trabajar con el servicio
		Tienda tienda = TiendaDAO.obtenerTienda(idTienda);
		if (tienda != null) {
			// Realizar invocación de servicio en tienda
			String rutaURL = tienda.getUrl() + "ConsultaResumidaEstadoTienda?fecha=" + fecha;
			HttpGet request = new HttpGet(rutaURL);
			try {
				// Se realiza la ejecución del servicio de finalizar pedido
				HttpResponse responseFinPed = client.execute(request);
				try {
					if (responseFinPed.getEntity() != null) {
						respuesta = EntityUtils.toString(responseFinPed.getEntity(), StandardCharsets.UTF_8);
					}
				} finally {
					EntityUtils.consumeQuietly(responseFinPed.getEntity());
				}
				System.out.println(respuesta);
			} catch (Exception e) {
				System.out.println(e.toString());
			}
		}
		if (respuesta.equals(new String(""))) {
			JSONObject resultado = new JSONObject();
			resultado.put("resultado", "error");
			resultado.put("tipo_error", "error servicio tienda");
		}
		return (respuesta);
	}

	public String aprobarEgresoServicio(int idTienda, int idEgreso) {
		String respuesta = "";
		// Realizamos la invocación mediante el uso de HTTPCLIENT
		HttpClient client = utilidadesCC.ClientesHttp.apache();
		// Recuperamos la tienda que requerimos trabajar con el servicio
		Tienda tienda = TiendaDAO.obtenerTienda(idTienda);
		if (tienda != null) {
			// Realizar invocación de servicio en tienda
			String rutaURL = tienda.getUrl() + "AprobarEgresoServicio?idegreso=" + idEgreso;
			HttpGet request = new HttpGet(rutaURL);
			try {
				// Se realiza la ejecución del servicio de finalizar pedido
				HttpResponse responseFinPed = client.execute(request);
				try {
					if (responseFinPed.getEntity() != null) {
						respuesta = EntityUtils.toString(responseFinPed.getEntity(), StandardCharsets.UTF_8);
					}
				} finally {
					EntityUtils.consumeQuietly(responseFinPed.getEntity());
				}
				System.out.println(respuesta);
			} catch (Exception e) {
				System.out.println(e.toString());
			}
		}
		if (respuesta.equals(new String(""))) {
			JSONObject resultado = new JSONObject();
			resultado.put("resultado", "error");
			resultado.put("tipo_error", "error servicio tienda");
		}
		return (respuesta);
	}

	/**
	 * Método que se encarga de realizar la actualización cada semana del token de
	 * actualización para la plataformad de RAPPI
	 * 
	 * @param plataforma
	 * @throws IOException
	 */
	public void actualizarTokenIntegracionRAPPI(String plataforma) throws IOException {
		IntegracionCRM intCRM = IntegracionCRMDAO.obtenerInformacionIntegracion(plataforma);
		String strBody = "{\"client_id\": \"" + intCRM.getClientID() + "\",\n" + "\"client_secret\": \""
				+ intCRM.getFreshToken() + "\",\n"
				+ "  \"audience\": \"https://services.rappi.com/api/v2/restaurants-integrations-public-api\",\n"
				+ "  \"grant_type\": \"client_credentials\"}";
		OkHttpClient client = utilidadesCC.ClientesHttp.ok();
		okhttp3.MediaType mediaType = okhttp3.MediaType.parse("application/json");
		RequestBody body = RequestBody.create(mediaType, strBody);
		Request request = new Request.Builder().url("https://rests-integrations.auth0.com/oauth/token").post(body)
				.build();
		try {
			okhttp3.Response response = client.newCall(request).execute();
			String respuestaJSON = response.body().string();
			System.out.println("1 " + response.toString());
			System.out.println("2 " + response.body().toString());
			JSONParser parser = new JSONParser();
			Object objParser = parser.parse(respuestaJSON);
			JSONObject jsonGeneral = (JSONObject) objParser;
			String accessToken = (String) jsonGeneral.get("access_token").toString();
			IntegracionCRMDAO.actualizarTokenIntegracionCRM(plataforma, accessToken, intCRM.getFreshToken());
		} catch (Exception e) {
			System.out.println(e.toString());
		}
	}

	/**
	 * Método construido para el propósito de descomponer el JSON con la información
	 * del pedido de RAPPI
	 * 
	 * @param stringJSON
	 * @param idLog
	 * @return
	 */
	public String insertarPedidoRAPPI(String stringJSON, int idLog) {
		String log = "";
		int idPedidoCreado = 0;
		long idOrdenComercio = 0;
		// Variable que le asignará un id único al pedido de tienda virtual que llega
		int idInterno = 0;
		// Variable donde almacenaremos el idCliente
		int idCliente = 0;
		// Variable para almacenar el precio total
		long valorTotal = 0;
		double valorTotalFinalizar = 0;
		long valorTotalContact = 0;
		String estadoPedido = "";
		boolean esProgramado = false;
		// Variable donde se almacenará la hora de programado del pedido con S o N y la
		// hora de programado
		// Inicializamos ambas variables con los valores
		String programado = "N";
		String horaProgramado = "AHORA";
		String pedidoProgramado = "N";
		// Variable donde almacenaremos el tipoPedido
		String tipoPedido = "";
		int idTipoPedido = 1;
		// Formamos la fecha del pedido que podrá cambiar si el pedido es posfechado
		Date fechaPedido = new Date();
		DateFormat formatoFinal = new SimpleDateFormat("dd/MM/yyyy");
		String strFechaFinal = formatoFinal.format(fechaPedido);
		double propina = 0;
		double rappiCreditos = 0;
		double rappiPay = 0;
		double tarifaServicio = 0;
		String marketPlace = "S";
		ArrayList<ProductoIncluido> productosIncluidos = PedidoDAO.obtenerProductosIncluidos();
		// Comenzaremos a parsear el JSON que nos llego
		JSONParser parser = new JSONParser();
		try {
			// Realizamos el parseo del primer nivel del JSON
			Object objParser = parser.parse(stringJSON);
			JSONObject jsonGeneral = (JSONObject) objParser;
			// Descomponemos la información en order_detail,customer,store
			String orderDetailJSON = (String) jsonGeneral.get("order_detail").toString();
			// Vemos error de cliente que viene vacío
			String customerJSON = "";

			try
			{
				customerJSON = (String)jsonGeneral.get("customer").toString();
			}catch(Exception e)
			{
				customerJSON ="{\"first_name\":\"CLIENTE RAPPI\",\"last_name\":\"-\",\"phone_number\":\"3225556677\",\"email\":\"integration@rappi.com\",\"document_type\":\"1\",\"document_number\":\"999999\"}";

			}
			String storeJSON = (String) jsonGeneral.get("store").toString();
			Object objParserOrderDetail = parser.parse(orderDetailJSON);
			JSONObject jsonOrder = (JSONObject) objParserOrderDetail;

			//Comenzamos a extraer la informacion que allí viene
			idOrdenComercio = Long.parseLong(jsonOrder.get("order_id").toString());
			String identificadorPedido = Long.toString(idOrdenComercio);
			if(identificadorPedido.length() >= 4)
			{
				identificadorPedido = identificadorPedido.substring(identificadorPedido.length()-4);
			}
			//Incluiremos validación para que no cree pedidos dobles

			boolean yaExisteOrden = PedidoDAO.consultarExistenciaOrdenRappi(idOrdenComercio);
			if (yaExisteOrden) {
				Correo correo = new Correo();
				CorreoElectronico infoCorreo = ControladorEnvioCorreo.recuperarCorreo("CUENTACORREOERROR",
						"CLAVECORREOERROR");
				ArrayList correos = new ArrayList();
				correo.setAsunto("Rappi error creando pedido duplicado rappi  " + idOrdenComercio);
				String correoEle = "jubote1@gmail.com";
				correos.add(correoEle);
				correos.add("lidercontactcenter@pizzaamericana.com.co");
				correo.setContrasena(infoCorreo.getClaveCorreo());
				correo.setUsuarioCorreo(infoCorreo.getCuentaCorreo());
				correo.setMensaje(
						" Se tiene un problema creando el pedido duplicado de RAPPI número  " + idOrdenComercio);
				ControladorEnvioCorreo contro = new ControladorEnvioCorreo(correo, correos);
				contro.enviarCorreo();
				return ("");
			}

			tipoPedido = (String) jsonOrder.get("delivery_method");
			if (tipoPedido.equals(new String("marketplace"))) {
				idTipoPedido = 1;

				marketPlace = "S";
			}else if(tipoPedido.equals(new String("delivery")))
			{
				idTipoPedido = 1;
				marketPlace = "N";
			}else if(tipoPedido.equals(new String("pickup")))
			{

				idTipoPedido = 2;
				marketPlace = "N";
				log = log + " " + "El pedido de RAPPI no llego para ser llevado por nosotros, por favor revisar.";
			}

			
			//Obtenemos el valor de la propina y la tarifa de servicio
			JSONObject jsonTotals  = (JSONObject)jsonOrder.get("totals");
			JSONObject jsonCharges  = (JSONObject)jsonTotals.get("charges");
			try
			{
				tarifaServicio = (double)jsonCharges.get("service_fee");
			}catch(Exception e)
			{
				try
				{
					if(marketPlace.equals("S"))
					{
						tarifaServicio = ((Long)jsonCharges.get("service_fee")).doubleValue();
					}else
					{
						tarifaServicio = 0;
					}
					
				}catch(Exception e1)
				{
					tarifaServicio = 0;
				}
			}
			JSONObject jsonOtherTotals  = (JSONObject)jsonTotals.get("other_totals");
			try
			{
				propina = (double)jsonOtherTotals.get("tip");
			}catch(Exception e)
			{
				try
				{
					if(marketPlace.equals("S"))
					{
						propina = ((Long)jsonOtherTotals.get("tip")).doubleValue();
					}else
					{
						propina = 0;
					}
					
				}catch(Exception e1)
				{

					propina = 0;
				}
			}
			try {
				rappiCreditos = (double) jsonOtherTotals.get("total_rappi_credits");
			} catch (Exception e) {
				try {
					rappiCreditos = ((Long) jsonOtherTotals.get("total_rappi_credits")).doubleValue();
				} catch (Exception e1) {
					rappiCreditos = 0;
				}
			}
			try {
				rappiPay = (double) jsonOtherTotals.get("total_rappi_pay");
			} catch (Exception e) {
				try {
					rappiPay = ((Long) jsonOtherTotals.get("total_rappi_pay")).doubleValue();
				} catch (Exception e1) {
					rappiPay = 0;
				}
			}

			// Trabajamos con la extracción y homologación de la forma de pago
			String formPago = (String) jsonOrder.get("payment_method");
			// Realizamos la homologación de la formad de pago
			ParametrosCtrl parCtrl = new ParametrosCtrl();

			//Colocamos control de la forma de pago cuando el pedido es full service se tiene una lógica diferente
			int idFormaPago;
			if(marketPlace.equals(new String("S")))
			{
				idFormaPago = parCtrl.realizarHomologacionFormaPagoTiendaVirtual(formPago);
			}else
			{
				idFormaPago = 3;
			}
			
			if(idFormaPago == 0)
			{

				idFormaPago = 3;
				log = log + " " + "No se pudo homologar la forma de pago fue puesto en PAGO-ONLINE, por favor revisar.";
			}
			// Procesamos la información de Ubicación del domicilio
			JSONObject jsonDelivInf = (JSONObject) jsonOrder.get("delivery_information");
			// Tendremos un trato diferencial para la dirección
			String dirRes = "";
			String ciudad = "";
			String dirAdicional = "";
			String complementoDir = "";
			try {
				dirRes = (String) jsonDelivInf.get("complete_address");
				if (dirRes == null) {
					// Se deberá probar a armar la dirección manualmente
					dirRes = "";
					dirRes = (String) jsonDelivInf.get("complete_main_street_number") + " "
							+ (String) jsonDelivInf.get("complete_complementary_street");
				}
				dirRes = dirRes.replaceAll("'", " ");
				String filtroEmoticones = "[^\\p{L}\\p{M}\\p{N}\\p{P}\\p{Z}\\p{Cf}\\p{Cs}\\s]";
				dirRes = dirRes.replaceAll(filtroEmoticones, "");
			} catch (Exception e) {
				dirRes = "";
			}

			if(dirRes.equals(new String("")))
			{
				dirRes = identificadorPedido;
			}
			//Trabajamos sobre la ciudad
			try
			{
				ciudad = (String)jsonDelivInf.get("city");

				ciudad = ciudad.replaceAll("'", " ");
				String filtroEmoticones = "[^\\p{L}\\p{M}\\p{N}\\p{P}\\p{Z}\\p{Cf}\\p{Cs}\\s]";
				ciudad = ciudad.replaceAll(filtroEmoticones, "");
				if (ciudad == null) {
					ciudad = "";
				}
			} catch (Exception e) {
				ciudad = "";
			}
			// Trabajamos sobre la info adicional
			try {
				dirAdicional = (String) jsonDelivInf.get("neighborhood");
				if (dirAdicional == null) {
					dirAdicional = "";
				}
				dirAdicional = dirAdicional.replaceAll("'", " ");
				String filtroEmoticones = "[^\\p{L}\\p{M}\\p{N}\\p{P}\\p{Z}\\p{Cf}\\p{Cs}\\s]";
				dirAdicional = dirAdicional.replaceAll(filtroEmoticones, "");
			} catch (Exception e) {
				dirAdicional = "";
			}
			// Trabajamos sobre el complemento de la dirección
			try {
				complementoDir = (String) jsonDelivInf.get("complement");
				if (complementoDir == null) {
					complementoDir = "";
				}
				complementoDir = complementoDir.replaceAll("'", " ");
				String filtroEmoticones = "[^\\p{L}\\p{M}\\p{N}\\p{P}\\p{Z}\\p{Cf}\\p{Cs}\\s]";
				complementoDir = complementoDir.replaceAll(filtroEmoticones, "");
			} catch (Exception e) {
				complementoDir = "";
			}
			// Juntamos lo que se tenga en dirAdicional
			dirAdicional = dirAdicional + " " + complementoDir;
			if (dirAdicional.length() > 200) {
				dirAdicional = dirAdicional.substring(0, 200);
			}

			String direccion = "";
			String obsDireccion = "";
			direccion = direccion.replaceAll("'", " ");
			// Tendremos unas reglas para conformar la dirección
			if (dirAdicional.equals(new String(""))) {
				direccion = dirRes + " " + ciudad;
				obsDireccion = "";
			} else {
				direccion = dirRes + " " + ciudad;
				obsDireccion = dirAdicional;
			}
			double latitud = 0, longitud = 0;
			// Realizamos la intervención para tratar en el momentoen que la ubicación viene
			// en cero
			if (latitud == 0 && longitud == 0) {
				UbicacionCtrl ubicacion = new UbicacionCtrl();
				Ubicacion ubicaResp = ubicacion.ubicarDireccionEnTiendaBatch(direccion, null, null);
				latitud = ubicaResp.getLatitud();
				longitud = ubicaResp.getLongitud();
			}

			// REALIZAMOS PROCESAMIENTO DE LA INFORMACIÓN DEL CLIENTE
			Object objParserCustomer = parser.parse(customerJSON);
			JSONObject jsonCustomer = (JSONObject) objParserCustomer;
			// Continuamos con el procesamiento del pedido
			String telefono = (String) jsonCustomer.get("phone_number");
			String telefonoCelular = "";
			// El telefono le quitaremos el indicativo del país
			if (telefono.substring(0, 3).equals(new String("+57"))) {
				telefono = telefono.substring(3);
			}
			// Para el caso del teléfono validaremos si es un fijo
			if (telefono.trim().length() == 7) {
				// En este caso al ser un número fijo, le agregaremos el 604 que es como es
				// almacenado en el sistema de
				// contact center.
				telefono = "604" + telefono;
			} else {
				telefonoCelular = telefono;
			}
			String nombres;
			try {
				String filtroEmoticones = "[^\\p{L}\\p{M}\\p{N}\\p{P}\\p{Z}\\p{Cf}\\p{Cs}\\s]";
				nombres = (String) jsonCustomer.get("first_name");
				nombres = nombres.replaceAll("'", " ");
				nombres = nombres.replaceAll(filtroEmoticones, "");
			} catch (Exception enombre) {
				nombres = "NO SE PUDO EXTRAR EL NOMBRE";
			}
			String apellidos;
			try {
				String filtroEmoticones = "[^\\p{L}\\p{M}\\p{N}\\p{P}\\p{Z}\\p{Cf}\\p{Cs}\\s]";

				apellidos = (String)jsonCustomer.get("last_name")+identificadorPedido;

				apellidos = apellidos.replaceAll("'", " ");
				apellidos = apellidos.replaceAll(filtroEmoticones, "");
			} catch (Exception enombre) {
				apellidos = "NO SE PUDO EXTRAR EL APELLIDO";
			}
			String email = (String) jsonCustomer.get("email");

			// REALIZAMOS PROCESAMIENTO DE LA INFORMACIÓN DE LA TIENDA
			Object objParserStore = parser.parse(storeJSON);
			JSONObject jsonStore = (JSONObject) objParserStore;
			Long internalIDTienda = Long.parseLong(jsonStore.get("internal_id").toString());
			int token = internalIDTienda.intValue();
			HomologacionTiendaToken homoTiendaToken = HomologacionTiendaTokenDAO.obtenerHomologacionTiendaToken(token);
			int idTienda = homoTiendaToken.getIdtienda();
			String origenPedido = homoTiendaToken.getOrigen();
			if (idTienda == 0) {
				idTienda = 1;
				log = log + " " + "No fue posible homologar la tienda por defecto se puso tienda de Manrique.";
			}
			if (origenPedido.equals(new String(""))) {
				origenPedido = "RAP";
			}
			// REALIZAMOS PROCESAMIENTO DEL CLIENTE CON SU DIRECCIÓN
			Cliente clienteVirtual = new Cliente(0, telefono, nombres, direccion, "", obsDireccion, "", idTienda);
			clienteVirtual.setApellidos(apellidos);
			clienteVirtual.setEmail(email);
			clienteVirtual.setIdtienda(idTienda);
			clienteVirtual.setLatitud((float) latitud);
			clienteVirtual.setLontitud((float) longitud);
			clienteVirtual.setTelefonoCelular(telefonoCelular);
			clienteVirtual.setPoliticaDatos("S");
			// Realizamos la validación del cliente con toda la lógica en la capa
			// Controladora de Cliente
			ClienteCtrl clienteCtrl = new ClienteCtrl();
			// Aprovecharemos que los objetos se pasan como valores por referencia por lo
			// tanto las modificaciones realizadas al objeto tendrán mucho que ver
			idCliente = clienteCtrl.validarClienteTiendaVirtualKuno(clienteVirtual, "");
			if (idCliente == 0) {
				Correo correo = new Correo();
				CorreoElectronico infoCorreo = ControladorEnvioCorreo.recuperarCorreo("CUENTACORREOERROR",
						"CLAVECORREOERROR");
				ArrayList correos = new ArrayList();
				correo.setAsunto("Error grave cliente no creado actualizado  " + idOrdenComercio);
				String correoEle = "jubote1@gmail.com";
				correos.add(correoEle);
				correos.add("lidercontactcenter@pizzaamericana.com.co");
				correo.setContrasena(infoCorreo.getClaveCorreo());
				correo.setUsuarioCorreo(infoCorreo.getCuentaCorreo());
				correo.setMensaje(" Se tiene un problema creando el cliente  de RAPPI en la orden número  "
						+ idOrdenComercio + " " + stringJSON);
				ControladorEnvioCorreo contro = new ControladorEnvioCorreo(correo, correos);
				contro.enviarCorreo();
			}

			// REALIZAMOS PROCESAMIENTO DE LOS PRODUCTOS QUE INCLUYE LA ORDEN
			JSONArray detalleOrdenArray = (JSONArray) jsonOrder.get("items");
			int idProducto;
			int idEspecialidad;
			int idExcepcion = 0;

			//Insertamos el encabezado del pedido
			int idPedido = PedidoDAO.InsertarEncabezadoPedidoTiendaVirtualKuno(idTienda, idCliente, strFechaFinal, "RAPPI",idOrdenComercio, 1, "RAP", "RAPPI");
			if(marketPlace.equals(new String("S")))
			{
				int idProductoDomicilio = parCtrl.homologarProductoTiendaVirtual("Valor del domicilio plataforma");
				double valorDomicilio = ProductoDAO.retornarProducto(idProductoDomicilio).getPreciogeneral();
				DetallePedido detPedidoDomi = new DetallePedido(idProductoDomicilio,idPedido,1,0,0,valorDomicilio,valorDomicilio*1, "" , "" /*observacion*/, 0, 0, "", "");
				PedidoDAO.InsertarDetallePedido(detPedidoDomi);
			}
			//Ingresamos los valores de propina y tarifa de servicio

			int idProductoTarifaServicio = 0;
			if (tarifaServicio > 0) {
				idProductoTarifaServicio = parCtrl.homologarProductoTiendaVirtual("Tarifa Servicio");
				DetallePedido detPedidoTarifa = new DetallePedido(idProductoTarifaServicio, idPedido, 1, 0, 0,
						tarifaServicio, tarifaServicio * 1, "", "" /* observacion */, 0, 0, "", "");
				PedidoDAO.InsertarDetallePedido(detPedidoTarifa);
			}
			int idProductoPropina = 0;
			if (propina > 0) {
				idProductoPropina = parCtrl.homologarProductoTiendaVirtual("Propina");
				DetallePedido detPedidoPropina = new DetallePedido(idProductoPropina, idPedido, 1, 0, 0, propina,
						propina * 1, "", "" /* observacion */, 0, 0, "", "");
				PedidoDAO.InsertarDetallePedido(detPedidoPropina);
			}
			for (int i = 0; i < detalleOrdenArray.size(); i++) {
				// Obtenemos cada uno de los items de PEDIDO
				JSONObject productoTemp = (JSONObject) detalleOrdenArray.get(i);
				// Tomamos el nombre del producto
				String nombreProducto = (String) productoTemp.get("name");
				// Buscaremos la manera de homologar con el nombre en donde homologaríamos
				// producto, sabor y es promoción, crearemos una tabla para este fin.
				HomologacionProductoRappi homProducto = HomologacionProductoRappiDAO
						.obtenerHomologacionProductoRappi(nombreProducto);
				idProducto = homProducto.getIdProducto();
				idEspecialidad = homProducto.getIdEspecialidad();
				idExcepcion = homProducto.getIdExcepcion();
				// Calcular el valor unitario
				double valorUnitario = homProducto.getPrecio();
				int cantidad = new Long((long) productoTemp.get("quantity")).intValue();
				double douCantidad = (double) cantidad;
				// Necesitamos extraer la información de la gaseosa
				JSONArray subItemsOrdenArray = (JSONArray) productoTemp.get("subitems");
				// Vamos a buscar la especialidad en caso de que la promo no la tenga incluida
				if (idProducto > 0 && idEspecialidad == -1) {
					HomologacionProductoRappi homEsp;
					for (int j = 0; j < subItemsOrdenArray.size(); j++) {
						JSONObject subProductoTemp = (JSONObject) subItemsOrdenArray.get(j);
						String nombreEspecialidad = (String) subProductoTemp.get("name");
						homEsp = HomologacionProductoRappiDAO.obtenerHomologacionProductoRappi(nombreEspecialidad);
						if (homEsp.getIdEspecialidad() > 0) {
							idEspecialidad = homEsp.getIdEspecialidad();
							break;
						}
					}
				}
				double precioGaseosa = 0;
				int idSaborTipoLiquido = 0;
				for (int j = 0; j < subItemsOrdenArray.size(); j++) {
					JSONObject subProductoTemp = (JSONObject) subItemsOrdenArray.get(j);
					String nombreGaseosa = (String) subProductoTemp.get("name");
					try {
						precioGaseosa = (long) subProductoTemp.get("price");
					} catch (Exception e1) {
						precioGaseosa = 0;
					}
					idSaborTipoLiquido = parCtrl.homologarLiquidoTiendaVirtual(nombreGaseosa);
					if (idSaborTipoLiquido != 0) {
						break;
					}
				}
				// Verificamos si viene la gaseosa como un producto adicional
				DetallePedido detPedido = new DetallePedido();
				;
				DetallePedido detPedidoGaseosaAdi = new DetallePedido();
				;
				detPedidoGaseosaAdi.setIdproducto(0);
				if (precioGaseosa == 0) {
					detPedido = new DetallePedido(idProducto, idPedido, douCantidad, idEspecialidad, idEspecialidad,
							valorUnitario, valorUnitario * cantidad, "" /* strAdiciones */ , "" /* observacion */,
							idSaborTipoLiquido, idExcepcion, "" /* strCON */, "");
				} else if (precioGaseosa > 0) {
					detPedido = new DetallePedido(idProducto, idPedido, douCantidad, idEspecialidad, idEspecialidad,
							valorUnitario, valorUnitario * cantidad, "" /* strAdiciones */ , "" /* observacion */,
							0 /* idSaborTipoLiquido */, idExcepcion, "" /* strCON */, "");
					int idProductoGas = SaborTipoLiquidoDAO.retornarProductoSaborTipoLiquido(idSaborTipoLiquido);
					detPedidoGaseosaAdi = new DetallePedido(idProductoGas, idPedido, douCantidad, 0, 0, precioGaseosa,
							precioGaseosa * cantidad, "" /* strAdiciones */ , "" /* observacion */,
							0/* idSaborTipoLiquido */, 0/* idExcepcion */, "" /* strCON */, "");
				}
				int idDetallePedido = PedidoDAO.InsertarDetallePedido(detPedido);
				if (detPedidoGaseosaAdi.getIdproducto() > 0) {
					PedidoDAO.InsertarDetallePedido(detPedidoGaseosaAdi);
				}
				// Revisamos el tema de los de productos incluidos
				if (idDetallePedido > 0) {
					for (int j = 0; j < productosIncluidos.size(); j++) {
						ProductoIncluido proIncTemp = productosIncluidos.get(j);
						if (proIncTemp.getIdproductopadre() == detPedido.getIdproducto()) {
							// Realizamos una modificación para que la cantidad a incluir se debe
							// multiplicar por la cantidad de productos adicionados
							DetallePedido detPedidoInc = new DetallePedido(proIncTemp.getIdproductohijo(), idPedido,
									proIncTemp.getCantidad() * cantidad, 0, 0, 0, 0, "",
									"Producto Incluido-" + idDetallePedido, 0, 0 /* idexcepcion */, "", "");
							PedidoDAO.InsertarDetallePedido(detPedidoInc);
						}
					}
				}

				// Insertar Lógica para procesar si es un acompañante para tener en cuenta
				// promoción FEST
				for (int j = 0; j < subItemsOrdenArray.size(); j++) {
					JSONObject subProductoTemp = (JSONObject) subItemsOrdenArray.get(j);
					String nombreAcom = (String) subProductoTemp.get("name");
					String categoria = (String) subProductoTemp.get("categoryDescription");
					if (categoria == null) {
						categoria = "";
					}
					if (categoria.equals(new String("Acompañante"))) {
						HomologacionProductoRappi homProductoAcom = HomologacionProductoRappiDAO
								.obtenerHomologacionProductoRappi(nombreAcom);
						if (homProductoAcom.getIdProducto() > 0) {
							// Debemos de insertar el detalle Pedido del acompañante
							DetallePedido detPedidoAcom = new DetallePedido(homProductoAcom.getIdProducto(), idPedido,
									douCantidad, 0, 0, 0, homProductoAcom.getPrecio() * cantidad,
									"" /* strAdiciones */ , "" /* observacion */, 0, 0/* idExcepcion */,
									"" /* strCON */, "");
							int idDetallePedAcom = PedidoDAO.InsertarDetallePedido(detPedidoAcom);
							// Por último revisar productos incluidos
							for (int z = 0; z < productosIncluidos.size(); z++) {
								ProductoIncluido proIncTemp = productosIncluidos.get(z);
								if (proIncTemp.getIdproductopadre() == detPedidoAcom.getIdproducto()) {
									// Realizamos una modificación para que la cantidad a incluir se debe
									// multiplicar por la cantidad de productos adicionados
									DetallePedido detPedidoInc = new DetallePedido(proIncTemp.getIdproductohijo(),
											idPedido, proIncTemp.getCantidad() * cantidad, 0, 0, 0, 0, "",
											"Producto Incluido-" + idDetallePedAcom, 0, 0 /* idexcepcion */, "", "");
									PedidoDAO.InsertarDetallePedido(detPedidoInc);
								}
							}
						}
					}
				}

			}
			int idEstadoPedido = 2;
			// Posteriormente realizamos los pasos para la finalización del pedido
			int tiempoPedido = TiempoPedidoDAO.retornarTiempoPedidoTienda(idTienda, "BOT");

			// VALIDAMOS LA INFORMACIÓN DEL DESCUENTO
			double descuentoPedido = 0;
			double descuentoPropio = 0;
			double descuentoPlataforma = 0;
			String descuentoAsumido = "N";
			String motivoDescuento = "";
			JSONArray descuentosArray = (JSONArray) jsonOrder.get("discounts");
			// Realizamos modificación
			for (int k = 0; k < descuentosArray.size(); k++) {
				JSONObject descuentoTemp = (JSONObject) descuentosArray.get(k);
				// Convertimos el valor del descuento
				Double desTemp = 0.0;
				String descripcion = "";
				try {
					descripcion = (String) descuentoTemp.get("description");
				} catch (Exception e) {
					descripcion = "";
				}
				if (descripcion == null) {
					descripcion = "";
				}
				try {
					desTemp = (double) descuentoTemp.get("value");
				} catch (Exception e) {
					try {
						desTemp = ((Long) descuentoTemp.get("value")).doubleValue();

					} catch (Exception e1) {
						desTemp = 0.0;
					}

				}
				// Convertimos el valor del porcentajeRappi
				double porcentajeRappi = 0.0;
				try {
					porcentajeRappi = ((Long) descuentoTemp.get("percentage_by_rappi")).doubleValue();
				} catch (Exception e) {
					try {
						porcentajeRappi = (double) descuentoTemp.get("percentage_by_rappi");

					} catch (Exception e1) {
						porcentajeRappi = 0.0;
					}

				}
				// Convertimos el valor del porcentajePropio
				double porcentajePropio = 0.0;
				try {
					porcentajePropio = ((Long) descuentoTemp.get("percentage_by_partners")).doubleValue();
				} catch (Exception e) {
					try {
						porcentajePropio = (double) descuentoTemp.get("percentage_by_partners");

					} catch (Exception e1) {
						porcentajePropio = 0.0;
					}

				}

				//Realizamos validación para que si el descuento viene del service fee y es PAGO-ONLINE no lo tenga en cuenta
				if(descripcion.equals(new String("30%OFF Service Fee")) && idFormaPago == 3)
				{
					
				}else
				{
					if(marketPlace.equals(new String("S")))
					{
						descuentoPedido = descuentoPedido + desTemp;
						descuentoPropio = descuentoPropio  +  (desTemp*porcentajePropio)/100;
						descuentoPlataforma = descuentoPlataforma  +  (desTemp*porcentajeRappi)/100;
					}
					else
					{
						descuentoPedido = descuentoPedido + (desTemp*porcentajePropio)/100;
						descuentoPropio = descuentoPropio  +  (desTemp*porcentajePropio)/100;
					}
				}
			}
			//Hacemos validación de rappiCreditos con los descuentos
			if(rappiCreditos > 0)
			{
				if(marketPlace.equals(new String("S")))
				{
					descuentoPlataforma = descuentoPlataforma + rappiCreditos;
					descuentoPedido = descuentoPedido + rappiCreditos;
				}	

			}
			// Debemos insertar la marcación del pedido RAPPI
			MarcacionPedido marPedido = new MarcacionPedido(idPedido, 2, Long.toString(idOrdenComercio),
					descuentoPropio, motivoDescuento, marketPlace, descuentoAsumido, descuentoPlataforma,
					tarifaServicio, propina, log);
			MarcacionPedidoDAO.InsertarMarcacionPedido(marPedido);
			// Realizamos un cambio temporal para evitar las diferencias pero igual seguirán
			// llegando los correos
			valorTotalFinalizar = FinalizarPedidoTiendaVirtual(idPedido, idFormaPago, idCliente, tiempoPedido, "S",
					descuentoPedido, "DESCUENTOS GENERALES DIARIOS", (valorTotalContact), pedidoProgramado,
					horaProgramado, idEstadoPedido);

			// Auditoria en sombra paralela para RAPPI
			try {
				capaControladorCC.motor.EnrutadorCanalesMotor.ModoMotor modoMotorRappi = 
						capaControladorCC.motor.EnrutadorCanalesMotor.obtenerModo(null, "RAPPI", idTienda);
				if (modoMotorRappi == capaControladorCC.motor.EnrutadorCanalesMotor.ModoMotor.PARALELO) {
					capaControladorCC.motor.EnrutadorCanalesMotor.auditarRappiParalelo(
							detalleOrdenArray, jsonOrder, idTienda, idCliente, idTipoPedido,
							pedidoProgramado, horaProgramado, idPedido, idOrdenComercio,
							descuentoPedido, tarifaServicio, propina, marketPlace, valorTotalFinalizar);
				}
			} catch (Throwable tParalelo) {
				// No interrumpe jamas produccion
			}
			// En este punto indicaremos el estado de la variablea para envío automático a
			// tienda
			String automaticoRappi = ParametrosDAO.retornarValorAlfanumerico("AUTOMATICORAPPI");
			if (automaticoRappi.equals(new String(""))) {
				automaticoRappi = "N";
			}
			if (automaticoRappi.equals(new String("S"))) {
				// Realizamos la aceptación del pedido y el envío a la tienda
				String respuestaRappi = aceptarPedidoIntegracionRAPPI(idOrdenComercio);
				JSONParser parserRespuesta = new JSONParser();
				Object objParserRespuesta = parserRespuesta.parse(respuestaRappi);
				JSONObject jsonRespuesta = (JSONObject) objParserRespuesta;
				String respuestaAceptacion = (String) jsonRespuesta.get("respuesta");
				if (respuestaAceptacion.equals(new String("OK"))) {
					// Realizamos el envío del pedido a tienda si todo salió OK
					boolean respuestaProceso = enviarPedidoTiendaBatchPlataforma(idPedido, idFormaPago,
							valorTotalFinalizar, valorTotalFinalizar, idCliente, 0, tiempoPedido, descuentoPedido,
							"DESCUENTOS-GENERALES-DIARIOS", horaProgramado, "S", idTienda);
					// FinalizarPedidoReenvio(idPedido, idFormaPago, valorTotalFinalizar,
					// valorTotalFinalizar, idCliente, 0, tiempoPedido, "AUTOMATICO", true);
				}
			}
		} catch (Exception e) {
			Correo correo = new Correo();
			CorreoElectronico infoCorreo = ControladorEnvioCorreo.recuperarCorreo("CUENTACORREOERROR",
					"CLAVECORREOERROR");
			ArrayList correos = new ArrayList();
			correo.setAsunto("RAPPI ERROR CREANDO PEDIDO RAPPI  " + idOrdenComercio);
			String correoEle = "jubote1@gmail.com";
			correos.add(correoEle);
			correo.setContrasena(infoCorreo.getClaveCorreo());
			correo.setUsuarioCorreo(infoCorreo.getCuentaCorreo());
			correo.setMensaje(
					" Se tiene un problema creando el pedido de RAPPI número  " + idOrdenComercio + " " + e.toString());
			ControladorEnvioCorreo contro = new ControladorEnvioCorreo(correo, correos);
			contro.enviarCorreo();
			System.out.println(e.toString());
		}
		return ("");
	}

	public String insertarPedidoDIDI(String stringJSON, int idLog) {
		String log = "";
		int idPedidoCreado = 0;
		BigInteger idOrdenComercio = new BigInteger("0");
		long numeroPedidoDiario = 0;
		long tipoDelivery = 0;
		String appId = "";
		String appShopId = "";
		int idTienda = 0;
		// Variable que le asignará un id único al pedido de tienda virtual que llega
		int idInterno = 0;
		// Variable donde almacenaremos el idCliente
		int idCliente = 0;
		// Variable para almacenar el precio total
		long valorTotal = 0;
		long valorTotalContact = 0;
		String estadoPedido = "";
		boolean esProgramado = false;
		// Variable donde se almacenará la hora de programado del pedido con S o N y la
		// hora de programado
		// Inicializamos ambas variables con los valores
		String programado = "N";
		String horaProgramado = "AHORA";
		String pedidoProgramado = "N";
		// Variable donde almacenaremos el tipoPedido
		String tipoPedido = "";
		int idTipoPedido = 1;
		// Formamos la fecha del pedido que podrá cambiar si el pedido es posfechado
		Date fechaPedido = new Date();
		DateFormat formatoFinal = new SimpleDateFormat("dd/MM/yyyy");
		String strFechaFinal = formatoFinal.format(fechaPedido);
		double propina = 0;
		double rappiCreditos = 0;
		double rappiPay = 0;
		double tarifaServicio = 0;
		double descuentoDomicilio = 0;
		// Comenzaremos a parsear el JSON que nos llego
		JSONParser parser = new JSONParser();
		ParametrosCtrl parCtrl = new ParametrosCtrl();
		ArrayList<ProductoIncluido> productosIncluidos = PedidoDAO.obtenerProductosIncluidos();
		try {
			// Realizamos el parseo del primer nivel del JSON
			Object objParser = parser.parse(stringJSON);
			JSONObject jsonGeneral = (JSONObject) objParser;
			// Descomponemos el tipo de orden para ver si es un tema de un pedido nuevo
			String tipoOrden = (String) jsonGeneral.get("type").toString();
			appShopId = (String) jsonGeneral.get("app_shop_id");
			if (tipoOrden.equals(new String("orderNew"))) {
				// Descomponemos la información en order_detail,customer,store
				String data = (String) jsonGeneral.get("data").toString();
				Object objParserData = parser.parse(data);
				JSONObject jsonData = (JSONObject) objParserData;
				// Comenzamos a extraer la informacion que allí viene
				idOrdenComercio = new BigInteger((String) (jsonData.get("order_id").toString()));
				boolean yaExisteOrden = PedidoDAO.consultarExistenciaOrdenDidi(idOrdenComercio);
				if (yaExisteOrden) {
					Correo correo = new Correo();
					CorreoElectronico infoCorreo = ControladorEnvioCorreo.recuperarCorreo("CUENTACORREOERROR",
							"CLAVECORREOERROR");
					ArrayList correos = new ArrayList();
					correo.setAsunto("DIDI ERROR CREANDO PEDIDO DUPLICADO DIDI  " + idOrdenComercio);
					String correoEle = "jubote1@gmail.com";
					correos.add(correoEle);
					correos.add("lidercontactcenter@pizzaamericana.com.co");
					correo.setContrasena(infoCorreo.getClaveCorreo());
					correo.setUsuarioCorreo(infoCorreo.getCuentaCorreo());
					correo.setMensaje(
							" Se tiene un problema creando el pedido duplicado de DIDI número  " + idOrdenComercio);
					ControladorEnvioCorreo contro = new ControladorEnvioCorreo(correo, correos);
					// contro.enviarCorreo();
					// Respondemos confirmación a DiDi para que no reintente la orden que ya existe
					JSONObject respDuplicado = new JSONObject();
					respDuplicado.put("errno", 0);
					respDuplicado.put("errmsg", "ok");
					return (respDuplicado.toJSONString());
				}
				appId = ((Long) jsonGeneral.get("app_id")).toString();
				// Obtenemos la tienda de la cual proviene la integración
				idTienda = IntegracionCRMDAO.obtenerIdTiendaIntegracion(appShopId);
				String orderInfo = (String) jsonData.get("order_info").toString();
				Object objParserOrderInfo = parser.parse(orderInfo);
				JSONObject jsonOrderInfo = (JSONObject) objParserOrderInfo;
				String origenPedido = "DID";
				// Hacemos el procesamiento de la información del cliente
				// Continuamos con el procesamiento del pedido
				JSONObject jsonReceiveAddress = (JSONObject) jsonOrderInfo.get("receive_address");
				numeroPedidoDiario = (long) jsonOrderInfo.get("order_index");
				try {
					tipoDelivery = (long) jsonOrderInfo.get("delivery_type");
				} catch (Exception e) {
					tipoDelivery = 1;
				}

				// PROCESAMIENTO DE DATOS PERSONALES
				String telefono = "";

				// El telefono le quitaremos el indicativo del país
				if (tipoDelivery == 1) {
					telefono = numeroPedidoDiario + "4444";
				} else {
					telefono = (String) jsonReceiveAddress.get("phone");
				}
				String telefonoCelular = "";
				if (telefono.substring(0, 3).equals(new String("+57"))) {
					telefono = telefono.substring(3);
				}
				// Para el caso del teléfono validaremos si es un fijo
				if (telefono.trim().length() == 7) {
					// En este caso al ser un número fijo, le agregaremos el 604 que es como es
					// almacenado en el sistema de
					// contact center.
					telefono = "604" + telefono;
				} else {
					telefonoCelular = telefono;
				}
				String nombres;
				try {
					if (tipoDelivery == 1) {
						nombres = numeroPedidoDiario + (String) jsonReceiveAddress.get("first_name");
					} else {
						nombres = (String) jsonReceiveAddress.get("first_name");
					}
					nombres = nombres.replaceAll("'", " ");
				} catch (Exception enombre) {
					nombres = "NO SE PUDO EXTRAER EL NOMBRE";
				}
				String apellidos;
				try {
					apellidos = (String) jsonReceiveAddress.get("last_name");
					apellidos = apellidos.replaceAll("'", " ");
					if (apellidos.length() > 30) {
						apellidos = "SIN APELLIDOS";
					}
				} catch (Exception enombre) {
					apellidos = "NO SE PUDO EXTRAR EL APELLIDO";
				}
				String email = (String) jsonReceiveAddress.get("email");
				if (email == null) {
					email = "";
				}

				// PROCESAMIENTO DE DATOS DE UBICACIÓN
				String dirRes = "";
				String ciudad = "";
				try {
					dirRes = (String) jsonReceiveAddress.get("poi_address");
					dirRes = dirRes.replaceAll("'", " ");
				} catch (Exception e) {
					dirRes = "";
				}
				// Trabajamos sobre la ciudad
				try {
					ciudad = (String) jsonReceiveAddress.get("city");
					ciudad = ciudad.replaceAll("'", " ");
					if (ciudad == null) {
						ciudad = "";
					}
				} catch (Exception e) {
					ciudad = "";
				}
				if (dirRes.length() > 200) {
					dirRes = dirRes.substring(0, 200);
				}

				String direccion = "";
				String obsDireccion = "";
				String dirAdicional = "";
				direccion = direccion.replaceAll("'", " ");
				// Tendremos unas reglas para conformar la dirección
				if (dirAdicional.equals(new String(""))) {
					direccion = numeroPedidoDiario + "-" + dirRes + " " + ciudad;
					obsDireccion = "";
				} else {
					direccion = numeroPedidoDiario + "-" + dirRes + " " + ciudad;
					obsDireccion = dirAdicional;
				}
				// Validamos si la dirección nos da
				if (direccion.length() > 200) {
					direccion = direccion.substring(200);
				}

				double latitud = 0, longitud = 0;
				try {
					latitud = (double) jsonReceiveAddress.get("poi_lat");
				} catch (Exception e1) {
					latitud = 0;
				}
				try {
					longitud = (double) jsonReceiveAddress.get("poi_lng");
				} catch (Exception e1) {
					longitud = 0;
				}
				// Realizamos la intervención para tratar en el momentoen que la ubicación viene
				// en cero
//				if(tipoDelivery != 1)
//				{
//					if(latitud== 0 && longitud == 0)
//					{
//						UbicacionCtrl  ubicacion = new UbicacionCtrl();
//						Ubicacion ubicaResp = ubicacion.ubicarDireccionEnTiendaBatch(direccion , ciudad,null);
//						latitud = ubicaResp.getLatitud();
//						longitud = ubicaResp.getLongitud();
//					}
//				}

				// INCLUSIÓN Y PROCESAMIENTO DE LA INFORMACIÓN DEL CLIENTE
				// REALIZAMOS PROCESAMIENTO DEL CLIENTE CON SU DIRECCIÓN
				Cliente clienteVirtual = new Cliente(0, telefono, nombres, direccion, "", obsDireccion, "", idTienda);
				clienteVirtual.setApellidos(apellidos);
				clienteVirtual.setEmail(email);
				clienteVirtual.setIdtienda(idTienda);
				clienteVirtual.setLatitud((float) latitud);
				clienteVirtual.setLontitud((float) longitud);
				clienteVirtual.setTelefonoCelular(telefonoCelular);
				clienteVirtual.setPoliticaDatos("S");
				// Realizamos la validación del cliente con toda la lógica en la capa
				// Controladora de Cliente
				ClienteCtrl clienteCtrl = new ClienteCtrl();
				// Aprovecharemos que los objetos se pasan como valores por referencia por lo
				// tanto las modificaciones realizadas al objeto tendrán mucho que ver
				idCliente = clienteCtrl.validarClienteTiendaVirtualKuno(clienteVirtual, "");
				if (idCliente == 0) {
					Correo correo = new Correo();
					CorreoElectronico infoCorreo = ControladorEnvioCorreo.recuperarCorreo("CUENTACORREOERROR",
							"CLAVECORREOERROR");
					ArrayList correos = new ArrayList();
					correo.setAsunto("ERROR GRAVE CLIENTE NO CREADO ACTUALIZADO  " + idOrdenComercio);
					String correoEle = "jubote1@gmail.com";
					correos.add(correoEle);
					correos.add("lidercontactcenter@pizzaamericana.com.co");
					correo.setContrasena(infoCorreo.getClaveCorreo());
					correo.setUsuarioCorreo(infoCorreo.getCuentaCorreo());
					correo.setMensaje(
							" Se tiene un problema creando actualizando cliente DIDI número  " + idOrdenComercio);
					ControladorEnvioCorreo contro = new ControladorEnvioCorreo(correo, correos);
					contro.enviarCorreo();
				}

				// PROCESAMIENTO DEL DETALLE DEL PEDIDO
				JSONArray detalleOrdenArray = (JSONArray) jsonOrderInfo.get("order_items");
				int idProducto = 0;
				int idEspecialidad = 0;
				int idEspecialidad2 = 0;
				int idExcepcion = 0;
				// Insertamos el encabezado del pedido y del valor del domicilio si ES EL CASO
				int idPedido = PedidoDAO.InsertarEncabezadoPedidoDIDI(idTienda, idCliente, strFechaFinal, "DIDI",
						idOrdenComercio, 1, "DID", "DIDI");
				if (tipoDelivery != 1) {
					int idProductoDomicilio = parCtrl.homologarProductoTiendaVirtual("Valor del domicilio plataforma");
					double valorDomicilio = ProductoDAO.retornarProducto(idProductoDomicilio).getPreciogeneral();
					DetallePedido detPedidoDomi = new DetallePedido(idProductoDomicilio, idPedido, 1, 0, 0,
							valorDomicilio, valorDomicilio * 1, "", "" /* observacion */, 0, 0, "", "");
					PedidoDAO.InsertarDetallePedido(detPedidoDomi);
				}
				for (int i = 0; i < detalleOrdenArray.size(); i++) {
					idEspecialidad = 0;
					idEspecialidad2 = 0;
					JSONObject productoTemp = (JSONObject) detalleOrdenArray.get(i);
					// Tomamos el nombre del producto
					String nombreProducto = (String) productoTemp.get("name");
					// Buscaremos la manera de homologar con el nombre en donde homologaríamos
					// producto, sabor y es promoción, crearemos una tabla para este fin.
					HomologacionProductoRappi homProducto = HomologacionProductoRappiDAO
							.obtenerHomologacionProductoRappi(nombreProducto);
					idProducto = homProducto.getIdProducto();
					idEspecialidad = homProducto.getIdEspecialidad();
					if (homProducto.getIdExcepcion() > 0) {
						idExcepcion = homProducto.getIdExcepcion();
					} else {
						idExcepcion = 0;
					}
					// Calcular el valor unitario
					double valorUnitario = homProducto.getPrecio();
					int cantidad = new Long((long) productoTemp.get("amount")).intValue();
					double douCantidad = (double) cantidad;
					// Necesitamos extraer la información de la gaseosa
					JSONArray subItemsOrdenArray = (JSONArray) productoTemp.get("sub_item_list");
					// En caso de no encontrar el producto es porque es Mitad y Mitad
					if (idProducto == 0) {
						boolean primerEspecialidad = false, segundaEspecialidad = false;
						HomologacionProductoRappi homProductoMitad;
						for (int j = 0; j < subItemsOrdenArray.size(); j++) {
							JSONObject subProductoTemp = (JSONObject) subItemsOrdenArray.get(j);
							String nombreEspecialidad = (String) subProductoTemp.get("name");
							homProductoMitad = HomologacionProductoRappiDAO
									.obtenerHomologacionProductoRappi(nombreProducto + " " + nombreEspecialidad);
							if (homProductoMitad.getIdProducto() > 0) {
								if (!primerEspecialidad) {
									idProducto = homProductoMitad.getIdProducto();
									idEspecialidad = homProductoMitad.getIdEspecialidad();
									// Calcular el valor unitario
									valorUnitario = homProductoMitad.getPrecio();
									primerEspecialidad = true;
								} else if (!segundaEspecialidad) {
									idEspecialidad2 = homProductoMitad.getIdEspecialidad();
									// Calcular el valor unitario
									segundaEspecialidad = true;
								}
							}
						}
					}
					// Deberemos de tener una variante para promociones que son agrupadas en una
					// sola opción
					// Con el nombre de la promoción tendremos el idproducto, el idexcepción y en
					// idespecialidad un -1 que nos
					// indicará que se debe procesar las especialidades
					if (idProducto > 0 && idEspecialidad == -1) {
						boolean primerEspecialidad = false, segundaEspecialidad = false;
						HomologacionProductoRappi homProductoMitad;
						for (int j = 0; j < subItemsOrdenArray.size(); j++) {
							JSONObject subProductoTemp = (JSONObject) subItemsOrdenArray.get(j);
							String nombreEspecialidad = (String) subProductoTemp.get("name");
							homProductoMitad = HomologacionProductoRappiDAO
									.obtenerHomologacionProductoRappi(nombreEspecialidad);
							if (homProductoMitad.getIdEspecialidad() > 0) {
								if (!primerEspecialidad) {

									idEspecialidad = homProductoMitad.getIdEspecialidad();
									primerEspecialidad = true;
								} else if (!segundaEspecialidad) {
									idEspecialidad2 = homProductoMitad.getIdEspecialidad();
									segundaEspecialidad = true;
								}
							}
						}
					}
					// Vamos por el sabor del líquido del pedido, aqui tendremos que tener un campo
					// para el precio
					double precioGaseosa = 0;
					int idSaborTipoLiquido = 0;
					for (int j = 0; j < subItemsOrdenArray.size(); j++) {
						JSONObject subProductoTemp = (JSONObject) subItemsOrdenArray.get(j);
						String nombreGaseosa = (String) subProductoTemp.get("name");
						try {
							precioGaseosa = ((long) subProductoTemp.get("total_price")) / 100;

						} catch (Exception e1) {
							precioGaseosa = 0;
						}
						idSaborTipoLiquido = parCtrl.homologarLiquidoTiendaVirtual(nombreGaseosa);
						if (idSaborTipoLiquido != 0) {
							break;
						}
					}
					// Realizamos revisión de acompañante en combo
					HomologacionProductoRappi homProductoAcom;
					double precioAcom = 0;
					int idProductoAcom = 0;
					for (int j = 0; j < subItemsOrdenArray.size(); j++) {
						JSONObject subProductoTemp = (JSONObject) subItemsOrdenArray.get(j);
						String nombreAcompanante = (String) subProductoTemp.get("name");
						String nombreContenedor = (String) subProductoTemp.get("content_name");
						try {
							precioAcom = ((long) subProductoTemp.get("total_price")) / 100;

						} catch (Exception e1) {
							precioAcom = 0;
						}
						if (nombreContenedor.contains("Escoge tu acompa")) {
							homProductoAcom = HomologacionProductoRappiDAO
									.obtenerHomologacionProductoRappi(nombreAcompanante);
							idProductoAcom = homProductoAcom.getIdProducto();
						}
						if (idProductoAcom != 0) {
							break;
						}
					}

					DetallePedido detPedido = new DetallePedido();
					DetallePedido detPedidoGaseosaAdi = new DetallePedido();
					detPedidoGaseosaAdi.setIdproducto(0);
					if (idEspecialidad > 0 && idEspecialidad2 == 0) {
						if (precioGaseosa == 0) {
							detPedido = new DetallePedido(idProducto, idPedido, douCantidad, idEspecialidad,
									idEspecialidad, valorUnitario, valorUnitario * cantidad, "" /* strAdiciones */ ,
									"" /* observacion */, idSaborTipoLiquido, idExcepcion, "" /* strCON */, "");
						} else if (precioGaseosa > 0) {
							detPedido = new DetallePedido(idProducto, idPedido, douCantidad, idEspecialidad,
									idEspecialidad, valorUnitario, valorUnitario * cantidad, "" /* strAdiciones */ ,
									"" /* observacion */, 0 /* idSaborTipoLiquido */, idExcepcion, "" /* strCON */, "");
							int idProductoGas = SaborTipoLiquidoDAO
									.retornarProductoSaborTipoLiquido(idSaborTipoLiquido);
							detPedidoGaseosaAdi = new DetallePedido(idProductoGas, idPedido, douCantidad, 0, 0,
									precioGaseosa, precioGaseosa * cantidad, "" /* strAdiciones */ ,
									"" /* observacion */, 0/* idSaborTipoLiquido */, 0/* idExcepcion */,
									"" /* strCON */, "");
						}
					} else if (idEspecialidad > 0 && idEspecialidad2 > 0) {
						// Cuando la pizza es mitad y mitad hay que validar si tiene un valor extra
						double valorAdicional = (EspecialidadDAO.obtenerPrecioExcepcionEspecialidad(idEspecialidad,
								idProducto)) / 2;
						double valorAdicional2 = (EspecialidadDAO.obtenerPrecioExcepcionEspecialidad(idEspecialidad2,
								idProducto)) / 2;
						valorUnitario = valorUnitario + valorAdicional + valorAdicional2;
						if (precioGaseosa == 0) {
							detPedido = new DetallePedido(idProducto, idPedido, douCantidad, idEspecialidad,
									idEspecialidad2, valorUnitario, valorUnitario * cantidad, "" /* strAdiciones */ ,
									"" /* observacion */, idSaborTipoLiquido, idExcepcion, "" /* strCON */, "");
						} else if (precioGaseosa > 0) {
							detPedido = new DetallePedido(idProducto, idPedido, douCantidad, idEspecialidad,
									idEspecialidad2, valorUnitario, valorUnitario * cantidad, "" /* strAdiciones */ ,
									"" /* observacion */, 0 /* idSaborTipoLiquido */, idExcepcion, "" /* strCON */, "");
							int idProductoGas = SaborTipoLiquidoDAO
									.retornarProductoSaborTipoLiquido(idSaborTipoLiquido);
							detPedidoGaseosaAdi = new DetallePedido(idProductoGas, idPedido, douCantidad, 0, 0,
									precioGaseosa, precioGaseosa * cantidad, "" /* strAdiciones */ ,
									"" /* observacion */, 0/* idSaborTipoLiquido */, 0/* idExcepcion */,
									"" /* strCON */, "");
						}
					} else if (idEspecialidad == 0 && idEspecialidad2 == 0) {
						if (precioGaseosa == 0) {
							detPedido = new DetallePedido(idProducto, idPedido, douCantidad, 0, 0, valorUnitario,
									valorUnitario * cantidad, "" /* strAdiciones */ , "" /* observacion */,
									idSaborTipoLiquido, idExcepcion, "" /* strCON */, "");
						} else if (precioGaseosa > 0) {
							detPedido = new DetallePedido(idProducto, idPedido, douCantidad, 0, 0, valorUnitario,
									valorUnitario * cantidad, "" /* strAdiciones */ , "" /* observacion */,
									0 /* idSaborTipoLiquido */, idExcepcion, "" /* strCON */, "");
							int idProductoGas = SaborTipoLiquidoDAO
									.retornarProductoSaborTipoLiquido(idSaborTipoLiquido);
							detPedidoGaseosaAdi = new DetallePedido(idProductoGas, idPedido, douCantidad, 0, 0,
									precioGaseosa, precioGaseosa * cantidad, "" /* strAdiciones */ ,
									"" /* observacion */, 0/* idSaborTipoLiquido */, 0/* idExcepcion */,
									"" /* strCON */, "");
						}
					}
					int idDetallePedido = 0;
					if (detPedido.getIdproducto() == 0) {
						Correo correo = new Correo();
						CorreoElectronico infoCorreo = ControladorEnvioCorreo.recuperarCorreo("CUENTACORREOERROR",
								"CLAVECORREOERROR");
						ArrayList correos = new ArrayList();
						correo.setAsunto("ERROR GRAVE HOMOLOGACIÓN PRODUCTO DIDI EN PEDIDO  " + idOrdenComercio);
						String correoEle = "jubote1@gmail.com";
						correos.add(correoEle);
						correos.add("lidercontactcenter@pizzaamericana.com.co");
						correo.setContrasena(infoCorreo.getClaveCorreo());
						correo.setUsuarioCorreo(infoCorreo.getCuentaCorreo());
						correo.setMensaje(" Se tiene un problema creando el pedido duplicado de DIDI número  "
								+ idOrdenComercio + " en la homologación de producto.");
						ControladorEnvioCorreo contro = new ControladorEnvioCorreo(correo, correos);
						contro.enviarCorreo();
					} else {
						idDetallePedido = PedidoDAO.InsertarDetallePedido(detPedido);
						if (detPedidoGaseosaAdi.getIdproducto() > 0) {
							PedidoDAO.InsertarDetallePedido(detPedidoGaseosaAdi);
						}
						if (idProductoAcom > 0) {
							DetallePedido detPedidoAcomp = new DetallePedido(idProductoAcom, idPedido, douCantidad, 0,
									0, precioAcom, precioAcom * cantidad, "" /* strAdiciones */ , "" /* observacion */,
									0/* idSaborTipoLiquido */, 0/* idExcepcion */, "" /* strCON */, "");
							int idDetalleAcomp = PedidoDAO.InsertarDetallePedido(detPedidoAcomp);
							// Muy posiblemente como son productos acompañantes tienen productos incluidos
							for (int j = 0; j < productosIncluidos.size(); j++) {
								ProductoIncluido proIncTemp = productosIncluidos.get(j);
								if (proIncTemp.getIdproductopadre() == detPedidoAcomp.getIdproducto()) {
									// Realizamos una modificación para que la cantidad a incluir se debe
									// multiplicar por la cantidad de productos adicionados
									DetallePedido detPedidoInc = new DetallePedido(proIncTemp.getIdproductohijo(),
											idPedido, proIncTemp.getCantidad() * cantidad, 0, 0, 0, 0, "",
											"Producto Incluido-" + idDetalleAcomp, 0, 0 /* idexcepcion */, "", "");
									PedidoDAO.InsertarDetallePedido(detPedidoInc);
								}
							}
						}
					}
					// Realizamos modificación para agregar los acompañantes adicionales de
					// productos incluidos
					if (idDetallePedido > 0) {
						for (int j = 0; j < productosIncluidos.size(); j++) {
							ProductoIncluido proIncTemp = productosIncluidos.get(j);
							if (proIncTemp.getIdproductopadre() == detPedido.getIdproducto()) {
								// Realizamos una modificación para que la cantidad a incluir se debe
								// multiplicar por la cantidad de productos adicionados
								DetallePedido detPedidoInc = new DetallePedido(proIncTemp.getIdproductohijo(), idPedido,
										proIncTemp.getCantidad() * cantidad, 0, 0, 0, 0, "",
										"Producto Incluido-" + idDetallePedido, 0, 0 /* idexcepcion */, "", "");
								PedidoDAO.InsertarDetallePedido(detPedidoInc);
							}
						}
					}
				}

				// PROCESAMIENTO DE OTROS CAMPOS
				// PROPINA
				JSONObject price = (JSONObject) jsonOrderInfo.get("price");
				// Tratamos de detectar si hay descuento de domicilio y lo quitamos en la
				// factura, dado que si lo dan es llevandolo Didi
				try {
					descuentoDomicilio = (long) price.get("delivery_discount") / 100;
				} catch (Exception e) {
					descuentoDomicilio = 0;
				}
				JSONObject other_fees = (JSONObject) price.get("others_fees");
				try {
					propina = ((long) other_fees.get("tip") / 100);
				} catch (Exception e) {
					propina = 0;
				}
				int idProductoPropina = 0;
				if (propina > 0) {
					idProductoPropina = parCtrl.homologarProductoTiendaVirtual("Propina");
					DetallePedido detPedidoPropina = new DetallePedido(idProductoPropina, idPedido, 1, 0, 0, propina,
							propina * 1, "", "" /* observacion */, 0, 0, "", "");
					PedidoDAO.InsertarDetallePedido(detPedidoPropina);
				}
				// FORMA DE PAGO
				// Trabajamos con la extracción y homologación de la forma de pago
				int idFormaPago = 0;
				String formPago = "";
				if (tipoDelivery == 1) {
					formPago = "1-DIDI";
				} else {
					formPago = ((Long) jsonOrderInfo.get("pay_type")).toString() + "-DIDI";
				}
				idFormaPago = parCtrl.realizarHomologacionFormaPagoTiendaVirtual(formPago);
				if (idFormaPago == 0) {
					idFormaPago = 3;
					log = log + " "
							+ "No se pudo homologar la forma de pago fue puesto en PAGO-ONLINE, por favor revisar.";
				}
				// PROCESAMIENTO FINAL DEL PEDIDO
				int idEstadoPedido = 2;
				// Posteriormente realizamos los pasos para la finalización del pedido
				int tiempoPedido = TiempoPedidoDAO.retornarTiempoPedidoTienda(idTienda);
				double descuentoPedido = 0;
				double descuentoPropio = 0;
				double descuentoPlataforma = 0;
				String descuentoAsumido = "N";
				String marketPlace;
				if (tipoDelivery == 1) {
					marketPlace = "N";
				} else {
					marketPlace = "S";
				}
				String motivoDescuento = "";
				JSONArray descuentosArray = (JSONArray) jsonOrderInfo.get("promotions");
				// Realizamos Programación para temas de descuentos
				if (descuentosArray == null) {

				} else {
					for (int k = 0; k < descuentosArray.size(); k++) {
						JSONObject descuentoTemp = (JSONObject) descuentosArray.get(k);
						// Convertimos el valor del descuento
						Double desTemp = 0.0;
						try {
							desTemp = (double) ((long) descuentoTemp.get("promo_discount") / 100);
						} catch (Exception e) {
							desTemp = 0.0;
						}
						// Traemos el valor del descuento subsidiado por la tienda
						Double desSubTienda = 0.0;
						try {
							desSubTienda = (double) ((long) descuentoTemp.get("shop_subside_price") / 100);
						} catch (Exception e) {
							desSubTienda = 0.0;
						}
						descuentoPedido = descuentoPedido + desTemp;
						descuentoPropio = descuentoPropio + desSubTienda;
						descuentoPlataforma = descuentoPlataforma + (desTemp - desSubTienda);
					}
				}
				// Le quitaremos si hay descuento de domicilio
				descuentoPedido = descuentoPedido - descuentoDomicilio;
				// Le quitaremos el descuento de domicilio si lo hay
				descuentoPlataforma = descuentoPlataforma - descuentoDomicilio;
				// Debemos insertar la marcación del pedido RAPPI
				MarcacionPedido marPedido = new MarcacionPedido(idPedido, 1, idOrdenComercio.toString(),
						descuentoPropio, motivoDescuento, marketPlace, descuentoAsumido, descuentoPlataforma,
						tarifaServicio, propina, log);
				MarcacionPedidoDAO.InsertarMarcacionPedido(marPedido);
				// Realizamos un cambio temporal para evitar las diferencias pero igual seguirán
				// llegando los correos
				double valorTotalFinalizar = FinalizarPedidoTiendaVirtual(idPedido, idFormaPago, idCliente,
						tiempoPedido, "S", descuentoPedido, "DESCUENTOS GENERALES DIARIOS", (valorTotalContact),
						pedidoProgramado, horaProgramado, idEstadoPedido);

				// Auditoria en sombra paralela para DIDI
				try {
					capaControladorCC.motor.EnrutadorCanalesMotor.ModoMotor modoMotorDidi = 
							capaControladorCC.motor.EnrutadorCanalesMotor.obtenerModo(null, "DIDI", idTienda);
					if (modoMotorDidi == capaControladorCC.motor.EnrutadorCanalesMotor.ModoMotor.PARALELO) {
						capaControladorCC.motor.EnrutadorCanalesMotor.auditarDidiParalelo(
								detalleOrdenArray, jsonOrderInfo, idTienda, idCliente, idTipoPedido,
								pedidoProgramado, horaProgramado, idPedido, idOrdenComercio.longValue(),
								descuentoPedido, tipoDelivery, valorTotalFinalizar);
					}
				} catch (Throwable tParalelo) {
					// No interrumpe jamas produccion
				}
				// En este punto indicaremos el estado de la variablea para envío automático a
				// tienda
				String automaticoDidi = ParametrosDAO.retornarValorAlfanumerico("AUTOMATICODIDI");
				if (automaticoDidi.equals(new String(""))) {
					automaticoDidi = "N";
				}
				if (automaticoDidi.equals(new String("S"))) {
					// Realizamos la aceptación del pedido y el envío a la tienda
					aceptarPedidoIntegracionDIDI(idOrdenComercio);
					// Realizamos el envío del pedido a tienda
					boolean respuestaProceso = enviarPedidoTiendaBatchPlataforma(idPedido, idFormaPago,
							valorTotalFinalizar, valorTotalFinalizar, idCliente, 0, tiempoPedido, descuentoPedido,
							"DESCUENTOS-GENERALES-DIARIOS", horaProgramado, "S", idTienda);
					// FinalizarPedidoReenvio(idPedido, idFormaPago, valorTotalFinalizar,
					// valorTotalFinalizar, idCliente, 0, tiempoPedido, "AUTOMATICO", true);
				}
			} else if (tipoOrden.equals(new String("deliveryStatus"))) {
				// Descomponemos la información en order_detail,customer,store
				String data = (String) jsonGeneral.get("data").toString();
				Object objParserData = parser.parse(data);
				JSONObject jsonData = (JSONObject) objParserData;
				// Comenzamos a extraer la informacion que allí viene
				idOrdenComercio = new BigInteger((String) (jsonData.get("order_id").toString()));
				long deliveryStatus = (long) (jsonData.get("delivery_status"));
				String nombreDomi = "";
				String telDomi = "";
				// El cambio se le lleva a la tienda por HTTP, y queda anotado en
				// didi_estado_pendiente con su resultado. Antes esto iba suelto
				// aqui y el catch hacia solo un println: si la tienda no
				// contestaba, el pedido se quedaba sin subir de estado, no se
				// reintentaba y no habia donde verlo. Ver DidiEntregaTiendaCtrl.
				if (deliveryStatus == DidiEntregaTiendaCtrl.RECOGIO
						|| deliveryStatus == DidiEntregaTiendaCtrl.ENTREGO) {
					nombreDomi = (String) (jsonData.get("rider_name").toString());
					telDomi = (String) (jsonData.get("rider_phone").toString());
					Pedido pedEvento = PedidoDAO.ConsultaPedidoXOrden(idOrdenComercio);
					if (pedEvento != null && pedEvento.getTienda() != null) {
						DidiEntregaTiendaCtrl.registrarYEntregar(idOrdenComercio, (int) deliveryStatus,
								pedEvento.getTienda().getIdTienda(), pedEvento.getNumposheader());
					} else {
						System.out.println("DiDi deliveryStatus " + deliveryStatus
								+ ": no se encontro el pedido de la orden " + idOrdenComercio);
					}
				}
			} else if (tipoOrden.equals(new String("orderCancel"))) {
				// Descomponemos la información en order_detail,customer,store
				String data = (String) jsonGeneral.get("data").toString();
				Object objParserData = parser.parse(data);
				JSONObject jsonData = (JSONObject) objParserData;
				// Comenzamos a extraer la informacion que allí viene
				idOrdenComercio = new BigInteger((String) (jsonData.get("order_id").toString()));
				// Validamos si la orden ya fue anulada
				boolean ordenCancelada = PedidoDAO.validarCancelacionPlataforma(idOrdenComercio);
				if (!ordenCancelada) {
					// Se debe marcar la orden como cancelada
					PedidoDAO.marcarCancelacionPlataforma(idOrdenComercio);
					
					Pedido pedEvento = PedidoDAO.ConsultaPedidoXOrden(idOrdenComercio);
					
					String mensaje = ParametrosDAO.retornarValorAlfanumerico("MSG_CANCELACION");
					String nombreOrigen = "DIDI";
					mensaje = mensaje.replace("{nombreOrigen}", nombreOrigen);
					mensaje = mensaje.replace("{orderComercio}", String.valueOf(idOrdenComercio));
					mensaje = mensaje.replace("{orderInterno}", String.valueOf( pedEvento.getIdpedido()));
					
					Notificaciones notificacion = new Notificaciones(mensaje);
					notificacion.setOrigen(nombreOrigen);
					notificacion.setIdpedido(pedEvento.getIdpedido());
					int idNotificacion = PedidoDAO.insertarNotificacion(notificacion);

					if (idNotificacion > 0) {
					    notificacion.setId(idNotificacion);
					    notificacion.setFechaHora(new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new java.util.Date()));
					    NotificacionSocket.enviarATodos(notificacion);
					}
					//guardar notificacion en la BD de la tienda
					notificacion.setIdpedido(pedEvento.getNumposheader());
					registrarNotificacionATiendaAsync(pedEvento.getIdtienda(), notificacion);

				}
			}
		} catch (Exception e) {
			System.out.println("Se presentaron problemas en la descomposión del JSON inicial" + e.toString());
		}
		// Preparamos la respuesta para que DIDI no mande más eventos de Pedidos
		JSONObject respJSON = new JSONObject();
		respJSON.put("errno", 0);
		respJSON.put("errmsg", "ok");
		System.out.println(respJSON.toJSONString());
		return (respJSON.toJSONString());
	}

	public String obtenerEstadisticasPromocion(String fechaInicial, String fechaFinal, boolean consolFecha,
			boolean consolTienda, int idTienda) {
		ArrayList<EstadisticaPromocion> estadisticas = EstadisticaPromocionDAO
				.obtenerEstadisticasPromocion(fechaInicial, fechaFinal, consolFecha, consolTienda, idTienda);
		JSONObject tempJSON = new JSONObject();
		JSONArray respuesta = new JSONArray();
		for (EstadisticaPromocion estTemp : estadisticas) {
			tempJSON = new JSONObject();
			tempJSON.put("fecha", estTemp.getFecha());
			tempJSON.put("idtienda", estTemp.getIdTienda());
			tempJSON.put("idpromocion", estTemp.getIdPromocion());
			tempJSON.put("tiendavirtual", estTemp.getTiendaVirtual());
			tempJSON.put("contact", estTemp.getContact());
			tempJSON.put("total", estTemp.getTotal());
			tempJSON.put("promocion", estTemp.getPromocion());
			respuesta.add(tempJSON);
		}
		return (respuesta.toJSONString());
	}

	public String obtenerEstadisticasPlataformas(String fechaInicial, String fechaFinal) {
		ArrayList<Estadistica> estadisticas = PedidoDAO.obtenerEstadisticasPlataforma(fechaInicial, fechaFinal);
		JSONObject tempJSON = new JSONObject();
		JSONArray respuesta = new JSONArray();
		for (Estadistica estTemp : estadisticas) {
			tempJSON = new JSONObject();
			tempJSON.put("fuente", estTemp.getEstadistica());
			tempJSON.put("cantidadpedidos", estTemp.getCantidad());
			tempJSON.put("totalventa", estTemp.getTotal());
			respuesta.add(tempJSON);
		}
		return (respuesta.toJSONString());
	}

	public String reemplazarFechaProgCRMBOT(String fecha) {
		fecha = fecha.replace(".", "/");
		fecha = fecha.replace("-", "/");
		return (fecha);
	}

	public String aceptarPedidoIntegracionRAPPI(long idOrdenComercio) throws IOException {
		JSONObject respJSON = new JSONObject();
		boolean respuesta = false;
		IntegracionCRM intCRM = IntegracionCRMDAO.obtenerInformacionIntegracion("RAPPI");
		String strBody = "";
		OkHttpClient client = utilidadesCC.ClientesHttp.ok();
		okhttp3.MediaType mediaType = okhttp3.MediaType.parse("application/json");
		RequestBody body = RequestBody.create(mediaType, strBody);
		Request request = new Request.Builder()
				.url("https://services.rappi.com/api/v2/restaurants-integrations-public-api/orders/" + idOrdenComercio
						+ "/take")
				.put(body).addHeader("x-authorization", "bearer " + intCRM.getAccessToken()).build();
		try {
			okhttp3.Response response = client.newCall(request).execute();
			String respuestaJSON = response.body().string();
			System.out.println("1 " + response.toString());
			// Realizamos el procesamiento del JSON
			if (response.code() == 200) {
				// Marcamos en el sistema el pedido como ACEPTADO EN RAPPI
				PedidoDAO.marcarEnviadoPedidoRappi(idOrdenComercio);
				respJSON.put("respuesta", "OK");
			} else {
				respJSON.put("respuesta", "NOK");
			}
//			JSONParser parser = new JSONParser();
//			
//			Object objParser = parser.parse(respFinal);
//			JSONObject jsonGeneral = (JSONObject) objParser;
//			long codigoRespuesta = (long)jsonGeneral.get("code");
//			if(codigoRespuesta == 200)
//			{
//				respuesta = true;
//			}
		} catch (Exception e) {
			System.out.println(e.toString());
			respJSON.put("respuesta", "NOK");
		}
		return (respJSON.toJSONString());
	}

	/**
	 * Método que se encarga de aceptar el pedido en la plataforma de DIDI, una vez
	 * ingresa por la API
	 * 
	 * @param idOrdenComercio
	 * @return
	 * @throws IOException
	 */
	public String aceptarPedidoIntegracionDIDI(BigInteger idOrdenComercio) throws IOException {
		JSONObject respJSON = new JSONObject();
		boolean respuesta = false;
		// Obtejemos la información del Pedido
		Pedido pedCons = PedidoDAO.ConsultaPedidoXOrden(idOrdenComercio);
		IntegracionCRM intCRM = IntegracionCRMDAO.obtenerInformacionIntegracionXTienda("DIDI",
				pedCons.getTienda().getIdTienda());
		// Creamos el JSON para consumir el servicio
		String jsonData = "{  \"auth_token\": \"" + intCRM.getAccessToken() + "\",\n" + "  \"order_id\": "
				+ idOrdenComercio + "\n" + "}";
		// Realizamos la invocación mediante el uso de HTTPCLIENT
		HttpClient client = utilidadesCC.ClientesHttp.apache();
		String rutaURLDIDI = "https://openapi.didi-food.com/v1/order/order/confirm";
		HttpPost request = new HttpPost(rutaURLDIDI);
		try {
			request.setHeader("Accept", "application/json");
			request.setHeader("Content-type", "application/json");
			// Fijamos los parámetros
			// pass the json string request in the entity
			HttpEntity entity = new ByteArrayEntity(jsonData.getBytes("UTF-8"));
			request.setEntity(entity);
			// request.setEntity(new UrlEncodedFormEntity(postParameters, "UTF-8"));
			HttpResponse responseFinPed = client.execute(request);
			String datosJSON = "";
			try {
				if (responseFinPed.getEntity() != null) {
					datosJSON = EntityUtils.toString(responseFinPed.getEntity(), StandardCharsets.UTF_8);
				}
			} finally {
				EntityUtils.consumeQuietly(responseFinPed.getEntity());
			}
			System.out.println(datosJSON);

			// Los datos vienen en un arreglo, debemos de tomar el primer valor como lo
			// hacemos en la parte gráfica
			JSONParser parser = new JSONParser();
			Object objParser = parser.parse(datosJSON);
			JSONObject jsonGeneral = (JSONObject) objParser;
			boolean resultado = (boolean) jsonGeneral.get("data");
			if (resultado) {
				PedidoDAO.marcarEnviadoPedidoDidi(idOrdenComercio);
				respJSON.put("respuesta", "OK");
			} else {
				respJSON.put("respuesta", "NOK");
			}
		} catch (Exception e) {
			respJSON.put("respuesta", "NOK");
			System.out.println(e.toString());
		}
		return (respJSON.toJSONString());
	}

	public String consultarPedidosPendientesRAPPI(String fecha) {
		boolean respuesta = PedidoDAO.consultarPedidosPendientesRAPPI(fecha);
		JSONObject respJSON = new JSONObject();
		respJSON.put("resultado", respuesta);
		return (respJSON.toJSONString());
	}

	public void envioCorreoNotificacion(String correo, String asunto, String mensaje) {
		Correo correoError = new Correo();
		CorreoElectronico infoCorreo = ControladorEnvioCorreo.recuperarCorreo("CUENTACORREOERROR", "CLAVECORREOERROR");
		ArrayList correos = new ArrayList();
		correoError.setAsunto(asunto);
		correos.add(correo);
		correoError.setContrasena(infoCorreo.getClaveCorreo());
		correoError.setUsuarioCorreo(infoCorreo.getCuentaCorreo());
		correoError.setMensaje(mensaje);
		ControladorEnvioCorreo contro = new ControladorEnvioCorreo(correoError, correos);
		contro.enviarCorreo();
	}

	/**
	 * Método que nos servirá como base para el envío del correo de la tarjeta
	 * regalo
	 */
	public void envioCorreoTarjetaRegalo() {
		String cuentaCorreo = ParametrosDAO.retornarValorAlfanumerico("CUENTACORREOWOMPI");
		String claveCorreo = ParametrosDAO.retornarValorAlfanumerico("CLAVECORREOWOMPI");
		String imagenWompi = ParametrosDAO.retornarValorAlfanumerico("IMAGENPAGOWOMPI");
		Correo correo = new Correo();
		correo.setAsunto("PIZZA AMERICANA - NUEVA TARJETA REGALO");
		correo.setContrasena(claveCorreo);
		correo.setUsuarioCorreo(cuentaCorreo);
		String mensajeCuerpoCorreo = "" + "<!DOCTYPE html>\n" + "<html lang=\"en\">\n" + "\n" + "<head>\n"
				+ "  <meta charset=\"UTF-8\">\n"
				+ "  <meta name=\"viewport\" content=\"width=device-width, initial-scale=1.0\">\n"
				+ "  <title>Pizza Americana | Tarjeta de regalo</title>\n"
				+ "  <link rel=\"shortcut icon\" href=\"https://pizzaamericana.co/wp-content/uploads/2023/07/logo.png\">\n"
				+ "</head>\n" + "\n" + "<body>\n" + "  <div  style=\"background-color:#dadada\">\n"
				+ "  <table width=\"100%\" cellspacing=\"0\" cellpadding=\"0\"\n"
				+ "    style=\"border-collapse:collapse;border-spacing:0px;width:100%;height:100%;background:repeat center top;margin:0;padding:0;\">\n"
				+ "    <tbody>\n" + "      <tr>\n" + "        <td valign=\"top\" style=\"margin:0;padding:0\">\n" + "\n"
				+ "          <table cellspacing=\"0\" cellpadding=\"0\" align=\"center\"\n"
				+ "            style=\"border-collapse:collapse;border-spacing:0px;table-layout:fixed!important;width:100%\">\n"
				+ "            <tbody>\n" + "              <tr>\n"
				+ "                <td align=\"center\" style=\"margin:0;padding:0\">\n"
				+ "                  <table cellspacing=\"0\" cellpadding=\"0\" bgcolor=\"#fff\" align=\"center\"\n"
				+ "                    style=\"border-collapse:collapse;border-spacing:0px;width:700px\">\n"
				+ "                    <tbody>\n" + "                      <tr>\n"
				+ "                        <td align=\"left\" style=\"margin:0;padding:0\">\n"
				+ "                          <table width=\"100%\" cellspacing=\"0\" cellpadding=\"0\" role=\"presentation\"\n"
				+ "                            style=\"border-collapse:collapse;border-spacing:0px\">\n"
				+ "                            <tbody>\n" + "                              <tr>\n"
				+ "                                <td align=\"center\" style=\"font-size:0px;margin:0;padding:0\"><a href=\"\"\n"
				+ "                                    style=\"text-decoration:underline;color:#2cb543;font-size:14px\" target=\"_blank\">\n"
				+ "                                    <img src=\"https://pizzaamericana.co/wp-content/uploads/2023/07/head.jpeg\" alt=\"\"\n"
				+ "                                      style=\"display:block;outline:none;text-decoration:none;border:0\" width=\"700\"\n"
				+ "                                      title=\"Descubre nuestras marcas\"></a></td>\n"
				+ "                              </tr>\n" + "                            </tbody>\n"
				+ "                          </table>\n" + "                        </td>\n"
				+ "                      </tr>\n" + "                      <tr>\n"
				+ "                        <td align=\"center\" bgcolor=\"#00bdaf\"\n"
				+ "                          style=\"background-color:#12296f;margin:0;padding:0px 0px 0px 0px\"><img src=\"https://pizzaamericana.co/wp-content/uploads/2023/07/centro.jpeg\"\n"
				+ "                            alt=\"\" style=\"display:block;outline:none;text-decoration:none;border:0\" width=\"695\"\n"
				+ "                            >\n"
				+ "                          <table cellspacing=\"0\" cellpadding=\"0\" width=\"100%\"\n"
				+ "                            style=\"border-collapse:collapse;border-spacing:0px\">\n"
				+ "                            <tbody>\n" + "                              <tr>\n"
				+ "                                <td align=\"left\" style=\"width:650px;margin:0;padding:0\">\n"
				+ "                                  <table width=\"100%\" cellspacing=\"0\" cellpadding=\"0\" role=\"presentation\"\n"
				+ "                                    style=\"border-collapse:collapse;border-spacing:0px\">\n" + "\n"
				+ "                              </tr>\n" + "                          </table>\n"
				+ "                        </td>\n" + "                      </tr>\n" + "                    </tbody>\n"
				+ "                  </table>\n" + "                </td>\n" + "              </tr>\n" + "\n"
				+ "              <tr>\n"
				+ "                <td align=\"left\" bgcolor=\"#fff\" style=\"margin:0;padding:0 0 50px\">\n"
				+ "                  <table cellspacing=\"0\" cellpadding=\"0\" width=\"100%\"\n"
				+ "                    style=\"border-collapse:collapse;border-spacing:0px\">\n"
				+ "                    <tbody>\n" + "                      <tr>\n"
				+ "                        <td align=\"center\" style=\"width:700px;margin:0;padding:0\">\n"
				+ "                          <table  cellspacing=\"0\" cellpadding=\"0\" role=\"presentation\"\n"
				+ "                            style=\"border-collapse:collapse;border-spacing:0px\">\n"
				+ "                            <tbody>\n" + "                              <tr>\n"
				+ "                                <td align=\"left\" bgcolor=\"#D00000\"\n"
				+ "                                  style=\"background-color:#12296f;padding:20px 20px 60px 20px;\">\n"
				+ "\n" + "                                  <table cellspacing=\"0\" cellpadding=\"0\" align=\"left\"\n"
				+ "                                    style=\"border-collapse:collapse;border-spacing:0px;float:left\">\n"
				+ "                                    <tbody>\n" + "                                      <tr>\n"
				+ "                                        <td align=\"left\" style=\"width:315px;margin:0;padding:0\">\n"
				+ "                                          <table width=\"100%\" cellspacing=\"0\" cellpadding=\"0\" bgcolor=\"#D00000\"\n"
				+ "                                            style=\"border-collapse:separate;border-spacing:0px;border-radius:8px\"\n"
				+ "                                            role=\"presentation\">\n"
				+ "                                            <tbody>\n"
				+ "                                              <tr>\n"
				+ "                                                <td align=\"left\" style=\"margin:0;padding:10px 0\">\n"
				+ "                                                  <table width=\"100%\"\n"
				+ "                                                    style=\"border-collapse:collapse;border-spacing:0px;border-radius:8px\"\n"
				+ "                                                    role=\"presentation\">\n"
				+ "                                                    <tbody>\n"
				+ "                                                      <tr>\n"
				+ "                                                        <td style=\"margin:0;padding:20px 20px 20px 0px\" align=\"center\">\n"
				+ "                                                          <img src=\"https://pizzaamericana.co/wp-content/uploads/2023/07/disponible.png\" alt=\"10%\"\n"
				+ "                                                            style=\"display:block;outline:none;text-decoration:none;font-size:12px;border:0\"\n"
				+ "                                                            width=\"300\" title=\"10%\" ></td>\n"
				+ "\n" + "                                                      </tr>\n"
				+ "                                                    </tbody>\n"
				+ "                                                  </table>\n"
				+ "                                                </td>\n"
				+ "                                              </tr>\n"
				+ "                                              <tr>\n"
				+ "                                                <td align=\"left\" style=\"margin:0;padding:0 10px\">\n"
				+ "                                                  <table width=\"100%\"\n"
				+ "                                                    style=\"border-collapse:collapse;border-spacing:0px;border-radius:8px\"\n"
				+ "                                                    role=\"presentation\">\n"
				+ "                                                    <tbody>\n"
				+ "                                                      <tr>\n"
				+ "                                                        <td style=\"color:#ffffff;margin:0;padding:0\" align=\"center\">\n"
				+ "                                                          <table width=\"100%\"\n"
				+ "                                                            style=\"border-collapse:collapse;border-spacing:0px;border-radius:8px\"\n"
				+ "                                                            role=\"presentation\" bgcolor=\"#D00000\">\n"
				+ "                                                            <tbody>\n"
				+ "                                                              <tr>\n" + "\n"
				+ "                                                              </tr>\n"
				+ "                                                            </tbody>\n"
				+ "                                                          </table>\n"
				+ "                                                        </td>\n"
				+ "                                                      </tr>\n"
				+ "                                                    </tbody>\n"
				+ "                                                  </table>\n"
				+ "                                                </td>\n"
				+ "                                              </tr>\n"
				+ "                                              <tr>\n" + "\n"
				+ "                                              </tr>\n"
				+ "                                            </tbody>\n"
				+ "                                          </table>\n"
				+ "                                        </td>\n" + "                                      </tr>\n"
				+ "                                    </tbody>\n" + "                                  </table>\n"
				+ "\n"
				+ "                                  <table cellpadding=\"0\" cellspacing=\"0\" align=\"right\"\n"
				+ "                                    style=\"border-collapse:collapse;border-spacing:0px;float:right\">\n"
				+ "                                    <tbody>\n" + "                                      <tr>\n"
				+ "                                        <td align=\"left \" style=\"width:315px;margin:0;padding:0\">\n"
				+ "                                          <table width=\"100%\" cellspacing=\"0\" cellpadding=\"0\" bgcolor=\"#D00000\"\n"
				+ "                                            style=\"border-collapse:separate;border-spacing:0px;border-radius:8px\"\n"
				+ "                                            role=\"presentation\">\n"
				+ "                                            <tbody>\n"
				+ "                                              <tr>\n"
				+ "                                                <td align=\"left\" style=\"margin:0;padding:0px\">\n"
				+ "                                                  <table width=\"100%\"\n"
				+ "                                                    style=\"border-collapse:collapse;border-spacing:0px;border-radius:8px\"\n"
				+ "                                                    role=\"presentation\">\n"
				+ "                                                    <tbody>\n"
				+ "                                                      <tr>\n"
				+ "                                                        <td style=\"margin:0;padding:0px 0px 0px 0px\" width=\"90px;\"\n"
				+ "                                                          align=\"center\"><img src=\"https://pizzaamericana.co/wp-content/uploads/2023/07/invitacion.png\" alt=\"10%\"\n"
				+ "                                                            style=\"display:block;outline:none;text-decoration:none;font-size:12px;border:0\"\n"
				+ "                                                            width=\"300\" title=\"10%\" ></td>\n"
				+ "\n" + "                                                      </tr>\n"
				+ "                                                    </tbody>\n"
				+ "                                                  </table>\n"
				+ "                                                </td>\n"
				+ "                                              </tr>\n"
				+ "                                              <tr>\n"
				+ "                                                <td align=\"left\" style=\"margin:0;padding:0 10px\">\n"
				+ "                                                  <table width=\"100%\"\n"
				+ "                                                    style=\"border-collapse:collapse;border-spacing:0px;border-radius:8px\"\n"
				+ "                                                    role=\"presentation\">\n"
				+ "                                                    <tbody>\n"
				+ "                                                      <tr>\n"
				+ "                                                        <td style=\"color:#ffffff;margin:0;padding:0\" align=\"center\">\n"
				+ "                                                          <table width=\"100%\"\n"
				+ "                                                            style=\"border-collapse:collapse;border-spacing:0px;border-radius:8px\"\n"
				+ "                                                            role=\"presentation\" bgcolor=\"#333333\">\n"
				+ "                                                            <tbody>\n"
				+ "                                                              <tr>\n" + "\n"
				+ "                                                              </tr>\n"
				+ "                                                            </tbody>\n"
				+ "                                                          </table>\n"
				+ "                                                        </td>\n"
				+ "                                                      </tr>\n"
				+ "                                                    </tbody>\n"
				+ "                                                  </table>\n"
				+ "                                                </td>\n"
				+ "                                              </tr>\n"
				+ "                                              <tr>\n" + "\n"
				+ "                                              </tr>\n"
				+ "                                            </tbody>\n"
				+ "                                          </table>\n"
				+ "                                        </td>\n" + "                                      </tr>\n"
				+ "                                    </tbody>\n" + "                                  </table>\n"
				+ "\n" + "                                </td>\n" + "                              </tr>\n"
				+ "                              <tr>\n"
				+ "                                <td align=\"center\" style=\"font-size:0px;margin:0;padding:0\"><a href=\"\"\n"
				+ "                                    style=\"text-decoration:underline;color:#2cb543;font-size:14px\" target=\"_blank\">\n"
				+ "                                    <img src=\"https://pizzaamericana.co/wp-content/uploads/2023/07/tarjeta.png\" alt=\"\"\n"
				+ "                                      style=\"display:block;outline:none;text-decoration:none;border:0\" width=\"700\"\n"
				+ "                                      ></a></td>\n" + "                              </tr>\n"
				+ "                            </tbody>\n" + "                          </table>\n"
				+ "                        </td>\n" + "                      </tr>\n" + "                    </tbody>\n"
				+ "                  </table>\n" + "                </td>\n" + "              </tr>\n" + "\n" + "\n"
				+ "            </tbody>\n" + "          </table>\n" + "        </td>\n" + "      </tr>\n"
				+ "    </tbody>\n" + "  </table>\n" + "  <table cellspacing=\"0\" cellpadding=\"0\" align=\"center\"\n"
				+ "    style=\"border-collapse:collapse;border-spacing:0px;table-layout:fixed!important;width:100%;background:repeat center top\"\n"
				+ "    bgcolor=\"transparent\">\n" + "    <tbody>\n" + "      <tr>\n"
				+ "        <td align=\"center\" style=\"margin:0;padding:0\">\n"
				+ "          <table cellspacing=\"0\" cellpadding=\"0\" bgcolor=\"#ffffff\" align=\"center\"\n"
				+ "            style=\"border-collapse:collapse;border-spacing:0px;width:700px\">\n"
				+ "            <tbody>\n" + "\n" + "              <tr>\n" + "                <td\n"
				+ "                  style=\"border-bottom-width:1px;border-bottom-color:#d4d4d4;border-bottom-style:solid;height:1px;width:100%;margin:0px;padding:0\">\n"
				+ "                </td>\n" + "              </tr>\n" + "              <tr>\n"
				+ "                <td align=\"left\" style=\"margin:0;padding:25px\">\n"
				+ "                  <table cellpadding=\"0\" cellspacing=\"0\" align=\"right\"\n"
				+ "                    style=\"border-collapse:collapse;border-spacing:0px;float:right\">\n"
				+ "                    <tbody>\n" + "                      <tr>\n"
				+ "                        <td align=\"center\" style=\"margin:0px;padding:0\"><a href=\"https://www.facebook.com/pizzaamericana.co/\"\n"
				+ "                            style=\"text-decoration:underline;color:#ffffff;font-size:14px\" target=\"_blank\"\n"
				+ "                            data-saferedirecturl=\"https://www.google.com/url?q=https://clicks.dafiti.com.br/f/a/rf0LPIGXdtGETFTSXh6zNQ~~/AAQRxQA~/RgRmh8RPP0QoaHR0cHM6Ly93d3cuZmFjZWJvb2suY29tL0RhZml0aUNvbG9tYmlhL1cDc3BjQgpknFA_pWRr8JDKUhNpc2Fnb21leDFAZ21haWwuY29tWAQAAAAX&amp;source=gmail&amp;ust=1688823890066000&amp;usg=AOvVaw1ocBcnSwRNwIiUe1Lh0zkz\"><img\n"
				+ "                              src=\"https://ci3.googleusercontent.com/proxy/mu-6DMoAJnxMFkDL9kaIk8CRcttJbOlzsgzSUhJMCXIS9Ilh4oNh0qiLhtSVTFcs0LCGV9sRCq7t7Eh70sKwG-eEKFwyHOrqrUVLyRwEnJ6vbZccSreMu71nAYX_-u7voJsg7oDYPt5YwsmhA0NnQb9GR5svs63X-Y8W2qyrHAGLA9ZtoCw1Qh1jNxY=s0-d-e1-ft#https://braze-images.com/appboy/communication/assets/image_assets/images/63852800a6e49e028b8a226f/original.png?1669670912\"\n"
				+ "                              alt=\"\" style=\"display:block;outline:none;text-decoration:none;border:0\" width=\"35\"\n"
				+ "                              ></a></td>\n"
				+ "                        <td align=\"center\" style=\"margin:0;padding:0\"><a href=\"https://www.instagram.com/pizzaamericana.co/\"\n"
				+ "                            style=\"text-decoration:underline;color:#ffffff;font-size:14px\" target=\"_blank\"\n"
				+ "                            data-saferedirecturl=\"https://www.google.com/url?q=https://clicks.dafiti.com.br/f/a/vEeFigdToJ0a3DRMKx3abA~~/AAQRxQA~/RgRmh8RPP0QqaHR0cHM6Ly93d3cuaW5zdGFncmFtLmNvbS9kYWZpdGlfY29sb21iaWEvVwNzcGNCCmScUD-lZGvwkMpSE2lzYWdvbWV4MUBnbWFpbC5jb21YBAAAABc~&amp;source=gmail&amp;ust=1688823890066000&amp;usg=AOvVaw05bTRB_XKRN_E7FbsBGze0\"><img\n"
				+ "                              src=\"https://ci3.googleusercontent.com/proxy/w2vXwr7Z5-cC_q9e-cb0fBvZBGifjsSqMO9silKMWsDZUroVShWW4a6_QNltUVYTnPSqe9Qh_yUAW6x4UsnDkW9GgrTsgMhxY3iexyzFY0A99Rcq0y1Y0Q6btTVG5YZaHsKLEMKSFB0LHycmqKLMNsGS64UkXkxODxziFGc9R7PXIzepfWK7WbEcMAs=s0-d-e1-ft#https://braze-images.com/appboy/communication/assets/image_assets/images/6385280009c09932b81ed700/original.png?1669670912\"\n"
				+ "                              alt=\"\" style=\"display:block;outline:none;text-decoration:none;border:0\" width=\"35\"\n"
				+ "                              ></a></td>\n" + "\n" + "                      </tr>\n"
				+ "                    </tbody>\n" + "                  </table>\n" + "\n" + "                </td>\n"
				+ "              </tr>\n" + "              <tr>\n"
				+ "                <td align=\"center\" bgcolor=\"#000\"\n"
				+ "                  style=\"margin:0;padding:10px 25px;color:white;font-family:arial,'helvetica neue',helvetica,sans-serif;font-size:15px\">\n"
				+ "                  <strong>CONDICIONES Y RESTRICCIONES</strong></td>\n" + "              </tr>\n"
				+ "              <tr>\n"
				+ "                <td align=\"left\" style=\"margin:0;padding:25px;background-color:#ffd53d;\">\n"
				+ "                  <table cellspacing=\"0\" cellpadding=\"0\" width=\"100%\"\n"
				+ "                    style=\"border-collapse:collapse;border-spacing:0px\">\n"
				+ "                    <tbody>\n" + "                      <tr>\n"
				+ "                        <td align=\"left\"\n"
				+ "                          style=\"color:#1d1c1c;margin:0;padding:0;font-family:arial,'helvetica neue',helvetica,sans-serif;font-size:18px\">\n"
				+ "\n" + "                          <ul>\n"
				+ "                            <li>La tarjeta válida al portador.</li>\n"
				+ "                            <li>Puedes redimir nuestra tarjeta de regalo en nuestro Contact Center <strong>(604 4444\n"
				+ "                                553)</strong> o a través de nuestras tiendas físicas.</li>\n"
				+ "                            <li>Al momento de realizar la compra debes indicar que la forma de pago será nuestra Tarjeta\n"
				+ "                              Pizza Americana.</li>\n"
				+ "                            <li>La tarjeta tendrá una validez de 1 año, a partir de la fecha de compra.</li>\n"
				+ "                            <li>Si tu pedido es a domicilio asegúrese de indicar esta forma de pago dado que su tarjeta\n"
				+ "                              deberá ser validada en el datáfono.</li>\n"
				+ "                            <li>Puedes recargar esta tarjeta nuevamente en cualquiera de nuestras tiendas fisicas,\n"
				+ "                              cuando el saldo inicial se acabe.</li>\n"
				+ "                          </ul>\n" + "                        </td>\n"
				+ "                      </tr>\n" + "                    </tbody>\n" + "\n"
				+ "                  </table>\n" + "                </td>\n" + "              </tr>\n"
				+ "            </tbody>\n" + "          </table>\n" + "        </td>\n" + "      </tr>\n"
				+ "    </tbody>\n" + "  </table>\n" + "  </td>\n" + "  </tr>\n" + "  </tbody>\n" + "  </table>\n"
				+ "</div>\n" + "</body>\n" + "\n" + "</html>";
		correo.setMensaje(mensajeCuerpoCorreo);
		// FIJACIÓN DE ENVÍO DE CORREO
		ArrayList correos = new ArrayList();
		// String correoEle = "leidyjtorog@gmail.com";
		ArrayList correosEnviar = PedidoDAO.obtenerCorreosEnvioMasivoCorreo();
		String correoTemporal = "";
		ControladorEnvioCorreo contro;
		for (int i = 0; i < correosEnviar.size(); i++) {
			correoTemporal = (String) correosEnviar.get(i);
			correos = new ArrayList();
			correos.add(correoTemporal);
			contro = new ControladorEnvioCorreo(correo, correos);
			contro.enviarCorreo();
			// Realizar un delay de 15 segundos para no hacer un envío masivo de correos
			try {
				// Ponemos a "Dormir" el programa durante los ms que queremos
				Thread.sleep(15 * 1000);
			} catch (Exception e) {
				System.out.println(e);
			}
		}
	}

	/**
	 * Métod que se encargará de refrescar el auth_token en la plataforma de DIDI,
	 * este método se realiza mediante el llamado GET por lo tanto los parámetros
	 * van en la URL, se realizan 2 llamados el primero de refrescar el token y el
	 * segundo de tomar el auth_token y almacenarlo
	 * 
	 * @param plataforma
	 * @throws IOException
	 */
	public void actualizarTokenIntegracionDIDI(String plataforma) throws IOException {
		ArrayList<IntegracionCRM> integraciones = IntegracionCRMDAO.obtenerInformacionIntegracionMultiple(plataforma);
		IntegracionCRM intCRM;
		for (int i = 0; i < integraciones.size(); i++) {
			intCRM = integraciones.get(i);
			String rutaURL = "https://openapi.didi-food.com/v1/auth/authtoken/refresh?app_id=" + intCRM.getClientID()
					+ "&app_shop_id=" + intCRM.getAppShopID() + "&app_secret=" + intCRM.getFreshToken();
			HttpClient client = utilidadesCC.ClientesHttp.apache();
			HttpGet request = new HttpGet(rutaURL);
			try {
				HttpResponse response = client.execute(request);
				String respuestaJSON = "";
				try {
					if (response.getEntity() != null) {
						respuestaJSON = EntityUtils.toString(response.getEntity(), StandardCharsets.UTF_8);
					}
				} finally {
					EntityUtils.consumeQuietly(response.getEntity());
				}
				JSONParser parser = new JSONParser();
				Object objParser = parser.parse(respuestaJSON);
				JSONObject jsonGeneral = (JSONObject) objParser;
				String error = (String) jsonGeneral.get("errno").toString();
				String authToken = "";
				// Si se cumple esta condición es porque no hubo error refrescando el token
				if (error.equals(new String("0"))) {
					rutaURL = "https://openapi.didi-food.com/v1/auth/authtoken/get?app_id=" + intCRM.getClientID()
							+ "&app_shop_id=" + intCRM.getAppShopID() + "&app_secret=" + intCRM.getFreshToken();
					;
					client = utilidadesCC.ClientesHttp.apache();
					HttpGet request2 = new HttpGet(rutaURL);
					try {
						HttpResponse response2 = client.execute(request2);
						String respuestaJSON2 = "";
						try {
							if (response2.getEntity() != null) {
								respuestaJSON2 = EntityUtils.toString(response2.getEntity(), StandardCharsets.UTF_8);
							}
						} finally {
							EntityUtils.consumeQuietly(response2.getEntity());
						}
						objParser = parser.parse(respuestaJSON2);
						jsonGeneral = (JSONObject) objParser;
						String data = (String) jsonGeneral.get("data").toString();
						objParser = parser.parse(data);
						JSONObject dataJSON = (JSONObject) objParser;
						authToken = (String) dataJSON.get("auth_token");
					} catch (Exception e2) {
						e2.printStackTrace();
						System.out.println("Hubo un problema obteniendo el token de actualización de DiDi");
					}
					IntegracionCRMDAO.actualizarTokenIntegracionCRMMultiple(plataforma, intCRM.getIdTienda(), authToken,
							intCRM.getFreshToken());
				}
			} catch (Exception e) {
				e.printStackTrace();
				System.out.println("Hubo un problema refrescando el Token de DIDI");

			}
		}

	}

	/**
	 * El listado del monitoreo de pagos virtuales de un rango de fechas.
	 *
	 * Devuelve dos cosas: el resumen del periodo y las filas. El resumen va aqui y
	 * no en el navegador porque es la cifra por la que se abre la pantalla -cuanta
	 * plata se esta perdiendo por pagos que no entran- y tiene que ser la misma
	 * para todo el que la mire, no el resultado de sumar lo que quedo en pantalla.
	 *
	 * @param fechaIni fecha inicial yyyy-MM-dd
	 * @param fechaFin fecha final yyyy-MM-dd
	 */
	public String obtenerPedidosMonitoreoPagoVirtual(String fechaIni, String fechaFin) {
		ArrayList<PedidoMonitoreoPagoVirtual> pedidosMonitoreo = PedidoDAO
				.obtenerPedidosMonitoreoPagoVirtual(fechaIni, fechaFin);
		//Los dos tiempos se leen una sola vez para todo el listado: adentro del
		//ciclo serian dos consultas a parametros por cada pedido de la pantalla.
		int minutosAviso = utilidadesCC.TiemposPagoVirtual.minutosAviso();
		int minutosCancela = utilidadesCC.TiemposPagoVirtual.minutosCancela();

		JSONArray pedRespuesta = new JSONArray();
		JSONObject pedResTemp;
		PedidoMonitoreoPagoVirtual pedTemp;
		int pagados = 0;
		int sinPagar = 0;
		int cancelados = 0;
		int conRechazo = 0;
		int porAtender = 0;
		double valorPagado = 0;
		double valorEnRiesgo = 0;
		double valorPerdido = 0;

		for (int i = 0; i < pedidosMonitoreo.size(); i++) {
			pedTemp = pedidosMonitoreo.get(i);
			utilidadesCC.EstadoPagoVirtual.resolver(pedTemp, minutosAviso, minutosCancela);
			double valor = aNumero(pedTemp.getTotalNeto());

			if (pedTemp.getNivel() == utilidadesCC.EstadoPagoVirtual.NIVEL_PAGADO) {
				pagados++;
				valorPagado = valorPagado + valor;
			} else if (pedTemp.getNivel() == utilidadesCC.EstadoPagoVirtual.NIVEL_PERDIDO) {
				cancelados++;
				valorPerdido = valorPerdido + valor;
			} else {
				sinPagar++;
				valorEnRiesgo = valorEnRiesgo + valor;
			}
			if (pedTemp.getNivel() == utilidadesCC.EstadoPagoVirtual.NIVEL_URGENTE) {
				porAtender++;
			}
			if (pedTemp.getRechazos() > 0) {
				conRechazo++;
			}

			pedResTemp = new JSONObject();
			pedResTemp.put("idpedido", pedTemp.getIdPedido());
			pedResTemp.put("tienda", pedTemp.getTienda());
			pedResTemp.put("nombre", pedTemp.getNombre());
			pedResTemp.put("telefono", pedTemp.getTelefono());
			pedResTemp.put("telefonocelular", pedTemp.getTelefonoCelular());
			pedResTemp.put("email", pedTemp.getEmail());
			pedResTemp.put("totalneto", pedTemp.getTotalNeto());
			pedResTemp.put("idlink", pedTemp.getIdLink());
			pedResTemp.put("fechainsercion", pedTemp.getFechaInsercion());
			pedResTemp.put("fechapedido", pedTemp.getFechaPedido());
			pedResTemp.put("fechapago", pedTemp.getFechaPago());
			pedResTemp.put("minutos", pedTemp.getMinutos());
			pedResTemp.put("idcliente", pedTemp.getIdCliente());
			pedResTemp.put("idformapago", pedTemp.getIdFormaPago());
			pedResTemp.put("origen", pedTemp.getOrigen());
			pedResTemp.put("codigoestado", pedTemp.getCodigoEstado());
			pedResTemp.put("estado", pedTemp.getEstado());
			pedResTemp.put("nivel", pedTemp.getNivel());
			pedResTemp.put("eventos", pedTemp.getEventos());
			pedResTemp.put("rechazos", pedTemp.getRechazos());
			pedResTemp.put("ultimoestado", pedTemp.getUltimoEstado());
			pedResTemp.put("ultimoevento", pedTemp.getUltimoEvento());
			pedResTemp.put("avisos", pedTemp.getAvisos());
			pedResTemp.put("gestiones", pedTemp.getGestiones());
			pedRespuesta.add(pedResTemp);
		}

		JSONObject resumen = new JSONObject();
		resumen.put("total", pedidosMonitoreo.size());
		resumen.put("pagados", pagados);
		resumen.put("sinpagar", sinPagar);
		resumen.put("cancelados", cancelados);
		resumen.put("conrechazo", conRechazo);
		resumen.put("poratender", porAtender);
		resumen.put("valorpagado", valorPagado);
		resumen.put("valorenriesgo", valorEnRiesgo);
		resumen.put("valorperdido", valorPerdido);
		resumen.put("minutosaviso", minutosAviso);
		resumen.put("minutoscancela", minutosCancela);
		resumen.put("fechaini", fechaIni);
		resumen.put("fechafin", fechaFin);

		JSONObject respuesta = new JSONObject();
		respuesta.put("resumen", resumen);
		respuesta.put("pedidos", pedRespuesta);
		return (respuesta.toJSONString());
	}

	/** El total viene de la base como texto; un pedido raro no puede tumbar el resumen. */
	private double aNumero(String valor) {
		try {
			return (Double.parseDouble(valor));
		} catch (Exception e) {
			return (0);
		}
	}

	public String consultarLogEventoWompi(String idLink) {
		JSONArray eventosJSON = new JSONArray();
		JSONObject eventoTemp = new JSONObject();
		ArrayList<LogEventoWompi> eventos = LogEventoWompiDAO.consultarLogEventoWompi(idLink);
		LogEventoWompi logEventoTemp;
		for (int i = 0; i < eventos.size(); i++) {
			logEventoTemp = eventos.get(i);
			eventoTemp = new JSONObject();
			eventoTemp.put("idlink", logEventoTemp.getIndLink());
			eventoTemp.put("fechahora", logEventoTemp.getFechaHora());
			eventoTemp.put("evento", logEventoTemp.getEvento());
			eventoTemp.put("estado", logEventoTemp.getEstado());
			eventosJSON.add(eventoTemp);
		}
		return (eventosJSON.toJSONString());
	}

	/**
	 * La historia completa de un pago virtual, en orden.
	 *
	 * Junta lo que se le mando al cliente, lo que contesto Wompi y lo que hizo
	 * quien lo gestiono. Las tres cosas ya se venian guardando -343.000 avisos,
	 * 258.000 eventos y 1.084 gestiones- y ninguna se podia ver.
	 */
	public String consultarTrazaPagoVirtual(int idPedido) {
		JSONArray trazaJSON = new JSONArray();
		JSONObject filaJSON;
		PedidoMonitoreoPagoVirtual pedido = PedidoDAO.obtenerPedidoMonitoreoPagoVirtual(idPedido);
		String idLink = (pedido == null) ? "" : pedido.getIdLink();
		ArrayList<capaModeloCC.TrazaPagoVirtual> traza = capaDAOCC.TrazaPagoVirtualDAO.obtenerTraza(idPedido,
				idLink);
		for (int i = 0; i < traza.size(); i++) {
			capaModeloCC.TrazaPagoVirtual fila = traza.get(i);
			filaJSON = new JSONObject();
			filaJSON.put("fuente", fila.getFuente());
			filaJSON.put("fechahora", fila.getFechaHora());
			filaJSON.put("detalle", fila.getDetalle());
			filaJSON.put("estado", fila.getEstado());
			trazaJSON.add(filaJSON);
		}
		return (trazaJSON.toJSONString());
	}

	public String ingresarObsGestionLink(int idPedido, String observacion) {
		return (ingresarObsGestionLink(idPedido, observacion, ""));
	}

	/**
	 * Guarda la gestion que se le hizo a un link que no se ha pagado.
	 *
	 * El usuario se guarda desde este cambio: antes la observacion quedaba sin
	 * fecha y sin autor, asi que no habia forma de saber si a un pedido lo habian
	 * llamado ni quien.
	 */
	public String ingresarObsGestionLink(int idPedido, String observacion, String usuario) {
		PedidoGestionLinkDAO.ingresarObsGestionLink(idPedido, observacion, usuario);
		JSONObject res = new JSONObject();
		res.put("resultado", "OK");
		return (res.toJSONString());
	}

	/**
	 * Vuelve a crear el link de pago de un pedido, desde el servidor.
	 *
	 * Antes esto lo hacia el navegador: la pantalla de monitoreo se bajaba la
	 * clave PRIVADA de Wompi con GetParametro y armaba el POST desde JavaScript.
	 * La clave quedaba en una variable a la vista de cualquiera que abriera la
	 * consola, y ademas el monto del link salia de la reja, o sea de algo que se
	 * puede modificar antes de enviarlo.
	 *
	 * Ahora la clave no sale del servidor y el monto se lee de la base.
	 */
	public String recrearLinkPagoWompi(int idPedido) {
		JSONObject respuesta = new JSONObject();
		respuesta.put("resultado", "ERROR");
		respuesta.put("mensaje", "");
		respuesta.put("idlink", "");

		PedidoMonitoreoPagoVirtual pedido = PedidoDAO.obtenerPedidoMonitoreoPagoVirtual(idPedido);
		if (pedido == null) {
			respuesta.put("mensaje", "No se encontro el pedido " + idPedido + ".");
			return (respuesta.toJSONString());
		}
		if (pedido.getFechaPago() != null && pedido.getFechaPago().trim().length() > 0) {
			//Recrearle el link a un pedido ya pagado es la forma de que el cliente
			//pague dos veces.
			respuesta.put("mensaje", "El pedido " + idPedido + " ya esta pagado. No se recrea el link.");
			return (respuesta.toJSONString());
		}
		double total = aNumero(pedido.getTotalNeto());
		if (total <= 0) {
			respuesta.put("mensaje", "El pedido " + idPedido + " no tiene valor. No se recrea el link.");
			return (respuesta.toJSONString());
		}

		String ambiente = ParametrosDAO.retornarValorAlfanumerico("WOMPIAMBIENTE");
		boolean produccion = !"C".equals(ambiente);
		String token = ParametrosDAO
				.retornarValorAlfanumerico(produccion ? "WOMPIPRODUCCIONPRI" : "WOMPISANDBOXPRI");
		String wompiEndPoint = ParametrosDAO
				.retornarValorAlfanumerico(produccion ? "WOMPIENDPOINTP" : "WOMPIENDPOINTC");
		String wompiUrl = ParametrosDAO.retornarValorAlfanumerico("WOMPIURL");


		String jsonLinkPago = "{" + "\"amount_in_cents\":" + ((long) (total * 100)) + ","
				+ "\"currency\": \"COP\"," + "\"name\": \"Pizza Americana "
				+ escaparJSON(pedido.getTienda()) + "\"," + "\"description\": \"Pedido #" + idPedido + "\","
				+ "\"expires_at\": \"" + utilidadesCC.VencimientoLinkPago.calcular(idPedido) + "\","
				+ "\"redirect_url\": \"https://pizzaamericana.co/wompi/\"," + "\"single_use\": true,"
				+ "\"sku\": \"" + idPedido + "\"," + "\"collect_shipping\": false" + "}";

		try {
			HttpClient client = utilidadesCC.ClientesHttp.apache();
			HttpPost request = new HttpPost(wompiEndPoint + "payment_links");
			request.setHeader("Authorization", "Bearer " + token);
			request.setHeader("Accept", "application/json");
			request.setHeader("Content-type", "application/json");
			request.setEntity(new ByteArrayEntity(jsonLinkPago.getBytes("UTF-8")));
			HttpResponse respWompi = client.execute(request);
			String datosJSON = "";
			try {
				if (respWompi.getEntity() != null) {
					datosJSON = EntityUtils.toString(respWompi.getEntity(), StandardCharsets.UTF_8);
				}
			} finally {
				EntityUtils.consumeQuietly(respWompi.getEntity());
			}
			JSONParser parser = new JSONParser();
			JSONObject jsonGeneral = (JSONObject) parser.parse(datosJSON);
			JSONObject jsonData = (JSONObject) parser.parse(jsonGeneral.get("data").toString());
			String idLinkNuevo = (String) jsonData.get("id");
			if (idLinkNuevo == null || idLinkNuevo.trim().length() == 0) {
				respuesta.put("mensaje", "Wompi no devolvio un link nuevo.");
				return (respuesta.toJSONString());
			}
			//La notificacion guarda el link nuevo en el pedido y deja el rastro en
			//pedido_pago_virtual.
			realizarNotificacionWompi(idLinkNuevo, pedido.getIdCliente(), wompiUrl + idLinkNuevo,
					pedido.getIdFormaPago(), idPedido);
			respuesta.put("resultado", "OK");
			respuesta.put("idlink", idLinkNuevo);
			respuesta.put("mensaje", "Se creo el link nuevo y se le notifico al cliente.");
		} catch (Exception e) {
			//Que quien esta atendiendo sepa que no salio, en vez de creer que si.
			respuesta.put("mensaje", "No se pudo crear el link: " + e.toString());
			System.out.println("recrearLinkPagoWompi(" + idPedido + "): " + e.toString());
		}
		return (respuesta.toJSONString());
	}

	/**
	 * Le reenvia al cliente el correo con el link de pago.
	 *
	 * Existe aparte del reenvio completo por una razon concreta: el caso mas comun
	 * de "no me llego" es que el correo que tenemos este malo. Aqui se puede
	 * escribir otro correo para este envio y, si el cliente confirma que ese es el
	 * suyo, dejarselo en la ficha para que el proximo pedido no falle por lo mismo.
	 *
	 * El correo alterno no se guarda solo: quien atiende decide. Un correo dictado
	 * por telefono se entiende mal con frecuencia y el que esta en la ficha puede
	 * ser el bueno.
	 *
	 * @param idPedido          pedido al que se le reenvia el link
	 * @param correoAlterno     correo al que enviar; vacio para usar el del cliente
	 * @param actualizarCliente "S" para ademas dejarlo como correo del cliente
	 */
	public String reenviarCorreoLinkPago(int idPedido, String correoAlterno, String actualizarCliente) {
		JSONObject respuesta = new JSONObject();
		respuesta.put("resultado", "ERROR");
		respuesta.put("mensaje", "");
		respuesta.put("actualizado", Boolean.FALSE);

		PedidoMonitoreoPagoVirtual pedido = PedidoDAO.obtenerPedidoMonitoreoPagoVirtual(idPedido);
		if (pedido == null) {
			respuesta.put("mensaje", "No se encontro el pedido " + idPedido + ".");
			return (respuesta.toJSONString());
		}
		String idLink = pedido.getIdLink();
		if (idLink == null || idLink.trim().length() == 0) {
			//Sin link el correo llevaria una direccion de pago vacia. Era el error de
			//la pantalla vieja: validaba un campo que no existia en el HTML, asi que
			//siempre pasaba, y al cliente le llegaba un link roto.
			respuesta.put("mensaje", "El pedido no tiene link de pago. Primero hay que recrearlo.");
			return (respuesta.toJSONString());
		}
		String destino = (correoAlterno == null) ? "" : correoAlterno.trim();
		boolean esAlterno = (destino.length() > 0);
		if (!esAlterno) {
			destino = (pedido.getEmail() == null) ? "" : pedido.getEmail().trim();
		}
		if (!correoValido(destino)) {
			respuesta.put("mensaje", "El correo indicado no es valido: " + destino);
			return (respuesta.toJSONString());
		}

		/*
		 * La revision va ANTES de guardar el correo en la ficha, a proposito: si
		 * la direccion que acaban de escribir es una que ya rebota, guardarla
		 * dejaria el problema sembrado para el proximo pedido.
		 *
		 * El mensaje dice que hacer y no solo que no se pudo. Quien esta al
		 * telefono con el cliente necesita saber que el camino es pedirle otra
		 * direccion, no volver a oprimir el boton, que es exactamente lo que paso
		 * el 2026-10-17 con el pedido 2395879: once correos en dos minutos, todos
		 * rebotados, porque la pantalla no daba ninguna senal de que insistir no
		 * servia.
		 */
		String motivoNoEnviar = motivoNoEnviarLinkPago(idPedido, destino);
		if (motivoNoEnviar.length() > 0) {
			respuesta.put("mensaje", motivoNoEnviar
					+ " Pidale otra direccion al cliente y escribala aqui.");
			//Queda el rastro de que se intento y por que no se hizo: si no, en el
			//log del pedido pareceria que nadie intento ayudarlo.
			PedidoPagoVirtualDAO.insertarPedidoPagoVirtual(new PedidoPagoVirtual(idPedido, "",
					pedido.getTelefonoCelular(), "REENVIO MANUAL NO REALIZADO. " + motivoNoEnviar));
			return (respuesta.toJSONString());
		}

		boolean actualizado = false;
		if (esAlterno && "S".equalsIgnoreCase(actualizarCliente)) {
			actualizado = PedidoDAO.actualizarCorreoCliente(pedido.getIdCliente(), destino);
		}

		try {
			Cliente clienteNoti = ClienteDAO.obtenerClienteporID(pedido.getIdCliente());
			String cuentaCorreo = ParametrosDAO.retornarValorAlfanumerico("CUENTACORREOWOMPI");
			String claveCorreo = ParametrosDAO.retornarValorAlfanumerico("CLAVECORREOWOMPI");
			String wompiUrl = ParametrosDAO.retornarValorAlfanumerico("WOMPIURL");
			String linkPago = wompiUrl + idLink;
			//Las mismas imagenes del envio original: el cliente tiene que reconocer el
			//correo como el que ya le habia llegado, no como uno nuevo y distinto.
			String urlLogo = ParametrosDAO.retornarValorAlfanumerico("IMAGENLOGOCORREO");
			String imagenPago = ParametrosDAO.retornarValorAlfanumerico("IMAGENPAGOWOMPI");
			String nombre = (clienteNoti == null) ? ""
					: (clienteNoti.getNombres() + " " + clienteNoti.getApellidos());

			Correo correo = new Correo();
			correo.setAsunto("Pizza Americana - link de pago de tu pedido #" + idPedido);
			correo.setContrasena(claveCorreo);
			correo.setUsuarioCorreo(cuentaCorreo);
			correo.setMensaje(utilidadesCC.PlantillaCorreoLinkPago.cuerpo(nombre, idPedido, linkPago,
					"Te reenviamos el link para que puedas pagar tu pedido.", urlLogo, imagenPago));
			ArrayList correos = new ArrayList();
			correos.add(destino);
			ControladorEnvioCorreo contro = new ControladorEnvioCorreo(correo, correos);
			contro.enviarCorreo();

			//Queda el rastro de a que correo se reenvio: cuando el cliente vuelva a
			//decir que no le llego, se puede mirar a donde se mando de verdad.
			String observacionLog = "REENVIO MANUAL de correo a " + destino
					+ (actualizado ? " (actualizado en la ficha del cliente)" : "");
			PedidoPagoVirtual pedPagVirtual = new PedidoPagoVirtual(idPedido, destino,
					pedido.getTelefonoCelular(), observacionLog);
			PedidoPagoVirtualDAO.insertarPedidoPagoVirtual(pedPagVirtual);

			respuesta.put("resultado", "OK");
			respuesta.put("actualizado", Boolean.valueOf(actualizado));
			respuesta.put("mensaje", "Se reenvio el correo a " + destino
					+ (actualizado ? " y se actualizo en la ficha del cliente." : "."));
		} catch (Exception e) {
			respuesta.put("mensaje", "No se pudo reenviar el correo: " + e.toString());
			System.out.println("reenviarCorreoLinkPago(" + idPedido + "): " + e.toString());
		}
		return (respuesta.toJSONString());
	}

	/**
	 * Revision minima del correo: que tenga una sola arroba, un punto despues y
	 * ningun espacio. No se pretende saber si existe, solo no mandar a la nada un
	 * correo que se dicto por telefono.
	 */
	private boolean correoValido(String correo) {
		if (correo == null) {
			return (false);
		}
		String valor = correo.trim();
		int arroba = valor.indexOf(64);
		int punto = valor.lastIndexOf(46);
		if (arroba <= 0 || valor.length() < 6) {
			return (false);
		}
		return (punto > arroba + 1 && punto < valor.length() - 1 && valor.indexOf(32) < 0
				&& valor.indexOf(64, arroba + 1) < 0);
	}

	/** Un nombre de tienda con comillas romperia el JSON que se le manda a Wompi. */
	private String escaparJSON(String valor) {
		if (valor == null) {
			return ("");
		}
		return (valor.replace("\\", "\\\\").replace("\"", "\\\""));
	}

	public String marcarPedidoEmpresarial(int idpedido) {
		JSONObject respuesta = new JSONObject();
		boolean resp = PedidoDAO.marcarPedidoEmpresarial(idpedido);
		respuesta.put("resultado", resp);
		return (respuesta.toJSONString());
	}

	public JSONObject EliminarClienteSalesManago(String correo)

	{
		JSONObject respuestaJSON = new JSONObject();
		List<String> error = new ArrayList<>();
		respuestaJSON.put("resultado", false);
		respuestaJSON.put("mensaje", new ArrayList<>());
		try {

			IntegracionCRM intSales = IntegracionCRMDAO.obtenerInformacionIntegracion("SALES");
			String jsonInfo = "{ \r\n" + "  \"apiKey\": \"" + intSales.getAccessToken() + "\"," + "  \"clientId\": \""
					+ intSales.getClientID() + "\"," + "  \"sha\": \"" + intSales.getFreshToken() + "\","
					+ " \"requestTime\" :1704218302,\r\n" + " \"email\": \"" + correo + "\","
					+ " \"owner\" : \"mercadeo@pizzaamericana.com.co\"\r\n" + "}";

			System.out.println(jsonInfo);
			RequestBody body = RequestBody.create(okhttp3.MediaType.parse("application/json"), jsonInfo);
			Request request = new Request.Builder().url("https://app2.salesmanago.pl/api/contact/delete")
					.addHeader("Content-Type", "application/json;charset=UTF-8").addHeader("Accept", "application/json")
					.post(body).build();

			OkHttpClient client = utilidadesCC.ClientesHttp.ok();
			try (okhttp3.Response response = client.newCall(request).execute()) {
				int statusCode = response.code();

				if (statusCode == 200) {
					String responseBody = response.body().string();
					System.out.println("RESPUESTA CREARCLIENTESG: " + responseBody);
					JSONParser parser = new JSONParser();
					JSONObject responseObject = (JSONObject) parser.parse(responseBody);
					Boolean success = (Boolean) responseObject.get("success");
					JSONArray messageArray = (JSONArray) responseObject.get("message");

					respuestaJSON.put("resultado", success);
					respuestaJSON.put("mensaje", messageArray);

				} else {
					error.add("Error con estado.");
					respuestaJSON.put("resultado", false);
					respuestaJSON.put("mensaje", error);
				}
			}
		} catch (Exception e) {
			error.add("Error:" + e.getMessage());
			respuestaJSON.put("resultado", false);
			respuestaJSON.put("mensaje", error);
		}

		return (respuestaJSON);
	}

	public JSONObject CrearClienteSalesManago(Cliente cliente)

	{
		JSONObject respuestaJSON = new JSONObject();
		List<String> error = new ArrayList<>();
		respuestaJSON.put("resultado", false);
		respuestaJSON.put("mensaje", new ArrayList<>());
		respuestaJSON.put("idcontacto", "");

		try {

			IntegracionCRM intSales = IntegracionCRMDAO.obtenerInformacionIntegracion("SALES");

			String jsonInfo = "{\r\n" + "  \"clientId\": \"" + intSales.getClientID() + "\"," + "  \"apiKey\": \""
					+ intSales.getAccessToken() + "\"," + "  \"requestTime\":  1704218302,\r\n" + "  \"sha\": \""
					+ intSales.getFreshToken() + "\"," + "  \"owner\": \"mercadeo@pizzaamericana.com.co\",\r\n"
					+ "  \"contact\": {\r\n" + "    \"email\": \"" + cliente.getEmail() + "\"," + "    \"phone\": \""
					+ cliente.getTelefonoCelular() + "\"," + "    \"name\": \"" + cliente.getNombres() + " "
					+ cliente.getApellidos() + "\"," + "    \"externalId\": null,\r\n" + "    \"address\": {\r\n"
					+ "    \"streetAddress\": \"" + cliente.getDireccion() + "\"," + "      \"country\": \"CO\"\r\n"
					+ "    }\r\n" + "  },\r\n" + "  \"province\": \"Antioquia\",\r\n" + "  \"forceOptIn\": true,\r\n"
					+ "  \"doubleOptInLanguage\": \"ES\",\r\n" + "  \"tags\": [\r\n" + " \"CLIENTE-TIENDA\"\r\n"
					+ "  ] }";

			System.out.println(jsonInfo);
			RequestBody body = RequestBody.create(okhttp3.MediaType.parse("application/json"), jsonInfo);
			Request request = new Request.Builder().url("https://app2.salesmanago.pl/api/contact/upsert")
					.addHeader("Content-Type", "application/json;charset=UTF-8").addHeader("Accept", "application/json")
					.post(body).build();

			OkHttpClient client = utilidadesCC.ClientesHttp.ok();
			try (okhttp3.Response response = client.newCall(request).execute()) {
				int statusCode = response.code();

				if (statusCode == 200) {
					String responseBody = response.body().string();
					System.out.println("RESPUESTA CREARCLIENTESG: " + responseBody);
					JSONParser parser = new JSONParser();
					JSONObject responseObject = (JSONObject) parser.parse(responseBody);
					Boolean success = (Boolean) responseObject.get("success");
					JSONArray messageArray = (JSONArray) responseObject.get("message");
					String contactId = (String) responseObject.get("contactId");

					respuestaJSON.put("resultado", success);
					respuestaJSON.put("mensaje", messageArray);
					respuestaJSON.put("idcontacto", contactId);

				} else {
					error.add("Error con estado.");
					respuestaJSON.put("resultado", false);
					respuestaJSON.put("mensaje", error);
				}
			}
		} catch (Exception e) {
			error.add("Error:" + e.getMessage());
			respuestaJSON.put("resultado", false);
			respuestaJSON.put("mensaje", error);
		}

		return (respuestaJSON);
	}

	public JSONObject ProgramaFidelizacionSalesManago(String correoCliente, String nombre_programa, boolean isAdd)

	{
		JSONObject respuestaJSON = new JSONObject();
		JSONArray error = new JSONArray();
		respuestaJSON.put("resultado", false);
		respuestaJSON.put("mensaje", new ArrayList<>());
		String tipo = "addContact";

		try {

			IntegracionCRM intSales = IntegracionCRMDAO.obtenerInformacionIntegracion("SALES");
			String jsonInfo = "{\r\n" + "  \"clientId\": \"" + intSales.getClientID() + "\"," + "  \"apiKey\": \""
					+ intSales.getAccessToken() + "\"," + "  \"requestTime\": 1704218302,\r\n" + "  \"sha\": \""
					+ intSales.getFreshToken() + "\"," + "  \"owner\": \"mercadeo@pizzaamericana.com.co\",\r\n"
					+ "  \"contacts\": [\r\n" + "    {\r\n" + "      \"addresseeType\": \"email\",\r\n"
					+ "    \"value\": \"" + correoCliente + "\"" + "    }\r\n" + "  ],\r\n"
					+ "    \"loyaltyProgram\": \"" + nombre_programa + "\"" + "}";
			System.out.println(jsonInfo);
			if (!isAdd) {
				tipo = "removeContact";
			}
			RequestBody body = RequestBody.create(okhttp3.MediaType.parse("application/json"), jsonInfo);
			Request request = new Request.Builder().url("https://app2.salesmanago.pl/api/loyalty/program/v1/" + tipo)
					.addHeader("Content-Type", "application/json;charset=UTF-8").addHeader("Accept", "application/json")
					.post(body).build();

			OkHttpClient client = utilidadesCC.ClientesHttp.ok();
			try (okhttp3.Response response = client.newCall(request).execute()) {
				int statusCode = response.code();

				if (statusCode == 200) {
					String responseBody = response.body().string();
					System.out.println("RESPUESTA PROGRAMAFIDELSG: " + responseBody);

					JSONParser parser = new JSONParser();
					JSONObject responseObject = (JSONObject) parser.parse(responseBody);

					Boolean success = (Boolean) responseObject.get("success");
					JSONArray messageArray = (JSONArray) responseObject.get("message");

					respuestaJSON.put("resultado", success);
					respuestaJSON.put("mensaje", messageArray);

				} else {
					error.add("Error con estado.");
					respuestaJSON.put("resultado", false);
					respuestaJSON.put("mensaje", error);
				}
			}
		} catch (Exception e) {
			error.add("Error:" + e.getMessage());
			respuestaJSON.put("resultado", false);
			respuestaJSON.put("mensaje", error);
		}

		return (respuestaJSON);
	}

	public JSONObject verificacionExistenciaClienteSalesManago(String correoCliente)

	{
		JSONObject respuestaJSON = new JSONObject();
		respuestaJSON.put("resultado", false);
		respuestaJSON.put("mensaje", new ArrayList<>());

		IntegracionCRM intSales = IntegracionCRMDAO.obtenerInformacionIntegracion("SALES");
		String jsonInfo = "{" + "  \"clientId\": \"" + intSales.getClientID() + "\"," + "  \"apiKey\": \""
				+ intSales.getAccessToken() + "\"," + "  \"requestTime\":  1704218302,\r\n" + "  \"sha\": \""
				+ intSales.getFreshToken() + "\"," + "  \"owner\": \"mercadeo@pizzaamericana.com.co\","
				+ "    \"email\": \"" + correoCliente + "\"" + "}";
		// Realizamos la invocacion mediante el uso de HTTPCLIENT
		HttpClient client = utilidadesCC.ClientesHttp.apache();
		String rutaURLSales = "https://app2.salesmanago.pl/api/contact/hasContact";
		HttpPost request = new HttpPost(rutaURLSales);
		try {
			request.setHeader("Accept", "application/json");
			request.setHeader("Content-type", "application/json;charset=UTF-8");
			// Fijamos los parametros
			// pass the json string request in the entity
			HttpEntity entity = new ByteArrayEntity(jsonInfo.getBytes("UTF-8"));
			request.setEntity(entity);
			// request.setEntity(new UrlEncodedFormEntity(postParameters, "UTF-8"));
			HttpResponse responseFinPed = client.execute(request);
			String datosJSON = "";
			try {
				if (responseFinPed.getEntity() != null) {
					datosJSON = EntityUtils.toString(responseFinPed.getEntity(), StandardCharsets.UTF_8);
				}
			} finally {
				EntityUtils.consumeQuietly(responseFinPed.getEntity());
			}
			System.out.println("RESULTADO RESPUESTA " + datosJSON);
			// Los datos vienen en un arreglo
			JSONParser parser = new JSONParser();
			Object objParser = parser.parse(datosJSON);
			JSONObject jsonGeneral = (JSONObject) objParser;
			String resultado = jsonGeneral.get("result").toString();
			String mensaje = jsonGeneral.get("message").toString();
			Gson gson = new Gson();
			JsonArray messageArray = gson.fromJson(mensaje, JsonArray.class);
			respuestaJSON.put("resultado", Boolean.parseBoolean(resultado));
			respuestaJSON.put("mensaje", messageArray);

		} catch (Exception e2) {
			e2.printStackTrace();
			System.out.println(e2.toString());
		}
		return (respuestaJSON);
	}

	public String servicioExistenciaClienteSalesManago(String correoCliente) {
		JSONObject respuestaJSON = verificacionExistenciaClienteSalesManago(correoCliente);
		return (respuestaJSON.toJSONString());
	}

	public String ClienteSalesManago(Cliente cliente, boolean isAdd) {
		JSONObject data = new JSONObject();
		List<String> message_error = new ArrayList<>();
		try {
			if (isAdd) {
				data = CrearClienteSalesManago(cliente);
			} else {
				data = EliminarClienteSalesManago(cliente.getEmail());
			}

			if (data.size() == 0) {
				data.put("resultado", false);
				message_error.add("Error: No se obtuvieron datos");
				data.put("mensaje", false);
			}

		} catch (Exception e) {
			data.put("resultado", false);
			message_error.add("Error: " + e.getMessage());
			System.err.println("La espera fue interrumpida: " + e.getMessage());
		}

		// Combinar los resultados de ambos JSON
		// JSONObject combinedJson = combineJsonObjects(resp_crearcliente,
		// programa_fideli);
		return data.toJSONString();
	}

	public static JSONObject combineJsonObjects(JSONObject json1, JSONObject json2) {
		JSONObject combined = new JSONObject();

		// Agregar todos los elementos de json1 al objeto combinado
		for (Object key : json1.keySet()) {
			combined.put(key, json1.get(key));
		}

		// Agregar todos los elementos de json2 al objeto combinado
		for (Object key : json2.keySet()) {
			combined.put(key, json2.get(key));
		}

		return combined;
	}

	public boolean insertarEventoClienteSalesManago(String correoCliente, double valorPedido, String productos,
			String origen) {
		Date fechaActual = new Date();
		long time = fechaActual.getTime();
		boolean respuesta = true;
		IntegracionCRM intSales = IntegracionCRMDAO.obtenerInformacionIntegracion("SALES");
		String jsonInfo = "{" + "  \"clientId\": \"" + intSales.getClientID() + "\"," + "  \"apiKey\": \""
				+ intSales.getAccessToken() + "\"," + "  \"requestTime\":  1704218302,\r\n" + "  \"sha\": \""
				+ intSales.getFreshToken() + "\"," + "  \"owner\": \"mercadeo@pizzaamericana.com.co\","
				+ "    \"email\": \"" + correoCliente + "\"," + "  \"contactEvent\": { " + "   \"date\": " + time + ", "
				+ "   \"contactExtEventType\": \"PURCHASE\", " + "   \"products\": \" " + productos + " \", "
				+ "   \"value\": " + valorPedido + ", " + "   \"location\": \"" + origen + "\" " + "}" + "}";
		// Realizamos la invocacion mediante el uso de HTTPCLIENT
		HttpClient client = utilidadesCC.ClientesHttp.apache();
		String rutaURLSales = "https://app2.salesmanago.pl/api/contact/addContactExtEvent";
		HttpPost request = new HttpPost(rutaURLSales);
		try {
			request.setHeader("Accept", "application/json");
			request.setHeader("Content-type", "application/json;charset=UTF-8");
			// Fijamos los parametros
			// pass the json string request in the entity
			HttpEntity entity = new ByteArrayEntity(jsonInfo.getBytes("UTF-8"));
			request.setEntity(entity);
			// request.setEntity(new UrlEncodedFormEntity(postParameters, "UTF-8"));
			HttpResponse responseFinPed = client.execute(request);
			String datosJSON = "";
			try {
				if (responseFinPed.getEntity() != null) {
					datosJSON = EntityUtils.toString(responseFinPed.getEntity(), StandardCharsets.UTF_8);
				}
			} finally {
				EntityUtils.consumeQuietly(responseFinPed.getEntity());
			}
			System.out.println("RESULTADO RESPUESTA " + datosJSON);
//			//Los datos vienen en un arreglo
//			JSONParser parser = new JSONParser();
//			Object objParser = parser.parse(datosJSON);
//			JSONObject jsonGeneral = (JSONObject) objParser;
//			String dataJSON = jsonGeneral.get("result").toString();
//			respuesta = Boolean.parseBoolean(dataJSON);

		} catch (Exception e2) {
			e2.printStackTrace();
			System.out.println(e2.toString());
		}
		return (respuesta);
	}

	public void realizarPruebaEventoExterno() {
		notificarEventoExternoSalesManago("juandavid.r@hotmail.com", 1658924, "CRM");
	}

	public String retornarIdProductosSalesManago(int idPedido) {
		String respuesta = "";

		return (respuesta);
	}

	public void notificarEventoExternoSalesManago(String correoElectronico, int idPedido, String origen) {
		JSONObject respuestaJSON = verificacionExistenciaClienteSalesManago(correoElectronico);
		boolean existeCliente = (boolean) respuestaJSON.get("resultado");
		if (existeCliente) {
			double totalPedido = PedidoDAO.obtenerTotalPedido(idPedido);
			String productos = DetallePedidoDAO.retornarIdProductosSalesManago(idPedido);
			insertarEventoClienteSalesManago(correoElectronico, totalPedido, productos, origen);
		}
	}

	public String insertarSolicitudCumple(String fecha, int idTienda, int idPedido) {
		JSONArray listJSON = new JSONArray();
		SolicitudCumple solicitud = new SolicitudCumple(0, fecha, idTienda, idPedido);
		int idSol = SolicitudCumpleDAO.insertarSolicitudCumple(solicitud);
		JSONObject ResultadoJSON = new JSONObject();
		ResultadoJSON.put("idSolicitudCumple", idSol);
		listJSON.add(ResultadoJSON);
		return listJSON.toJSONString();
	}

	public String insertarSolicitudCumpleImagen(SolicitudImagenes solicitud) {
		int idImagen = SolicitudCumpleImagenesDAO.insertarSolicitudCumpleImagen(solicitud);
		JSONObject resultadoJSON = new JSONObject();
		resultadoJSON.put("idimagen", idImagen);
		return (resultadoJSON.toJSONString());
	}

	public String consultarSolicitudesCumple(String fechaInicial, String fechaFinal) {
		ArrayList<SolicitudCumple> solicitudes = SolicitudCumpleDAO.consultarSolicitudesCumple(fechaInicial,
				fechaFinal);
		JSONObject cadaRespuestaJSON = new JSONObject();
		JSONArray respuestaJSON = new JSONArray();
		for (SolicitudCumple solTemp : solicitudes) {
			cadaRespuestaJSON = new JSONObject();
			cadaRespuestaJSON.put("idsolicitudcumple", solTemp.getIdSolicitudCumple());
			cadaRespuestaJSON.put("idpedido", solTemp.getIdPedido());
			cadaRespuestaJSON.put("fecha", solTemp.getFecha());
			cadaRespuestaJSON.put("tienda", solTemp.getTienda());
			respuestaJSON.add(cadaRespuestaJSON);
		}

		return (respuestaJSON.toString());
	}

	public String consultarSolicitudCumpleImagenes(int idSolicitud) {
		ArrayList<String> imagenes = SolicitudCumpleImagenesDAO.consultarSolicitudCumpleImagenes(idSolicitud);
		JSONArray resultadoJSON = new JSONArray();
		for (int i = 0; i < imagenes.size(); i++) {
			JSONObject cadaImagen = new JSONObject();
			String imagen = (String) imagenes.get(i);
			cadaImagen.put("rutaimagen", imagen);
			resultadoJSON.add(cadaImagen);

		}
		return (resultadoJSON.toJSONString());
	}

	/**
	 * Método que se encarga de forma especializada de enviar los pedidos a tienda
	 * de forma batch para las plataformas
	 * 
	 * @param idPedidoProcesar
	 * @param idFormaPago
	 * @param valorTotal
	 * @param valorFormaPago
	 * @param idClienteProcesar
	 * @param insertado
	 * @param tiempoPedido
	 * @param descuento
	 * @param motivoDescuento
	 * @param programado
	 * @param tiendaKuno
	 * @param idTienda
	 * @return
	 */
	public boolean enviarPedidoTiendaBatchPlataforma(int idPedidoProcesar, int idFormaPago, double valorTotal,
			double valorFormaPago, int idClienteProcesar, int insertado, int tiempoPedido, double descuento,
			String motivoDescuento, String programado, String tiendaKuno, int idTienda) {
		boolean respuestaProceso = false;
		// Obtenemos la URL del contact center para invocación del servicio
		String urlContactCenter = ParametrosDAO.retornarValorAlfanumerico("URLCONTACTCENTER");
		// Realizamos la invocación mediante el uso de HTTPCLIENT
		HttpClient client = utilidadesCC.ClientesHttp.apache();
		String rutaURL = urlContactCenter + "FinalizarPedido?idpedido=" + idPedidoProcesar + "&idformapago="
				+ idFormaPago + "&valortotal=" + valorTotal + "&valorformapago=" + valorFormaPago + "&idcliente="
				+ idClienteProcesar + "&insertado=" + insertado + "&tiempopedido=" + tiempoPedido + "&validadir=" + "S"
				+ "&descuento=" + descuento + "&motivodescuento=" + motivoDescuento + "&programado=" + programado
				+ "&tiendakuno=" + tiendaKuno;
		HttpGet request = new HttpGet(rutaURL);
		HttpResponse responseFinPed = null;
		HttpResponse responseFinPedTienda = null;
		HttpResponse responseFinal = null;
		try {
			// Se realiza la ejecución del servicio de finalizar pedido
			responseFinPed = client.execute(request);
			String datosJSONArray = EntityUtils.toString(responseFinPed.getEntity(), "UTF-8");
			// Los datos vienen en un arreglo, debemos de tomar el primer valor como lo
			// hacemos en la parte gráfica
			JSONParser parser = new JSONParser();
			Object objParser = parser.parse(datosJSONArray);
			JSONObject jsonObject = (JSONObject) ((JSONArray) objParser).get(0);
			String datosJSON = jsonObject.toJSONString();
			// En el anterior punto sacamos el primer objeto del arreglo y lo llevamos a un
			// string para procesarlo en la inserción de la tienda

			// En retorno tendremos el resultado de la finalización del pedido y
			// continuaremos con el envío del pedido a la tienda
			Tienda tienda = TiendaDAO.obtenerTienda(idTienda);
			if (tienda == null || tienda.getUrl() == null || tienda.getUrl().trim().isEmpty()) {
				return false;
			}
			// Recordar que este es un llamado POS, del JSON recibido en el anterior
			String rutaURLTienda = tienda.getUrl() + "FinalizarPedidoPixel";
			HttpPost post = new HttpPost(rutaURLTienda);
			try {
				List<NameValuePair> nameValuePairs = new ArrayList<NameValuePair>(1);
				nameValuePairs.add(new BasicNameValuePair("datos", datosJSON));
				post.setEntity(new UrlEncodedFormEntity(nameValuePairs, "UTF-8"));

				HttpResponse respTienda = client.execute(post);
				responseFinPedTienda = respTienda;
				String retornoTienda = EntityUtils.toString(respTienda.getEntity(), "UTF-8");

				// Realizamos el tratamiento de la respuesta final
				JSONParser parserFinal = new JSONParser();
				Object objParserFinal = parserFinal.parse(retornoTienda);
				JSONObject jsonObjectFinal = (JSONObject) ((JSONArray) objParserFinal).get(0);
				int memberCode = ((Long) jsonObjectFinal.get("membercode")).intValue();
				int numeroFactura = ((Long) jsonObjectFinal.get("numerofactura")).intValue();
				int idPedido = ((Long) jsonObjectFinal.get("idpedido")).intValue();
				boolean creaCliente = ((boolean) jsonObjectFinal.get("creacliente"));
				String strCreaCliente = "";
				if (creaCliente) {
					strCreaCliente = "true";
				} else {
					strCreaCliente = "false";
				}
				int idCliente = ((Long) jsonObjectFinal.get("idcliente")).intValue();
				// Obtenidos todos los parámetros realizamos el llamado al servicio
				String rutaURLFinal = urlContactCenter + "ActualizarNumeroPedidoPixel?idpedido=" + idPedido
						+ "&numpedidopixel=" + numeroFactura + "&creacliente=" + strCreaCliente + "&membercode="
						+ memberCode + "&idcliente=" + idCliente;
				HttpGet requestFinal = new HttpGet(rutaURLFinal);
				try {
					// Se realiza la ejecución del servicio de actualizar pedido en central
					HttpResponse respFinal = client.execute(requestFinal);
					responseFinal = respFinal;
					String retornoFinal = EntityUtils.toString(respFinal.getEntity(), "UTF-8");

					if (numeroFactura == 0) {
						// Es porque no se insertó el pedido en la tienda y enviamos mensaje de whatsapp
						String mensajePla = "Se tuvo problema enviando pedido " + idPedido
								+ " de plataformas, por favor revisar y enviar manualmente";
						// #PENDIENTE REEMPLAZO HERRAMIENTA WHATSAPP
						// PedidoCtrl.enviarWhatsAppUltramsg(mensajePla, "3148807773");
						// PedidoCtrl.enviarWhatsAppUltramsg(mensajePla, "3052166792");
						respuestaProceso = false;
					} else {
						respuestaProceso = true;
					}

				} catch (Exception e3) {
					e3.printStackTrace();
					respuestaProceso = false;
				}

			} catch (Exception e2) {
				e2.printStackTrace();
				respuestaProceso = false;
			}

		} catch (Exception e1) {
			e1.printStackTrace();
			respuestaProceso = false;
		} finally {
			if (responseFinPed != null) {
				EntityUtils.consumeQuietly(responseFinPed.getEntity());
			}
			if (responseFinPedTienda != null) {
				EntityUtils.consumeQuietly(responseFinPedTienda.getEntity());
			}
			if (responseFinal != null) {
				EntityUtils.consumeQuietly(responseFinal.getEntity());
			}
		}
		return (respuestaProceso);
	}

	/**
	 * Método que se encarga de retornar el valor del parámetro que controla la
	 * numeración de las notas debito/credito de facturación electrónica
	 * 
	 * @return
	 */
	public String obtenerNumNotaDebitoCredito() {
		int numeracion = ParametrosDAO.retornarValorNumerico("NUMNOTACREDITO");
		JSONObject respuestaJSON = new JSONObject();
		respuestaJSON.put("numeracion", numeracion);
		return (respuestaJSON.toJSONString());
	}

	public String aumentarNumNotaDebitoCredito() {
		boolean valido = true;
		int numeracion = ParametrosDAO.retornarValorNumerico("NUMNOTACREDITO");
		numeracion = numeracion + 1;
		if (numeracion == 1) {
			valido = false;
		}
		if (valido) {
			Parametro parametro = new Parametro("NUMNOTACREDITO", numeracion, "");
			ParametrosDAO.EditarParametro(parametro);
		}
		JSONObject respuestaJSON = new JSONObject();
		respuestaJSON.put("resultado", valido);
		return (respuestaJSON.toJSONString());
	}

	public String obtenerHomologacionSalesManago(HomologacionSalesManago homol) {
		HomologacionSalesManago homolResp = HomologacionSalesManagoDAO.obtenerHomologacionSalesManago(homol);
		JSONObject respuesta = new JSONObject();
		respuesta.put("id", homolResp.getId());
		respuesta.put("nombre", homolResp.getNombre());
		return (respuesta.toJSONString());
	}

	public String obtenerPedidosCancelados(String fecha) {
		ArrayList<PedidoCanceladoPlataforma> pedidosCanc = PedidoDAO.ObtenerPedidosCancelados(fecha);
		JSONArray listJSON = new JSONArray();
		for (PedidoCanceladoPlataforma pedido : pedidosCanc) {
			JSONObject cadaPedidoJSON = new JSONObject();
			cadaPedidoJSON.put("idpedido", pedido.getIdPedido());
			cadaPedidoJSON.put("idpedidotienda", pedido.getIdPedidoTienda());
			cadaPedidoJSON.put("idordencomercio", pedido.getIdOrdenComercio());
			cadaPedidoJSON.put("fechaingreso", pedido.getFechaIngreso());
			cadaPedidoJSON.put("fechadomiciliario", pedido.getFechaDomiciliario());
			cadaPedidoJSON.put("fechaentregado", pedido.getFechaEntregado());
			cadaPedidoJSON.put("fechacancelacion", pedido.getFechaCancelacion());
			listJSON.add(cadaPedidoJSON);
		}
		return (listJSON.toJSONString());
	}

	public String obtenerPedidosPlataforma(String fechainicial) {

		ArrayList<PedidoPlataformaMonitoreo> pedidos = PedidoDAO.obtenerPedidosPlataforma(fechainicial);
		JSONArray listJSON = new JSONArray();
		for (PedidoPlataformaMonitoreo pedido : pedidos) {
			JSONObject cadaPedidoJSON = new JSONObject();
			cadaPedidoJSON.put("idpedido", pedido.getIdPedido());
			cadaPedidoJSON.put("idpedidotienda", pedido.getIdPedidoTienda());
			cadaPedidoJSON.put("idordencomercio", pedido.getIdOrdenComercio());
			cadaPedidoJSON.put("fechaingreso", pedido.getFechaIngreso());
			cadaPedidoJSON.put("fechadomiciliario", pedido.getFechaDomiciliario());
			cadaPedidoJSON.put("fechaentregado", pedido.getFechaEntregado());
			cadaPedidoJSON.put("fechacancelacion", pedido.getFechaCancelacion());
			cadaPedidoJSON.put("tiemposalidadomiciliario", pedido.getTiempoSalidaDomiciliario());
			cadaPedidoJSON.put("tiempodomiciliopedido", pedido.getTiempoDomicilioPedido());
			cadaPedidoJSON.put("tiempopedido", pedido.getTiempoPedido());
			listJSON.add(cadaPedidoJSON);
		}
		return (listJSON.toJSONString());
	}

	// Agregamos lógica relacionada con la validación e inclusión de clientes en
	// programa de fidelización
	public String incluirFidelizacionSalesManago(String nombres, String apellidos, String direccion,
			String telefonoCelular, String email, boolean adi) {
		String programaFidel = ParametrosDAO.retornarValorAlfanumerico("PROGRAMAFIDELIZACION");
		String url = buildUrlFidelizacion(nombres, apellidos, direccion, telefonoCelular, email, programaFidel, adi);
		return (getResponseFromUrl(url, true).toJSONString());
	}

	/**
	 * Método que arma el String para consumir el servicio para creación del cliente
	 * e inclusión en servicio de fidelización
	 * 
	 * @param nombres
	 * @param apellidos
	 * @param direccion
	 * @param telefonoCelular
	 * @param email
	 * @param programa
	 * @param isAdd
	 * @return
	 */
	private String buildUrlFidelizacion(String nombres, String apellidos, String direccion, String telefonoCelular,
			String email, String programa, boolean isAdd) {
		StringBuilder url = new StringBuilder(FIDELIZACION_SMG_URL);
		url.append("?");
		try {
			url.append("nombres=").append(URLEncoder.encode(nombres, "UTF-8")).append("&apellidos=")
					.append(URLEncoder.encode(apellidos, "UTF-8")).append("&direccion=")
					.append(URLEncoder.encode(direccion, "UTF-8")).append("&telefonocelular=")
					.append(URLEncoder.encode(telefonoCelular, "UTF-8")).append("&email=")
					.append(URLEncoder.encode(email, "UTF-8")).append("&nombre_programa=")
					.append(URLEncoder.encode(programa, "UTF-8")).append("&isAdd=").append(isAdd);
		} catch (UnsupportedEncodingException e) {
			throw new RuntimeException("Error encoding URL parameters", e);
		}
		return url.toString();
	}

	/**
	 * Método que se encarga de la ejecución de servicio luego de armada al URL
	 * 
	 * @param url
	 * @param extractNumeracion
	 * @return
	 */
	private JSONObject getResponseFromUrl(String url, boolean extractNumeracion) {
		JSONObject respuesta = null;
		try {
			Request request = new Request.Builder().url(url).addHeader(CONTENT_TYPE, APPLICATION_JSON)
					.addHeader(ACCEPT, APPLICATION_JSON).get().build();

			OkHttpClient client = utilidadesCC.ClientesHttp.ok();
			try (okhttp3.Response response = client.newCall(request).execute()) {
				int statusCode = response.code();

				if (statusCode == 200) {
					String responseBody = response.body().string();
					JSONParser parser = new JSONParser();
					Object objParser = parser.parse(responseBody);
					respuesta = (JSONObject) objParser;
				}
			}
		} catch (Exception e) {
			System.out.println(e);
		}

		return respuesta;
	}

	/**
	 * Método que recibe en el primer nivel es decir directamente del servicio la
	 * solicitud para incorporara la solicitud de factura electrónica de un pedido
	 * proveniente de la WEB.
	 * 
	 * @param datos
	 * @param authHeader
	 * @return
	 * @throws IOException
	 */
	public String procesarSolFacturaPedidoWebBOTNiv1(String datos, String authHeader) throws IOException {
		String respuesta = "";

		// Vamos a realizar la extracción del parámetro
		String parametrosDecode = java.net.URLDecoder.decode(datos, StandardCharsets.UTF_8.name());
		Map parSep = separarURL(parametrosDecode);
		String lead = (String) parSep.get("leads[status][0][id]");
		
        int leadNum;

        try {

            leadNum = Integer.parseInt(lead);

        } catch (NumberFormatException e) {

        	leadNum = 0;
        }
        
		// Realizamos la inserción de log con el JSON recibido
		int idLog = LogPedidoVirtualKunoDAO.insertarLogCRMBOT(datos, authHeader, "F",leadNum);
        
		// Ya tenemos la información del LEAD, por lo tanto realizaremos la consulta de
		// la información
		String infLead = obtenerInformacionLeadCRM(lead);
		// System.out.println("información " + infLead);
		LogPedidoVirtualKunoDAO.actualizarLogCRMBOT(idLog, infLead, lead, "F");
		procesarSolFacturaPedidoWebBOTNiv2(infLead, lead, idLog);
		return (respuesta);
	}

	/**
	 * Método que realiza en segundo nivel la atención de la solicitud de factura
	 * electrónica por pedido web, se encarga de descomponer la información recibida
	 * y realizar las acciones correspondientes.
	 * 
	 * @param datosJSON
	 * @param lead
	 * @param idLog
	 */
	public void procesarSolFacturaPedidoWebBOTNiv2(String datosJSON, String lead, int idLog) {
		String resultadoProceso = "";
		int tipoClienteFAC = 2;
		String identificacion = "";
		String nombreClienteFactura = "";
		String correoElecFactura = "";
		// Campo importante para distinguir el pedido
		String facturaWEB = "";
		// Para realizar el último parseo
		JSONParser parserFinal = new JSONParser();
		Object objParserFinal;
		// Aqui estamos verificando la utilización del valor
		JSONObject valor = new JSONObject();
		JSONArray valorArreglo = new JSONArray();
		String strValor = "";
		try {
			JSONParser parser = new JSONParser();
			Object objParser = parser.parse(datosJSON);
			JSONObject jsonGeneral = (JSONObject) objParser;
			JSONArray customFieldsArray = new JSONArray();
			try {
				String customFieldsValues = (String) jsonGeneral.get("custom_fields_values").toString();
				Object objcustomFieldsValues = parser.parse(customFieldsValues);
				customFieldsArray = (JSONArray) objcustomFieldsValues;
			} catch (Exception e1) {
				resultadoProceso = resultadoProceso
						+ " Se tiene error dado que el LEAD no tiene los datos de pedido, posiblemente no es un LEAD de pedido de BOT o no están llenos los campos.";
				// Tratar problema de no tener campos adicionales
			}
			// Continuamos con la recolección de la información para el pedido
			for (int i = 0; i < customFieldsArray.size(); i++) {
				// Tomamos el elemento para procesar
				JSONObject objTemp = (JSONObject) customFieldsArray.get(i);
				String clave = objTemp.get("field_name").toString().toLowerCase();
				String values = objTemp.get("values").toString();
				Object objValues = parser.parse(values);
				JSONArray valuesArray = (JSONArray) objValues;
				if (clave.equals(new String("adicion"))) {
					objParserFinal = parserFinal.parse(valuesArray.get(0).toString());
					// Necesitamos probar una pedido con varias adiciones
					// valorArreglo = (JSONArray) objParserFinal;
					valor = (JSONObject) objParserFinal;
				} else {
					objParserFinal = parserFinal.parse(valuesArray.get(0).toString());
					valor = (JSONObject) objParserFinal;
				}
				strValor = valor.get("value").toString();
				strValor = strValor.replaceAll("'", " ");
				// Dependiendo del campos se tendrá la recuperación del mismo
				if (clave.equals(new String("# tipo de cliente fac"))) {
					try {
						tipoClienteFAC = Integer.parseInt(strValor);
					} catch (Exception e) {
						tipoClienteFAC = 2;
					}

				} else if (clave.equals(new String("# nit o cc"))) {
					identificacion = strValor;
				} else if (clave.equals(new String("# nombre empresa o cliente"))) {
					nombreClienteFactura = strValor;
				} else if (clave.equals(new String("# correo electrónico fac"))) {
					correoElecFactura = strValor;
				} else if (clave.equals(new String("# factura web"))) {
					facturaWEB = strValor;
				}
				// Se realiza procesamiento de la solicitud
				procesarSolFacturaPedidoWebBOT(tipoClienteFAC, identificacion, nombreClienteFactura, correoElecFactura,
						facturaWEB);
			}
		} catch (Exception e) {
			// Trabajar excepción de que no se pudo obtener información del LEAD y no se
			// pudo crear
			resultadoProceso = resultadoProceso
					+ " Se tiene error dado que el LEAD no tiene los datos de pedido, posiblemente no es un LEAD de pedido de BOT o no están llenos los campos.";
		}
	}

	/**
	 * Método que posee la lógica para el procesamiento de la información para ser
	 * incorporada al pedido para que este sea facturado
	 * 
	 * @param idTipoCliente
	 * @param identificacion
	 * @param nombreClienteFact
	 * @param correoFac
	 * @param facturaWeb
	 */
	public void procesarSolFacturaPedidoWebBOT(int idTipoCliente, String identificacion, String nombreClienteFact,
			String correoFac, String facturaWeb) {
		if (facturaWeb == null || facturaWeb.trim().isEmpty()) {
			System.out.println("solicitud de factura: '# factura web' vacia o nula. Se omite consulta.");
			return;
		}
		BigInteger idOrdenComercio = null;
		HttpClient client = utilidadesCC.ClientesHttp.apache();
		try {
			BigInteger valorOrden = new BigInteger(facturaWeb.trim());
			if (valorOrden.signum() > 0) {
				idOrdenComercio = valorOrden;
			}
		} catch (Exception e) {
			System.out.println("solicitud de factura: numero de orden no numerico (" + facturaWeb + "): " + e);
		}
		if (idOrdenComercio == null) {
			System.out.println("solicitud de factura: numero de orden invalido (" + facturaWeb + "). Se omite consulta.");
			return;
		}
		Pedido infoPedido = PedidoDAO.ConsultaPedidoXOrden(idOrdenComercio);
		if (infoPedido.getIdcliente() > 0) {
			// Signfica que fue encontrado un cliente y debemos de realizar la actualización
			// de la información
			ClienteDAO.actualizarInformacionFacturacion(infoPedido.getIdcliente(), idTipoCliente, identificacion,
					nombreClienteFact, correoFac);
			// Validamos si el pedido ya fue enviado a tienda en cuyo caso es necesario
			// realizar la actualización en el sistema de tienda
			if (infoPedido.getNumposheader() > 0) {
				// Nos queda faltando el consumo de servicio para en la tienda actualizar el
				// cliente y su información de facturación
				Tienda tienda = TiendaDAO.obtenerTienda(infoPedido.getTienda().getIdTienda());
				if (tienda != null) {
					try {
						identificacion = URLEncoder.encode(identificacion, "UTF-8");
						nombreClienteFact = URLEncoder.encode(nombreClienteFact, "UTF-8");
						correoFac = URLEncoder.encode(correoFac, "UTF-8");
					} catch (Exception e) {
					}
					// Realizar invocación de servicio en tienda
					String rutaURL = tienda.getUrl() + "ActualizarInfoFacElectronica?idpedidotienda="
							+ infoPedido.getNumposheader() + "&idtipocliente=" + idTipoCliente + "&identificacion="
							+ identificacion + "&nombreclientefact=" + nombreClienteFact + "&correofact=" + correoFac;
					System.out.println(rutaURL);
					HttpGet request = new HttpGet(rutaURL);
					try {
						HttpResponse responseFinPed = client.execute(request);
						try {
							if (responseFinPed.getEntity() != null) {
								EntityUtils.toString(responseFinPed.getEntity(), StandardCharsets.UTF_8);
							}
						} finally {
							EntityUtils.consumeQuietly(responseFinPed.getEntity());
						}
					} catch (Exception e) {
						System.out.println(e.toString());
					}
				}
			}
		}
	}

	public String procesarEncuestaServicio(String datos, String authHeader) {
		String respuesta = "";


		try {
			String parametrosDecode = java.net.URLDecoder.decode(datos, StandardCharsets.UTF_8.name());
			Map<String, String> parametros = separarURL(parametrosDecode);
			String lead = parametros.get("leads[status][0][id]");
			if (lead == null || lead.isEmpty()) {
				return "No se encontró información del LEAD.";
			}

	        int leadNum;

	        try {

	            leadNum = Integer.parseInt(lead);

	        } catch (NumberFormatException e) {

	        	leadNum = 0;
	        }
	        
	        
			int idLog = LogPedidoVirtualKunoDAO.insertarLogCRMBOT(datos, authHeader, "ES" ,leadNum);
			
			String infLead = obtenerInformacionLeadCRM(lead);
			LogPedidoVirtualKunoDAO.actualizarLogCRMBOT(idLog, infLead, lead, "ES");

			EncuestaServicio encuestaServicio = new EncuestaServicio();
			List<RespuestaServicio> respuestaServicio = new ArrayList<>();
			int idpedido = 0;
			String tipo_atencion = "";
			String nombre_cliente = "";
			String telefono = "";
			int idtienda = 0;

			// 🔹 Nuevo: obtener preguntas de encuesta servicio desde BD
			List<org.json.JSONObject> preguntas = EmpleadoEncuestaDAO.obtenerPreguntas_es();

			JSONParser parser = new JSONParser();
			JSONObject jsonGeneral = (JSONObject) parser.parse(infLead);
			JSONArray customFieldsArray = (JSONArray) jsonGeneral.get("custom_fields_values");

			if (customFieldsArray != null && !customFieldsArray.isEmpty()) {
				for (Object obj : customFieldsArray) {
					JSONObject campo = (JSONObject) obj;
					String clave = (String) campo.get("field_name");
					if (clave == null)
						continue;

					clave = clave.toLowerCase().trim();
					JSONArray valuesArray = (JSONArray) campo.get("values");
					if (valuesArray == null || valuesArray.isEmpty())
						continue;

					JSONObject valorObj = (JSONObject) valuesArray.get(0);
					String valor = String.valueOf(valorObj.get("value")).replace("'", " ");

					// 🔹 Buscar coincidencia con preguntas de servicio
					for (org.json.JSONObject preg : preguntas) {
						int idPregunta = preg.getInt("idpregunta");
						String titulo = preg.getString("titulo").toLowerCase().trim();

						if (clave.equalsIgnoreCase(titulo)) {
							respuestaServicio.add(new RespuestaServicio(idPregunta, valor, titulo));
							break;
						}
					}

					// 🔹 Manejo de campos especiales (no preguntas, sino datos del cliente)
					if ("# factura web".equalsIgnoreCase(clave)) {
						try {
							idpedido = Integer.parseInt(valor);
						} catch (NumberFormatException e) {
							idpedido = 0;
						}
					} else if ("tipo de atencion ?".equalsIgnoreCase(clave)) {
						tipo_atencion = valor;
					} else if ("nombre cliente".equalsIgnoreCase(clave)) {
						nombre_cliente = valor;
					} else if ("numero de teléfono".equalsIgnoreCase(clave)) {
						telefono = valor;
					} else if ("id tienda".equalsIgnoreCase(clave)) {
						try {
							idtienda = Integer.parseInt(valor);
						} catch (NumberFormatException e) {
							idtienda = 0;
						}
					}
				}
			}

			// Guardar la encuesta
			encuestaServicio.setIdpedido(idpedido);
			encuestaServicio.setRespuesta(respuestaServicio);
			encuestaServicio.setTipo_atencion(tipo_atencion);
			encuestaServicio.setNombre_cliente(nombre_cliente);
			encuestaServicio.setTelefono(telefono);
			encuestaServicio.setIdtienda(idtienda);

			LogEncuestaServicioDAO.actualizarLlenadoLogEncuestaServicio(idtienda, idpedido);
			EmpleadoEncuestaDAO.insertarEncuestaServicio(encuestaServicio);
			EmpleadoEncuestaDAO.insertarClienteServicio(encuestaServicio);

		} catch (Exception e) {
			respuesta = "Error al procesar datos: " + e.getMessage();
		}

		return respuesta;
	}

	public String procesarEncuestaPqrs(String datos, String authHeader) {
		String respuesta = "";
		try {

			String parametrosDecode = URLDecoder.decode(datos, StandardCharsets.UTF_8.name());
			Map<String, String> parametros = separarURL(parametrosDecode);
			String lead = parametros.get("leads[status][0][id]");
			if (lead == null || lead.isEmpty()) {
				return "No se encontró información del LEAD.";
			}

			String infLead = obtenerInformacionLeadCRM(lead);

			EncuestaPqrs encuestaPqrs = new EncuestaPqrs();
			List<RespuestaEncuestaPqrs> respuestaEncuestapqrs = new ArrayList<>();
			int idpqrs = 0;
			String nombre_cliente = "";
			String telefono_cliente = "";

			List<org.json.JSONObject> preguntas = SolicitudPQRSDAO.obtenerPreguntas_epq();

			JSONParser parser = new JSONParser();
			JSONObject jsonGeneral = (JSONObject) parser.parse(infLead);
			JSONArray customFieldsArray = (JSONArray) jsonGeneral.get("custom_fields_values");

			if (customFieldsArray != null && !customFieldsArray.isEmpty()) {
				for (Object obj : customFieldsArray) {
					JSONObject campo = (JSONObject) obj;
					String clave = (String) campo.get("field_name");
					if (clave == null)
						continue;

					clave = clave.toLowerCase().trim();
					JSONArray valuesArray = (JSONArray) campo.get("values");
					if (valuesArray == null || valuesArray.isEmpty())
						continue;

					JSONObject valorObj = (JSONObject) valuesArray.get(0);
					String valor = String.valueOf(valorObj.get("value")).replace("'", " ");

					// Buscar coincidencia con preguntas
					for (org.json.JSONObject preg : preguntas) {
						int idPregunta = preg.getInt("idpregunta");
						String titulo = preg.getString("titulo").toLowerCase().trim();

						if (clave.equalsIgnoreCase(titulo)) {
							respuestaEncuestapqrs.add(new RespuestaEncuestaPqrs(idPregunta, valor, titulo));
							break; // si ya coincide con una, no hace falta seguir buscando
						}
					}

					if (clave.equalsIgnoreCase("id pqrs")) {
						try {
							idpqrs = Integer.parseInt(valor);
						} catch (NumberFormatException e) {
							idpqrs = 0;
						}
					} else if (clave.equalsIgnoreCase("nombre cliente pqrs")) {
						nombre_cliente = valor;
					} else if (clave.equalsIgnoreCase("teléfono cliente pqrs")) {
						telefono_cliente = valor;
					}

				}
			}

			encuestaPqrs.setIdpqrs(idpqrs);
			encuestaPqrs.setRespuesta(respuestaEncuestapqrs);
			SolicitudPQRSDAO.insertarEncuestaPqrs(encuestaPqrs);

		} catch (Exception e) {
			respuesta = "Error al procesar datos: " + e.getMessage();
		}

		return respuesta;
	}

	public String procesarEncuestaGenerica(String datos, String authHeader) {
		try {
			String parametrosDecode = URLDecoder.decode(datos, StandardCharsets.UTF_8.name());
			Map<String, String> parametros = separarURL(parametrosDecode);

			String lead = parametros.get("leads[status][0][id]");
			if (lead == null || lead.isEmpty()) {
				return "No se encontró información del LEAD.";
			}

			String infLead = obtenerInformacionLeadCRM(lead);

			// Preparar objetos
			EncuestaGenerica encuestaGenerica = new EncuestaGenerica();
			List<RespuestaEncuestaGen> respuestas = new ArrayList<>();
			int idPedido = 0;

			List<org.json.JSONObject> preguntas = PedidoDAO.obtenerPreguntas_eg();

			// Parseo del JSON del Lead
			JSONObject jsonGeneral = (JSONObject) new JSONParser().parse(infLead);
			JSONArray customFieldsArray = (JSONArray) jsonGeneral.get("custom_fields_values");

			if (customFieldsArray != null) {
				for (Object obj : customFieldsArray) {
					JSONObject campo = (JSONObject) obj;
					String clave = String.valueOf(campo.get("field_name"));
					if (clave == null || clave.isEmpty())
						continue;

					clave = clave.toLowerCase().trim();
					JSONArray valuesArray = (JSONArray) campo.get("values");
					if (valuesArray == null || valuesArray.isEmpty())
						continue;

					JSONObject valorObj = (JSONObject) valuesArray.get(0);
					String valor = String.valueOf(valorObj.get("value")).replace("'", " ");

					// Buscar coincidencia con preguntas
					for (org.json.JSONObject preg : preguntas) {
						int idPregunta = preg.getInt("idpregunta");
						String titulo = preg.getString("titulo").toLowerCase().trim();

						if (clave.equalsIgnoreCase(titulo)) {
							respuestas.add(new RespuestaEncuestaGen(idPregunta, valor, titulo));
							break; // si ya coincide con una, no hace falta seguir buscando
						}
					}

					// Validar si es el número de pedido
					if (clave.equalsIgnoreCase("# de pedido")) {
						try {
							idPedido = Integer.parseInt(valor);
						} catch (NumberFormatException ignored) {
							idPedido = 0;
						}
					}
				}
			}

			// Guardar datos
			encuestaGenerica.setIdpedido(idPedido);
			encuestaGenerica.setRespuesta(respuestas);
			PedidoDAO.insertarEncuestaGenerica(encuestaGenerica);

			return ""; // sin errores

		} catch (Exception e) {
			return "Error al procesar datos: " + e.getMessage();
		}
	}

	/**
	 * Método que se encarga de enviar correo para parsing y generación de LEAD para
	 * las encuestas de servicio
	 * 
	 * @param nombreCliente
	 * @param telefonoCelular
	 * @param numeroPedido
	 */
	public void enviarCorreoParsingEncuestaServicio(String nombreCliente, String telefonoCelular, String numeroPedido,
			String email) {
		boolean correoCorrecto;
		String cuentaCorreo = ParametrosDAO.retornarValorAlfanumerico("CUENTACORREOWOMPI");
		String claveCorreo = ParametrosDAO.retornarValorAlfanumerico("CLAVECORREOWOMPI");
		String imagenWompi = ParametrosDAO.retornarValorAlfanumerico("IMAGENPAGOWOMPI");
		Correo correo = new Correo();
		correo.setAsunto("ENCUESTA PEDIDO # " + numeroPedido);
		ArrayList correos = new ArrayList();
		correos = GeneralDAO.obtenerCorreosParametro("PARSERENCUESTASERVICIO");
		correo.setContrasena(claveCorreo);
		correo.setUsuarioCorreo(cuentaCorreo);
		String mensajeCuerpoCorreo = "Numero Pedido:" + numeroPedido + " \n <br>" + "Nombre Cliente:" + nombreCliente
				+ " \n <br>" + "Numero Telefono:" + telefonoCelular + " \n <br>" + "email:" + email + " \n <br>";
		;
		correo.setMensaje(mensajeCuerpoCorreo);
		ControladorEnvioCorreo contro = new ControladorEnvioCorreo(correo, correos);
		correoCorrecto = contro.enviarCorreo();
	}

	/**
	 * Envío correo de prueba para parsing
	 */
	public String enviarCorreoPruebaEncuesta() {
		enviarCorreoParsingEncuestaServicio("JUAN DAVID BOTERO DUQUE", "3148807773", "342193939", "jubote1@gmail.com");
		return ("");
	}

	public static boolean isReachableByPing(String Host) {
		try {
			String cmd = "";
			if (System.getProperty("os.name").startsWith("Windows")) {
				// For Windows
				cmd = "ping -n 1 " + Host;
			} else {
				// For Linux and OSX
				cmd = "ping -c 1 " + Host;
			}

			Process myProcess = Runtime.getRuntime().exec(cmd);
			myProcess.waitFor();

			if (myProcess.exitValue() == 0) {

				return true;
			} else {

				return false;
			}

		} catch (Exception e) {

			e.printStackTrace();
			return false;
		}
	}

	/**
	 * Método que retornará la inserción de la solicitud de conciliación
	 * 
	 * @param solicitud
	 * @return
	 */
	public String insertarSolicitudConciliacion(SolicitudConciliacion solicitud) {
		boolean insercion = SolicitudConciliacionDAO.insertarSolicitudConciliacion(solicitud);
		JSONObject respuestaJSON = new JSONObject();
		respuestaJSON.put("respuesta", insercion);
		return (respuestaJSON.toJSONString());

	}

	/**
	 * Método que trae la cantidad de solicitudes de conciliación pendientes en los
	 * últimos 7 días.
	 * 
	 * @param idTienda
	 * @return
	 */
	public String existeSolicitudConciliacion(int idTienda) {
		String respuesta = "";
		int pendientes = 0;
		pendientes = SolicitudConciliacionDAO.existeSolicitudConciliacion(idTienda);
		if (pendientes > 0) {
			int antiguas = SolicitudConciliacionDAO.contarPendientesAntiguas(idTienda);
			respuesta = "La tienda tiene " + pendientes + (pendientes == 1 ? " solicitud" : " solicitudes")
					+ " de conciliaci\u00f3n pendiente" + (pendientes == 1 ? "" : "s") + " de solucionar (de los \u00faltimos "
					+ SolicitudConciliacionDAO.diasAlcanceAviso() + " d\u00edas)"
					+ (antiguas > 0 ? ": " + antiguas + " con m\u00e1s de " + SolicitudConciliacionDAO.DIAS_RECIENTE + " d\u00edas sin resolver" : "")
					+ ".";
		}
		JSONObject respuestaJSON = new JSONObject();
		respuestaJSON.put("respuesta", respuesta);
		return (respuestaJSON.toJSONString());
	}

	/**
	 * Método que nos retornará en un json un booleano qeu nos indicará si se puede
	 * o no cerrar el sistema dado que hay que hay partidas pendientes de validación
	 * 
	 * @param idTienda
	 * @return
	 */
	public String validarCierreSolicitudConciliacion(int idTienda) {
		boolean respuesta = SolicitudConciliacionDAO.validarCierreSolicitudConciliacion(idTienda);
		JSONObject respuestaJSON = new JSONObject();
		respuestaJSON.put("respuesta", respuesta);
		return (respuestaJSON.toJSONString());
	}

	/**
	 * Las solicitudes de conciliacion, con su resumen.
	 *
	 * Se devuelve tambien el resumen -cuantas y por cuanto, separando FALTANTE de
	 * SOBRANTE- para que la pantalla no tenga que sumarlo en el navegador y para
	 * que se vea el tamano del pendiente antes de mirar el detalle.
	 *
	 * @param idTienda 0 = todas
	 */
	public static String consultarSolicitudConciliacion(final int idTienda, final String fechaDesde,
			final String fechaHasta, final String estado) {
		final ArrayList<SolicitudConciliacion> solicitudes =
				SolicitudConciliacionDAO.consultarSolicitudes(idTienda, fechaDesde, fechaHasta, estado);
		final JSONArray filas = new JSONArray();
		int pendFaltante = 0;
		int pendSobrante = 0;
		double valFaltante = 0;
		double valSobrante = 0;
		int diasMasVieja = 0;
		for (int i = 0; i < solicitudes.size(); i++) {
			final SolicitudConciliacion s = solicitudes.get(i);
			final JSONObject f = new JSONObject();
			f.put("idsolicitud", s.getIdSolicitud());
			f.put("fecha", s.getFecha());
			f.put("origen", s.getOrigen());
			f.put("descripcion", s.getDescripcion());
			f.put("idtienda", s.getIdTienda());
			f.put("nombretienda", s.getNombreTienda());
			f.put("categoria", s.getCategoria());
			f.put("valor_analizar", s.getValorAnalizar());
			f.put("estado", s.getEstado());
			f.put("valor_final", s.getValorFinal());
			f.put("telefono", s.getTelefono());
			f.put("idpedidotienda", s.getIdPedidoTienda());
			f.put("dias", s.getDias());
			f.put("usuario_procesa", s.getUsuarioProcesa());
			f.put("fecha_procesa", s.getFechaProcesa());
			f.put("observacion_cierre", s.getObservacionCierre());
			filas.add(f);

			if ("PENDIENTE".equalsIgnoreCase(s.getEstado())) {
				if ("FALTANTE".equalsIgnoreCase(s.getCategoria())) {
					pendFaltante++;
					valFaltante = valFaltante + s.getValorAnalizar();
				} else if ("SOBRANTE".equalsIgnoreCase(s.getCategoria())) {
					pendSobrante++;
					valSobrante = valSobrante + s.getValorAnalizar();
				}
				if (s.getDias() > diasMasVieja) {
					diasMasVieja = s.getDias();
				}
			}
		}
		final JSONObject resumen = new JSONObject();
		resumen.put("pend_faltante", pendFaltante);
		resumen.put("pend_sobrante", pendSobrante);
		resumen.put("val_faltante", valFaltante);
		resumen.put("val_sobrante", valSobrante);
		resumen.put("dias_mas_vieja", diasMasVieja);
		resumen.put("total", solicitudes.size());

		final JSONObject respuesta = new JSONObject();
		respuesta.put("solicitudes", filas);
		respuesta.put("resumen", resumen);
		return (respuesta.toJSONString());
	}

	/** Guarda la resolucion de una diferencia de conciliacion. */
	public static String actualizarSolicitudConciliacion(final int idSolicitud, final double valorFinal,
			final String estado, final String observacion, final String usuario) {
		final boolean actualizo = SolicitudConciliacionDAO.actualizarSolicitud(idSolicitud, valorFinal,
				estado, observacion, usuario);
		final JSONObject r = new JSONObject();
		r.put("respuesta", actualizo ? "OK" : "ERROR");
		return (r.toJSONString());
	}

	/**
	 * Pagos QR/Datafono que hay en vivo en la base local de una tienda, para
	 * cruzarlos contra una diferencia de conciliacion. Consulta en tiempo real
	 * el computador de la tienda -si esta apagado o inalcanzable, se distingue
	 * de "no hay pagos" con un mensaje de error explicito, para que no se
	 * confunda una cosa con la otra.
	 *
	 * @param idTienda   tienda a consultar
	 * @param origen     "DATAFONO" o "QR"
	 * @param fechaDesde en yyyy-MM-dd
	 * @param fechaHasta en yyyy-MM-dd
	 */
	@SuppressWarnings("unchecked")
	public static String consultarPagosTiendaConciliacion(final int idTienda, final String origen,
			final String fechaDesde, final String fechaHasta) {
		final JSONObject respuesta = new JSONObject();
		final Tienda tienda = TiendaDAO.retornarTienda(idTienda);
		if (tienda == null || tienda.getHosbd() == null || tienda.getHosbd().trim().isEmpty()) {
			respuesta.put("error", "Esta tienda no tiene una base local configurada (hosbd vacio).");
			respuesta.put("pagos", new JSONArray());
			return (respuesta.toJSONString());
		}
		final ArrayList<capaModeloCC.PagoTiendaConciliacion> pagos = ConciliacionTiendaDAO
				.consultarPagosTienda(tienda.getHosbd(), origen, fechaDesde, fechaHasta);
		if (pagos == null) {
			respuesta.put("error", "No se pudo conectar con el computador de " + tienda.getNombreTienda()
					+ ". Verifique que este encendido y conectado a la red.");
			respuesta.put("pagos", new JSONArray());
			return (respuesta.toJSONString());
		}
		final JSONArray pagosJSON = new JSONArray();
		for (final capaModeloCC.PagoTiendaConciliacion pago : pagos) {
			final JSONObject p = new JSONObject();
			p.put("idpedidotienda", pago.getIdPedidoTienda());
			p.put("fecha", pago.getFecha());
			p.put("nombrecliente", pago.getNombreCliente());
			p.put("telefono", pago.getTelefono());
			p.put("valorformapago", pago.getValorFormaPago());
			p.put("totalneto", pago.getTotalNeto());
			p.put("referenciadatafono", pago.getReferenciaDatafono());
			p.put("anulado", pago.isAnulado());
			p.put("estacion", pago.getEstacion());
			pagosJSON.add(p);
		}
		respuesta.put("pagos", pagosJSON);
		return (respuesta.toJSONString());
	}

	public String validarExistenciaProductoPedido(int idPedido, int idProducto) {
		boolean respuesta = PedidoDAO.validarExistenciaPedido(idPedido, idProducto);
		JSONObject resultado = new JSONObject();
		resultado.put("respuesta", respuesta);
		return (resultado.toJSONString());
	}

	public static String registrarAlertaEntregaDom(AlertaEntregaDom alertaEntregaDom) {
		// int idpedido ,int idusuario, String descripcion, boolean error ,double
		// lat_dom ,double long_dom ,double lat_cli ,double long_cli
		JSONObject respuesta = new JSONObject();
		boolean registroAlerta = PedidoDAO.registrarAlertaEntregaDom(alertaEntregaDom);
		respuesta.put("success", registroAlerta);
		return (respuesta.toJSONString());
	}

	public String obtenerCantidadProductoVendidoFecha(int idProducto) {
		JSONObject respuesta = new JSONObject();
		int cantidad = PedidoDAO.obtenerCantidadProductoVendidoFecha(idProducto);
		respuesta.put("cantidad", cantidad);

		return (respuesta.toJSONString());
	}

	/**
	 * Método de la capa controlador que entrega los productos vendidos de por
	 * asesor del Contact en un rango de fechas
	 * 
	 * @param fechaInicial
	 * @param fechaFinal
	 * @param asesor
	 * @return
	 */
	public String ConsultarVentasAsesor(String fechaInicial, String fechaFinal, String asesor) {
		ArrayList ventasAsesor = PedidoDAO.consultarVentasAsesor(fechaInicial, fechaFinal, asesor);
		JSONObject cadaRespuestaJSON = new JSONObject();
		JSONArray respuestaJSON = new JSONArray();
		String[] filaTemp;
		for (int i = 0; i < ventasAsesor.size(); i++) {
			filaTemp = (String[]) ventasAsesor.get(i);
			cadaRespuestaJSON = new JSONObject();
			cadaRespuestaJSON.put("cantidad", Double.parseDouble(filaTemp[0]));
			cadaRespuestaJSON.put("producto", filaTemp[1]);
			respuestaJSON.add(cadaRespuestaJSON);
		}
		return (respuestaJSON.toString());
	}

	/**
	 * Método que retornar el total de venta de un asesor del contact center en un
	 * rango de fechas
	 * 
	 * @param fechaInicial
	 * @param fechaFinal
	 * @param asesor
	 * @return
	 */
	public String consultarVentasSemanaAsesor(String fechaInicial, String fechaFinal, String asesor) {
		double ventaTotal = PedidoDAO.consultarVentasSemanaAsesor(fechaInicial, fechaFinal, asesor);
		JSONObject respuestaJSON = new JSONObject();
		respuestaJSON.put("ventatotal", ventaTotal);
		return (respuestaJSON.toString());
	}

	/**
	 * Método en capa controladora que nos retornará un JSON indicando si el número
	 * de pedido determinado con la tienda, está en el rango razonable de 7 días
	 * para calificar o para saber si se permite la calificación de la encuesta
	 * 
	 * @param idPedido
	 * @param idTienda
	 * @return
	 * @throws SQLException
	 */
	public String validarPedidoEncuesta(int idPedido, int idTienda) throws Exception {
		JSONObject respuestaJSON = new JSONObject();
		boolean estaEnRango = false;
		var rangos = PedidoDAO.obtenerRangoPedidosTienda(idTienda);
		long inicio = rangos.getKey();

		long numFinal = rangos.getValue() + 100;
		//boolean yaExisteEncuesta = EmpleadoEncuestaDAO.validarExisteEncuestaPedido(idPedido, idTienda);
		//if(idPedido >= inicio & idPedido <= numFinal & !yaExisteEncuesta)
		if(idPedido >= inicio & idPedido <= numFinal)
		{

			estaEnRango = true;
		}
		respuestaJSON.put("resultado", estaEnRango);
		return (respuestaJSON.toJSONString());
	}

	/**
	 * Método en capa controladora que se encargada dado un pedido de tienda y un
	 * idtienda, retornar el idcliente asociado al pedido
	 * 
	 * @param numposheader
	 * @param idTienda
	 * @return
	 */
	public int obtenerIdClientePedido(int numposheader, int idTienda) {
		int idCliente = PedidoDAO.obtenerIdClientePedido(numposheader, idTienda);
		return (idCliente);
	}

	private static final ExecutorService executorNotificacionesTienda =
	        Executors.newFixedThreadPool(3);

	public static boolean registrarNotificacionATienda(int idtienda, Notificaciones notificacion) {

	    boolean ok = false;

	    try {

	        Tienda tienda = TiendaDAO.obtenerTienda(idtienda);

	        if (tienda == null || tienda.getUrl() == null) {
	            System.out.println("No se encontro URL de tienda para notificacion");
	            return false;
	        }

	        RequestConfig config = RequestConfig.custom()
	        		.setConnectTimeout(5000)
	        		.setConnectionRequestTimeout(3000)
	        		.setSocketTimeout(10000)
	                .build();

	        HttpClient client = utilidadesCC.ClientesHttp.apache();

	        String url = tienda.getUrl() + "RegistrarNotificacionTienda";

	        HttpPost post = new HttpPost(url);
	        //Los tiempos de esta llamada son mas cortos que los del cliente
	        //compartido, porque va contra la URL de una tienda que puede estar
	        //apagada. En Apache el RequestConfig se le pone a la peticion.
	        post.setConfig(config);

	        List<NameValuePair> params = new ArrayList<>();
	        params.add(new BasicNameValuePair("mensaje", notificacion.getMensaje()));
	        params.add(new BasicNameValuePair("idpedido", String.valueOf(notificacion.getIdpedido())));
	        params.add(new BasicNameValuePair("origen", notificacion.getOrigen()));

	        post.setEntity(new UrlEncodedFormEntity(params, "UTF-8"));

	        HttpResponse response = client.execute(post);

	        int statusCode = response.getStatusLine().getStatusCode();
	        String respuesta = "";
	        try {
	            if (response.getEntity() != null) {
	                respuesta = EntityUtils.toString(response.getEntity(), StandardCharsets.UTF_8);
	            }
	        } finally {
	            EntityUtils.consumeQuietly(response.getEntity());
	        }

	        System.out.println("Respuesta tienda: " + statusCode + " - " + respuesta);

	        ok = statusCode >= 200
	                && statusCode < 300
	                && "OK".equalsIgnoreCase(respuesta.trim());

	    } catch (Exception e) {
	        System.out.println("No se pudo registrar notificacion en tienda: " + e.toString());
	    }

	    return ok;
	}

	public static void registrarNotificacionATiendaAsync(int idtienda, Notificaciones notificacion) {
	    executorNotificacionesTienda.submit(() -> {
	        boolean ok = registrarNotificacionATienda(idtienda, notificacion);

	        if (!ok) {
	            System.out.println("No se pudo registrar notificacion en tienda " + idtienda);
	        }
	    });
	}
	
	public String validarCobertura(CoberturaRequest request) {
	    Gson gson = new Gson();

	    try {

	        Resultado resultado = UbicacionCtrl.ubicarDireccionEnTienda(request);

	        return gson.toJson(resultado);

	    } catch (Exception e) {
	        System.out.println("Error al validar cobertura: " + e.getMessage());

	        Resultado resultado = new Resultado();
	        resultado.setSuccess(false);
	        resultado.setResultado("Error interno al validar cobertura.");

	        return gson.toJson(resultado);
	    }
	}
	
	public void actualizarPedidoInsertadoLeadCRMBOT(String lead, boolean registrado) {
		// Si no se registró, no actualizamos nada en Kommo
		if (!registrado) {
			return;
		}

		IntegracionCRM intCRM = IntegracionCRMDAO.obtenerInformacionIntegracion("KOMMO");

		final int FIELD_PEDIDO_INSERTADO = 875939;

		int leadId;
		try {
			leadId = Integer.parseInt(lead);
		} catch (NumberFormatException e) {
			System.out.println("Lead inválido, no es un número: " + lead);
			return;
		}

		List<Map<String, Object>> customFields = new ArrayList<>();

		customFields.add(Map.of(
				"field_id", FIELD_PEDIDO_INSERTADO,
				"values", List.of(Map.of("value", "REGISTRADO"))
		));

		Map<String, Object> leadData = Map.of(
				"id", leadId,
				"custom_fields_values", customFields
		);

		Gson gson = new Gson();
		String datos = gson.toJson(List.of(leadData));

		System.out.println("Datos enviados para actualizar pedido insertado: " + datos);

		OkHttpClient client = utilidadesCC.ClientesHttp.ok();
		okhttp3.MediaType mediaType = okhttp3.MediaType.parse("application/json; charset=utf-8");
		RequestBody body = RequestBody.create(mediaType, datos);

		Request request = new Request.Builder()
				.url("https://pizzaamericana.kommo.com/api/v4/leads")
				.patch(body)
				.addHeader("Authorization", "Bearer " + intCRM.getAccessToken())
				.build();

		try (okhttp3.Response response = client.newCall(request).execute()) {
			String respuestaJSON = response.body() != null ? response.body().string() : "";
			System.out.println("Response Code: " + response.code());
			System.out.println("Response Body: " + respuestaJSON);

			if (!response.isSuccessful()) {
				System.out.println("Error actualizando campo PEDIDO INSERTADO en CRM. Código: " + response.code());
			}
		} catch (Exception e) {
			System.out.println("Error en request a CRM: " + e.getMessage());
		}
	}

	
	/**
     * Método que se encargará de enviar mensaje de Brevo en el ProyectoPizzaAmericana
     * @param idplantilla
     * @param telefono
     * @param params
     * @return
     * @throws IOException
     * @throws InterruptedException
     */
    public String enviarMensajeWhatsAppBrevo(
    		
            int idplantilla,
            String telefono,
            Map<String, Object> params
    ) throws IOException, InterruptedException {
    	
    	IntegracionCRM brevo = IntegracionCRMDAO.obtenerInformacionIntegracion("BREVO");
    	String BREVO_URL = "https://api.brevo.com/v3/whatsapp/sendMessage";

        String NUMEROWHATSAPPBREVO =
        		ParametrosDAO.retornarValorAlfanumerico("NUMEROWHATSAPPBREVO");
        
        java.net.http.HttpClient CLIENT = utilidadesCC.ClientesHttp.jdk();

        ObjectMapper MAPPER = new ObjectMapper();
        Map<String, Object> body = Map.of(
                "templateId", idplantilla,
                "senderNumber", NUMEROWHATSAPPBREVO,
                "params", params,
                "contactNumbers", List.of("+57" + telefono)
        );

        String jsonBody = MAPPER.writeValueAsString(body);

        String API_KEY = brevo.getAccessToken();

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(BREVO_URL))
                .timeout(Duration.ofSeconds(30))
                .header("accept", "application/json")
                .header("content-type", "application/json")
                .header("api-key", API_KEY)
                .POST(HttpRequest.BodyPublishers.ofString(jsonBody))
                .build();

        java.net.http.HttpResponse<String> response =
                CLIENT.send(request, java.net.http.HttpResponse.BodyHandlers.ofString());

        if (response.statusCode() / 100 == 2) {
            return response.body();
        }

        throw new RuntimeException(
                "Error Brevo WhatsApp HTTP="
                        + response.statusCode()
                        + " -> " + response.body());
    }
    
    
    /**
     * Método que se encarga de enviar la notificación a RAPPI de que el pedido ya está listo para ser recogido por el RAPPITENDERO
     * @param idOrdenComercio
     * @return
     * @throws IOException
     */
    public String marcarListoPedidoIntegracionRAPPI(long idOrdenComercio) throws IOException
	{
		JSONObject respJSON = new JSONObject();
		boolean respuesta = false;
		IntegracionCRM intCRM = IntegracionCRMDAO.obtenerInformacionIntegracion("RAPPI");
		String strBody = "";
		OkHttpClient client = utilidadesCC.ClientesHttp.ok();
		okhttp3.MediaType mediaType = okhttp3.MediaType.parse("application/json");
		RequestBody body = RequestBody.create(mediaType, strBody );
		Request request = new Request.Builder()
		  .url("https://services.rappi.com/api/v2/restaurants-integrations-public-api/orders/"+ idOrdenComercio +"/ready-for-pickup")
		  .post(body)
		  .addHeader("x-authorization", "bearer " + intCRM.getAccessToken())
		  .build();
		try
		{
			okhttp3.Response response = client.newCall(request).execute();
			String respuestaJSON = response.body().string();
			System.out.println("1 " + response.toString());
			//Realizamos el procesamiento del JSON
			if(response.code() == 200)
			{
				//A futuro podremos agregar una lógica aqui
				respJSON.put("respuesta", "OK");
			}else
			{
				respJSON.put("respuesta", "NOK");
			}
		}catch(Exception e)
		{
			System.out.println(e.toString());
			respJSON.put("respuesta", "NOK");
		}
		return(respJSON.toJSONString());
	}
    
    public String consultarAplicabilidadPedidoRAPPICARGO() {


        JSONArray listJSON = new JSONArray();
        ArrayList<Pedido> consultaPedidos = PedidoDAO.consultarAplicabilidadPedidoRAPPICARGO();

        JSONObject resp = new JSONObject();
        resp.put("error", false);
        resp.put("datos", listJSON);

        if (consultaPedidos == null) {
            resp.put("error", true);
            resp.put("mensaje", "Hubo un error al realizar la consulta");
            return resp.toJSONString();
        }

        for (Pedido cadaPedido : consultaPedidos) {

            JSONObject cadaPedidoJSON = new JSONObject();

            cadaPedidoJSON.put("idpedido", cadaPedido.getIdpedido());
            cadaPedidoJSON.put("tienda", cadaPedido.getNombretienda());
            cadaPedidoJSON.put("totalneto", cadaPedido.getTotal_neto());
            cadaPedidoJSON.put("idcliente", cadaPedido.getIdcliente());
            cadaPedidoJSON.put("cliente", cadaPedido.getNombrecliente());
            cadaPedidoJSON.put("estadopedido", cadaPedido.getEstadopedido());
            cadaPedidoJSON.put("enviadopixel", cadaPedido.getEnviadoPixel());

            if (cadaPedido.getEnviadoPixel() == 1) {
                cadaPedidoJSON.put("estadoenviotienda", "ENVIADO A TIENDA");
            } else if (cadaPedido.getEnviadoPixel() == 0) {
                cadaPedidoJSON.put("estadoenviotienda", "PENDIENTE TIENDA");
            } else if (cadaPedido.getEnviadoPixel() == 2) {
                cadaPedidoJSON.put("estadoenviotienda", "PENDIENTE PAGO VIRTUAL");
            }

            cadaPedidoJSON.put("numposheader", cadaPedido.getNumposheader());
            cadaPedidoJSON.put("idtienda", cadaPedido.getTienda().getIdTienda());
            cadaPedidoJSON.put("urltienda", cadaPedido.getTienda().getUrl());
            cadaPedidoJSON.put("stringpixel", cadaPedido.getStringpixel());
            cadaPedidoJSON.put("fechainsercion", cadaPedido.getFechainsercion());
            cadaPedidoJSON.put("fechapedido", cadaPedido.getFechapedido());
            cadaPedidoJSON.put("usuariopedido", cadaPedido.getUsuariopedido());
            cadaPedidoJSON.put("direccion", cadaPedido.getDireccion());
            cadaPedidoJSON.put("telefono", cadaPedido.getTelefono());
            cadaPedidoJSON.put("formapago", cadaPedido.getFormapago());
            cadaPedidoJSON.put("idformapago", cadaPedido.getIdformapago());
            cadaPedidoJSON.put("tiempopedido", cadaPedido.getTiempopedido());
            cadaPedidoJSON.put("idlink", cadaPedido.getIdLink());
            cadaPedidoJSON.put("fechapagovirtual", cadaPedido.getFechaPagoVirtual());
            cadaPedidoJSON.put("fechafinalizacion", cadaPedido.getFechaFinalizacion());
            cadaPedidoJSON.put("programado", cadaPedido.getProgramado());
            cadaPedidoJSON.put("horaprogramado", cadaPedido.getHoraProgramado());
            cadaPedidoJSON.put("idtipopedido", cadaPedido.getIdTipoPedido());
            cadaPedidoJSON.put("usuarioreenvio", cadaPedido.getUsuarioReenvio());

            cadaPedidoJSON.put("aplicaRappiCargoDist", cadaPedido.isAplicaRappiCargoDist());
            cadaPedidoJSON.put("motivoNoAplicaRappiCargo", cadaPedido.getMotivoNoAplicaRappiCargo());
            cadaPedidoJSON.put("bloqueadoPorMarca", cadaPedido.isBloqueadoPorMarca());
            cadaPedidoJSON.put("motivoMarca", cadaPedido.getMotivoMarca());


            listJSON.add(cadaPedidoJSON);
        }

        return resp.toJSONString();
    }


    /**
     * Método que retornará un JSON indicando con booleano si al pedido pasado como parámetro cumple las condiciones para RAPPICARGO
     * @param idPedido
     * @return
     */

    public String consultarAplicabilidadPedidoRAPPICARGO(int idPedido,int  numposheader, int idtienda)
	{
    	JSONObject respuestaJSON = PedidoDAO.consultarAplicabilidadPedidoRAPPICARGO(idPedido,numposheader,idtienda );
    	if (respuestaJSON == null) {
    	    respuestaJSON = new JSONObject();
    	    respuestaJSON.put("resultado", false);
    	    respuestaJSON.put("validacionDistancia", false);
    	    respuestaJSON.put("mensaje", "No se encontró información del pedido en el servidor principal.");
    	}
    	return(respuestaJSON.toJSONString());
	}

	/**
	 * Todo lo que se sabe de la asignacion del pedido a Rappi Cargo, para la tienda.
	 *
	 * Antes devolvia cinco datos -el numero de Rappi, el enlace de seguimiento y las fechas de
	 * entrega y cancelacion- y reventaba con NullPointerException cuando el pedido estaba
	 * marcado como tercerizado pero Cargo todavia no habia mandado ningun evento. Ahora el
	 * armado vive en DetalleCargoCtrl, que saca ademas el repartidor, el ETA, el codigo de
	 * entrega, el efectivo por recoger y la linea de tiempo completa, y que ese caso lo
	 * responde con hayinformacion=false en vez de romperse.
	 *
	 * Las cinco claves viejas siguen llamandose igual y significando lo mismo, para que un POS
	 * que todavia no se haya actualizado siga funcionando sin cambios.
	 */
	public  String consultarInfoRappiCargo(int idPedidoTienda, int idTienda) {
		return capaControladorCC.DetalleCargoCtrl.detalle(idPedidoTienda, idTienda);
	}

}
