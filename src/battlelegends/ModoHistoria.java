package battlelegends;

import battlelegends.audio.ReproductorJavaSound;
import java.awt.Dimension;
import java.awt.Frame;
import java.awt.GraphicsEnvironment;
import java.awt.Rectangle;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.Objects;
import java.util.function.IntSupplier;
import javax.swing.JDialog;
import javax.swing.SwingUtilities;

public class ModoHistoria {

    private final EscenaHistoria[] escenas;
    private final IntSupplier volumen;
    private PanelHistoria panelActual;

    public ModoHistoria() {
        this(new Configuracion());
    }

    public ModoHistoria(Configuracion configuracion) {
        this(CatalogoEscenarios.crearHistoriaNarrada(), Objects.requireNonNull(configuracion)::getVolumen);
    }

    public ModoHistoria(Escenario... escenarios) {
        this(java.util.Arrays.stream(Objects.requireNonNull(escenarios))
                .map(escenario -> new EscenaHistoria(escenario, null, false))
                .toArray(EscenaHistoria[]::new), () -> 70);
    }

    private ModoHistoria(EscenaHistoria[] escenas, IntSupplier volumen) {
        this.escenas = escenas.clone();
        this.volumen = volumen;
    }

    public void iniciarHistoria() {
        if (!SwingUtilities.isEventDispatchThread()) {
            SwingUtilities.invokeLater(this::iniciarHistoria);
            return;
        }
        if (escenas.length == 0) {
            return;
        }
        JDialog ventana = new JDialog((Frame) null, "Battle Legends - Modo historia", true);
        PanelHistoria panel = new PanelHistoria(escenas, new ReproductorJavaSound(), volumen,
                ventana::dispose, ventana::dispose);
        panelActual = panel;
        ventana.setContentPane(panel);
        ventana.setDefaultCloseOperation(JDialog.DO_NOTHING_ON_CLOSE);
        ventana.addWindowListener(new WindowAdapter() {
            @Override public void windowOpened(WindowEvent evento) {
                panel.iniciarNarracion();
            }

            @Override
            public void windowClosing(WindowEvent evento) {
                panel.volverAlMenu();
            }
        });
        ventana.getRootPane().setDefaultButton(panel.getBotonSiguiente());
        ventana.pack();

        // El marco, los controles y la viñeta caben en el área útil de la pantalla.
        Rectangle pantalla = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        int ancho = Math.min(ventana.getWidth(), Math.max(1, pantalla.width - 24));
        int alto = Math.min(ventana.getHeight(), Math.max(1, pantalla.height - 24));
        ventana.setSize(ancho, alto);
        ventana.setMinimumSize(new Dimension(Math.min(480, ancho), Math.min(320, alto)));
        ventana.setLocation(pantalla.x + (pantalla.width - ancho) / 2,
                pantalla.y + (pantalla.height - alto) / 2);
        try {
            ventana.setVisible(true);
        } finally {
            panel.liberarAudio();
            panelActual = null;
            ventana.dispose();
        }
    }

    public void avanzarEscenario() {
        if (panelActual != null) {
            panelActual.siguiente();
        }
    }

    public void tomarDecision() {
        // Se conectará con Decision.
    }

    public void determinarFinal() {
        // Se implementará según las consecuencias de la historia.
    }
}
