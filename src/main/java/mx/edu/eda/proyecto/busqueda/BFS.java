package mx.edu.eda.proyecto.busqueda;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;

import mx.edu.eda.proyecto.modelo.Arista;
import mx.edu.eda.proyecto.modelo.Grafo;

/**
 * Búsqueda en anchura (BFS). <b>Responsable: Integrante A (Javier Reynoso).</b>
 *
 * <p>Explora por niveles con una cola FIFO ({@code ArrayDeque}). Devuelve el camino con el
 * <b>menor número de aristas</b> (no necesariamente el de menor peso) y lo reconstruye con un
 * arreglo de padres. Guía: {@code docs/guia_bfs.md}.</p>
 *
 * <p>Complejidad: tiempo O(V + E), espacio O(V). En términos de árbol de búsqueda:
 * O(b<sup>d</sup>) en tiempo y espacio, donde b es el factor de ramificación y d la
 * profundidad de la solución más somera.</p>
 */
public class BFS extends BusquedaBase {

    @Override
    public String nombre() {
        return "BFS";
    }

    /**
     * Camino con menos aristas de {@code origen} a {@code destino}.
     *
     * <pre>
     * validar(grafo, origen, destino)
     * resultado ← nuevo ResultadoBusqueda(nombre())
     * inicio ← System.nanoTime()
     * padre[0..n-1] ← -1 ;  visitado[0..n-1] ← falso
     * cola ← ArrayDeque vacía
     * visitado[origen] ← verdadero ; cola.agregar(origen) ; generados ← 1
     * mientras cola no esté vacía:
     *     fronteraMaxima ← máx(fronteraMaxima, cola.tamaño)
     *     u ← cola.sacar()
     *     si u = destino: salir del ciclo            // prueba de meta al expandir
     *     expandidos ← expandidos + 1
     *     (opcional) si excedeLimite(expandidos): resultado.setTerminado(falso); salir
     *     para cada arista (u, v) en grafo.vecinos(u):
     *         si no visitado[v]:
     *             visitado[v] ← verdadero ; padre[v] ← u
     *             cola.agregar(v) ; generados ← generados + 1
     * si visitado[destino]:
     *     camino ← reconstruir desde destino siguiendo padre[] hasta origen, y voltear
     *     resultado.fijarCamino(grafo, camino)       // calcula numAristas y costo
     * guardar expandidos, generados, fronteraMaxima y tiempo (System.nanoTime() - inicio)
     * regresar resultado
     * </pre>
     *
     * @param grafo   grafo
     * @param origen  nodo inicial
     * @param destino nodo meta
     * @return resultado con el camino de menos aristas
     */
    @Override
    public ResultadoBusqueda buscar(Grafo grafo, int origen, int destino) {
        validar(grafo, origen, destino);
        ResultadoBusqueda resultado = new ResultadoBusqueda(nombre());
        long inicio = System.nanoTime();

        int n = grafo.numNodos();
        int[] padre = new int[n];
        boolean[] visitado = new boolean[n];
        for (int i = 0; i < n; i++) {
            padre[i] = -1;
        }
        ArrayDeque<Integer> cola = new ArrayDeque<>();
        visitado[origen] = true;
        cola.add(origen);
        long generados = 1;
        long expandidos = 0;
        int fronteraMaxima = 0;

        while (!cola.isEmpty()) {
            fronteraMaxima = Math.max(fronteraMaxima, cola.size());
            int u = cola.poll();
            if (u == destino) {
                break; // prueba de meta al sacar de la cola
            }
            expandidos++;
            if (excedeLimite(expandidos)) {
                resultado.setTerminado(false);
                break;
            }
            for (Arista arista : grafo.vecinos(u)) {
                int v = arista.getDestino();
                if (!visitado[v]) {
                    visitado[v] = true; // se marca al meter, así nadie entra dos veces
                    padre[v] = u;
                    cola.add(v);
                    generados++;
                }
            }
        }

        if (visitado[destino] && resultado.isTerminado()) {
            resultado.fijarCamino(grafo, reconstruir(padre, destino));
        }
        resultado.setNodosExpandidos(expandidos);
        resultado.setNodosGenerados(generados);
        resultado.setFronteraMaxima(fronteraMaxima);
        resultado.setTiempoNs(System.nanoTime() - inicio);
        return resultado;
    }

    /**
     * Nodos alcanzables desde {@code origen} con a lo sumo {@code k} aristas ("trayectos").
     * Incluye al origen (0 trayectos). Responde la pregunta del escenario B: ¿qué estaciones
     * puedo alcanzar con k trayectos de a lo sumo R metros?
     *
     * <pre>
     * nivel[0..n-1] ← -1 ; nivel[origen] ← 0 ; cola ← [origen] ; lista ← [origen]
     * mientras cola no esté vacía:
     *     u ← cola.sacar()
     *     si nivel[u] = k: continuar                  // no seguir más allá de k
     *     para cada vecino v de u:
     *         si nivel[v] = -1:
     *             nivel[v] ← nivel[u] + 1 ; cola.agregar(v) ; lista.agregar(v)
     * regresar lista                                  // en orden de descubrimiento
     * </pre>
     *
     * @param grafo  grafo (normalmente el escenario B)
     * @param origen nodo inicial
     * @param k      número máximo de aristas (k ≥ 0)
     * @return nodos alcanzables en orden BFS, empezando por el origen
     */
    public List<Integer> alcanzables(Grafo grafo, int origen, int k) {
        if (!grafo.existeNodo(origen)) {
            throw new IllegalArgumentException("Origen inexistente: " + origen);
        }
        if (k < 0) {
            throw new IllegalArgumentException("k no puede ser negativo");
        }
        int n = grafo.numNodos();
        int[] nivel = new int[n];
        for (int i = 0; i < n; i++) {
            nivel[i] = -1;
        }
        ArrayList<Integer> alcanzados = new ArrayList<>();
        ArrayDeque<Integer> cola = new ArrayDeque<>();
        nivel[origen] = 0;
        cola.add(origen);
        alcanzados.add(origen);
        while (!cola.isEmpty()) {
            int u = cola.poll();
            if (nivel[u] == k) {
                continue; // ya no se puede dar otro trayecto
            }
            for (Arista arista : grafo.vecinos(u)) {
                int v = arista.getDestino();
                if (nivel[v] == -1) {
                    nivel[v] = nivel[u] + 1;
                    cola.add(v);
                    alcanzados.add(v);
                }
            }
        }
        return alcanzados;
    }

    /**
     * Reconstruye el camino siguiendo {@code padre[]} desde el destino y lo voltea.
     *
     * @param padre   arreglo de padres (-1 en el origen)
     * @param destino nodo final
     * @return camino de origen a destino
     */
    static List<Integer> reconstruir(int[] padre, int destino) {
        ArrayList<Integer> alReves = new ArrayList<>();
        int actual = destino;
        while (actual != -1) {
            alReves.add(actual);
            actual = padre[actual];
        }
        ArrayList<Integer> camino = new ArrayList<>();
        for (int i = alReves.size() - 1; i >= 0; i--) {
            camino.add(alReves.get(i));
        }
        return camino;
    }
}
