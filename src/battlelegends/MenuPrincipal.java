package battlelegends;

import javax.swing.JOptionPane;
import javax.swing.JDialog;
import javax.swing.SwingUtilities;
import java.awt.Dimension;
import java.awt.Frame;
import java.awt.GraphicsEnvironment;

public class MenuPrincipal {

    private int opcion;
    private Configuracion configuracion;

    public MenuPrincipal() {
        configuracion = new Configuracion();
    }

    public void mostrarMenu() {
        if (!SwingUtilities.isEventDispatchThread()) {
            SwingUtilities.invokeLater(this::mostrarMenu);
            return;
        }
        do {
            opcion = JOptionPane.CLOSED_OPTION;
            JDialog ventana = new JDialog((Frame) null, "BATTLE LEGENDS · " + BattleLegends.VERSION, true);
            ventana.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
            ventana.setContentPane(new PanelMenuPrincipal(elegida -> {
                opcion = elegida;
                ventana.dispose();
            }));
            ventana.pack();
            java.awt.Rectangle pantalla = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
            ventana.setSize(Math.min(ventana.getWidth(), pantalla.width - 40),
                    Math.min(ventana.getHeight(), pantalla.height - 40));
            ventana.setMinimumSize(new Dimension(Math.min(760, ventana.getWidth()), Math.min(540, ventana.getHeight())));
            ventana.setLocationRelativeTo(null);
            ventana.setVisible(true);
            seleccionarModo();
        } while (opcion != 5 && opcion != JOptionPane.CLOSED_OPTION);
    }

    public void seleccionarModo() {
        switch (opcion) {
            case 0:
                ModoHistoria historia = new ModoHistoria(configuracion);
                historia.iniciarHistoria();
                break;

            case 1:
                abrirModoBatalla();
                break;

            case 2:
                abrirConfiguracion();
                break;

            case 3:
                mostrarEscenarios();
                break;

            case 4:
                mostrarLogros();
                break;
        }
    }

    public void mostrarEscenarios() {
        Escenario[] escenarios = CatalogoEscenarios.crearEscenarios();
        Escenario seleccion = escenarios[0];

        while (true) {
            seleccion = (Escenario) JOptionPane.showInputDialog(
                null,
                "Selecciona el escenario que deseas explorar:",
                "BATTLE LEGENDS - Escenarios",
                JOptionPane.PLAIN_MESSAGE,
                null,
                escenarios,
                seleccion
            );

            if (seleccion == null) {
                return;
            }
            seleccion.mostrarEscenario();
        }
    }

    public void abrirConfiguracion() {
        configuracion.mostrarConfiguracion();
    }

    public void mostrarLogros() {
        PanelLogros.mostrar(null, configuracion::cargarPreferenciasGuardadas);
    }

    public void abrirModoBatalla() {
        ModoBatalla batalla = new ModoBatalla(configuracion);
        batalla.seleccionarDificultad(configuracion.getDificultad());
        batalla.mostrarSeleccion();
    }

    public void continuarPartida() {
        // Aquí se implementará la continuación de una partida guardada.
    }
}


