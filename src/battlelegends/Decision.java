package battlelegends;

import javax.swing.JOptionPane;

/**
 * Decisión de la historia. Cada opción tiene su propia consecuencia (texto del
 * narrador). La opción 0 es siempre la "compasiva" y la 1 la "dura"; el final
 * de la historia depende de cuáles se eligieron.
 */
public class Decision {

    private String descripcion;
    private final String[] opciones;
    private final String[] consecuencias;
    private int seleccion = -1;

    public Decision(String descripcion, String consecuencia) {
        this(descripcion, new String[]{"Continuar"}, new String[]{consecuencia});
    }

    public Decision(String descripcion, String[] opciones, String[] consecuencias) {
        this.descripcion = descripcion;
        this.opciones = opciones;
        this.consecuencias = consecuencias;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public String[] getOpciones() {
        return opciones;
    }

    public String getConsecuencia(int indice) {
        return consecuencias[indice];
    }

    public int getSeleccion() {
        return seleccion;
    }

    public void seleccionarOpcion(int indice) {
        if (indice >= 0 && indice < opciones.length) {
            seleccion = indice;
        }
    }

    /** Uso independiente (sin el visor): pregunta con un cuadro de diálogo. */
    public void mostrarOpciones() {
        int r = JOptionPane.showOptionDialog(null, descripcion, "BATTLE LEGENDS",
                JOptionPane.DEFAULT_OPTION, JOptionPane.PLAIN_MESSAGE, null, opciones, opciones[0]);
        seleccionarOpcion(r);
    }

    public void seleccionarOpcion() {
        if (seleccion < 0) {
            mostrarOpciones();
        }
    }
}
