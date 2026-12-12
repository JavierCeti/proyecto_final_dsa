package mx.edu.eda.proyecto.heuristicas;

import java.util.ArrayList;
import java.util.List;
import java.util.PriorityQueue;

import mx.edu.eda.proyecto.modelo.Arista;
import mx.edu.eda.proyecto.modelo.EntradaCola;
import mx.edu.eda.proyecto.modelo.Grafo;
import mx.edu.eda.proyecto.modelo.Nodo;

/**
 * Heurística ALT (<i>A*, Landmarks y desigualdad del Triángulo</i>; Goldberg y Harrelson, 2005).
 * <b>Responsable: Integrante B (Aldo Ricoy).</b>
 *
 * <p>Se eligen k nodos de referencia ("landmarks") en la periferia del grafo y se precalcula,
 * con un Dijkstra propio, la distancia real d(L, v) de cada landmark L a todos los nodos v.
 * La heurística es:</p>
 * <pre>
 *   h(n) = máx sobre L de | d(L, t) − d(L, n) |        (t = destino)
 * </pre>
 *
 * <p><b>Admisibilidad.</b> El grafo es no dirigido, así que d(a,b) = d(b,a) y d cumple la
 * desigualdad del triángulo (es la distancia de camino más corto). Para cualquier landmark L:</p>
 * <pre>
 *   d(L, t) ≤ d(L, n) + d(n, t)   ⇒   d(L, t) − d(L, n) ≤ d(n, t)
 *   d(L, n) ≤ d(L, t) + d(t, n)   ⇒   d(L, n) − d(L, t) ≤ d(n, t)
 * </pre>
 * <p>Entonces |d(L,t) − d(L,n)| ≤ d(n,t) = h*(n) para cada L, y el máximo de cotas inferiores
 * también es cota inferior: h(n) ≤ h*(n).</p>
 *
 * <p><b>Consistencia.</b> Para una arista (u, v), por la desigualdad del triángulo inversa,
 * | |a − d(L,u)| − |a − d(L,v)| | ≤ |d(L,u) − d(L,v)| ≤ d(u,v) ≤ w(u,v), con a = d(L,t). Por
 * tanto h(u) ≤ h(v) + w(u,v) para cada L, y también para el máximo.</p>
 *
 * <p>Si alguna de las dos distancias es infinita (el nodo no es alcanzable desde L), ese
 * landmark se ignora para ese par.</p>
 *
 * <p>Costo: el precálculo hace k Dijkstras, O(k (V + E) log V) en tiempo y O(k V) en memoria.
 * Cada consulta cuesta O(k).</p>
 */
public class HeuristicaALT implements Heuristica {

    private final int[] landmarks;
    /** {@code distancias[i][v]} = d(landmark i, v). */
    private final double[][] distancias;

    /**
     * Elige {@code numLandmarks} nodos periféricos y precalcula sus distancias.
     *
     * @param grafo        grafo no dirigido con pesos no negativos
     * @param numLandmarks número de landmarks (4 a 8 recomendado)
     */
    public HeuristicaALT(Grafo grafo, int numLandmarks) {
        this.landmarks = seleccionarLandmarks(grafo, numLandmarks);
        this.distancias = new double[landmarks.length][];
        for (int i = 0; i < landmarks.length; i++) {
            distancias[i] = dijkstra(grafo, landmarks[i]);
        }
    }

    @Override
    public String nombre() {
        return "ALT-" + landmarks.length;
    }

    /** @return índices de los landmarks elegidos */
    public int[] getLandmarks() {
        return landmarks;
    }

    /**
     * h(n) = máx_L |d(L,t) − d(L,n)|.
     *
     * <pre>
     * mejor ← 0
     * para i desde 0 hasta k-1:
     *     dT ← distancias[i][destino] ; dN ← distancias[i][nodo]
     *     si dT o dN es infinito: continuar
     *     mejor ← máx(mejor, |dT − dN|)
     * regresar mejor
     * </pre>
     */
    @Override
    public double estimar(int nodo, int destino) {
        double mejor = 0;
        for (int i = 0; i < distancias.length; i++) {
            double dT = distancias[i][destino];
            double dN = distancias[i][nodo];
            if (Double.isInfinite(dT) || Double.isInfinite(dN)) {
                continue; // este landmark no ve a alguno de los dos
            }
            mejor = Math.max(mejor, Math.abs(dT - dN));
        }
        return mejor;
    }

    /**
     * Dijkstra propio desde {@code fuente}: distancia mínima a todos los nodos.
     *
     * <pre>
     * dist[0..n-1] ← +∞ ; dist[fuente] ← 0
     * cerrado[0..n-1] ← falso
     * cola ← PriorityQueue&lt;EntradaCola&gt; ; cola.agregar(new EntradaCola(fuente, 0))
     * mientras cola no esté vacía:
     *     e ← cola.sacar() ; u ← e.getNodo()
     *     si cerrado[u]: continuar                 // entrada vieja (borrado perezoso)
     *     cerrado[u] ← verdadero
     *     para cada arista (u, v, w):
     *         si no cerrado[v] y dist[u] + w &lt; dist[v]:
     *             dist[v] ← dist[u] + w
     *             cola.agregar(new EntradaCola(v, dist[v]))
     * regresar dist
     * </pre>
     *
     * <p>Complejidad: O((V + E) log V) con montículo binario.</p>
     *
     * @param grafo  grafo con pesos no negativos
     * @param fuente nodo inicial
     * @return arreglo de distancias ({@code Double.POSITIVE_INFINITY} si no es alcanzable)
     */
    public static double[] dijkstra(Grafo grafo, int fuente) {
        int n = grafo.numNodos();
        double[] dist = new double[n];
        boolean[] cerrado = new boolean[n];
        for (int i = 0; i < n; i++) {
            dist[i] = Double.POSITIVE_INFINITY;
        }
        dist[fuente] = 0;
        PriorityQueue<EntradaCola> cola = new PriorityQueue<>();
        cola.add(new EntradaCola(fuente, 0));
        while (!cola.isEmpty()) {
            int u = cola.poll().getNodo();
            if (cerrado[u]) {
                continue; // entrada vieja
            }
            cerrado[u] = true;
            for (Arista arista : grafo.vecinos(u)) {
                int v = arista.getDestino();
                double nueva = dist[u] + arista.getPeso();
                if (!cerrado[v] && nueva < dist[v]) {
                    dist[v] = nueva;
                    cola.add(new EntradaCola(v, nueva));
                }
            }
        }
        return dist;
    }

    /**
     * Elige landmarks en la periferia: divide el plano en {@code k} sectores angulares alrededor
     * del centro geográfico y, en cada sector, toma el nodo más alejado del centro. Así los
     * landmarks quedan "detrás" de muchos pares origen-destino, que es cuando ALT da cotas
     * ajustadas.
     *
     * @param grafo grafo con coordenadas
     * @param k     número de landmarks deseado
     * @return índices de los landmarks (pueden ser menos de k si algún sector está vacío)
     */
    public static int[] seleccionarLandmarks(Grafo grafo, int k) {
        if (k <= 0) {
            throw new IllegalArgumentException("Se necesita al menos un landmark");
        }
        double latCentro = 0;
        double lonCentro = 0;
        for (Nodo n : grafo.getNodos()) {
            latCentro += n.getLat();
            lonCentro += n.getLon();
        }
        latCentro /= grafo.numNodos();
        lonCentro /= grafo.numNodos();
        double cosLat = Math.cos(Math.toRadians(latCentro));

        int[] mejor = new int[k];
        double[] mejorDist = new double[k];
        for (int s = 0; s < k; s++) {
            mejor[s] = -1;
            mejorDist[s] = -1;
        }
        for (Nodo n : grafo.getNodos()) {
            // Coordenadas planas locales (equirectangular), suficientes para elegir sectores
            double x = (n.getLon() - lonCentro) * cosLat;
            double y = n.getLat() - latCentro;
            double angulo = Math.atan2(y, x) + Math.PI; // 0..2π
            int sector = (int) (angulo / (2 * Math.PI) * k);
            if (sector == k) {
                sector = k - 1;
            }
            double d = x * x + y * y;
            if (d > mejorDist[sector]) {
                mejorDist[sector] = d;
                mejor[sector] = n.getId();
            }
        }
        List<Integer> elegidos = new ArrayList<>();
        for (int s = 0; s < k; s++) {
            if (mejor[s] >= 0 && !elegidos.contains(mejor[s])) {
                elegidos.add(mejor[s]);
            }
        }
        int[] resultado = new int[elegidos.size()];
        for (int i = 0; i < resultado.length; i++) {
            resultado[i] = elegidos.get(i);
        }
        return resultado;
    }
}
