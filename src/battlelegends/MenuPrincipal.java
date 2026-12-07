package battlelegends;

import javax.swing.JOptionPane;

public class MenuPrincipal {

    private int opcion;
    private Configuracion configuracion;
    private SistemaGuardado sistemaGuardado;
    
    public MenuPrincipal() {
        configuracion = new Configuracion();
        sistemaGuardado = new SistemaGuardado();
    }

    public void mostrarMenu() {
        String[] opciones = {
            "Modo Historia",
            "Continuar partida",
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
                iniciarNuevaHistoria();
                break;
            case 1:
                continuarPartida();
                break;
            case 2:
                // Aquí se iniciará el Modo Batalla.
                break;

            case 3:
                abrirConfiguracion();
                break;
        }
    }
    private ModoHistoria crearHistoria(){
        return new ModoHistoria(
            new Escenario(
                    "EL DESPERTAR DE KARMA",
                "En las profundidades del Muro Negro, "
                + "una poderosa inteligencia artificial ha sido extraída. "
                + "Durante el proceso, KarMa termina fragmentada "
                + "entre tres protagonistas. "
                + "Sus destinos están a punto de cambiar para siempre."
            )
        );
    }
    public void iniciarNuevaHistoria(){
        ModoHistoria historia = crearHistoria();
        historia.iniciarHistoria();
    }
    public void abrirConfiguracion() {
        configuracion.mostrarConfiguracion();
    }

    public void continuarPartida() {
        Partida partida = sistemaGuardado.cargarPartida();
        if (partida == null){
            JOptionPane.showMessageDialog(
            null,
            "No hay ninguna partida guardada.",
            "Continuar partida",
            JOptionPane.INFORMATION_MESSAGE
            );
            return;
        }
        ModoHistoria historia = crearHistoria();

        boolean cargada = historia.iniciarHistoriaDesde(
            partida.getEscenarioActual()
        );

        if (!cargada) {
            JOptionPane.showMessageDialog(
                null,
                "El escenario guardado no existe.",
                "Error al cargar",
                JOptionPane.WARNING_MESSAGE
            );
        }
    }
}
