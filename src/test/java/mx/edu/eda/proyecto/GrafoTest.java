package mx.edu.eda.proyecto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import mx.edu.eda.proyecto.datos.Haversine;
import mx.edu.eda.proyecto.modelo.Grafo;

/** Pruebas del modelo y de la fórmula haversine. */
class GrafoTest {

    @Test
    void agregaAristasNoDirigidasSinRepetir() {
        Grafo g = GrafosDePrueba.lineal(3, 1.0);
        assertEquals(3, g.numNodos());
        assertEquals(2, g.numAristas());
        assertFalse(g.agregarArista(1, 0, 5.0), "la arista {0,1} ya existía");
        assertFalse(g.agregarArista(2, 2, 1.0), "los lazos se ignoran");
        assertEquals(2, g.numAristas());
        assertEquals(1, g.grado(0));
        assertEquals(2, g.grado(1));
        assertEquals(1.0, g.buscarArista(2, 1).getPeso());
        assertNull(g.buscarArista(0, 2));
    }

    @Test
    void idExternoRepetidoNoDuplicaNodo() {
        Grafo g = new Grafo();
        int a = g.agregarNodo(99L, 20.0, -103.0, null);
        int b = g.agregarNodo(99L, 21.0, -104.0, null);
        assertEquals(a, b);
        assertEquals(1, g.numNodos());
        assertEquals(0, g.indiceDe(99L));
        assertEquals(-1, g.indiceDe(7L));
    }

    @Test
    void nodoInexistenteLanzaExcepcion() {
        Grafo g = GrafosDePrueba.lineal(2, 1.0);
        assertThrows(IllegalArgumentException.class, () -> g.vecinos(5));
        assertThrows(IllegalArgumentException.class, () -> g.agregarArista(0, -1, 1.0));
    }

    @Test
    void subgrafoInducidoRenumera() {
        Grafo g = GrafosDePrueba.lineal(4, 2.0); // 0-1-2-3
        Grafo sub = g.subgrafoInducido(new boolean[] {false, true, true, true});
        assertEquals(3, sub.numNodos());
        assertEquals(2, sub.numAristas());
        assertEquals(1L, sub.getNodo(0).getIdExterno());
        assertTrue(sub.buscarArista(0, 1) != null);
    }

    @Test
    void haversineCoincideConValorConocido() {
        // Un grado de latitud sobre un meridiano mide R·π/180 ≈ 111,195 m con R medio.
        double d = Haversine.distancia(20.0, -103.0, 21.0, -103.0);
        assertEquals(Haversine.RADIO_TIERRA_M * Math.PI / 180, d, 1e-6);
        assertEquals(0.0, Haversine.distancia(20.67, -103.35, 20.67, -103.35), 1e-9);
        // Simétrica
        assertEquals(Haversine.distancia(20.6, -103.3, 20.7, -103.4),
                Haversine.distancia(20.7, -103.4, 20.6, -103.3), 1e-9);
    }
}
