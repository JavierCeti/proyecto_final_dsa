package mx.edu.eda.proyecto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import mx.edu.eda.proyecto.datos.CargadorMiBici;
import mx.edu.eda.proyecto.datos.CargadorOSM;
import mx.edu.eda.proyecto.datos.ConstructorEscenarios;
import mx.edu.eda.proyecto.datos.Escenario;
import mx.edu.eda.proyecto.modelo.Estacion;
import mx.edu.eda.proyecto.modelo.Grafo;

/** Pruebas de los cargadores con los datos reales de datos/crudos. */
class DatosRealesTest {

    private static List<Estacion> estaciones;
    private static Grafo vial;

    @BeforeAll
    static void cargar() throws IOException {
        Path crudos = ConstructorEscenarios.CARPETA_CRUDOS;
        estaciones = CargadorMiBici.cargar(crudos.resolve(ConstructorEscenarios.ARCHIVO_ESTACIONES));
        vial = CargadorOSM.cargar(crudos.resolve(ConstructorEscenarios.ARCHIVO_OSM));
    }

    @Test
    void leeLas470EstacionesConAcentosYComillas() {
        assertEquals(470, estaciones.size());
        Estacion primera = estaciones.get(0);
        assertEquals(2, primera.getId());
        assertEquals("GDL-001", primera.getCodigo());
        assertEquals(20.666378, primera.getLat(), 1e-9);
        assertEquals(-103.34882, primera.getLon(), 1e-9);
        boolean conComa = false;
        boolean conAcento = false;
        for (Estacion e : estaciones) {
            conComa |= e.getNombre().equals("(GDL-261) C. Jarauta, Javier Mina");
            conAcento |= e.getNombre().contains("Niños héroes");
        }
        assertTrue(conComa, "el nombre entre comillas con coma se lee completo");
        assertTrue(conAcento, "el latin1 se decodifica bien");
    }

    @Test
    void separaCamposConComillasEscapadas() {
        assertEquals(List.of("1", "a, \"b\"", "3"), CargadorMiBici.separarCampos("1,\"a, \"\"b\"\"\",3\r"));
    }

    @Test
    void escenarioACumpleTamanoMinimoYEsConexo() {
        Escenario a = ConstructorEscenarios.construirA(vial, estaciones);
        Grafo g = a.getGrafo();
        assertTrue(g.numNodos() >= 2000 && g.numNodos() <= 6000, "nodos: " + g.numNodos());
        assertTrue(g.numAristas() >= 2000, "aristas: " + g.numAristas());
        assertEquals(vial.numNodos(), g.numNodos() + a.getNodosDescartados());
        assertTrue(a.getEstaciones().size() >= 10, "estaciones ancladas: " + a.getEstaciones().size());
        for (int i = 0; i < a.getEstaciones().size(); i++) {
            assertTrue(a.distanciaAnclaje(i) <= ConstructorEscenarios.MAX_ANCLAJE_METROS, "anclaje lejano: " + a.distanciaAnclaje(i));
        }
    }

    @Test
    void escenarioBConRadio500TieneVariasComponentes() {
        Escenario b = ConstructorEscenarios.construirB(estaciones, ConstructorEscenarios.RADIO_B_METROS);
        assertEquals(470, b.getGrafo().numNodos());
        assertEquals(6, b.getComponentesOriginales());
    }

    @Test
    void escenarioCEsCompletoYExigeCienNodos() {
        Escenario c = ConstructorEscenarios.construirC(estaciones, 100, 7);
        assertEquals(100, c.getGrafo().numNodos());
        assertEquals(100 * 99 / 2, c.getGrafo().numAristas());
        assertThrows(IllegalStateException.class, () -> ConstructorEscenarios.construirC(estaciones, 99, 7));
    }

    @Test
    void escenarioAMuyPequenoLanzaExcepcion() {
        assertThrows(IllegalStateException.class,
                () -> ConstructorEscenarios.construirA(GrafosDePrueba.cuadricula(10, 10), estaciones));
    }

    @Test
    void losCrudosExisten() {
        assertTrue(Files.exists(ConstructorEscenarios.CARPETA_CRUDOS.resolve(ConstructorEscenarios.ARCHIVO_OSM)));
    }
}
