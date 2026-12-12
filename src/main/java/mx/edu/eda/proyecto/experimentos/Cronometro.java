package mx.edu.eda.proyecto.experimentos;

import java.util.Arrays;

/**
 * Medición de tiempo con {@link System#nanoTime()} y estadísticos simples.
 *
 * <p>Buenas prácticas que seguimos (sin usar JMH, para mantenerlo simple):</p>
 * <ul>
 *   <li><b>Calentamiento:</b> antes de medir se ejecuta la tarea varias veces, para que el
 *       compilador JIT optimice el código y no midamos al intérprete.</li>
 *   <li><b>Repeticiones y mediana:</b> se repite 30 veces y se reporta la mediana, que es
 *       robusta ante pausas del recolector de basura o del sistema operativo.</li>
 *   <li>Se usa el resultado de la tarea (ver {@link #sumidero}) para que el JIT no elimine
 *       código "muerto".</li>
 * </ul>
 */
public final class Cronometro {

    /** Acumula algo de cada resultado para que el JIT no descarte la ejecución. */
    public static volatile long sumidero;

    private Cronometro() {
    }

    /** Tarea a medir; regresa cualquier número derivado del resultado. */
    public interface Tarea {
        /**
         * Ejecuta la tarea una vez.
         *
         * @return un número derivado del resultado (p. ej. nodos expandidos)
         */
        long ejecutar();
    }

    /**
     * Ejecuta {@code calentamiento} veces sin medir y luego {@code repeticiones} veces midiendo.
     *
     * @param tarea         tarea a medir
     * @param calentamiento ejecuciones previas sin medir
     * @param repeticiones  ejecuciones medidas
     * @return tiempos en nanosegundos de cada repetición
     */
    public static long[] medir(Tarea tarea, int calentamiento, int repeticiones) {
        for (int i = 0; i < calentamiento; i++) {
            sumidero += tarea.ejecutar();
        }
        long[] tiempos = new long[repeticiones];
        for (int i = 0; i < repeticiones; i++) {
            long inicio = System.nanoTime();
            sumidero += tarea.ejecutar();
            tiempos[i] = System.nanoTime() - inicio;
        }
        return tiempos;
    }

    /**
     * @param valores datos (no se modifican)
     * @return la mediana; con número par de datos, el promedio de los dos centrales
     */
    public static long mediana(long[] valores) {
        if (valores.length == 0) {
            return 0;
        }
        long[] copia = Arrays.copyOf(valores, valores.length);
        Arrays.sort(copia);
        int mitad = copia.length / 2;
        if (copia.length % 2 == 1) {
            return copia[mitad];
        }
        return (copia[mitad - 1] + copia[mitad]) / 2;
    }

    /**
     * @param valores datos
     * @return el mínimo
     */
    public static long minimo(long[] valores) {
        long m = Long.MAX_VALUE;
        for (long v : valores) {
            m = Math.min(m, v);
        }
        return valores.length == 0 ? 0 : m;
    }

    /**
     * @param valores datos
     * @return el máximo
     */
    public static long maximo(long[] valores) {
        long m = Long.MIN_VALUE;
        for (long v : valores) {
            m = Math.max(m, v);
        }
        return valores.length == 0 ? 0 : m;
    }

    /**
     * Memoria del heap en uso, en bytes. Es <b>aproximada</b>: depende de cuándo corra el
     * recolector de basura y de lo que asignen otros hilos de la JVM.
     *
     * @return bytes usados (total − libre)
     */
    public static long memoriaUsada() {
        Runtime rt = Runtime.getRuntime();
        return rt.totalMemory() - rt.freeMemory();
    }

    /**
     * Pide al recolector de basura que corra (es sólo una sugerencia a la JVM) y espera un poco.
     */
    public static void limpiarMemoria() {
        System.gc();
        try {
            Thread.sleep(20);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
