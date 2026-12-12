package mx.edu.eda.proyecto.voraces;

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
        throw new UnsupportedOperationException("TODO: Aldo Ricoy (Integrante B)");
    }
}
