package mx.edu.eda.proyecto.experimentos;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import mx.edu.eda.proyecto.busqueda.AEstrella;
import mx.edu.eda.proyecto.busqueda.AlgoritmoBusqueda;
import mx.edu.eda.proyecto.busqueda.BFS;
import mx.edu.eda.proyecto.busqueda.BusquedaBase;
import mx.edu.eda.proyecto.busqueda.DFS;
import mx.edu.eda.proyecto.busqueda.DLS;
import mx.edu.eda.proyecto.busqueda.IDS;
import mx.edu.eda.proyecto.busqueda.ResultadoBusqueda;
import mx.edu.eda.proyecto.datos.CargadorMiBici;
import mx.edu.eda.proyecto.datos.ConstructorEscenarios;
import mx.edu.eda.proyecto.datos.Escenario;
import mx.edu.eda.proyecto.datos.Haversine;
import mx.edu.eda.proyecto.heuristicas.HeuristicaALT;
import mx.edu.eda.proyecto.heuristicas.HeuristicaCero;
import mx.edu.eda.proyecto.heuristicas.HeuristicaHaversine;
import mx.edu.eda.proyecto.modelo.Estacion;
import mx.edu.eda.proyecto.modelo.Grafo;
import mx.edu.eda.proyecto.voraces.Kruskal;
import mx.edu.eda.proyecto.voraces.Prim;
import mx.edu.eda.proyecto.voraces.ResultadoArbol;

/**
 * Corre todos los experimentos del proyecto y escribe los resultados en {@code resultados/}.
 *
 * <ol>
 *   <li><b>Pares origen-destino</b> ({@code pares.csv}): estaciones del escenario A elegidas con
 *       semilla fija en tres rangos de distancia en línea recta (corta, media y larga, por
 *       terciles).</li>
 *   <li><b>Búsquedas en el escenario A</b> ({@code busquedas.csv}): BFS, DFS (las dos versiones),
 *       DLS, IDS y A* con h = 0, haversine y ALT. Por cada par y algoritmo hay calentamiento,
 *       {@code repeticiones} mediciones y se reporta la mediana.</li>
 *   <li><b>Escenario B</b> ({@code escenario_b.csv}, {@code componentes_b.csv}): BFS con k
 *       trayectos y componentes con DFS.</li>
 *   <li><b>Voraces en el escenario C</b> ({@code voraces.csv}): Kruskal contra Prim con
 *       n = 100, 200 y todas las estaciones, sobre el mismo grafo.</li>
 *   <li><b>GeoJSON</b>: rutas, MST y componentes.</li>
 * </ol>
 *
 * <p>Si un algoritmo todavía lanza {@code UnsupportedOperationException} (TODO), se avisa y se
 * salta. Si DFS, DLS o IDS rebasan {@code limiteExpansiones}, se registran como "no terminó"
 * y no se repiten.</p>
 *
 * <p>Uso: {@code ./mvnw -q compile exec:java -Dexec.mainClass=mx.edu.eda.proyecto.experimentos.Experimento
 * -Dexec.args="--reps 30 --calentamiento 5 --limite 2000000 --semilla 2026"}</p>
 */
public class Experimento {

    /** Pila de 512 MB para el hilo de experimentos (DFS recursivo en el escenario A). */
    public static final long PILA_BYTES = 512L * 1024 * 1024;

    private int repeticiones = 30;
    private int calentamiento = 5;
    private long limiteExpansiones = 2_000_000L;
    private long semilla = 2026L;
    private int paresPorRango = 4;
    private int numLandmarks = 8;
    private Path carpetaCrudos = ConstructorEscenarios.CARPETA_CRUDOS;
    private Path carpetaResultados = Path.of("resultados");

    /**
     * Punto de entrada. Corre todo en un hilo con pila grande para el DFS recursivo.
     *
     * @param args opciones {@code --reps N --calentamiento N --limite N --semilla N --pares N
     *             --landmarks N --datos carpeta --salida carpeta}
     * @throws InterruptedException si se interrumpe la espera del hilo
     */
    public static void main(String[] args) throws InterruptedException {
        Experimento e = new Experimento();
        e.leerOpciones(args);
        e.ejecutarEnHiloConPilaGrande();
    }

    /**
     * Lee opciones de línea de comandos.
     *
     * @param args argumentos
     */
    public void leerOpciones(String[] args) {
        for (int i = 0; i + 1 < args.length; i += 2) {
            String valor = args[i + 1];
            switch (args[i]) {
                case "--reps" -> repeticiones = Integer.parseInt(valor);
                case "--calentamiento" -> calentamiento = Integer.parseInt(valor);
                case "--limite" -> limiteExpansiones = Long.parseLong(valor);
                case "--semilla" -> semilla = Long.parseLong(valor);
                case "--pares" -> paresPorRango = Integer.parseInt(valor);
                case "--landmarks" -> numLandmarks = Integer.parseInt(valor);
                case "--datos" -> carpetaCrudos = Path.of(valor);
                case "--salida" -> carpetaResultados = Path.of(valor);
                default -> throw new IllegalArgumentException("Opción desconocida: " + args[i]);
            }
        }
    }

    /**
     * Ejecuta {@link #ejecutar()} en un hilo nuevo con pila de {@link #PILA_BYTES} y espera a que termine.
     *
     * @throws InterruptedException si se interrumpe la espera
     */
    public void ejecutarEnHiloConPilaGrande() throws InterruptedException {
        Thread hilo = new Thread(null, () -> {
            try {
                ejecutar();
            } catch (IOException ex) {
                System.out.println("Error de E/S: " + ex.getMessage());
            }
        }, "experimentos", PILA_BYTES);
        hilo.start();
        hilo.join();
    }

    /**
     * Corre todos los experimentos.
     *
     * @throws IOException si no se pueden leer los datos o escribir los resultados
     */
    public void ejecutar() throws IOException {
        System.out.printf("Experimentos: %d repeticiones, %d de calentamiento, límite %d expansiones, semilla %d%n",
                repeticiones, calentamiento, limiteExpansiones, semilla);
        Escenario[] escenarios = ConstructorEscenarios.cargarTodo(carpetaCrudos);
        List<Estacion> estaciones = CargadorMiBici.cargar(carpetaCrudos.resolve(ConstructorEscenarios.ARCHIVO_ESTACIONES));

        List<int[]> pares = elegirPares(escenarios[0]);
        busquedasEscenarioA(escenarios[0], pares);
        consultasEscenarioB(escenarios[1]);
        voracesEscenarioC(estaciones);
        System.out.println("Listo. Resultados en " + carpetaResultados.toAbsolutePath());
        System.out.println("Gráficas: python3 scripts/graficas.py");
    }

    // ------------------------------------------------------------------ pares

    /**
     * Elige pares de estaciones del escenario A en tres rangos de distancia (terciles de la
     * distancia haversine entre todas las parejas con nodos ancla distintos).
     *
     * @param a escenario A
     * @return lista de {indiceEstacionOrigen, indiceEstacionDestino, rango(0,1,2)}
     * @throws IOException si no se puede escribir pares.csv
     */
    public List<int[]> elegirPares(Escenario a) throws IOException {
        List<Estacion> est = a.getEstaciones();
        ArrayList<double[]> todas = new ArrayList<>(); // {i, j, distancia}
        for (int i = 0; i < est.size(); i++) {
            for (int j = i + 1; j < est.size(); j++) {
                if (a.nodoDe(i) != a.nodoDe(j)) {
                    Estacion ei = est.get(i);
                    Estacion ej = est.get(j);
                    todas.add(new double[] {i, j,
                        Haversine.distancia(ei.getLat(), ei.getLon(), ej.getLat(), ej.getLon())});
                }
            }
        }
        todas.sort((x, y) -> Double.compare(x[2], y[2]));
        int n = todas.size();
        int[] cortes = {0, n / 3, 2 * n / 3, n};
        String[] nombres = {"corta", "media", "larga"};
        Random azar = new Random(semilla);
        ArrayList<int[]> pares = new ArrayList<>();
        try (ExportadorCSV csv = new ExportadorCSV(carpetaResultados.resolve("pares.csv"), "par", "rango",
                "id_origen", "estacion_origen", "id_destino", "estacion_destino", "nodo_origen", "nodo_destino",
                "distancia_recta_m")) {
            for (int r = 0; r < 3; r++) {
                ArrayList<double[]> rango = new ArrayList<>();
                for (int k = cortes[r]; k < cortes[r + 1]; k++) {
                    rango.add(todas.get(k));
                }
                for (int k = 0; k < paresPorRango && !rango.isEmpty(); k++) {
                    double[] p = rango.remove(azar.nextInt(rango.size()));
                    int i = (int) p[0];
                    int j = (int) p[1];
                    // Se alterna el sentido para no ir siempre de la estación de menor índice
                    if (azar.nextBoolean()) {
                        int t = i;
                        i = j;
                        j = t;
                    }
                    pares.add(new int[] {i, j, r});
                    csv.fila(pares.size(), nombres[r], est.get(i).getId(), est.get(i).getNombre(), est.get(j).getId(),
                            est.get(j).getNombre(), a.nodoDe(i), a.nodoDe(j), p[2]);
                }
            }
        }
        System.out.println("Pares elegidos: " + pares.size() + " (resultados/pares.csv)");
        return pares;
    }

    // ------------------------------------------------------------------ escenario A

    private void busquedasEscenarioA(Escenario a, List<int[]> pares) throws IOException {
        Grafo g = a.getGrafo();
        String[] rangos = {"corta", "media", "larga"};

        HeuristicaALT alt = null;
        try {
            long t0 = System.nanoTime();
            alt = new HeuristicaALT(g, numLandmarks);
            System.out.printf("ALT: %d landmarks, precálculo %.1f ms%n", alt.getLandmarks().length,
                    (System.nanoTime() - t0) / 1e6);
        } catch (UnsupportedOperationException e) {
            System.out.println("ALT pendiente (" + e.getMessage() + "); se omite A*-ALT.");
        }

        try (ExportadorCSV csv = new ExportadorCSV(carpetaResultados.resolve("busquedas.csv"), "par", "rango",
                "algoritmo", "terminado", "estado", "encontrado", "costo_m", "num_aristas", "nodos_expandidos",
                "nodos_generados", "frontera_maxima", "tiempo_mediana_ns", "tiempo_min_ns", "tiempo_max_ns",
                "repeticiones", "memoria_aprox_bytes", "generados_por_iteracion")) {
            for (int p = 0; p < pares.size(); p++) {
                int[] par = pares.get(p);
                int o = a.nodoDe(par[0]);
                int d = a.nodoDe(par[1]);
                System.out.printf("%nPar %d (%s): %s → %s%n", p + 1, rangos[par[2]], a.getEstaciones().get(par[0]),
                        a.getEstaciones().get(par[1]));

                // BFS primero: su profundidad d fija el límite de DLS e IDS
                int profundidad = -1;
                ArrayList<ResultadoBusqueda> paraMapa = new ArrayList<>();
                ArrayList<AlgoritmoBusqueda> algoritmos = new ArrayList<>();
                algoritmos.add(new BFS());
                algoritmos.add(new DFS(false));
                algoritmos.add(new DFS(true));
                algoritmos.add(new AEstrella(new HeuristicaCero()));
                algoritmos.add(new AEstrella(new HeuristicaHaversine(g)));
                if (alt != null) {
                    algoritmos.add(new AEstrella(alt));
                }
                for (int k = 0; k < algoritmos.size(); k++) {
                    ResultadoBusqueda r = medirYRegistrar(csv, algoritmos.get(k), g, o, d, p + 1, rangos[par[2]]);
                    if (r != null) {
                        paraMapa.add(r);
                        if (k == 0) {
                            profundidad = r.getNumAristas();
                        }
                    }
                }
                // DLS con L = d (debe dar SOLUCION) y con L = d − 1 (debe dar CORTE); IDS hasta 3d
                int l = profundidad > 0 ? profundidad : 30;
                medirYRegistrar(csv, new DLS(l), g, o, d, p + 1, rangos[par[2]]);
                medirYRegistrar(csv, new DLS(Math.max(0, l - 1)), g, o, d, p + 1, rangos[par[2]]);
                ResultadoBusqueda ids = medirYRegistrar(csv, new IDS(3 * l), g, o, d, p + 1, rangos[par[2]]);
                if (ids != null) {
                    paraMapa.add(ids);
                }

                if (p % paresPorRango == 0 && !paraMapa.isEmpty()) {
                    Path archivo = carpetaResultados.resolve("rutas_par" + (p + 1) + ".geojson");
                    ExportadorGeoJSON.exportarRutas(archivo, g, paraMapa, a.getEstaciones().get(par[0]),
                            a.getEstaciones().get(par[1]));
                    System.out.println("  Mapa: " + archivo);
                }
            }
        }
    }

    /**
     * Mide un algoritmo en un par y escribe una fila del CSV.
     *
     * @return el resultado de la primera ejecución, o {@code null} si el algoritmo es un TODO
     */
    private ResultadoBusqueda medirYRegistrar(ExportadorCSV csv, AlgoritmoBusqueda alg, Grafo g, int o, int d,
            int par, String rango) throws IOException {
        if (alg instanceof BusquedaBase base) {
            base.setLimiteExpansiones(limiteExpansiones);
        }
        ResultadoBusqueda r;
        try {
            r = alg.buscar(g, o, d);
        } catch (UnsupportedOperationException e) {
            System.out.printf("  %-16s pendiente (%s)%n", alg.nombre(), e.getMessage());
            return null;
        } catch (StackOverflowError e) {
            System.out.printf("  %-16s desbordó la pila (StackOverflowError)%n", alg.nombre());
            csv.fila(par, rango, alg.nombre(), false, "", false, "", "", "", "", "", "", "", "", 0, "",
                    "StackOverflowError");
            return null;
        }

        long[] tiempos;
        if (r.isTerminado()) {
            tiempos = Cronometro.medir(() -> alg.buscar(g, o, d).getNodosExpandidos(), calentamiento, repeticiones);
        } else {
            tiempos = new long[] {r.getTiempoNs()}; // no terminó: no tiene caso repetir
        }

        Cronometro.limpiarMemoria();
        long antes = Cronometro.memoriaUsada();
        ResultadoBusqueda otra = alg.buscar(g, o, d);
        long despues = Cronometro.memoriaUsada();
        Cronometro.sumidero += otra.getNodosGenerados();
        long memoria = Math.max(0, despues - antes);

        StringBuilder porIteracion = new StringBuilder();
        for (int i = 0; i < r.getGeneradosPorIteracion().size(); i++) {
            if (i > 0) {
                porIteracion.append(';');
            }
            porIteracion.append(r.getGeneradosPorIteracion().get(i));
        }
        long mediana = Cronometro.mediana(tiempos);
        csv.fila(par, rango, alg.nombre(), r.isTerminado(), r.getEstado() == null ? "" : r.getEstado(),
                r.encontrado(), r.getCosto(), r.getNumAristas(), r.getNodosExpandidos(), r.getNodosGenerados(),
                r.getFronteraMaxima(), mediana, Cronometro.minimo(tiempos), Cronometro.maximo(tiempos),
                tiempos.length, memoria, porIteracion.toString());
        r.setTiempoNs(mediana);
        System.out.printf("  %-16s %s%s%n", alg.nombre(), r.isTerminado() ? "" : "[NO TERMINÓ] ", r);
        return r;
    }

    // ------------------------------------------------------------------ escenario B

    private void consultasEscenarioB(Escenario b) throws IOException {
        Grafo g = b.getGrafo();
        System.out.printf("%nEscenario B (R = %.0f m)%n", ConstructorEscenarios.RADIO_B_METROS);
        try (ExportadorCSV csv = new ExportadorCSV(carpetaResultados.resolve("escenario_b.csv"), "consulta",
                "algoritmo", "parametro", "resultado", "tiempo_mediana_ns", "repeticiones")) {
            // BFS: estaciones alcanzables con k trayectos desde la primera estación del archivo
            int origen = 0;
            try {
                for (int k = 0; k <= 8; k++) {
                    final int kk = k;
                    BFS bfs = new BFS();
                    int cuantas = bfs.alcanzables(g, origen, k).size();
                    long[] t = Cronometro.medir(() -> bfs.alcanzables(g, origen, kk).size(), calentamiento, repeticiones);
                    csv.fila("alcanzables desde " + b.getEstaciones().get(origen).getCodigo(), "BFS", "k=" + k,
                            cuantas, Cronometro.mediana(t), repeticiones);
                    System.out.printf("  BFS k=%d: %d estaciones alcanzables desde %s%n", k, cuantas,
                            b.getEstaciones().get(origen));
                }
                ExportadorGeoJSON.exportarNodos(carpetaResultados.resolve("alcanzables_b_k3.geojson"), g,
                        new BFS().alcanzables(g, origen, 3), "BFS k=3");
            } catch (UnsupportedOperationException e) {
                System.out.println("  BFS.alcanzables pendiente (" + e.getMessage() + ")");
            }

            // DFS: componentes
            for (boolean recursivo : new boolean[] {true, false}) {
                DFS dfs = new DFS(recursivo);
                try {
                    List<List<Integer>> comps = dfs.componentes(g);
                    long[] t = Cronometro.medir(() -> dfs.componentes(g).size(), calentamiento, repeticiones);
                    csv.fila("componentes", dfs.nombre(), "R=" + (int) ConstructorEscenarios.RADIO_B_METROS,
                            comps.size(), Cronometro.mediana(t), repeticiones);
                    System.out.printf("  %s: %d componentes%n", dfs.nombre(), comps.size());
                    if (!recursivo) {
                        escribirComponentes(b, comps);
                    }
                } catch (UnsupportedOperationException e) {
                    System.out.println("  " + dfs.nombre() + ".componentes pendiente (" + e.getMessage() + ")");
                }
            }
        }
    }

    private void escribirComponentes(Escenario b, List<List<Integer>> comps) throws IOException {
        try (ExportadorCSV csv = new ExportadorCSV(carpetaResultados.resolve("componentes_b.csv"), "componente",
                "tamano", "estaciones")) {
            for (int c = 0; c < comps.size(); c++) {
                StringBuilder sb = new StringBuilder();
                List<Integer> comp = comps.get(c);
                for (int i = 0; i < comp.size() && i < 12; i++) {
                    if (i > 0) {
                        sb.append(" | ");
                    }
                    sb.append(b.getEstaciones().get(comp.get(i)).getCodigo());
                }
                if (comp.size() > 12) {
                    sb.append(" | ...");
                }
                csv.fila(c + 1, comp.size(), sb.toString());
                System.out.printf("    componente %d: %d estaciones (%s)%n", c + 1, comp.size(), sb);
            }
        }
        ExportadorGeoJSON.exportarComponentes(carpetaResultados.resolve("componentes_b.geojson"), b.getGrafo(), comps);
    }

    // ------------------------------------------------------------------ escenario C

    private void voracesEscenarioC(List<Estacion> estaciones) throws IOException {
        System.out.println("\nEscenario C: Kruskal contra Prim");
        int[] tamanos = {100, 200, estaciones.size()};
        try (ExportadorCSV csv = new ExportadorCSV(carpetaResultados.resolve("voraces.csv"), "n", "aristas_grafo",
                "algoritmo", "peso_total_m", "aristas_arbol", "tiempo_mediana_ns", "tiempo_min_ns", "tiempo_max_ns",
                "repeticiones", "mismo_peso")) {
            for (int n : tamanos) {
                Grafo g = ConstructorEscenarios.construirC(estaciones, n, semilla).getGrafo();
                ResultadoArbol k = null;
                ResultadoArbol p = null;
                long[] tk = new long[0];
                long[] tp = new long[0];
                try {
                    Kruskal kruskal = new Kruskal();
                    k = kruskal.calcular(g);
                    tk = Cronometro.medir(() -> kruskal.calcular(g).getAristas().size(), calentamiento, repeticiones);
                } catch (UnsupportedOperationException e) {
                    System.out.println("  Kruskal pendiente (" + e.getMessage() + ")");
                }
                try {
                    Prim prim = new Prim();
                    p = prim.calcular(g);
                    tp = Cronometro.medir(() -> prim.calcular(g).getAristas().size(), calentamiento, repeticiones);
                } catch (UnsupportedOperationException e) {
                    System.out.println("  Prim pendiente (" + e.getMessage() + ")");
                }
                String mismo = (k != null && p != null)
                        ? String.valueOf(Math.abs(k.getPesoTotal() - p.getPesoTotal()) < 1e-6) : "";
                for (ResultadoArbol r : new ResultadoArbol[] {k, p}) {
                    if (r == null) {
                        continue;
                    }
                    long[] t = r == k ? tk : tp;
                    r.setTiempoNs(Cronometro.mediana(t));
                    csv.fila(n, g.numAristas(), r.getAlgoritmo(), r.getPesoTotal(), r.getAristas().size(),
                            Cronometro.mediana(t), Cronometro.minimo(t), Cronometro.maximo(t), t.length, mismo);
                    System.out.printf("  n=%d  %s%n", n, r);
                }
                if (!mismo.isEmpty()) {
                    System.out.println("  ¿Mismo peso Kruskal y Prim? " + mismo);
                }
                if (n == estaciones.size()) {
                    ResultadoArbol arbol = k != null ? k : p;
                    if (arbol != null) {
                        ExportadorGeoJSON.exportarArbol(carpetaResultados.resolve("mst_estaciones.geojson"), g,
                                arbol.getAristas(), arbol.getAlgoritmo());
                    }
                }
            }
        }
    }
}
