/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package battlelegends;

public class PruebaGuardado {

    public static void main(String[] args) {

        SistemaGuardado sistema = new SistemaGuardado();

        // Crear una partida de prueba
        Partida partida = new Partida(2, "Final bueno");

        // Guardar partida
        sistema.guardarPartida(partida);

        // Recuperar partida
        Partida recuperada = sistema.cargarPartida();

        // Mostrar resultados
        if (recuperada != null) {
            System.out.println("Partida recuperada:");
            System.out.println("Escenario: "
                    + recuperada.getEscenarioActual());
            System.out.println("Final: "
                    + recuperada.getFinalSeleccionado());
        }
    }
}