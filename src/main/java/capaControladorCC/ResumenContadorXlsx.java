package capaControladorCC;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * El "RESUMEN VENTAS <MES> <ANO>.xlsx" que se le entrega al contador: una hoja IMPUESTOS con un cuadro por tienda
 * (base del impuesto, impuesto al consumo y total con impuesto) y el total al final.
 *
 * El xlsx se arma a mano (es un zip de XML) porque el central no tiene libreria de Excel. Lleva las mismas formulas
 * de la hoja que se hacia a mano: base = total / 1,08 e impuesto = base * 0,08.
 */
public final class ResumenContadorXlsx {

	/** Un cuadro de la hoja: el nombre de la tienda como lo conoce el contador y su total con impuesto. */
	public static final class Cuadro {
		final String nombre;
		final double total;

		public Cuadro(final String nombre, final double total) {
			this.nombre = nombre;
			this.total = total;
		}
	}

	private static final int FILAS_POR_CUADRO = 11;

	private ResumenContadorXlsx() {
	}

	/**
	 * @param periodo    por ejemplo "1 Octubre 2026 - 31 Octubre 2026"
	 * @param conTotal   si se escribe la fila TOTAL (no tiene sentido cuando es una sola tienda)
	 */
	public static byte[] generar(final List<Cuadro> cuadros, final String periodo, final boolean conTotal)
			throws IOException {
		final ByteArrayOutputStream bytes = new ByteArrayOutputStream();
		try (ZipOutputStream zip = new ZipOutputStream(bytes)) {
			parte(zip, "[Content_Types].xml", "<Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\">"
					+ "<Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/>"
					+ "<Default Extension=\"xml\" ContentType=\"application/xml\"/>"
					+ "<Override PartName=\"/xl/workbook.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml\"/>"
					+ "<Override PartName=\"/xl/worksheets/sheet1.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml\"/>"
					+ "<Override PartName=\"/xl/styles.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml\"/>"
					+ "</Types>");
			parte(zip, "_rels/.rels", "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">"
					+ "<Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument\" Target=\"xl/workbook.xml\"/>"
					+ "</Relationships>");
			parte(zip, "xl/workbook.xml", "<workbook xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\" "
					+ "xmlns:r=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships\">"
					+ "<sheets><sheet name=\"IMPUESTOS\" sheetId=\"1\" r:id=\"rId1\"/></sheets>"
					+ "<calcPr fullCalcOnLoad=\"1\"/></workbook>");
			parte(zip, "xl/_rels/workbook.xml.rels", "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">"
					+ "<Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet\" Target=\"worksheets/sheet1.xml\"/>"
					+ "<Relationship Id=\"rId2\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles\" Target=\"styles.xml\"/>"
					+ "</Relationships>");
			parte(zip, "xl/styles.xml", estilos());
			parte(zip, "xl/worksheets/sheet1.xml", hoja(cuadros, periodo, conTotal));
		}
		return bytes.toByteArray();
	}

	private static String hoja(final List<Cuadro> cuadros, final String periodo, final boolean conTotal) {
		final StringBuilder sb = new StringBuilder();
		sb.append("<worksheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\">")
				.append("<sheetPr><pageSetUpPr fitToPage=\"1\"/></sheetPr>")
				.append("<cols><col min=\"1\" max=\"1\" width=\"40.89\" customWidth=\"1\"/>")
				.append("<col min=\"2\" max=\"2\" width=\"42.33\" customWidth=\"1\"/>")
				.append("<col min=\"3\" max=\"3\" width=\"22.89\" customWidth=\"1\"/></cols><sheetData>");
		final List<String> totales = new ArrayList<String>();
		double suma = 0;
		int fila = 2;
		for (final Cuadro c : cuadros) {
			final double base = c.total / 1.08;
			fila(sb, fila, texto("A", fila, 1, "Pizza Americana " + c.nombre) + texto("B", fila, 2, "Fecha:"));
			fila(sb, fila + 1, texto("A", fila + 1, 3, "PIZZA AMERICANA SAS") + texto("B", fila + 1, 4, periodo));
			fila(sb, fila + 2, vacia("A", fila + 2, 3) + vacia("B", fila + 2, 4));
			fila(sb, fila + 3, vacia("A", fila + 3, 3) + vacia("B", fila + 3, 4));
			fila(sb, fila + 4, texto("A", fila + 4, 5, "BASE DEL IMPUESTO")
					+ texto("B", fila + 4, 6, "TOTAL IMPUESTO AL CONSUMO"));
			fila(sb, fila + 5, formula("A", fila + 5, 12, "A" + (fila + 8) + "/1.08", base)
					+ formula("B", fila + 5, 11, "A" + (fila + 5) + "*0.08", base * 0.08));
			fila(sb, fila + 6, vacia("A", fila + 6, 3) + vacia("B", fila + 6, 8));
			fila(sb, fila + 7, texto("A", fila + 7, 9, "TOTAL VENTAS CON IMPUESTO AL CONSUMO")
					+ vacia("B", fila + 7, 4));
			fila(sb, fila + 8, "<c r=\"A" + (fila + 8) + "\" s=\"10\"><v>" + numero(c.total) + "</v></c>"
					+ vacia("B", fila + 8, 7));
			totales.add("A" + (fila + 8));
			suma += c.total;
			fila += FILAS_POR_CUADRO;
		}
		if (conTotal && !totales.isEmpty()) {
			fila(sb, fila, texto("B", fila, 13, "TOTAL")
					+ formula("C", fila, 14, "SUM(" + String.join(",", totales) + ")", suma));
		}
		sb.append("</sheetData><pageMargins left=\"0.7\" right=\"0.7\" top=\"0.75\" bottom=\"0.75\" header=\"0.3\" footer=\"0.3\"/>")
				.append("<pageSetup paperSize=\"9\" orientation=\"portrait\" fitToHeight=\"0\"/></worksheet>");
		return sb.toString();
	}

	private static void fila(final StringBuilder sb, final int numero, final String celdas) {
		sb.append("<row r=\"").append(numero).append("\">").append(celdas).append("</row>");
	}

	private static String texto(final String columna, final int fila, final int estilo, final String valor) {
		return "<c r=\"" + columna + fila + "\" s=\"" + estilo + "\" t=\"inlineStr\"><is><t>" + xml(valor)
				+ "</t></is></c>";
	}

	private static String vacia(final String columna, final int fila, final int estilo) {
		return "<c r=\"" + columna + fila + "\" s=\"" + estilo + "\"/>";
	}

	private static String formula(final String columna, final int fila, final int estilo, final String formula,
			final double valor) {
		return "<c r=\"" + columna + fila + "\" s=\"" + estilo + "\"><f>" + formula + "</f><v>" + numero(valor)
				+ "</v></c>";
	}

	private static String numero(final double valor) {
		return java.math.BigDecimal.valueOf(valor).toPlainString();
	}

	private static String xml(final String valor) {
		return valor.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
	}

	/** Los mismos bordes, negritas y relleno amarillo de la hoja original. El indice es el orden de cada xf. */
	private static String estilos() {
		final StringBuilder sb = new StringBuilder();
		sb.append("<styleSheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\">")
				.append("<fonts count=\"2\"><font><sz val=\"11\"/><name val=\"Calibri\"/></font>")
				.append("<font><b/><sz val=\"11\"/><name val=\"Calibri\"/></font></fonts>")
				.append("<fills count=\"3\"><fill><patternFill patternType=\"none\"/></fill>")
				.append("<fill><patternFill patternType=\"gray125\"/></fill>")
				.append("<fill><patternFill patternType=\"solid\"><fgColor rgb=\"FFFFFF00\"/></patternFill></fill></fills>")
				.append("<borders count=\"7\">")
				.append(borde(false, false, false, false))
				.append(borde(true, false, true, false))
				.append(borde(false, true, true, false))
				.append(borde(true, false, false, false))
				.append(borde(false, true, false, false))
				.append(borde(true, false, false, true))
				.append(borde(false, true, false, true))
				.append("</borders>")
				.append("<cellStyleXfs count=\"1\"><xf numFmtId=\"0\" fontId=\"0\" fillId=\"0\" borderId=\"0\"/></cellStyleXfs>")
				.append("<cellXfs count=\"15\">");
		// {formato, fuente, relleno, borde}; el formato 3 es #,##0
		final int[][] xfs = { { 0, 0, 0, 0 }, { 0, 1, 0, 1 }, { 0, 1, 0, 2 }, { 0, 0, 0, 3 }, { 0, 0, 0, 4 },
				{ 0, 1, 0, 3 }, { 0, 1, 0, 4 }, { 0, 0, 0, 6 }, { 3, 0, 0, 4 }, { 0, 1, 2, 3 }, { 3, 0, 2, 5 },
				{ 3, 0, 0, 4 }, { 3, 0, 0, 3 }, { 0, 1, 0, 0 }, { 3, 0, 0, 0 } };
		for (final int[] x : xfs) {
			sb.append("<xf numFmtId=\"").append(x[0]).append("\" fontId=\"").append(x[1]).append("\" fillId=\"")
					.append(x[2]).append("\" borderId=\"").append(x[3])
					.append("\" xfId=\"0\" applyNumberFormat=\"1\" applyFont=\"1\" applyFill=\"1\" applyBorder=\"1\"/>");
		}
		sb.append("</cellXfs></styleSheet>");
		return sb.toString();
	}

	private static String borde(final boolean izquierda, final boolean derecha, final boolean arriba,
			final boolean abajo) {
		return "<border>" + lado("left", izquierda) + lado("right", derecha) + lado("top", arriba)
				+ lado("bottom", abajo) + "<diagonal/></border>";
	}

	private static String lado(final String nombre, final boolean conLinea) {
		return conLinea ? "<" + nombre + " style=\"medium\"/>" : "<" + nombre + "/>";
	}

	private static void parte(final ZipOutputStream zip, final String nombre, final String contenido)
			throws IOException {
		zip.putNextEntry(new ZipEntry(nombre));
		zip.write(("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>" + contenido)
				.getBytes(StandardCharsets.UTF_8));
		zip.closeEntry();
	}
}
