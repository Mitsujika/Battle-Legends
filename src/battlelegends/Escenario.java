package battlelegends;

import java.util.ArrayList;
import java.util.List;

public class Escenario {

    private String nombre;
    private String descripcion;
    private final List<Dialogo> dialogos;
    private final List<Decision> decisiones;
    private final List<Cinematica> cinematicas;
    // Dialogos, decisiones y cinemáticas en el orden en que se agregaron
    private final List<Object> pasos;
    private boolean omitido;
    private String musica; // nombre de la pista (ej. "acto_1"); null = no cambia

    public Escenario(String nombre, String descripcion) {
        this.nombre = nombre;
        this.descripcion = descripcion;

        dialogos = new ArrayList<>();
        decisiones = new ArrayList<>();
        cinematicas = new ArrayList<>();
        pasos = new ArrayList<>();
    }

    /** Muestra el escenario con imágenes, diálogos, decisiones y audio. */
    public void mostrarEscenario() {
        List<Object> secuencia = new ArrayList<>();
        secuencia.add(new Dialogo(descripcion, "NARRADOR"));
        secuencia.addAll(pasos);
        omitido = new VisorHistoria(nombre, secuencia, musica).mostrar();
    }

    public void completarEscenario() {
        // Aquí se podrían aplicar consecuencias al terminar el escenario.
    }

    public Escenario conMusica(String musica) {
        this.musica = musica;
        return this;
    }

    public boolean fueOmitido() {
        return omitido;
    }

    public String getNombre() {
        return nombre;
    }

    List<Decision> getDecisiones() {
        return decisiones;
    }

    void agregarDialogo(Dialogo dialogo) {
        dialogos.add(dialogo);
        pasos.add(dialogo);
    }

    void agregarDecision(Decision decision) {
        decisiones.add(decision);
        pasos.add(decision);
    }

    void agregarCinematica(Cinematica cinematica) {
        cinematicas.add(cinematica);
        pasos.add(cinematica);
    }
}
