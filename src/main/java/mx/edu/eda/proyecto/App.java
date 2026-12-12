package mx.edu.eda.proyecto;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

import mx.edu.eda.proyecto.busqueda.AEstrella;
import mx.edu.eda.proyecto.busqueda.AlgoritmoBusqueda;
import mx.edu.eda.proyecto.busqueda.BFS;
import mx.edu.eda.proyecto.busqueda.DFS;
import mx.edu.eda.proyecto.busqueda.DLS;
import mx.edu.eda.proyecto.busqueda.IDS;
import mx.edu.eda.proyecto.busqueda.ResultadoBusqueda;
import mx.edu.eda.proyecto.datos.ConstructorEscenarios;
import mx.edu.eda.proyecto.datos.Escenario;
import mx.edu.eda.proyecto.experimentos.Experimento;
import mx.edu.eda.proyecto.experimentos.ExportadorGeoJSON;
import mx.edu.eda.proyecto.heuristicas.HeuristicaALT;
import mx.edu.eda.proyecto.heuristicas.HeuristicaCero;
import mx.edu.eda.proyecto.heuristicas.HeuristicaHaversine;
import mx.edu.eda.proyecto.modelo.Estacion;
import mx.edu.eda.proyecto.modelo.Grafo;
import mx.edu.eda.proyecto.voraces.Kruskal;
import mx.edu.eda.proyecto.voraces.Prim;
import mx.edu.eda.proyecto.voraces.ResultadoArbol;

/**
 * Menú de consola del proyecto. Corre en un hilo con pila grande (512 MB) para que el DFS
 * recursivo no se desborde en el escenario A.
 */
public class App {

    private final Scanner entrada = new Scanner(System.in, "UTF-8");
    private final Path carpetaCrudos;
    private Escenario[] escenarios;
    private HeuristicaALT alt;
    /** Últimos resultados de búsqueda en el escenario A, para exportarlos a GeoJSON. */
    private final List<ResultadoBusqueda> ultimos = new ArrayList<>();
    private Estacion ultimoOrigen;
    private Estacion ultimoDestino;
    private ResultadoArbol ultimoArbol;
    private List<List<Integer>> ultimasComponentes;

    /**
     * @param carpetaCrudos carpeta con los datos crudos
     */
    public App(Path carpetaCrudos) {
        this.carpetaCrudos = carpetaCrudos;
    }

    /**
     * Punto de entrada.
     *
     * @param args el primer argumento opcional es la carpeta de datos crudos
     * @throws InterruptedException si se interrumpe el hilo principal
     */
    public static void main(String[] args) throws InterruptedException {
        Path carpeta = args.length > 0 ? Path.of(args[0]) : ConstructorEscenarios.CARPETA_CRUDOS;
        Thread hilo = new Thread(null, () -> new App(carpeta).ejecutar(), "app", Experimento.PILA_BYTES);
        hilo.start();
        hilo.join();
    }

    private void ejecutar() {
        while (true) {
            System.out.println();
            System.out.println("=== Red de ciclovías MiBici ===");
            System.out.println(" 1. Cargar datos");
            System.out.println(" 2. Mostrar estadísticas");
            System.out.println(" 3. BFS: ruta con menos segmentos entre dos estaciones (A)");
            System.out.println(" 4. BFS: estaciones alcanzables con k trayectos (B)");
            System.out.println(" 5. DFS: componentes de la red de estaciones (B)");
            System.out.println(" 6. DFS: una ruta entre dos estaciones (A)");
            System.out.println(" 7. DLS: ¿hay ruta con a lo sumo L segmentos? (A)");
            System.out.println(" 8. IDS: ruta con menos segmentos, nodos por iteración (A)");
            System.out.println(" 9. A*: ruta más corta en metros, comparando heurísticas (A)");
            System.out.println("10. Kruskal y Prim: ciclovía mínima entre todas las estaciones (C)");
            System.out.println("11. Correr experimentos completos");
            System.out.println("12. Exportar a GeoJSON lo último calculado");
            System.out.println(" 0. Salir");
            String opcion = leer("Opción: ");
            if (opcion == null || opcion.equals("0")) {
                return;
            }
            try {
                if (!opcion.equals("1") && !opcion.equals("11") && escenarios == null) {
                    System.out.println("Cargando datos primero...");
                    cargar();
                }
                switch (opcion) {
                    case "1" -> cargar();
                    case "2" -> mostrarEstadisticas();
                    case "3" -> rutaEscenarioA(new BFS());
                    case "4" -> alcanzables();
                    case "5" -> componentes();
                    case "6" -> rutaEscenarioA(new DFS(preguntarRecursivo()));
                    case "7" -> rutaEscenarioA(new DLS(leerEntero("Límite L de segmentos: ")));
                    case "8" -> rutaEscenarioA(new IDS(leerEntero("Profundidad máxima a intentar: ")));
                    case "9" -> aEstrella();
                    case "10" -> voraces();
                    case "11" -> new Experimento().ejecutar();
                    case "12" -> exportar();
                    default -> System.out.println("Opción no válida.");
                }
            } catch (UnsupportedOperationException e) {
                System.out.println("Ese algoritmo aún no está implementado: " + e.getMessage());
            } catch (IOException | RuntimeException e) {
                System.out.println("Error: " + e.getMessage());
            }
        }
    }

    private void cargar() throws IOException {
        escenarios = ConstructorEscenarios.cargarTodo(carpetaCrudos);
        alt = null;
    }

    private void mostrarEstadisticas() {
        for (Escenario e : escenarios) {
            Grafo g = e.getGrafo();
            System.out.printf("%s | grado medio %.2f | peso total %.1f km%n", e, 2.0 * g.numAristas() / g.numNodos(),
                    g.pesoTotal() / 1000);
        }
        Escenario a = escenarios[0];
        double max = 0;
        for (int i = 0; i < a.getEstaciones().size(); i++) {
            max = Math.max(max, a.distanciaAnclaje(i));
        }
        System.out.printf("Escenario A: %d estaciones ancladas, distancia máxima al nodo vial %.1f m%n",
                a.getEstaciones().size(), max);
    }

    private void rutaEscenarioA(AlgoritmoBusqueda algoritmo) {
        Escenario a = escenarios[0];
        int i = elegirEstacion(a, "origen");
        int j = elegirEstacion(a, "destino");
        if (i < 0 || j < 0) {
            return;
        }
        ResultadoBusqueda r = algoritmo.buscar(a.getGrafo(), a.nodoDe(i), a.nodoDe(j));
        System.out.println(r);
        if (!r.getGeneradosPorIteracion().isEmpty()) {
            System.out.println("Generados por iteración: " + r.getGeneradosPorIteracion());
        }
        recordar(a, i, j, r);
    }

    private void aEstrella() {
        Escenario a = escenarios[0];
        int i = elegirEstacion(a, "origen");
        int j = elegirEstacion(a, "destino");
        if (i < 0 || j < 0) {
            return;
        }
        Grafo g = a.getGrafo();
        ultimos.clear();
        ArrayList<AEstrella> variantes = new ArrayList<>();
        variantes.add(new AEstrella(new HeuristicaCero()));
        variantes.add(new AEstrella(new HeuristicaHaversine(g)));
        try {
            if (alt == null) {
                alt = new HeuristicaALT(g, 8);
            }
            variantes.add(new AEstrella(alt));
        } catch (UnsupportedOperationException e) {
            System.out.println("ALT aún no está implementada: " + e.getMessage());
        }
        for (AEstrella v : variantes) {
            ResultadoBusqueda r = v.buscar(g, a.nodoDe(i), a.nodoDe(j));
            System.out.println(r);
            ultimos.add(r);
        }
        ultimoOrigen = a.getEstaciones().get(i);
        ultimoDestino = a.getEstaciones().get(j);
    }

    private void alcanzables() {
        Escenario b = escenarios[1];
        int i = elegirEstacion(b, "origen");
        if (i < 0) {
            return;
        }
        int k = leerEntero("Número máximo de trayectos k: ");
        List<Integer> nodos = new BFS().alcanzables(b.getGrafo(), b.nodoDe(i), k);
        System.out.printf("%d estaciones alcanzables con a lo sumo %d trayectos de ≤ %.0f m:%n", nodos.size(), k,
                ConstructorEscenarios.RADIO_B_METROS);
        for (int u : nodos) {
            System.out.println("  " + b.getEstaciones().get(u));
        }
    }

    private void componentes() {
        Escenario b = escenarios[1];
        DFS dfs = new DFS(preguntarRecursivo());
        long inicio = System.nanoTime();
        List<List<Integer>> comps = dfs.componentes(b.getGrafo());
        long tiempo = System.nanoTime() - inicio;
        System.out.printf("%s: %d componentes (%.3f ms)%n", dfs.nombre(), comps.size(), tiempo / 1e6);
        for (int c = 0; c < comps.size(); c++) {
            List<Integer> comp = comps.get(c);
            System.out.printf("  Componente %d: %d estaciones, p. ej. %s%n", c + 1, comp.size(),
                    b.getEstaciones().get(comp.get(0)));
        }
        ultimasComponentes = comps;
    }

    private void voraces() {
        Escenario c = escenarios[2];
        ResultadoArbol k = new Kruskal().calcular(c.getGrafo());
        System.out.println(k);
        ResultadoArbol p = new Prim().calcular(c.getGrafo());
        System.out.println(p);
        System.out.println(Math.abs(k.getPesoTotal() - p.getPesoTotal()) < 1e-6
                ? "Kruskal y Prim dan el mismo peso total."
                : "¡ATENCIÓN! Los pesos difieren: revisen la implementación.");
        ultimoArbol = k;
    }

    private void exportar() throws IOException {
        Path carpeta = Path.of("resultados");
        boolean algo = false;
        if (!ultimos.isEmpty()) {
            Path f = carpeta.resolve("ruta_app.geojson");
            ExportadorGeoJSON.exportarRutas(f, escenarios[0].getGrafo(), ultimos, ultimoOrigen, ultimoDestino);
            System.out.println("Rutas: " + f);
            algo = true;
        }
        if (ultimoArbol != null) {
            Path f = carpeta.resolve("mst_app.geojson");
            ExportadorGeoJSON.exportarArbol(f, escenarios[2].getGrafo(), ultimoArbol.getAristas(),
                    ultimoArbol.getAlgoritmo());
            System.out.println("MST: " + f);
            algo = true;
        }
        if (ultimasComponentes != null) {
            Path f = carpeta.resolve("componentes_app.geojson");
            ExportadorGeoJSON.exportarComponentes(f, escenarios[1].getGrafo(), ultimasComponentes);
            System.out.println("Componentes: " + f);
            algo = true;
        }
        System.out.println(algo ? "Ábrelos en https://geojson.io (arrastra el archivo a la página)."
                : "Primero ejecuta alguna ruta (3, 6-9), las componentes (5) o el MST (10).");
    }

    private void recordar(Escenario a, int i, int j, ResultadoBusqueda r) {
        Estacion o = a.getEstaciones().get(i);
        Estacion d = a.getEstaciones().get(j);
        if (o != ultimoOrigen || d != ultimoDestino) {
            ultimos.clear();
        }
        ultimos.add(r);
        ultimoOrigen = o;
        ultimoDestino = d;
    }

    /**
     * Pide una estación por id, código o parte del nombre.
     *
     * @return posición de la estación en el escenario, o -1 si se cancela
     */
    private int elegirEstacion(Escenario e, String rol) {
        while (true) {
            String texto = leer("Estación " + rol + " (id, código como GDL-001 o parte del nombre; vacío = lista): ");
            if (texto == null) {
                return -1;
            }
            if (texto.isBlank()) {
                for (int i = 0; i < e.getEstaciones().size() && i < 60; i++) {
                    System.out.println("  " + e.getEstaciones().get(i));
                }
                continue;
            }
            List<Integer> encontradas = e.buscarEstaciones(texto);
            if (encontradas.size() == 1) {
                System.out.println("  → " + e.getEstaciones().get(encontradas.get(0)));
                return encontradas.get(0);
            }
            if (encontradas.isEmpty()) {
                System.out.println("  No hay estaciones que coincidan en el escenario " + e.getNombre() + ".");
            } else {
                System.out.println("  Coinciden " + encontradas.size() + "; sé más específico:");
                for (int k = 0; k < encontradas.size() && k < 15; k++) {
                    System.out.println("    " + e.getEstaciones().get(encontradas.get(k)));
                }
            }
        }
    }

    private boolean preguntarRecursivo() {
        String r = leer("¿Versión recursiva? (s/n): ");
        return r != null && r.trim().toLowerCase().startsWith("s");
    }

    private int leerEntero(String mensaje) {
        while (true) {
            String texto = leer(mensaje);
            if (texto == null) {
                return 0;
            }
            try {
                return Integer.parseInt(texto.trim());
            } catch (NumberFormatException e) {
                System.out.println("Escribe un número entero.");
            }
        }
    }

    private String leer(String mensaje) {
        System.out.print(mensaje);
        if (!entrada.hasNextLine()) {
            return null;
        }
        return entrada.nextLine().trim();
    }
}
