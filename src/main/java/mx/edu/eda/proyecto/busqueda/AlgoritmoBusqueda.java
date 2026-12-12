package mx.edu.eda.proyecto.busqueda;

import mx.edu.eda.proyecto.modelo.Grafo;

/**
 * Interfaz común de los algoritmos de búsqueda de camino entre dos nodos.
 */
public interface AlgoritmoBusqueda {

    /**
     * @return nombre corto para tablas y gráficas, p. ej. "BFS" o "A*-haversine"
     */
    String nombre();

    /**
     * Busca un camino de {@code origen} a {@code destino}.
     *
     * <p>Contrato que verifican las pruebas:</p>
     * <ul>
     *   <li>Si {@code origen} o {@code destino} no existen, lanza {@link IllegalArgumentException}.</li>
     *   <li>Si {@code origen == destino}: camino {@code [origen]}, costo 0 y 0 aristas.</li>
     *   <li>Si no hay camino: camino vacío, costo {@code Double.POSITIVE_INFINITY} y {@code numAristas = -1}.</li>
     *   <li>El camino empieza en {@code origen}, termina en {@code destino} y cada par de nodos
     *       consecutivos está unido por una arista.</li>
     * </ul>
     *
     * @param grafo   grafo donde se busca
     * @param origen  índice del nodo inicial
     * @param destino índice del nodo meta
     * @return el resultado con camino y métricas
     */
    ResultadoBusqueda buscar(Grafo grafo, int origen, int destino);
}
