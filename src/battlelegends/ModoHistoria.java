package battlelegends;

import java.awt.Dimension;
import java.awt.Frame;
import java.awt.GraphicsEnvironment;
import java.awt.Rectangle;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.Objects;
import javax.swing.JDialog;

public class ModoHistoria {

    private final Escenario[] escenarios;
    private PanelHistoria panelActual;

    public ModoHistoria() {
        this(CatalogoEscenarios.crearHistoria());
    }

    public ModoHistoria(Escenario... escenarios) {
        this.escenarios = Objects.requireNonNull(escenarios).clone();
    }

    public void iniciarHistoria() {
        if (escenarios.length == 0) {
            return;
        }
        JDialog ventana = new JDialog((Frame) null, "Battle Legends - Modo historia", true);
        PanelHistoria panel = new PanelHistoria(escenarios, ventana::dispose, ventana::dispose);
        panelActual = panel;
        ventana.setContentPane(panel);
        ventana.setDefaultCloseOperation(JDialog.DO_NOTHING_ON_CLOSE);
        ventana.addWindowListener(new WindowAdapter() {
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
