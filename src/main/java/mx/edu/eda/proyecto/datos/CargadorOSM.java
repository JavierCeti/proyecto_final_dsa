package mx.edu.eda.proyecto.datos;

import java.io.IOException;
import java.nio.file.Path;
import java.util.HashMap;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import mx.edu.eda.proyecto.modelo.Grafo;

/**
 * Lee el JSON que devuelve la Overpass API ({@code out body; >; out skel qt;}) y construye
 * la red vial como grafo.
 *
 * <p>Formato verificado del archivo {@code red_vial_centro_gdl.json}:</p>
 * <pre>
 * { "elements": [
 *     { "type": "way",  "id": 13865989, "nodes": [1218926668, 1767721246, ...], "tags": {...} },
 *     { "type": "node", "id": 1218926668, "lat": 20.67, "lon": -103.35 },
 *     ... ] }
 * </pre>
 *
 * <p>Modelado:</p>
 * <ul>
 *   <li><b>Nodo</b>: cada nodo OSM que aparece en alguna {@code way}.</li>
 *   <li><b>Arista</b>: cada par de nodos consecutivos de una {@code way}, no dirigida.
 *       Se ignora {@code oneway} porque en contrasentido el ciclista puede bajarse y
 *       caminar con la bici.</li>
 *   <li><b>Peso</b>: longitud del segmento en metros, calculada con {@link Haversine}.</li>
 * </ul>
 * <p>Este cargador devuelve el grafo completo del bbox. Para quedarse con la componente
 * conexa mayor se usa {@link ConstructorEscenarios}.</p>
 */
public final class CargadorOSM {

    private CargadorOSM() {
    }

    /**
     * Carga el grafo vial desde el JSON de Overpass.
     *
     * @param archivo ruta del JSON
     * @return grafo con todos los nodos usados por las vías y sus segmentos
     * @throws IOException si el archivo no se puede leer o no tiene el formato esperado
     */
    public static Grafo cargar(Path archivo) throws IOException {
        ObjectMapper mapper = new ObjectMapper();
        JsonNode raiz = mapper.readTree(archivo.toFile());
        if (raiz.has("error")) {
            throw new IOException("Overpass devolvió un error: " + raiz.get("error").asText());
        }
        JsonNode elementos = raiz.get("elements");
        if (elementos == null || !elementos.isArray()) {
            throw new IOException("El JSON no tiene el arreglo 'elements': " + archivo);
        }

        // Primera pasada: coordenadas de cada nodo OSM.
        HashMap<Long, double[]> coordenadas = new HashMap<>();
        for (JsonNode e : elementos) {
            if ("node".equals(e.path("type").asText())) {
                coordenadas.put(e.get("id").asLong(), new double[] {e.get("lat").asDouble(), e.get("lon").asDouble()});
            }
        }

        // Segunda pasada: cada way aporta sus segmentos como aristas.
        Grafo grafo = new Grafo();
        for (JsonNode e : elementos) {
            if (!"way".equals(e.path("type").asText())) {
                continue;
            }
            JsonNode ids = e.get("nodes");
            if (ids == null || ids.size() < 2) {
                continue;
            }
            int anterior = -1;
            for (JsonNode idNodo : ids) {
                long idOsm = idNodo.asLong();
                double[] c = coordenadas.get(idOsm);
                if (c == null) {
                    // Overpass siempre incluye los nodos de las ways, pero si faltara
                    // alguno el segmento se corta en lugar de inventar coordenadas.
                    anterior = -1;
                    continue;
                }
                int actual = grafo.agregarNodo(idOsm, c[0], c[1], null);
                if (anterior >= 0) {
                    double peso = Haversine.distancia(grafo.getNodo(anterior), grafo.getNodo(actual));
                    grafo.agregarArista(anterior, actual, peso);
                }
                anterior = actual;
            }
        }
        return grafo;
    }
}
