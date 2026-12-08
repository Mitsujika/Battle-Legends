package battlelegends.logros;

import battlelegends.persistencia.EntidadPersistente;
import java.io.Serializable;
import java.util.UUID;

/** Instantánea inmutable del resultado; no serializa ventanas ni personajes activos. */
public record ResultadoBatalla(String id, String jugador, String rival,
        String dificultad, String escenario, boolean victoria, int turnos,
        int vidaRestante, int vidaMaxima, int ataques, int defensas,
        int habilidades, int curaciones, long fechaEpochMillis)
        implements EntidadPersistente, Serializable {
    private static final long serialVersionUID = 1L;

    public ResultadoBatalla {
        validarTexto(id, 80, "id");
        UUID.fromString(id);
        validarTexto(jugador, 80, "jugador");
        validarTexto(rival, 80, "rival");
        validarTexto(dificultad, 40, "dificultad");
        validarTexto(escenario, 160, "escenario");
        if (turnos < 1 || turnos > 1_000_000 || vidaMaxima < 1 || vidaMaxima > 1_000_000
                || vidaRestante < 0 || vidaRestante > vidaMaxima || fechaEpochMillis <= 0
                || !contadorValido(ataques) || !contadorValido(defensas)
                || !contadorValido(habilidades) || !contadorValido(curaciones)) {
            throw new IllegalArgumentException("El resultado contiene valores fuera de rango.");
        }
    }

    private static boolean contadorValido(int valor) {
        return valor >= 0 && valor <= 1_000_000;
    }

    private static void validarTexto(String texto, int maximo, String campo) {
        if (texto == null || texto.isBlank() || texto.length() > maximo || texto.indexOf('\0') >= 0) {
            throw new IllegalArgumentException("Valor no válido para " + campo + ".");
        }
    }
}
