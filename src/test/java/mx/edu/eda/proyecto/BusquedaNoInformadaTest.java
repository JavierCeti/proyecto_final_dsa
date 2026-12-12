package mx.edu.eda.proyecto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import org.jgrapht.alg.connectivity.ConnectivityInspector;
import org.jgrapht.alg.shortestpath.BFSShortestPath;
import org.jgrapht.Graph;
import org.jgrapht.graph.DefaultWeightedEdge;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import mx.edu.eda.proyecto.busqueda.BFS;
import mx.edu.eda.proyecto.busqueda.DFS;
import mx.edu.eda.proyecto.busqueda.DLS;
import mx.edu.eda.proyecto.busqueda.EstadoDLS;
import mx.edu.eda.proyecto.busqueda.IDS;
import mx.edu.eda.proyecto.busqueda.ResultadoBusqueda;
import mx.edu.eda.proyecto.datos.CargadorMiBici;
import mx.edu.eda.proyecto.datos.ConstructorEscenarios;
import mx.edu.eda.proyecto.datos.Escenario;
import mx.edu.eda.proyecto.modelo.Grafo;

/**
 * Especificación de BFS, DFS, DLS e IDS (Avance 1). Las pruebas se omiten mientras el
 * algoritmo sea un TODO.
 */
class BusquedaNoInformadaTest {

    // ---------------------------------------------------------------- BFS (Integrante A)

    @Test
    void bfsEncuentraElCaminoConMenosAristas() {
        Grafo g = GrafosDePrueba.seisNodos();
        ResultadoBusqueda r = Pendiente.ejecutar(() -> new BFS().buscar(g, 0, 4));
        Verificar.caminoValido(g, r, 0, 4);
        assertEquals(List.of(0, 5, 4), r.getCamino());
        assertEquals(2, r.getNumAristas());
        assertEquals(23.0, r.getCosto(), 1e-9, "BFS minimiza aristas, no peso");
        assertTrue(r.getNodosExpandidos() > 0);
        assertTrue(r.getFronteraMaxima() > 0);
    }

    @Test
    void bfsOrigenIgualADestino() {
        Grafo g = GrafosDePrueba.seisNodos();
        ResultadoBusqueda r = Pendiente.ejecutar(() -> new BFS().buscar(g, 3, 3));
        assertEquals(List.of(3), r.getCamino());
        assertEquals(0, r.getNumAristas());
        assertEquals(0.0, r.getCosto());
    }

    @Test
    void bfsGrafoDesconectadoNoHayCamino() {
        Grafo g = GrafosDePrueba.desconectado();
        Verificar.sinCamino(Pendiente.ejecutar(() -> new BFS().buscar(g, 0, 3)));
        Verificar.sinCamino(Pendiente.ejecutar(() -> new BFS().buscar(g, 0, 5)));
    }

    @Test
    void bfsNodoInexistenteLanzaExcepcion() {
        Grafo g = GrafosDePrueba.seisNodos();
        Pendiente.lanza(IllegalArgumentException.class, () -> new BFS().buscar(g, 0, 99));
        Pendiente.lanza(IllegalArgumentException.class, () -> new BFS().buscar(g, -1, 2));
    }

    @Test
    void bfsGrafoDeUnSoloNodo() {
        Grafo g = GrafosDePrueba.unNodo();
        ResultadoBusqueda r = Pendiente.ejecutar(() -> new BFS().buscar(g, 0, 0));
        assertEquals(List.of(0), r.getCamino());
    }

    @Test
    void bfsAlcanzablesConKTrayectos() {
        Grafo g = GrafosDePrueba.lineal(6, 1.0);
        BFS bfs = new BFS();
        assertEquals(List.of(0), Pendiente.ejecutar(() -> bfs.alcanzables(g, 0, 0)));
        assertEquals(List.of(0, 1, 2), Pendiente.ejecutar(() -> bfs.alcanzables(g, 0, 2)));
        assertEquals(List.of(2, 1, 3, 0, 4, 5), Pendiente.ejecutar(() -> bfs.alcanzables(g, 2, 10)));
    }

    @Test
    void bfsCoincideConJGraphTEnUnaCuadricula() {
        Grafo g = GrafosDePrueba.cuadriculaConDiagonales(12);
        Graph<Integer, DefaultWeightedEdge> j = Verificar.aJGraphT(g);
        BFSShortestPath<Integer, DefaultWeightedEdge> referencia = new BFSShortestPath<>(j);
        Random azar = new Random(42);
        for (int i = 0; i < 20; i++) {
            int o = azar.nextInt(g.numNodos());
            int d = azar.nextInt(g.numNodos());
            ResultadoBusqueda r = Pendiente.ejecutar(() -> new BFS().buscar(g, o, d));
            Verificar.caminoValido(g, r, o, d);
            assertEquals(referencia.getPath(o, d).getLength(), r.getNumAristas());
        }
    }

    // ---------------------------------------------------------------- DFS (Integrante B)

    @ParameterizedTest(name = "recursivo = {0}")
    @ValueSource(booleans = {true, false})
    void dfsEncuentraUnCaminoValido(boolean recursivo) {
        Grafo g = GrafosDePrueba.seisNodos();
        ResultadoBusqueda r = Pendiente.ejecutar(() -> new DFS(recursivo).buscar(g, 0, 4));
        Verificar.caminoValido(g, r, 0, 4);
    }

    @ParameterizedTest(name = "recursivo = {0}")
    @ValueSource(booleans = {true, false})
    void dfsCasosBorde(boolean recursivo) {
        Grafo g = GrafosDePrueba.desconectado();
        Verificar.sinCamino(Pendiente.ejecutar(() -> new DFS(recursivo).buscar(g, 0, 4)));
        assertEquals(List.of(1), Pendiente.ejecutar(() -> new DFS(recursivo).buscar(g, 1, 1)).getCamino());
        Pendiente.lanza(IllegalArgumentException.class, () -> new DFS(recursivo).buscar(g, 0, 6));
    }

    @ParameterizedTest(name = "recursivo = {0}")
    @ValueSource(booleans = {true, false})
    void dfsComponentesDeGrafoDesconectado(boolean recursivo) {
        List<List<Integer>> comps = Pendiente.ejecutar(() -> new DFS(recursivo).componentes(GrafosDePrueba.desconectado()));
        assertEquals(3, comps.size());
        assertEquals(List.of(0, 1, 2), ordenada(comps.get(0)));
        assertEquals(List.of(3, 4), ordenada(comps.get(1)));
        assertEquals(List.of(5), comps.get(2));
        assertEquals(0, comps.get(0).get(0), "cada componente empieza por su nodo menor");
    }

    @ParameterizedTest(name = "recursivo = {0}")
    @ValueSource(booleans = {true, false})
    void dfsComponentesDelEscenarioBCoincidenConJGraphT(boolean recursivo) throws IOException {
        Escenario b = ConstructorEscenarios.construirB(
                CargadorMiBici.cargar(ConstructorEscenarios.CARPETA_CRUDOS.resolve(ConstructorEscenarios.ARCHIVO_ESTACIONES)),
                ConstructorEscenarios.RADIO_B_METROS);
        List<List<Integer>> comps = Pendiente.ejecutar(() -> new DFS(recursivo).componentes(b.getGrafo()));
        List<java.util.Set<Integer>> esperadas = new ConnectivityInspector<>(Verificar.aJGraphT(b.getGrafo())).connectedSets();
        assertEquals(esperadas.size(), comps.size());
        assertEquals(6, comps.size());
        int total = 0;
        for (List<Integer> c : comps) {
            total += c.size();
        }
        assertEquals(b.getGrafo().numNodos(), total, "cada nodo en exactamente una componente");
    }

    @Test
    void dfsRespetaElLimiteDeExpansiones() {
        Grafo g = GrafosDePrueba.lineal(50, 1.0);
        DFS dfs = new DFS(false);
        dfs.setLimiteExpansiones(5);
        ResultadoBusqueda r = Pendiente.ejecutar(() -> dfs.buscar(g, 0, 49));
        assertFalse(r.isTerminado());
        assertTrue(r.getNodosExpandidos() <= 6);
    }

    // ---------------------------------------------------------------- DLS (Integrante A)

    @Test
    void dlsSolucionDentroDelLimite() {
        Grafo g = GrafosDePrueba.lineal(5, 1.0);
        ResultadoBusqueda r = Pendiente.ejecutar(() -> new DLS(4).buscar(g, 0, 4));
        assertEquals(EstadoDLS.SOLUCION, r.getEstado());
        Verificar.caminoValido(g, r, 0, 4);
        assertEquals(4, r.getNumAristas());
    }

    @Test
    void dlsCorteCuandoElLimiteNoAlcanza() {
        Grafo g = GrafosDePrueba.lineal(5, 1.0);
        ResultadoBusqueda r = Pendiente.ejecutar(() -> new DLS(3).buscar(g, 0, 4));
        assertEquals(EstadoDLS.CORTE, r.getEstado());
        Verificar.sinCamino(r);
    }

    @Test
    void dlsFalloCuandoNoHayCamino() {
        Grafo g = GrafosDePrueba.desconectado();
        ResultadoBusqueda r = Pendiente.ejecutar(() -> new DLS(5).buscar(g, 0, 3));
        assertEquals(EstadoDLS.FALLO, r.getEstado());
        Verificar.sinCamino(r);
    }

    @Test
    void dlsLimiteCero() {
        Grafo g = GrafosDePrueba.seisNodos();
        assertEquals(EstadoDLS.CORTE, Pendiente.ejecutar(() -> new DLS(0).buscar(g, 0, 1)).getEstado());
        ResultadoBusqueda mismo = Pendiente.ejecutar(() -> new DLS(0).buscar(g, 2, 2));
        assertEquals(EstadoDLS.SOLUCION, mismo.getEstado());
        assertEquals(List.of(2), mismo.getCamino());
        assertEquals(EstadoDLS.SOLUCION,
                Pendiente.ejecutar(() -> new DLS(0).buscar(GrafosDePrueba.unNodo(), 0, 0)).getEstado());
    }

    @Test
    void dlsNoPierdeSolucionesPorEstadosRepetidos() {
        // 0-1, 1-2, 0-2, 2-3. Si DFS entra primero por 0-1-2, el nodo 2 queda en profundidad 2 = L
        // y se corta. Un DLS con visitado[] simple ya no vuelve a 2 por 0-2 y reporta CORTE,
        // aunque 0-2-3 tiene 2 aristas.
        Grafo g = new Grafo();
        for (int i = 0; i < 4; i++) {
            g.agregarNodo(i, 20.0, -103.0 + i * 0.001, null);
        }
        g.agregarArista(0, 1, 1);
        g.agregarArista(1, 2, 1);
        g.agregarArista(0, 2, 1);
        g.agregarArista(2, 3, 1);
        ResultadoBusqueda r = Pendiente.ejecutar(() -> new DLS(2).buscar(g, 0, 3));
        assertEquals(EstadoDLS.SOLUCION, r.getEstado());
        assertEquals(List.of(0, 2, 3), r.getCamino());
    }

    @Test
    void dlsEsSolucionSiYSoloSiBfsCabeEnElLimite() {
        Grafo g = GrafosDePrueba.cuadriculaConDiagonales(10);
        Random azar = new Random(7);
        for (int i = 0; i < 25; i++) {
            int o = azar.nextInt(g.numNodos());
            int d = azar.nextInt(g.numNodos());
            int limite = azar.nextInt(12);
            int minimo = Pendiente.ejecutar(() -> new BFS().buscar(g, o, d)).getNumAristas();
            ResultadoBusqueda r = Pendiente.ejecutar(() -> new DLS(limite).buscar(g, o, d));
            if (minimo <= limite) {
                assertEquals(EstadoDLS.SOLUCION, r.getEstado(), o + "→" + d + " L=" + limite);
                Verificar.caminoValido(g, r, o, d);
                assertTrue(r.getNumAristas() <= limite);
            } else {
                assertEquals(EstadoDLS.CORTE, r.getEstado(), o + "→" + d + " L=" + limite);
            }
        }
    }

    // ---------------------------------------------------------------- IDS (Integrante B)

    @Test
    void idsEncuentraLaMismaProfundidadQueBfs() {
        Grafo g = GrafosDePrueba.seisNodos();
        ResultadoBusqueda r = Pendiente.ejecutar(() -> new IDS(10).buscar(g, 0, 4));
        assertEquals(EstadoDLS.SOLUCION, r.getEstado());
        Verificar.caminoValido(g, r, 0, 4);
        assertEquals(2, r.getNumAristas());
        assertEquals(3, r.getGeneradosPorIteracion().size(), "iteraciones L = 0, 1, 2");
        List<Long> porIter = r.getGeneradosPorIteracion();
        for (int i = 1; i < porIter.size(); i++) {
            assertTrue(porIter.get(i) >= porIter.get(i - 1), "cada iteración genera al menos lo de la anterior");
        }
    }

    @Test
    void idsFalloYCorte() {
        assertEquals(EstadoDLS.FALLO,
                Pendiente.ejecutar(() -> new IDS(20).buscar(GrafosDePrueba.desconectado(), 0, 3)).getEstado());
        ResultadoBusqueda corte = Pendiente.ejecutar(() -> new IDS(3).buscar(GrafosDePrueba.lineal(6, 1.0), 0, 5));
        assertEquals(EstadoDLS.CORTE, corte.getEstado());
        assertEquals(4, corte.getGeneradosPorIteracion().size());
        ResultadoBusqueda mismo = Pendiente.ejecutar(() -> new IDS(5).buscar(GrafosDePrueba.unNodo(), 0, 0));
        assertEquals(EstadoDLS.SOLUCION, mismo.getEstado());
        assertEquals(1, mismo.getGeneradosPorIteracion().size());
    }

    @Test
    void idsCoincideConBfsEnParesAleatorios() {
        Grafo g = GrafosDePrueba.cuadriculaConDiagonales(10);
        Random azar = new Random(11);
        for (int i = 0; i < 15; i++) {
            int o = azar.nextInt(g.numNodos());
            int d = azar.nextInt(g.numNodos());
            ResultadoBusqueda bfs = Pendiente.ejecutar(() -> new BFS().buscar(g, o, d));
            ResultadoBusqueda ids = Pendiente.ejecutar(() -> new IDS(40).buscar(g, o, d));
            assertEquals(bfs.getNumAristas(), ids.getNumAristas());
            assertEquals(bfs.getNumAristas() + 1, ids.getGeneradosPorIteracion().size());
        }
    }

    private static List<Integer> ordenada(List<Integer> lista) {
        ArrayList<Integer> copia = new ArrayList<>(lista);
        copia.sort(null);
        return copia;
    }
}
