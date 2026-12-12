package mx.edu.eda.proyecto.busqueda;

/**
 * Resultado de la búsqueda en profundidad limitada (Russell y Norvig, cap. 3).
 */
public enum EstadoDLS {
    /** Se encontró un camino al destino con a lo sumo L aristas. */
    SOLUCION,
    /** No hay camino: se exploró todo lo alcanzable sin que el límite cortara ninguna rama. */
    FALLO,
    /** No se encontró camino, pero al menos una rama se cortó por llegar al límite L: con un L mayor podría haberlo. */
    CORTE
}
