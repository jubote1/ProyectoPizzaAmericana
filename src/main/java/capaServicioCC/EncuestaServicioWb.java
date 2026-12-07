package capaServicioCC;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.PrintWriter;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.Part;
import java.lang.reflect.Type;
import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.reflect.TypeToken;

import capaControladorCC.CandidatoCtrl;
import capaControladorCC.ClienteCtrl;
import capaControladorCC.EncuestaCtrl;
import capaControladorCC.PedidoCtrl;
import capaControladorCC.VacanteCtrl;
import capaDAOCC.EmpleadoEncuestaDAO;
import capaDAOCC.EncuestaOrigenDAO;
import capaDAOCC.ParametrosDAO;
import capaDAOCC.PremioSospechosoDAO;
import capaSeguridad.FirmaEncuestaQR;
import capaModeloCC.Candidato;
import capaModeloCC.Cliente;
import capaModeloCC.EncuestaServicio;
import capaModeloCC.ExperienciaCandidato;
import capaModeloCC.FormacionCandidato;

import java.util.List;
import java.util.Objects;
import java.util.logging.Logger;
import java.util.ArrayList;

/**
 * Servicio que modifica datos de Campanas, publicidad y mercadeo: invoca
 * EncuestaCtrl.resultadoRuleta, EncuestaServicio.getNombre_cliente.
 *
 * Ruta: /ProyectoPizzaAmericana/EncuestaServicioWb   Metodos: POST.
 * Tipo: Modifica datos.  Acceso: Filtro JWT del web.xml.
 * Recibe: cuerpo de la peticion.
 * Devuelve: application/json; claves: animation_index, descripcion, description, idopcion,
 * idresultado, idtipo, index, indice, iterations, message, option_type, premio, ....
 * Lee: cliente, encuesta_servicio, municipio, nomenclatura_direccion, opciones_ruleta, parametros,
 * pedido, resultado_ruleta, tienda.
 * Escribe: cliente_servicio (INSERT), encuesta_servicio (INSERT), log_encuesta_servicio (UPDATE),
 * resultado_ruleta (INSERT/UPDATE).
 *
 * Documentacion detallada: "Catalogo de servicios del central" (carpeta INVENTARIO SERVICIOS), ficha EncuestaServicioWb.
 * Estado de esta descripcion: verificada a mano el 2026-10-23 leyendo servlet, controlador y DAO.
 */
@WebServlet("/EncuestaServicioWb")
public class EncuestaServicioWb extends HttpServlet {
    private static final long serialVersionUID = 1L;
    private EncuestaCtrl encuestaCtrl;
    private PedidoCtrl pedidoCtrl;
    private ClienteCtrl clienteCtrl;
    private static final Logger logger = Logger.getLogger(EncuestaServicioWb.class.getName());
    private static final String PARAM_QR_MODO = "QRENCUESTA_MODO";
    private static final String MODO_EXIGE = "EXIGE";

    @Override
    public void init() throws ServletException {
        encuestaCtrl = new EncuestaCtrl();
        pedidoCtrl = new PedidoCtrl();
        clienteCtrl = new ClienteCtrl();
    }

    /**
     * Revisa la firma del QR y devuelve en que quedo, sin rechazar nada.
     *
     * POR QUE NO RECHAZA. Los tiquetes impresos antes del cambio no traen firma y
     * el cliente que guardo el suyo tiene derecho a contestar. Primero se anota
     * que llega; cuando los SIN_FIRMA bajen a casi cero, el parametro
     * QRENCUESTA_MODO pasa a EXIGE y ahi si se rechaza. Mientras tanto esto solo
     * mide, que es como se decide con datos y no de memoria.
     *
     * BUSCA LA FIRMA EN LOS DOS LADOS, cuerpo y direccion, porque la pagina de
     * pizzaamericana.co esta en el medio y no sabemos todavia por cual de los dos
     * la va a reenviar. Si no la manda por ninguno -que es lo que va a pasar
     * hasta que la pagina se ajuste-, queda SIN_FIRMA, y eso mismo es el dato que
     * dice que la pagina aun no la reenvia.
     *
     * NUNCA LANZA: una encuesta no se puede perder por culpa de esta revision.
     */
    private String revisarFirma(final HttpServletRequest request, final JsonObject cuerpo,
            final EncuestaServicio encuesta) {
        try {
            final String exp = primero(valor(cuerpo, "exp"), request.getParameter("exp"));
            final String firma = primero(valor(cuerpo, "f"), request.getParameter("f"));
            final String tipo = primero(valor(cuerpo, "tipo"), request.getParameter("tipo"), "pv");
            final String clave = ParametrosDAO.retornarValorAlfanumerico(FirmaEncuestaQR.PARAMETRO_CLAVE);
            return FirmaEncuestaQR.revisar(encuesta.getIdtienda(), encuesta.getIdpedido(), tipo, exp, firma,
                    clave);
        } catch (final Throwable t) {
            logger.info("No se pudo revisar la firma del QR: " + t);
            return null;
        }
    }

    private static String valor(final JsonObject o, final String clave) {
        try {
            if (o != null && o.has(clave) && !o.get(clave).isJsonNull()) {
                return o.get(clave).getAsString();
            }
        } catch (final Exception ignored) {
            // un campo con otra forma no es motivo para nada
        }
        return null;
    }

    private static boolean esModoExigeFirmaQR() {
        try {
            final String modo = ParametrosDAO.retornarValorAlfanumerico(PARAM_QR_MODO);
            return modo != null && MODO_EXIGE.equalsIgnoreCase(modo.trim());
        } catch (final Throwable t) {
            return false;
        }
    }

    private static String primero(final String... valores) {
        for (final String v : valores) {
            if (v != null && !v.trim().isEmpty()) {
                return v.trim();
            }
        }
        return null;
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        try {
            // Leer cuerpo JSON
            StringBuilder jsonBuilder = new StringBuilder();
            String line;
            try (BufferedReader reader = request.getReader()) {
                while ((line = reader.readLine()) != null) {
                    jsonBuilder.append(line);
                }
            }
            String json = jsonBuilder.toString();

            if (json == null || json.trim().isEmpty()) {
                response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                response.getWriter().write("{\"success\": false, \"message\": \"Respuesta inválida.\"}");
                return;
            }

            Gson gson = new Gson();
            EncuestaServicio encuesta = gson.fromJson(json, EncuestaServicio.class);

            if (encuesta == null || encuesta.getIdtienda() <= 0 || encuesta.getIdpedido() <= 0) {
                response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                response.setContentType("application/json");
                response.setCharacterEncoding("UTF-8");
                response.getWriter().write("{\"success\": false, \"message\": \"Datos de pedido o tienda inválidos.\"}");
                return;
            }

            JsonObject jsonObj = JsonParser.parseString(json).getAsJsonObject();
            String accion = jsonObj.has("type") ? jsonObj.get("type").getAsString() : "survey";

            logger.info("📩 Encuesta recibida: " + gson.toJson(encuesta) + " | Acción: " + accion);

            // De donde llego: IP, navegador y hora, y si el QR venia firmado. No
            // bloquea ni valida nada, solo deja constancia; el DAO se traga
            // cualquier error justamente para que esto no pueda tumbar la encuesta
            // de un cliente. Va ANTES de procesar para que quede registro aunque el
            // guardado falle despues.
            final String firmaEstado = revisarFirma(request, jsonObj, encuesta);
            EncuestaOrigenDAO.registrar(request, encuesta.getIdtienda(), encuesta.getIdpedido(),
                    "roulette".equals(accion) ? EncuestaOrigenDAO.RULETA : EncuestaOrigenDAO.ENCUESTA,
                    firmaEstado);

            String respuesta;
            switch (accion) {
                case "roulette":
                    respuesta = encuestaCtrl.resultadoRuleta(encuesta);
                    // El premio acaba de nacer: se revisa AQUI MISMO si viene de una
                    // tanda de encuestas masivas. Si se dejara solo para el proceso
                    // nocturno, entre que la persona contesta y el proceso corre
                    // queda una ventana en la que alguien puede dispersar el premio,
                    // y marcarlo despues ya no sirve de nada.
                    //
                    // No bloquea nada ni cambia la respuesta que ve el cliente: la
                    // ruleta gira igual y el premio sigue siendo dispersable. Lo que
                    // cambia es que quien dispersa lo va a ver como SOSPECHOSO con el
                    // motivo al lado.
                    PremioSospechosoDAO.marcarSiEsMasiva(encuesta.getIdtienda(), encuesta.getIdpedido());
                    break;
                default:
                {
                	if (FirmaEncuestaQR.INVALIDA.equals(firmaEstado)) {
                		respuesta = "{\"success\": false, \"message\": \"El enlace de la encuesta no es válido o fue alterado.\"}";
                		break;
                	}
                	final boolean yaExiste = EmpleadoEncuestaDAO.existeEncuestaPedido(
                			encuesta.getIdpedido(), encuesta.getIdtienda());
                	if (!yaExiste) {
                		if (esModoExigeFirmaQR()) {
                			if (FirmaEncuestaQR.VENCIDA.equals(firmaEstado)) {
                				respuesta = "{\"success\": false, \"message\": \"Este código QR ya venció y no puede usarse para responder la encuesta.\"}";
                				break;
                			}
                			if (FirmaEncuestaQR.SIN_FIRMA.equals(firmaEstado)) {
                				respuesta = "{\"success\": false, \"message\": \"Esta encuesta requiere un código QR válido del tiquete.\"}";
                				break;
                			}
                		}
                		if (encuesta.getRespuesta() == null || encuesta.getRespuesta().isEmpty()) {
                			respuesta = "{\"success\": false, \"message\": \"Debes responder las preguntas de la encuesta antes de enviarla.\"}";
                			break;
                		}
                	}
                	//Revisamos si el pedido fue tomado dentro de los pedidos en línea con el objetivo de recuperar los datos del cliente
                	if(Objects.isNull(encuesta.getNombre_cliente()))
                	{
                		int idCliente = pedidoCtrl.obtenerIdClientePedido(encuesta.getIdpedido(), encuesta.getIdtienda());
                		if(idCliente > 0 )
                		{
                			Cliente cliente = clienteCtrl.obtenerClienteporIDObj(idCliente);
                			encuesta.setNombre_cliente(cliente.getNombres());
                			encuesta.setTelefono(cliente.getTelefono());
                			encuesta.setCorreo(cliente.getEmail());
                		}else
                		{
                			encuesta.setNombre_cliente("CLI-TIENDA");
                			encuesta.setTelefono("CLI-TIENDA");
                		}
                	}
                	respuesta = encuestaCtrl.insertarEncuestaServicioWb(encuesta);
                }
                    
            }

            response.setContentType("application/json");
            response.setCharacterEncoding("UTF-8");
            try (PrintWriter out = response.getWriter()) {
                out.write(respuesta);
            }

        } catch (Exception e) {
            logger.severe("❌ Error procesando la solicitud: " + e.getMessage());
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            response.setContentType("application/json");
            response.getWriter().write("{\"success\": false, \"message\": \"Error interno del servidor.\"}");
        }
    }
}


    
