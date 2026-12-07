package battlelegends;

import javax.swing.JOptionPane;

public class Configuracion {

    private int volumen;
    private String dificultad;
    private boolean gore;
    private OpcionGore opcionGore;
    private SistemaSonido sistemaSonido;

    public Configuracion() {
        volumen = 70;
        dificultad = "Normal";
        gore = false;

        opcionGore = new OpcionGore();
        sistemaSonido = new SistemaSonido();
    }

    public void mostrarConfiguracion() {
        String[] opciones = {
            "Volumen",
            "Dificultad",
            "Gore",
            "Aplicar cambios",
            "Volver"
        };

        int seleccion;

        do {
            seleccion = JOptionPane.showOptionDialog(
                null,
                "CONFIGURACIÓN\n\n"
                + "Volumen: " + volumen + "%\n"
                + "Dificultad: " + dificultad + "\n"
                + "Gore: " + (gore ? "Activado" : "Desactivado"),
                "BATTLE LEGENDS - Configuración",
                JOptionPane.DEFAULT_OPTION,
                JOptionPane.PLAIN_MESSAGE,
                null,
                opciones,
                opciones[0]
            );

            switch (seleccion) {
                case 0:
                    String nuevoVolumen = JOptionPane.showInputDialog(
                        null,
                        "Introduce el volumen (0 - 100):",
                        volumen
                    );

                    if (nuevoVolumen != null) {
                        try {
                            cambiarVolumen(Integer.parseInt(nuevoVolumen));
                        } catch (NumberFormatException e) {
                            JOptionPane.showMessageDialog(
                                null, "Introduce un número válido."
                            );
                        }
                    }
                    break;

                case 1:
                    String[] dificultades = {
                        "Fácil", "Normal", "Difícil"
                    };

                    String nuevaDificultad = (String)
                        JOptionPane.showInputDialog(
                            null,
                            "Selecciona la dificultad:",
                            "Dificultad",
                            JOptionPane.PLAIN_MESSAGE,
                            null,
                            dificultades,
                            dificultad
                        );

                    if (nuevaDificultad != null) {
                        cambiarDificultad(nuevaDificultad);
                    }
                    break;

                case 2:
                    int respuesta = JOptionPane.showConfirmDialog(
                        null,
                        "¿Deseas activar el Gore?",
                        "Configuración Gore",
                        JOptionPane.YES_NO_OPTION
                    );

                    if (respuesta == JOptionPane.YES_OPTION) {
                        activarGore();
                    } else if (respuesta == JOptionPane.NO_OPTION) {
                        desactivarGore();
                    }
                    break;

                case 3:
                    aplicarCambios();
                    break;
            }

        } while (seleccion != 4 && seleccion != -1);
    }

    public String getDificultad() {
        return dificultad;
    }

    public int getVolumen() {
        return volumen;
    }

    public boolean isGore() {
        return gore;
    }

    public void cambiarVolumen(int nuevoVolumen) {
        if (nuevoVolumen >= 0 && nuevoVolumen <= 100) {
            volumen = nuevoVolumen;
            sistemaSonido.ajustarVolumen(volumen);
        } else {
            JOptionPane.showMessageDialog(
                null,
                "El volumen debe estar entre 0 y 100."
            );
        }
    }

    public void cambiarDificultad(String nuevaDificultad) {
        dificultad = nuevaDificultad;
    }

    public void activarGore() {
        opcionGore.habilitarGore();
        gore = true;
    }

    public void desactivarGore() {
        opcionGore.deshabilitarGore();
        gore = false;
    }

    public void aplicarCambios() {
        JOptionPane.showMessageDialog(
            null,
            "¡Configuración aplicada correctamente!"
        );
    }
}
