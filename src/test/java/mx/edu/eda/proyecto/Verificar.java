package mx.edu.eda.proyecto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.jgrapht.Graph;
import org.jgrapht.graph.DefaultWeightedEdge;
import org.jgrapht.graph.SimpleWeightedGraph;

import mx.edu.eda.proyecto.busqueda.ResultadoBusqueda;
import mx.edu.eda.proyecto.modelo.Arista;
import mx.edu.eda.proyecto.modelo.Grafo;

/** Comprobaciones comunes y conversión a JGraphT (sólo en pruebas). */
final class Verificar {

    private Verificar() {
    }

    /** El camino va de origen a destino, usa aristas reales y su costo y número de aristas cuadran. */
    static void caminoValido(Grafo g, ResultadoBusqueda r, int origen, int destino) {
        List<Integer> c = r.getCamino();
        assertTrue(!c.isEmpty(), "se esperaba un camino");
        assertEquals(origen, c.get(0), "el camino debe empezar en el origen");
        assertEquals(destino, c.get(c.size() - 1), "el camino debe terminar en el destino");
        double suma = 0;
        for (int i = 0; i + 1 < c.size(); i++) {
            Arista a = g.buscarArista(c.get(i), c.get(i + 1));
            assertNotNull(a, "no hay arista entre " + c.get(i) + " y " + c.get(i + 1));
            suma += a.getPeso();
        }
        assertEquals(c.size() - 1, r.getNumAristas(), "numAristas no coincide con el camino");
        assertEquals(suma, r.getCosto(), 1e-6, "el costo no coincide con la suma de pesos");
    }

    /** Resultado sin camino según el contrato de AlgoritmoBusqueda. */
    static void sinCamino(ResultadoBusqueda r) {
        assertTrue(r.getCamino().isEmpty(), "no debería haber camino");
        assertEquals(-1, r.getNumAristas());
        assertEquals(Double.POSITIVE_INFINITY, r.getCosto());
    }

    /** Convierte nuestro grafo a JGraphT para validar resultados. */
    static Graph<Integer, DefaultWeightedEdge> aJGraphT(Grafo g) {
        SimpleWeightedGraph<Integer, DefaultWeightedEdge> j = new SimpleWeightedGraph<>(DefaultWeightedEdge.class);
        for (int u = 0; u < g.numNodos(); u++) {
            j.addVertex(u);
        }
        for (Arista a : g.getAristas()) {
            DefaultWeightedEdge e = j.addEdge(a.getOrigen(), a.getDestino());
            j.setEdgeWeight(e, a.getPeso());
        }
        return j;
    }
}
