package mx.edu.eda.proyecto.busqueda;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;

import mx.edu.eda.proyecto.modelo.Arista;
import mx.edu.eda.proyecto.modelo.Grafo;

/**
 * Búsqueda en profundidad (DFS), en versión recursiva e iterativa con pila.
 * <b>Responsable: Integrante B (Aldo Ricoy).</b>
 *
 * <p>Ambas versiones controlan los estados repetidos con un arreglo {@code visitado[]}, así
 * que cada nodo se expande a lo sumo una vez. El camino que encuentra DFS es válido, pero
 * <b>no</b> es el más corto. Guía: {@code docs/guia_dfs.md}.</p>
 *
 * <p>La versión recursiva puede desbordar la pila de Java ({@code StackOverflowError}) en el
 * escenario A, porque la recursión puede llegar a miles de niveles. Por eso se ejecuta con
 * {@code -Xss64m} (ya configurado en Surefire) o sólo en el escenario B.</p>
 *
 * <p>Complejidad: tiempo O(V + E), espacio O(V) (con control de repetidos). Como árbol de
 * búsqueda: tiempo O(b<sup>m</sup>) y espacio O(b·m), con m la profundidad máxima.</p>
 */
public class DFS extends BusquedaBase {

    private final boolean recursivo;

    // Estado de la búsqueda en curso (lo comparten buscar y visitar)
    private int[] padre;
    private boolean[] visitado;
    private long expandidos;
    private long generados;
    private int fronteraMaxima;

    /**
     * @param recursivo {@code true} para la versión recursiva, {@code false} para la iterativa con pila
     */
    public DFS(boolean recursivo) {
        this.recursivo = recursivo;
    }

    /** @return {@code true} si es la versión recursiva */
    public boolean esRecursivo() {
        return recursivo;
    }

    @Override
    public String nombre() {
        return recursivo ? "DFS-recursivo" : "DFS-iterativo";
    }

    /**
     * Busca un camino (cualquiera) de {@code origen} a {@code destino}.
     *
     * <p><b>Versión iterativa</b> (pila {@code ArrayDeque} con push/pop):</p>
     * <pre>
     * padre[] ← -1 ; visitado[] ← falso
     * pila.push(origen) ; generados ← 1
     * mientras pila no esté vacía:
     *     fronteraMaxima ← máx(fronteraMaxima, pila.tamaño)
     *     u ← pila.pop()
     *     si visitado[u]: continuar          // pudo entrar dos veces a la pila
     *     visitado[u] ← verdadero
     *     si u = destino: salir
     *     expandidos++ ; si excedeLimite(expandidos): terminado ← falso; salir
     *     para cada vecino v de u:
     *         si no visitado[v]:
     *             padre[v] ← u ; pila.push(v) ; generados++
     * si visitado[destino]: reconstruir el camino con padre[]
     * </pre>
     * <p>Ojo: en la versión iterativa, {@code padre[v]} se puede sobrescribir si v entra dos
     * veces a la pila antes de visitarse. No pasa nada, porque el camino que queda sigue
     * siendo válido.</p>
     *
     * <p><b>Versión recursiva</b>:</p>
     * <pre>
     * visitar(u, profundidad):
     *     visitado[u] ← verdadero
     *     fronteraMaxima ← máx(fronteraMaxima, profundidad + 1)
     *     si u = destino: regresar verdadero
     *     expandidos++ ; si excedeLimite(expandidos): terminado ← falso; regresar falso
     *     para cada vecino v de u:
     *         si no visitado[v]:
     *             padre[v] ← u ; generados++
     *             si visitar(v, profundidad + 1): regresar verdadero
     *     regresar falso
     * </pre>
     *
     * @param grafo   grafo
     * @param origen  nodo inicial
     * @param destino nodo meta
     * @return resultado con un camino válido (no necesariamente el más corto)
     */
    @Override
    public ResultadoBusqueda buscar(Grafo grafo, int origen, int destino) {
        validar(grafo, origen, destino);
        ResultadoBusqueda resultado = new ResultadoBusqueda(nombre());
        long inicio = System.nanoTime();

        int n = grafo.numNodos();
        padre = new int[n];
        visitado = new boolean[n];
        for (int i = 0; i < n; i++) {
            padre[i] = -1;
        }
        expandidos = 0;
        generados = 1;
        fronteraMaxima = 0;

        if (recursivo) {
            visitar(grafo, origen, destino, 0, resultado);
        } else {
            ArrayDeque<Integer> pila = new ArrayDeque<>();
            pila.push(origen);
            while (!pila.isEmpty()) {
                fronteraMaxima = Math.max(fronteraMaxima, pila.size());
                int u = pila.pop();
                if (visitado[u]) {
                    continue; // pudo entrar dos veces a la pila
                }
                visitado[u] = true;
                if (u == destino) {
                    break;
                }
                expandidos++;
                if (excedeLimite(expandidos)) {
                    resultado.setTerminado(false);
                    break;
                }
                for (Arista arista : grafo.vecinos(u)) {
                    int v = arista.getDestino();
                    if (!visitado[v]) {
                        padre[v] = u;
                        pila.push(v);
                        generados++;
                    }
                }
            }
        }

        if (visitado[destino] && resultado.isTerminado()) {
            resultado.fijarCamino(grafo, BFS.reconstruir(padre, destino));
        }
        resultado.setNodosExpandidos(expandidos);
        resultado.setNodosGenerados(generados);
        resultado.setFronteraMaxima(fronteraMaxima);
        resultado.setTiempoNs(System.nanoTime() - inicio);
        return resultado;
    }

    /**
     * Componentes conexas del grafo. Responde la pregunta del escenario B: ¿cuántas
     * componentes desconectadas tiene la red de estaciones y cuáles son?
     *
     * <pre>
     * visitado[] ← falso ; componentes ← lista vacía
     * para s desde 0 hasta n-1:
     *     si no visitado[s]:
     *         actual ← lista vacía
     *         recorrer desde s (recursivo o con pila, según el modo) agregando a 'actual'
     *         cada nodo que se marca como visitado
     *         componentes.agregar(actual)
     * regresar componentes
     * </pre>
     *
     * @param grafo grafo
     * @return lista de componentes; cada una es la lista de sus nodos. Las componentes van en
     *         orden de su nodo de menor índice, y cada una empieza por ese nodo.
     */
    public List<List<Integer>> componentes(Grafo grafo) {
        int n = grafo.numNodos();
        boolean[] marcado = new boolean[n];
        List<List<Integer>> componentes = new ArrayList<>();
        for (int s = 0; s < n; s++) {
            if (marcado[s]) {
                continue;
            }
            ArrayList<Integer> actual = new ArrayList<>();
            if (recursivo) {
                recorrerComponente(grafo, s, marcado, actual);
            } else {
                ArrayDeque<Integer> pila = new ArrayDeque<>();
                pila.push(s);
                while (!pila.isEmpty()) {
                    int u = pila.pop();
                    if (marcado[u]) {
                        continue;
                    }
                    marcado[u] = true;
                    actual.add(u);
                    for (Arista arista : grafo.vecinos(u)) {
                        if (!marcado[arista.getDestino()]) {
                            pila.push(arista.getDestino());
                        }
                    }
                }
            }
            componentes.add(actual);
        }
        return componentes;
    }

    /**
     * Paso recursivo de DFS.
     *
     * @return {@code true} si encontró el destino (o si debe detenerse por el límite)
     */
    private boolean visitar(Grafo grafo, int u, int destino, int profundidad, ResultadoBusqueda resultado) {
        visitado[u] = true;
        fronteraMaxima = Math.max(fronteraMaxima, profundidad + 1);
        if (u == destino) {
            return true;
        }
        expandidos++;
        if (excedeLimite(expandidos)) {
            resultado.setTerminado(false);
            return true; // detenerse sin camino
        }
        for (Arista arista : grafo.vecinos(u)) {
            int v = arista.getDestino();
            if (!visitado[v]) {
                padre[v] = u;
                generados++;
                if (visitar(grafo, v, destino, profundidad + 1, resultado)) {
                    return true;
                }
            }
        }
        return false;
    }

    /** Marca recursivamente toda la componente de {@code u}. */
    private void recorrerComponente(Grafo grafo, int u, boolean[] marcado, List<Integer> actual) {
        marcado[u] = true;
        actual.add(u);
        for (Arista arista : grafo.vecinos(u)) {
            int v = arista.getDestino();
            if (!marcado[v]) {
                recorrerComponente(grafo, v, marcado, actual);
            }
        }
    }
}
