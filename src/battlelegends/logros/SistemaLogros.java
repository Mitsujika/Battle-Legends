package battlelegends.logros;

import battlelegends.reglas.MotorLogros;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Reglas y catálogo sin dependencia de JDBC ni de ventanas. */
public final class SistemaLogros {
    private final MotorLogros motor;

    public SistemaLogros(MotorLogros motor) {
        this.motor = Objects.requireNonNull(motor);
    }

    public static List<Logro> catalogo() {
        return List.of(
                nuevo("primera_batalla", "Primer combate", "Completa una batalla.", "Común"),
                nuevo("primera_victoria", "Primera victoria", "Gana una batalla.", "Común"),
                nuevo("tres_victorias", "Veterano", "Acumula tres victorias.", "Raro"),
                nuevo("victoria_dificil", "Contra todo pronóstico", "Gana una batalla en dificultad Difícil.", "Épico"),
                nuevo("defensor", "Guardia firme", "Completa una batalla en la que te hayas defendido.", "Común"),
                nuevo("habilidad_especial", "Poder desatado", "Completa una batalla usando tu habilidad especial.", "Raro"),
                nuevo("recuperacion", "Segunda oportunidad", "Completa una batalla en la que te hayas curado.", "Común"));
    }

    public List<Logro> verificarLogros(ResultadoBatalla resultado, int victoriasPrevias, List<Logro> actuales) {
        Map<String, Logro> porId = actuales.stream().collect(Collectors.toMap(Logro::id, Function.identity()));
        Set<String> cumplidos = motor.evaluar(resultado, victoriasPrevias);
        Set<String> conocidos = catalogo().stream().map(Logro::id).collect(Collectors.toSet());
        if (!conocidos.containsAll(cumplidos)) {
            throw new IllegalStateException("El motor configurado devolvió un logro que no pertenece al catálogo.");
        }
        return catalogo().stream()
                .map(logro -> porId.getOrDefault(logro.id(), logro))
                .filter(logro -> !logro.desbloqueado() && cumplidos.contains(logro.id()))
                .map(logro -> logro.desbloquear(resultado.fechaEpochMillis()))
                .toList();
    }

    public String descripcionMotor() { return motor.descripcion(); }

    private static Logro nuevo(String id, String nombre, String descripcion, String rareza) {
        return new Logro(id, nombre, descripcion, rareza, false, 0);
    }
}
