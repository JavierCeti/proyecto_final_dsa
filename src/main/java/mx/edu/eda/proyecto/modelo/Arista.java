package mx.edu.eda.proyecto.modelo;

/**
 * Arista ponderada entre dos nodos, identificados por su índice interno.
 *
 * <p>El grafo del proyecto es no dirigido. En la lista de adyacencia cada arista
 * aparece dos veces, una en cada sentido; en la lista de aristas únicas
 * ({@link Grafo#getAristas()}) aparece una sola vez.</p>
 *
 * <p>Implementa {@link Comparable} por peso para que Kruskal pueda ordenar las aristas.</p>
 */
public class Arista implements Comparable<Arista> {

    private final int origen;
    private final int destino;
    private final double peso;

    /**
     * Crea una arista.
     *
     * @param origen  índice del nodo origen
     * @param destino índice del nodo destino
     * @param peso    peso en metros (no negativo)
     */
    public Arista(int origen, int destino, double peso) {
        if (peso < 0) {
            throw new IllegalArgumentException("El peso no puede ser negativo: " + peso);
        }
        this.origen = origen;
        this.destino = destino;
        this.peso = peso;
    }

    /** @return índice del nodo origen */
    public int getOrigen() {
        return origen;
    }

    /** @return índice del nodo destino */
    public int getDestino() {
        return destino;
    }

    /** @return peso de la arista en metros */
    public double getPeso() {
        return peso;
    }

    /**
     * Devuelve el extremo opuesto a {@code nodo}.
     *
     * @param nodo uno de los extremos de la arista
     * @return el otro extremo
     */
    public int otroExtremo(int nodo) {
        return nodo == origen ? destino : origen;
    }

    /**
     * Compara por peso; si empatan, por origen y luego por destino, para que el orden
     * sea determinista.
     */
    @Override
    public int compareTo(Arista otra) {
        int c = Double.compare(peso, otra.peso);
        if (c != 0) {
            return c;
        }
        c = Integer.compare(origen, otra.origen);
        if (c != 0) {
            return c;
        }
        return Integer.compare(destino, otra.destino);
    }

    @Override
    public String toString() {
        return "(" + origen + " - " + destino + ", " + String.format("%.2f", peso) + ")";
    }
}
