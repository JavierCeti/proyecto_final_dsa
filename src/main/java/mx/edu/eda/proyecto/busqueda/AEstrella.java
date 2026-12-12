package mx.edu.eda.proyecto.busqueda;

import java.util.PriorityQueue;

import mx.edu.eda.proyecto.heuristicas.Heuristica;
import mx.edu.eda.proyecto.modelo.Arista;
import mx.edu.eda.proyecto.modelo.EntradaCola;
import mx.edu.eda.proyecto.modelo.Grafo;

/**
 * Búsqueda A*. <b>Responsable: Integrante A (Javier Reynoso).</b>
 *
 * <p>Expande primero el nodo con menor f(n) = g(n) + h(n), donde g(n) es el costo real desde
 * el origen y h(n) la estimación de la {@link Heuristica} hasta el destino. Usa:</p>
 * <ul>
 *   <li><b>Lista abierta:</b> {@code PriorityQueue<EntradaCola>} ordenada por f.</li>
 *   <li><b>Lista cerrada:</b> {@code boolean[] cerrado}, nodos ya expandidos.</li>
 * </ul>
 * <p>Con una heurística admisible y consistente devuelve el camino de <b>menor costo en
 * metros</b>. Con {@code HeuristicaCero} es Dijkstra. Guía: {@code docs/guia_aestrella.md}.</p>
 *
 * <p>Complejidad: en el peor caso, como Dijkstra, O((V + E) log V) en tiempo y O(V) en
 * espacio. Una buena heurística reduce los nodos expandidos, pero no la cota del peor caso.</p>
 */
public class AEstrella extends BusquedaBase {

    private final Heuristica heuristica;

    /**
     * @param heuristica heurística admisible
     */
    public AEstrella(Heuristica heuristica) {
        this.heuristica = heuristica;
    }

    /** @return la heurística que usa */
    public Heuristica getHeuristica() {
        return heuristica;
    }

    @Override
    public String nombre() {
        return "A*-" + heuristica.nombre();
    }

    /**
     * <pre>
     * validar(grafo, origen, destino)
     * g[0..n-1] ← +∞ ; padre[] ← -1 ; cerrado[] ← falso
     * g[origen] ← 0
     * abierta ← PriorityQueue&lt;EntradaCola&gt;
     * abierta.agregar(new EntradaCola(origen, 0 + h(origen))) ; generados ← 1
     * mientras abierta no esté vacía:
     *     fronteraMaxima ← máx(fronteraMaxima, abierta.tamaño)
     *     u ← abierta.sacar().getNodo()
     *     si cerrado[u]: continuar                    // entrada vieja (borrado perezoso)
     *     si u = destino: salir                       // prueba de meta AL SACAR, no al generar
     *     cerrado[u] ← verdadero ; expandidos++
     *     para cada arista (u, v, w):
     *         si cerrado[v]: continuar
     *         nuevoG ← g[u] + w
     *         si nuevoG &lt; g[v]:
     *             g[v] ← nuevoG ; padre[v] ← u
     *             abierta.agregar(new EntradaCola(v, nuevoG + h(v, destino))) ; generados++
     * si g[destino] &lt; +∞: reconstruir el camino con padre[] y fijarCamino(grafo, camino)
     * guardar métricas y tiempo
     * </pre>
     *
     * @param grafo   grafo con pesos no negativos
     * @param origen  nodo inicial
     * @param destino nodo meta
     * @return resultado con el camino de costo mínimo
     */
    @Override
    public ResultadoBusqueda buscar(Grafo grafo, int origen, int destino) {
        validar(grafo, origen, destino);
        ResultadoBusqueda resultado = new ResultadoBusqueda(nombre());
        long inicio = System.nanoTime();

        int n = grafo.numNodos();
        double[] g = new double[n];
        int[] padre = new int[n];
        boolean[] cerrado = new boolean[n];
        for (int i = 0; i < n; i++) {
            g[i] = Double.POSITIVE_INFINITY;
            padre[i] = -1;
        }
        g[origen] = 0;
        PriorityQueue<EntradaCola> abierta = new PriorityQueue<>();
        abierta.add(new EntradaCola(origen, heuristica.estimar(origen, destino)));
        long generados = 1;
        long expandidos = 0;
        int fronteraMaxima = 0;
        boolean llego = false;

        while (!abierta.isEmpty()) {
            fronteraMaxima = Math.max(fronteraMaxima, abierta.size());
            int u = abierta.poll().getNodo();
            if (cerrado[u]) {
                continue; // entrada vieja (borrado perezoso)
            }
            if (u == destino) {
                llego = true; // prueba de meta al SACAR
                break;
            }
            cerrado[u] = true;
            expandidos++;
            if (excedeLimite(expandidos)) {
                resultado.setTerminado(false);
                break;
            }
            for (Arista arista : grafo.vecinos(u)) {
                int v = arista.getDestino();
                if (cerrado[v]) {
                    continue;
                }
                double nuevoG = g[u] + arista.getPeso();
                if (nuevoG < g[v]) {
                    g[v] = nuevoG;
                    padre[v] = u;
                    abierta.add(new EntradaCola(v, nuevoG + heuristica.estimar(v, destino)));
                    generados++;
                }
            }
        }

        if (llego) {
            resultado.fijarCamino(grafo, BFS.reconstruir(padre, destino));
        }
        resultado.setNodosExpandidos(expandidos);
        resultado.setNodosGenerados(generados);
        resultado.setFronteraMaxima(fronteraMaxima);
        resultado.setTiempoNs(System.nanoTime() - inicio);
        return resultado;
    }
}
