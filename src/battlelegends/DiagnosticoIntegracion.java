package battlelegends;

import battlelegends.logros.ProgresoJuego;
import battlelegends.logros.ResultadoBatalla;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.UUID;

/** Comprobación reproducible de dependencias y guardado; nunca utiliza los datos del jugador. */
public final class DiagnosticoIntegracion {
    private DiagnosticoIntegracion() { }

    public static void comprobar() throws Exception {
        Path temporal = Files.createTempDirectory("battle-legends-integracion-");
        try {
            String id = UUID.randomUUID().toString();
            ResultadoBatalla resultado = new ResultadoBatalla(id, "Merc", "Armero", "Difícil",
                    "Ruinas Industriales", true, 4, 90, 120, 1, 1, 1, 1, System.currentTimeMillis());
            Path respaldo = temporal.resolve("prueba.blsave");
            try (ProgresoJuego progreso = new ProgresoJuego(temporal.resolve("origen"))) {
                if (progreso.registrarBatalla(resultado).isEmpty()) {
                    throw new IllegalStateException("El motor Scala no produjo los logros esperados.");
                }
                progreso.registrarBatalla(resultado);
                if (progreso.historial().size() != 1) throw new IllegalStateException("Resultado duplicado.");
                progreso.exportar(respaldo);
                System.out.println(progreso.diagnostico());
            }
            try (ProgresoJuego reabierto = new ProgresoJuego(temporal.resolve("origen"))) {
                if (reabierto.historial().size() != 1) throw new IllegalStateException("El guardado no persiste.");
            }
            try (ProgresoJuego destino = new ProgresoJuego(temporal.resolve("destino"))) {
                destino.importar(respaldo);
                if (destino.historial().size() != 1) throw new IllegalStateException("La importación no recupera el progreso.");
            }
            System.out.println("OK: Java/Scala, Reflection, JDBC, persistencia y serialización verificados.");
        } finally {
            try (var rutas = Files.walk(temporal)) {
                for (Path ruta : rutas.sorted(Comparator.reverseOrder()).toList()) Files.deleteIfExists(ruta);
            }
        }
    }
}
