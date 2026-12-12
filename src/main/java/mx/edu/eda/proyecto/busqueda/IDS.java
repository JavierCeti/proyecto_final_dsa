package mx.edu.eda.proyecto.busqueda;

import java.util.ArrayList;

import mx.edu.eda.proyecto.modelo.Grafo;

/**
 * Búsqueda en profundidad iterativa (IDS). <b>Responsable: Integrante B (Aldo Ricoy).</b>
 *
 * <p>Ejecuta {@link DLS} con límites L = 0, 1, 2, ... hasta encontrar SOLUCION o FALLO.
 * Encuentra el camino con <b>menos aristas</b>, igual que BFS, pero usa memoria
 * O(b·d) en lugar de O(b<sup>d</sup>). Registra los nodos generados en cada iteración para
 * compararlos con BFS. Guía: {@code docs/guia_ids.md}.</p>
 *
 * <p>Complejidad: tiempo O(b<sup>d</sup>) (los niveles superiores se repiten, pero el último
 * domina), espacio O(b·d).</p>
 */
public class IDS extends BusquedaBase {

    private final int profundidadMaxima;

    /**
     * @param profundidadMaxima L más grande a intentar (para no iterar sin fin)
     */
    public IDS(int profundidadMaxima) {
        if (profundidadMaxima < 0) {
            throw new IllegalArgumentException("La profundidad máxima no puede ser negativa");
        }
        this.profundidadMaxima = profundidadMaxima;
    }

    /** @return profundidad máxima que se intentará */
    public int getProfundidadMaxima() {
        return profundidadMaxima;
    }

    @Override
    public String nombre() {
        return "IDS";
    }

    /**
     * <pre>
     * validar(grafo, origen, destino)
     * total ← nuevo ResultadoBusqueda(nombre()) ; porIteracion ← lista vacía
     * para L desde 0 hasta profundidadMaxima:
     *     dls ← new DLS(L) ; dls.setLimiteExpansiones(limiteExpansiones - expandidosAcumulados)
     *     r ← dls.buscar(grafo, origen, destino)
     *     porIteracion.agregar(r.getNodosGenerados())
     *     acumular expandidos y generados ; fronteraMaxima ← máx(fronteraMaxima, r.getFronteraMaxima())
     *     si r no terminó: total.setTerminado(falso) ; estado ← CORTE ; salir
     *     si r.estado = SOLUCION: copiar camino ; estado ← SOLUCION ; salir
     *     si r.estado = FALLO:    estado ← FALLO ; salir      // ya no tiene caso subir L
     *     // si fue CORTE, seguir con L + 1
     * si se acabaron los L con CORTE: estado ← CORTE
     * total.setGeneradosPorIteracion(porIteracion) ; tiempo total
     * </pre>
     *
     * <p>Con solución a profundidad d, la lista {@code generadosPorIteracion} tiene d + 1
     * elementos (L = 0..d).</p>
     *
     * @param grafo   grafo
     * @param origen  nodo inicial
     * @param destino nodo meta
     * @return resultado con estado y nodos generados por iteración
     */
    @Override
    public ResultadoBusqueda buscar(Grafo grafo, int origen, int destino) {
        validar(grafo, origen, destino);
        ResultadoBusqueda total = new ResultadoBusqueda(nombre());
        long inicio = System.nanoTime();
        ArrayList<Long> porIteracion = new ArrayList<>();
        long expandidos = 0;
        long generados = 0;
        int fronteraMaxima = 0;
        total.setEstado(EstadoDLS.CORTE); // si se acaban los límites sin solución

        for (int l = 0; l <= profundidadMaxima; l++) {
            DLS dls = new DLS(l);
            if (limiteExpansiones != Long.MAX_VALUE) {
                dls.setLimiteExpansiones(Math.max(1, limiteExpansiones - expandidos));
            }
            ResultadoBusqueda r = dls.buscar(grafo, origen, destino);
            porIteracion.add(r.getNodosGenerados());
            expandidos += r.getNodosExpandidos();
            generados += r.getNodosGenerados();
            fronteraMaxima = Math.max(fronteraMaxima, r.getFronteraMaxima());

            if (!r.isTerminado()) {
                total.setTerminado(false);
                break;
            }
            if (r.getEstado() == EstadoDLS.SOLUCION) {
                total.setEstado(EstadoDLS.SOLUCION);
                total.fijarCamino(grafo, r.getCamino());
                break;
            }
            if (r.getEstado() == EstadoDLS.FALLO) {
                total.setEstado(EstadoDLS.FALLO); // subir el límite ya no ayuda
                break;
            }
        }

        total.setGeneradosPorIteracion(porIteracion);
        total.setNodosExpandidos(expandidos);
        total.setNodosGenerados(generados);
        total.setFronteraMaxima(fronteraMaxima);
        total.setTiempoNs(System.nanoTime() - inicio);
        return total;
    }
}
