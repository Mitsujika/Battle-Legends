package battlelegends;

import battlelegends.logros.Logro;
import battlelegends.logros.ProgresoJuego;
import battlelegends.logros.SistemaLogros;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Container;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import javax.imageio.ImageIO;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;

/** Verifica el acceso al progreso y al GIF sin interrumpir un turno animado. */
public final class LogrosBatallaVisiblesTest {
    private static int comprobaciones;

    private static void verificar(boolean condicion, String descripcion) {
        comprobaciones++;
        if (!condicion) throw new AssertionError(descripcion);
    }

    private static Component buscar(Container raiz, String nombre) {
        for (Component componente : raiz.getComponents()) {
            if (nombre.equals(componente.getName())) return componente;
            if (componente instanceof Container contenedor) {
                Component hallado = buscar(contenedor, nombre);
                if (hallado != null) return hallado;
            }
        }
        return null;
    }

    private static JButton boton(Container raiz, String nombre) {
        Component componente = buscar(raiz, nombre);
        verificar(componente instanceof JButton, "Existe el botón " + nombre);
        return (JButton) componente;
    }

    private static void distribuir(Container contenedor) {
        contenedor.doLayout();
        for (Component componente : contenedor.getComponents()) {
            if (componente instanceof Container hijo) distribuir(hijo);
        }
    }

    private static void comprobarDiseno(PanelBatalla panel, int ancho, int alto) throws Exception {
        panel.setSize(ancho, alto);
        distribuir(panel);
        Rectangle area = new Rectangle(0, 0, ancho, alto);
        List<Rectangle> controles = new ArrayList<>();
        for (String nombre : List.of("atacar", "defender", "habilidad", "curar", "reiniciar",
                "ver-animacion-final", "logros-batalla", "volver", "estado-progreso-batalla")) {
            Component componente = buscar(panel, nombre);
            verificar(componente != null && componente.isVisible(), nombre + " visible a " + ancho);
            Rectangle limites = SwingUtilities.convertRectangle(componente.getParent(), componente.getBounds(), panel);
            verificar(limites.width > 0 && limites.height > 0 && area.contains(limites),
                    nombre + " cabe en la ventana a " + ancho);
            for (Rectangle anterior : controles) {
                verificar(!anterior.intersects(limites), "Los controles no se superponen a " + ancho);
            }
            controles.add(limites);
        }
        JLabel aviso = (JLabel) buscar(panel, "estado-progreso-batalla");
        verificar(aviso.getFontMetrics(aviso.getFont()).stringWidth(aviso.getText()) <= aviso.getWidth(),
                "El aviso de logros completo cabe a " + ancho);
        BorderLayout layout = (BorderLayout) panel.getLayout();
        Component cabecera = layout.getLayoutComponent(BorderLayout.NORTH);
        Component pie = layout.getLayoutComponent(BorderLayout.SOUTH);
        verificar(pie.getY() - cabecera.getY() - cabecera.getHeight() >= 100,
                "Queda un área central para los personajes a " + ancho);
        BufferedImage imagen = new BufferedImage(ancho, alto, BufferedImage.TYPE_INT_RGB);
        var grafico = imagen.createGraphics();
        panel.paint(grafico);
        grafico.dispose();
        Path salida = Path.of("build/test-results/logros-batalla-" + ancho + ".png");
        Files.createDirectories(salida.getParent());
        verificar(ImageIO.write(imagen, "png", salida.toFile()), "Se genera la captura " + ancho);
    }

    private static void comprobarBatalla() throws Exception {
        Combate combate = new Combate(new Jugador("Merc", "Merc", 100, 200, 8),
                new Enemigo("Armero", "Armero", 40, 18, 6, "Normal"));
        combate.iniciarCombate();
        List<Logro> nuevos = SistemaLogros.catalogo().stream().limit(2).map(logro -> logro.desbloquear(1)).toList();
        PanelBatalla[] referencia = new PanelBatalla[1];
        int[] finales = {0};
        int[] reproducciones = {0};
        PanelBatalla panel = new PanelBatalla(combate, CatalogoEscenarios.crearEscenarios()[0], () -> { }, ganador -> {
            finales[0]++;
            referencia[0].mostrarProgreso(nuevos, null);
            referencia[0].configurarAnimacionFinal(() -> reproducciones[0]++);
        });
        referencia[0] = panel;
        JButton logros = boton(panel, "logros-batalla");
        JButton animacion = boton(panel, "ver-animacion-final");
        JLabel aviso = (JLabel) buscar(panel, "estado-progreso-batalla");
        verificar(logros.isEnabled(), "Se pueden consultar los logros antes de empezar");
        verificar(!animacion.isEnabled(), "El GIF no está disponible antes del resultado");
        panel.configurarAnimacionFinal(() -> reproducciones[0]++);
        animacion.doClick(0);
        verificar(reproducciones[0] == 0, "Un callback no permite reproducir antes del resultado");
        boton(panel, "atacar").doClick(0);
        verificar(panel.estaAnimando(), "El ataque comienza su animación");
        verificar(!logros.isEnabled() && !animacion.isEnabled(), "Ningún diálogo interrumpe el turno");
        panel.avanzarAnimacion(5000);
        verificar(!panel.estaAnimando() && combate.verificarGanador() != null, "El combate llega al desenlace");
        verificar(finales[0] == 1, "El resultado se notifica una sola vez");
        verificar(logros.isEnabled() && animacion.isEnabled(), "Logros y GIF disponibles al terminar");
        verificar(aviso.getText().contains("2 logros") && aviso.getText().contains("Primer combate")
                && aviso.getText().contains("Primera victoria"), "Se anuncian los logros del resultado");
        String mensaje = aviso.getText();
        animacion.doClick(0);
        panel.avanzarAnimacion(1000);
        verificar(reproducciones[0] == 1 && mensaje.equals(aviso.getText()),
                "Reproducir y avanzar el reloj conservan el aviso de logros");
        comprobarDiseno(panel, 640, 440);
        comprobarDiseno(panel, 1100, 619);
        panel.mostrarProgreso(SistemaLogros.catalogo().stream().map(logro -> logro.desbloquear(1)).toList(), null);
        verificar(aviso.getText().contains("7 logros") && aviso.getToolTipText().contains("Segunda oportunidad"),
                "Varios desbloqueos conservan el detalle completo en el aviso emergente");
        panel.mostrarProgreso(List.of(), "La base de datos está bloqueada.");
        panel.avanzarAnimacion(1000);
        verificar(aviso.getText().contains("No se pudo guardar")
                && aviso.getToolTipText().contains("bloqueada"), "El fallo de guardado queda visible");
        verificar(animacion.isEnabled(), "Un fallo de guardado no cancela el GIF");
        panel.mostrarProgreso(List.of(), null);
        verificar(aviso.getText().contains("Batalla guardada") && aviso.getToolTipText() == null,
                "Una batalla sin nuevos logros informa el guardado");
        boton(panel, "reiniciar").doClick(0);
        verificar(aviso.getText().startsWith("Completa la batalla") && aviso.getToolTipText() == null,
                "Reiniciar restablece el aviso");
        verificar(!animacion.isEnabled() && logros.isEnabled(), "Reiniciar descarta el callback del GIF");
        animacion.doClick(0);
        verificar(reproducciones[0] == 1, "No reaparece la animación de la partida anterior");
        boton(panel, "volver").doClick(0);
        verificar(!logros.isEnabled() && !animacion.isEnabled(), "Cerrar bloquea la navegación del panel retirado");
    }

    private static void comprobarRegreso() throws Exception {
        Path carpeta = Files.createTempDirectory("Battle Legends logros visibles (1) ");
        try (ProgresoJuego progreso = new ProgresoJuego(carpeta)) {
            int[] regresos = {0};
            JPanel desdeMenu = new PanelLogros(progreso, () -> regresos[0]++, () -> { });
            JPanel desdeBatalla = new PanelLogros(progreso, () -> regresos[0]++, () -> { }, "Volver a la batalla");
            verificar("Volver al menú".equals(boton(desdeMenu, "volver-logros").getText()),
                    "Desde el menú conserva su navegación");
            JButton volverBatalla = boton(desdeBatalla, "volver-logros");
            verificar("Volver a la batalla".equals(volverBatalla.getText()),
                    "Desde batalla la navegación describe el regreso correcto");
            volverBatalla.doClick(0);
            verificar(regresos[0] == 1, "Regresar ejecuta el cierre del diálogo de logros");
        } finally {
            try (var rutas = Files.walk(carpeta)) {
                for (Path ruta : rutas.sorted(java.util.Comparator.reverseOrder()).toList()) Files.deleteIfExists(ruta);
            }
        }
    }

    public static void main(String[] args) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            try {
                comprobarBatalla();
                comprobarRegreso();
            } catch (Exception error) {
                throw new IllegalStateException("Falló la visibilidad de logros en batalla.", error);
            }
        });
        System.out.println("OK: " + comprobaciones + " comprobaciones de avisos, acceso a logros, reproducción final y diseño 640/1100.");
    }
}
