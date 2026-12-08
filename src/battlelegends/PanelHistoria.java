package battlelegends;

import battlelegends.audio.ReproductorAudio;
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
import java.util.function.IntSupplier;
import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;

/** Lector de viñetas completas, con la navegación fuera de la ilustración. */
public final class PanelHistoria extends JPanel {

    private final EscenaHistoria[] escenas;
    private final BufferedImage[] imagenes;
    private final ReproductorAudio narrador;
    private final IntSupplier volumen;
    private final Runnable alFinalizar;
    private final Runnable alVolverAlMenu;
    private final LienzoVineta lienzo = new LienzoVineta();
    private final JLabel posicion = new JLabel();
    private final JButton anterior = new JButton("Anterior");
    private final JButton siguiente = new JButton("Siguiente");
    private final JButton volver = new JButton("Volver al menú");
    private final JButton repetir = new JButton("Repetir audio");
    private final JLabel estadoAudio = new JLabel(" ");
    private final JPanel cabecera = new JPanel(new BorderLayout(10, 5));
    private final JPanel controles = new JPanel(new BorderLayout(12, 0));
    private int indiceActual;
    private long generacionAudio;
    private boolean narracionIniciada;
    private boolean audioConsumido;
    private boolean audioLiberado;
    private boolean cerrada;
    private boolean finalizada;

    public PanelHistoria(Escenario[] escenarios, Runnable alFinalizar, Runnable alVolverAlMenu) {
        this(sinNarracion(escenarios), null, () -> 70, alFinalizar, alVolverAlMenu);
    }

    public PanelHistoria(EscenaHistoria[] escenas, ReproductorAudio narrador, IntSupplier volumen,
            Runnable alFinalizar, Runnable alVolverAlMenu) {
        super(new BorderLayout());
        Objects.requireNonNull(escenas, "Las escenas no pueden ser nulas.");
        if (escenas.length == 0) {
            throw new IllegalArgumentException("La historia necesita al menos una viñeta.");
        }
        this.escenas = escenas.clone();
        this.narrador = narrador;
        this.volumen = Objects.requireNonNull(volumen);
        this.alFinalizar = Objects.requireNonNull(alFinalizar);
        this.alVolverAlMenu = Objects.requireNonNull(alVolverAlMenu);
        imagenes = new BufferedImage[escenas.length];
        for (int i = 0; i < escenas.length; i++) {
            EscenaHistoria escena = Objects.requireNonNull(this.escenas[i]);
            imagenes[i] = escena.fondoNegro() ? null : escena.ilustracion().cargarImagen();
        }

        Color fondo = TemaJuego.FONDO;
        setBackground(fondo);
        setPreferredSize(new Dimension(1200, 775));

        cabecera.setBackground(fondo);
        cabecera.setBorder(BorderFactory.createEmptyBorder(10, 16, 10, 16));
        JLabel titulo = new JLabel("Modo historia");
        titulo.setFont(TemaJuego.fuente(Font.BOLD, 18));
        titulo.setForeground(TemaJuego.TEXTO);
        posicion.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 15));
        posicion.setForeground(new Color(214, 216, 226));
        cabecera.add(titulo, BorderLayout.WEST);
        JPanel audioYPosicion = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        audioYPosicion.setOpaque(false);
        repetir.setName("repetir-audio-historia");
        TemaJuego.estilizarBoton(repetir, false);
        repetir.setVisible(narrador != null);
        repetir.addActionListener(evento -> repetirNarracion());
        if (narrador != null) audioYPosicion.add(repetir);
        audioYPosicion.add(posicion);
        cabecera.add(audioYPosicion, BorderLayout.EAST);
        estadoAudio.setName("estado-audio-historia");
        estadoAudio.setFont(TemaJuego.fuente(Font.PLAIN, 12));
        estadoAudio.setForeground(TemaJuego.SECUNDARIO);
        estadoAudio.setVisible(narrador != null);
        cabecera.add(estadoAudio, BorderLayout.SOUTH);
        add(cabecera, BorderLayout.NORTH);

        lienzo.setName("vinetaHistoria");
        add(lienzo, BorderLayout.CENTER);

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

    private static EscenaHistoria[] sinNarracion(Escenario[] escenarios) {
        Objects.requireNonNull(escenarios, "Las viñetas no pueden ser nulas.");
        return java.util.Arrays.stream(escenarios)
                .map(escenario -> new EscenaHistoria(escenario, null, false))
                .toArray(EscenaHistoria[]::new);
    }

    /** Se invoca cuando la ventana ya es visible; los renderizados no disparan sonido. */
    public void iniciarNarracion() {
        if (cerrada || narracionIniciada || narrador == null || audioLiberado) return;
        narracionIniciada = true;
        reproducirEscena();
    }

    public void repetirNarracion() {
        if (!cerrada && narrador != null && !audioLiberado) {
            narracionIniciada = true;
            detenerNarracion();
            reproducirEscena();
        }
    }

    private void reproducirEscena() {
        if (cerrada || !narracionIniciada || narrador == null || audioLiberado) return;
        long turnoAudio = ++generacionAudio;
        int escenaAudio = indiceActual;
        audioConsumido = false;
        String ruta = escenas[indiceActual].rutaAudio();
        if (ruta == null) {
            estadoAudio.setText("Esta escena no tiene audio. Puedes continuar con Siguiente.");
            return;
        }
        estadoAudio.setText("Cargando audio " + (indiceActual + 1) + " de " + escenas.length + "…");
        estadoAudio.setToolTipText(null);
        narrador.reproducir(ruta, Math.max(0, Math.min(100, volumen.getAsInt())), false,
                () -> SwingUtilities.invokeLater(() -> {
                    if (audioVigente(turnoAudio, escenaAudio)) {
                        estadoAudio.setText("Reproduciendo audio " + (indiceActual + 1)
                                + " de " + escenas.length + " · Avance automático al terminar");
                    }
                }),
                () -> SwingUtilities.invokeLater(() -> {
                    if (audioVigente(turnoAudio, escenaAudio)) {
                        audioConsumido = true;
                        siguiente();
                    }
                }),
                mensaje -> SwingUtilities.invokeLater(() -> {
                    if (audioVigente(turnoAudio, escenaAudio)) {
                        audioConsumido = true;
                        estadoAudio.setText("No se pudo reproducir el audio. Puedes repetirlo o continuar.");
                        estadoAudio.setToolTipText(mensaje);
                        System.err.println("Historia: " + mensaje);
                    }
                }));
    }

    private boolean audioVigente(long turno, int escena) {
        return !cerrada && !audioLiberado && !audioConsumido
                && turno == generacionAudio && escena == indiceActual;
    }

    private void detenerNarracion() {
        generacionAudio++;
        audioConsumido = true;
        if (narrador != null && !audioLiberado) narrador.detener();
    }

    /** Libera también al cerrar la ventana mediante el sistema operativo. */
    public void liberarAudio() {
        detenerNarracion();
        if (!audioLiberado) {
            audioLiberado = true;
            if (narrador != null) narrador.close();
        }
    }

    public void anterior() {
        if (!cerrada && indiceActual > 0) {
            detenerNarracion();
            indiceActual--;
            actualizarVineta();
            reproducirEscena();
        }
    }

    public void siguiente() {
        if (cerrada) {
            return;
        }
        detenerNarracion();
        escenas[indiceActual].ilustracion().completarEscenario();
        if (indiceActual + 1 < escenas.length) {
            indiceActual++;
            actualizarVineta();
            reproducirEscena();
        } else {
            cerrada = true;
            finalizada = true;
            desactivarControles();
            liberarAudio();
            alFinalizar.run();
        }
    }

    public void volverAlMenu() {
        if (!cerrada) {
            cerrada = true;
            desactivarControles();
            liberarAudio();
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
        posicion.setText((indiceActual + 1) + " / " + escenas.length);
        anterior.setEnabled(indiceActual > 0);
        siguiente.setText(indiceActual + 1 == escenas.length ? "Finalizar" : "Siguiente");
        boolean negro = escenas[indiceActual].fondoNegro();
        cabecera.setVisible(!negro);
        controles.setVisible(!negro);
        setBackground(negro ? Color.BLACK : TemaJuego.FONDO);
        lienzo.mostrar(imagenes[indiceActual], escenas[indiceActual].ilustracion().getNombre(), negro);
        revalidate();
        repaint();
    }

    private void desactivarControles() {
        anterior.setEnabled(false);
        siguiente.setEnabled(false);
        volver.setEnabled(false);
        repetir.setEnabled(false);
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

        void mostrar(BufferedImage imagen, String descripcion, boolean fondoNegro) {
            this.imagen = imagen;
            setBackground(fondoNegro ? Color.BLACK : new Color(9, 10, 15));
            aviso.setVisible(imagen == null && !fondoNegro);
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
