package battlelegends;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class ModoHistoria {

    private int escenarioActual;
    private String finalSeleccionado;
    private final List<Escenario> escenarios;

    public ModoHistoria() {
        this(new Escenario[0]);
    }

    public ModoHistoria(Escenario... escenarios) {
        this.escenarios = new ArrayList<>(Arrays.asList(escenarios));

        escenarioActual = 0;
        finalSeleccionado = "";
    }

    public void iniciarHistoria() {

        if (escenarios.isEmpty()) {
            return;
        }

        escenarioActual = 0;
        escenarios.get(escenarioActual).mostrarEscenario();

        avanzarEscenario();
    }
    public boolean iniciarHistoriaDesde(int indice){
        if (indice<0|| indice >= escenarios.size()){
            return false;
        }
        escenarioActual = indice;
        escenarios.get(escenarioActual).mostrarEscenario();
        avanzarEscenario();
        return true;
    }

    public void avanzarEscenario() {

        if (escenarioActual + 1 < escenarios.size()) {

            escenarios.get(escenarioActual).completarEscenario();

            escenarioActual++;

            escenarios.get(escenarioActual).mostrarEscenario();
        }
    }

    public void tomarDecision() {
        // Se conectará con Decision.
    }

    public void determinarFinal() {
        // Se implementará según las consecuencias de la historia.
    }
}
