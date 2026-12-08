package utilidadesCC;

import java.net.URI;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.sql.Timestamp;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;

import org.apache.log4j.Logger;
import org.json.simple.JSONArray;
import org.json.simple.JSONObject;
import org.json.simple.parser.JSONParser;

import capaDAOCC.CampanaDAO;
import capaDAOCC.ParametrosDAO;
import capaDAOCC.RneDAO;

/**
 * Cliente del Registro de Numeros Excluidos (RNE) de la CRC.
 *
 * POR QUE EXISTE
 *
 * La Ley 2300 de 2023 ("Dejen de fregar") obliga a toda empresa a consultar el
 * RNE ANTES de mandar publicidad, y a no escribirle por el canal que la persona
 * excluyo: correo, mensajeria por aplicaciones (WhatsApp), SMS o llamadas. La
 * CRC actualiza la lista todos los dias a las 2 a.m. con lo del dia anterior.
 * Vigila y sanciona la SIC.
 *
 * COMO FUNCIONA EL SERVICIO (manual tecnico de la CRC, version 5)
 *
 *   POST https://tramitescrcom.gov.co/excluidosback/consultaMasiva/validarExcluidos
 *   Authorization: Bearer <token>
 *   {"type":"COR","keys":["a@b.com", ...]}       hasta 200.000 por consulta
 *   {"type":"TEL","keys":["3001234567", ...]}
 *
 * Devuelve SOLO las llaves inscritas. La que no aparece no esta en el RNE:
 *
 *   [{"llave":"a@b.com","opcionesContacto":{"aplicacion":false,"correo_electronico":false},
 *     "fechaCreacion":"2024-04-22 16:05:26"}]
 *   [{"llave":"300...","opcionesContacto":{"sms":false,"aplicacion":true,"llamada":true},
 *     "tipo":"Movil","fechaCreacion":"..."}]
 *
 * true = SI acepta ese canal; false = NO.
 *
 * Errores: 401/403 token malo o vencido (AUTH-001/002); 509 con SUM-001/SUF-001
 * cuando la lista no esta disponible (el servicio se suspende de 2:00 a 2:59
 * a.m.); 500 error de ellos (soporte1@crcom.gov.co).
 *
 * El token lo genera la empresa en el Portal de Tramites CRC y vale 6 meses.
 * Se renueva solo con GET .../consultaMasiva/generateApiToken: aqui se renueva
 * cuando le quedan menos de 30 dias. OJO: renovar invalida el anterior, y solo
 * vale el ultimo, sea el de la pagina o el del servicio. Si alguien genera uno
 * a mano en la pagina, hay que guardarlo en crm.rne_token o el servidor queda
 * con uno muerto.
 *
 * LA REGLA ANTE LA DUDA
 *
 * Con RNEACTIVO = 1, si la consulta falla NO se envia la tanda. Mandar
 * publicidad sin haber consultado es justo lo que la ley prohibe. Con
 * RNEACTIVO = 0 (mientras no haya token) no se consulta y se deja dicho en el
 * log de la tanda.
 *
 * QUE NO CUBRE (todavia)
 *
 * La CRC dice que si la persona autorizo EXPRESAMENTE a la empresa, la empresa
 * si puede escribirle aunque este en el RNE. Hoy no se usa esa excepcion: hace
 * falta la bitacora de autorizaciones con evidencia para poder probarla. Hasta
 * entonces, estar en el RNE saca a la persona del envio.
 */
public final class RegistroNumerosExcluidos {

	public static final String URL_CONSULTA = "https://tramitescrcom.gov.co/excluidosback/consultaMasiva/validarExcluidos";
	public static final String URL_TOKEN = "https://tramitescrcom.gov.co/excluidosback/consultaMasiva/generateApiToken";

	public static final String TIPO_CORREO = "COR";
	public static final String TIPO_TELEFONO = "TEL";

	private static final String PARAMETRO_ACTIVO = "RNEACTIVO";

	/** La CRC acepta hasta 200.000; se pregunta de a menos para no mandar cuerpos gigantes. */
	private static final int POR_CONSULTA = 20000;

	/** Una consulta grande se demora mas que el techo de 30 s de ClientesHttp. */
	private static final Duration ESPERA = Duration.ofSeconds(120);

	/** Se renueva el token cuando le quedan menos de estos dias. */
	private static final long DIAS_ANTES_DE_RENOVAR = 30;

	private RegistroNumerosExcluidos() {
	}

	/** Lo que paso al filtrar una tanda. */
	public static class Resultado {
		/** true si de verdad se le pregunto a la CRC. */
		public boolean consultado = false;
		/** "" si todo bien. Si no esta vacio, la tanda NO se debe enviar. */
		public String error = "";
		public int preguntados = 0;
		public int inscritos = 0;
		public int excluidos = 0;
	}

	/** El error de una consulta, con el codigo HTTP para la bitacora. */
	public static class RneException extends Exception {
		private static final long serialVersionUID = 1L;
		public final int http;

		public RneException(final String mensaje, final int http) {
			super(mensaje);
			this.http = http;
		}
	}

	public static boolean activo() {
		return (ParametrosDAO.retornarValorNumerico(PARAMETRO_ACTIVO) == 1);
	}

	// =======================================================================
	// Filtrar una tanda de publicidad
	// =======================================================================

	/**
	 * Le pregunta a la CRC por los destinatarios PENDIENTES de una tanda y saca
	 * (estado EXCLUIDO) a quienes no aceptan publicidad por el canal de la tanda.
	 *
	 * Se llama despues de cargar los destinatarios y antes de soltar el primer
	 * envio. Si devuelve error, quien llama cancela la tanda.
	 *
	 * @param canal C o D (correo) o W (WhatsApp), los de CampanaDAO
	 */
	public static Resultado filtrarTanda(final long idEnvio, final String canal) {
		final Resultado r = new Resultado();
		final Logger logger = Logger.getLogger("log_file");
		if (!activo()) {
			logger.info("[RNE] tanda " + idEnvio + ": consulta apagada (RNEACTIVO=0), no se consulto la CRC.");
			return (r);
		}

		final boolean porTelefono = CampanaDAO.CANAL_WHATSAPP.equals(canal);
		final String tipo = porTelefono ? TIPO_TELEFONO : TIPO_CORREO;

		final List<RneDAO.Pendiente> pendientes = RneDAO.pendientesDeTanda(idEnvio);
		if (pendientes == null) {
			r.error = "No se pudo leer la lista de la tanda para consultar el RNE. No se envio nada.";
			return (r);
		}
		if (pendientes.isEmpty()) {
			r.consultado = true;
			return (r);
		}

		//Una llave puede ser de varias personas (correos compartidos): se pregunta una vez.
		final Map<String, List<Long>> personasPorLlave = new LinkedHashMap<String, List<Long>>();
		for (final RneDAO.Pendiente p : pendientes) {
			final String llave = normalizar(tipo, p.destino);
			if (llave.length() == 0) {
				continue;
			}
			List<Long> ids = personasPorLlave.get(llave);
			if (ids == null) {
				ids = new ArrayList<Long>();
				personasPorLlave.put(llave, ids);
			}
			ids.add(Long.valueOf(p.idPersona));
		}
		r.preguntados = personasPorLlave.size();

		final Map<String, RneDAO.Inscrito> inscritos;
		try {
			inscritos = consultar(tipo, personasPorLlave.keySet(), "ENVIO " + idEnvio, canal);
		} catch (final RneException e) {
			r.error = "No se pudo consultar el Registro de Numeros Excluidos de la CRC (" + e.getMessage()
					+ "). La ley pide consultarlo antes de enviar publicidad, asi que NO se envio nada."
					+ " Intente de nuevo en unos minutos.";
			logger.error("[RNE] tanda " + idEnvio + ": " + e.getMessage());
			return (r);
		}
		r.consultado = true;
		r.inscritos = inscritos.size();

		final Map<Long, String> fuera = new HashMap<Long, String>();
		for (final Map.Entry<String, RneDAO.Inscrito> e : inscritos.entrySet()) {
			final RneDAO.Inscrito i = e.getValue();
			if (!excluye(i, canal)) {
				continue;
			}
			final List<Long> ids = personasPorLlave.get(e.getKey());
			if (ids == null) {
				continue;
			}
			final String motivo = "Inscrito en el RNE de la CRC"
					+ (i.inscritoDesde.length() >= 10 ? " desde " + i.inscritoDesde.substring(0, 10) : "")
					+ ": no acepta publicidad por " + (porTelefono ? "WhatsApp/aplicaciones" : "correo");
			for (final Long id : ids) {
				fuera.put(id, motivo);
			}
		}
		if (!fuera.isEmpty()) {
			final int n = RneDAO.excluirDeTanda(idEnvio, fuera);
			if (n < 0) {
				r.error = "Se consulto el RNE pero no se pudo marcar a los excluidos en la tanda. No se envio nada.";
				return (r);
			}
			r.excluidos = n;
		}
		logger.info("[RNE] tanda " + idEnvio + ": " + r.preguntados + " consultados, " + r.inscritos
				+ " inscritos en el RNE, " + r.excluidos + " excluidos del envio.");
		return (r);
	}

	/**
	 * Si lo que dijo la CRC saca a la persona de un envio por ese canal.
	 *
	 * Si la CRC devolvio la llave (esta inscrita) pero no trajo el dato del
	 * canal, se la saca: ante la duda con la ley, no se envia.
	 */
	public static boolean excluye(final RneDAO.Inscrito i, final String canal) {
		final Boolean acepta;
		if (CampanaDAO.CANAL_WHATSAPP.equals(canal)) {
			acepta = i.aplicacion;
		} else {
			acepta = i.correo;
		}
		return (acepta == null || !acepta.booleanValue());
	}

	// =======================================================================
	// La consulta
	// =======================================================================

	/**
	 * Pregunta a la CRC por un conjunto de correos o telefonos. Deja cada
	 * consulta en crm.rne_consulta y lo devuelto en crm.rne_inscrito.
	 *
	 * @param llaves ya normalizadas (ver normalizar)
	 * @param canal  solo para contar en la bitacora cuantos quedan por fuera; "" si no aplica
	 * @return las llaves inscritas, con lo que dijo la CRC. Las que no estan, no estan en el RNE.
	 */
	public static Map<String, RneDAO.Inscrito> consultar(final String tipo, final Collection<String> llaves,
			final String origen, final String canal) throws RneException {
		final Map<String, RneDAO.Inscrito> todos = new HashMap<String, RneDAO.Inscrito>();
		final List<String> lista = new ArrayList<String>(new LinkedHashSet<String>(llaves));
		for (int desde = 0; desde < lista.size(); desde += POR_CONSULTA) {
			final List<String> parte = lista.subList(desde, Math.min(lista.size(), desde + POR_CONSULTA));
			final long t0 = System.currentTimeMillis();
			int http = 0;
			try {
				final String token = tokenVigente();
				final HttpResponse<String> resp = enviarConsulta(tipo, parte, token);
				http = resp.statusCode();
				if (http != 200) {
					throw new RneException(describirError(http, resp.body()), http);
				}
				final List<RneDAO.Inscrito> devueltos = leerRespuesta(tipo, resp.body());
				int fuera = 0;
				for (final RneDAO.Inscrito i : devueltos) {
					todos.put(i.llave, i);
					if (canal.length() > 0 && excluye(i, canal)) {
						fuera++;
					}
				}
				RneDAO.registrarConsulta(tipo, origen, parte.size(), devueltos.size(), fuera, http, "",
						System.currentTimeMillis() - t0);
				RneDAO.guardarInscritos(devueltos);
			} catch (final RneException e) {
				RneDAO.registrarConsulta(tipo, origen, parte.size(), 0, 0, e.http, e.getMessage(),
						System.currentTimeMillis() - t0);
				throw e;
			} catch (final Exception e) {
				RneDAO.registrarConsulta(tipo, origen, parte.size(), 0, 0, http, e.toString(),
						System.currentTimeMillis() - t0);
				throw new RneException("fallo la conexion con la CRC: " + e.getMessage(), http);
			}
		}
		return (todos);
	}

	@SuppressWarnings("unchecked")
	private static HttpResponse<String> enviarConsulta(final String tipo, final List<String> llaves, final String token)
			throws Exception {
		final JSONObject cuerpo = new JSONObject();
		cuerpo.put("type", tipo);
		final JSONArray keys = new JSONArray();
		keys.addAll(llaves);
		cuerpo.put("keys", keys);
		final HttpRequest req = HttpRequest.newBuilder(URI.create(URL_CONSULTA))
				.timeout(ESPERA)
				.header("Authorization", "Bearer " + token)
				.header("Content-Type", "application/json")
				.header("Accept", "application/json")
				.POST(HttpRequest.BodyPublishers.ofString(cuerpo.toJSONString(), StandardCharsets.UTF_8))
				.build();
		return (ClientesHttp.jdk().send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8)));
	}

	/** Lee el arreglo que devuelve la CRC. Acepta tambien el arreglo envuelto en "data". */
	static List<RneDAO.Inscrito> leerRespuesta(final String tipo, final String json) throws Exception {
		final List<RneDAO.Inscrito> lista = new ArrayList<RneDAO.Inscrito>();
		if (json == null || json.trim().length() == 0) {
			return (lista);
		}
		Object raiz = new JSONParser().parse(json);
		if (raiz instanceof JSONObject && ((JSONObject) raiz).get("data") instanceof JSONArray) {
			raiz = ((JSONObject) raiz).get("data");
		}
		if (!(raiz instanceof JSONArray)) {
			throw new RneException("la CRC respondio algo que no es una lista", 200);
		}
		for (final Object o : (JSONArray) raiz) {
			if (!(o instanceof JSONObject)) {
				continue;
			}
			final JSONObject f = (JSONObject) o;
			final RneDAO.Inscrito i = new RneDAO.Inscrito();
			i.tipo = tipo;
			i.llave = normalizar(tipo, f.get("llave") == null ? "" : String.valueOf(f.get("llave")));
			if (i.llave.length() == 0) {
				continue;
			}
			final Object op = f.get("opcionesContacto");
			if (op instanceof JSONObject) {
				final JSONObject oc = (JSONObject) op;
				i.correo = booleano(oc.get("correo_electronico"));
				i.aplicacion = booleano(oc.get("aplicacion"));
				i.sms = booleano(oc.get("sms"));
				i.llamada = booleano(oc.get("llamada"));
			}
			i.tipoLinea = f.get("tipo") == null ? "" : String.valueOf(f.get("tipo"));
			i.inscritoDesde = f.get("fechaCreacion") == null ? "" : String.valueOf(f.get("fechaCreacion"));
			lista.add(i);
		}
		return (lista);
	}

	private static Boolean booleano(final Object v) {
		if (v instanceof Boolean) {
			return ((Boolean) v);
		}
		if (v == null) {
			return (null);
		}
		final String s = String.valueOf(v).trim();
		if (s.equalsIgnoreCase("true") || s.equalsIgnoreCase("S")) {
			return (Boolean.TRUE);
		}
		if (s.equalsIgnoreCase("false") || s.equalsIgnoreCase("N")) {
			return (Boolean.FALSE);
		}
		return (null);
	}

	private static String describirError(final int http, final String cuerpo) {
		String codigo = "";
		String mensaje = "";
		try {
			final Object o = new JSONParser().parse(cuerpo);
			if (o instanceof JSONObject) {
				codigo = String.valueOf(((JSONObject) o).get("errorCode"));
				mensaje = String.valueOf(((JSONObject) o).get("message"));
			}
		} catch (final Exception e) {
			//el cuerpo no era JSON
		}
		String que;
		if (http == 401 || http == 403) {
			que = "el token no sirve o vencio: hay que generar uno nuevo en el Portal de Tramites CRC";
		} else if (http == 509) {
			que = "la lista de la CRC no esta disponible (de 2:00 a 2:59 a.m. el servicio se suspende)";
		} else if (http >= 500) {
			que = "error en el servidor de la CRC";
		} else {
			que = "la CRC rechazo la consulta";
		}
		return ("HTTP " + http + (codigo.length() > 0 && !"null".equals(codigo) ? " " + codigo : "") + ": " + que
				+ (mensaje.length() > 0 && !"null".equals(mensaje) ? " (" + mensaje + ")" : ""));
	}

	// =======================================================================
	// El token
	// =======================================================================

	/**
	 * El token para consultar. Si le quedan menos de 30 dias lo renueva; si la
	 * renovacion falla y el viejo aun sirve, sigue con el viejo y lo deja en el log.
	 */
	static synchronized String tokenVigente() throws RneException {
		final RneDAO.Token t = RneDAO.leerToken();
		if (t.token.length() == 0) {
			throw new RneException("no hay token del RNE cargado en crm.rne_token", 0);
		}
		Timestamp vence = t.venceEn;
		if (vence == null) {
			vence = vencimientoDe(t.token);
			if (vence != null) {
				RneDAO.guardarToken(t.token, t.token, vence, "LECTURA-DEL-VENCIMIENTO");
			}
		}
		final long ahora = System.currentTimeMillis();
		if (vence != null && vence.getTime() <= ahora) {
			throw new RneException("el token del RNE vencio el " + vence
					+ ": hay que generar uno nuevo en el Portal de Tramites CRC", 401);
		}
		if (vence != null && vence.getTime() - ahora < DIAS_ANTES_DE_RENOVAR * 24L * 3600L * 1000L) {
			try {
				return (renovar(t.token));
			} catch (final Exception e) {
				Logger.getLogger("log_file").error("[RNE] no se pudo renovar el token (vence " + vence
						+ "); se sigue con el actual: " + e.getMessage());
			}
		}
		return (t.token);
	}

	/** Pide un token nuevo con el actual. El actual deja de servir apenas la CRC responde. */
	private static String renovar(final String actual) throws Exception {
		final HttpRequest req = HttpRequest.newBuilder(URI.create(URL_TOKEN))
				.timeout(ClientesHttp.ESPERA_RESPUESTA)
				.header("Authorization", "Bearer " + actual)
				.header("Accept", "application/json")
				.GET()
				.build();
		final HttpResponse<String> resp = ClientesHttp.jdk().send(req,
				HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
		if (resp.statusCode() != 200) {
			throw new RneException(describirError(resp.statusCode(), resp.body()), resp.statusCode());
		}
		final Object o = new JSONParser().parse(resp.body());
		final String nuevo = o instanceof JSONObject && ((JSONObject) o).get("data") != null
				? String.valueOf(((JSONObject) o).get("data")).trim() : "";
		if (nuevo.length() < 20) {
			throw new RneException("la renovacion no trajo token", 200);
		}
		//Desde aqui el actual ya no sirve: si no se guarda el nuevo, se pierde el acceso.
		if (!RneDAO.guardarToken(actual, nuevo, vencimientoDe(nuevo), "RENOVACION-AUTOMATICA")) {
			Logger.getLogger("log_file").error("[RNE] la CRC entrego token nuevo pero no se pudo guardar."
					+ " Revisar crm.rne_token: el anterior ya no sirve.");
		}
		Logger.getLogger("log_file").info("[RNE] token renovado; vence " + vencimientoDe(nuevo));
		return (nuevo);
	}

	/** El "exp" del JWT, sin validar la firma (solo se usa para saber cuando renovar). */
	static Timestamp vencimientoDe(final String jwt) {
		try {
			final String[] partes = jwt.split("\\.");
			if (partes.length < 2) {
				return (null);
			}
			final String carga = new String(Base64.getUrlDecoder().decode(partes[1]), StandardCharsets.UTF_8);
			final Object o = new JSONParser().parse(carga);
			if (o instanceof JSONObject && ((JSONObject) o).get("exp") instanceof Number) {
				return (new Timestamp(((Number) ((JSONObject) o).get("exp")).longValue() * 1000L));
			}
		} catch (final Exception e) {
			//no es un JWT legible; se renovara cuando la CRC lo rechace
		}
		return (null);
	}

	// =======================================================================

	/**
	 * La llave como la compara la CRC: el correo en minuscula y sin espacios; el
	 * telefono, solo digitos y los ultimos 10 (se quita el 57 de Colombia).
	 * "" si no sirve.
	 */
	public static String normalizar(final String tipo, final String valor) {
		if (valor == null) {
			return ("");
		}
		if (TIPO_TELEFONO.equals(tipo)) {
			final String digitos = valor.replaceAll("[^0-9]", "");
			if (digitos.length() < 7) {
				return ("");
			}
			return (digitos.length() > 10 ? digitos.substring(digitos.length() - 10) : digitos);
		}
		final String correo = valor.trim().toLowerCase();
		return (correo.indexOf('@') > 0 ? correo : "");
	}
}
