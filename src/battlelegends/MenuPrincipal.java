package battlelegends;

import javax.swing.JOptionPane;

public class MenuPrincipal {

    private int opcion;
    private Configuracion configuracion;

    public MenuPrincipal() {
        configuracion = new Configuracion();
    }

    public void mostrarMenu() {
        String[] opciones = {
            "Modo Historia",
            "Modo Batalla",
            "Configuración"
        };

        opcion = JOptionPane.showOptionDialog(
            null,
            "Bienvenido a BATTLE LEGENDS",
            "Menú Principal",
            JOptionPane.DEFAULT_OPTION,
            JOptionPane.PLAIN_MESSAGE,
            null,
            opciones,
            opciones[0]
        );

        seleccionarModo();
    }

    public void seleccionarModo() {
        switch (opcion) {
            case 0:
                ModoHistoria historia = new ModoHistoria(
                new Escenario("EL DESPERTAR DE KARMA","En las profundidades del Muro Negro, " + "una poderosa inteligencia artificial ha sido extraída. " + "Durante el proceso, KarMa termina fragmentada " + "entre tres protagonistas. " + "Sus destinos están a punto de cambiar para siempre."));
                historia.iniciarHistoria();
                break;

            case 1:
                // Aquí se iniciará el Modo Batalla.
                break;

            case 2:
                abrirConfiguracion();
                break;
        }
    }

    public void abrirConfiguracion() {
        configuracion.mostrarConfiguracion();
    }

    public void continuarPartida() {
        // Aquí se implementará la continuación de una partida guardada.
    }
}


