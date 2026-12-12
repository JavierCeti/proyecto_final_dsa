package mx.edu.eda.proyecto.datos;

import mx.edu.eda.proyecto.modelo.Nodo;

/**
 * Distancia de gran círculo entre dos puntos de la Tierra (fórmula haversine).
 *
 * <pre>
 *   a = sin²(Δφ/2) + cos φ1 · cos φ2 · sin²(Δλ/2)
 *   d = 2 R · asin(√a)
 * </pre>
 * <p>con φ = latitud y λ = longitud en radianes, y R = 6,371,008.8 m (radio medio de la
 * Tierra según la IUGG). Para distancias de pocos kilómetros, el error contra el
 * elipsoide WGS84 es menor al 0.5 %. Ese error no afecta al proyecto, porque los pesos
 * de las aristas y la heurística se calculan con la <b>misma</b> fórmula.</p>
 */
public final class Haversine {

    /** Radio medio de la Tierra en metros. */
    public static final double RADIO_TIERRA_M = 6_371_008.8;

    private Haversine() {
    }

    /**
     * Distancia en metros entre dos coordenadas.
     *
     * @param lat1 latitud del punto 1 (grados)
     * @param lon1 longitud del punto 1 (grados)
     * @param lat2 latitud del punto 2 (grados)
     * @param lon2 longitud del punto 2 (grados)
     * @return distancia de gran círculo en metros
     */
    public static double distancia(double lat1, double lon1, double lat2, double lon2) {
        double phi1 = Math.toRadians(lat1);
        double phi2 = Math.toRadians(lat2);
        double dPhi = Math.toRadians(lat2 - lat1);
        double dLambda = Math.toRadians(lon2 - lon1);
        double senoPhi = Math.sin(dPhi / 2);
        double senoLambda = Math.sin(dLambda / 2);
        double a = senoPhi * senoPhi + Math.cos(phi1) * Math.cos(phi2) * senoLambda * senoLambda;
        // min(1, a) protege contra errores de redondeo en puntos casi antípodas
        return 2 * RADIO_TIERRA_M * Math.asin(Math.sqrt(Math.min(1.0, a)));
    }

    /**
     * Distancia en metros entre dos nodos.
     *
     * @param a nodo 1
     * @param b nodo 2
     * @return distancia de gran círculo en metros
     */
    public static double distancia(Nodo a, Nodo b) {
        return distancia(a.getLat(), a.getLon(), b.getLat(), b.getLon());
    }
}
