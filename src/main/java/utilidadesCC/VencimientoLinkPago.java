package utilidadesCC;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.TimeZone;

import capaDAOCC.PedidoDAO;

/**
 * Hasta cuando puede pagarse el link de Wompi de un pedido.
 *
 * Antes el link vencia SIEMPRE "manana a las 23:00 UTC", o sea hasta las 6 de
 * la tarde del dia siguiente. Pero el pedido se cancela por no pago a los
 * WOMPIMINUTOSCANCELA minutos (50 hoy). Entre esos dos momentos quedaban unas
 * 22 horas en las que el cliente podia pagar un pedido que ya no existia: eso
 * es la PQRS 6031 -"la empresa explico que pago tarde"- y en el trimestre
 * oct-dic de 2026 fueron 4 pedidos por $182.800 cobrados sin entregar.
 *
 * El vencimiento se amarra entonces al momento de la cancelacion, PERO solo
 * para los pedidos que de verdad se cancelan. Eso ultimo no es un detalle: la
 * consulta que cancela (ConsultarPagosVirtualSinPagarEspecial, en Servicios)
 * termina en
 *
 *     and a.origen NOT IN ('APP','TK') and a.programado != 'S'
 *
 * asi que los programados y los de origen APP y TK NO se cancelan nunca por no
 * pago, y su link tiene que seguir vivo. No son pocos: de los pagos virtuales
 * del trimestre, 4.565 de 10.056 -el 45%- estan por fuera de la cancelacion
 * (3.930 TK, 365 APP y 270 programados). Vencerles el link a los 50 minutos
 * habria sido romper casi la mitad del pago virtual.
 *
 * No se le suma margen a proposito. El proceso que cancela corre por tanda, asi
 * que la cancelacion ocurre en el minuto 50 o un poco despues; dejando el
 * vencimiento en el minuto 50 exacto, el link muere ANTES que el pedido y nunca
 * al reves. De los dos errores posibles -decirle "el link vencio" a alguien que
 * todavia tenia unos minutos, o cobrarle un pedido que ya se cancelo- el
 * primero se arregla con un link nuevo y el segundo con una devolucion.
 */
public final class VencimientoLinkPago {

	/** El formato que acepta Wompi: ISO 8601 en UTC. */
	private static final String FORMATO = "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'";

	private VencimientoLinkPago() {
		super();
	}

	/**
	 * Hasta cuando puede pagarse el link del pedido, listo para el JSON de Wompi.
	 *
	 * @param idPedido el pedido del central (el mismo que viaja como sku).
	 */
	public static String calcular(final int idPedido) {
		try {
			if (PedidoDAO.seCancelaPorNoPago(idPedido)) {
				final Calendar hasta = Calendar.getInstance();
				hasta.add(Calendar.MINUTE, TiemposPagoVirtual.minutosCancela());
				return (enUTC(hasta.getTime()));
			}
		} catch (final Exception e) {
			//Si no se pudo averiguar, se deja el vencimiento largo de siempre. Es
			//peor dejar a un cliente con un link muerto que correr el riesgo de un
			//cobro tardio, que ademas se puede devolver.
			System.out.println("VencimientoLinkPago: no se pudo resolver el pedido " + idPedido + ", " + e);
		}
		return (largo());
	}

	/**
	 * El vencimiento que se uso siempre: manana a las 23:00 UTC.
	 *
	 * Es el que llevan los pedidos que no se cancelan por no pago.
	 */
	private static String largo() {
		final Calendar manana = Calendar.getInstance();
		manana.add(Calendar.DAY_OF_YEAR, 1);
		final SimpleDateFormat soloFecha = new SimpleDateFormat("yyyy-MM-dd");
		return (soloFecha.format(manana.getTime()) + "T23:00:00.000Z");
	}

	private static String enUTC(final Date fecha) {
		//La Z del formato dice UTC, asi que la hora tiene que ir en UTC de verdad.
		//Con la zona horaria por defecto el link venceria cinco horas tarde.
		final SimpleDateFormat formato = new SimpleDateFormat(FORMATO);
		formato.setTimeZone(TimeZone.getTimeZone("UTC"));
		return (formato.format(fecha));
	}
}
