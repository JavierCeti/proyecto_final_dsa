package mx.edu.eda.proyecto.modelo;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

/**
 * Grafo no dirigido y ponderado, representado con lista de adyacencia.
 *
 * <p>Los nodos se numeran 0..n-1 en el orden en que se agregan. La lista de adyacencia
 * es un {@code ArrayList} de listas: {@code adyacencia.get(u)} contiene las aristas que
 * salen de {@code u}. Como el grafo es no dirigido, al agregar la arista {u, v} se guarda
 * en la lista de {@code u} y en la de {@code v}.</p>
 *
 * <p>Espacio: O(V + E).</p>
 */
public class Grafo {

    private final ArrayList<Nodo> nodos = new ArrayList<>();
    private final ArrayList<ArrayList<Arista>> adyacencia = new ArrayList<>();
    private final ArrayList<Arista> aristas = new ArrayList<>();
    /** Traduce el id externo (OSM o MiBici) al índice interno. */
    private final HashMap<Long, Integer> indicePorIdExterno = new HashMap<>();
    /** Evita aristas repetidas: llave = (menor &lt;&lt; 32) | mayor. */
    private final HashMap<Long, Arista> aristaPorPar = new HashMap<>();

    /**
     * Agrega un nodo y devuelve su índice interno. Si ya existía un nodo con el mismo
     * id externo, no lo duplica y devuelve el índice que ya tenía.
     *
     * @param idExterno id en la fuente original
     * @param lat       latitud
     * @param lon       longitud
     * @param nombre    nombre legible o {@code null}
     * @return índice interno del nodo
     */
    public int agregarNodo(long idExterno, double lat, double lon, String nombre) {
        Integer existente = indicePorIdExterno.get(idExterno);
        if (existente != null) {
            return existente;
        }
        int indice = nodos.size();
        nodos.add(new Nodo(indice, idExterno, lat, lon, nombre));
        adyacencia.add(new ArrayList<>());
        indicePorIdExterno.put(idExterno, indice);
        return indice;
    }

    /**
     * Agrega la arista no dirigida {u, v}. Ignora los lazos (u == v) y las aristas
     * repetidas: si dos {@code way} de OSM comparten un segmento, la arista se guarda una
     * sola vez.
     *
     * @param u    índice de un extremo
     * @param v    índice del otro extremo
     * @param peso peso en metros
     * @return {@code true} si la arista se agregó, {@code false} si era un lazo o ya existía
     */
    public boolean agregarArista(int u, int v, double peso) {
        validarNodo(u);
        validarNodo(v);
        if (u == v) {
            return false;
        }
        long llave = llavePar(u, v);
        if (aristaPorPar.containsKey(llave)) {
            return false;
        }
        Arista arista = new Arista(Math.min(u, v), Math.max(u, v), peso);
        aristaPorPar.put(llave, arista);
        aristas.add(arista);
        adyacencia.get(u).add(new Arista(u, v, peso));
        adyacencia.get(v).add(new Arista(v, u, peso));
        return true;
    }

    /**
     * Aristas que salen de {@code u}. En cada una, {@code getOrigen() == u}.
     *
     * @param u índice del nodo
     * @return lista de aristas incidentes (no la modifiques)
     */
    public List<Arista> vecinos(int u) {
        validarNodo(u);
        return adyacencia.get(u);
    }

    /**
     * @param u índice del nodo
     * @return número de vecinos de {@code u}
     */
    public int grado(int u) {
        return vecinos(u).size();
    }

    /**
     * Busca la arista entre {@code u} y {@code v}.
     *
     * @param u un extremo
     * @param v otro extremo
     * @return la arista (con origen = menor índice) o {@code null} si no existe
     */
    public Arista buscarArista(int u, int v) {
        return aristaPorPar.get(llavePar(u, v));
    }

    /**
     * @param indice índice interno
     * @return el nodo con ese índice
     */
    public Nodo getNodo(int indice) {
        validarNodo(indice);
        return nodos.get(indice);
    }

    /** @return lista de nodos (no la modifiques) */
    public List<Nodo> getNodos() {
        return nodos;
    }

    /** @return lista de aristas únicas, cada una una sola vez (no la modifiques) */
    public List<Arista> getAristas() {
        return aristas;
    }

    /**
     * @param idExterno id en la fuente original
     * @return índice interno, o -1 si no existe
     */
    public int indiceDe(long idExterno) {
        Integer indice = indicePorIdExterno.get(idExterno);
        return indice == null ? -1 : indice;
    }

    /** @return número de nodos (V) */
    public int numNodos() {
        return nodos.size();
    }

    /** @return número de aristas no dirigidas (E) */
    public int numAristas() {
        return aristas.size();
    }

    /**
     * @param indice índice a revisar
     * @return {@code true} si {@code 0 <= indice < numNodos()}
     */
    public boolean existeNodo(int indice) {
        return indice >= 0 && indice < nodos.size();
    }

    /**
     * Suma de los pesos de todas las aristas únicas.
     *
     * @return peso total en metros
     */
    public double pesoTotal() {
        double suma = 0;
        for (Arista a : aristas) {
            suma += a.getPeso();
        }
        return suma;
    }

    /**
     * Construye un nuevo grafo sólo con los nodos marcados y las aristas entre ellos.
     * Los índices se renumeran 0..k-1 en el mismo orden; los ids externos se conservan.
     *
     * @param conservar {@code conservar[u]} indica si el nodo u se queda
     * @return el subgrafo inducido
     */
    public Grafo subgrafoInducido(boolean[] conservar) {
        Grafo nuevo = new Grafo();
        int[] nuevoIndice = new int[nodos.size()];
        for (int u = 0; u < nodos.size(); u++) {
            nuevoIndice[u] = -1;
            if (conservar[u]) {
                Nodo n = nodos.get(u);
                nuevoIndice[u] = nuevo.agregarNodo(n.getIdExterno(), n.getLat(), n.getLon(), n.getNombre());
            }
        }
        for (Arista a : aristas) {
            int u = nuevoIndice[a.getOrigen()];
            int v = nuevoIndice[a.getDestino()];
            if (u >= 0 && v >= 0) {
                nuevo.agregarArista(u, v, a.getPeso());
            }
        }
        return nuevo;
    }

    private void validarNodo(int u) {
        if (!existeNodo(u)) {
            throw new IllegalArgumentException("Nodo inexistente: " + u + " (el grafo tiene " + nodos.size() + " nodos)");
        }
    }

    private static long llavePar(int u, int v) {
        long menor = Math.min(u, v);
        long mayor = Math.max(u, v);
        return (menor << 32) | mayor;
    }

    @Override
    public String toString() {
        return "Grafo con " + numNodos() + " nodos y " + numAristas() + " aristas";
    }
}
