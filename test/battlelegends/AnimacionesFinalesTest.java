package battlelegends;

import battlelegends.logros.Logro;
import battlelegends.logros.ProgresoJuego;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.imageio.ImageIO;
import javax.swing.ImageIcon;
import javax.swing.SwingUtilities;

/** Regresión de la elección persistida, GIF finales y notificación del progreso. */
public final class AnimacionesFinalesTest {
    private static int comprobaciones;

    private static void verificar(boolean condicion, String mensaje) {
        comprobaciones++;
        if (!condicion) throw new AssertionError(mensaje);
    }

    private static void verificarPreferencia(ProgresoJuego progreso, Path datos) {
        progreso.guardarConfiguracion(Map.of("volumen", "19", "dificultad", "Difícil", "gore", "false"));
        Configuracion configuracion = new Configuracion();
        verificar(!configuracion.isGoreActivado(), "Se respeta la elección desactivada del jugador");
        configuracion.cambiarVolumen(23); // Un ajuste en memoria no debe reemplazar otro guardado.
        ModoBatalla modo = new ModoBatalla(configuracion);
        modo.configurarGore(true);
        verificar(modo.getErrorPreferencias() == null, "La selección se guarda correctamente");
        verificar(configuracion.isGoreActivado(), "La preparación actualiza la configuración compartida");
        verificar(new ModoBatalla(configuracion).isGoreActivado(), "Otra batalla conserva la selección");
        verificar(new Configuracion().isGoreActivado(), "Otra configuración recupera la selección activada");
        try (ProgresoJuego reabierto = new ProgresoJuego(datos)) {
            verificar(reabierto.leerConfiguracion("gore").orElseThrow().equals("true"),
                    "La elección está persistida en JDBC");
            verificar(reabierto.leerConfiguracion("volumen").orElseThrow().equals("19"),
                    "Elegir cinemática no sobrescribe el volumen guardado");
            verificar(reabierto.leerConfiguracion("dificultad").orElseThrow().equals("Difícil"),
                    "Elegir cinemática no sobrescribe la dificultad guardada");
        }
        modo.configurarGore(false);
        verificar(!configuracion.isGoreActivado() && !new ModoBatalla(configuracion).isGoreActivado(),
                "Otra batalla también conserva la selección desactivada");
        verificar(!new Configuracion().isGoreActivado(), "Otra configuración recupera false");
        ModoBatalla compatible = new ModoBatalla(true);
        verificar(compatible.isGoreActivado(), "El constructor boolean conserva la API anterior");
        compatible.configurarGore(false);
        compatible.configurarGore(true);
        verificar(progreso.leerConfiguracion("gore").orElseThrow().equals("false"),
                "El constructor boolean independiente no escribe preferencias globales");
        verificar(!new ModoBatalla().isGoreActivado(), "No se activa Gore por defecto");
    }

    private static ModoBatalla verificarResultados(ProgresoJuego progreso) {
        ModoBatalla modo = new ModoBatalla(new Configuracion());
        modo.seleccionarDificultad("Fácil");
        Combate combate = modo.prepararEnfrentamiento(TipoCombatiente.MERC,
                TipoCombatiente.ARQUERO, CatalogoEscenarios.crearEscenarios()[0]);
        verificar(modo.registrarResultado().isEmpty() && modo.getErrorGuardado() == null,
                "No se registra ni se notifica una batalla inconclusa");
        verificar(modo.nombreGifDelResultado() == null, "La cinemática espera al desenlace");
        for (int i = 0; i < 30 && combate.verificarGanador() == null; i++) combate.procesarTurno();
        verificar(combate.verificarGanador() == combate.getParticipante1(), "Se completa una victoria real");
        List<Logro> nuevos = modo.registrarResultado();
        verificar(nuevos.stream().anyMatch(logro -> logro.id().equals("primera_batalla")),
                "El controlador devuelve el logro de primera batalla para mostrarlo");
        verificar(nuevos.stream().anyMatch(logro -> logro.id().equals("primera_victoria")),
                "El controlador devuelve el logro de primera victoria para mostrarlo");
        verificar(nuevos.stream().allMatch(Logro::desbloqueado), "Solo se notifican logros desbloqueados");
        verificar(progreso.historial().size() == 1 && modo.getErrorGuardado() == null,
                "Resultado y logros se guardan sin error");
        verificar(modo.registrarResultado().isEmpty() && progreso.historial().size() == 1,
                "El mismo resultado no duplica logros ni historial");
        verificar(!modo.isGoreActivado() && modo.nombreGifDelResultado() != null,
                "La cinemática queda disponible para el botón aunque la reproducción automática esté desactivada");
        return modo;
    }

    private static void verificarGifs(ModoBatalla modo) throws Exception {
        String[] personajes = {"Runner", "Merc", "Armero"};
        Set<String> archivos = new HashSet<>();
        for (String ganador : personajes) for (String perdedor : personajes) {
            String nombre = modo.obtenerNombreGif(ganador, perdedor);
            if (ganador.equals(perdedor)) {
                verificar(nombre == null, "No se inventa un GIF para " + ganador + " contra sí mismo");
                continue;
            }
            verificar(nombre != null && modo.localizarGif(nombre) != null,
                    "El GIF de " + ganador + " contra " + perdedor + " existe");
            archivos.add(nombre);
            try (var entrada = modo.localizarGif(nombre).openStream();
                    var imagen = ImageIO.createImageInputStream(entrada)) {
                var lectores = ImageIO.getImageReadersByFormatName("gif");
                var lector = lectores.next();
                try {
                    lector.setInput(imagen);
                    verificar(lector.getNumImages(true) > 1, "El recurso conserva varios fotogramas");
                } finally {
                    lector.dispose();
                }
            }
        }
        verificar(archivos.size() == 6, "Se conservan las seis cinemáticas diferentes");
        ImageIcon icono = new ImageIcon(modo.localizarGif(modo.nombreGifDelResultado()));
        ModoBatalla.PanelAnimacion panel = new ModoBatalla.PanelAnimacion(icono);
        verificar(icono.getImageObserver() == panel, "El panel observa las actualizaciones del GIF original");
        // El GIF se decodifica de forma asíncrona. El cálculo del encuadre se verifica
        // con un fotograma ya decodificado, sin confundir una carga pendiente con un fallo.
        ModoBatalla.PanelAnimacion vistaEstable = new ModoBatalla.PanelAnimacion(
                new ImageIcon(ImageIO.read(modo.localizarGif(modo.nombreGifDelResultado()))));
        vistaEstable.setSize(640, 360);
        BufferedImage vista = new BufferedImage(640, 360, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = vista.createGraphics();
        vistaEstable.paint(g);
        g.dispose();
        int iluminados = 0;
        for (int y = 0; y < vista.getHeight(); y += 4) for (int x = 0; x < vista.getWidth(); x += 4) {
            if ((vista.getRGB(x, y) & 0xffffff) != 0) iluminados++;
        }
        verificar(iluminados > 1000, "El visor adaptado dibuja la cinemática");
    }

    private static void verificarErrorVisible(ModoBatalla modo, ProgresoJuego progreso,
            Path datos, Field instancia) throws Exception {
        Path archivo = datos.resolve("carpeta-ocupada-por-archivo");
        Files.writeString(archivo, "No es un directorio");
        Configuracion configuracion = new Configuracion();
        ModoBatalla preferencias = new ModoBatalla(configuracion);
        try {
            instancia.set(null, null);
            System.setProperty("battlelegends.datos", archivo.toString());
            verificar(modo.registrarResultado().isEmpty(), "Un fallo de almacenamiento no inventa logros");
            verificar(modo.getErrorGuardado() != null && modo.getErrorGuardado().contains("No se pudo guardar"),
                    "El error se entrega al panel para avisar al jugador");
            verificar(modo.nombreGifDelResultado() != null, "El fallo de guardado no elimina la cinemática");
            preferencias.configurarGore(true);
            verificar(configuracion.isGoreActivado() && preferencias.getErrorPreferencias() != null,
                    "La elección se conserva en la sesión y se informa del fallo de persistencia");
        } finally {
            instancia.set(null, progreso);
            System.setProperty("battlelegends.datos", datos.toString());
        }
        verificar(modo.registrarResultado().isEmpty() && modo.getErrorGuardado() == null,
                "Un registro posterior correcto limpia el aviso anterior sin duplicar el resultado");
    }

    public static void main(String[] args) throws Exception {
        // Aísla únicamente la instancia de esta prueba y restaura la del resto de la suite.
        Field instancia = ProgresoJuego.class.getDeclaredField("compartido");
        instancia.setAccessible(true);
        Object anterior = instancia.get(null);
        String propiedadAnterior = System.getProperty("battlelegends.datos");
        Path datos = Files.createTempDirectory("battle-legends-animaciones-finales-");
        try {
            instancia.set(null, null);
            System.setProperty("battlelegends.datos", datos.toString());
            ProgresoJuego progreso = ProgresoJuego.instancia();
            SwingUtilities.invokeAndWait(() -> {
                try {
                    verificarPreferencia(progreso, datos);
                    ModoBatalla modo = verificarResultados(progreso);
                    verificarGifs(modo);
                    verificarErrorVisible(modo, progreso, datos, instancia);
                } catch (Exception error) {
                    throw new IllegalStateException("Falló la integración de cinemáticas y logros", error);
                }
            });
            progreso.close();
        } finally {
            instancia.set(null, anterior);
            if (propiedadAnterior == null) System.clearProperty("battlelegends.datos");
            else System.setProperty("battlelegends.datos", propiedadAnterior);
            try (var rutas = Files.walk(datos)) {
                for (Path ruta : rutas.sorted(Comparator.reverseOrder()).toList()) Files.deleteIfExists(ruta);
            }
        }
        System.out.println("OK: " + comprobaciones + " comprobaciones de cinemáticas, preferencias y avisos de logros.");
    }
}
