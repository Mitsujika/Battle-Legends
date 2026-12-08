package battlelegends;

import java.util.Optional;

/**
 * IA determinista por reglas: conserva la respuesta clásica de la versión original.
 * No aprende ni modifica el balance; solo ataca si ambos participantes siguen vivos.
 */
public final class InteligenciaArtificial implements EstrategiaEnemiga {
    private final String nivelDificultad;

    public InteligenciaArtificial(String nivelDificultad) {
        this.nivelDificultad = "Fácil".equals(nivelDificultad) || "Difícil".equals(nivelDificultad)
                ? nivelDificultad : "Normal";
    }

    public record Situacion(boolean enemigoVivo, boolean objetivoVivo, int danioPrevisto) {
        public boolean permiteContraataque() {
            return enemigoVivo && objetivoVivo;
        }
    }

    public Situacion analizarSituacion(Personaje enemigo, Personaje objetivo) {
        boolean enemigoVivo = enemigo != null && enemigo.estaVivo();
        boolean objetivoVivo = objetivo != null && objetivo.estaVivo();
        int danio = enemigoVivo && objetivoVivo ? enemigo.calcularDanio(objetivo, false) : 0;
        return new Situacion(enemigoVivo, objetivoVivo, danio);
    }

    @Override
    public Optional<Combate.Accion> seleccionarAccion(Personaje enemigo, Personaje objetivo) {
        return analizarSituacion(enemigo, objetivo).permiteContraataque()
                ? Optional.of(Combate.Accion.ATACAR) : Optional.empty();
    }

    public String getNivelDificultad() {
        return nivelDificultad;
    }
}
