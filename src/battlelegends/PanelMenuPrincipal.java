package battlelegends;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.function.IntConsumer;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

/** Menú visual; las opciones siguen delegando en el mismo controlador del juego. */
public final class PanelMenuPrincipal extends JPanel {
    private final BufferedImage fondo = RecursosJuego.cargarImagen("/battlelegends/escenarios/ciudad-del-eclipse.png");

    public PanelMenuPrincipal(IntConsumer seleccionar) {
        super(new BorderLayout(26, 26));
        setName("panel-menu-principal");
        setPreferredSize(new Dimension(1000, 620));
        setMinimumSize(new Dimension(760, 540));
        setBorder(BorderFactory.createEmptyBorder(26, 32, 25, 32));

        JPanel superior = transparente(new BorderLayout());
        JLabel marca = etiqueta("BL  /  BATTLE LEGENDS", 13, Font.BOLD, TemaJuego.TEXTO);
        superior.add(marca, BorderLayout.WEST);
        JLabel version = etiqueta("VERSIÓN " + BattleLegends.VERSION, 11, Font.BOLD, TemaJuego.SECUNDARIO);
        version.setName("version-juego");
        superior.add(version, BorderLayout.EAST);
        add(superior, BorderLayout.NORTH);

        JPanel centro = transparente(new GridLayout(1, 2, 28, 0));
        JPanel presentacion = transparente(null);
        presentacion.setLayout(new BoxLayout(presentacion, BoxLayout.Y_AXIS));
        presentacion.add(Box.createVerticalGlue());
        JLabel antetitulo = etiqueta("TU PRÓXIMO COMBATE EMPIEZA AQUÍ", 11, Font.BOLD, TemaJuego.ACENTO);
        presentacion.add(antetitulo);
        presentacion.add(Box.createVerticalStrut(18));
        JLabel titulo = etiqueta("<html>BATTLE<br>LEGENDS</html>", 49, Font.BOLD, TemaJuego.TEXTO);
        titulo.setName("titulo-juego");
        presentacion.add(titulo);
        presentacion.add(Box.createVerticalStrut(20));
        presentacion.add(etiqueta("<html>Descubre la historia.<br>Elige tu personaje. Entra en batalla.</html>",
                15, Font.PLAIN, new Color(208, 215, 230)));
        presentacion.add(Box.createVerticalStrut(28));
        JLabel personajes = etiqueta("MERC   /   RUNNER   /   ARMERO", 11, Font.BOLD, TemaJuego.CIAN);
        presentacion.add(personajes);
        presentacion.add(Box.createVerticalGlue());
        centro.add(presentacion);

        JPanel opciones = transparente(new BorderLayout(0, 15));
        opciones.add(etiqueta("ELIGE TU CAMINO", 13, Font.BOLD, TemaJuego.SECUNDARIO), BorderLayout.NORTH);
        JPanel tarjetas = transparente(new GridLayout(2, 2, 13, 13));
        tarjetas.add(tarjeta("Modo Batalla", "Domina tus habilidades", "01", true, 1, seleccionar));
        tarjetas.add(tarjeta("Modo Historia", "Descubre tu destino", "02", false, 0, seleccionar));
        tarjetas.add(tarjeta("Logros", "Tu progreso y victorias", "03", false, 4, seleccionar));
        tarjetas.add(tarjeta("Escenarios", "Explora los tres mundos", "04", false, 3, seleccionar));
        opciones.add(tarjetas, BorderLayout.CENTER);
        JPanel secundarios = transparente(new GridLayout(1, 2, 13, 0));
        JButton ajustes = new JButton("Configuración");
        ajustes.setName("menu-configuracion");
        TemaJuego.estilizarBoton(ajustes, false);
        ajustes.addActionListener(event -> seleccionar.accept(2));
        JButton salir = new JButton("Salir del juego");
        salir.setName("menu-salir");
        TemaJuego.estilizarBoton(salir, false);
        salir.addActionListener(event -> seleccionar.accept(5));
        secundarios.add(ajustes);
        secundarios.add(salir);
        opciones.add(secundarios, BorderLayout.SOUTH);
        centro.add(opciones);
        add(centro, BorderLayout.CENTER);

        JPanel pie = transparente(new BorderLayout());
        pie.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(1, 0, 0, 0,
                new Color(104, 126, 153, 95)), BorderFactory.createEmptyBorder(15, 0, 0, 0)));
        pie.add(etiqueta("3 PERSONAJES  ·  3 ESCENARIOS  ·  4 ACCIONES", 10, Font.BOLD, TemaJuego.SECUNDARIO), BorderLayout.WEST);
        JLabel progreso = etiqueta("Tu progreso se guarda al terminar cada batalla", 10, Font.PLAIN, TemaJuego.SECUNDARIO);
        progreso.setHorizontalAlignment(SwingConstants.RIGHT);
        pie.add(progreso, BorderLayout.EAST);
        add(pie, BorderLayout.SOUTH);
    }

    private static JPanel transparente(java.awt.LayoutManager layout) {
        JPanel panel = new JPanel(layout);
        panel.setOpaque(false);
        return panel;
    }

    private static JLabel etiqueta(String texto, int tamano, int estilo, Color color) {
        JLabel etiqueta = new JLabel(texto);
        etiqueta.setFont(TemaJuego.fuente(estilo, tamano));
        etiqueta.setForeground(color);
        etiqueta.setAlignmentX(0f);
        return etiqueta;
    }

    private static JButton tarjeta(String titulo, String descripcion, String indice,
            boolean principal, int opcion, IntConsumer seleccionar) {
        JButton boton = new JButton(titulo) {
            @Override protected void paintComponent(Graphics graphics) {
                Graphics2D g = (Graphics2D) graphics.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                boolean sobre = getModel().isRollover() || hasFocus();
                Color arriba = principal ? new Color(82, 31, 52, 235) : new Color(24, 34, 49, 238);
                Color abajo = principal ? new Color(40, 21, 36, 245) : new Color(12, 20, 31, 246);
                if (getModel().isPressed()) arriba = abajo;
                g.setPaint(new GradientPaint(0, 0, arriba, getWidth(), getHeight(), abajo));
                g.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 18, 18);
                g.setColor(sobre ? TemaJuego.CIAN : principal ? TemaJuego.ACENTO : TemaJuego.BORDE);
                g.setStroke(new BasicStroke(sobre ? 2f : 1f));
                g.drawRoundRect(1, 1, getWidth() - 3, getHeight() - 3, 18, 18);
                g.setColor(principal ? TemaJuego.ACENTO : TemaJuego.CIAN);
                g.setFont(TemaJuego.fuente(Font.BOLD, 12));
                g.drawString(indice, 18, 29);
                int cx = getWidth() - 28, cy = 25;
                g.drawLine(cx - 5, cy, cx + 5, cy);
                g.drawLine(cx + 1, cy - 4, cx + 5, cy);
                g.drawLine(cx + 1, cy + 4, cx + 5, cy);
                int tituloY = Math.max(64, getHeight() - 49);
                g.setFont(TemaJuego.fuente(Font.BOLD, getWidth() < 180 ? 15 : 18));
                g.setColor(TemaJuego.TEXTO);
                g.drawString(titulo, 17, tituloY);
                g.setFont(TemaJuego.fuente(Font.PLAIN, getWidth() < 180 ? 10 : 11));
                g.setColor(TemaJuego.SECUNDARIO);
                g.drawString(descripcion, 17, tituloY + 23);
                g.dispose();
            }
        };
        boton.setName(switch (opcion) { case 0 -> "menu-historia"; case 1 -> "menu-batalla";
            case 3 -> "menu-escenarios"; default -> "menu-logros"; });
        boton.setOpaque(false);
        boton.setContentAreaFilled(false);
        boton.setBorderPainted(false);
        boton.setFocusPainted(false);
        boton.setRolloverEnabled(true);
        boton.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
        boton.setToolTipText(titulo + ": " + descripcion);
        boton.getAccessibleContext().setAccessibleDescription(descripcion);
        boton.addActionListener(event -> seleccionar.accept(opcion));
        return boton;
    }

    @Override protected void paintComponent(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.setColor(TemaJuego.FONDO);
        g.fillRect(0, 0, getWidth(), getHeight());
        if (fondo != null) {
            double escala = Math.max((double) getWidth() / fondo.getWidth(), (double) getHeight() / fondo.getHeight());
            int ancho = (int) Math.ceil(fondo.getWidth() * escala), alto = (int) Math.ceil(fondo.getHeight() * escala);
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g.drawImage(fondo, (getWidth() - ancho) / 2, (getHeight() - alto) / 2, ancho, alto, this);
        }
        g.setPaint(new GradientPaint(0, 0, new Color(5, 9, 17, 235), getWidth(), getHeight(), new Color(6, 10, 20, 168)));
        g.fillRect(0, 0, getWidth(), getHeight());
        g.setColor(TemaJuego.ACENTO);
        g.fillRect(0, 0, getWidth() / 3, 3);
        g.setColor(TemaJuego.CIAN);
        g.fillRect(getWidth() / 3, 0, 70, 3);
        g.dispose();
    }
}
