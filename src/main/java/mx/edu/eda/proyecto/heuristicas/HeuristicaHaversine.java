package mx.edu.eda.proyecto.heuristicas;

import mx.edu.eda.proyecto.datos.Haversine;
import mx.edu.eda.proyecto.modelo.Grafo;

/**
 * h(n) = distancia haversine (línea recta sobre la esfera) de n al destino.
 *
 * <p><b>Admisibilidad.</b> En el escenario A el peso de cada arista (u, v) es
 * w(u,v) = hav(u, v), la distancia geodésica entre sus extremos. La distancia de gran círculo
 * es una métrica, así que cumple la desigualdad del triángulo. Para cualquier camino
 * n = v0, v1, …, vk = t:</p>
 * <pre>
 *   costo(camino) = Σ hav(v_i, v_{i+1}) ≥ hav(v0, vk) = h(n)
 * </pre>
 * <p>(se aplica la desigualdad del triángulo k − 1 veces). En particular, el camino óptimo
 * cumple h*(n) ≥ h(n): la heurística nunca sobreestima.</p>
 *
 * <p><b>Consistencia.</b> Por la misma desigualdad, h(u) = hav(u,t) ≤ hav(u,v) + hav(v,t)
 * = w(u,v) + h(v).</p>
 *
 * <p><b>Ojo:</b> sólo es admisible si los pesos son longitudes de al menos la distancia
 * haversine. Si el peso fuera, por ejemplo, tiempo en minutos, habría que dividir entre la
 * velocidad máxima.</p>
 */
public class HeuristicaHaversine implements Heuristica {

    private final Grafo grafo;

    /**
     * @param grafo grafo con coordenadas
     */
    public HeuristicaHaversine(Grafo grafo) {
        this.grafo = grafo;
    }

    @Override
    public String nombre() {
        return "haversine";
    }

    @Override
    public double estimar(int nodo, int destino) {
        return Haversine.distancia(grafo.getNodo(nodo), grafo.getNodo(destino));
    }
}
