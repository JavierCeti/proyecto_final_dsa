package mx.edu.eda.proyecto.experimentos;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;

/**
 * Escribe un archivo CSV en UTF-8, con coma como separador y punto decimal (para que Python
 * y las hojas de cálculo lo lean igual en cualquier configuración regional).
 */
public class ExportadorCSV implements AutoCloseable {

    private final BufferedWriter escritor;
    private final int numColumnas;

    /**
     * Crea el archivo (y sus carpetas) y escribe el encabezado.
     *
     * @param archivo     ruta del CSV
     * @param encabezados nombres de las columnas
     * @throws IOException si no se puede escribir
     */
    public ExportadorCSV(Path archivo, String... encabezados) throws IOException {
        if (archivo.getParent() != null) {
            Files.createDirectories(archivo.getParent());
        }
        this.escritor = Files.newBufferedWriter(archivo, StandardCharsets.UTF_8);
        this.numColumnas = encabezados.length;
        fila((Object[]) encabezados);
    }

    /**
     * Escribe una fila.
     *
     * @param valores un valor por columna
     * @throws IOException si no se puede escribir
     */
    public void fila(Object... valores) throws IOException {
        if (valores.length != numColumnas) {
            throw new IllegalArgumentException("Se esperaban " + numColumnas + " columnas y llegaron " + valores.length);
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < valores.length; i++) {
            if (i > 0) {
                sb.append(',');
            }
            sb.append(formatear(valores[i]));
        }
        escritor.write(sb.toString());
        escritor.newLine();
    }

    private static String formatear(Object v) {
        if (v == null) {
            return "";
        }
        String texto;
        if (v instanceof Double || v instanceof Float) {
            double d = ((Number) v).doubleValue();
            texto = Double.isInfinite(d) ? "inf" : String.format(Locale.ROOT, "%.3f", d);
        } else {
            texto = v.toString();
        }
        if (texto.contains(",") || texto.contains("\"") || texto.contains("\n")) {
            texto = "\"" + texto.replace("\"", "\"\"") + "\"";
        }
        return texto;
    }

    @Override
    public void close() throws IOException {
        escritor.close();
    }
}
