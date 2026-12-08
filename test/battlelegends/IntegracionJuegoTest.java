package battlelegends;

import battlelegends.logros.Logro;
import battlelegends.logros.ProgresoJuego;
import battlelegends.logros.ResultadoBatalla;
import java.awt.Component;
import java.awt.Container;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import javax.imageio.ImageIO;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JTable;
import javax.swing.SwingUtilities;

/** Prueba el recorrido Swing -> resultado -> JDBC -> logros, sin abrir ventanas. */
public final class IntegracionJuegoTest {
    private static int comprobaciones;

    private static void verificar(boolean condicion, String mensaje) {
        comprobaciones++;
        if (!condicion) throw new AssertionError(mensaje);
    }

    private static Component buscar(Container raiz, String nombre) {
        for (Component componente : raiz.getComponents()) {
            if (nombre.equals(componente.getName())) return componente;
            if (componente instanceof Container hijo) {
                Component encontrado = buscar(hijo, nombre);
                if (encontrado != null) return encontrado;
            }
        }
        return null;
    }

    private static JButton boton(Container raiz, String nombre) {
        Component componente = buscar(raiz, nombre);
        if (!(componente instanceof JButton encontrado)) {
            throw new AssertionError("No existe el botón " + nombre);
        }
        return encontrado;
    }

    private static void actuar(PanelBatalla panel, String accion) {
        JButton control = boton(panel, accion);
        verificar(control.isEnabled(), "La acción " + accion + " está disponible");
        control.doClick(0);
        for (int paso = 0; paso < 500 && panel.estaAnimando(); paso++) {
            panel.avanzarAnimacion(50);
        }
        verificar(!panel.estaAnimando(), "La animación de " + accion + " termina");
    }

    private static ResultadoBatalla resultado(ProgresoJuego progreso, String id) {
        return progreso.historial().stream().filter(batalla -> batalla.id().equals(id))
                .findFirst().orElseThrow(() -> new AssertionError("No se persistió la batalla " + id));
    }

    private static void verificarBatallas(ProgresoJuego progreso) {
        int anteriores = progreso.historial().size();
        ModoBatalla modo = new ModoBatalla();
        modo.seleccionarDificultad("Fácil");
        Escenario escenario = CatalogoEscenarios.crearEscenarios()[1];
        Combate combate = modo.prepararEnfrentamiento(TipoCombatiente.MERC,
                TipoCombatiente.ARQUERO, escenario);
        String primeraId = combate.getIdBatalla();
        int[] finales = {0};
        int[] regresos = {0};
        PanelBatalla panel = new PanelBatalla(combate, escenario, () -> regresos[0]++, ganador -> {
            verificar(SwingUtilities.isEventDispatchThread(), "El resultado se entrega desde el hilo de Swing");
            finales[0]++;
            modo.registrarResultado();
        });
        try {
            modo.registrarResultado();
            verificar(progreso.historial().size() == anteriores,
                    "Una partida sin ganador no crea un resultado");

            actuar(panel, "defender");
            actuar(panel, "atacar");
            actuar(panel, "curar");
            actuar(panel, "habilidad");
            for (int intento = 0; intento < 20 && combate.verificarGanador() == null; intento++) {
                actuar(panel, "atacar");
            }
            verificar(combate.verificarGanador() == combate.getParticipante1(),
                    "Merc conserva su victoria frente a Armero Fácil");
            verificar(finales[0] == 1, "La victoria dispara un callback");
            verificar(progreso.historial().size() == anteriores + 1,
                    "El callback añade una batalla a JDBC");
            ResultadoBatalla primera = resultado(progreso, primeraId);
            verificar(primera.victoria() && primera.jugador().equals("Merc")
                    && primera.rival().equals("Armero") && primera.dificultad().equals("Fácil")
                    && primera.escenario().equals(escenario.getNombre()),
                    "El resultado conserva los participantes y la selección original");
            verificar(primera.turnos() == 7 && primera.ataques() == 4 && primera.defensas() == 1
                    && primera.habilidades() == 1 && primera.curaciones() == 1,
                    "Las cuatro acciones se registran desde el combate real");
            verificar(primera.vidaRestante() == 100 && primera.vidaMaxima() == 120,
                    "El guardado conserva el balance y la vida final originales");
            List<Logro> logrosTrasVictoria = progreso.listarLogros();
            verificar(logrosTrasVictoria.stream().anyMatch(Logro::desbloqueado),
                    "La batalla real desbloquea logros");

            modo.registrarResultado();
            modo.registrarResultado();
            verificar(progreso.historial().size() == anteriores + 1,
                    "Registrar otra vez el mismo callback no duplica la batalla");
            verificar(resultado(progreso, primeraId).equals(primera),
                    "El resultado original no se reemplaza al repetir el registro");
            verificar(progreso.listarLogros().equals(logrosTrasVictoria),
                    "Los logros y sus fechas permanecen al repetir el callback");

            boton(panel, "reiniciar").doClick(0);
            String segundaId = combate.getIdBatalla();
            verificar(!segundaId.equals(primeraId), "Reiniciar crea una identidad diferente");
            verificar(progreso.historial().size() == anteriores + 1,
                    "Reiniciar no borra resultados ni registra una batalla inconclusa");
            verificar(combate.getTurno() == 1 && combate.getDefensasRealizadas() == 0
                    && combate.getHabilidadesRealizadas() == 0 && combate.getCuracionesRealizadas() == 0,
                    "La revancha empieza sin estadísticas de la partida anterior");
            for (int intento = 0; intento < 20 && combate.verificarGanador() == null; intento++) {
                actuar(panel, "atacar");
            }
            verificar(finales[0] == 2 && progreso.historial().size() == anteriores + 2,
                    "La revancha notifica y persiste su propio resultado");
            ResultadoBatalla segunda = resultado(progreso, segundaId);
            verificar(segunda.turnos() == 5 && segunda.ataques() == 5
                    && segunda.defensas() == 0 && segunda.habilidades() == 0 && segunda.curaciones() == 0,
                    "Las estadísticas guardadas de la revancha están separadas");
            verificar(resultado(progreso, primeraId).equals(primera),
                    "Reiniciar y volver a ganar conserva el primer resultado");
        } finally {
            boton(panel, "volver").doClick(0);
        }
        verificar(regresos[0] == 1, "Volver conserva la navegación de batalla");
    }

    private static void verificarPanelLogros(ProgresoJuego progreso) throws Exception {
        int[] regresos = {0};
        PanelLogros panel = new PanelLogros(progreso, () -> regresos[0]++, () -> { });
        JTable logros = (JTable) buscar(panel, "tabla-logros");
        JTable historial = (JTable) buscar(panel, "tabla-historial");
        verificar(logros != null && historial != null, "El panel contiene ambas tablas");
        List<Logro> lista = progreso.listarLogros();
        List<ResultadoBatalla> batallas = progreso.historial();
        verificar(logros.getRowCount() == lista.size() && logros.getRowCount() > 0,
                "La tabla muestra el catálogo real de logros");
        verificar(historial.getRowCount() == batallas.size(), "La tabla muestra el historial persistido");
        long desbloqueados = lista.stream().filter(Logro::desbloqueado).count();
        int desbloqueadosVisibles = 0;
        for (int fila = 0; fila < logros.getRowCount(); fila++) {
            if ("Desbloqueado".equals(logros.getValueAt(fila, 0))) desbloqueadosVisibles++;
            for (int columna = 0; columna < logros.getColumnCount(); columna++) {
                verificar(!logros.isCellEditable(fila, columna), "Los logros son de consulta");
            }
        }
        verificar(desbloqueadosVisibles == desbloqueados, "El estado visible coincide con el guardado");
        for (int fila = 0; fila < historial.getRowCount(); fila++) {
            for (int columna = 0; columna < historial.getColumnCount(); columna++) {
                verificar(!historial.isCellEditable(fila, columna), "El historial no permite alterar resultados");
            }
        }
        JLabel resumen = (JLabel) buscar(panel, "resumen-logros");
        verificar(resumen != null && resumen.getText().contains(desbloqueados + " de " + lista.size())
                && resumen.getText().contains(batallas.size() + " batallas"),
                "El resumen muestra los totales actuales");
        verificar(boton(panel, "exportar-progreso").isEnabled()
                && boton(panel, "importar-progreso").isEnabled(),
                "La vista ofrece exportación e importación del progreso");
        panel.actualizar();
        verificar(logros.getRowCount() == lista.size() && historial.getRowCount() == batallas.size(),
                "Actualizar la vista no duplica las filas");

        panel.setSize(panel.getPreferredSize());
        distribuir(panel);
        BufferedImage imagen = new BufferedImage(panel.getWidth(), panel.getHeight(), BufferedImage.TYPE_INT_RGB);
        Graphics2D g = imagen.createGraphics();
        try { panel.printAll(g); } finally { g.dispose(); }
        Path salida = Path.of("build", "test-results", "logros.png");
        Files.createDirectories(salida.getParent());
        verificar(ImageIO.write(imagen, "png", salida.toFile()), "Se genera la captura del panel de logros");
        boton(panel, "volver-logros").doClick(0);
        verificar(regresos[0] == 1, "Volver desde logros ejecuta la navegación");
    }

    private static void distribuir(Container contenedor) {
        contenedor.doLayout();
        for (Component hijo : contenedor.getComponents()) {
            if (hijo instanceof Container siguiente) distribuir(siguiente);
        }
    }

    private static void verificarPreferencias(ProgresoJuego progreso) {
        Configuracion actual = new Configuracion();
        Map<String, String> anteriores = Map.of("volumen", Integer.toString(actual.getVolumen()),
                "dificultad", actual.getDificultad(), "gore", Boolean.toString(actual.isGoreActivado()));
        try {
            actual.cambiarVolumen(37);
            actual.cambiarDificultad("Difícil");
            actual.activarGore();
            actual.guardarPreferencias();
            Configuracion recuperada = new Configuracion();
            verificar(recuperada.getVolumen() == 37 && recuperada.getDificultad().equals("Difícil")
                    && recuperada.isGoreActivado(), "Otra configuración recupera los ajustes guardados");
            try (ProgresoJuego conexionNueva = new ProgresoJuego(progreso.getCarpetaDatos())) {
                verificar(conexionNueva.leerConfiguracion("volumen").orElseThrow().equals("37")
                        && conexionNueva.leerConfiguracion("gore").orElseThrow().equals("true"),
                        "Los ajustes existen al abrir una nueva fachada de persistencia");
            }
            progreso.guardarConfiguracion(Map.of("volumen", "61", "dificultad", "Normal", "gore", "false"));
            recuperada.cargarPreferenciasGuardadas();
            verificar(recuperada.getVolumen() == 61 && recuperada.getDificultad().equals("Normal")
                    && !recuperada.isGoreActivado(), "Recargar actualiza los tres ajustes de una instancia existente");
        } finally {
            progreso.guardarConfiguracion(anteriores);
        }
    }

    private static void verificarMenu() throws Exception {
        class MenuPrueba extends MenuPrincipal {
            int logros;
            int batallas;
            @Override public void mostrarLogros() { logros++; }
            @Override public void abrirModoBatalla() { batallas++; }
        }
        MenuPrueba menu = new MenuPrueba();
        Field opcion = MenuPrincipal.class.getDeclaredField("opcion");
        opcion.setAccessible(true);
        opcion.setInt(menu, 4);
        menu.seleccionarModo();
        verificar(menu.logros == 1 && menu.batallas == 0, "La nueva opción abre Logros");
        opcion.setInt(menu, 1);
        menu.seleccionarModo();
        verificar(menu.batallas == 1 && menu.logros == 1, "Modo Batalla conserva su opción original");
        opcion.setInt(menu, 5);
        menu.seleccionarModo();
        opcion.setInt(menu, -1);
        menu.seleccionarModo();
        verificar(menu.batallas == 1 && menu.logros == 1, "Salir o cerrar no abre otra pantalla");
    }

    public static void main(String[] args) throws Exception {
        String carpetaConfigurada = System.getProperty("battlelegends.datos");
        if (carpetaConfigurada == null || carpetaConfigurada.isBlank()) {
            throw new IllegalStateException("Ejecuta probar.sh o probar.bat: esta prueba requiere una carpeta de datos aislada.");
        }
        ProgresoJuego progreso = ProgresoJuego.instancia();
        verificar(progreso.getCarpetaDatos().equals(Path.of(carpetaConfigurada).toAbsolutePath().normalize()),
                "La integración utiliza la carpeta aislada del runner");
        SwingUtilities.invokeAndWait(() -> {
            try {
                verificarBatallas(progreso);
                verificarPanelLogros(progreso);
                verificarPreferencias(progreso);
                verificarMenu();
            } catch (Exception error) {
                throw new IllegalStateException("Falló la integración de las pantallas con el progreso.", error);
            }
        });
        System.out.println("OK: " + comprobaciones + " comprobaciones de combate, logros, preferencias y navegación.");
    }
}
