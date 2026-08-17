package com.soportespagos.service.cargue;

import com.soportespagos.exception.ArchivoInvalidoException;
import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

@Component
public class CargueMasivoExcelParser {

    private static final int MAX_FILAS = 5000;
    private static final String ENCABEZADOS_ESPERADOS =
            "numero_celular,nombre,apellido,numero_boleta,valor_boleta";

    public List<CargueMasivoFila> parse(MultipartFile archivo) {
        if (archivo == null || archivo.isEmpty()) {
            throw new ArchivoInvalidoException("ARCHIVO_REQUERIDO", "Debes enviar un archivo CSV o Excel (.xls)");
        }

        String nombre = archivo.getOriginalFilename() == null ? "" : archivo.getOriginalFilename().toLowerCase(Locale.ROOT);
        try {
            byte[] contenido = archivo.getBytes();
            if (nombre.endsWith(".xls") || pareceSpreadsheetMl(contenido)) {
                return parseSpreadsheetMl(contenido);
            }
            if (nombre.endsWith(".csv") || pareceCsv(contenido)) {
                return parseCsv(contenido);
            }
            if (nombre.endsWith(".xlsx")) {
                throw new ArchivoInvalidoException(
                        "FORMATO_NO_SOPORTADO",
                        "Para .xlsx guarda el archivo como CSV (UTF-8) o usa la plantilla .xls descargada"
                );
            }
            throw new ArchivoInvalidoException(
                    "FORMATO_NO_SOPORTADO",
                    "Solo se permiten archivos .csv o .xls (plantilla)"
            );
        } catch (ArchivoInvalidoException exception) {
            throw exception;
        } catch (IOException exception) {
            throw new ArchivoInvalidoException("ARCHIVO_INVALIDO", "No fue posible leer el archivo");
        }
    }

    private List<CargueMasivoFila> parseCsv(byte[] contenido) throws IOException {
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(new ByteArrayInputStream(contenido), StandardCharsets.UTF_8)
        )) {
            String headerLine = reader.readLine();
            if (headerLine == null) {
                throw new ArchivoInvalidoException("ARCHIVO_INVALIDO", "El CSV no contiene encabezados");
            }
            headerLine = quitarBom(headerLine);
            String[] headers = splitCsv(headerLine);
            IndicesColumnas indices = resolverIndices(headers);

            List<CargueMasivoFila> filas = new ArrayList<>();
            String line;
            int numeroFila = 1;
            while ((line = reader.readLine()) != null) {
                numeroFila++;
                if (line.isBlank()) {
                    continue;
                }
                String[] valores = splitCsv(line);
                filas.add(crearFila(numeroFila, valores, indices));
                if (filas.size() > MAX_FILAS) {
                    throw new ArchivoInvalidoException(
                            "ARCHIVO_DEMASIADO_GRANDE",
                            "El archivo supera el maximo de " + MAX_FILAS + " filas"
                    );
                }
            }
            if (filas.isEmpty()) {
                throw new ArchivoInvalidoException("ARCHIVO_VACIO", "El archivo no contiene filas de datos");
            }
            return filas;
        }
    }

    private List<CargueMasivoFila> parseSpreadsheetMl(byte[] contenido) {
        String xml = new String(contenido, StandardCharsets.UTF_8);
        List<String> rows = extraerBloques(xml, "Row");
        if (rows.isEmpty()) {
            throw new ArchivoInvalidoException("ARCHIVO_INVALIDO", "El Excel no contiene filas");
        }

        List<String> headerCells = extraerCeldas(rows.get(0));
        IndicesColumnas indices = resolverIndices(headerCells.toArray(String[]::new));

        List<CargueMasivoFila> filas = new ArrayList<>();
        for (int i = 1; i < rows.size(); i++) {
            List<String> celdas = extraerCeldas(rows.get(i));
            if (celdas.stream().allMatch(String::isBlank)) {
                continue;
            }
            filas.add(crearFila(i + 1, celdas.toArray(String[]::new), indices));
            if (filas.size() > MAX_FILAS) {
                throw new ArchivoInvalidoException(
                        "ARCHIVO_DEMASIADO_GRANDE",
                        "El archivo supera el maximo de " + MAX_FILAS + " filas"
                );
            }
        }
        if (filas.isEmpty()) {
            throw new ArchivoInvalidoException("ARCHIVO_VACIO", "El archivo no contiene filas de datos");
        }
        return filas;
    }

    private CargueMasivoFila crearFila(int numeroFila, String[] valores, IndicesColumnas indices) {
        return new CargueMasivoFila(
                numeroFila,
                valorIndice(valores, indices.numeroCelular()),
                valorIndice(valores, indices.nombre()),
                valorIndice(valores, indices.apellido()),
                valorIndice(valores, indices.numeroBoleta()),
                valorIndice(valores, indices.valorBoleta())
        );
    }

    private IndicesColumnas resolverIndices(String[] headers) {
        if (headers.length < 5) {
            throw new ArchivoInvalidoException(
                    "ENCABEZADOS_INVALIDOS",
                    "Encabezados esperados: " + ENCABEZADOS_ESPERADOS
            );
        }
        String[] normalizados = new String[headers.length];
        for (int i = 0; i < headers.length; i++) {
            normalizados[i] = normalizarHeader(headers[i]);
        }
        int numeroCelular = indiceDe(normalizados, "numero_celular", "numerocelular", "celular", "telefono");
        int nombre = indiceDe(normalizados, "nombre");
        int apellido = indiceDe(normalizados, "apellido");
        int numeroBoleta = indiceDe(normalizados, "numero_boleta", "numeroboleta", "boleta");
        int valorBoleta = indiceDe(normalizados, "valor_boleta", "valorboleta");
        if (numeroCelular < 0 || nombre < 0 || apellido < 0 || numeroBoleta < 0 || valorBoleta < 0) {
            throw new ArchivoInvalidoException(
                    "ENCABEZADOS_INVALIDOS",
                    "Encabezados esperados: " + ENCABEZADOS_ESPERADOS
            );
        }
        return new IndicesColumnas(numeroCelular, nombre, apellido, numeroBoleta, valorBoleta);
    }

    private int indiceDe(String[] headers, String... candidatos) {
        for (int i = 0; i < headers.length; i++) {
            for (String candidato : candidatos) {
                if (candidato.equals(headers[i])) {
                    return i;
                }
            }
        }
        return -1;
    }

    private List<String> extraerBloques(String xml, String tag) {
        List<String> bloques = new ArrayList<>();
        String open = "<" + tag;
        String close = "</" + tag + ">";
        int index = 0;
        while (true) {
            int start = xml.indexOf(open, index);
            if (start < 0) {
                break;
            }
            int end = xml.indexOf(close, start);
            if (end < 0) {
                break;
            }
            bloques.add(xml.substring(start, end + close.length()));
            index = end + close.length();
        }
        return bloques;
    }

    private List<String> extraerCeldas(String rowXml) {
        List<String> celdas = new ArrayList<>();
        List<String> cellBlocks = extraerBloques(rowXml, "Cell");
        int siguienteColumna = 0;
        for (String cell : cellBlocks) {
            int indiceExcel = extraerIndiceCelda(cell);
            int posicion = indiceExcel > 0 ? indiceExcel - 1 : siguienteColumna;
            while (celdas.size() < posicion) {
                celdas.add("");
            }
            String valor = extraerValorCelda(cell);
            if (posicion < celdas.size()) {
                celdas.set(posicion, valor);
            } else {
                celdas.add(valor);
            }
            siguienteColumna = posicion + 1;
        }
        return celdas;
    }

    private int extraerIndiceCelda(String cellXml) {
        int marker = cellXml.indexOf("Index=\"");
        if (marker < 0) {
            return -1;
        }
        int start = marker + "Index=\"".length();
        int end = cellXml.indexOf('"', start);
        if (end < 0) {
            return -1;
        }
        try {
            return Integer.parseInt(cellXml.substring(start, end));
        } catch (NumberFormatException exception) {
            return -1;
        }
    }

    private String extraerValorCelda(String cell) {
        int dataStart = cell.indexOf("<Data");
        if (dataStart < 0) {
            return "";
        }
        int contentStart = cell.indexOf('>', dataStart);
        int contentEnd = cell.indexOf("</Data>", contentStart);
        if (contentStart < 0 || contentEnd < 0) {
            return "";
        }
        return unescapeXml(cell.substring(contentStart + 1, contentEnd)).trim();
    }

    private String unescapeXml(String value) {
        return value
                .replace("&apos;", "'")
                .replace("&quot;", "\"")
                .replace("&gt;", ">")
                .replace("&lt;", "<")
                .replace("&amp;", "&");
    }

    private String valorIndice(String[] valores, int indice) {
        if (indice < 0 || indice >= valores.length) {
            return "";
        }
        return valores[indice].trim();
    }

    private String normalizarHeader(String value) {
        return value == null
                ? ""
                : value.trim().toLowerCase(Locale.ROOT)
                        .replace(" ", "_")
                        .replace("-", "_");
    }

    private String quitarBom(String value) {
        if (value != null && !value.isEmpty() && value.charAt(0) == '\uFEFF') {
            return value.substring(1);
        }
        return value;
    }

    private String[] splitCsv(String line) {
        return line.split(";", -1).length > 1 ? line.split(";", -1) : line.split(",", -1);
    }

    private boolean pareceCsv(byte[] contenido) {
        String texto = new String(contenido, StandardCharsets.UTF_8);
        String firstLine = texto.split("\\R", 2)[0].toLowerCase(Locale.ROOT);
        return firstLine.contains("numero_celular") || firstLine.contains("celular");
    }

    private boolean pareceSpreadsheetMl(byte[] contenido) {
        String texto = new String(contenido, StandardCharsets.UTF_8);
        return texto.contains("urn:schemas-microsoft-com:office:spreadsheet");
    }

    private record IndicesColumnas(int numeroCelular, int nombre, int apellido, int numeroBoleta, int valorBoleta) {
    }
}
