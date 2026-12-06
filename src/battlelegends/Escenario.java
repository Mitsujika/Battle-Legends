package battlelegends;

import java.util.ArrayList;
import java.util.List;
import javax.swing.JOptionPane;

public class Escenario {

    private String nombre;
    private String descripcion;
    private final List<Dialogo> dialogos;
    private final List<Decision> decisiones;
    private final List<Cinematica> cinematicas;

    public Escenario(String nombre, String descripcion) {
        this.nombre = nombre;
        this.descripcion = descripcion;

        dialogos = new ArrayList<>();
        decisiones = new ArrayList<>();
        cinematicas = new ArrayList<>();
    }

    public void mostrarEscenario() {
        JOptionPane.showMessageDialog(
            null,
            "<html><div style='width:400px;'>"
            + "<h2>" + nombre + "</h2>"
            + "<p>" + descripcion + "</p>"
            + "</div></html>",
            "BATTLE LEGENDS",
            JOptionPane.PLAIN_MESSAGE
        );
    }

    public void completarEscenario() {
        // Gestionará la finalización del escenario.
    }

    void agregarDialogo(Dialogo dialogo) {
        dialogos.add(dialogo);
    }

    void agregarDecision(Decision decision) {
        decisiones.add(decision);
    }

    void agregarCinematica(Cinematica cinematica) {
        cinematicas.add(cinematica);
    }
}


