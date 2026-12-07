/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package battlelegends;
public class Partida {
    private int escenarioActual;
    private String finalSeleccionado;
    public Partida(int escenarioActual, String finalSeleccionado) {
        this.escenarioActual = escenarioActual;
        this.finalSeleccionado = finalSeleccionado;
    }

    public int getEscenarioActual() {
        return escenarioActual;
    }

    public void setEscenarioActual(int escenarioActual) {
        this.escenarioActual = escenarioActual;
    }

    public String getFinalSeleccionado() {
        return finalSeleccionado;
    }

    public void setFinalSeleccionado(String finalSeleccionado) {
        this.finalSeleccionado = finalSeleccionado;
    }
}
