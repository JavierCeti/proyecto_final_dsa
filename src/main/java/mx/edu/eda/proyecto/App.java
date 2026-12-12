package mx.edu.eda.proyecto;

import java.nio.file.Path;
import java.util.Scanner;

import mx.edu.eda.proyecto.datos.ConstructorEscenarios;
import mx.edu.eda.proyecto.datos.Escenario;
import mx.edu.eda.proyecto.modelo.Grafo;

/**
 * Menú de consola del proyecto.
 */
public class App {

    private final Scanner entrada = new Scanner(System.in, "UTF-8");
    private Escenario[] escenarios;

    /**
     * Punto de entrada.
     *
     * @param args el primer argumento opcional es la carpeta de datos crudos
     */
    public static void main(String[] args) {
        Path carpeta = args.length > 0 ? Path.of(args[0]) : ConstructorEscenarios.CARPETA_CRUDOS;
        new App().ejecutar(carpeta);
    }

    private void ejecutar(Path carpeta) {
        while (true) {
            System.out.println();
            System.out.println("=== Red de ciclovías MiBici ===");
            System.out.println("1. Cargar datos");
            System.out.println("2. Mostrar estadísticas");
            System.out.println("0. Salir");
            System.out.print("Opción: ");
            if (!entrada.hasNextLine()) {
                return;
            }
            String opcion = entrada.nextLine().trim();
            try {
                switch (opcion) {
                    case "1" -> escenarios = ConstructorEscenarios.cargarTodo(carpeta);
                    case "2" -> mostrarEstadisticas();
                    case "0" -> {
                        return;
                    }
                    default -> System.out.println("Opción no válida.");
                }
            } catch (Exception e) {
                System.out.println("Error: " + e.getMessage());
            }
        }
    }

    private void mostrarEstadisticas() {
        if (escenarios == null) {
            System.out.println("Primero carga los datos (opción 1).");
            return;
        }
        for (Escenario e : escenarios) {
            Grafo g = e.getGrafo();
            System.out.printf("%s | grado medio %.2f | peso total %.1f km%n", e, 2.0 * g.numAristas() / g.numNodos(),
                    g.pesoTotal() / 1000);
        }
    }
}
