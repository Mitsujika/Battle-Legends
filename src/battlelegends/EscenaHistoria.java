package battlelegends;

import java.util.Objects;

/** Una escena de la historia: una viñeta o una pantalla negra, con su narración. */
public record EscenaHistoria(Escenario ilustracion, String rutaAudio, boolean fondoNegro) {
    public EscenaHistoria {
        Objects.requireNonNull(ilustracion, "La escena es obligatoria.");
        if (rutaAudio != null && rutaAudio.isBlank()) {
            throw new IllegalArgumentException("La ruta del audio no puede estar vacía.");
        }
    }
}
