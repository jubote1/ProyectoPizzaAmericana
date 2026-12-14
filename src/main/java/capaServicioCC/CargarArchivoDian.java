package capaServicioCC;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;

import javax.servlet.ServletException;
import javax.servlet.annotation.MultipartConfig;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import javax.servlet.http.Part;

import capaControladorCC.FacturacionErroresCtrl;
import capaModeloCC.Usuario;

/**
 * Recibe el Excel que se descarga de la DIAN y lo deja cargado para cruzarlo con la facturacion del sistema.
 *
 * Ruta: /ProyectoPizzaAmericana/CargarArchivoDian   Metodo: POST multipart, campo "archivo".
 * Acceso: exige sesion.  Escribe: datamart.dian_documento.
 */
@WebServlet("/CargarArchivoDian")
@MultipartConfig(maxFileSize = 30L * 1024 * 1024, maxRequestSize = 31L * 1024 * 1024, fileSizeThreshold = 1024 * 1024)
public class CargarArchivoDian extends HttpServlet {
	private static final long serialVersionUID = 1L;

	protected void doPost(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {
		response.setContentType("application/json; charset=UTF-8");
		final HttpSession sesion = request.getSession(false);
		final Object usuario = sesion == null ? null : sesion.getAttribute("usuario");
		if (!(usuario instanceof Usuario)) {
			response.getWriter().write("{\"error\":\"La sesion vencio: vuelva a ingresar.\"}");
			return;
		}
		File temporal = null;
		try {
			final Part parte = request.getPart("archivo");
			if (parte == null || parte.getSize() == 0) {
				response.getWriter().write("{\"error\":\"Elija el archivo de la DIAN.\"}");
				return;
			}
			temporal = File.createTempFile("dian", ".xlsx");
			try (InputStream in = parte.getInputStream()) {
				Files.copy(in, temporal.toPath(), StandardCopyOption.REPLACE_EXISTING);
			}
			response.getWriter().write(
					FacturacionErroresCtrl.cargarArchivoDian(temporal, ((Usuario) usuario).getNombreUsuario()));
		} catch (final IllegalStateException e) {
			response.getWriter().write("{\"error\":\"El archivo pesa mas de 30 MB: descargue un solo mes.\"}");
		} finally {
			if (temporal != null) {
				temporal.delete();
			}
		}
	}
}
