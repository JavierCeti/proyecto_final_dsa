package mx.edu.eda.proyecto.busqueda;

import mx.edu.eda.proyecto.modelo.Arista;
import mx.edu.eda.proyecto.modelo.Grafo;

/**
 * Búsqueda en profundidad limitada (DLS). <b>Responsable: Integrante A (Javier Reynoso).</b>
 *
 * <p>Es un DFS que no baja más de {@code limite} aristas desde el origen. Distingue tres
 * resultados ({@link EstadoDLS}), como en Russell y Norvig (fig. 3.17):</p>
 * <ul>
 *   <li><b>SOLUCION</b>: encontró un camino con a lo sumo {@code limite} aristas.</li>
 *   <li><b>CORTE</b>: no lo encontró, pero algún nodo que no era meta quedó exactamente en
 *       profundidad {@code limite} y no se exploró más allá (con un límite mayor podría haber
 *       solución).</li>
 *   <li><b>FALLO</b>: no lo encontró y ninguna rama se cortó: no hay camino.</li>
 * </ul>
 *
 * <p><b>Control de estados repetidos</b> con {@code mejorProfundidad[v]}, la menor profundidad
 * con la que ya se visitó v. Sólo se vuelve a entrar a v si ahora se llega con
 * <i>menos</i> profundidad (así queda más "presupuesto" para bajar). Esta regla garantiza
 * que DLS encuentra solución si y sólo si existe un camino con a lo sumo L aristas. Si sólo
 * se marcara {@code visitado[]} como en DFS, se podrían perder soluciones (ver la guía).
 * Guía: {@code docs/guia_dls.md}.</p>
 *
 * <p>Complejidad: como árbol, tiempo O(b<sup>l</sup>) y espacio O(b·l), con l el límite.</p>
 */
public class DLS extends BusquedaBase {

    private final int limite;

    // Estado de la búsqueda en curso
    private int[] mejorProfundidad;
    private int[] padre;
    private boolean hubeCorte;
    private long expandidos;
    private long generados;
    private int fronteraMaxima;

    /**
     * @param limite profundidad máxima L en aristas (L ≥ 0)
     */
    public DLS(int limite) {
        if (limite < 0) {
            throw new IllegalArgumentException("El límite no puede ser negativo");
        }
        this.limite = limite;
    }

    /** @return el límite L */
    public int getLimite() {
        return limite;
    }

    @Override
    public String nombre() {
        return "DLS(L=" + limite + ")";
    }

    /**
     * Busca un camino con a lo sumo {@code limite} aristas. El resultado siempre trae
     * {@code estado} distinto de {@code null}.
     *
     * <pre>
     * validar(grafo, origen, destino)
     * mejorProfundidad[] ← -1 ; padre[] ← -1 ; hubeCorte ← falso
     * mejorProfundidad[origen] ← 0 ; generados ← 1
     * si recursivo(origen, 0):  estado ← SOLUCION ; reconstruir camino con padre[]
     * si no, si hubeCorte:      estado ← CORTE
     * si no:                    estado ← FALLO
     *
     * recursivo(u, prof):                    // regresa verdadero si encontró la meta
     *     fronteraMaxima ← máx(fronteraMaxima, prof + 1)
     *     si u = destino: regresar verdadero
     *     si prof = limite: hubeCorte ← verdadero ; regresar falso      // CORTE
     *     expandidos++ ; si excedeLimite(expandidos): terminado ← falso ; regresar falso
     *     para cada vecino v de u:
     *         si mejorProfundidad[v] = -1  o  prof + 1 &lt; mejorProfundidad[v]:
     *             mejorProfundidad[v] ← prof + 1 ; padre[v] ← u ; generados++
     *             si recursivo(v, prof + 1): regresar verdadero
     *     regresar falso
     * </pre>
     *
     * <p>Ojo: si se detiene por el límite de expansiones, deja {@code terminado = false} y
     * estado CORTE.</p>
     *
     * @param grafo   grafo
     * @param origen  nodo inicial
     * @param destino nodo meta
     * @return resultado con estado SOLUCION, FALLO o CORTE
     */
    @Override
    public ResultadoBusqueda buscar(Grafo grafo, int origen, int destino) {
        validar(grafo, origen, destino);
        ResultadoBusqueda resultado = new ResultadoBusqueda(nombre());
        long inicio = System.nanoTime();

        int n = grafo.numNodos();
        mejorProfundidad = new int[n];
        padre = new int[n];
        for (int i = 0; i < n; i++) {
            mejorProfundidad[i] = -1;
            padre[i] = -1;
        }
        hubeCorte = false;
        expandidos = 0;
        generados = 1;
        fronteraMaxima = 0;
        mejorProfundidad[origen] = 0;

        boolean encontrado = recursivo(grafo, origen, destino, 0, resultado);
        if (encontrado) {
            resultado.setEstado(EstadoDLS.SOLUCION);
            resultado.fijarCamino(grafo, BFS.reconstruir(padre, destino));
        } else if (hubeCorte || !resultado.isTerminado()) {
            resultado.setEstado(EstadoDLS.CORTE);
        } else {
            resultado.setEstado(EstadoDLS.FALLO);
        }
        resultado.setNodosExpandidos(expandidos);
        resultado.setNodosGenerados(generados);
        resultado.setFronteraMaxima(fronteraMaxima);
        resultado.setTiempoNs(System.nanoTime() - inicio);
        return resultado;
    }

    /**
     * Paso recursivo de DLS.
     *
     * @return {@code true} si encontró el destino
     */
    private boolean recursivo(Grafo grafo, int u, int destino, int profundidad, ResultadoBusqueda resultado) {
        fronteraMaxima = Math.max(fronteraMaxima, profundidad + 1);
        if (u == destino) {
            return true; // la meta se revisa ANTES que el límite
        }
        if (profundidad == limite) {
            hubeCorte = true;
            return false;
        }
        expandidos++;
        if (excedeLimite(expandidos)) {
            resultado.setTerminado(false);
            return false;
        }
        for (Arista arista : grafo.vecinos(u)) {
            int v = arista.getDestino();
            if (mejorProfundidad[v] == -1 || profundidad + 1 < mejorProfundidad[v]) {
                mejorProfundidad[v] = profundidad + 1;
                padre[v] = u;
                generados++;
                if (recursivo(grafo, v, destino, profundidad + 1, resultado)) {
                    return true;
                }
                if (!resultado.isTerminado()) {
                    return false;
                }
            }
        }
        return false;
    }
}
