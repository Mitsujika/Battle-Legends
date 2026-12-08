package battlelegends;

import java.util.Optional;

/** Contrato que separa la decisión del rival de las reglas que aplican el daño. */
@FunctionalInterface
public interface EstrategiaEnemiga {
    Optional<Combate.Accion> seleccionarAccion(Personaje enemigo, Personaje objetivo);
}
