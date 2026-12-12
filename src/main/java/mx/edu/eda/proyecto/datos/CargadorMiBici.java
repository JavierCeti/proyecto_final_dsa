package mx.edu.eda.proyecto.datos;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

import mx.edu.eda.proyecto.modelo.Estacion;

/**
 * Lee el archivo de nomenclatura de estaciones de MiBici.
 *
 * <p>Fuente: https://www.mibici.net/es/datos-abiertos/ ({@code nomenclatura_2026_10.csv},
 * descargado el 2026-12-11). Formato verificado:</p>
 * <ul>
 *   <li>Codificación ISO-8859-1 (latin1) y fin de línea CRLF.</li>
 *   <li>Encabezado: {@code id,name,latitude,longitude,dpcapacity}.</li>
 *   <li>Algunos nombres van entre comillas porque contienen comas, p. ej.
 *       {@code "(GDL-261) C. Jarauta, Javier Mina"}.</li>
 * </ul>
 * <p>El CSV se lee a mano: las columnas se buscan por nombre en el encabezado y los campos
 * entre comillas se respetan.</p>
 */
public final class CargadorMiBici {

    private CargadorMiBici() {
    }

    /**
     * Carga todas las estaciones del archivo.
     *
     * @param archivo ruta del CSV
     * @return lista de estaciones en el orden del archivo
     * @throws IOException si no se puede leer el archivo o le falta alguna columna
     */
    public static List<Estacion> cargar(Path archivo) throws IOException {
        ArrayList<Estacion> estaciones = new ArrayList<>();
        try (BufferedReader lector = Files.newBufferedReader(archivo, StandardCharsets.ISO_8859_1)) {
            String encabezado = lector.readLine();
            if (encabezado == null) {
                throw new IOException("El archivo está vacío: " + archivo);
            }
            List<String> columnas = separarCampos(quitarBom(encabezado));
            HashMap<String, Integer> posicion = new HashMap<>();
            for (int i = 0; i < columnas.size(); i++) {
                posicion.put(columnas.get(i).trim().toLowerCase(), i);
            }
            int colId = columnaRequerida(posicion, "id");
            int colNombre = columnaRequerida(posicion, "name");
            int colLat = columnaRequerida(posicion, "latitude");
            int colLon = columnaRequerida(posicion, "longitude");
            Integer colCapacidad = posicion.get("dpcapacity");

            String linea;
            int numLinea = 1;
            while ((linea = lector.readLine()) != null) {
                numLinea++;
                if (linea.isBlank()) {
                    continue;
                }
                List<String> campos = separarCampos(linea);
                try {
                    int id = Integer.parseInt(campos.get(colId).trim());
                    String nombre = campos.get(colNombre).trim();
                    double lat = Double.parseDouble(campos.get(colLat).trim());
                    double lon = Double.parseDouble(campos.get(colLon).trim());
                    int capacidad = 0;
                    if (colCapacidad != null && colCapacidad < campos.size() && !campos.get(colCapacidad).isBlank()) {
                        capacidad = Integer.parseInt(campos.get(colCapacidad).trim());
                    }
                    estaciones.add(new Estacion(id, nombre, lat, lon, capacidad));
                } catch (RuntimeException e) {
                    throw new IOException("Línea " + numLinea + " mal formada: " + linea, e);
                }
            }
        }
        return estaciones;
    }

    /**
     * Separa una línea CSV en campos. Respeta las comillas dobles y la comilla
     * escapada ({@code ""}).
     *
     * @param linea línea del CSV sin fin de línea
     * @return lista de campos
     */
    public static List<String> separarCampos(String linea) {
        ArrayList<String> campos = new ArrayList<>();
        StringBuilder actual = new StringBuilder();
        boolean entreComillas = false;
        for (int i = 0; i < linea.length(); i++) {
            char c = linea.charAt(i);
            if (entreComillas) {
                if (c == '"') {
                    if (i + 1 < linea.length() && linea.charAt(i + 1) == '"') {
                        actual.append('"');
                        i++;
                    } else {
                        entreComillas = false;
                    }
                } else {
                    actual.append(c);
                }
            } else if (c == '"') {
                entreComillas = true;
            } else if (c == ',') {
                campos.add(actual.toString());
                actual.setLength(0);
            } else if (c != '\r') {
                actual.append(c);
            }
        }
        campos.add(actual.toString());
        return campos;
    }

    private static int columnaRequerida(HashMap<String, Integer> posicion, String nombre) throws IOException {
        Integer indice = posicion.get(nombre);
        if (indice == null) {
            throw new IOException("Falta la columna '" + nombre + "' en el CSV de MiBici");
        }
        return indice;
    }

    private static String quitarBom(String texto) {
        if (!texto.isEmpty() && texto.charAt(0) == '﻿') {
            return texto.substring(1);
        }
        return texto;
    }
}
