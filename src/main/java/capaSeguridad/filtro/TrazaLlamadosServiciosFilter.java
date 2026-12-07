package capaSeguridad.filtro;

import java.io.IOException;

import javax.servlet.Filter;
import javax.servlet.FilterChain;
import javax.servlet.FilterConfig;
import javax.servlet.ServletException;
import javax.servlet.ServletRequest;
import javax.servlet.ServletResponse;
import javax.servlet.annotation.WebFilter;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;

import capaDAOCC.ParametrosDAO;
import capaModeloCC.Usuario;

/**
 * Anota QUIEN llama a cada servicio del central, para poder cerrarlos despues sin romper a
 * nadie.
 *
 * POR QUE EXISTE
 *
 * De los 275 servlets de capaServicioCC, solo unos 20 miran la sesion. Hay que cerrarlos,
 * pero cerrar a ciegas rompe cosas: el 2026-12-06, al cerrar GetParametro, hubo que revisar a
 * mano las trece pantallas que lo llamaban para saber que ninguna se caia. Leer el codigo
 * sirve para lo que esta EN el repositorio; no ve al POS, a una integracion, a un script de
 * alguien ni a una pantalla vieja que quedo por ahi.
 *
 * Este filtro responde esa pregunta con datos: por cada llamada anota el servicio, de que
 * pagina venia (Referer), desde que IP, y si traia sesion y de quien. Con unos dias de eso se
 * puede cerrar cada servicio sabiendo a quien se le avisa primero.
 *
 * LO QUE NO HACE, A PROPOSITO
 *
 * - **No cambia el comportamiento de nada.** Anota y deja pasar. Si el filtro falla, el
 *   `catch` se traga el error y la peticion sigue: una traza jamas puede tumbar una venta.
 * - **No escribe los VALORES de los parametros**, solo sus nombres. En esas URLs viajan
 *   telefonos, correos y codigos; el log no es lugar para eso. Es la misma leccion del
 *   println que dejaba las claves de Wompi en el log de Tomcat.
 * - **No toca la base de datos por peticion.** Escribe una linea al log de Tomcat y ya. Un
 *   INSERT por llamada, en un dia de volumen, es justo lo que no se puede arriesgar.
 * - **No anota archivos estaticos** (.js, .css, imagenes), que son la mayoria del trafico y
 *   no interesan para esto.
 *
 * COMO SE PRENDE Y SE APAGA
 *
 * Parametro `TRAZASERVICIOS` en `general.parametros`: 1 prende, 0 o ausente apaga. Se relee
 * cada 60 segundos, asi que se apaga sin desplegar nada y sin reiniciar Tomcat. Arranca
 * APAGADO: prenderlo es una decision, no un efecto secundario del despliegue.
 *
 * COMO SE LEE DESPUES
 *
 *   grep "TRAZASVC" catalina.out | awk -F'|' '{print $2, $4}' | sort | uniq -c | sort -rn
 *
 * Eso da, por servicio, de que paginas lo llaman y cuantas veces.
 *
 * Estado de esta descripcion: escrita junto con el filtro el 2026-12-06.
 */
@WebFilter("/*")
public class TrazaLlamadosServiciosFilter implements Filter {

	/** Cada cuanto se vuelve a mirar si sigue prendido. */
	private static final long MILIS_REFRESCO = 60000L;

	private static volatile boolean prendido = false;
	private static volatile long ultimaRevision = 0L;

	public void init(final FilterConfig config) throws ServletException {
	}

	public void destroy() {
	}

	public void doFilter(final ServletRequest request, final ServletResponse response, final FilterChain chain)
			throws IOException, ServletException {
		//TODO lo del filtro va dentro de un try: pase lo que pase, la peticion sigue.
		try {
			if (estaPrendido() && request instanceof HttpServletRequest) {
				anotar((HttpServletRequest) request);
			}
		} catch (final Throwable t) {
			//Ni siquiera se escribe el error: si el log esta fallando, insistir empeora.
		}
		chain.doFilter(request, response);
	}

	/**
	 * Lee el interruptor como mucho una vez por minuto. Sin esta cache seria una consulta a la
	 * base POR CADA peticion, que es exactamente el costo que este filtro no puede tener.
	 */
	private boolean estaPrendido() {
		final long ahora = System.currentTimeMillis();
		if (ahora - ultimaRevision > MILIS_REFRESCO) {
			ultimaRevision = ahora;
			try {
				prendido = ParametrosDAO.retornarValorNumerico("TRAZASERVICIOS") == 1;
			} catch (final Throwable t) {
				prendido = false;
			}
		}
		return prendido;
	}

	private void anotar(final HttpServletRequest req) {
		final String ruta = req.getRequestURI() == null ? "" : req.getRequestURI();
		if (esEstatico(ruta)) {
			return;
		}

		//De donde venia: esto es lo que de verdad se quiere saber. El Referer dice la PANTALLA
		//que hizo la llamada; un llamador que no es un navegador no lo manda, y ese vacio ya
		//es informacion: es alguien llamando por fuera de las pantallas.
		String origen = req.getHeader("Referer");
		if (origen == null || origen.trim().length() == 0) {
			origen = "(sin referer)";
		} else {
			final int corte = origen.indexOf('?');
			if (corte > 0) {
				//Se corta la query: ahi viajan telefonos y codigos.
				origen = origen.substring(0, corte);
			}
		}

		String quien = "(sin sesion)";
		final HttpSession sesion = req.getSession(false);
		if (sesion != null) {
			final Object u = sesion.getAttribute("usuario");
			quien = (u instanceof Usuario) ? ("sesion:" + ((Usuario) u).getNombreUsuario()) : "(sesion sin usuario)";
		}

		//Solo los NOMBRES de los parametros, nunca los valores, y SOLO los que vienen en la
		//URL.
		//
		//OJO, esto es importante: aqui NO se llama a getParameterNames(). En un POST con
		//cuerpo codificado como formulario, esa llamada hace que el contenedor LEA el cuerpo
		//para armar los parametros, y los servicios que leen el cuerpo ellos mismos se quedan
		//sin nada. ObtenerRespuestaWompi es uno de esos: lee el JSON que manda Wompi
		//directamente del cuerpo. Un filtro de traza que deje de registrar pagos seria mucho
		//peor que no tener traza.
		//
		//Leyendo la query string a mano nunca se toca el cuerpo, pase lo que pase.
		final StringBuilder nombres = new StringBuilder();
		try {
			final String query = req.getQueryString();
			if (query != null) {
				final String[] partes = query.split("&");
				for (int i = 0; i < partes.length; i++) {
					final int igual = partes[i].indexOf('=');
					final String nombre = igual >= 0 ? partes[i].substring(0, igual) : partes[i];
					if (nombre.length() == 0) {
						continue;
					}
					if (nombres.length() > 0) {
						nombres.append(",");
					}
					nombres.append(nombre);
					if (nombres.length() > 160) {
						nombres.append("...");
						break;
					}
				}
			}
		} catch (final Throwable t) {
			nombres.setLength(0);
		}

		//De donde viene DE VERDAD.
		//
		//getRemoteAddr() por si solo no sirve aqui: el central esta detras de un proxy, asi
		//que TODAS las peticiones llegan con la misma direccion. Comprobado el 2026-12-06: una
		//llamada hecha desde 172.19.0.196 quedo anotada como 172.19.0.254, igual que las del
		//navegador de otra maquina. Con eso, la columna de IP no distingue a nadie.
		//
		//El proxy pone al cliente real en X-Forwarded-For (el primero de la lista; los
		//siguientes son otros saltos). Si no viene el encabezado, se usa lo que haya.
		String origenIp = req.getHeader("X-Forwarded-For");
		if (origenIp != null && origenIp.trim().length() > 0) {
			final int coma = origenIp.indexOf(',');
			if (coma > 0) {
				origenIp = origenIp.substring(0, coma);
			}
			origenIp = origenIp.trim() + " (via " + req.getRemoteAddr() + ")";
		} else {
			origenIp = req.getRemoteAddr();
		}

		//La fecha va al FINAL, para no mover las columnas que ya se leen con awk (2 = ruta, 4 = origen).
		//catalina.out no trae hora en estas lineas y sin ella no se puede mirar "los ultimos 5 dias" ni
		//separar un fin de semana de un dia de semana, que es justo cuando mas llaman los puntos de venta.
		System.out.println("TRAZASVC|" + ruta + "|" + req.getMethod() + "|" + origen + "|" + quien + "|"
				+ origenIp + "|" + nombres + "|" + new java.sql.Timestamp(System.currentTimeMillis()));
	}

	/** Lo que no interesa: es la mayoria del trafico y no dice nada de quien usa que servicio. */
	private boolean esEstatico(final String ruta) {
		final String r = ruta.toLowerCase();
		//Los .mp3 y .json se agregaron despues de ver el log del 6-dic: el sonido de la
		//campanita y tiendas.json salian en cada pantalla y solo hacian ruido.
		return r.endsWith(".js") || r.endsWith(".css") || r.endsWith(".png") || r.endsWith(".jpg")
				|| r.endsWith(".jpeg") || r.endsWith(".gif") || r.endsWith(".ico") || r.endsWith(".svg")
				|| r.endsWith(".woff") || r.endsWith(".woff2") || r.endsWith(".ttf") || r.endsWith(".map")
				|| r.endsWith(".html") || r.endsWith(".htm") || r.endsWith(".mp3") || r.endsWith(".wav")
				|| r.endsWith(".json");
	}
}
