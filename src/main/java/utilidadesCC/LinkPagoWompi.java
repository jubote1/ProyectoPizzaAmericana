package utilidadesCC;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;

import org.apache.http.HttpResponse;
import org.apache.http.client.methods.HttpPatch;
import org.apache.http.entity.ByteArrayEntity;
import org.apache.http.impl.client.CloseableHttpClient;
import org.apache.http.util.EntityUtils;

import capaDAOCC.ParametrosDAO;
import capaDAOCC.PedidoDAO;

/**
 * Cerrarle el link de pago a un pedido que ya no existe.
 *
 * Por que hace falta, si el link ya vence a los 50 minutos: porque el
 * vencimiento NO SE VE POR NINGUNA PARTE. Probado el 12-dic-2026 contra Wompi:
 * un link vencido la noche anterior, uno vencido hacia diez dias y uno creado
 * ya vencido a proposito abren los tres la pantalla de medios de pago como si
 * nada, y el API los sigue reportando "active": true. Lo unico que dice la
 * documentacion es que despues de expires_at no se aceptan transacciones
 * nuevas, y eso no se pudo comprobar de primera mano porque el comercio de
 * sandbox esta inactivo. Desactivar el link si es un estado de verdad, que se
 * puede leer y verificar despues.
 *
 * Se desactivan TODOS los links del pedido, no el ultimo: el aviso de los 20
 * minutos no reenvia el link sino que lo vuelve a crear, asi que un pedido
 * cancelado puede dejar dos, tres o cinco links sueltos. El 11-dic-2026 hubo
 * 215 links para 153 pedidos.
 *
 * LO QUE ESTO NO TAPA, y conviene no olvidarlo: una transaccion que YA se creo
 * puede pasar de DECLINED a APPROVED dias despues. El pedido 2416211 del 16-nov
 * se declino a los nueve minutos, se cancelo a los cincuenta, y la MISMA
 * transaccion se aprobo dos dias mas tarde; el central le estampo la fecha de
 * pago a un pedido cancelado y nadie se entero. Desactivar el link no lo evita,
 * porque la transaccion ya existia. Eso necesita un aviso aparte.
 */
public final class LinkPagoWompi {

	private LinkPagoWompi() {
		super();
	}

	/**
	 * Desactiva todos los links de pago del pedido. Devuelve cuantos quedaron
	 * desactivados, para poder decirlo en el reporte.
	 */
	public static int desactivarLinksDelPedido(final int idPedido) {
		int desactivados = 0;
		try {
			final ArrayList<String> links = PedidoDAO.consultarLinksPedido(idPedido);
			for (int i = 0; i < links.size(); i++) {
				if (desactivar(links.get(i), idPedido)) {
					desactivados++;
				}
			}
		} catch (final Throwable t) {
			//Esto corre dentro de la cancelacion del pedido. Si Wompi no contesta o
			//algo falla, la cancelacion tiene que seguir su curso igual: el cliente
			//necesita su mensaje y el pedido necesita quedar cancelado.
			System.out.println("WOMPIDESACTIVA|pedido " + idPedido + "|error|" + t);
		}
		return (desactivados);
	}

	/**
	 * PATCH {endpoint}payment_links/{id} con {"active": false}.
	 *
	 * Es PATCH y no otra cosa: probado en sandbox, PUT y DELETE no hacen nada.
	 */
	private static boolean desactivar(final String idLink, final int idPedido) {
		//El datafono virtual no cuelga de un pedido y no se toca nunca.
		if (idLink == null || idLink.trim().length() == 0 || idLink.startsWith("VPOS_")) {
			return (false);
		}
		int codigo = 0;
		try {
			final String ambiente = ParametrosDAO.retornarValorAlfanumerico("WOMPIAMBIENTE");
			final boolean produccion = !"C".equals(ambiente);
			final String token = ParametrosDAO
					.retornarValorAlfanumerico(produccion ? "WOMPIPRODUCCIONPRI" : "WOMPISANDBOXPRI");
			final String endPoint = ParametrosDAO
					.retornarValorAlfanumerico(produccion ? "WOMPIENDPOINTP" : "WOMPIENDPOINTC");
			if (token == null || token.length() == 0 || endPoint == null || endPoint.length() == 0) {
				System.out.println("WOMPIDESACTIVA|pedido " + idPedido + "|" + idLink + "|sin parametros");
				return (false);
			}
			final CloseableHttpClient cliente = ClientesHttp.apache();
			final HttpPatch peticion = new HttpPatch(endPoint + "payment_links/" + idLink);
			peticion.setHeader("Authorization", "Bearer " + token);
			peticion.setHeader("Accept", "application/json");
			peticion.setHeader("Content-Type", "application/json");
			peticion.setEntity(new ByteArrayEntity("{\"active\": false}".getBytes(StandardCharsets.UTF_8)));
			final HttpResponse respuesta = cliente.execute(peticion);
			codigo = respuesta.getStatusLine().getStatusCode();
			EntityUtils.consumeQuietly(respuesta.getEntity());
		} catch (final Throwable t) {
			System.out.println("WOMPIDESACTIVA|pedido " + idPedido + "|" + idLink + "|error|" + t);
			return (false);
		}
		//Se registra siempre, salga bien o mal: es la unica forma de saber despues
		//si de verdad se cerraron los links de un pedido cancelado.
		final boolean ok = (codigo == 200 || codigo == 201);
		System.out.println("WOMPIDESACTIVA|" + new java.sql.Timestamp(System.currentTimeMillis()) + "|pedido "
				+ idPedido + "|" + idLink + "|http " + codigo + "|" + (ok ? "desactivado" : "NO"));
		return (ok);
	}
}
