package battlelegends;

import java.awt.Component;
import java.awt.Container;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.imageio.ImageIO;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.SwingUtilities;

/** Comprueba que el menú visual conserva las seis rutas del controlador. */
public final class MenuVisualTest {
    private static int comprobaciones;

    private static void verificar(boolean condicion, String mensaje) {
        comprobaciones++;
        if (!condicion) throw new AssertionError(mensaje);
    }

    private static Component buscar(Container raiz, String nombre) {
        for (Component hijo : raiz.getComponents()) {
            if (nombre.equals(hijo.getName())) return hijo;
            if (hijo instanceof Container contenedor) {
                Component encontrado = buscar(contenedor, nombre);
                if (encontrado != null) return encontrado;
            }
        }
        return null;
    }

    private static void distribuir(Container padre) {
        padre.doLayout();
        for (Component hijo : padre.getComponents()) if (hijo instanceof Container c) distribuir(c);
    }

    private static void comprobar() throws Exception {
        int[] opcion = {-1};
        PanelMenuPrincipal menu = new PanelMenuPrincipal(valor -> opcion[0] = valor);
        Map<String, Integer> opciones = new LinkedHashMap<>();
        opciones.put("menu-historia", 0);
        opciones.put("menu-batalla", 1);
        opciones.put("menu-configuracion", 2);
        opciones.put("menu-escenarios", 3);
        opciones.put("menu-logros", 4);
        opciones.put("menu-salir", 5);
        for (var entrada : opciones.entrySet()) {
            Component control = buscar(menu, entrada.getKey());
            verificar(control instanceof JButton, "El menú ofrece " + entrada.getKey());
            ((JButton) control).doClick(0);
            verificar(opcion[0] == entrada.getValue(), "La tarjeta conserva su acción original");
        }
        verificar(((JLabel) buscar(menu, "version-juego")).getText().contains(BattleLegends.VERSION),
                "La versión visible distingue la carpeta nueva");
        for (int[] dimension : new int[][] {{760, 540}, {1000, 620}}) {
            menu.setSize(dimension[0], dimension[1]);
            distribuir(menu);
            Rectangle area = new Rectangle(0, 0, dimension[0], dimension[1]);
            java.util.List<Rectangle> posiciones = new java.util.ArrayList<>();
            for (String nombre : opciones.keySet()) {
                Component boton = buscar(menu, nombre);
                Rectangle limites = SwingUtilities.convertRectangle(boton.getParent(), boton.getBounds(), menu);
                verificar(boton.isVisible() && limites.width > 100 && limites.height > 30 && area.contains(limites),
                        "La opción " + nombre + " cabe a " + dimension[0]);
                for (Rectangle anterior : posiciones) verificar(!anterior.intersects(limites), "Las opciones no se superponen");
                posiciones.add(limites);
            }
            BufferedImage imagen = new BufferedImage(dimension[0], dimension[1], BufferedImage.TYPE_INT_RGB);
            var g = imagen.createGraphics();
            menu.paint(g);
            g.dispose();
            Path salida = Path.of("build/test-results/menu-" + dimension[0] + ".png");
            Files.createDirectories(salida.getParent());
            verificar(ImageIO.write(imagen, "png", salida.toFile()), "Se renderiza el menú real");
        }
    }

    public static void main(String[] args) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            try { comprobar(); }
            catch (Exception e) { throw new IllegalStateException(e); }
        });
        System.out.println("OK: " + comprobaciones + " comprobaciones del menú, seis opciones y diseño 760/1000.");
    }
}
