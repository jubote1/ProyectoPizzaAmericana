package capaServicioCC;

import java.io.IOException;
import java.io.PrintWriter;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import capaControladorCC.FacturacionElectronicaCtrl;

/**
 * Servicio de consulta de Facturacion electronica: invoca FacturacionElectronicaCtrl.csv,
 * FacturacionElectronicaCtrl.consultar.
 *
 * Ruta: /ProyectoPizzaAmericana/ConsultarFacturacionElectronica   Metodos: GET, POST (doPost delega en doGet).
 * Tipo: Consulta.  Acceso: Sin validacion propia.
 * Recibe (query/form): mes (string), dia (corte opcional), formato (string: csv, contador o vacio), idtienda y
 * fuente=dian (solo con contador).
 * Con formato=contador devuelve el .xlsx del resumen que se le entrega al contador.
 * Devuelve: text/csv; charset=UTF-8; claves: base, cantidad, dias_con_datos, dias_del_mes, error,
 * factura, factura_de_otro_mes, facturas, facturas_no_aceptadas, fecha, fecha_factura, hora, ....
 * Lee: factura_electronica_generada, nota_credito_electronica_generada, pedido, replica_log,
 * tienda.
 *
 * Documentacion detallada: "Catalogo de servicios del central" (carpeta INVENTARIO SERVICIOS), ficha ConsultarFacturacionElectronica.
 * Estado de esta descripcion: verificada a mano el 2026-10-23 leyendo servlet, controlador y DAO.
 */
@WebServlet("/ConsultarFacturacionElectronica")
public class ConsultarFacturacionElectronica extends HttpServlet {
	private static final long serialVersionUID = 1L;

	protected void doGet(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {
		response.addHeader("Access-Control-Allow-Origin", "*");
		final String mes = request.getParameter("mes");
		// Corte opcional: hasta que dia del mes. 0 es el mes completo.
		final String corte = request.getParameter("dia");
		final int dia = corte != null && corte.matches("^[0-9]{1,2}$") ? Integer.parseInt(corte) : 0;
		if ("csv".equalsIgnoreCase(request.getParameter("formato"))) {
			response.setContentType("text/csv; charset=UTF-8");
			response.setHeader("Content-Disposition", "attachment; filename=\"facturacion_"
					+ (mes != null && mes.matches("^[0-9]{4}-[0-9]{2}$") ? mes : "mes") + ".csv\"");
			final PrintWriter out = response.getWriter();
			// La marca de orden de bytes para que Excel respete los acentos.
			out.write('﻿');
			out.write(FacturacionElectronicaCtrl.csv(mes, dia));
			return;
		}
		if ("contador".equalsIgnoreCase(request.getParameter("formato"))) {
			final String tienda = request.getParameter("idtienda");
			final int idTienda = tienda != null && tienda.matches("^[0-9]{1,4}$") ? Integer.parseInt(tienda) : 0;
			final byte[] excel = FacturacionElectronicaCtrl.resumenContador(mes, idTienda,
					"dian".equalsIgnoreCase(request.getParameter("fuente")), dia);
			if (excel == null) {
				response.setStatus(HttpServletResponse.SC_NOT_FOUND);
				response.setContentType("text/plain; charset=UTF-8");
				response.getWriter().write("No hay facturas para exportar en ese mes, o no se pudo consultar el datamart.");
				return;
			}
			response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
			response.setHeader("Content-Disposition", "attachment; filename=\""
					+ FacturacionElectronicaCtrl.nombreResumenContador(mes, idTienda, dia) + ".xlsx\"");
			response.setContentLength(excel.length);
			response.getOutputStream().write(excel);
			return;
		}
		response.setContentType("application/json; charset=UTF-8");
		final PrintWriter out = response.getWriter();
		out.write(FacturacionElectronicaCtrl.consultar(mes, dia));
	}

	protected void doPost(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {
		doGet(request, response);
	}
}
