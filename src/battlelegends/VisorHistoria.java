package battlelegends;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import javax.swing.KeyStroke;
import javax.swing.Timer;

/**
 * Ventana que cuenta un escenario de la historia: arriba la imagen (GIF
 * animado o el fondo cyberpunk), abajo el nombre de quien habla y el texto
 * escribiéndose letra a letra con sonido. Admite decisiones con botones.
 *
 * Enter o el botón "Siguiente" avanzan; si el texto aún se está escribiendo,
 * primero lo completan.
 */
class VisorHistoria {

    private static final Color CIAN = new Color(0, 240, 255);
    private static final Color FONDO = new Color(8, 6, 24);

    private final String titulo;
    private final List<Object> pasos;
    private final String musica;

    private final JDialog dialogo;
    private final CardLayout cartas = new CardLayout();
    private final JPanel zonaImagen = new JPanel(cartas);
    private final FondoPanel fondo;
    private final Cinematica.PanelImagen panelImagen = new Cinematica.PanelImagen(null);
    private final JLabel lblNombre = new JLabel(" ");
    private final JTextArea txt = new JTextArea();
    private final JPanel botones = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 4));
    private final JButton btnSiguiente = new JButton("Siguiente ▶");
    private final JButton btnSaltar = new JButton("Saltar escena");

    private final Timer maquina;
    private String textoActual = "";
    private int pos = 0;
    private int indice = 0;
    private String imagenActual = null;
    private boolean omitido = false;

    VisorHistoria(String titulo, List<Object> pasos, String musica) {
        this.titulo = titulo;
        this.pasos = pasos;
        this.musica = musica;

        dialogo = new JDialog((java.awt.Frame) null, "BATTLE LEGENDS", true);
        dialogo.setDefaultCloseOperation(JDialog.DO_NOTHING_ON_CLOSE);
        dialogo.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                omitido = true;
                cerrar();
            }
        });

        fondo = new FondoPanel(titulo, "");
        fondo.setPreferredSize(new Dimension(640, 356));
        zonaImagen.add(fondo, "fondo");
        zonaImagen.add(panelImagen, "imagen");

        JPanel texto = new JPanel(new BorderLayout(0, 6));
        texto.setBackground(FONDO);
        texto.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(2, 0, 0, 0, CIAN),
                BorderFactory.createEmptyBorder(10, 22, 8, 22)));
        texto.setPreferredSize(new Dimension(640, 170));

        lblNombre.setForeground(Color.YELLOW);
        lblNombre.setFont(new Font("Monospaced", Font.BOLD, 18));

        txt.setEditable(false);
        txt.setFocusable(false);
        txt.setLineWrap(true);
        txt.setWrapStyleWord(true);
        txt.setOpaque(false);
        txt.setForeground(Color.WHITE);
        txt.setFont(new Font("Monospaced", Font.PLAIN, 15));

        botones.setOpaque(false);
        estiloBoton(btnSiguiente);
        estiloBoton(btnSaltar);
        btnSaltar.setForeground(new Color(255, 120, 190));
        btnSiguiente.addActionListener(e -> siguiente());
        btnSaltar.addActionListener(e -> {
            omitido = true;
            cerrar();
        });

        texto.add(lblNombre, BorderLayout.NORTH);
        texto.add(txt, BorderLayout.CENTER);
        texto.add(botones, BorderLayout.SOUTH);

        dialogo.add(zonaImagen, BorderLayout.CENTER);
        dialogo.add(texto, BorderLayout.SOUTH);

        dialogo.getRootPane().registerKeyboardAction(e -> {
            if (btnSiguiente.isShowing()) {
                siguiente();
            }
        }, KeyStroke.getKeyStroke("ENTER"), JComponent.WHEN_IN_FOCUSED_WINDOW);
        dialogo.getRootPane().registerKeyboardAction(e -> {
            if (btnSiguiente.isShowing()) {
                siguiente();
            }
        }, KeyStroke.getKeyStroke("SPACE"), JComponent.WHEN_IN_FOCUSED_WINDOW);

        maquina = new Timer(28, e -> escribir());
    }

    private static void estiloBoton(JButton b) {
        b.setFocusable(false);
        b.setBackground(new Color(20, 14, 50));
        b.setForeground(CIAN);
        b.setFont(new Font("Monospaced", Font.BOLD, 13));
        b.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(CIAN, 1),
                BorderFactory.createEmptyBorder(5, 14, 5, 14)));
    }

    /** Muestra el escenario. Devuelve true si el jugador lo saltó o cerró la ventana. */
    boolean mostrar() {
        if (musica != null) {
            SistemaSonido.tocarMusica(musica);
        }
        mostrarPaso();
        dialogo.pack();
        dialogo.setResizable(false);
        dialogo.setLocationRelativeTo(null);
        dialogo.setVisible(true);
        return omitido;
    }

    private void cerrar() {
        maquina.stop();
        dialogo.dispose();
    }

    private void mostrarPaso() {
        if (indice >= pasos.size()) {
            cerrar();
            return;
        }
        Object paso = pasos.get(indice);

        if (paso instanceof Cinematica) {
            ponerImagen(((Cinematica) paso).getRecurso());
            SistemaSonido.efecto("glitch");
            indice++;
            mostrarPaso();
        } else if (paso instanceof Dialogo) {
            Dialogo d = (Dialogo) paso;
            if (d.getImagen() != null) {
                ponerImagen(d.getImagen());
            }
            if (d.getEfecto() != null) {
                SistemaSonido.efecto(d.getEfecto());
            }
            empezarTexto(d.getPersonajeEmisor(), d.getTexto());
            botonesSiguiente();
        } else if (paso instanceof Decision) {
            Decision dec = (Decision) paso;
            empezarTexto("DECISIÓN", dec.getDescripcion());
            botonesDecision(dec);
        }
    }

    private void ponerImagen(String recurso) {
        if (recurso == null || recurso.equals(imagenActual)) {
            return;
        }
        Cinematica c = new Cinematica("gif", recurso);
        if (c.getImagen() == null) {
            cartas.show(zonaImagen, "fondo");
            imagenActual = null;
            return;
        }
        panelImagen.setImagen(c.getImagen());
        cartas.show(zonaImagen, "imagen");
        imagenActual = recurso;
    }

    private void empezarTexto(String nombre, String texto) {
        lblNombre.setText(nombre == null || nombre.isEmpty() ? " " : nombre);
        textoActual = texto == null ? "" : texto;
        pos = 0;
        txt.setText("");
        maquina.restart();
    }

    private void escribir() {
        if (pos < textoActual.length()) {
            pos++;
            txt.setText(textoActual.substring(0, pos));
            char c = textoActual.charAt(pos - 1);
            if (pos % 3 == 0 && !Character.isWhitespace(c)) {
                SistemaSonido.efecto("blip");
            }
        } else {
            maquina.stop();
        }
    }

    private void siguiente() {
        if (maquina.isRunning()) { // completar el texto en curso
            pos = textoActual.length();
            txt.setText(textoActual);
            maquina.stop();
            return;
        }
        indice++;
        mostrarPaso();
    }

    private void botonesSiguiente() {
        botones.removeAll();
        botones.add(btnSiguiente);
        botones.add(btnSaltar);
        botones.revalidate();
        botones.repaint();
    }

    private void botonesDecision(Decision dec) {
        botones.removeAll();
        String[] ops = dec.getOpciones();
        for (int i = 0; i < ops.length; i++) {
            final int n = i;
            JButton b = new JButton(ops[i]);
            estiloBoton(b);
            b.setForeground(Color.YELLOW);
            b.addActionListener(e -> {
                dec.seleccionarOpcion(n);
                SistemaSonido.efecto("ataque");
                empezarTexto("NARRADOR", dec.getConsecuencia(n));
                // "Siguiente" avanzará (indice++) al paso que sigue a la decisión
                botonesSiguiente();
            });
            botones.add(b);
        }
        botones.revalidate();
        botones.repaint();
    }
}
