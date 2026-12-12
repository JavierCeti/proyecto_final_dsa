package mx.edu.eda.proyecto.experimentos;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import mx.edu.eda.proyecto.busqueda.ResultadoBusqueda;
import mx.edu.eda.proyecto.modelo.Arista;
import mx.edu.eda.proyecto.modelo.Estacion;
import mx.edu.eda.proyecto.modelo.Grafo;
import mx.edu.eda.proyecto.modelo.Nodo;

/**
 * Exporta rutas, árboles y componentes a GeoJSON (RFC 7946) para verlos en un mapa
 * (extra del PDF).
 *
 * <p><b>Cómo verlos:</b> abre https://geojson.io, arrastra el archivo {@code .geojson} a la
 * página (o usa <i>Open → File</i>). También se pueden abrir en QGIS o en la vista previa de
 * GitHub. Los colores usan las propiedades de <i>simplestyle-spec</i> ({@code stroke},
 * {@code stroke-width}, {@code marker-color}), que geojson.io respeta.</p>
 *
 * <p>Ojo: GeoJSON usa el orden <b>[longitud, latitud]</b>.</p>
 */
public final class ExportadorGeoJSON {

    /** Colores por algoritmo o componente (paleta categórica validada para daltonismo). */
    private static final String[] COLORES = {"#257de0", "#f47230", "#00b894", "#f2a600", "#ee7fac", "#008a17",
        "#6a4ce2", "#ec4647"};

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private ExportadorGeoJSON() {
    }

    /**
     * Rutas de varios algoritmos entre las mismas dos estaciones (una línea por algoritmo) más
     * los puntos de origen y destino.
     *
     * @param archivo    ruta del .geojson
     * @param grafo      grafo de la red vial
     * @param resultados resultados de búsqueda (los que no tienen camino se omiten)
     * @param origen     estación de origen
     * @param destino    estación de destino
     * @throws IOException si no se puede escribir
     */
    public static void exportarRutas(Path archivo, Grafo grafo, List<ResultadoBusqueda> resultados, Estacion origen,
            Estacion destino) throws IOException {
        ObjectNode coleccion = nuevaColeccion();
        ArrayNode features = (ArrayNode) coleccion.get("features");
        for (int i = 0; i < resultados.size(); i++) {
            ResultadoBusqueda r = resultados.get(i);
            if (!r.encontrado()) {
                continue;
            }
            ObjectNode f = linea(grafo, r.getCamino());
            ObjectNode p = (ObjectNode) f.get("properties");
            p.put("algoritmo", r.getAlgoritmo());
            p.put("costo_m", Math.round(r.getCosto() * 10) / 10.0);
            p.put("aristas", r.getNumAristas());
            p.put("nodos_expandidos", r.getNodosExpandidos());
            p.put("stroke", COLORES[i % COLORES.length]);
            p.put("stroke-width", 4);
            p.put("stroke-opacity", 0.8);
            features.add(f);
        }
        features.add(punto(origen.getLat(), origen.getLon(), "Origen: " + origen.getNombre(), "#191919"));
        features.add(punto(destino.getLat(), destino.getLon(), "Destino: " + destino.getNombre(), "#191919"));
        escribir(archivo, coleccion);
    }

    /**
     * Árbol de expansión (por ejemplo el MST de Kruskal o Prim): una línea por arista.
     *
     * @param archivo ruta del .geojson
     * @param grafo   grafo con coordenadas
     * @param aristas aristas del árbol
     * @param nombre  nombre que se guarda en las propiedades
     * @throws IOException si no se puede escribir
     */
    public static void exportarArbol(Path archivo, Grafo grafo, List<Arista> aristas, String nombre)
            throws IOException {
        ObjectNode coleccion = nuevaColeccion();
        ArrayNode features = (ArrayNode) coleccion.get("features");
        for (Arista a : aristas) {
            ObjectNode f = linea(grafo, List.of(a.getOrigen(), a.getDestino()));
            ObjectNode p = (ObjectNode) f.get("properties");
            p.put("arbol", nombre);
            p.put("peso_m", Math.round(a.getPeso() * 10) / 10.0);
            p.put("stroke", COLORES[0]);
            p.put("stroke-width", 3);
            features.add(f);
        }
        for (Nodo n : grafo.getNodos()) {
            features.add(punto(n.getLat(), n.getLon(), n.getNombre(), COLORES[1]));
        }
        escribir(archivo, coleccion);
    }

    /**
     * Componentes conexas (escenario B): cada estación con el color de su componente, más las
     * aristas del grafo en gris.
     *
     * @param archivo     ruta del .geojson
     * @param grafo       grafo del escenario B
     * @param componentes componentes (listas de nodos)
     * @throws IOException si no se puede escribir
     */
    public static void exportarComponentes(Path archivo, Grafo grafo, List<List<Integer>> componentes)
            throws IOException {
        ObjectNode coleccion = nuevaColeccion();
        ArrayNode features = (ArrayNode) coleccion.get("features");
        for (Arista a : grafo.getAristas()) {
            ObjectNode f = linea(grafo, List.of(a.getOrigen(), a.getDestino()));
            ObjectNode p = (ObjectNode) f.get("properties");
            p.put("stroke", "#c2c2c2");
            p.put("stroke-width", 1);
            features.add(f);
        }
        for (int c = 0; c < componentes.size(); c++) {
            String color = COLORES[c % COLORES.length];
            for (int u : componentes.get(c)) {
                Nodo n = grafo.getNodo(u);
                ObjectNode f = punto(n.getLat(), n.getLon(), n.getNombre(), color);
                ((ObjectNode) f.get("properties")).put("componente", c + 1);
                ((ObjectNode) f.get("properties")).put("tamano_componente", componentes.get(c).size());
                features.add(f);
            }
        }
        escribir(archivo, coleccion);
    }

    /**
     * Nodos alcanzables (por ejemplo, el resultado de BFS con k trayectos) como puntos.
     *
     * @param archivo ruta del .geojson
     * @param grafo   grafo
     * @param nodos   nodos a dibujar; el primero se marca como origen
     * @param titulo  descripción que se guarda en las propiedades
     * @throws IOException si no se puede escribir
     */
    public static void exportarNodos(Path archivo, Grafo grafo, List<Integer> nodos, String titulo)
            throws IOException {
        ObjectNode coleccion = nuevaColeccion();
        ArrayNode features = (ArrayNode) coleccion.get("features");
        for (int i = 0; i < nodos.size(); i++) {
            Nodo n = grafo.getNodo(nodos.get(i));
            ObjectNode f = punto(n.getLat(), n.getLon(), n.getNombre(), i == 0 ? "#191919" : COLORES[0]);
            ((ObjectNode) f.get("properties")).put("consulta", titulo);
            features.add(f);
        }
        escribir(archivo, coleccion);
    }

    private static ObjectNode nuevaColeccion() {
        ObjectNode c = MAPPER.createObjectNode();
        c.put("type", "FeatureCollection");
        c.putArray("features");
        return c;
    }

    private static ObjectNode linea(Grafo grafo, List<Integer> nodos) {
        ObjectNode f = MAPPER.createObjectNode();
        f.put("type", "Feature");
        ObjectNode geometria = f.putObject("geometry");
        geometria.put("type", "LineString");
        ArrayNode coordenadas = geometria.putArray("coordinates");
        for (int u : nodos) {
            Nodo n = grafo.getNodo(u);
            coordenadas.addArray().add(n.getLon()).add(n.getLat());
        }
        f.putObject("properties");
        return f;
    }

    private static ObjectNode punto(double lat, double lon, String nombre, String color) {
        ObjectNode f = MAPPER.createObjectNode();
        f.put("type", "Feature");
        ObjectNode geometria = f.putObject("geometry");
        geometria.put("type", "Point");
        geometria.putArray("coordinates").add(lon).add(lat);
        ObjectNode p = f.putObject("properties");
        if (nombre != null) {
            p.put("nombre", nombre);
        }
        p.put("marker-color", color);
        p.put("marker-size", "small");
        return f;
    }

    private static void escribir(Path archivo, ObjectNode raiz) throws IOException {
        if (archivo.getParent() != null) {
            Files.createDirectories(archivo.getParent());
        }
        MAPPER.writeValue(archivo.toFile(), raiz);
    }
}
