package mx.edu.eda.proyecto.voraces;

import java.util.ArrayList;
import java.util.List;

import mx.edu.eda.proyecto.modelo.Arista;

/**
 * Árbol (o bosque) de expansión mínima: sus aristas, su peso total y el tiempo que tomó.
 *
 * <p>Si el grafo es conexo, tiene V − 1 aristas. Si tiene c componentes, es un bosque con
 * V − c aristas.</p>
 */
public class ResultadoArbol {

    private final String algoritmo;
    private final ArrayList<Arista> aristas = new ArrayList<>();
    private double pesoTotal;
    private long tiempoNs;

    /**
     * @param algoritmo nombre del algoritmo ("Kruskal" o "Prim")
     */
    public ResultadoArbol(String algoritmo) {
        this.algoritmo = algoritmo;
    }

    /**
     * Agrega una arista al árbol y suma su peso.
     *
     * @param arista arista elegida
     */
    public void agregar(Arista arista) {
        aristas.add(arista);
        pesoTotal += arista.getPeso();
    }

    /** @return nombre del algoritmo */
    public String getAlgoritmo() {
        return algoritmo;
    }

    /** @return aristas del árbol, en el orden en que se eligieron */
    public List<Arista> getAristas() {
        return aristas;
    }

    /** @return suma de los pesos (metros) */
    public double getPesoTotal() {
        return pesoTotal;
    }

    /** @return tiempo de ejecución en nanosegundos */
    public long getTiempoNs() {
        return tiempoNs;
    }

    /** @param tiempoNs tiempo de ejecución en nanosegundos */
    public void setTiempoNs(long tiempoNs) {
        this.tiempoNs = tiempoNs;
    }

    @Override
    public String toString() {
        return String.format("%s: %d aristas, peso total %.2f m (%.2f km), %.3f ms", algoritmo, aristas.size(),
                pesoTotal, pesoTotal / 1000, tiempoNs / 1e6);
    }
}
