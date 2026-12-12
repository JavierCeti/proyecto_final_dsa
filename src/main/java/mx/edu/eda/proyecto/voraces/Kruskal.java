package mx.edu.eda.proyecto.voraces;

import java.util.ArrayList;
import java.util.Collections;

import mx.edu.eda.proyecto.modelo.Arista;
import mx.edu.eda.proyecto.modelo.Grafo;

/**
 * Árbol de expansión mínima con Kruskal. <b>Responsable: Integrante A (Javier Reynoso).</b>
 *
 * <p>Estrategia voraz: ordena las aristas de menor a mayor peso y toma cada una si no forma
 * ciclo (sus extremos están en conjuntos distintos del {@link UnionFind}). Si el grafo no es
 * conexo, devuelve el bosque de expansión mínima. Guía: {@code docs/guia_kruskal.md}.</p>
 *
 * <p>Responde la pregunta: ¿cuál es el trazo de ciclovía de longitud mínima que conecta todas
 * las estaciones? (escenario C).</p>
 *
 * <p>Complejidad: O(E log E) por el ordenamiento, más O(E·α(V)) del Union-Find. Espacio O(V + E).</p>
 */
public class Kruskal {

    /**
     * <pre>
     * inicio ← System.nanoTime()
     * resultado ← new ResultadoArbol("Kruskal")
     * aristas ← copia de grafo.getAristas() (new ArrayList&lt;&gt;(...)), ordenada por peso
     *           (Arista implementa Comparable; puedes usar Collections.sort o una PriorityQueue)
     * uf ← new UnionFind(grafo.numNodos())
     * para cada arista (u, v, w) en orden:
     *     si uf.unir(u, v): resultado.agregar(arista)
     *     si resultado tiene V − 1 aristas: salir         // optimización: ya está el árbol
     * resultado.setTiempoNs(System.nanoTime() − inicio)
     * </pre>
     *
     * @param grafo grafo no dirigido
     * @return árbol (o bosque) de expansión mínima
     */
    public ResultadoArbol calcular(Grafo grafo) {
        long inicio = System.nanoTime();
        ResultadoArbol resultado = new ResultadoArbol("Kruskal");
        ArrayList<Arista> aristas = new ArrayList<>(grafo.getAristas()); // copia: no se toca el grafo
        Collections.sort(aristas); // de menor a mayor peso (Arista es Comparable)
        UnionFind conjuntos = new UnionFind(grafo.numNodos());
        int necesarias = grafo.numNodos() - 1;
        for (Arista arista : aristas) {
            if (resultado.getAristas().size() == necesarias) {
                break; // el árbol ya está completo
            }
            if (conjuntos.unir(arista.getOrigen(), arista.getDestino())) {
                resultado.agregar(arista);
            }
        }
        resultado.setTiempoNs(System.nanoTime() - inicio);
        return resultado;
    }
}
