package battlelegends;

import battlelegends.audio.ReproductorAudio;
import battlelegends.audio.ReproductorJavaSound;
import java.util.Objects;
import java.util.function.Consumer;

/** Una sesión de música ligada a la vida de una ventana de combate. */
public final class MusicaBatalla implements AutoCloseable {
    private final ReproductorAudio reproductor;
    private final Escenario escenario;
    private final int volumen;
    private final Consumer<String> alError;
    private boolean iniciada;
    private boolean cerrada;

    public MusicaBatalla(Escenario escenario, int volumen, Consumer<String> alError) {
        this(new ReproductorJavaSound(), escenario, volumen, alError);
    }

    MusicaBatalla(ReproductorAudio reproductor, Escenario escenario, int volumen,
            Consumer<String> alError) {
        this.reproductor = Objects.requireNonNull(reproductor, "El reproductor es obligatorio");
        this.escenario = escenario;
        this.volumen = Math.max(0, Math.min(100, volumen));
        this.alError = Objects.requireNonNull(alError, "El aviso de error es obligatorio");
    }

    /** Se llama al abrir la ventana; no se reinicia la pista al atacar o mostrar resultados. */
    public void iniciar() {
        if (iniciada || cerrada) return;
        iniciada = true;
        CatalogoMusica.paraEscenario(escenario).ifPresent(pista -> {
            try {
                reproductor.reproducir(pista.getRutaAudio(), volumen, true,
                        () -> { }, () -> { }, this::avisarError);
            } catch (RuntimeException error) {
                avisarError("No se pudo iniciar la música: " + error.getMessage());
            }
        });
    }

    private void avisarError(String mensaje) {
        if (!cerrada) alError.accept(mensaje);
    }

    /** Cancela también una carga pendiente y admite windowClosed más el bloque finally. */
    @Override
    public void close() {
        if (cerrada) return;
        cerrada = true;
        reproductor.close();
    }
}
