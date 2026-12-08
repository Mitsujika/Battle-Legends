package battlelegends.reglas;

import battlelegends.logros.ResultadoBatalla;
import java.util.Set;

/** Separa las reglas de desbloqueo de Swing y de la base de datos. */
public interface MotorLogros {
    Set<String> evaluar(ResultadoBatalla resultado, int victoriasPrevias);
    default String descripcion() { return getClass().getName(); }
}
