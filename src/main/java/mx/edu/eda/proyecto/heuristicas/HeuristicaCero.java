package mx.edu.eda.proyecto.heuristicas;

/**
 * h(n) = 0 para todo n. Con ella, A* se comporta exactamente como Dijkstra: expande los
 * nodos en orden de g(n). Es la <b>línea base</b> de la comparación.
 *
 * <p><b>Admisible:</b> 0 ≤ h*(n) porque todos los pesos son no negativos.
 * <b>Consistente:</b> 0 ≤ w(u,v) + 0.</p>
 */
public class HeuristicaCero implements Heuristica {

    @Override
    public String nombre() {
        return "cero";
    }

    @Override
    public double estimar(int nodo, int destino) {
        return 0.0;
    }
}
