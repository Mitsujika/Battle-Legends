package battlelegends;

import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/** Ejecuta pruebas del dominio, integración real y regresiones Swing sin servidor gráfico. */
public final class PruebasProyecto {
    @FunctionalInterface private interface Prueba { void ejecutar() throws Exception; }
    private static final Path RESULTADOS = Path.of("build/test-results");

    public static void main(String[] args) throws Exception {
        javax.swing.SwingUtilities.invokeAndWait(TemaJuego::aplicar);
        Files.createDirectories(RESULTADOS);
        if (System.getProperty("battlelegends.datos") == null) {
            System.setProperty("battlelegends.datos", Files.createTempDirectory("battle-legends-pruebas-").toString());
        }
        ejecutar("modelo", () -> ModeloRubricaTest.main(new String[0]));
        ejecutar("recursos-originales", () -> RecursosConservadosTest.main(new String[0]));
        ejecutar("progreso", () -> ProgresoRubricaTest.main(new String[0]));
        ejecutar("acciones", () -> AccionesBatallaTest.main(new String[0]));
        ejecutar("batallas", () -> BatallaSpritesSmokeTest.main(new String[] {
            "jar", RESULTADOS.resolve("batalla.png").toString()
        }));
        ejecutar("historia", () -> HistoriaCheck.main(new String[0]));
        ejecutar("historia-narrada", () -> HistoriaNarradaTest.main(new String[0]));
        ejecutar("audio", () -> battlelegends.audio.ReproductorJavaSoundTest.main(new String[0]));
        ejecutar("musica-batalla", () -> MusicaBatallaTest.main(new String[0]));
        ejecutar("integracion-ui", () -> IntegracionJuegoTest.main(new String[0]));
        ejecutar("menu-visual", () -> MenuVisualTest.main(new String[0]));
        ejecutar("logros-visibles", () -> LogrosBatallaVisiblesTest.main(new String[0]));
        ejecutar("animaciones-finales", () -> AnimacionesFinalesTest.main(new String[0]));
        ejecutar("diagnostico", DiagnosticoIntegracion::comprobar);
        System.out.println("OK: 14 grupos de pruebas. Informes en build/test-results/.");
    }

    private static void ejecutar(String nombre, Prueba prueba) throws Exception {
        PrintStream consola = System.out;
        PrintStream errores = System.err;
        Path archivo = RESULTADOS.resolve(nombre + ".log");
        consola.println("Probando " + nombre + "...");
        try (PrintStream registro = new PrintStream(Files.newOutputStream(archivo), true, StandardCharsets.UTF_8)) {
            System.setOut(registro);
            System.setErr(registro);
            try {
                prueba.ejecutar();
            } catch (Throwable error) {
                error.printStackTrace(registro);
                consola.println("ERROR en " + nombre + ". Revisa " + archivo);
                if (error instanceof Exception excepcion) throw excepcion;
                if (error instanceof Error fatal) throw fatal;
                throw new AssertionError(error);
            } finally {
                System.setOut(consola);
                System.setErr(errores);
            }
        }
        consola.println("OK " + nombre);
    }
}
