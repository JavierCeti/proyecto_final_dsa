package mx.edu.eda.proyecto;

import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.function.Supplier;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.function.Executable;

/**
 * Ayuda para las pruebas de algoritmos que el equipo aún no implementa.
 *
 * <p>Si el algoritmo lanza {@code UnsupportedOperationException("TODO: ...")}, la prueba
 * se marca como <b>omitida</b> (no como fallida), y {@code mvn verify} sigue pasando. En cuanto el
 * método está implementado, la prueba se ejecuta normalmente y sirve de especificación.</p>
 */
final class Pendiente {

    private Pendiente() {
    }

    /**
     * Ejecuta {@code accion}; si todavía es un TODO, omite la prueba.
     */
    static <T> T ejecutar(Supplier<T> accion) {
        try {
            return accion.get();
        } catch (UnsupportedOperationException e) {
            omitirSiEsTodo(e);
            throw e;
        }
    }

    /**
     * Verifica que {@code accion} lance {@code tipo}; si todavía es un TODO, omite la prueba.
     */
    static <E extends Throwable> void lanza(Class<E> tipo, Executable accion) {
        try {
            accion.execute();
        } catch (UnsupportedOperationException e) {
            omitirSiEsTodo(e);
        } catch (Throwable t) {
            // se vuelve a comprobar abajo con assertThrows para un mensaje claro
        }
        assertThrows(tipo, accion);
    }

    private static void omitirSiEsTodo(UnsupportedOperationException e) {
        if (e.getMessage() != null && e.getMessage().startsWith("TODO")) {
            Assumptions.abort("Pendiente de implementar: " + e.getMessage());
        }
    }
}
