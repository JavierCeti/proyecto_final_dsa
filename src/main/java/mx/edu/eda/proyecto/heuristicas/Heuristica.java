package mx.edu.eda.proyecto.heuristicas;

/**
 * Heurística h(n) para A*: una estimación del costo de llegar del nodo {@code n} al destino.
 *
 * <p>Para que A* devuelva el camino óptimo, la heurística debe ser <b>admisible</b>:
 * h(n) ≤ h*(n), donde h*(n) es el costo real mínimo de n al destino. Si además es
 * <b>consistente</b> (h(u) ≤ w(u,v) + h(v) para cada arista), ningún nodo cerrado necesita
 * reabrirse. Las demostraciones de cada implementación están en su Javadoc y en
 * {@code docs/heuristicas.md}.</p>
 *
 * <p><b>Responsable:</b> Integrante B (Aldo Ricoy).</p>
 */
public interface Heuristica {

    /**
     * @return nombre corto, p. ej. "haversine"
     */
    String nombre();

    /**
     * Estimación del costo de {@code nodo} a {@code destino}, en metros.
     *
     * @param nodo    índice del nodo actual
     * @param destino índice del nodo meta
     * @return h(nodo) ≥ 0
     */
    double estimar(int nodo, int destino);
}
