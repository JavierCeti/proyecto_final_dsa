package mx.edu.eda.proyecto.busqueda;

import mx.edu.eda.proyecto.modelo.Grafo;

/**
 * Código común de las búsquedas: validación de argumentos y límite de expansiones.
 *
 * <p>El límite sirve para los experimentos en el escenario A: DFS, DLS e IDS pueden tardar
 * demasiado, así que al llegar a {@code limiteExpansiones} nodos expandidos el algoritmo
 * se detiene y marca el resultado con {@code setTerminado(false)} ("no terminó").
 * Por defecto no hay límite.</p>
 *
 * <p>Uso dentro de un algoritmo:</p>
 * <pre>
 *   expandidos++;
 *   if (excedeLimite(expandidos)) {
 *       resultado.setTerminado(false);
 *       return resultado;   // o cortar el ciclo
 *   }
 * </pre>
 */
public abstract class BusquedaBase implements AlgoritmoBusqueda {

    /** Máximo de nodos expandidos antes de rendirse. */
    protected long limiteExpansiones = Long.MAX_VALUE;

    /**
     * Fija el máximo de nodos expandidos.
     *
     * @param limite número máximo de expansiones ({@code Long.MAX_VALUE} = sin límite)
     */
    public void setLimiteExpansiones(long limite) {
        if (limite <= 0) {
            throw new IllegalArgumentException("El límite debe ser positivo");
        }
        this.limiteExpansiones = limite;
    }

    /** @return límite actual de nodos expandidos */
    public long getLimiteExpansiones() {
        return limiteExpansiones;
    }

    /**
     * @param expandidos nodos expandidos hasta ahora
     * @return {@code true} si ya se rebasó el límite
     */
    protected boolean excedeLimite(long expandidos) {
        return expandidos > limiteExpansiones;
    }

    /**
     * Lanza {@link IllegalArgumentException} si el origen o el destino no existen.
     *
     * @param grafo   grafo
     * @param origen  nodo inicial
     * @param destino nodo meta
     */
    protected static void validar(Grafo grafo, int origen, int destino) {
        if (grafo == null) {
            throw new IllegalArgumentException("El grafo es null");
        }
        if (!grafo.existeNodo(origen)) {
            throw new IllegalArgumentException("Origen inexistente: " + origen);
        }
        if (!grafo.existeNodo(destino)) {
            throw new IllegalArgumentException("Destino inexistente: " + destino);
        }
    }
}
