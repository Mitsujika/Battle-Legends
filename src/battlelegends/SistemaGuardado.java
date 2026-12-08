/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package battlelegends;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.file.Files;
import org.json.JSONObject;

public class SistemaGuardado {

    private static final String ARCHIVO = "partida.json";

    public void guardarPartida(Partida partida) {
        JSONObject datos = new JSONObject();

        datos.put("escenarioActual", partida.getEscenarioActual());
        datos.put("finalSeleccionado", partida.getFinalSeleccionado());

        try (FileWriter escritor = new FileWriter(ARCHIVO)) {
            escritor.write(datos.toString(4));

            System.out.println("Partida guardada correctamente.");

        } catch (IOException e) {
            System.out.println("Error al guardar: " + e.getMessage());
        }
    }

    public Partida cargarPartida() {
        File archivo = new File(ARCHIVO);

        if (!archivo.exists()) {
            System.out.println("No existe una partida guardada.");
            return null;
        }

        try {
            String contenido = Files.readString(archivo.toPath());
            JSONObject datos = new JSONObject(contenido);

            int escenario = datos.getInt("escenarioActual");
            String finalSeleccionado =
                    datos.getString("finalSeleccionado");

            return new Partida(escenario, finalSeleccionado);

        } catch (IOException | org.json.JSONException e) {
            System.out.println("Error al cargar: " + e.getMessage());
            return null;
        }
    }
}
