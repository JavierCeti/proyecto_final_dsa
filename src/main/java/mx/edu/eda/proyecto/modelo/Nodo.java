package mx.edu.eda.proyecto.modelo;

/**
 * Vértice del grafo con coordenadas geográficas.
 *
 * <p>Cada nodo tiene dos identificadores:</p>
 * <ul>
 *   <li>{@code id}: índice interno de 0 a n-1. Los algoritmos usan este número para
 *       indexar arreglos como {@code padre[]}, {@code visitado[]} o {@code g[]}.</li>
 *   <li>{@code idExterno}: identificador en la fuente original, el id del nodo OSM o
 *       el id de la estación MiBici.</li>
 * </ul>
 */
public class Nodo {

    private final int id;
    private final long idExterno;
    private final double lat;
    private final double lon;
    private final String nombre;

    /**
     * Crea un nodo.
     *
     * @param id        índice interno (0..n-1)
     * @param idExterno id en la fuente original (OSM o MiBici)
     * @param lat       latitud en grados
     * @param lon       longitud en grados
     * @param nombre    nombre legible (puede ser {@code null} para nodos viales)
     */
    public Nodo(int id, long idExterno, double lat, double lon, String nombre) {
        this.id = id;
        this.idExterno = idExterno;
        this.lat = lat;
        this.lon = lon;
        this.nombre = nombre;
    }

    /** @return índice interno del nodo (0..n-1) */
    public int getId() {
        return id;
    }

    /** @return id del nodo en la fuente original */
    public long getIdExterno() {
        return idExterno;
    }

    /** @return latitud en grados */
    public double getLat() {
        return lat;
    }

    /** @return longitud en grados */
    public double getLon() {
        return lon;
    }

    /** @return nombre del nodo, o {@code null} si no tiene */
    public String getNombre() {
        return nombre;
    }

    @Override
    public String toString() {
        String texto = "Nodo " + id + " (ext " + idExterno + ")";
        if (nombre != null) {
            texto += " " + nombre;
        }
        return texto;
    }
}
