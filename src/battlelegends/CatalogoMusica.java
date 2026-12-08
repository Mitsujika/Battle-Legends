package battlelegends;

import java.text.Normalizer;
import java.util.Locale;
import java.util.Optional;

/** Pistas originales asignadas a los tres escenarios del modo Batalla. */
public enum CatalogoMusica {
    RUINAS_INDUSTRIALES("Ruinas Industriales", "Carretera del Páramo", "ruinas-industriales.wav"),
    CIUDAD_DEL_ECLIPSE("Ciudad del Eclipse", "Ciudad Invadida al Atardecer", "ciudad-del-eclipse.wav"),
    NUCLEO_DE_CONTROL("Núcleo de Control", "Puesto Militar - Trinchera", "nucleo-de-control.wav");

    private final String nombreEscenario;
    private final String titulo;
    private final String rutaAudio;

    CatalogoMusica(String nombreEscenario, String titulo, String archivo) {
        this.nombreEscenario = nombreEscenario;
        this.titulo = titulo;
        this.rutaAudio = "/battlelegends/musica/" + archivo;
    }

    public String getTitulo() {
        return titulo;
    }

    public String getRutaAudio() {
        return rutaAudio;
    }

    /** Escenario expone su nombre; los escenarios nuevos no reciben una pista arbitraria. */
    public static Optional<CatalogoMusica> paraEscenario(Escenario escenario) {
        if (escenario == null || escenario.getNombre() == null) return Optional.empty();
        String nombre = normalizar(escenario.getNombre());
        for (CatalogoMusica pista : values()) {
            if (normalizar(pista.nombreEscenario).equals(nombre)) return Optional.of(pista);
        }
        return Optional.empty();
    }

    private static String normalizar(String texto) {
        return Normalizer.normalize(texto.trim(), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT);
    }
}
