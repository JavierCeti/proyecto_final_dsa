package mx.edu.eda.proyecto;

import mx.edu.eda.proyecto.datos.Haversine;
import mx.edu.eda.proyecto.modelo.Grafo;

/**
 * Grafos pequeños de resultado conocido para las pruebas.
 *
 * <p>El grafo de seis nodos es el mismo que usan las guías de {@code docs/guia_*.md}
 * para los trazos a mano.</p>
 *
 * <pre>
 *        7         15
 *   0(A)----1(B)--------3(D)
 *    | \     |          / |
 *   9|  \14  |10    11 /  | 6
 *    |   \   |        /   |
 *   2(C)------+------+   4(E)
 *    |    \               |
 *    | 2   \______________| 9
 *   5(F)  (aristas 0-5:14, 2-5:2, 5-4:9)
 * </pre>
 * <p>Aristas: 0-1:7, 0-2:9, 0-5:14, 1-2:10, 1-3:15, 2-3:11, 2-5:2, 3-4:6, 4-5:9.</p>
 * <ul>
 *   <li>Camino más corto 0→4 (peso): 0-2-5-4 = 20.</li>
 *   <li>Camino con menos aristas 0→4: 0-5-4 (2 aristas, peso 23).</li>
 *   <li>MST: 2-5, 3-4, 0-1, 0-2, 4-5 con peso 33; hay empate de peso 9 entre 0-2 y 4-5.</li>
 * </ul>
 */
public final class GrafosDePrueba {

    /** Peso total del MST del grafo de seis nodos. */
    public static final double PESO_MST_SEIS = 33.0;

    private GrafosDePrueba() {
    }

    /**
     * El grafo de seis nodos de las guías.
     *
     * @return grafo con nodos 0..5 (A..F)
     */
    public static Grafo seisNodos() {
        Grafo g = new Grafo();
        String[] nombres = {"A", "B", "C", "D", "E", "F"};
        for (int i = 0; i < 6; i++) {
            g.agregarNodo(i, 20.0 + i * 0.001, -103.0, nombres[i]);
        }
        g.agregarArista(0, 1, 7);
        g.agregarArista(0, 2, 9);
        g.agregarArista(0, 5, 14);
        g.agregarArista(1, 2, 10);
        g.agregarArista(1, 3, 15);
        g.agregarArista(2, 3, 11);
        g.agregarArista(2, 5, 2);
        g.agregarArista(3, 4, 6);
        g.agregarArista(4, 5, 9);
        return g;
    }

    /**
     * Camino 0-1-2-...-(n-1) con todas las aristas del mismo peso.
     *
     * @param n    número de nodos
     * @param peso peso de cada arista
     * @return el grafo
     */
    public static Grafo lineal(int n, double peso) {
        Grafo g = new Grafo();
        for (int i = 0; i < n; i++) {
            g.agregarNodo(i, 20.0, -103.0 + i * 0.001, null);
        }
        for (int i = 0; i + 1 < n; i++) {
            g.agregarArista(i, i + 1, peso);
        }
        return g;
    }

    /**
     * Grafo desconectado: componente {0,1,2} (triángulo), componente {3,4} y nodo 5 aislado.
     *
     * @return el grafo
     */
    public static Grafo desconectado() {
        Grafo g = new Grafo();
        for (int i = 0; i < 6; i++) {
            g.agregarNodo(i, 20.0, -103.0 + i * 0.001, null);
        }
        g.agregarArista(0, 1, 1);
        g.agregarArista(1, 2, 2);
        g.agregarArista(0, 2, 4);
        g.agregarArista(3, 4, 5);
        return g;
    }

    /**
     * Grafo con un solo nodo y sin aristas.
     *
     * @return el grafo
     */
    public static Grafo unNodo() {
        Grafo g = new Grafo();
        g.agregarNodo(0, 20.0, -103.0, null);
        return g;
    }

    /**
     * Cuadrícula geográfica de {@code filas × columnas} alrededor de Guadalajara, con
     * pesos iguales a la distancia haversine entre los extremos. Es el tipo de grafo
     * donde la heurística haversine es admisible. El nodo (f, c) tiene índice
     * {@code f * columnas + c}.
     *
     * @param filas    número de filas
     * @param columnas número de columnas
     * @return el grafo
     */
    public static Grafo cuadricula(int filas, int columnas) {
        Grafo g = new Grafo();
        double paso = 0.001; // unos 100 m
        for (int f = 0; f < filas; f++) {
            for (int c = 0; c < columnas; c++) {
                g.agregarNodo(f * columnas + c, 20.67 + f * paso, -103.35 + c * paso, null);
            }
        }
        for (int f = 0; f < filas; f++) {
            for (int c = 0; c < columnas; c++) {
                int u = f * columnas + c;
                if (c + 1 < columnas) {
                    g.agregarArista(u, u + 1, Haversine.distancia(g.getNodo(u), g.getNodo(u + 1)));
                }
                if (f + 1 < filas) {
                    g.agregarArista(u, u + columnas, Haversine.distancia(g.getNodo(u), g.getNodo(u + columnas)));
                }
            }
        }
        return g;
    }

    /**
     * Cuadrícula con algunas diagonales "lentas": su peso es 1.5 veces la distancia
     * haversine. Los pesos siguen siendo mayores o iguales a la distancia en línea recta,
     * pero A* con h = 0, haversine y ALT expanden distinto número de nodos.
     *
     * @param lado número de filas y de columnas
     * @return el grafo
     */
    public static Grafo cuadriculaConDiagonales(int lado) {
        Grafo g = cuadricula(lado, lado);
        for (int f = 0; f + 1 < lado; f++) {
            for (int c = 0; c + 1 < lado; c++) {
                if ((f + c) % 3 == 0) {
                    int u = f * lado + c;
                    int v = (f + 1) * lado + c + 1;
                    g.agregarArista(u, v, 1.5 * Haversine.distancia(g.getNodo(u), g.getNodo(v)));
                }
            }
        }
        return g;
    }
}
