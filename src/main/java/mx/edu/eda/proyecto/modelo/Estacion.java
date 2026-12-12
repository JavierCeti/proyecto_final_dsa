package mx.edu.eda.proyecto.modelo;

/**
 * Estación de MiBici, leída del archivo de nomenclatura de datos abiertos.
 * Columnas reales del CSV: {@code id, name, latitude, longitude, dpcapacity}.
 */
public class Estacion {

    private final int id;
    private final String nombre;
    private final double lat;
    private final double lon;
    private final int capacidad;

    /**
     * @param id        id de la estación en MiBici (columna {@code id})
     * @param nombre    nombre, p. ej. "(GDL-001) C. Epigmenio Glez./ Av. 16 de Sept."
     * @param lat       latitud
     * @param lon       longitud
     * @param capacidad número de anclajes (columna {@code dpcapacity})
     */
    public Estacion(int id, String nombre, double lat, double lon, int capacidad) {
        this.id = id;
        this.nombre = nombre;
        this.lat = lat;
        this.lon = lon;
        this.capacidad = capacidad;
    }

    /** @return id de MiBici */
    public int getId() {
        return id;
    }

    /** @return nombre de la estación */
    public String getNombre() {
        return nombre;
    }

    /** @return latitud en grados */
    public double getLat() {
        return lat;
    }

    /** @return longitud en grados */
    public double getLon() {
        return lon;
    }

    /** @return número de anclajes */
    public int getCapacidad() {
        return capacidad;
    }

    /**
     * Código corto que viene entre paréntesis al inicio del nombre, p. ej. "GDL-001".
     *
     * @return el código, o el id como texto si el nombre no lo trae
     */
    public String getCodigo() {
        if (nombre.startsWith("(")) {
            int cierre = nombre.indexOf(')');
            if (cierre > 0) {
                return nombre.substring(1, cierre);
            }
        }
        return String.valueOf(id);
    }

    @Override
    public String toString() {
        return id + " " + nombre;
    }
}
