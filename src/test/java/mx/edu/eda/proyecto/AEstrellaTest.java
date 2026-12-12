package mx.edu.eda.proyecto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.util.List;
import java.util.Random;

import org.jgrapht.Graph;
import org.jgrapht.alg.shortestpath.DijkstraShortestPath;
import org.jgrapht.graph.DefaultWeightedEdge;
import org.junit.jupiter.api.Test;

import mx.edu.eda.proyecto.busqueda.AEstrella;
import mx.edu.eda.proyecto.busqueda.ResultadoBusqueda;
import mx.edu.eda.proyecto.datos.CargadorMiBici;
import mx.edu.eda.proyecto.datos.CargadorOSM;
import mx.edu.eda.proyecto.datos.ConstructorEscenarios;
import mx.edu.eda.proyecto.datos.Escenario;
import mx.edu.eda.proyecto.heuristicas.Heuristica;
import mx.edu.eda.proyecto.heuristicas.HeuristicaALT;
import mx.edu.eda.proyecto.heuristicas.HeuristicaCero;
import mx.edu.eda.proyecto.heuristicas.HeuristicaHaversine;
import mx.edu.eda.proyecto.modelo.Arista;
import mx.edu.eda.proyecto.modelo.Grafo;

/** Especificación de A*, de las heurísticas y del Dijkstra de ALT (Avance 2). */
class AEstrellaTest {

    // ------------------------------------------------------------ A* (Integrante A)

    @Test
    void aEstrellaConHCeroEsDijkstra() {
        Grafo g = GrafosDePrueba.seisNodos();
        ResultadoBusqueda r = Pendiente.ejecutar(() -> new AEstrella(new HeuristicaCero()).buscar(g, 0, 4));
        Verificar.caminoValido(g, r, 0, 4);
        assertEquals(List.of(0, 2, 5, 4), r.getCamino());
        assertEquals(20.0, r.getCosto(), 1e-9);
    }

    @Test
    void aEstrellaCasosBorde() {
        Grafo g = GrafosDePrueba.desconectado();
        AEstrella a = new AEstrella(new HeuristicaHaversine(g));
        Verificar.sinCamino(Pendiente.ejecutar(() -> a.buscar(g, 0, 4)));
        ResultadoBusqueda mismo = Pendiente.ejecutar(() -> a.buscar(g, 2, 2));
        assertEquals(List.of(2), mismo.getCamino());
        assertEquals(0.0, mismo.getCosto());
        Pendiente.lanza(IllegalArgumentException.class, () -> a.buscar(g, 0, 42));
        assertEquals(List.of(0), Pendiente.ejecutar(
                () -> new AEstrella(new HeuristicaCero()).buscar(GrafosDePrueba.unNodo(), 0, 0)).getCamino());
    }

    @Test
    void aEstrellaHaversineEsOptimoContraJGraphT() {
        Grafo g = GrafosDePrueba.cuadriculaConDiagonales(15);
        compararConDijkstraDeJGraphT(g, new HeuristicaHaversine(g), 30, 3);
    }

    @Test
    void aEstrellaAltEsOptimoContraJGraphT() {
        Grafo g = GrafosDePrueba.cuadriculaConDiagonales(15);
        HeuristicaALT alt = Pendiente.ejecutar(() -> new HeuristicaALT(g, 4));
        compararConDijkstraDeJGraphT(g, alt, 30, 5);
    }

    @Test
    void lasHeuristicasExpandenMenosQueHCero() {
        Grafo g = GrafosDePrueba.cuadriculaConDiagonales(20);
        HeuristicaALT alt = Pendiente.ejecutar(() -> new HeuristicaALT(g, 8));
        Random azar = new Random(9);
        long cero = 0, haversine = 0, conAlt = 0;
        for (int i = 0; i < 20; i++) {
            int o = azar.nextInt(g.numNodos());
            int d = azar.nextInt(g.numNodos());
            ResultadoBusqueda r0 = Pendiente.ejecutar(() -> new AEstrella(new HeuristicaCero()).buscar(g, o, d));
            ResultadoBusqueda rh = Pendiente.ejecutar(() -> new AEstrella(new HeuristicaHaversine(g)).buscar(g, o, d));
            ResultadoBusqueda ra = Pendiente.ejecutar(() -> new AEstrella(alt).buscar(g, o, d));
            assertEquals(r0.getCosto(), rh.getCosto(), 1e-6);
            assertEquals(r0.getCosto(), ra.getCosto(), 1e-6);
            cero += r0.getNodosExpandidos();
            haversine += rh.getNodosExpandidos();
            conAlt += ra.getNodosExpandidos();
        }
        assertTrue(haversine < cero, "haversine " + haversine + " vs cero " + cero);
        assertTrue(conAlt < cero, "ALT " + conAlt + " vs cero " + cero);
    }

    @Test
    void aEstrellaEnLaRedVialRealCoincideConJGraphT() throws IOException {
        Escenario a = ConstructorEscenarios.construirA(
                CargadorOSM.cargar(ConstructorEscenarios.CARPETA_CRUDOS.resolve(ConstructorEscenarios.ARCHIVO_OSM)),
                CargadorMiBici.cargar(ConstructorEscenarios.CARPETA_CRUDOS.resolve(ConstructorEscenarios.ARCHIVO_ESTACIONES)));
        Grafo g = a.getGrafo();
        DijkstraShortestPath<Integer, DefaultWeightedEdge> ref = new DijkstraShortestPath<>(Verificar.aJGraphT(g));
        HeuristicaHaversine h = new HeuristicaHaversine(g);
        int n = a.getEstaciones().size();
        for (int i = 0; i < 8; i++) {
            int o = a.nodoDe(i);
            int d = a.nodoDe(n - 1 - i);
            ResultadoBusqueda r = Pendiente.ejecutar(() -> new AEstrella(h).buscar(g, o, d));
            Verificar.caminoValido(g, r, o, d);
            assertEquals(ref.getPathWeight(o, d), r.getCosto(), 1e-6);
        }
    }

    // ------------------------------------------------- Heurísticas (Integrante B)

    @Test
    void haversineEsAdmisibleYConsistente() {
        Grafo g = GrafosDePrueba.cuadriculaConDiagonales(10);
        verificarAdmisibleYConsistente(g, new HeuristicaHaversine(g));
    }

    @Test
    void altEsAdmisibleYConsistente() {
        Grafo g = GrafosDePrueba.cuadriculaConDiagonales(10);
        verificarAdmisibleYConsistente(g, Pendiente.ejecutar(() -> new HeuristicaALT(g, 4)));
    }

    @Test
    void dijkstraDeAltCoincideConJGraphT() {
        Grafo g = GrafosDePrueba.seisNodos();
        double[] d = Pendiente.ejecutar(() -> HeuristicaALT.dijkstra(g, 0));
        assertEquals(0.0, d[0]);
        assertEquals(7.0, d[1]);
        assertEquals(9.0, d[2]);
        assertEquals(20.0, d[3]);
        assertEquals(20.0, d[4]);
        assertEquals(11.0, d[5]);
        double[] desc = Pendiente.ejecutar(() -> HeuristicaALT.dijkstra(GrafosDePrueba.desconectado(), 0));
        assertEquals(Double.POSITIVE_INFINITY, desc[3], "nodo inalcanzable = infinito");
    }

    @Test
    void landmarksQuedanEnLaPeriferia() {
        Grafo g = GrafosDePrueba.cuadricula(10, 10);
        int[] l = HeuristicaALT.seleccionarLandmarks(g, 4);
        assertEquals(4, l.length);
        for (int x : l) {
            int fila = x / 10;
            int col = x % 10;
            assertTrue(fila == 0 || fila == 9 || col == 0 || col == 9, "landmark " + x + " no está en el borde");
        }
    }

    // ------------------------------------------------------------------ utilidades

    private static void compararConDijkstraDeJGraphT(Grafo g, Heuristica h, int pares, long semilla) {
        Graph<Integer, DefaultWeightedEdge> j = Verificar.aJGraphT(g);
        DijkstraShortestPath<Integer, DefaultWeightedEdge> ref = new DijkstraShortestPath<>(j);
        Random azar = new Random(semilla);
        for (int i = 0; i < pares; i++) {
            int o = azar.nextInt(g.numNodos());
            int d = azar.nextInt(g.numNodos());
            ResultadoBusqueda r = Pendiente.ejecutar(() -> new AEstrella(h).buscar(g, o, d));
            Verificar.caminoValido(g, r, o, d);
            assertEquals(ref.getPathWeight(o, d), r.getCosto(), 1e-6, o + "→" + d);
        }
    }

    /** h(n) ≤ costo real para todos los pares, y h(u) ≤ w(u,v) + h(v) en todas las aristas. */
    private static void verificarAdmisibleYConsistente(Grafo g, Heuristica h) {
        DijkstraShortestPath<Integer, DefaultWeightedEdge> ref = new DijkstraShortestPath<>(Verificar.aJGraphT(g));
        for (int t = 0; t < g.numNodos(); t += 7) {
            var arbol = ref.getPaths(t);
            for (int n = 0; n < g.numNodos(); n++) {
                final int nodo = n;
                final int destino = t;
                double real = arbol.getWeight(n);
                double estimada = Pendiente.ejecutar(() -> h.estimar(nodo, destino));
                assertTrue(estimada <= real + 1e-6, h.nombre() + ": h(" + n + ")=" + estimada + " > real " + real);
            }
            for (Arista a : g.getAristas()) {
                double hu = h.estimar(a.getOrigen(), t);
                double hv = h.estimar(a.getDestino(), t);
                assertTrue(hu <= a.getPeso() + hv + 1e-6, "no consistente en " + a);
                assertTrue(hv <= a.getPeso() + hu + 1e-6, "no consistente en " + a);
            }
        }
    }
}
