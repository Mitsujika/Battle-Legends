package battlelegends;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.image.BufferedImage;
import java.util.Objects;
import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.SwingConstants;

/** Lector de viñetas completas, con la navegación fuera de la ilustración. */
public final class PanelHistoria extends JPanel {

    private final Escenario[] escenarios;
    private final BufferedImage[] imagenes;
    private final Runnable alFinalizar;
    private final Runnable alVolverAlMenu;
    private final LienzoVineta lienzo = new LienzoVineta();
    private final JLabel posicion = new JLabel();
    private final JButton anterior = new JButton("Anterior");
    private final JButton siguiente = new JButton("Siguiente");
    private final JButton volver = new JButton("Volver al menú");
    private int indiceActual;
    private boolean cerrada;
    private boolean finalizada;

    public PanelHistoria(Escenario[] escenarios, Runnable alFinalizar, Runnable alVolverAlMenu) {
        super(new BorderLayout());
        Objects.requireNonNull(escenarios, "Las viñetas no pueden ser nulas.");
        if (escenarios.length == 0) {
            throw new IllegalArgumentException("La historia necesita al menos una viñeta.");
        }
        this.escenarios = escenarios.clone();
        this.alFinalizar = Objects.requireNonNull(alFinalizar);
        this.alVolverAlMenu = Objects.requireNonNull(alVolverAlMenu);
        imagenes = new BufferedImage[escenarios.length];
        for (int i = 0; i < escenarios.length; i++) {
            imagenes[i] = Objects.requireNonNull(this.escenarios[i]).cargarImagen();
        }

        Color fondo = TemaJuego.FONDO;
        setBackground(fondo);
        setPreferredSize(new Dimension(1200, 775));

        JPanel cabecera = new JPanel(new BorderLayout());
        cabecera.setBackground(fondo);
        cabecera.setBorder(BorderFactory.createEmptyBorder(10, 16, 10, 16));
        JLabel titulo = new JLabel("Modo historia");
        titulo.setFont(TemaJuego.fuente(Font.BOLD, 18));
        titulo.setForeground(TemaJuego.TEXTO);
        posicion.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 15));
        posicion.setForeground(new Color(214, 216, 226));
        cabecera.add(titulo, BorderLayout.WEST);
        cabecera.add(posicion, BorderLayout.EAST);
        add(cabecera, BorderLayout.NORTH);

        lienzo.setName("vinetaHistoria");
        add(lienzo, BorderLayout.CENTER);

        JPanel controles = new JPanel(new BorderLayout(12, 0));
        controles.setBackground(fondo);
        controles.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
        JPanel avance = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        avance.setOpaque(false);
        for (JButton boton : new JButton[] {volver, anterior, siguiente}) {
            TemaJuego.estilizarBoton(boton, boton == siguiente);
        }
        anterior.addActionListener(evento -> anterior());
        siguiente.addActionListener(evento -> siguiente());
        volver.addActionListener(evento -> volverAlMenu());
        avance.add(anterior);
        avance.add(siguiente);
        controles.add(volver, BorderLayout.WEST);
        controles.add(avance, BorderLayout.EAST);
        add(controles, BorderLayout.SOUTH);

        vincularTecla("LEFT", "anterior", this::anterior);
        vincularTecla("RIGHT", "siguiente", this::siguiente);
        vincularTecla("ESCAPE", "menu", this::volverAlMenu);
        actualizarVineta();
    }

    public void anterior() {
        if (!cerrada && indiceActual > 0) {
            indiceActual--;
            actualizarVineta();
        }
    }

    public void siguiente() {
        if (cerrada) {
            return;
        }
        escenarios[indiceActual].completarEscenario();
        if (indiceActual + 1 < escenarios.length) {
            indiceActual++;
            actualizarVineta();
        } else {
            cerrada = true;
            finalizada = true;
            desactivarControles();
            alFinalizar.run();
        }
    }

    public void volverAlMenu() {
        if (!cerrada) {
            cerrada = true;
            desactivarControles();
            alVolverAlMenu.run();
        }
    }

    public int getIndiceActual() {
        return indiceActual;
    }

    public boolean isFinalizada() {
        return finalizada;
    }

    JButton getBotonSiguiente() {
        return siguiente;
    }

    private void actualizarVineta() {
        posicion.setText((indiceActual + 1) + " / " + escenarios.length);
        anterior.setEnabled(indiceActual > 0);
        siguiente.setText(indiceActual + 1 == escenarios.length ? "Finalizar" : "Siguiente");
        lienzo.mostrar(imagenes[indiceActual], escenarios[indiceActual].getNombre());
    }

    private void desactivarControles() {
        anterior.setEnabled(false);
        siguiente.setEnabled(false);
        volver.setEnabled(false);
    }

    private void vincularTecla(String tecla, String nombre, Runnable accion) {
        getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(tecla), nombre);
        getActionMap().put(nombre, new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent evento) {
                accion.run();
            }
        });
    }

    private static final class LienzoVineta extends JPanel {

        private BufferedImage imagen;
        private final JLabel aviso = new JLabel("No se pudo cargar esta viñeta.", SwingConstants.CENTER);

        LienzoVineta() {
            super(new BorderLayout());
            setBackground(new Color(9, 10, 15));
            aviso.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 18));
            aviso.setForeground(Color.WHITE);
            add(aviso, BorderLayout.CENTER);
        }

        void mostrar(BufferedImage imagen, String descripcion) {
            this.imagen = imagen;
            aviso.setVisible(imagen == null);
            getAccessibleContext().setAccessibleName(descripcion);
            repaint();
        }

        @Override
        protected void paintComponent(Graphics graficos) {
            super.paintComponent(graficos);
            if (imagen == null || getWidth() <= 0 || getHeight() <= 0) {
                return;
            }
            // Ajustar por la menor escala conserva los cuatro bordes y el texto integrado.
            double escala = Math.min((double) getWidth() / imagen.getWidth(),
                    (double) getHeight() / imagen.getHeight());
            int ancho = Math.max(1, (int) Math.floor(imagen.getWidth() * escala));
            int alto = Math.max(1, (int) Math.floor(imagen.getHeight() * escala));
            Rectangle destino = new Rectangle((getWidth() - ancho) / 2,
                    (getHeight() - alto) / 2, ancho, alto);
            Graphics2D g = (Graphics2D) graficos.create();
            try {
                g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                        RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
                g.drawImage(imagen, destino.x, destino.y, destino.width, destino.height, this);
            } finally {
                g.dispose();
            }
        }
    }
}
