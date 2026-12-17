package capaServicioCC;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.PrintWriter;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.HashMap;
import java.util.Map;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

import capaModeloCC.Usuario;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import org.json.simple.JSONObject;

import capaControladorCC.ClienteMarcaCtrl;
import capaControladorCC.PedidoCtrl;
import capaDAOCC.AcumulacionPromoDAO;
import capaDAOCC.ClienteDAO;
import capaDAOCC.ParametrosDAO;
import capaDAOCC.TiendaBloqueadaDAO;
import capaControladorCC.motor.CatalogoPos;
import capaControladorCC.motor.ConectorTiendaPos;
import capaControladorCC.motor.EnrutadorDespachoTienda;
import capaControladorCC.motor.MotorPedidoV1;
import capaControladorCC.motor.ProyectorPedidoLegacy;
import capaModeloCC.Cliente;
import capaModeloCC.TiendaBloqueada;
import capaModeloCC.motor.MotorResultado;
import capaModeloCC.motor.MotorSolicitud;
import conexionCC.ConexionBaseDatos;

/**
 * Endpoint API REST para creacion, cotizacion, proyeccion y despacho de pedidos
 * con el Motor Nuevo (Etapa 3 - Piloto Manrique).
 *
 * Utilizado por la Nueva Pantalla de Contact Center y la Nueva Tienda Virtual.
 *
 * Rutas: /api/motor/finalizar-pedido y /MotorFinalizarPedido
 * Metodos: POST, OPTIONS
 */
@WebServlet({ "/api/motor/finalizar-pedido", "/MotorFinalizarPedido" })
public class MotorFinalizarPedido extends HttpServlet {

	private static final long serialVersionUID = 1L;
	private static final Gson GSON = new Gson();

	@Override
	protected void doOptions(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {
		configurarCors(response);
		response.setStatus(HttpServletResponse.SC_OK);
	}

	@Override
	protected void doPost(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {
		configurarCors(response);
		response.setContentType("application/json;charset=UTF-8");
		request.setCharacterEncoding("UTF-8");

		PrintWriter out = response.getWriter();
		StringBuilder sb = new StringBuilder();
		try (BufferedReader reader = request.getReader()) {
			String linea;
			while ((linea = reader.readLine()) != null) {
				sb.append(linea);
			}
		}

		String jsonEntrada = sb.toString().trim();
		if (jsonEntrada.isEmpty()) {
			response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
			out.write("{\"exito\":false,\"mensaje\":\"Cuerpo de peticion vacio.\"}");
			return;
		}

		// La conexion se declara aqui afuera, no en un try-with-resources, para que el catch
		// y el finally de abajo la alcancen: sin eso no hay donde hacer rollback.
		Connection con = null;
		try {
			con = new ConexionBaseDatos().obtenerConexionBDPrincipal();
			JsonObject root = JsonParser.parseString(jsonEntrada).getAsJsonObject();

			int idTienda = root.has("idTienda") ? root.get("idTienda").getAsInt() : 1;
			int idCliente = root.has("idCliente") ? root.get("idCliente").getAsInt() : 0;
			String origenRaw = root.has("origen") ? root.get("origen").getAsString() : "C";
			String fuentePedido = root.has("fuentepedido") ? root.get("fuentepedido").getAsString() : "CC-NUEVO";

			// QUIEN TOMA EL PEDIDO SALE DE LA SESION. DE NINGUN OTRO LADO.
			//
			// Antes habia dos caminos y se tomaba el primero que diera algo: la sesion, y si no,
			// el campo "usuario" del cuerpo. El control estricto de mas abajo solo se disparaba
			// cuando el usuario quedaba vacio, y como el segundo camino ya lo habia llenado con
			// lo que viniera en el mensaje, NUNCA se disparaba. En la practica bastaba mandar
			//
			//     POST /api/motor/finalizar-pedido   (sin cookie, sin login)
			//     { "usuario": "Pedro", ... }
			//
			// para despachar un pedido a la tienda a nombre de "Pedro". El campo del cuerpo ya no
			// se lee: es un dato que manda quien llama y no prueba nada.
			//
			// Se exige sesion en TODOS los canales, no solo en los de pantalla. El unico que
			// llama a este servicio hoy es la pantalla del motor (js/tomapedidospos.js), que
			// tiene sesion abierta, asi que no cambia nada para ella. Cuando el agente de voz
			// tenga que crear pedidos (fase 3) entra con su propio usuario, que es justo lo que
			// pide el plan; mientras tanto nadie mas deberia estar despachando por aqui.
			HttpSession sesionPedido = request.getSession(false);
			Usuario usuarioSesion = (sesionPedido != null) ? (Usuario) sesionPedido.getAttribute("usuario") : null;
			String usuario = null;
			if (usuarioSesion != null && usuarioSesion.getNombreUsuario() != null
					&& !usuarioSesion.getNombreUsuario().trim().isEmpty()) {
				usuario = usuarioSesion.getNombreUsuario().trim();
			}

			if (usuario == null || "CONTACT".equalsIgnoreCase(usuario)) {
				utilidadesCC.RegistroUsoServicio.anotar("MotorFinalizarPedido-RECHAZADO", request,
						"origen=" + origenRaw + " fuente=" + fuentePedido + " traia_usuario="
								+ (root.has("usuario") ? "si" : "no"));
				response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
				out.write("{\"exito\":false,\"mensaje\":\"Sesión no válida o expirada. Debe iniciar sesión en el sistema para despachar pedidos.\"}");
				return;
			}

			int idFormaPagoTienda = root.has("idFormaPagoTienda") ? root.get("idFormaPagoTienda").getAsInt() : 1;
			double valorFormaPago = root.has("valorFormaPago") ? root.get("valorFormaPago").getAsDouble() : 0.0;
			double tiempoPedido = root.has("tiempoPedido") ? root.get("tiempoPedido").getAsDouble() : 30.0;

			// Normalización para pizzaamericana.pedido: la columna 'origen' es varchar(3).
			// Los canales tradicionales son 'C' (Contact Center), 'RAP', 'DID', 'APP', 'TK'.
			// 'CC-NUEVO' o cadenas mayores a 3 caracteres no caben en 'origen' y van a 'fuentepedido' (varchar(20)).
			String origen = "C";
			if (origenRaw != null && !origenRaw.trim().isEmpty()) {
				String oTrim = origenRaw.trim();
				if (oTrim.length() <= 3) {
					origen = oTrim;
				} else if ("CC-NUEVO".equalsIgnoreCase(oTrim)) {
					origen = "C";
				} else {
					origen = oTrim.substring(0, 3);
				}
			}

			if (fuentePedido == null || fuentePedido.trim().isEmpty()) {
				fuentePedido = "CC-NUEVO";
			} else if (fuentePedido.length() > 20) {
				fuentePedido = fuentePedido.substring(0, 20);
			}

			if (!root.has("solicitud")) {
				response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
				out.write("{\"exito\":false,\"mensaje\":\"Se requiere el objeto 'solicitud' con la estructura MotorSolicitud.\"}");
				return;
			}

			MotorSolicitud solicitud = GSON.fromJson(root.get("solicitud"), MotorSolicitud.class);
			if (solicitud.contexto == null) {
				solicitud.contexto = new MotorSolicitud.Contexto();
			}
			boolean esCanalContactCenter = "C".equalsIgnoreCase(origen)
					|| "CC-NUEVO".equalsIgnoreCase(fuentePedido)
					|| "POS".equalsIgnoreCase(origenRaw);
			if (esCanalContactCenter
					|| solicitud.contexto.fechaHora == null
					|| solicitud.contexto.fechaHora.trim().isEmpty()) {
				// En Contact Center se valida siempre contra la hora oficial del servidor (America/Bogota),
				// evitando desfases UTC del navegador o cambios de reloj local.
				solicitud.contexto.fechaHora = CatalogoPos.fechaHoraAhoraColombia();
			}

			String nivelUsuario = "";
			try {
				nivelUsuario = capaDAOCC.UsuarioDAO.validarAutenticacion(new Usuario(usuario));
			} catch (Exception exRol) {
				nivelUsuario = "";
			}

			// Validación #1 (Contact Center): bloquear despacho a tiendas inhabilitadas operativamente (salvo administrador/líder)
			if (esCanalContactCenter && !"S".equalsIgnoreCase(nivelUsuario)) {
				TiendaBloqueada bloqueo = obtenerTiendaBloqueadaActiva(idTienda);
				if (bloqueo != null) {
					String com = bloqueo.getComentario() != null ? bloqueo.getComentario().trim() : "";
					enviarErrorValidacion(response, out, "TIENDA_BLOQUEADA",
							"La tienda elegida está deshabilitada en este momento"
									+ (com.isEmpty() ? "." : (": " + com)));
					return;
				}
			}

			// Validación #4: si hay marcación de plataforma activa, exigir observación / número externo
			if (esCanalContactCenter && root.has("marcacion") && root.get("marcacion").isJsonObject()) {
				JsonObject marcChk = root.getAsJsonObject("marcacion");
				int idMarcChk = marcChk.has("idmarcacion") ? marcChk.get("idmarcacion").getAsInt() : 0;
				String obsMarcChk = (marcChk.has("observacion") && !marcChk.get("observacion").isJsonNull())
						? marcChk.get("observacion").getAsString().trim()
						: "";
				if (idMarcChk > 0 && obsMarcChk.isEmpty()) {
					enviarErrorValidacion(response, out, "MARCACION_SIN_OBSERVACION",
							"La marcación de plataforma seleccionada exige ingresar la observación o número de pedido externo.");
					return;
				}
			}

			// 1. Cotizar con el motor
			CatalogoPos cat = CatalogoPos.obtenerVigente(con);
			MotorPedidoV1 motor = new MotorPedidoV1(cat);

			// 1.001 EL DESCUENTO DEL CUPON LO CALCULA EL SERVIDOR. LO QUE MANDE LA PANTALLA NO CUENTA.
			//
			// Antes se tomaba `descuentos.descuentoCupon` tal como venia en el cuerpo y el motor lo
			// sumaba sin mirarlo (MotorPedidoV1: totalDescuento += s.descuentos.descuentoCupon). La
			// validacion de verdad -buscar el codigo, ver si aplica, calcular cuanto- solo vivia en
			// MotorCotizar, que cotiza pero NO crea el pedido. En la practica bastaba
			//
			//     POST /api/motor/finalizar-pedido
			//     { "solicitud": { "descuentos": { "descuentoCupon": 50000 } } }
			//
			// para despachar un pedido con 50.000 de descuento, sin cupon y sin rastro.
			//
			// Ahora el valor que llega se descarta SIEMPRE y se vuelve a calcular aqui, con el mismo
			// criterio de MotorCotizar. Un valor sin codigo se rechaza: la pantalla nunca lo manda
			// (calcularDescuentoCupon devuelve 0 si no hay codigo), asi que solo puede venir de afuera.
			if (solicitud.descuentos != null) {
				final double cuponQueLlego = solicitud.descuentos.descuentoCupon;
				final String codigoCupon = (solicitud.descuentos.codigoPromocional != null)
						? solicitud.descuentos.codigoPromocional.trim() : "";
				solicitud.descuentos.descuentoCupon = 0.0;
				if (codigoCupon.isEmpty()) {
					if (cuponQueLlego > 0) {
						utilidadesCC.RegistroUsoServicio.anotar("MotorFinalizarPedido-CUPON-SIN-CODIGO", request,
								"usuario=" + usuario + " valor=" + (int) cuponQueLlego);
						response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
						out.write("{\"exito\":false,\"mensaje\":\"Se recibió un descuento de cupón sin código promocional. El pedido no fue despachado.\"}");
						return;
					}
				} else {
					capaDAOCC.CodigoPromoDAO.Codigo cupon = capaDAOCC.CodigoPromoDAO.buscar(con, codigoCupon);
					if (cupon == null) {
						response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
						out.write("{\"exito\":false,\"mensaje\":\"El código promocional no existe. El pedido no fue despachado.\"}");
						return;
					}
					// Subtotal de productos elegibles: el domicilio no cuenta para el cupon.
					final MotorResultado preCot = motor.cotizar(solicitud);
					double subtotalElegible = 0.0;
					for (MotorResultado.Linea lc : preCot.lineas) {
						if (!"DOMICILIO".equalsIgnoreCase(lc.origen)) {
							subtotalElegible += lc.valorTotal;
						}
					}
					final boolean esDom = solicitud.contexto.esDomicilio;
					final String canalCupon = (solicitud.contexto.canal != null) ? solicitud.contexto.canal : "C";
					final String rechazoCupon = capaDAOCC.CodigoPromoDAO.motivoDeRechazo(con, cupon, idTienda,
							subtotalElegible, esDom, canalCupon);
					if (rechazoCupon != null) {
						response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
						Map<String, Object> respCup = new HashMap<String, Object>();
						respCup.put("exito", false);
						respCup.put("codigo", "CUPON_RECHAZADO");
						respCup.put("mensaje", rechazoCupon);
						out.write(GSON.toJson(respCup));
						return;
					}
					solicitud.descuentos.descuentoCupon =
							capaDAOCC.CodigoPromoDAO.calcularDescuento(cupon, subtotalElegible);
				}
			}
			// 1.002 EL DESCUENTO MANUAL LO AUTORIZA EL SERVIDOR, NO EL NAVEGADOR.
			//
			// El descuento manual no existe en el tomador actual (Pedidos.html): es nuevo. La
			// pantalla esconde el boton a quien no sea lider o administrador, pero ese control
			// vive SOLO en el navegador: `if (!esAdministrador)` en tomapedidospos.js. Quien
			// pueda mandar el POST lo manda igual, y el motor sumaba el valor sin preguntar
			// nada (MotorPedidoV1: totalDescuento += s.descuentos.descuentoManual).
			//
			// Se valida con el mismo criterio que usa la pantalla para decidir si lo muestra:
			// UsuarioDAO.validarAutenticacion devuelve "S" para administrador, que es el "OKA"
			// de ValidarUsuarioAplicacion. Asi no hay dos reglas distintas que se puedan separar.
			boolean descuentoManualAutorizado = false;
			if (solicitud.descuentos != null && solicitud.descuentos.descuentoManual > 0) {
				if (!"S".equalsIgnoreCase(nivelUsuario)) {
					utilidadesCC.RegistroUsoServicio.anotar("MotorFinalizarPedido-DESCUENTO-SIN-ROL", request,
							"usuario=" + usuario + " valor=" + (int) solicitud.descuentos.descuentoManual);
					response.setStatus(HttpServletResponse.SC_FORBIDDEN);
					out.write("{\"exito\":false,\"mensaje\":\"Los descuentos manuales solo los puede aplicar un líder o administrador. El pedido no fue despachado.\"}");
					return;
				}
				// El motivo es obligatorio: sin el, el descuento queda sin explicacion en la auditoria.
				String motivoManual = (solicitud.descuentos.motivoDescuento != null)
						? solicitud.descuentos.motivoDescuento.trim() : "";
				if (motivoManual.isEmpty()) {
					response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
					out.write("{\"exito\":false,\"mensaje\":\"El descuento manual exige un motivo. El pedido no fue despachado.\"}");
					return;
				}
				descuentoManualAutorizado = true;
			}

			MotorResultado res = motor.cotizar(solicitud);

			if (!MotorResultado.OK.equals(res.estado)) {
				response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
				Map<String, Object> respError = new HashMap<String, Object>();
				respError.put("exito", false);
				respError.put("mensaje", "El motor rechazo la cotizacion del pedido.");
				respError.put("resultado", res);
				out.write(GSON.toJson(respError));
				return;
			}

			// Validación #8: evitar que un descuento manual supere el subtotal del pedido
			if (esCanalContactCenter && solicitud.descuentos != null && solicitud.descuentos.descuentoManual > 0) {
				double totalSinDescuento = res.subtotal > 0 ? res.subtotal : (res.total + res.descuento);
				if (solicitud.descuentos.descuentoManual > totalSinDescuento + 0.01) {
					enviarErrorValidacion(response, out, "DESCUENTO_MAYOR_TOTAL",
							"El descuento manual ($" + Math.round(solicitud.descuentos.descuentoManual)
									+ ") no puede superar el valor del pedido ($" + Math.round(totalSinDescuento) + ").");
					return;
				}
			}

			if (esCanalContactCenter && res.advertencias != null && !res.advertencias.isEmpty()) {
				StringBuilder sbFueraHorario = new StringBuilder();
				for (MotorResultado.Advertencia adv : res.advertencias) {
					if ("FUERA_DE_HORARIO".equals(adv.codigo)) {
						if (sbFueraHorario.length() > 0) {
							sbFueraHorario.append(" ");
						}
						sbFueraHorario.append(adv.mensaje);
					}
				}
				if (sbFueraHorario.length() > 0) {
					response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
					Map<String, Object> respHorario = new HashMap<String, Object>();
					respHorario.put("exito", false);
					respHorario.put("codigo", "FUERA_DE_HORARIO");
					respHorario.put("mensaje", "Hay productos fuera de horario: " + sbFueraHorario.toString());
					respHorario.put("resultado", res);
					out.write(GSON.toJson(respHorario));
					return;
				}
			}

			// 1.02 Un codigo promocional no se combina con promociones, salvo que la oferta lo permita.
			// La pantalla ya lo revisa al aplicar el codigo, pero la promocion se puede agregar despues:
			// la palabra final la tiene el servidor, con las lineas que de verdad se van a despachar.
			if (solicitud.descuentos != null && solicitud.descuentos.codigoPromocional != null
					&& !solicitud.descuentos.codigoPromocional.trim().isEmpty() && solicitud.lineas != null) {
				AcumulacionPromoDAO.Pedido lineasConCodigo = new AcumulacionPromoDAO.Pedido();
				for (MotorSolicitud.Linea linea : solicitud.lineas) {
					if (linea != null && linea.idproducto > 0) {
						lineasConCodigo.productos.add(linea.idproducto);
					}
				}
				String motivoNoCombina = null;
				try {
					motivoNoCombina = AcumulacionPromoDAO
							.rechazoDeCodigo(solicitud.descuentos.codigoPromocional.trim(), lineasConCodigo);
				} catch (IllegalArgumentException sinCodigo) {
					// El codigo no existe: no hay oferta con que comparar.
				} catch (Exception exAcumula) {
					System.err.println("ERROR revisando si el codigo se combina con promociones: " + exAcumula);
					response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
					out.write("{\"exito\":false,\"mensaje\":\"No fue posible validar el código promocional. Intente de nuevo o quite el código.\"}");
					return;
				}
				if (motivoNoCombina != null) {
					response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
					Map<String, Object> respCodigo = new HashMap<String, Object>();
					respCodigo.put("exito", false);
					respCodigo.put("codigo", "CODIGO_NO_ACUMULA");
					respCodigo.put("mensaje", motivoNoCombina);
					out.write(GSON.toJson(respCodigo));
					return;
				}
			}

			// 1.05 Validacion de Precio Empleado si la orden contiene productos de empleado
			int idEmpleadoPrecioEmpleado = root.has("idEmpleadoPrecioEmpleado") ? root.get("idEmpleadoPrecioEmpleado").getAsInt() : 0;
			String codigoPrecioEmpleado = root.has("codigoPrecioEmpleado") ? root.get("codigoPrecioEmpleado").getAsString().trim() : "";
			boolean contienePrecioEmpleado = false;
			if (solicitud != null && solicitud.lineas != null) {
				for (MotorSolicitud.Linea l : solicitud.lineas) {
					CatalogoPos.Producto pCat = cat.productos.get(l.idproducto);
					if (pCat != null && "S".equalsIgnoreCase(pCat.empleado)) {
						contienePrecioEmpleado = true;
						break;
					}
				}
			}

			if (contienePrecioEmpleado) {
				if (idEmpleadoPrecioEmpleado <= 0 || codigoPrecioEmpleado.isEmpty()) {
					response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
					out.write("{\"exito\":false,\"mensaje\":\"El pedido incluye productos a Precio Empleado. Es obligatorio seleccionar al empleado de nómina y validar su código de verificación OTP.\"}");
					return;
				}

				boolean codigoValido = false;
				ConexionBaseDatos cnxGen = new ConexionBaseDatos();
				try (Connection conGen = cnxGen.obtenerConexionBDGeneral()) {
					String sqlCheckCod = "SELECT autorizado FROM general.pedido_precio_empleado "
							+ "WHERE idempleado = ? AND UPPER(TRIM(codigo)) = ? "
							+ "ORDER BY fecha_insercion DESC LIMIT 1";
					try (PreparedStatement psCC = conGen.prepareStatement(sqlCheckCod)) {
						psCC.setInt(1, idEmpleadoPrecioEmpleado);
						psCC.setString(2, codigoPrecioEmpleado.toUpperCase());
						try (ResultSet rsCC = psCC.executeQuery()) {
							if (rsCC.next()) {
								String aut = rsCC.getString("autorizado");
								if ("S".equalsIgnoreCase(aut)) {
									response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
									out.write("{\"exito\":false,\"mensaje\":\"El código de precio empleado ya fue utilizado previamente.\"}");
									return;
								}
								codigoValido = true;
							}
						}
					}
				} catch (Exception exGen) {
					System.err.println("Error validando codigo precio empleado en DB General: " + exGen.getMessage());
				}

				if (!codigoValido) {
					response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
					out.write("{\"exito\":false,\"mensaje\":\"El código de precio empleado (" + codigoPrecioEmpleado + ") no es válido para el empleado seleccionado o no fue encontrado.\"}");
					return;
				}
			}

			// 1.06 Validacion de Puntos Pizza si el pedido contiene productos de puntos
			double puntosRequeridosTotal = 0;
			if (solicitud != null && solicitud.lineas != null) {
				for (MotorSolicitud.Linea l : solicitud.lineas) {
					CatalogoPos.Producto pCat = cat.productos.get(l.idproducto);
					if (pCat != null && pCat.precioPuntos > 0) {
						puntosRequeridosTotal += (pCat.precioPuntos * l.cantidad);
					}
				}
			}

			java.util.List<Integer> idsRedencion = new java.util.ArrayList<Integer>();
			if (root.has("idsRedencion") && root.get("idsRedencion").isJsonArray()) {
				for (com.google.gson.JsonElement el : root.getAsJsonArray("idsRedencion")) {
					try {
						idsRedencion.add(el.getAsInt());
					} catch (Exception ignored) {}
				}
			}

			if (puntosRequeridosTotal > 0) {
				if (idsRedencion.isEmpty()) {
					response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
					out.write("{\"exito\":false,\"mensaje\":\"El pedido incluye productos que requieren " + (int) puntosRequeridosTotal + " Puntos Pizza. Es obligatorio realizar la redención con código de verificación antes de despachar.\"}");
					return;
				}

				double puntosRedimidosConfirmados = 0;
				for (int idRed : idsRedencion) {
					// Una redencion sirve para UN pedido. Antes solo se miraba el estado, asi que la
					// misma redencion CONFIRMADA validaba tantas veces como se mandara: un doble clic
					// o un reintento creaba un segundo pedido con los mismos puntos, y el estado nunca
					// cambia a "usada" (en la tabla solo existen CONFIRMADA y REVERSADA). El amarre
					// real es `idpedidotienda`, que mas abajo (2.06) se escribe con este pedido.
					String sqlChkRed = "SELECT puntos_redimidos, estado, idpedidotienda "
							+ "FROM pizzaamericana.fidelizacion_redencion WHERE idredencion = ?";
					try (PreparedStatement psR = con.prepareStatement(sqlChkRed)) {
						psR.setInt(1, idRed);
						try (ResultSet rsR = psR.executeQuery()) {
							if (rsR.next()) {
								String est = rsR.getString("estado");
								int pedidoDeLaRedencion = rsR.getInt("idpedidotienda");
								if (pedidoDeLaRedencion > 0) {
									utilidadesCC.RegistroUsoServicio.anotar("MotorFinalizarPedido-REDENCION-REUSADA", request,
											"usuario=" + usuario + " idredencion=" + idRed + " ya en pedido " + pedidoDeLaRedencion);
									response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
									out.write("{\"exito\":false,\"mensaje\":\"La redención de puntos #" + idRed
											+ " ya fue usada en el pedido " + pedidoDeLaRedencion
											+ ". El pedido no fue despachado.\"}");
									return;
								}
								if ("CONFIRMADA".equalsIgnoreCase(est)) {
									puntosRedimidosConfirmados += rsR.getDouble("puntos_redimidos");
								}
							}
						}
					}
				}

				if (puntosRedimidosConfirmados + 0.0001 < puntosRequeridosTotal
						&& (double) Math.round(puntosRedimidosConfirmados) + 0.0001 < puntosRequeridosTotal) {
					response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
					out.write("{\"exito\":false,\"mensaje\":\"El pedido requiere " + (int) puntosRequeridosTotal + " Puntos Pizza pero solo se han confirmado " + (int) Math.round(puntosRedimidosConfirmados) + " puntos.\"}");
					return;
				}
			}

			// 1.1 Extraer datos de cliente si vienen en el cuerpo de la peticion
			Cliente cli = idCliente > 0 ? ClienteDAO.obtenerClienteporID(idCliente) : null;
			if (root.has("cliente")) {
				try {
					JsonObject clJson = root.getAsJsonObject("cliente");
					if (clJson != null) {
						if (cli == null) {
							cli = new Cliente();
							cli.setIdcliente(idCliente);
						}
						cli.setIdtienda(idTienda);
						if (clJson.has("nombres")) cli.setNombres(clJson.get("nombres").getAsString());
						if (clJson.has("apellidos")) cli.setApellidos(clJson.get("apellidos").getAsString());
						if (clJson.has("telefono")) {
							String telEnv = clJson.get("telefono").getAsString();
							telEnv = telEnv != null ? telEnv.trim() : "";
							cli.setTelefonoCelular(telEnv);
							if (cli.getTelefono() == null || cli.getTelefono().trim().isEmpty()) {
								cli.setTelefono(telEnv);
							}
						}
						if (clJson.has("direccion")) cli.setDireccion(clJson.get("direccion").getAsString());
						if (clJson.has("municipio")) cli.setMunicipio(clJson.get("municipio").getAsString());
						if (clJson.has("zona")) cli.setZonaDireccion(clJson.get("zona").getAsString());
						if (clJson.has("observacion")) cli.setObservacion(clJson.get("observacion").getAsString());
						if (clJson.has("latitud")) {
							cli.setLatitud((float) clJson.get("latitud").getAsDouble());
						}
						if (clJson.has("longitud")) {
							cli.setLontitud((float) clJson.get("longitud").getAsDouble());
						}
						if (clJson.has("distanciatienda")) {
							cli.setDistanciaTienda(clJson.get("distanciatienda").getAsDouble());
						}
						if (clJson.has("email")) {
							cli.setEmail(clJson.get("email").getAsString());
						}
						if (clJson.has("emailfact")) {
							cli.setEmailFacturacion(clJson.get("emailfact").getAsString());
						}
						if (clJson.has("fechanacimiento") && !clJson.get("fechanacimiento").isJsonNull()) {
							String fnacNorm = normalizarFechaNacimientoParaDAO(clJson.get("fechanacimiento").getAsString());
							if (!fnacNorm.isEmpty()) {
								cli.setFechaNacimiento(fnacNorm);
							}
						}
						if (clJson.has("clientesiniden")) {
							cli.setClienteSinIden(clJson.get("clientesiniden").getAsString());
						}
						if (clJson.has("idtipopersona")) {
							cli.setIdTipoPersona(clJson.get("idtipopersona").getAsInt());
						}
						if (clJson.has("identificacion")) {
							cli.setIdentificacion(clJson.get("identificacion").getAsString());
						}
						if (clJson.has("nombrecompania") && !clJson.get("nombrecompania").isJsonNull()
								&& !clJson.get("nombrecompania").getAsString().trim().isEmpty()) {
							cli.setNombreCompania(clJson.get("nombrecompania").getAsString().trim());
						}
						// La tienda factura con la razon social: sin ella la factura no sale.
						if ("N".equalsIgnoreCase(cli.getClienteSinIden())
								&& (cli.getNombreCompania() == null || cli.getNombreCompania().trim().isEmpty())) {
							String nombreFactura = ((cli.getNombres() == null ? "" : cli.getNombres().trim()) + " "
									+ (cli.getApellidos() == null ? "" : cli.getApellidos().trim())).trim();
							cli.setNombreCompania(nombreFactura.substring(0, Math.min(100, nombreFactura.length())));
						}
						if (clJson.has("politicadatos")) {
							cli.setPoliticaDatos(clJson.get("politicadatos").getAsString());
						}
						if (clJson.has("idnomenclatura")) {
							cli.setIdnomenclatura(clJson.get("idnomenclatura").getAsInt());
						}
						if (clJson.has("nomenclatura")) {
							cli.setNomenclatura(clJson.get("nomenclatura").getAsString());
						}
						if (clJson.has("numnomenclatura1")) {
							cli.setNumNomenclatura(clJson.get("numnomenclatura1").getAsString());
						}
						if (clJson.has("numnomenclatura2")) {
							cli.setNumNomenclatura2(clJson.get("numnomenclatura2").getAsString());
						}
						if (clJson.has("num3")) {
							cli.setNum3(clJson.get("num3").getAsString());
						}
						int idMuniRes = (clJson.has("idmunicipio") && clJson.get("idmunicipio").getAsInt() > 0)
								? clJson.get("idmunicipio").getAsInt()
								: cli.getIdMunicipio();
						if (idMuniRes <= 0 && cli.getMunicipio() != null && !cli.getMunicipio().trim().isEmpty()) {
							try (PreparedStatement psMun = con.prepareStatement(
									"SELECT idmunicipio FROM pizzaamericana.municipio WHERE LOWER(TRIM(nombre)) = LOWER(TRIM(?)) LIMIT 1")) {
								psMun.setString(1, cli.getMunicipio().trim());
								try (ResultSet rsMun = psMun.executeQuery()) {
									if (rsMun.next()) {
										idMuniRes = rsMun.getInt(1);
									}
								}
							} catch (Exception ignored) {
							}
						}
						if (idMuniRes <= 0) {
							idMuniRes = 1;
						}
						cli.setIdMunicipio(idMuniRes);

						// Validaciones obligatorias de cliente en Contact Center (#teléfono 10d, #2 nombre, #3 dirección domicilio, #5 DIAN)
						if (esCanalContactCenter) {
							String telRawVal = (cli.getTelefonoCelular() != null && !cli.getTelefonoCelular().trim().isEmpty())
									? cli.getTelefonoCelular().trim()
									: (cli.getTelefono() != null ? cli.getTelefono().trim() : "");
							String telSoloDig = telRawVal.replaceAll("\\D", "");
							if (!telRawVal.equals(telSoloDig) || telSoloDig.length() != 10 || "3000000000".equals(telSoloDig)) {
								enviarErrorValidacion(response, out, "TELEFONO_INVALIDO",
										"El teléfono del cliente debe tener exactamente 10 dígitos numéricos (ej: 3001234567 o 604xxxxxxx). Recibido: " + telRawVal);
								return;
							}

							String nomValidar = cli.getNombres() != null ? cli.getNombres().trim() : "";
							if (nomValidar.isEmpty() || "Cliente Mostrador".equalsIgnoreCase(nomValidar)) {
								enviarErrorValidacion(response, out, "NOMBRE_REQUERIDO",
										"Debe ingresar el nombre del cliente antes de despachar.");
								return;
							}

							int idTipoPedVal = solicitud.contexto.idtipopedido > 0 ? solicitud.contexto.idtipopedido : 1;
							if (idTipoPedVal == 1) {
								String dirValidar = cli.getDireccion() != null ? cli.getDireccion().trim() : "";
								String munValidar = cli.getMunicipio() != null ? cli.getMunicipio().trim() : "";
								if (dirValidar.isEmpty()
										|| "Mostrador Directo".equalsIgnoreCase(dirValidar)
										|| "Recoger en Tienda".equalsIgnoreCase(dirValidar)) {
									enviarErrorValidacion(response, out, "DIRECCION_REQUERIDA",
											"Debe ingresar y ubicar la dirección de entrega para pedidos a domicilio.");
									return;
								}
								if (munValidar.isEmpty() && idMuniRes <= 0) {
									enviarErrorValidacion(response, out, "MUNICIPIO_REQUERIDO",
											"Debe seleccionar el municipio del cliente para pedidos a domicilio.");
									return;
								}
							}

							if ("N".equalsIgnoreCase(cli.getClienteSinIden())) {
								String idenVal = cli.getIdentificacion() != null ? cli.getIdentificacion().trim() : "";
								String razVal = cli.getNombreCompania() != null ? cli.getNombreCompania().trim() : "";
								String emFactVal = cli.getEmailFacturacion() != null ? cli.getEmailFacturacion().trim() : "";
								if (idenVal.isEmpty() || "222222222222".equals(idenVal) || !idenVal.matches("^[A-Za-z0-9]+$")) {
									enviarErrorValidacion(response, out, "FACTURACION_INCOMPLETA",
											"Para factura electrónica DIAN debe ingresar una identificación alfanumérica sin puntos ni guiones.");
									return;
								}
								if (razVal.isEmpty() || !esCorreoBasicoValido(emFactVal)) {
									enviarErrorValidacion(response, out, "FACTURACION_INCOMPLETA",
											"Para factura electrónica DIAN debe ingresar razón social y un correo electrónico válido.");
									return;
								}
							}
						}

						// Si es cliente nuevo en Central (idCliente == 0) con datos reales, registrarlo en pizzaamericana.cliente
						// para que el pedido no quede huerfano (idcliente = 0) al consultar o reenviar.
						String telAct = cli.getTelefonoCelular() != null ? cli.getTelefonoCelular().trim() : "";
						String nomAct = cli.getNombres() != null ? cli.getNombres().trim() : "";
						boolean esClienteReal = (!telAct.isEmpty() && !"3000000000".equals(telAct))
								|| (!nomAct.isEmpty() && !"Cliente Mostrador".equalsIgnoreCase(nomAct));
						if (cli.getIdcliente() <= 0 && esClienteReal) {
							if (cli.getNombres() == null) cli.setNombres("");
							if (cli.getApellidos() == null) cli.setApellidos("");
							if (cli.getNombreCompania() == null) cli.setNombreCompania("");
							if (cli.getDireccion() == null) cli.setDireccion("");
							if (cli.getZonaDireccion() == null) cli.setZonaDireccion("");
							if (cli.getObservacion() == null) cli.setObservacion("");
							if (cli.getTelefono() == null || cli.getTelefono().trim().isEmpty()) cli.setTelefono(telAct);
							if (cli.getNumNomenclatura() == null) cli.setNumNomenclatura("");
							if (cli.getNumNomenclatura2() == null) cli.setNumNomenclatura2("");
							if (cli.getNum3() == null) cli.setNum3("");
							if (cli.getEmail() == null) cli.setEmail("");
							if (cli.getPoliticaDatos() == null || cli.getPoliticaDatos().trim().isEmpty()) cli.setPoliticaDatos("S");
							int idCliNuevo = ClienteDAO.insertarCliente(cli);
							if (idCliNuevo > 0) {
								idCliente = idCliNuevo;
								cli.setIdcliente(idCliNuevo);
							}
						} else if (cli.getIdcliente() > 0) {
							String dirReal = cli.getDireccion() != null ? cli.getDireccion().trim() : "";
							boolean tieneDirEntrega = !dirReal.isEmpty()
									&& !"Recoger en Tienda".equalsIgnoreCase(dirReal)
									&& !"Mostrador Directo".equalsIgnoreCase(dirReal);
							boolean tieneNomExpl = clJson.has("idnomenclatura");
							int idNomUpd = tieneNomExpl ? cli.getIdnomenclatura() : 0;
							String nom1Upd = (tieneNomExpl && idNomUpd > 0 && cli.getNumNomenclatura() != null)
									? cli.getNumNomenclatura().trim() : "";
							String nom2Upd = (tieneNomExpl && idNomUpd > 0 && cli.getNumNomenclatura2() != null)
									? cli.getNumNomenclatura2().trim() : "";
							String num3Upd = (tieneNomExpl && idNomUpd > 0 && cli.getNum3() != null)
									? cli.getNum3().trim() : "";

							try (PreparedStatement psUpdCli = con.prepareStatement(
									"update pizzaamericana.cliente set politica_datos = ?, telefono_celular = ?, "
									+ "telefono = CASE WHEN CHAR_LENGTH(IFNULL(telefono, '')) <> 10 THEN ? ELSE telefono END, email = ?, "
									+ "direccion = CASE WHEN ? = 1 THEN ? ELSE direccion END, "
									+ "idtienda = CASE WHEN ? = 1 AND ? > 0 THEN ? ELSE idtienda END, "
									+ "idmunicipio = CASE WHEN ? = 1 AND ? > 0 THEN ? ELSE idmunicipio END, "
									+ "latitud = CASE WHEN ? = 1 AND ? != 0 THEN ? ELSE latitud END, "
									+ "longitud = CASE WHEN ? = 1 AND ? != 0 THEN ? ELSE longitud END, "
									+ "zona = CASE WHEN ? = 1 THEN ? ELSE COALESCE(NULLIF(?, ''), zona) END, "
									+ "observacion = CASE WHEN ? = 1 THEN ? ELSE COALESCE(NULLIF(?, ''), observacion) END, "
									+ "idnomenclatura = CASE WHEN ? = 1 THEN ? ELSE idnomenclatura END, "
									+ "num_nomencla1 = CASE WHEN ? = 1 THEN ? ELSE num_nomencla1 END, "
									+ "num_nomencla2 = CASE WHEN ? = 1 THEN ? ELSE num_nomencla2 END, "
									+ "num3 = CASE WHEN ? = 1 THEN ? ELSE num3 END, "
									+ "facturar_sin = ?, "
									+ "email_facturacion = CASE WHEN ? = 'N' THEN COALESCE(NULLIF(?, ''), email_facturacion) ELSE email_facturacion END, "
									+ "idtipopersona = CASE WHEN ? = 'N' AND ? > 0 THEN ? ELSE idtipopersona END, "
									+ "identificacion = CASE WHEN ? = 'N' THEN COALESCE(NULLIF(?, ''), identificacion) ELSE identificacion END, "
									+ "nombrecompania = CASE WHEN ? = 'N' THEN COALESCE(NULLIF(?, ''), nombrecompania) ELSE nombrecompania END, "
									+ "fecha_nacimiento = COALESCE(?, fecha_nacimiento) "
									+ "where idcliente = ?")) {
								String celUpd = cli.getTelefonoCelular() != null ? cli.getTelefonoCelular() : "";
								String factSin = (cli.getClienteSinIden() != null && !cli.getClienteSinIden().trim().isEmpty())
										? cli.getClienteSinIden().trim()
										: "S";
								String emailFactUpd = cli.getEmailFacturacion() != null ? cli.getEmailFacturacion().trim() : "";
								int tipoPersUpd = cli.getIdTipoPersona() > 0 ? cli.getIdTipoPersona() : 2;
								String idenUpd = cli.getIdentificacion() != null ? cli.getIdentificacion().trim() : "";
								int flagDir = tieneDirEntrega ? 1 : 0;
								int flagNom = (tieneDirEntrega && tieneNomExpl) ? 1 : 0;
								int flagZona = (tieneDirEntrega && clJson.has("zona")) ? 1 : 0;
								int flagObs = (tieneDirEntrega && clJson.has("observacion")) ? 1 : 0;
								String zonaVal = cli.getZonaDireccion() != null ? cli.getZonaDireccion().trim() : "";
								String obsVal = cli.getObservacion() != null ? cli.getObservacion().trim() : "";

								psUpdCli.setString(1, cli.getPoliticaDatos() != null ? cli.getPoliticaDatos() : "S");
								psUpdCli.setString(2, celUpd);
								psUpdCli.setString(3, celUpd);
								psUpdCli.setString(4, cli.getEmail() != null ? cli.getEmail() : "");
								psUpdCli.setInt(5, flagDir);
								psUpdCli.setString(6, dirReal);
								psUpdCli.setInt(7, flagDir);
								psUpdCli.setInt(8, idTienda);
								psUpdCli.setInt(9, idTienda);
								psUpdCli.setInt(10, flagDir);
								psUpdCli.setInt(11, idMuniRes);
								psUpdCli.setInt(12, idMuniRes);
								psUpdCli.setInt(13, flagDir);
								psUpdCli.setFloat(14, cli.getLatitud());
								psUpdCli.setFloat(15, cli.getLatitud());
								psUpdCli.setInt(16, flagDir);
								psUpdCli.setFloat(17, cli.getLontitud());
								psUpdCli.setFloat(18, cli.getLontitud());
								psUpdCli.setInt(19, flagZona);
								psUpdCli.setString(20, zonaVal);
								psUpdCli.setString(21, zonaVal);
								psUpdCli.setInt(22, flagObs);
								psUpdCli.setString(23, obsVal);
								psUpdCli.setString(24, obsVal);
								psUpdCli.setInt(25, flagNom);
								psUpdCli.setInt(26, idNomUpd);
								psUpdCli.setInt(27, flagNom);
								psUpdCli.setString(28, nom1Upd);
								psUpdCli.setInt(29, flagNom);
								psUpdCli.setString(30, nom2Upd);
								psUpdCli.setInt(31, flagNom);
								psUpdCli.setString(32, num3Upd);
								psUpdCli.setString(33, factSin);
								psUpdCli.setString(34, factSin);
								psUpdCli.setString(35, emailFactUpd);
								psUpdCli.setString(36, factSin);
								psUpdCli.setInt(37, tipoPersUpd);
								psUpdCli.setInt(38, tipoPersUpd);
								psUpdCli.setString(39, factSin);
								psUpdCli.setString(40, idenUpd);
								psUpdCli.setString(41, factSin);
								psUpdCli.setString(42, cli.getNombreCompania() != null ? cli.getNombreCompania().trim() : "");
								psUpdCli.setDate(43, convertirFechaNacimientoSql(cli.getFechaNacimiento()));
								psUpdCli.setInt(44, cli.getIdcliente());
								psUpdCli.executeUpdate();
							} catch (Exception exUpdCli) {
								System.err.println("Advertencia actualizando datos de cliente " + cli.getIdcliente() + ": " + exUpdCli.getMessage());
							}
						}
					}
				} catch (Exception exCli) {
					// Ignorado si no viene estructura completa
				}
			}
			if (esCanalContactCenter && cli == null) {
				enviarErrorValidacion(response, out, "CLIENTE_REQUERIDO",
						"Los datos del cliente (teléfono de 10 dígitos y nombre) son obligatorios en Contact Center.");
				return;
			}

			// 1.2 Regla Paramétrica: Si la forma de pago es Virtual (virtual = 'S'), exige política de datos aceptada
			boolean esFormaPagoVirtual = false;
			String nombreFormaPago = "";
			if (idFormaPagoTienda > 0) {
				String sqlCheckFP = "select fp.`virtual`, fp.nombre from pizzaamericana.forma_pago fp where fp.idforma_pago = ?";
				try (PreparedStatement psFP = con.prepareStatement(sqlCheckFP)) {
					psFP.setInt(1, idFormaPagoTienda);
					try (ResultSet rsFP = psFP.executeQuery()) {
						if (rsFP.next()) {
							String esVirtual = rsFP.getString("virtual");
							nombreFormaPago = rsFP.getString("nombre");
							if ("S".equalsIgnoreCase(esVirtual)) {
								esFormaPagoVirtual = true;
								String polDatos = (cli != null && cli.getPoliticaDatos() != null) ? cli.getPoliticaDatos().trim() : "N";
								if (!"S".equalsIgnoreCase(polDatos)) {
									response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
									out.write("{\"exito\":false,\"mensaje\":\"La forma de pago '" + nombreFormaPago
											+ "' es virtual y requiere obligatoriamente que el cliente acepte la Política de Tratamiento de Datos (Habeas Data) para el envío de notificaciones y links de pago.\"}");
									return;
								}
							}
						} else {
							response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
							out.write("{\"exito\":false,\"mensaje\":\"La forma de pago seleccionada (#" + idFormaPagoTienda
									+ ") no existe en la base de datos.\"}");
							return;
						}
					}
				} catch (Exception exFPCheck) {
					System.err.println("ERROR verificando parámetro virtual de forma_pago (" + idFormaPagoTienda + "): " + exFPCheck.getMessage());
					response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
					out.write("{\"exito\":false,\"mensaje\":\"No fue posible validar la forma de pago en la base de datos. Por seguridad el pedido no fue despachado.\"}");
					return;
				}
			}

			// 1.21 Validar reemplazo de Pago Virtual (cuando el cliente ya pago en otro pedido, ej. tienda errada)
			int idPedidoOrigenPago = (root.has("idPedidoOrigenPago") && !root.get("idPedidoOrigenPago").isJsonNull())
					? root.get("idPedidoOrigenPago").getAsInt()
					: 0;
			String motivoReemplazoPago = (root.has("motivoReemplazoPago") && !root.get("motivoReemplazoPago").isJsonNull())
					? root.get("motivoReemplazoPago").getAsString().trim()
					: "";
			boolean esReemplazoPagoVirtual = false;
			capaDAOCC.ReemplazoPagoVirtualDAO.ResultadoValidacion valReemplazo = null;
			if (idPedidoOrigenPago > 0) {
				if (!esFormaPagoVirtual) {
					enviarErrorValidacion(response, out, "REEMPLAZO_NO_VIRTUAL",
							"El reemplazo de pago virtual solo aplica cuando la forma de pago seleccionada es Pago Virtual.");
					return;
				}
				valReemplazo = capaDAOCC.ReemplazoPagoVirtualDAO.validarOrigen(con, idPedidoOrigenPago, res.total, 0);
				if (!valReemplazo.valido) {
					enviarErrorValidacion(response, out, "REEMPLAZO_INVALIDO", valReemplazo.mensaje);
					return;
				}
				esReemplazoPagoVirtual = true;
			}

			// LA CREACION DEL PEDIDO ES UNA SOLA OPERACION, NO SIETE SUELTAS.
			//
			// De aqui en adelante se escriben la cabecera, el detalle proyectado en pos_central,
			// las dos formas de pago, la auditoria del descuento y el amarre de las redenciones.
			// Todo eso corria en autocommit: si algo fallaba a mitad quedaba un pedido partido
			// -cabecera sin detalle, o detalle sin forma de pago- y nadie se enteraba.
			//
			// Se confirma mas abajo, antes de salir a la tienda o a Wompi, para no sostener la
			// transaccion abierta mientras se espera por la red.
			con.setAutoCommit(false);

			// 2. Crear cabecera inicial en pizzaamericana.pedido para obtener idpedido central
			// Si es virtual normal (pendiente link): idestadopedido = 2, enviadopixel = 2
			// Si es reemplazo de pago virtual ya pagado o no virtual: idestadopedido = 1, enviadopixel = 0 (sale directo a tienda)
			boolean esperaPagoWompi = esFormaPagoVirtual && !esReemplazoPagoVirtual;
			int idEstadoInicial = esperaPagoWompi ? 2 : 1;
			int enviadoPixelInicial = esperaPagoWompi ? 2 : 0;
			int idPedidoCentral = 0;

			// Descomposición fiscal oficial (Impoconsumo 8% restaurantes)
			double totalNeto = res.total;
			double totalBruto = totalNeto / 1.08;
			double valorImpuesto = totalNeto - totalBruto;

			String sqlInsPed = "insert into pizzaamericana.pedido (idtienda, idcliente, idestadopedido, fechapedido, "
					+ "usuariopedido, total_bruto, impuesto, descuento, total_neto, tiempopedido, origen, programado, hora_programado, idtipopedido, enviadopixel, fechafinalizacion, fuentepedido) "
					+ "values (?,?,?,current_date(),?,?,?,?,?,?,?,?,?,?,?,CURRENT_TIMESTAMP(),?)";

			try (PreparedStatement ps = con.prepareStatement(sqlInsPed, Statement.RETURN_GENERATED_KEYS)) {
				ps.setInt(1, idTienda);
				ps.setInt(2, idCliente);
				ps.setInt(3, idEstadoInicial);
				ps.setString(4, usuario);
				ps.setDouble(5, totalBruto);
				ps.setDouble(6, valorImpuesto);
				ps.setDouble(7, res.descuento);
				ps.setDouble(8, totalNeto);
				ps.setDouble(9, tiempoPedido);
				ps.setString(10, origen);
				ps.setString(11, solicitud.contexto.programado ? "S" : "N");
				ps.setString(12, solicitud.contexto.horaProgramado != null ? solicitud.contexto.horaProgramado : "");
				ps.setInt(13, solicitud.contexto.idtipopedido > 0 ? solicitud.contexto.idtipopedido : 1);
				ps.setInt(14, enviadoPixelInicial);
				ps.setString(15, fuentePedido);
				ps.executeUpdate();
				try (ResultSet rs = ps.getGeneratedKeys()) {
					if (rs.next()) {
						idPedidoCentral = rs.getInt(1);
					}
				}
			}

			if (idPedidoCentral <= 0) {
				con.rollback();
				con.setAutoCommit(true);
				response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
				out.write("{\"exito\":false,\"mensaje\":\"No fue posible generar el numero de pedido central.\"}");
				return;
			}

			// Marcar venta corporativa si se confirmó en modal de Venta Empresarial (> $200.000)
			if (root.has("ventaEmpresarial") && !root.get("ventaEmpresarial").isJsonNull()
					&& root.get("ventaEmpresarial").getAsBoolean()) {
				try (PreparedStatement psEmp = con.prepareStatement(
						"UPDATE pizzaamericana.pedido SET venta_corporativa = 'S' WHERE idpedido = ?")) {
					psEmp.setInt(1, idPedidoCentral);
					psEmp.executeUpdate();
				} catch (Exception exEmp) {
					System.err.println("Advertencia marcando venta_corporativa para pedido "
							+ idPedidoCentral + ": " + exEmp.getMessage());
				}
			}

			// 2.035 Dejar rastro del descuento manual: quien lo dio, por que y cuanto.
			// Antes solo quedaba `pedido.descuento`, un numero sin autor ni motivo. La tabla es
			// gemela de auditoria_domicilio_exonerado (sql/2026_12_12_01_auditoria_descuento_manual.sql).
			if (descuentoManualAutorizado) {
				String sqlAudDesc = "INSERT INTO pizzaamericana.auditoria_descuento_manual "
						+ "(idpedido, idtienda, usuario, motivo, valor_descuento, total_pedido, fecha_hora) "
						+ "VALUES (?, ?, ?, ?, ?, ?, CURRENT_TIMESTAMP())";
				try (PreparedStatement psAudD = con.prepareStatement(sqlAudDesc)) {
					psAudD.setInt(1, idPedidoCentral);
					psAudD.setInt(2, idTienda);
					psAudD.setString(3, usuario);
					String motAud = solicitud.descuentos.motivoDescuento.trim();
					psAudD.setString(4, motAud.length() > 100 ? motAud.substring(0, 100) : motAud);
					psAudD.setDouble(5, solicitud.descuentos.descuentoManual);
					psAudD.setDouble(6, res.total);
					psAudD.executeUpdate();
				} catch (Exception exAudD) {
					System.err.println("ERROR registrando auditoria_descuento_manual del pedido "
							+ idPedidoCentral + ": " + exAudD.getMessage());
				}
			}

			// 2.04 Si el pedido aplicó código promocional de cupón, asentar uso de oferta en oferta_cliente
			if (solicitud.descuentos != null && solicitud.descuentos.codigoPromocional != null
					&& !solicitud.descuentos.codigoPromocional.trim().isEmpty() && res.descuento > 0) {
				try (Connection conRed = new ConexionBaseDatos().obtenerConexionBDPrincipal()) {
					capaDAOCC.CodigoPromoDAO.Codigo c = capaDAOCC.CodigoPromoDAO.buscar(conRed,
							solicitud.descuentos.codigoPromocional.trim());
					if (c != null && !c.abierto && c.idOfertaCliente > 0) {
						new capaControladorCC.PromocionesCtrl().actualizarUsoOferta(c.idOfertaCliente, usuario, 0,
								res.descuento);
					}
				} catch (Throwable tPromo) {
					System.err.println("Advertencia actualizando uso oferta: " + tPromo.getMessage());
				}
			}

			// 2.05 Si es pedido con precio empleado, autorizar en general.pedido_precio_empleado
			if (contienePrecioEmpleado && idEmpleadoPrecioEmpleado > 0 && !codigoPrecioEmpleado.isEmpty()) {
				ConexionBaseDatos cnxGen = new ConexionBaseDatos();
				try (Connection conGen = cnxGen.obtenerConexionBDGeneral()) {
					String sqlUpdPPE = "UPDATE general.pedido_precio_empleado SET autorizado = 'S', idpedido = ?, idtienda = ?, valor = ? "
							+ "WHERE idempleado = ? AND UPPER(TRIM(codigo)) = ?";
					try (PreparedStatement psPPE = conGen.prepareStatement(sqlUpdPPE)) {
						psPPE.setInt(1, idPedidoCentral);
						psPPE.setInt(2, idTienda);
						psPPE.setDouble(3, res.total);
						psPPE.setInt(4, idEmpleadoPrecioEmpleado);
						psPPE.setString(5, codigoPrecioEmpleado.toUpperCase());
						psPPE.executeUpdate();
					}
				} catch (Exception exPPE) {
					System.err.println("Advertencia actualizando pedido_precio_empleado para pedido " + idPedidoCentral + ": " + exPPE.getMessage());
				}
			}

			// 2.06 Si es pedido con redención de puntos, asociar idpedido e idtienda a fidelizacion_redencion
			if (puntosRequeridosTotal > 0 && !idsRedencion.isEmpty()) {
				String sqlUpdRed = "UPDATE pizzaamericana.fidelizacion_redencion SET idtienda = ?, idpedidotienda = ? WHERE idredencion = ?";
				for (int idRed : idsRedencion) {
					try (PreparedStatement psRed = con.prepareStatement(sqlUpdRed)) {
						psRed.setInt(1, idTienda);
						psRed.setInt(2, idPedidoCentral);
						psRed.setInt(3, idRed);
						psRed.executeUpdate();
					} catch (Exception exRed) {
						System.err.println("Advertencia asociando redencion " + idRed + " a pedido " + idPedidoCentral + ": " + exRed.getMessage());
					}
				}
			}

			// 2.07 Si el cobro de domicilio fue exonerado en un pedido a domicilio, registrar en auditoria_domicilio_exonerado
			if (solicitud.contexto != null && solicitud.contexto.idtipopedido == 1
					&& solicitud.domicilio != null && solicitud.domicilio.exonerado) {
				String sqlAudDom = "INSERT INTO pizzaamericana.auditoria_domicilio_exonerado "
						+ "(idpedido, idtienda, usuario, motivo, justificacion, valor_exonerado, fecha_hora) "
						+ "VALUES (?, ?, ?, ?, ?, ?, CURRENT_TIMESTAMP())";
				try (PreparedStatement psAud = con.prepareStatement(sqlAudDom)) {
					psAud.setInt(1, idPedidoCentral);
					psAud.setInt(2, idTienda);
					psAud.setString(3, usuario);
					String motDom = (solicitud.domicilio.motivo != null && !solicitud.domicilio.motivo.trim().isEmpty())
							? solicitud.domicilio.motivo.trim()
							: "Exonerado en comanda";
					String justDom = (solicitud.domicilio.justificacion != null) ? solicitud.domicilio.justificacion.trim() : "";
					psAud.setString(4, motDom);
					psAud.setString(5, justDom);
					psAud.setDouble(6, (solicitud.domicilio.valor > 0) ? solicitud.domicilio.valor : 5000.0);
					psAud.executeUpdate();
				} catch (Exception exAud) {
					System.err.println("Advertencia registrando auditoria_domicilio_exonerado para pedido " + idPedidoCentral + ": " + exAud.getMessage());
				}

				// Agregar marca en observacion del cliente para cocina y tienda
				if (cli != null) {
					String motDom = (solicitud.domicilio.motivo != null && !solicitud.domicilio.motivo.trim().isEmpty())
							? solicitud.domicilio.motivo.trim()
							: "Exonerado";
					String obsAct = (cli.getObservacion() != null) ? cli.getObservacion() : "";
					cli.setObservacion(("[DOMICILIO $0: " + motDom + "] " + obsAct).trim());
				}
			}

			// 2.1 Registrar forma de pago en pizzaamericana.pedido_forma_pago (requerido para visualizacion en pantallas y reportes)
			String sqlInsFP = "insert into pizzaamericana.pedido_forma_pago (idpedido, idforma_pago, valortotal, valorformapago) "
					+ "values (?, ?, ?, ?)";
			try (PreparedStatement psFP = con.prepareStatement(sqlInsFP)) {
				psFP.setInt(1, idPedidoCentral);
				psFP.setInt(2, idFormaPagoTienda > 0 ? idFormaPagoTienda : 1);
				psFP.setDouble(3, res.total);
				psFP.setDouble(4, (!esFormaPagoVirtual && idFormaPagoTienda == 1 && valorFormaPago > 0) ? valorFormaPago : res.total);
				psFP.executeUpdate();
			} catch (Exception exFP) {
				// Ver la nota de pos_central.pedido_forma_pago mas abajo: un pedido sin forma de
				// pago registrada es un descuadre esperando. No se despacha.
				System.err.println("ERROR insertando pedido_forma_pago del pedido "
						+ idPedidoCentral + ": " + exFP.getMessage());
				con.rollback();
				con.setAutoCommit(true);
				response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
				out.write("{\"exito\":false,\"mensaje\":\"No fue posible registrar la forma de pago del pedido. El pedido NO fue despachado.\"}");
				return;
			}

			// 3. Proyectar en pos_central y pizzaamericana.detalle_pedido
			int idPedidoPosGenerado = ProyectorPedidoLegacy.proyectarPedidoRetornandoIdPos(con, idPedidoCentral, idTienda, idCliente, solicitud, res, usuario);

			// 3.1 Registrar forma de pago en pos_central.pedido_forma_pago
			if (idPedidoPosGenerado > 0) {
				String sqlInsFPPos = "insert into pos_central.pedido_forma_pago (idpedidotienda, idforma_pago, valortotal, valorformapago, valordisminuido) "
						+ "values (?, ?, ?, ?, ?)";
				try (PreparedStatement psFPPos = con.prepareStatement(sqlInsFPPos)) {
					psFPPos.setInt(1, idPedidoPosGenerado);
					psFPPos.setInt(2, idFormaPagoTienda > 0 ? idFormaPagoTienda : 1);
					psFPPos.setDouble(3, res.total);
					psFPPos.setDouble(4, (!esFormaPagoVirtual && idFormaPagoTienda == 1 && valorFormaPago > 0) ? valorFormaPago : res.total);
					psFPPos.setDouble(5, 0.0);
					psFPPos.executeUpdate();
				} catch (Exception exFPPos) {
					// La forma de pago no es un adorno: sin ella el pedido sale a la tienda y el
					// cierre no cuadra. Antes esto solo imprimia una advertencia y seguia de largo,
					// que es una de las maneras conocidas de llegar a un descuadre de forma de pago.
					System.err.println("ERROR insertando pos_central.pedido_forma_pago del pedido "
							+ idPedidoCentral + ": " + exFPPos.getMessage());
					con.rollback();
					con.setAutoCommit(true);
					response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
					out.write("{\"exito\":false,\"mensaje\":\"No fue posible registrar la forma de pago del pedido. El pedido NO fue despachado.\"}");
					return;
				}
			}

			if (esReemplazoPagoVirtual && valReemplazo != null) {
				String nombreTiendaDest = capaDAOCC.ReemplazoPagoVirtualDAO.obtenerNombreTienda(con, idTienda);
				capaDAOCC.ReemplazoPagoVirtualDAO.registrarYAplicarReemplazo(
						con, idPedidoCentral, idTienda, nombreTiendaDest, res.total,
						valReemplazo, motivoReemplazoPago, usuario, true, false);
			}

			// Hasta aqui llega lo que tiene que quedar junto: cabecera, detalle proyectado,
			// formas de pago, auditoria y el amarre de las redenciones. Se confirma de una vez,
			// ANTES de salir a la tienda o a Wompi, para no sostener una transaccion abierta
			// mientras se espera por la red.
			con.commit();
			con.setAutoCommit(true);

			// 4. Extraer datos de trazabilidad, plataforma y contingencia operativa
			String idPedidoAlt = root.has("idPedidoAlt") ? root.get("idPedidoAlt").getAsString() : "";
			String plataforma = root.has("plataforma") ? root.get("plataforma").getAsString() : "";
			if (root.has("marcacion")) {
				try {
					JsonObject marcJson = root.getAsJsonObject("marcacion");
					if (marcJson != null && marcJson.has("nombremarcacion")) {
						String nomMarc = marcJson.get("nombremarcacion").getAsString().trim();
						if (!nomMarc.isEmpty()) {
							String domiPropio = marcJson.has("domiciliopropio")
									? marcJson.get("domiciliopropio").getAsString().trim()
									: "";
							plataforma = ConectorTiendaPos.formatearPlataformaMarcacion(nomMarc, domiPropio);
						}
						String obsMarc = marcJson.has("observacion") ? marcJson.get("observacion").getAsString() : "";
						if (obsMarc != null && !obsMarc.trim().isEmpty()) {
							idPedidoAlt = obsMarc.trim();
						}
					}
				} catch (Exception ignorada) {
				}
			}

			String altDespacho = (idPedidoAlt != null && !idPedidoAlt.trim().isEmpty())
					? idPedidoAlt.trim()
					: "NM";
			String origenDespacho = (origen != null && !origen.trim().isEmpty()) ? origen.trim() : "C";

			// 5. Bifurcación: ¿Pago Virtual pendiente de link o Despacho Directo a Tienda?
			if (esFormaPagoVirtual && !esReemplazoPagoVirtual) {
				// FLUJO PAGO VIRTUAL: Generar link de pago Wompi, enviar por WhatsApp y correo, y dejar en espera de pago.
				// NO SE DESPACHA A TIENDA hasta que el cliente pague.
				JSONObject respWompi = null;
				try {
					PedidoCtrl pedCtrl = new PedidoCtrl();
					if (cli == null) {
						cli = ClienteDAO.obtenerClienteporID(idCliente);
					}
					if (cli != null) {
						if (cli.getTelefonoCelular() == null || cli.getTelefonoCelular().trim().isEmpty()) {
							if (root.has("cliente") && root.getAsJsonObject("cliente").has("telefono")) {
								cli.setTelefonoCelular(root.getAsJsonObject("cliente").get("telefono").getAsString().trim());
							}
						}
						if (cli.getEmail() == null || cli.getEmail().trim().isEmpty()) {
							if (root.has("cliente") && root.getAsJsonObject("cliente").has("email")) {
								cli.setEmail(root.getAsJsonObject("cliente").get("email").getAsString().trim());
							}
						}
					}

					respWompi = pedCtrl.verificarEnvioLinkPagosParametrico(idPedidoCentral, cli, res.total, idTienda, "CONTACT");
				} catch (Exception exWompi) {
					System.err.println("Error procesando pago virtual Wompi para pedido " + idPedidoCentral + ": " + exWompi.getMessage());
					exWompi.printStackTrace();
				}

				boolean wompiSuccess = (respWompi != null && Boolean.TRUE.equals(respWompi.get("success")));
				String urlPago = (respWompi != null && respWompi.get("urlPago") != null) ? respWompi.get("urlPago").toString() : "";
				String idLinkGenerado = (respWompi != null && respWompi.get("idLink") != null) ? respWompi.get("idLink").toString() : "";
				if ((idLinkGenerado == null || idLinkGenerado.isEmpty()) && urlPago != null && urlPago.contains("/")) {
					idLinkGenerado = urlPago.substring(urlPago.lastIndexOf("/") + 1);
				}

				// Asegurar que pedido en BD tenga el idlink guardado
				if (idLinkGenerado != null && !idLinkGenerado.isEmpty()) {
					try (PreparedStatement psUpdPed = con.prepareStatement(
							"update pizzaamericana.pedido set idlink = ? where idpedido = ?")) {
						psUpdPed.setString(1, idLinkGenerado);
						psUpdPed.setInt(2, idPedidoCentral);
						psUpdPed.executeUpdate();
					} catch (Exception exIdL) {
					}
				}

				Map<String, Object> respFinal = new HashMap<String, Object>();
				respFinal.put("exito", true);
				respFinal.put("idPedido", idPedidoCentral);
				respFinal.put("idPedidoPos", idPedidoPosGenerado);
				respFinal.put("idPedidoAlt", altDespacho);
				respFinal.put("total", res.total);
				respFinal.put("descuento", res.descuento);
				respFinal.put("subtotal", res.subtotal);
				respFinal.put("pagoVirtual", true);
				respFinal.put("wompiSuccess", wompiSuccess);
				respFinal.put("urlPago", urlPago);
				respFinal.put("idLink", idLinkGenerado);
				respFinal.put("mensaje", wompiSuccess
						? ("Pedido #" + idPedidoCentral + " registrado con Pago Virtual. Link Wompi generado y enviado por WhatsApp y correo. Pendiente de pago.")
						: ("Pedido #" + idPedidoCentral + " registrado con Pago Virtual. Atención Wompi: "
								+ (respWompi != null ? respWompi.get("mensaje") : "Inconveniente al generar link")
								+ ". Puede gestionarlo en Monitoreo de Pagos Virtuales."));
				respFinal.put("resultadoMotor", res);

				response.setStatus(HttpServletResponse.SC_OK);
				out.write(GSON.toJson(respFinal));
				return;
			}

			// FLUJO NORMAL (Efectivo / Datáfono / Reemplazo Pago Virtual ya aprobado): Despacho directo a la tienda
			if (esReemplazoPagoVirtual && cli != null && valReemplazo != null) {
				String obsAct = cli.getObservacion() != null ? cli.getObservacion() : "";
				cli.setObservacion(("[PAGO VIRTUAL HEREDADO PEDIDO #" + valReemplazo.idPedidoOrigen
						+ " (" + valReemplazo.nombreTiendaOrigen + ")] " + obsAct).trim());
			}
			boolean esPiloto = EnrutadorDespachoTienda.esTiendaPiloto(con, idTienda);
			ConectorTiendaPos.DespachoResultado dr = null;

			if (esPiloto) {
				if (root.has("contingenciaTienda")) {
					try {
						JsonObject contJson = root.getAsJsonObject("contingenciaTienda");
						String origTienda = contJson.has("tiendaCoberturaOriginal") ? contJson.get("tiendaCoberturaOriginal").getAsString() : "";
						if (cli != null && origTienda != null && !origTienda.trim().isEmpty()) {
							String obsAct = cli.getObservacion() != null ? cli.getObservacion() : "";
							cli.setObservacion(("[CONTINGENCIA: Cobertura " + origTienda + "] " + obsAct).trim());
						}
					} catch (Exception ignorada) {
					}
				}

				dr = ConectorTiendaPos.despachar(con, idPedidoCentral, idTienda, cli, solicitud, res, idFormaPagoTienda,
						valorFormaPago, usuario, tiempoPedido, origenDespacho, altDespacho, plataforma, idPedidoPosGenerado);
			}

			Map<String, Object> respFinal = new HashMap<String, Object>();
			respFinal.put("exito", true);
			respFinal.put("idPedido", idPedidoCentral);
			respFinal.put("idPedidoPos", idPedidoPosGenerado);
			respFinal.put("idPedidoAlt", altDespacho);
			respFinal.put("total", res.total);
			respFinal.put("descuento", res.descuento);
			respFinal.put("subtotal", res.subtotal);
			respFinal.put("esTiendaPiloto", esPiloto);
			if (esReemplazoPagoVirtual && valReemplazo != null) {
				respFinal.put("pagoVirtual", true);
				respFinal.put("pagoVirtualReemplazado", true);
				respFinal.put("idPedidoOrigenPago", valReemplazo.idPedidoOrigen);
				respFinal.put("tiendaOrigenReemplazo", valReemplazo.nombreTiendaOrigen);
				respFinal.put("idLink", valReemplazo.idLinkOrigen);
				respFinal.put("motivoReemplazoPago", motivoReemplazoPago);
			}
			if (dr != null) {
				respFinal.put("despachoTienda", dr);
			} else {
				// NO SE DESPACHO. Que se note.
				//
				// Si la tienda no esta en MOTOR_PILOTO_TIENDAS, el pedido queda creado en el
				// central y NUNCA sale a la tienda. Antes la respuesta decia exito con un
				// mensaje suave ("registrado y proyectado en Central") y el asesor podia leerlo
				// como despachado. Hoy el parametro esta en TODAS y esto no se ve, pero el dia
				// que se limite a unas pocas tiendas, los pedidos de las demas se quedan quietos.
				respFinal.put("despachadoATienda", false);
				respFinal.put("mensaje", "ATENCIÓN: el pedido #" + idPedidoCentral
						+ " quedó registrado en el central pero NO fue enviado a la tienda, porque la tienda "
						+ idTienda + " no está habilitada en el motor (parámetro MOTOR_PILOTO_TIENDAS)."
						+ " Avise a sistemas antes de prometerle el pedido al cliente.");
			}
			respFinal.put("resultadoMotor", res);
			if (esCanalContactCenter && solicitud.contexto != null && solicitud.contexto.esDomicilio) {
				String pilotoRappi = "";
				try {
					pilotoRappi = ParametrosDAO.retornarValorAlfanumerico("PILOTODOMICILIOTERCERIZADO");
				} catch (Exception ignorada) {
				}
				respFinal.put("pilotoDomicilioTercerizado", "S".equalsIgnoreCase(pilotoRappi) ? "S" : "N");
				if (idCliente > 0) {
					try {
						String motBloqCargo = ClienteMarcaCtrl.motivoBloqueoCargo(idCliente, "");
						if (motBloqCargo != null && !motBloqCargo.trim().isEmpty()) {
							respFinal.put("bloqueoRappiCargo", motBloqCargo.trim());
						}
					} catch (Exception ignorada) {
					}
				}
			}

			response.setStatus(HttpServletResponse.SC_OK);
			out.write(GSON.toJson(respFinal));

		} catch (Throwable t) {
			// Si quedo una transaccion abierta (ver "LA CREACION DEL PEDIDO ES UNA SOLA
			// OPERACION" mas abajo), se deshace aqui. Antes la conexion vivia en un
			// try-with-resources y en este catch ni siquiera estaba a la vista.
			if (con != null) {
				try {
					con.rollback();
				} catch (Exception exRb) {
					System.err.println("No se pudo deshacer el pedido a medio crear: " + exRb.getMessage());
				}
			}
			response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
			out.write("{\"exito\":false,\"mensaje\":\"Error interno procesando pedido: " + t.getMessage() + "\"}");
		} finally {
			if (con != null) {
				try {
					con.close();
				} catch (Exception exCl) {
					System.err.println("No se pudo cerrar la conexion del pedido: " + exCl.getMessage());
				}
			}
		}
	}

	private void configurarCors(HttpServletResponse response) {
		response.setHeader("Access-Control-Allow-Origin", "*");
		response.setHeader("Access-Control-Allow-Methods", "POST, OPTIONS");
		response.setHeader("Access-Control-Allow-Headers", "Content-Type, Authorization, X-Requested-With");
	}

	private void enviarErrorValidacion(HttpServletResponse response, PrintWriter out, String codigo, String mensaje) {
		response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
		Map<String, Object> resp = new HashMap<String, Object>();
		resp.put("exito", false);
		resp.put("codigo", codigo);
		resp.put("mensaje", mensaje);
		out.write(GSON.toJson(resp));
	}

	private TiendaBloqueada obtenerTiendaBloqueadaActiva(int idTienda) {
		if (idTienda <= 0) {
			return null;
		}
		try {
			java.util.ArrayList<TiendaBloqueada> bloqueadas = TiendaBloqueadaDAO.retornarTiendasBloqueadas();
			if (bloqueadas == null) {
				return null;
			}
			for (TiendaBloqueada tb : bloqueadas) {
				if (tb != null && tb.getIdtienda() == idTienda) {
					String canal = tb.getCanal() != null ? tb.getCanal().trim().toUpperCase() : "TODOS";
					if (canal.isEmpty() || "TODOS".equals(canal) || "C".equals(canal)) {
						return tb;
					}
				}
			}
		} catch (Exception e) {
			System.err.println("Advertencia consultando tiendas bloqueadas: " + e.getMessage());
		}
		return null;
	}

	private String normalizarFechaNacimientoParaDAO(String raw) {
		if (raw == null) {
			return "";
		}
		String t = raw.trim();
		if (t.isEmpty()) {
			return "";
		}
		if (t.matches("^\\d{4}-\\d{2}-\\d{2}$")) {
			String[] p = t.split("-");
			return p[2] + "/" + p[1] + "/" + p[0];
		}
		if (t.matches("^\\d{2}/\\d{2}/\\d{4}$")) {
			return t;
		}
		return "";
	}

	private java.sql.Date convertirFechaNacimientoSql(String ddMMyyyy) {
		if (ddMMyyyy == null || ddMMyyyy.trim().isEmpty()) {
			return null;
		}
		try {
			java.util.Date parsed = new java.text.SimpleDateFormat("dd/MM/yyyy").parse(ddMMyyyy.trim());
			return new java.sql.Date(parsed.getTime());
		} catch (Exception e) {
			return null;
		}
	}

	private boolean esCorreoBasicoValido(String correo) {
		if (correo == null) {
			return false;
		}
		String c = correo.trim();
		int arroba = c.indexOf('@');
		return arroba > 0 && c.indexOf('.', arroba) > arroba + 1 && !c.endsWith(".") && !c.contains(" ");
	}
}
