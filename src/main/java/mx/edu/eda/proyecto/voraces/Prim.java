package mx.edu.eda.proyecto.voraces;

import java.util.PriorityQueue;

import mx.edu.eda.proyecto.modelo.Arista;
import mx.edu.eda.proyecto.modelo.EntradaCola;
import mx.edu.eda.proyecto.modelo.Grafo;

/**
 * Árbol de expansión mínima con Prim. <b>Responsable: Integrante B (Aldo Ricoy).</b>
 *
 * <p>Estrategia voraz: hace crecer un solo árbol desde una raíz; en cada paso agrega el vértice
 * fuera del árbol con la arista más barata hacia él. Mantiene, por vértice:</p>
 * <ul>
 *   <li>{@code clave[v]}: peso de la arista más barata conocida que une v con el árbol.</li>
 *   <li>{@code padre[v]}: el otro extremo de esa arista.</li>
 * </ul>
 * <p>y un <b>montículo</b> ({@code PriorityQueue<EntradaCola>}) ordenado por clave, con
 * borrado perezoso. Si el grafo no es conexo, al vaciarse el montículo se reinicia desde el
 * siguiente vértice no visitado, así que devuelve el mismo bosque mínimo que Kruskal.
 * Guía: {@code docs/guia_prim.md}.</p>
 *
 * <p>Complejidad: O(E log V) con montículo binario (O(E log E) con borrado perezoso, que es lo
 * mismo asintóticamente porque log E ≤ 2 log V). Espacio O(V + E). En el grafo completo
 * (E ≈ V²/2) es O(V² log V).</p>
 */
public class Prim {

    /**
     * <pre>
     * inicio ← System.nanoTime()
     * resultado ← new ResultadoArbol("Prim")
     * clave[] ← +∞ ; padre[] ← -1 ; enArbol[] ← falso
     * para raiz desde 0 hasta n-1:                    // reinicio para grafos no conexos
     *     si enArbol[raiz]: continuar
     *     clave[raiz] ← 0 ; monticulo.agregar(new EntradaCola(raiz, 0))
     *     mientras monticulo no esté vacío:
     *         u ← monticulo.sacar().getNodo()
     *         si enArbol[u]: continuar               // entrada vieja
     *         enArbol[u] ← verdadero
     *         si padre[u] ≠ -1: resultado.agregar(grafo.buscarArista(padre[u], u))
     *         para cada arista (u, v, w):
     *             si no enArbol[v] y w &lt; clave[v]:
     *                 clave[v] ← w ; padre[v] ← u
     *                 monticulo.agregar(new EntradaCola(v, w))
     * resultado.setTiempoNs(System.nanoTime() − inicio)
     * </pre>
     *
     * @param grafo grafo no dirigido
     * @return árbol (o bosque) de expansión mínima; su peso debe ser igual al de Kruskal
     */
    public ResultadoArbol calcular(Grafo grafo) {
        long inicio = System.nanoTime();
        ResultadoArbol resultado = new ResultadoArbol("Prim");
        int n = grafo.numNodos();
        double[] clave = new double[n];
        int[] padre = new int[n];
        boolean[] enArbol = new boolean[n];
        for (int i = 0; i < n; i++) {
            clave[i] = Double.POSITIVE_INFINITY;
            padre[i] = -1;
        }
        PriorityQueue<EntradaCola> monticulo = new PriorityQueue<>();

        for (int raiz = 0; raiz < n; raiz++) { // reinicio para grafos no conexos
            if (enArbol[raiz]) {
                continue;
            }
            clave[raiz] = 0;
            monticulo.add(new EntradaCola(raiz, 0));
            while (!monticulo.isEmpty()) {
                int u = monticulo.poll().getNodo();
                if (enArbol[u]) {
                    continue; // entrada vieja
                }
                enArbol[u] = true;
                if (padre[u] != -1) {
                    resultado.agregar(grafo.buscarArista(padre[u], u));
                }
                for (Arista arista : grafo.vecinos(u)) {
                    int v = arista.getDestino();
                    if (!enArbol[v] && arista.getPeso() < clave[v]) {
                        clave[v] = arista.getPeso(); // sólo el peso de la arista, no la distancia acumulada
                        padre[v] = u;
                        monticulo.add(new EntradaCola(v, arista.getPeso()));
                    }
                }
            }
        }
        resultado.setTiempoNs(System.nanoTime() - inicio);
        return resultado;
    }
}
