package capaControladorCC;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.security.MessageDigest;
import java.security.cert.CertificateException;
import java.security.cert.X509Certificate;

import javax.net.ssl.HostnameVerifier;
import javax.net.ssl.HttpsURLConnection;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLSession;
import javax.net.ssl.TrustManager;
import javax.net.ssl.X509TrustManager;

import org.json.simple.JSONObject;
import org.json.simple.parser.JSONParser;

import capaDAOCC.ParametrosDAO;

/**
 * Le pregunta a la central telefonica (Issabel) por las llamadas de un numero y trae la
 * grabacion. Habla con el script scripts_servidor/issabel/pa_llamadas.php, que se instala
 * en la central y es de solo lectura.
 *
 * Parametros en general.parametros (valortexto):
 *   CENTRALTELEFONICAURL     https://<central>/pa_llamadas/index.php
 *   CENTRALTELEFONICATOKEN   la misma clave que esta en /etc/pa_llamadas.conf (secreto)
 *   CENTRALTELEFONICAHUELLA  SHA-256 del certificado de la central, en hexadecimal
 *
 * La central usa un certificado hecho por ella misma, que ninguna autoridad respalda. En vez
 * de apagar la verificacion se FIJA ese certificado por su huella, y solo para esta conexion.
 */
public class CentralTelefonicaCtrl {

	private static final String P_URL = "CENTRALTELEFONICAURL";
	private static final String P_TOKEN = "CENTRALTELEFONICATOKEN";
	private static final String P_HUELLA = "CENTRALTELEFONICAHUELLA";

	private static final int ESPERA_CONEXION = 5000;
	private static final int ESPERA_LECTURA = 25000;
	/** Una llamada de 30 minutos en PCM de 8 kHz pesa unos 29 MB. */
	private static final int TOPE_BYTES = 40 * 1024 * 1024;

	private static String parametro(final String nombre) {
		final String v = ParametrosDAO.retornarValorAlfanumerico(nombre);
		return v == null ? "" : v.trim();
	}

	public static boolean configurada() {
		return parametro(P_URL).length() > 0 && parametro(P_TOKEN).length() > 0;
	}

	/** {llamadas:[...]} tal como lo entrega la central. Lanza excepcion si no contesta. */
	public static JSONObject llamadas(final String telefono, final String fecha) throws Exception {
		final byte[] cuerpo = pedir("accion=listar&telefono=" + URLEncoder.encode(telefono, "UTF-8") + "&fecha="
				+ URLEncoder.encode(fecha, "UTF-8"));
		return (JSONObject) new JSONParser().parse(new String(cuerpo, "UTF-8"));
	}

	/** La grabacion en WAV. */
	public static byte[] audio(final String telefono, final String fecha, final String id) throws Exception {
		return pedir("accion=audio&telefono=" + URLEncoder.encode(telefono, "UTF-8") + "&fecha="
				+ URLEncoder.encode(fecha, "UTF-8") + "&id=" + URLEncoder.encode(id, "UTF-8"));
	}

	private static byte[] pedir(final String consulta) throws Exception {
		final HttpURLConnection con = (HttpURLConnection) new URL(parametro(P_URL) + "?" + consulta).openConnection();
		if (con instanceof HttpsURLConnection) {
			final String huella = parametro(P_HUELLA).replaceAll("[^0-9a-fA-F]", "").toLowerCase();
			if (huella.length() > 0) {
				fijarCertificado((HttpsURLConnection) con, huella);
			}
		}
		con.setConnectTimeout(ESPERA_CONEXION);
		con.setReadTimeout(ESPERA_LECTURA);
		con.setInstanceFollowRedirects(false);
		con.setRequestProperty("X-PA-Token", parametro(P_TOKEN));
		try {
			final int codigo = con.getResponseCode();
			if (codigo != 200) {
				throw new IOException("La central telefonica respondio HTTP " + codigo);
			}
			final InputStream in = con.getInputStream();
			try {
				final ByteArrayOutputStream salida = new ByteArrayOutputStream();
				final byte[] bloque = new byte[16384];
				int n;
				while ((n = in.read(bloque)) > 0) {
					salida.write(bloque, 0, n);
					if (salida.size() > TOPE_BYTES) {
						throw new IOException("La grabacion es demasiado grande");
					}
				}
				return salida.toByteArray();
			} finally {
				in.close();
			}
		} finally {
			con.disconnect();
		}
	}

	private static void fijarCertificado(final HttpsURLConnection con, final String huella) throws Exception {
		final X509TrustManager soloEste = new X509TrustManager() {
			public void checkClientTrusted(final X509Certificate[] cadena, final String tipo)
					throws CertificateException {
				throw new CertificateException("No aplica");
			}

			public void checkServerTrusted(final X509Certificate[] cadena, final String tipo)
					throws CertificateException {
				try {
					final byte[] resumen = MessageDigest.getInstance("SHA-256").digest(cadena[0].getEncoded());
					final StringBuilder hex = new StringBuilder();
					for (final byte b : resumen) {
						hex.append(String.format("%02x", Integer.valueOf(b & 0xff)));
					}
					if (!huella.equals(hex.toString())) {
						throw new CertificateException("El certificado de la central telefonica cambio");
					}
				} catch (final java.security.NoSuchAlgorithmException e) {
					throw new CertificateException(e);
				}
			}

			public X509Certificate[] getAcceptedIssuers() {
				return new X509Certificate[0];
			}
		};
		final SSLContext contexto = SSLContext.getInstance("TLS");
		contexto.init(null, new TrustManager[] { soloEste }, null);
		con.setSSLSocketFactory(contexto.getSocketFactory());
		// El certificado dice "issabel.local" y se entra por IP: la identidad la da la huella.
		con.setHostnameVerifier(new HostnameVerifier() {
			public boolean verify(final String host, final SSLSession sesion) {
				return true;
			}
		});
	}
}
