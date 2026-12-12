package mx.edu.eda.proyecto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.util.List;
import java.util.Random;

import org.jgrapht.alg.spanning.KruskalMinimumSpanningTree;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import mx.edu.eda.proyecto.datos.CargadorMiBici;
import mx.edu.eda.proyecto.datos.ConstructorEscenarios;
import mx.edu.eda.proyecto.modelo.Arista;
import mx.edu.eda.proyecto.modelo.Estacion;
import mx.edu.eda.proyecto.modelo.Grafo;
import mx.edu.eda.proyecto.voraces.Kruskal;
import mx.edu.eda.proyecto.voraces.Prim;
import mx.edu.eda.proyecto.voraces.ResultadoArbol;
import mx.edu.eda.proyecto.voraces.UnionFind;

/** Especificación de UnionFind, Kruskal y Prim (Avance 2). */
class VoracesTest {

    private static final double TOLERANCIA = 1e-6;
    private static List<Estacion> estaciones;

    @BeforeAll
    static void cargar() throws IOException {
        estaciones = CargadorMiBici.cargar(
                ConstructorEscenarios.CARPETA_CRUDOS.resolve(ConstructorEscenarios.ARCHIVO_ESTACIONES));
    }

    // ------------------------------------------------------- UnionFind (Integrante A)

    @Test
    void unionFindUneYDetectaCiclos() {
        UnionFind uf = Pendiente.ejecutar(() -> new UnionFind(5));
        assertEquals(5, uf.getNumConjuntos());
        assertTrue(uf.unir(0, 1));
        assertTrue(uf.unir(3, 4));
        assertTrue(uf.unir(1, 4));
        assertFalse(uf.unir(0, 3), "0 y 3 ya están juntos: formaría ciclo");
        assertEquals(2, uf.getNumConjuntos());
        assertTrue(uf.mismoConjunto(0, 4));
        assertFalse(uf.mismoConjunto(2, 0));
        assertEquals(uf.encontrar(0), uf.encontrar(3));
    }

    // ------------------------------------------------------------- Kruskal y Prim

    @Test
    void kruskalGrafoDeSeisNodos() {
        ResultadoArbol r = Pendiente.ejecutar(() -> new Kruskal().calcular(GrafosDePrueba.seisNodos()));
        assertEquals(5, r.getAristas().size());
        assertEquals(GrafosDePrueba.PESO_MST_SEIS, r.getPesoTotal(), TOLERANCIA);
        assertEquals(2.0, r.getAristas().get(0).getPeso(), "Kruskal toma primero la arista más ligera");
    }

    @Test
    void primGrafoDeSeisNodos() {
        ResultadoArbol r = Pendiente.ejecutar(() -> new Prim().calcular(GrafosDePrueba.seisNodos()));
        assertEquals(5, r.getAristas().size());
        assertEquals(GrafosDePrueba.PESO_MST_SEIS, r.getPesoTotal(), TOLERANCIA);
    }

    @Test
    void empatesDePesoDanElMismoPeso() {
        // Ciclo de 4 nodos con todas las aristas de peso 1 y dos diagonales de peso 1: muchos MST
        // distintos, todos de peso 3.
        Grafo g = GrafosDePrueba.lineal(4, 1.0);
        g.agregarArista(3, 0, 1.0);
        g.agregarArista(0, 2, 1.0);
        g.agregarArista(1, 3, 1.0);
        ResultadoArbol k = Pendiente.ejecutar(() -> new Kruskal().calcular(g));
        ResultadoArbol p = Pendiente.ejecutar(() -> new Prim().calcular(g));
        assertEquals(3, k.getAristas().size());
        assertEquals(3, p.getAristas().size());
        assertEquals(3.0, k.getPesoTotal(), TOLERANCIA);
        assertEquals(k.getPesoTotal(), p.getPesoTotal(), TOLERANCIA);
        esArbolSinCiclos(g, p);
        esArbolSinCiclos(g, k);
    }

    @Test
    void grafoDesconectadoDaUnBosque() {
        Grafo g = GrafosDePrueba.desconectado(); // {0,1,2}, {3,4}, {5}
        ResultadoArbol k = Pendiente.ejecutar(() -> new Kruskal().calcular(g));
        ResultadoArbol p = Pendiente.ejecutar(() -> new Prim().calcular(g));
        assertEquals(3, k.getAristas().size(), "V − componentes = 6 − 3");
        assertEquals(3, p.getAristas().size());
        assertEquals(1 + 2 + 5, k.getPesoTotal(), TOLERANCIA);
        assertEquals(k.getPesoTotal(), p.getPesoTotal(), TOLERANCIA);
    }

    @Test
    void grafoDeUnSoloNodo() {
        assertEquals(0, Pendiente.ejecutar(() -> new Kruskal().calcular(GrafosDePrueba.unNodo())).getAristas().size());
        assertEquals(0.0, Pendiente.ejecutar(() -> new Prim().calcular(GrafosDePrueba.unNodo())).getPesoTotal());
    }

    @Test
    void primIgualAKruskalEnGrafosAleatorios() {
        Random azar = new Random(2024);
        for (int prueba = 0; prueba < 30; prueba++) {
            Grafo g = new Grafo();
            int n = 2 + azar.nextInt(25);
            for (int i = 0; i < n; i++) {
                g.agregarNodo(i, 20.0, -103.0, null);
            }
            int m = azar.nextInt(n * 3);
            for (int i = 0; i < m; i++) {
                // pesos enteros pequeños para provocar muchos empates
                g.agregarArista(azar.nextInt(n), azar.nextInt(n), 1 + azar.nextInt(5));
            }
            ResultadoArbol k = Pendiente.ejecutar(() -> new Kruskal().calcular(g));
            ResultadoArbol p = Pendiente.ejecutar(() -> new Prim().calcular(g));
            double esperado = new KruskalMinimumSpanningTree<>(Verificar.aJGraphT(g)).getSpanningTree().getWeight();
            assertEquals(esperado, k.getPesoTotal(), TOLERANCIA, "Kruskal vs JGraphT");
            assertEquals(esperado, p.getPesoTotal(), TOLERANCIA, "Prim vs JGraphT");
        }
    }

    @ParameterizedTest(name = "n = {0}")
    @ValueSource(ints = {100, 200, 470})
    void primIgualAKruskalEnElEscenarioC(int n) {
        Grafo g = ConstructorEscenarios.construirC(estaciones, n, 0).getGrafo();
        ResultadoArbol k = Pendiente.ejecutar(() -> new Kruskal().calcular(g));
        ResultadoArbol p = Pendiente.ejecutar(() -> new Prim().calcular(g));
        assertEquals(g.numNodos() - 1, k.getAristas().size());
        assertEquals(g.numNodos() - 1, p.getAristas().size());
        assertEquals(k.getPesoTotal(), p.getPesoTotal(), TOLERANCIA);
        double esperado = new KruskalMinimumSpanningTree<>(Verificar.aJGraphT(g)).getSpanningTree().getWeight();
        assertEquals(esperado, k.getPesoTotal(), TOLERANCIA);
    }

    /**
     * Las aristas existen en el grafo y forman un árbol: V − 1 aristas que conectan los V nodos
     * (en un grafo no dirigido eso implica que no hay ciclos).
     */
    private static void esArbolSinCiclos(Grafo g, ResultadoArbol r) {
        org.jgrapht.graph.SimpleGraph<Integer, org.jgrapht.graph.DefaultEdge> t =
                new org.jgrapht.graph.SimpleGraph<>(org.jgrapht.graph.DefaultEdge.class);
        for (int u = 0; u < g.numNodos(); u++) {
            t.addVertex(u);
        }
        for (Arista a : r.getAristas()) {
            assertTrue(g.buscarArista(a.getOrigen(), a.getDestino()) != null, "arista inexistente " + a);
            t.addEdge(a.getOrigen(), a.getDestino());
        }
        assertEquals(g.numNodos() - 1, t.edgeSet().size(), "aristas repetidas en el árbol");
        assertTrue(new org.jgrapht.alg.connectivity.ConnectivityInspector<>(t).isConnected());
    }
}
