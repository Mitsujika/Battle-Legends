package battlelegends;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class ModoHistoria {

    private int escenarioActual;
    private String finalSeleccionado;
    private boolean completada;
    private final List<Escenario> escenarios;
    private final SistemaGuardado sistemaGuardado;

    public ModoHistoria() {
        this(new Escenario[0]);
    }

    public ModoHistoria(Escenario... escenarios) {
        this.escenarios = new ArrayList<>(Arrays.asList(escenarios));
        escenarioActual = 0;
        finalSeleccionado = "";
        completada = false;
        sistemaGuardado = new SistemaGuardado();
    }

    public void iniciarHistoria() {
        ejecutarDesde(0);
    }

    public boolean iniciarHistoriaDesde(int indice) {
        if (indice < 0 || indice >= escenarios.size()) return false;
        ejecutarDesde(indice);
        return true;
    }

    private void ejecutarDesde(int indiceInicial) {
        if (escenarios.isEmpty()) return;
        completada = false;
        boolean omitida = false;
        try {
            for (escenarioActual = indiceInicial;
                    escenarioActual < escenarios.size(); escenarioActual++) {
                sistemaGuardado.guardarPartida(new Partida(escenarioActual, finalSeleccionado));
                Escenario escenario = escenarios.get(escenarioActual);
                escenario.mostrarEscenario();
                if (escenario.fueOmitido()) {
                    omitida = true;
                    break;
                }
                escenario.completarEscenario();
            }
            if (!omitida) {
                determinarFinal();
                completada = true;
                SistemaLogros.getInstancia().desbloquear(SistemaLogros.HISTORIA);
            }
        } finally {
            SistemaSonido.tocarMusica("ambiente");
        }
    }

    public void avanzarEscenario() {
        if (escenarioActual + 1 < escenarios.size()) {
            escenarios.get(escenarioActual).completarEscenario();
            escenarioActual++;
            sistemaGuardado.guardarPartida(new Partida(escenarioActual, finalSeleccionado));
            escenarios.get(escenarioActual).mostrarEscenario();
        }
    }

    public void tomarDecision() {
        // Las decisiones se toman dentro de VisorHistoria.
    }

    public void determinarFinal() {
        int total = 0;
        int compasivas = 0;
        for (Escenario e : escenarios) {
            for (Decision d : e.getDecisiones()) {
                if (d.getSeleccion() >= 0) {
                    total++;
                    if (d.getSeleccion() == 0) compasivas++;
                }
            }
        }
        boolean fusion = compasivas * 2 >= total;
        finalSeleccionado = fusion ? "Fusión" : "Libertad";
        GuionHistoria.epilogo(fusion).mostrarEscenario();
    }

    public String getFinalSeleccionado() { return finalSeleccionado; }
    public boolean isCompletada() { return completada; }
}
