package battlelegends;

import java.util.Objects;
import java.util.Optional;

/** Personaje que delega la decisión de atacar en una estrategia intercambiable. */
public final class Enemigo extends Personaje {
    private final String dificultad;
    private final EstrategiaEnemiga ia;

    public Enemigo(String nombre, String rol, int vida, int ataque, int defensa, String dificultad) {
        this(nombre, rol, vida, ataque, defensa, dificultad, new InteligenciaArtificial(dificultad));
    }

    public Enemigo(String nombre, String rol, int vida, int ataque, int defensa,
            String dificultad, EstrategiaEnemiga ia) {
        super(nombre, rol, vida, ataque, defensa);
        this.dificultad = "Fácil".equals(dificultad) || "Difícil".equals(dificultad)
                ? dificultad : "Normal";
        this.ia = Objects.requireNonNull(ia, "La estrategia del enemigo es obligatoria");
    }

    public Optional<Combate.Accion> seleccionarAccion(Personaje objetivo) {
        return ia.seleccionarAccion(this, objetivo);
    }

    @Override
    public int ejecutarAtaque(Personaje objetivo, boolean objetivoDefendido) {
        if (seleccionarAccion(objetivo).orElse(null) != Combate.Accion.ATACAR) {
            return 0;
        }
        return super.ejecutarAtaque(objetivo, objetivoDefendido);
    }

    public String getDificultad() {
        return dificultad;
    }

    public EstrategiaEnemiga getInteligenciaArtificial() {
        return ia;
    }
}
