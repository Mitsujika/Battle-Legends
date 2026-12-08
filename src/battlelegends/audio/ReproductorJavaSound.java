package battlelegends.audio;

import battlelegends.RecursosJuego;
import java.io.IOException;
import java.net.URL;
import java.util.Arrays;
import java.util.Objects;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Consumer;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.LineEvent;
import javax.sound.sampled.LineListener;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.UnsupportedAudioFileException;
import javax.swing.SwingUtilities;

/** Audio offline: carga PCM y acceso al dispositivo fuera del hilo de Swing. */
public final class ReproductorJavaSound implements ReproductorAudio {
    @FunctionalInterface
    interface FabricaClip {
        Clip crear() throws LineUnavailableException;
    }

    private static final AtomicInteger NUMERO_HILO = new AtomicInteger();
    private final Object control = new Object();
    private final FabricaClip fabrica;
    private final ExecutorService trabajador;
    private final AtomicLong generacion = new AtomicLong();
    private volatile Sesion actual;
    private volatile boolean cerrado;

    public ReproductorJavaSound() {
        this(AudioSystem::getClip);
    }

    /** La fábrica permite verificar eventos y cancelaciones sin un altavoz real. */
    ReproductorJavaSound(FabricaClip fabrica) {
        this.fabrica = Objects.requireNonNull(fabrica);
        trabajador = Executors.newSingleThreadExecutor(tarea -> {
            Thread hilo = new Thread(tarea, "battle-legends-audio-" + NUMERO_HILO.incrementAndGet());
            hilo.setDaemon(true);
            return hilo;
        });
    }

    @Override
    public void reproducir(String ruta, int volumen, boolean enBucle, Runnable alIniciar,
            Runnable alTerminar, Consumer<String> alError) {
        if (ruta == null || ruta.isBlank()) throw new IllegalArgumentException("Falta la ruta del audio.");
        if (volumen < 0 || volumen > 100) throw new IllegalArgumentException("El volumen debe estar entre 0 y 100.");
        Objects.requireNonNull(alIniciar, "alIniciar");
        Objects.requireNonNull(alTerminar, "alTerminar");
        Objects.requireNonNull(alError, "alError");
        synchronized (control) {
            if (cerrado) throw new IllegalStateException("El reproductor de audio está cerrado.");
            Sesion anterior = actual;
            if (anterior != null) anterior.cancelada.set(true);
            Sesion nueva = new Sesion(generacion.incrementAndGet(), ruta, volumen, enBucle,
                    alIniciar, alTerminar, alError);
            actual = nueva;
            trabajador.execute(() -> {
                liberar(anterior);
                cargarYReproducir(nueva);
            });
        }
    }

    @Override
    public void detener() {
        synchronized (control) {
            if (cerrado) return;
            generacion.incrementAndGet();
            Sesion anterior = actual;
            actual = null;
            if (anterior != null) {
                anterior.cancelada.set(true);
                trabajador.execute(() -> liberar(anterior));
            }
        }
    }

    @Override
    public void close() {
        synchronized (control) {
            if (cerrado) return;
            cerrado = true;
            generacion.incrementAndGet();
            Sesion anterior = actual;
            actual = null;
            if (anterior != null) anterior.cancelada.set(true);
            trabajador.execute(() -> liberar(anterior));
            trabajador.shutdown();
        }
    }

    private boolean vigente(Sesion sesion) {
        return !cerrado && actual == sesion && sesion.numero == generacion.get()
                && !sesion.cancelada.get();
    }

    private void cargarYReproducir(Sesion sesion) {
        try {
            if (!vigente(sesion)) return;
            URL recurso = RecursosJuego.localizar(sesion.ruta);
            if (recurso == null) throw new IOException("No se encontró el archivo " + sesion.ruta);
            DatosAudio datos = leerPcm(recurso, sesion.volumen);
            if (!vigente(sesion)) return;
            Clip clip = fabrica.crear();
            sesion.clip = clip;
            if (!vigente(sesion)) return;
            sesion.oyente = evento -> procesarEvento(sesion, evento);
            clip.addLineListener(sesion.oyente);
            clip.open(datos.formato(), datos.bytes(), 0, datos.bytes().length);
            sesion.frames = datos.bytes().length / datos.formato().getFrameSize();
            if (!vigente(sesion)) return;
            sesion.iniciada = true;
            if (sesion.enBucle) clip.loop(Clip.LOOP_CONTINUOUSLY);
            else clip.start();
            // Algunos clips muy cortos terminan dentro de start(). Encolar el
            // inicio primero conserva el orden de los dos avisos también en ese caso.
            notificar(sesion, false, sesion.alIniciar);
            sesion.inicioEncolado = true;
            programarFin(sesion);
        } catch (UnsupportedAudioFileException error) {
            fallar(sesion, "El formato de este audio no se puede reproducir. Usa el WAV incluido en el proyecto.");
        } catch (LineUnavailableException error) {
            fallar(sesion, "No hay una salida de audio disponible. Comprueba los altavoces o auriculares.");
        } catch (IOException | IllegalArgumentException | IllegalStateException | SecurityException error) {
            fallar(sesion, "No se pudo reproducir el audio: " + mensaje(error));
        } finally {
            if (!vigente(sesion) || sesion.fallida.get() || sesion.finNatural.get()) liberar(sesion);
        }
    }

    private void procesarEvento(Sesion sesion, LineEvent evento) {
        if (evento.getType() != LineEvent.Type.STOP || !sesion.iniciada
                || !vigente(sesion) || sesion.fallida.get() || sesion.finNatural.get()) return;
        try {
            Clip clip = sesion.clip;
            if (clip == null || evento.getLine() != clip) return;
            long posicion = Math.max(evento.getFramePosition(), clip.getLongFramePosition());
            if (!sesion.enBucle && sesion.frames > 0 && posicion >= sesion.frames) {
                if (sesion.finNatural.compareAndSet(false, true)) programarFin(sesion);
            } else {
                fallar(sesion, "El audio se interrumpió antes de terminar. Puedes volver a reproducirlo.");
            }
        } catch (RuntimeException error) {
            fallar(sesion, "No se pudo comprobar el final del audio: " + mensaje(error));
        }
    }

    private void programarFin(Sesion sesion) {
        if (sesion.enBucle || !sesion.inicioEncolado || !sesion.finNatural.get() || sesion.fallida.get()
                || !vigente(sesion) || !sesion.finEncolado.compareAndSet(false, true)) return;
        notificar(sesion, false, sesion.alTerminar);
        liberarEnTrabajador(sesion);
    }

    private void fallar(Sesion sesion, String mensaje) {
        if (!vigente(sesion) || !sesion.fallida.compareAndSet(false, true)) return;
        notificar(sesion, true, () -> sesion.alError.accept(mensaje));
        liberarEnTrabajador(sesion);
    }

    private void notificar(Sesion sesion, boolean error, Runnable aviso) {
        SwingUtilities.invokeLater(() -> {
            // También se comprueba al consumir el evento: puede haber quedado en
            // la cola de Swing mientras el usuario cambiaba de escena o cerraba.
            if (vigente(sesion) && (error || !sesion.fallida.get())) aviso.run();
        });
    }

    private void liberarEnTrabajador(Sesion sesion) {
        try {
            trabajador.execute(() -> liberar(sesion));
        } catch (RejectedExecutionException cerradoMientrasTanto) {
            // close() ya encoló la liberación antes de cerrar el executor.
        }
    }

    private static void liberar(Sesion sesion) {
        if (sesion == null || !sesion.liberada.compareAndSet(false, true)) return;
        Clip clip = sesion.clip;
        if (clip == null) return;
        try {
            if (sesion.oyente != null) clip.removeLineListener(sesion.oyente);
            clip.stop();
        } catch (RuntimeException error) {
            System.err.println("No se pudo detener la salida de audio: " + mensaje(error));
        } finally {
            try { clip.close(); }
            catch (RuntimeException error) {
                System.err.println("No se pudo cerrar la salida de audio: " + mensaje(error));
            }
        }
    }

    private static DatosAudio leerPcm(URL recurso, int volumen)
            throws IOException, UnsupportedAudioFileException {
        try (AudioInputStream original = AudioSystem.getAudioInputStream(recurso)) {
            AudioFormat formato = original.getFormat();
            if (formato.getSampleRate() <= 0 || formato.getChannels() <= 0) {
                throw new UnsupportedAudioFileException("El archivo no tiene un formato de audio válido.");
            }
            AudioFormat destino = new AudioFormat(AudioFormat.Encoding.PCM_SIGNED,
                    formato.getSampleRate(), 16, formato.getChannels(), formato.getChannels() * 2,
                    formato.getSampleRate(), false);
            if (!AudioSystem.isConversionSupported(destino, formato)) {
                throw new UnsupportedAudioFileException("El audio no puede convertirse a PCM de 16 bits.");
            }
            try (AudioInputStream pcm = AudioSystem.getAudioInputStream(destino, original)) {
                byte[] bytes = pcm.readAllBytes();
                if (bytes.length == 0 || bytes.length % destino.getFrameSize() != 0) {
                    throw new IOException("El audio está vacío o incompleto.");
                }
                aplicarVolumen(bytes, volumen);
                return new DatosAudio(destino, bytes);
            }
        }
    }

    /** Ganancia PCM portátil: volumen cero es silencio incluso sin controles del mixer. */
    private static void aplicarVolumen(byte[] bytes, int volumen) {
        if (volumen == 100) return;
        if (volumen == 0) { Arrays.fill(bytes, (byte) 0); return; }
        double ganancia = volumen / 100.0;
        for (int i = 0; i < bytes.length; i += 2) {
            int muestra = (short) ((bytes[i] & 0xff) | ((bytes[i + 1] & 0xff) << 8));
            int ajustada = (int) Math.round(muestra * ganancia);
            bytes[i] = (byte) ajustada;
            bytes[i + 1] = (byte) (ajustada >> 8);
        }
    }

    private static String mensaje(Throwable error) {
        return error.getMessage() == null ? error.getClass().getSimpleName() : error.getMessage();
    }

    private record DatosAudio(AudioFormat formato, byte[] bytes) { }

    private static final class Sesion {
        final long numero;
        final String ruta;
        final int volumen;
        final boolean enBucle;
        final Runnable alIniciar;
        final Runnable alTerminar;
        final Consumer<String> alError;
        final AtomicBoolean cancelada = new AtomicBoolean();
        final AtomicBoolean fallida = new AtomicBoolean();
        final AtomicBoolean finNatural = new AtomicBoolean();
        final AtomicBoolean finEncolado = new AtomicBoolean();
        final AtomicBoolean liberada = new AtomicBoolean();
        volatile Clip clip;
        volatile LineListener oyente;
        volatile long frames;
        volatile boolean iniciada;
        volatile boolean inicioEncolado;

        Sesion(long numero, String ruta, int volumen, boolean enBucle, Runnable alIniciar,
                Runnable alTerminar, Consumer<String> alError) {
            this.numero = numero;
            this.ruta = ruta;
            this.volumen = volumen;
            this.enBucle = enBucle;
            this.alIniciar = alIniciar;
            this.alTerminar = alTerminar;
            this.alError = alError;
        }
    }
}
