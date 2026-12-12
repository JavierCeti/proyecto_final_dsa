package mx.edu.eda.proyecto.datos;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;

import mx.edu.eda.proyecto.modelo.Estacion;
import mx.edu.eda.proyecto.modelo.Grafo;

/**
 * Un grafo listo para los algoritmos y las estaciones MiBici que contiene.
 *
 * <p>{@code nodoDeEstacion[i]} es el índice del nodo del grafo donde está anclada
 * {@code estaciones.get(i)}:</p>
 * <ul>
 *   <li>Escenario A: el nodo vial más cercano a la estación.</li>
 *   <li>Escenarios B y C: el nodo i es la estación i.</li>
 * </ul>
 */
public class Escenario {

    private final String nombre;
    private final Grafo grafo;
    private final List<Estacion> estaciones;
    private final int[] nodoDeEstacion;
    private final double[] distanciaAnclaje;
    private final int nodosDescartados;
    private final int componentesOriginales;

    /**
     * @param nombre                nombre corto ("A", "B" o "C")
     * @param grafo                 el grafo
     * @param estaciones            estaciones incluidas
     * @param nodoDeEstacion        nodo del grafo de cada estación
     * @param distanciaAnclaje      metros de la estación a su nodo (0 en B y C)
     * @param nodosDescartados      nodos que se quitaron por no estar en la componente mayor
     * @param componentesOriginales componentes conexas antes del recorte
     */
    public Escenario(String nombre, Grafo grafo, List<Estacion> estaciones, int[] nodoDeEstacion,
            double[] distanciaAnclaje, int nodosDescartados, int componentesOriginales) {
        this.nombre = nombre;
        this.grafo = grafo;
        this.estaciones = estaciones;
        this.nodoDeEstacion = nodoDeEstacion;
        this.distanciaAnclaje = distanciaAnclaje;
        this.nodosDescartados = nodosDescartados;
        this.componentesOriginales = componentesOriginales;
    }

    /** @return nombre del escenario */
    public String getNombre() {
        return nombre;
    }

    /** @return el grafo */
    public Grafo getGrafo() {
        return grafo;
    }

    /** @return estaciones incluidas en el escenario */
    public List<Estacion> getEstaciones() {
        return estaciones;
    }

    /**
     * @param indiceEstacion posición en {@link #getEstaciones()}
     * @return índice del nodo del grafo donde está la estación
     */
    public int nodoDe(int indiceEstacion) {
        return nodoDeEstacion[indiceEstacion];
    }

    /**
     * @param indiceEstacion posición en {@link #getEstaciones()}
     * @return metros entre la estación y su nodo ancla
     */
    public double distanciaAnclaje(int indiceEstacion) {
        return distanciaAnclaje[indiceEstacion];
    }

    /** @return nodos descartados al quedarse con la componente conexa mayor */
    public int getNodosDescartados() {
        return nodosDescartados;
    }

    /** @return número de componentes conexas antes del recorte */
    public int getComponentesOriginales() {
        return componentesOriginales;
    }

    /**
     * Busca estaciones por id exacto o por texto contenido en el nombre, sin distinguir
     * mayúsculas ni acentos.
     *
     * @param texto id (p. ej. "2"), código (p. ej. "GDL-001") o parte del nombre
     * @return posiciones en {@link #getEstaciones()} que coinciden (vacía si ninguna)
     */
    public List<Integer> buscarEstaciones(String texto) {
        ArrayList<Integer> encontradas = new ArrayList<>();
        String buscado = normalizar(texto.trim());
        if (buscado.isEmpty()) {
            return encontradas;
        }
        // Primero el id exacto
        for (int i = 0; i < estaciones.size(); i++) {
            if (String.valueOf(estaciones.get(i).getId()).equals(buscado)) {
                encontradas.add(i);
                return encontradas;
            }
        }
        for (int i = 0; i < estaciones.size(); i++) {
            if (normalizar(estaciones.get(i).getNombre()).contains(buscado)) {
                encontradas.add(i);
            }
        }
        return encontradas;
    }

    private static String normalizar(String s) {
        String sinAcentos = Normalizer.normalize(s, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        return sinAcentos.toLowerCase();
    }

    @Override
    public String toString() {
        return "Escenario " + nombre + ": " + grafo.numNodos() + " nodos, " + grafo.numAristas()
                + " aristas, " + estaciones.size() + " estaciones";
    }
}
