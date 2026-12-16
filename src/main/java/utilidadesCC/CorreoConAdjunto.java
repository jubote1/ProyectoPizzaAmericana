package utilidadesCC;

import java.util.Properties;

import javax.activation.DataHandler;
import javax.mail.BodyPart;
import javax.mail.Message;
import javax.mail.Session;
import javax.mail.Transport;
import javax.mail.internet.InternetAddress;
import javax.mail.internet.MimeBodyPart;
import javax.mail.internet.MimeMessage;
import javax.mail.internet.MimeMultipart;
import javax.mail.util.ByteArrayDataSource;

import capaModeloCC.CorreoElectronico;

/**
 * Manda un correo con UN archivo adjunto que ya esta en memoria.
 *
 * Nacio para la grabacion de una llamada: la Autogestion del POS no le entrega el audio a
 * la tienda, se lo manda por correo a la persona que autorizo con su huella. Asi el audio
 * no queda en el computador de la tienda y el destinatario no lo escoge quien llama al
 * servicio, sino la ficha del empleado.
 *
 * No se metio dentro de ControladorEnvioCorreo a proposito: esa clase es grande, tiene
 * codificacion mezclada y la tocan muchos flujos; un adjunto de 20 MB con reintentos en
 * segundo plano no se parece en nada a lo que ella hace. Lo que si se copio de ella son
 * los tiempos de espera del SMTP, porque sin ellos JavaMail espera indefinidamente.
 */
public final class CorreoConAdjunto {

	/** Espera larga: un adjunto de varios MB no se sube en los 5 segundos de siempre. */
	private static final String MILIS_ESPERA = "60000";

	private CorreoConAdjunto() {
	}

	/**
	 * @param cuenta      credenciales de la cuenta que envia (ver recuperarCorreo)
	 * @param destino     una sola direccion, ya validada por quien llama
	 * @param asunto      asunto del mensaje
	 * @param mensajeHtml cuerpo en HTML
	 * @param adjunto     contenido del archivo
	 * @param nombre      nombre con el que se ve el archivo en el correo
	 * @param tipo        tipo MIME del archivo, por ejemplo audio/wav
	 * @return true si el servidor lo acepto
	 */
	public static boolean enviar(final CorreoElectronico cuenta, final String destino, final String asunto,
			final String mensajeHtml, final byte[] adjunto, final String nombre, final String tipo) {
		if (cuenta == null || cuenta.getCuentaCorreo() == null || cuenta.getCuentaCorreo().trim().length() == 0) {
			System.out.println("CorreoConAdjunto: la cuenta de envio no esta configurada.");
			return false;
		}
		if (!ControladorEnvioCorreo.esDireccionValida(destino)) {
			System.out.println("CorreoConAdjunto: direccion de destino invalida.");
			return false;
		}
		try {
			final Properties p = new Properties();
			p.setProperty("mail.smtp.connectiontimeout", MILIS_ESPERA);
			p.setProperty("mail.smtp.timeout", MILIS_ESPERA);
			p.setProperty("mail.smtp.writetimeout", MILIS_ESPERA);
			p.put("mail.smtp.host", "smtp.gmail.com");
			p.put("mail.smtp.ssl.protocols", "TLSv1.2");
			p.setProperty("mail.smtp.starttls.enable", "true");
			p.setProperty("mail.smtp.port", "587");
			p.setProperty("mail.smtp.user", cuenta.getCuentaCorreo());
			p.setProperty("mail.smtp.auth", "true");

			final Session sesion = Session.getInstance(p, null);

			final BodyPart cuerpo = new MimeBodyPart();
			cuerpo.setContent(mensajeHtml, "text/html; charset=utf-8");

			final MimeBodyPart archivo = new MimeBodyPart();
			archivo.setDataHandler(new DataHandler(new ByteArrayDataSource(adjunto, tipo)));
			archivo.setFileName(nombre);

			final MimeMultipart partes = new MimeMultipart();
			partes.addBodyPart(cuerpo);
			partes.addBodyPart(archivo);

			final MimeMessage mensaje = new MimeMessage(sesion);
			mensaje.setFrom(new InternetAddress(cuenta.getCuentaCorreo()));
			mensaje.addRecipient(Message.RecipientType.TO, new InternetAddress(destino));
			mensaje.setSubject(asunto);
			mensaje.setContent(partes);

			final Transport transporte = sesion.getTransport("smtp");
			transporte.connect(cuenta.getCuentaCorreo(), cuenta.getClaveCorreo());
			transporte.sendMessage(mensaje, mensaje.getAllRecipients());
			transporte.close();
			return true;
		} catch (final Exception e) {
			System.out.println("CorreoConAdjunto: " + e.toString());
			return false;
		}
	}
}
