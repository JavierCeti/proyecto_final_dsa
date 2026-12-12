package mx.edu.eda.proyecto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import mx.edu.eda.proyecto.busqueda.ResultadoBusqueda;
import mx.edu.eda.proyecto.datos.CargadorMiBici;
import mx.edu.eda.proyecto.datos.CargadorOSM;
import mx.edu.eda.proyecto.datos.ConstructorEscenarios;
import mx.edu.eda.proyecto.datos.Escenario;
import mx.edu.eda.proyecto.experimentos.Cronometro;
import mx.edu.eda.proyecto.experimentos.Experimento;
import mx.edu.eda.proyecto.experimentos.ExportadorCSV;
import mx.edu.eda.proyecto.experimentos.ExportadorGeoJSON;
import mx.edu.eda.proyecto.modelo.Estacion;
import mx.edu.eda.proyecto.modelo.Grafo;

/** Pruebas de la infraestructura de experimentos (no dependen de los algoritmos del equipo). */
class ExperimentosTest {

    @Test
    void medianaParEImpar() {
        assertEquals(3, Cronometro.mediana(new long[] {5, 1, 3}));
        assertEquals(25, Cronometro.mediana(new long[] {40, 10, 20, 30}));
        assertEquals(1, Cronometro.minimo(new long[] {4, 1, 9}));
        assertEquals(9, Cronometro.maximo(new long[] {4, 1, 9}));
    }

    @Test
    void csvEscapaComasYUsaPuntoDecimal(@TempDir Path dir) throws IOException {
        Path f = dir.resolve("x.csv");
        try (ExportadorCSV csv = new ExportadorCSV(f, "a", "b", "c")) {
            csv.fila("C. Jarauta, Javier Mina", 1.5, Double.POSITIVE_INFINITY);
        }
        List<String> lineas = Files.readAllLines(f, StandardCharsets.UTF_8);
        assertEquals("a,b,c", lineas.get(0));
        assertEquals("\"C. Jarauta, Javier Mina\",1.500,inf", lineas.get(1));
    }

    @Test
    void geojsonDeRutaEsValido(@TempDir Path dir) throws IOException {
        Grafo g = GrafosDePrueba.cuadricula(3, 3);
        ResultadoBusqueda r = new ResultadoBusqueda("prueba");
        r.fijarCamino(g, List.of(0, 1, 2, 5));
        Estacion o = new Estacion(1, "O", 20.67, -103.35, 10);
        Estacion d = new Estacion(2, "D", 20.671, -103.348, 10);
        Path f = dir.resolve("ruta.geojson");
        ExportadorGeoJSON.exportarRutas(f, g, List.of(r), o, d);
        JsonNode raiz = new ObjectMapper().readTree(f.toFile());
        assertEquals("FeatureCollection", raiz.get("type").asText());
        JsonNode linea = raiz.get("features").get(0);
        assertEquals("LineString", linea.get("geometry").get("type").asText());
        assertEquals(4, linea.get("geometry").get("coordinates").size());
        // GeoJSON usa [longitud, latitud]
        assertEquals(-103.35, linea.get("geometry").get("coordinates").get(0).get(0).asDouble(), 1e-9);
        assertEquals(3, raiz.get("features").size(), "una línea y dos puntos");
    }

    @Test
    void seEligenParesEnTresRangos(@TempDir Path dir) throws IOException {
        Path crudos = ConstructorEscenarios.CARPETA_CRUDOS;
        Escenario a = ConstructorEscenarios.construirA(CargadorOSM.cargar(crudos.resolve(ConstructorEscenarios.ARCHIVO_OSM)),
                CargadorMiBici.cargar(crudos.resolve(ConstructorEscenarios.ARCHIVO_ESTACIONES)));
        Experimento e = new Experimento();
        e.leerOpciones(new String[] {"--salida", dir.toString(), "--pares", "4"});
        List<int[]> pares = e.elegirPares(a);
        assertEquals(12, pares.size(), "al menos 10 pares, 4 por rango");
        int[] porRango = new int[3];
        for (int[] p : pares) {
            porRango[p[2]]++;
            assertTrue(a.nodoDe(p[0]) != a.nodoDe(p[1]), "origen y destino distintos");
        }
        assertEquals(4, porRango[0]);
        assertEquals(4, porRango[2]);
        List<String> csv = Files.readAllLines(dir.resolve("pares.csv"), StandardCharsets.UTF_8);
        assertEquals(13, csv.size());
        // Misma semilla, mismos pares
        List<int[]> otra = e.elegirPares(a);
        for (int i = 0; i < pares.size(); i++) {
            assertEquals(pares.get(i)[0], otra.get(i)[0]);
            assertEquals(pares.get(i)[1], otra.get(i)[1]);
        }
    }
}
