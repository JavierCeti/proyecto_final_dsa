package mx.edu.eda.proyecto.modelo;

/**
 * Par (nodo, prioridad) para guardar en una {@code PriorityQueue}. Lo usan A* (prioridad = f),
 * Dijkstra (prioridad = distancia) y Prim (prioridad = clave).
 *
 * <p>Como {@code PriorityQueue} no tiene la operación "disminuir clave", cuando un nodo mejora
 * se mete una entrada nueva y la vieja se descarta al sacarla (si el nodo ya está cerrado o
 * su prioridad ya no coincide). A esto se le llama <i>borrado perezoso</i>.</p>
 *
 * <p>Ordena por prioridad y, si empatan, por índice de nodo, para que el resultado sea
 * determinista.</p>
 */
public class EntradaCola implements Comparable<EntradaCola> {

    private final int nodo;
    private final double prioridad;

    /**
     * @param nodo      índice del nodo
     * @param prioridad valor por el que se ordena (menor sale primero)
     */
    public EntradaCola(int nodo, double prioridad) {
        this.nodo = nodo;
        this.prioridad = prioridad;
    }

    /** @return índice del nodo */
    public int getNodo() {
        return nodo;
    }

    /** @return prioridad (f, distancia o clave) */
    public double getPrioridad() {
        return prioridad;
    }

    @Override
    public int compareTo(EntradaCola otra) {
        int c = Double.compare(prioridad, otra.prioridad);
        return c != 0 ? c : Integer.compare(nodo, otra.nodo);
    }

    @Override
    public String toString() {
        return "(" + nodo + ", " + prioridad + ")";
    }
}
