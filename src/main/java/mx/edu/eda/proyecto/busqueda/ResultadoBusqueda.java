package mx.edu.eda.proyecto.busqueda;

import java.util.ArrayList;
import java.util.List;

import mx.edu.eda.proyecto.modelo.Arista;
import mx.edu.eda.proyecto.modelo.Grafo;

/**
 * Resultado de una búsqueda: el camino y las métricas que pide el PDF.
 *
 * <p>Definiciones que usan todos los algoritmos, para que las comparaciones sean justas:</p>
 * <ul>
 *   <li><b>Nodo expandido</b>: un nodo cuyos vecinos se recorrieron (sale de la frontera y se procesa).</li>
 *   <li><b>Nodo generado</b>: el origen más cada sucesor que se agrega a la frontera (cola, pila,
 *       lista abierta o llamada recursiva). Los vecinos descartados por repetidos no cuentan.</li>
 *   <li><b>Frontera máxima</b>: el tamaño máximo que alcanzó la cola, la pila o la lista abierta.
 *       En las versiones recursivas es la profundidad máxima de la recursión.</li>
 * </ul>
 */
public class ResultadoBusqueda {

    private String algoritmo;
    private List<Integer> camino = new ArrayList<>();
    private double costo = Double.POSITIVE_INFINITY;
    private int numAristas = -1;
    private long nodosExpandidos;
    private long nodosGenerados;
    private int fronteraMaxima;
    private long tiempoNs;
    private EstadoDLS estado;
    private List<Long> generadosPorIteracion = new ArrayList<>();
    private boolean terminado = true;

    /** Crea un resultado vacío (sin camino). */
    public ResultadoBusqueda() {
    }

    /**
     * @param algoritmo nombre del algoritmo que lo produjo
     */
    public ResultadoBusqueda(String algoritmo) {
        this.algoritmo = algoritmo;
    }

    /**
     * Guarda el camino y calcula su número de aristas y su costo con los pesos del grafo.
     * Si el camino está vacío, deja costo infinito y {@code numAristas = -1}.
     *
     * @param grafo  grafo donde está el camino
     * @param camino lista de nodos de origen a destino
     */
    public void fijarCamino(Grafo grafo, List<Integer> camino) {
        this.camino = camino;
        if (camino.isEmpty()) {
            this.numAristas = -1;
            this.costo = Double.POSITIVE_INFINITY;
        } else {
            this.numAristas = camino.size() - 1;
            this.costo = costoDeCamino(grafo, camino);
        }
    }

    /**
     * Suma los pesos de las aristas de un camino.
     *
     * @param grafo  grafo
     * @param camino lista de nodos
     * @return costo total en metros
     * @throws IllegalArgumentException si dos nodos consecutivos no son vecinos
     */
    public static double costoDeCamino(Grafo grafo, List<Integer> camino) {
        double suma = 0;
        for (int i = 0; i + 1 < camino.size(); i++) {
            Arista a = grafo.buscarArista(camino.get(i), camino.get(i + 1));
            if (a == null) {
                throw new IllegalArgumentException("No hay arista entre " + camino.get(i) + " y " + camino.get(i + 1));
            }
            suma += a.getPeso();
        }
        return suma;
    }

    /** @return {@code true} si se encontró un camino */
    public boolean encontrado() {
        return !camino.isEmpty();
    }

    /** @return nombre del algoritmo */
    public String getAlgoritmo() {
        return algoritmo;
    }

    /** @param algoritmo nombre del algoritmo */
    public void setAlgoritmo(String algoritmo) {
        this.algoritmo = algoritmo;
    }

    /** @return camino de origen a destino (vacío si no hay) */
    public List<Integer> getCamino() {
        return camino;
    }

    /** @return costo del camino en metros (infinito si no hay) */
    public double getCosto() {
        return costo;
    }

    /** @param costo costo del camino */
    public void setCosto(double costo) {
        this.costo = costo;
    }

    /** @return número de aristas del camino (-1 si no hay) */
    public int getNumAristas() {
        return numAristas;
    }

    /** @return nodos expandidos */
    public long getNodosExpandidos() {
        return nodosExpandidos;
    }

    /** @param nodosExpandidos nodos expandidos */
    public void setNodosExpandidos(long nodosExpandidos) {
        this.nodosExpandidos = nodosExpandidos;
    }

    /** @return nodos generados */
    public long getNodosGenerados() {
        return nodosGenerados;
    }

    /** @param nodosGenerados nodos generados */
    public void setNodosGenerados(long nodosGenerados) {
        this.nodosGenerados = nodosGenerados;
    }

    /** @return tamaño máximo de la frontera */
    public int getFronteraMaxima() {
        return fronteraMaxima;
    }

    /** @param fronteraMaxima tamaño máximo de la frontera */
    public void setFronteraMaxima(int fronteraMaxima) {
        this.fronteraMaxima = fronteraMaxima;
    }

    /** @return tiempo de ejecución en nanosegundos */
    public long getTiempoNs() {
        return tiempoNs;
    }

    /** @param tiempoNs tiempo en nanosegundos */
    public void setTiempoNs(long tiempoNs) {
        this.tiempoNs = tiempoNs;
    }

    /** @return estado de DLS o IDS ({@code null} en los demás algoritmos) */
    public EstadoDLS getEstado() {
        return estado;
    }

    /** @param estado estado de DLS o IDS */
    public void setEstado(EstadoDLS estado) {
        this.estado = estado;
    }

    /** @return nodos generados en cada iteración de IDS (vacía en los demás) */
    public List<Long> getGeneradosPorIteracion() {
        return generadosPorIteracion;
    }

    /** @param generadosPorIteracion nodos generados por iteración */
    public void setGeneradosPorIteracion(List<Long> generadosPorIteracion) {
        this.generadosPorIteracion = generadosPorIteracion;
    }

    /** @return {@code false} si la búsqueda se detuvo por el límite de expansiones */
    public boolean isTerminado() {
        return terminado;
    }

    /** @param terminado {@code false} si se detuvo por el límite de expansiones */
    public void setTerminado(boolean terminado) {
        this.terminado = terminado;
    }

    @Override
    public String toString() {
        String texto = algoritmo + ": ";
        if (!terminado) {
            texto += "NO TERMINÓ (límite de expansiones) ";
        }
        if (estado != null) {
            texto += estado + " ";
        }
        texto += encontrado()
                ? String.format("costo %.1f m, %d aristas", costo, numAristas)
                : "sin camino";
        texto += String.format(", expandidos %d, generados %d, frontera máx %d, %.3f ms", nodosExpandidos,
                nodosGenerados, fronteraMaxima, tiempoNs / 1e6);
        return texto;
    }
}
