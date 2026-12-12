package mx.edu.eda.proyecto.datos;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import mx.edu.eda.proyecto.modelo.Arista;
import mx.edu.eda.proyecto.modelo.Estacion;
import mx.edu.eda.proyecto.modelo.Grafo;
import mx.edu.eda.proyecto.modelo.Nodo;

/**
 * Construye los tres escenarios del proyecto a partir de los datos crudos.
 *
 * <table>
 *   <caption>Escenarios</caption>
 *   <tr><th>Escenario</th><th>Nodos</th><th>Aristas</th><th>Peso</th></tr>
 *   <tr><td>A. Red vial</td><td>Nodos OSM (componente mayor)</td><td>Segmentos de way</td><td>metros</td></tr>
 *   <tr><td>B. Red de estaciones</td><td>Estaciones</td><td>distancia ≤ R</td><td>metros</td></tr>
 *   <tr><td>C. Grafo completo</td><td>Estaciones (≥ 100)</td><td>todas contra todas</td><td>metros</td></tr>
 * </table>
 *
 * <p>Valida los tamaños mínimos del PDF: A con al menos 1,000 nodos y 2,000 aristas,
 * y C con al menos 100 nodos.</p>
 */
public final class ConstructorEscenarios {

    /** Archivo de estaciones dentro de la carpeta de datos crudos. */
    public static final String ARCHIVO_ESTACIONES = "nomenclatura_2026_10.csv";
    /** Archivo de la red vial dentro de la carpeta de datos crudos. */
    public static final String ARCHIVO_OSM = "red_vial_centro_gdl.json";
    /** Carpeta por defecto de los datos crudos, relativa a la raíz del proyecto. */
    public static final Path CARPETA_CRUDOS = Path.of("datos", "crudos");
    /** Radio R del escenario B en metros (ver docs/decisiones.md). */
    public static final double RADIO_B_METROS = 500.0;

    /**
     * bbox de la consulta Overpass {sur, oeste, norte, este} (ver datos/consulta_overpass.txt).
     * Sólo se anclan las estaciones dentro de este rectángulo. Ojo: la red vial se sale un
     * poco del bbox, porque Overpass devuelve las {@code way} completas.
     */
    public static final double[] BBOX_A = {20.667, -103.358, 20.683, -103.338};
    /** Distancia máxima permitida entre una estación y su nodo ancla, en metros. */
    public static final double MAX_ANCLAJE_METROS = 150.0;

    /** Mínimo de nodos del escenario principal (PDF). */
    public static final int MIN_NODOS_A = 1000;
    /** Mínimo de aristas del escenario principal (PDF). */
    public static final int MIN_ARISTAS_A = 2000;
    /** Mínimo de nodos del escenario de Kruskal y Prim (PDF). */
    public static final int MIN_NODOS_C = 100;

    private ConstructorEscenarios() {
    }

    /**
     * Escenario A: red vial recortada a su componente conexa mayor, con las estaciones
     * que caen dentro de {@link #BBOX_A} ancladas al nodo vial más cercano (si está a no más
     * de {@link #MAX_ANCLAJE_METROS}).
     *
     * @param vial       grafo cargado con {@link CargadorOSM}
     * @param estaciones todas las estaciones MiBici
     * @return el escenario A
     * @throws IllegalStateException si quedan menos de 1,000 nodos o 2,000 aristas
     */
    public static Escenario construirA(Grafo vial, List<Estacion> estaciones) {
        int[] componente = new int[vial.numNodos()];
        int numComponentes = etiquetarComponentes(vial, componente);
        int[] tamano = new int[numComponentes];
        for (int c : componente) {
            tamano[c]++;
        }
        int mayor = 0;
        for (int c = 1; c < numComponentes; c++) {
            if (tamano[c] > tamano[mayor]) {
                mayor = c;
            }
        }
        boolean[] conservar = new boolean[vial.numNodos()];
        for (int u = 0; u < vial.numNodos(); u++) {
            conservar[u] = componente[u] == mayor;
        }
        Grafo grafo = vial.subgrafoInducido(conservar);
        int descartados = vial.numNodos() - grafo.numNodos();

        if (grafo.numNodos() < MIN_NODOS_A || grafo.numAristas() < MIN_ARISTAS_A) {
            throw new IllegalStateException("El escenario A no cumple el tamaño mínimo del PDF: "
                    + grafo.numNodos() + " nodos y " + grafo.numAristas() + " aristas (se piden "
                    + MIN_NODOS_A + " y " + MIN_ARISTAS_A + ")");
        }

        // Anclaje: cada estación dentro del bbox va al nodo vial más cercano (fuerza bruta,
        // ~47 estaciones × ~4,300 nodos, es instantáneo).
        ArrayList<Estacion> dentro = new ArrayList<>();
        ArrayList<Integer> anclas = new ArrayList<>();
        ArrayList<Double> distancias = new ArrayList<>();
        for (Estacion e : estaciones) {
            if (e.getLat() < BBOX_A[0] || e.getLat() > BBOX_A[2] || e.getLon() < BBOX_A[1] || e.getLon() > BBOX_A[3]) {
                continue;
            }
            int mejor = -1;
            double mejorDist = Double.MAX_VALUE;
            for (Nodo n : grafo.getNodos()) {
                double d = Haversine.distancia(e.getLat(), e.getLon(), n.getLat(), n.getLon());
                if (d < mejorDist) {
                    mejorDist = d;
                    mejor = n.getId();
                }
            }
            if (mejorDist > MAX_ANCLAJE_METROS) {
                System.out.println("Aviso: la estación " + e + " queda a " + Math.round(mejorDist)
                        + " m de la red vial; no se ancla.");
                continue;
            }
            dentro.add(e);
            anclas.add(mejor);
            distancias.add(mejorDist);
        }
        int[] nodoDeEstacion = new int[dentro.size()];
        double[] distanciaAnclaje = new double[dentro.size()];
        for (int i = 0; i < dentro.size(); i++) {
            nodoDeEstacion[i] = anclas.get(i);
            distanciaAnclaje[i] = distancias.get(i);
        }
        return new Escenario("A", grafo, dentro, nodoDeEstacion, distanciaAnclaje, descartados, numComponentes);
    }

    /**
     * Escenario B: estaciones unidas si su distancia haversine es ≤ {@code radio} metros.
     *
     * @param estaciones estaciones a incluir
     * @param radio      R en metros
     * @return el escenario B (el nodo i es la estación i)
     */
    public static Escenario construirB(List<Estacion> estaciones, double radio) {
        Grafo grafo = grafoDeEstaciones(estaciones);
        int n = estaciones.size();
        for (int i = 0; i < n; i++) {
            for (int j = i + 1; j < n; j++) {
                double d = Haversine.distancia(grafo.getNodo(i), grafo.getNodo(j));
                if (d <= radio) {
                    grafo.agregarArista(i, j, d);
                }
            }
        }
        int componentes = etiquetarComponentes(grafo, new int[n]);
        return new Escenario("B", grafo, new ArrayList<>(estaciones), identidad(n), new double[n], 0, componentes);
    }

    /**
     * Escenario C: grafo completo con {@code n} estaciones elegidas al azar con semilla fija
     * (o todas si {@code n >= estaciones.size()}).
     *
     * @param estaciones todas las estaciones
     * @param n          número de estaciones deseado
     * @param semilla    semilla del generador aleatorio, para que sea reproducible
     * @return el escenario C
     * @throws IllegalStateException si quedan menos de 100 nodos
     */
    public static Escenario construirC(List<Estacion> estaciones, int n, long semilla) {
        ArrayList<Estacion> elegidas = new ArrayList<>(estaciones);
        if (n < elegidas.size()) {
            // Fisher-Yates parcial con semilla fija
            Random azar = new Random(semilla);
            for (int i = 0; i < n; i++) {
                int j = i + azar.nextInt(elegidas.size() - i);
                Estacion tmp = elegidas.get(i);
                elegidas.set(i, elegidas.get(j));
                elegidas.set(j, tmp);
            }
            ArrayList<Estacion> recorte = new ArrayList<>();
            for (int i = 0; i < n; i++) {
                recorte.add(elegidas.get(i));
            }
            elegidas = recorte;
        }
        if (elegidas.size() < MIN_NODOS_C) {
            throw new IllegalStateException("El escenario C necesita al menos " + MIN_NODOS_C
                    + " nodos y tiene " + elegidas.size());
        }
        Grafo grafo = grafoDeEstaciones(elegidas);
        int m = elegidas.size();
        for (int i = 0; i < m; i++) {
            for (int j = i + 1; j < m; j++) {
                grafo.agregarArista(i, j, Haversine.distancia(grafo.getNodo(i), grafo.getNodo(j)));
            }
        }
        return new Escenario("C" + (m == estaciones.size() ? "" : "-" + m), grafo, elegidas, identidad(m),
                new double[m], 0, 1);
    }

    /**
     * Carga los datos crudos y construye los tres escenarios. Imprime el tamaño de cada uno.
     *
     * @param carpetaCrudos carpeta con los archivos crudos
     * @return arreglo {A, B, C}
     * @throws IOException si falta algún archivo
     */
    public static Escenario[] cargarTodo(Path carpetaCrudos) throws IOException {
        List<Estacion> estaciones = CargadorMiBici.cargar(carpetaCrudos.resolve(ARCHIVO_ESTACIONES));
        Grafo vial = CargadorOSM.cargar(carpetaCrudos.resolve(ARCHIVO_OSM));

        Escenario a = construirA(vial, estaciones);
        Escenario b = construirB(estaciones, RADIO_B_METROS);
        Escenario c = construirC(estaciones, estaciones.size(), 0);

        System.out.println("Estaciones MiBici leídas: " + estaciones.size());
        System.out.println("Red vial OSM cruda: " + vial.numNodos() + " nodos, " + vial.numAristas()
                + " aristas, " + a.getComponentesOriginales() + " componentes");
        System.out.println(a + " (se descartaron " + a.getNodosDescartados()
                + " nodos fuera de la componente mayor)");
        System.out.println(b + ", R = " + (int) RADIO_B_METROS + " m, " + b.getComponentesOriginales()
                + " componentes");
        System.out.println(c);
        return new Escenario[] {a, b, c};
    }

    /**
     * Etiqueta las componentes conexas con un recorrido sencillo por niveles.
     *
     * <p>Es infraestructura del cargador, no uno de los algoritmos evaluados: sólo sirve
     * para recortar la red vial antes de que existan BFS y DFS. Las pruebas comparan
     * su conteo con el DFS del equipo.</p>
     *
     * @param g          grafo
     * @param componente salida: {@code componente[u]} = número de componente de u
     * @return número de componentes
     */
    static int etiquetarComponentes(Grafo g, int[] componente) {
        int n = g.numNodos();
        for (int u = 0; u < n; u++) {
            componente[u] = -1;
        }
        int actual = 0;
        ArrayDeque<Integer> pendientes = new ArrayDeque<>();
        for (int s = 0; s < n; s++) {
            if (componente[s] != -1) {
                continue;
            }
            componente[s] = actual;
            pendientes.add(s);
            while (!pendientes.isEmpty()) {
                int u = pendientes.poll();
                for (Arista a : g.vecinos(u)) {
                    int v = a.getDestino();
                    if (componente[v] == -1) {
                        componente[v] = actual;
                        pendientes.add(v);
                    }
                }
            }
            actual++;
        }
        return actual;
    }

    private static Grafo grafoDeEstaciones(List<Estacion> estaciones) {
        Grafo grafo = new Grafo();
        for (Estacion e : estaciones) {
            grafo.agregarNodo(e.getId(), e.getLat(), e.getLon(), e.getNombre());
        }
        return grafo;
    }

    private static int[] identidad(int n) {
        int[] arreglo = new int[n];
        for (int i = 0; i < n; i++) {
            arreglo[i] = i;
        }
        return arreglo;
    }
}
