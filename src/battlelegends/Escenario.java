package battlelegends;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.awt.Image;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.ImageIcon;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import javax.swing.SwingConstants;

public class Escenario {

    private final String nombre;
    private final String descripcion;
    private final String rutaImagen;
    private final List<Dialogo> dialogos;
    private final List<Decision> decisiones;
    private final List<Cinematica> cinematicas;

    public Escenario(String nombre, String descripcion) {
        this(nombre, descripcion, null);
    }

    public Escenario(String nombre, String descripcion, String rutaImagen) {
        this.nombre = nombre;
        this.descripcion = descripcion;
        this.rutaImagen = rutaImagen;

        dialogos = new ArrayList<>();
        decisiones = new ArrayList<>();
        cinematicas = new ArrayList<>();
    }

    public void mostrarEscenario() {
        JOptionPane.showMessageDialog(
            null,
            crearPanel(),
            "BATTLE LEGENDS - " + nombre,
            JOptionPane.PLAIN_MESSAGE
        );
    }

    public boolean mostrarEscenario(String accionContinuar) {
        String[] opciones = {accionContinuar, "Volver al menú"};
        int respuesta = JOptionPane.showOptionDialog(
            null,
            crearPanel(),
            "BATTLE LEGENDS - " + nombre,
            JOptionPane.DEFAULT_OPTION,
            JOptionPane.PLAIN_MESSAGE,
            null,
            opciones,
            opciones[0]
        );
        return respuesta == 0;
    }

    JPanel crearPanel() {
        return crearPanel(960, 540);
    }

    JPanel crearPanel(int anchoMaximo, int altoMaximo) {
        Dimension pantalla = GraphicsEnvironment.isHeadless()
            ? new Dimension(1280, 800)
            : GraphicsEnvironment.getLocalGraphicsEnvironment()
                .getMaximumWindowBounds().getSize();
        int ancho = Math.min(rutaImagen == null ? Math.min(500, anchoMaximo) : anchoMaximo,
                Math.max(240, pantalla.width - 160));
        int altoImagen = Math.min(altoMaximo, Math.max(120, pantalla.height - 340));

        JPanel panel = new JPanel(new BorderLayout(0, 14));
        panel.setBackground(new Color(18, 20, 29));
        panel.setBorder(BorderFactory.createEmptyBorder(18, 20, 18, 20));

        JLabel titulo = new JLabel(nombre);
        titulo.setForeground(new Color(255, 100, 116));
        titulo.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 22));
        panel.add(titulo, BorderLayout.NORTH);

        if (rutaImagen != null) {
            panel.add(crearImagen(ancho, altoImagen), BorderLayout.CENTER);
        }

        JTextArea texto = new JTextArea(descripcion);
        texto.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 16));
        texto.setForeground(Color.WHITE);
        texto.setOpaque(false);
        texto.setEditable(false);
        texto.setLineWrap(true);
        texto.setWrapStyleWord(true);
        texto.setSize(ancho, Short.MAX_VALUE);
        texto.setPreferredSize(new Dimension(ancho, texto.getPreferredSize().height));
        panel.add(texto, BorderLayout.SOUTH);

        return panel;
    }

    private JLabel crearImagen(int anchoMaximo, int altoMaximo) {
        JLabel etiqueta = new JLabel("", SwingConstants.CENTER);
        etiqueta.setOpaque(true);
        etiqueta.setBackground(Color.BLACK);

        BufferedImage imagen = cargarImagen();
        if (imagen != null) {
            double escala = Math.min((double) anchoMaximo / imagen.getWidth(),
                    (double) altoMaximo / imagen.getHeight());
            int ancho = Math.max(1, (int) Math.round(imagen.getWidth() * escala));
            int alto = Math.max(1, (int) Math.round(imagen.getHeight() * escala));
            etiqueta.setIcon(new ImageIcon(imagen.getScaledInstance(
                    ancho, alto, Image.SCALE_SMOOTH)));
            return etiqueta;
        }

        etiqueta.setText("Imagen del escenario no disponible.");
        etiqueta.setForeground(Color.WHITE);
        etiqueta.setPreferredSize(new Dimension(anchoMaximo, 120));
        return etiqueta;
    }

    BufferedImage cargarImagen() {
        return RecursosJuego.cargarImagen(rutaImagen);
    }

    public String getNombre() {
        return nombre;
    }

    @Override
    public String toString() {
        return nombre;
    }

    public void completarEscenario() {
        // Gestionará la finalización del escenario.
    }

    void agregarDialogo(Dialogo dialogo) {
        dialogos.add(dialogo);
    }

    void agregarDecision(Decision decision) {
        decisiones.add(decision);
    }

    void agregarCinematica(Cinematica cinematica) {
        cinematicas.add(cinematica);
    }
}


