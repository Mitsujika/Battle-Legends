package battlelegends.audio;

import java.util.function.Consumer;

/** Audio local con avisos entregados siempre en el hilo de Swing. */
public interface ReproductorAudio extends AutoCloseable {
    void reproducir(String ruta, int volumen, boolean enBucle, Runnable alIniciar,
            Runnable alTerminar, Consumer<String> alError);

    /** Una narración se reproduce una sola vez y notifica su final natural. */
    default void reproducir(String ruta, int volumen, Runnable alIniciar,
            Runnable alTerminar, Consumer<String> alError) {
        reproducir(ruta, volumen, false, alIniciar, alTerminar, alError);
    }

    /** Cancela carga o reproducción; no equivale a terminar el audio. */
    void detener();

    /** Cancela las tareas pendientes y libera el dispositivo sin bloquear Swing. */
    @Override void close();
}
