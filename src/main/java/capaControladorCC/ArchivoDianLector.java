package capaControladorCC;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

import javax.xml.stream.XMLInputFactory;
import javax.xml.stream.XMLStreamConstants;
import javax.xml.stream.XMLStreamException;
import javax.xml.stream.XMLStreamReader;

/**
 * Lee el .xlsx que se descarga de la DIAN (reporte de documentos).
 *
 * Se lee en flujo, sin libreria de Excel: el archivo de un mes pasa de 30 MB de XML. De cada fila solo se saca lo que
 * sirve para cruzar (tipo, CUFE, prefijo, folio, fecha y total): los nombres y NIT de los clientes no se leen.
 */
public final class ArchivoDianLector {

	/** Un documento EMITIDO por la empresa. */
	public static final class Documento {
		public String cufe = "";
		/** FE o NC. */
		public String tipo = "";
		public String prefijo = "";
		public String folio = "";
		/** yyyy-MM-dd */
		public String fecha = "";
		public double total;
	}

	private ArchivoDianLector() {
	}

	public static List<Documento> leer(final File archivo) throws IOException, XMLStreamException {
		try (ZipFile zip = new ZipFile(archivo)) {
			final List<String> compartidos = textosCompartidos(zip);
			final ZipEntry hoja = primeraHoja(zip);
			if (hoja == null) {
				throw new IOException("El archivo no es un Excel (.xlsx) de la DIAN.");
			}
			try (InputStream in = zip.getInputStream(hoja)) {
				return filas(in, compartidos);
			}
		}
	}

	private static ZipEntry primeraHoja(final ZipFile zip) {
		final ZipEntry uno = zip.getEntry("xl/worksheets/sheet1.xml");
		if (uno != null) {
			return uno;
		}
		for (final Enumeration<? extends ZipEntry> e = zip.entries(); e.hasMoreElements();) {
			final ZipEntry z = e.nextElement();
			if (z.getName().startsWith("xl/worksheets/") && z.getName().endsWith(".xml")) {
				return z;
			}
		}
		return null;
	}

	private static XMLStreamReader lector(final InputStream in) throws XMLStreamException {
		final XMLInputFactory fabrica = XMLInputFactory.newInstance();
		// El archivo viene de fuera: sin DTD ni entidades externas.
		fabrica.setProperty(XMLInputFactory.SUPPORT_DTD, Boolean.FALSE);
		fabrica.setProperty(XMLInputFactory.IS_SUPPORTING_EXTERNAL_ENTITIES, Boolean.FALSE);
		return fabrica.createXMLStreamReader(in);
	}

	private static List<String> textosCompartidos(final ZipFile zip) throws IOException, XMLStreamException {
		final List<String> textos = new ArrayList<String>();
		final ZipEntry entrada = zip.getEntry("xl/sharedStrings.xml");
		if (entrada == null) {
			return textos;
		}
		try (InputStream in = zip.getInputStream(entrada)) {
			final XMLStreamReader x = lector(in);
			StringBuilder actual = null;
			while (x.hasNext()) {
				final int evento = x.next();
				if (evento == XMLStreamConstants.START_ELEMENT) {
					if ("si".equals(x.getLocalName())) {
						actual = new StringBuilder();
					} else if ("t".equals(x.getLocalName()) && actual != null) {
						actual.append(x.getElementText());
					}
				} else if (evento == XMLStreamConstants.END_ELEMENT && "si".equals(x.getLocalName())) {
					textos.add(actual == null ? "" : actual.toString());
					actual = null;
				}
			}
		}
		return textos;
	}

	private static List<Documento> filas(final InputStream in, final List<String> compartidos)
			throws XMLStreamException, IOException {
		final List<Documento> documentos = new ArrayList<Documento>();
		final XMLStreamReader x = lector(in);
		Map<String, String> titulos = null; // titulo -> columna
		Map<String, String> fila = new HashMap<String, String>();
		String columna = null;
		String tipoCelda = null;
		while (x.hasNext()) {
			final int evento = x.next();
			if (evento == XMLStreamConstants.START_ELEMENT) {
				final String nombre = x.getLocalName();
				if ("row".equals(nombre)) {
					fila = new HashMap<String, String>();
				} else if ("c".equals(nombre)) {
					final String ref = x.getAttributeValue(null, "r");
					columna = ref == null ? null : ref.replaceAll("[0-9]", "");
					tipoCelda = x.getAttributeValue(null, "t");
				} else if (("v".equals(nombre) || "t".equals(nombre)) && columna != null) {
					String valor = x.getElementText();
					if ("s".equals(tipoCelda) && "v".equals(nombre)) {
						valor = compartidos.get(Integer.parseInt(valor.trim()));
					}
					fila.put(columna, valor);
				}
			} else if (evento == XMLStreamConstants.END_ELEMENT && "row".equals(x.getLocalName())) {
				if (titulos == null) {
					titulos = new HashMap<String, String>();
					for (final Map.Entry<String, String> celda : fila.entrySet()) {
						titulos.put(celda.getValue().trim(), celda.getKey());
					}
					for (final String t : new String[] { "Tipo de documento", "CUFE/CUDE", "Folio", "Prefijo",
							"Fecha Emisi\u00f3n", "Total", "Grupo" }) {
						if (!titulos.containsKey(t)) {
							throw new IOException("Al archivo le falta la columna \"" + t
									+ "\". Debe ser el reporte de documentos que se descarga de la DIAN.");
						}
					}
				} else {
					final Documento d = documento(fila, titulos);
					if (d != null) {
						documentos.add(d);
					}
				}
			}
		}
		return documentos;
	}

	private static Documento documento(final Map<String, String> fila, final Map<String, String> titulos) {
		if (!"Emitido".equalsIgnoreCase(valor(fila, titulos, "Grupo"))) {
			return null;
		}
		final String tipo = valor(fila, titulos, "Tipo de documento").toLowerCase();
		final Documento d = new Documento();
		if (tipo.startsWith("factura")) {
			d.tipo = "FE";
		} else if (tipo.startsWith("nota de cr")) {
			d.tipo = "NC";
		} else {
			return null;
		}
		d.cufe = valor(fila, titulos, "CUFE/CUDE");
		d.prefijo = valor(fila, titulos, "Prefijo");
		d.folio = valor(fila, titulos, "Folio");
		d.fecha = fecha(valor(fila, titulos, "Fecha Emisi\u00f3n"));
		try {
			d.total = Double.parseDouble(valor(fila, titulos, "Total"));
		} catch (final NumberFormatException e) {
			d.total = 0;
		}
		return d.cufe.length() == 0 || d.fecha.length() == 0 ? null : d;
	}

	private static String valor(final Map<String, String> fila, final Map<String, String> titulos,
			final String titulo) {
		final String v = fila.get(titulos.get(titulo));
		return v == null ? "" : v.trim();
	}

	/** La DIAN manda la fecha como texto dd-MM-aaaa; por si acaso se acepta tambien aaaa-MM-dd y el numero de Excel. */
	static String fecha(final String texto) {
		if (texto.matches("^[0-9]{2}[-/][0-9]{2}[-/][0-9]{4}.*")) {
			return texto.substring(6, 10) + "-" + texto.substring(3, 5) + "-" + texto.substring(0, 2);
		}
		if (texto.matches("^[0-9]{4}-[0-9]{2}-[0-9]{2}.*")) {
			return texto.substring(0, 10);
		}
		if (texto.matches("^[0-9]{5}(\\.[0-9]+)?$")) {
			return java.time.LocalDate.of(1899, 12, 30).plusDays((long) Double.parseDouble(texto)).toString();
		}
		return "";
	}
}
