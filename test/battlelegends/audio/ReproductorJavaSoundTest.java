package battlelegends.audio;

import java.io.ByteArrayInputStream;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.List;
import java.util.Queue;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BooleanSupplier;
import javax.sound.sampled.AudioFileFormat;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.DataLine;
import javax.sound.sampled.LineEvent;
import javax.sound.sampled.LineListener;
import javax.sound.sampled.LineUnavailableException;
import javax.swing.SwingUtilities;

/** Contrato del motor: decodifica WAV reales usando una salida de audio simulada. */
public final class ReproductorJavaSoundTest {
    private static String mono;
    private static String estereo;
    private static String invalido;
    private static int comprobaciones;
    private static final int[] MUESTRAS = {10000, -10000, 32766, -32768, 0, 1200, -600, 42};

    private ReproductorJavaSoundTest() { }

    public static void main(String[] args) throws Exception {
        Path resultados = Path.of("build", "test-results");
        Files.createDirectories(resultados);
        Path carpeta = Files.createTempDirectory(resultados, "audio-motor-");
        mono = crearWav(carpeta.resolve("mono.wav"), 44100, 1);
        estereo = crearWav(carpeta.resolve("estereo.wav"), 48000, 2);
        invalido = Files.writeString(carpeta.resolve("roto.wav"), "Esto no es un WAV").toString();
        try {
            finNaturalUnaVez();
            finSincronoConservaOrden();
            detenerNoEsTerminar();
            cancelarEventoEncolado();
            cambiarDuranteCarga();
            cerrarDuranteCarga();
            liberarAntesDeSiguientePista();
            volumenYFormato();
            bucleSinFin();
            errorDeRecursosYDispositivo();
            interrupcionNoAvanza();
            validarArgumentos();
            System.out.println("AUDIO MOTOR OK: " + comprobaciones
                    + " comprobaciones; decodificación WAV real, salida simulada, sin hardware.");
        } finally {
            for (Path archivo : List.of(Path.of(mono), Path.of(estereo), Path.of(invalido))) Files.deleteIfExists(archivo);
            Files.deleteIfExists(carpeta);
        }
    }

    private static String crearWav(Path archivo, float frecuencia, int canales) throws Exception {
        byte[] bytes = new byte[MUESTRAS.length * 2];
        for (int i = 0; i < MUESTRAS.length; i++) {
            bytes[2 * i] = (byte) MUESTRAS[i];
            bytes[2 * i + 1] = (byte) (MUESTRAS[i] >> 8);
        }
        AudioFormat formato = new AudioFormat(frecuencia, 16, canales, true, false);
        try (AudioInputStream flujo = new AudioInputStream(new ByteArrayInputStream(bytes),
                formato, MUESTRAS.length / canales)) {
            AudioSystem.write(flujo, AudioFileFormat.Type.WAVE, archivo.toFile());
        }
        return archivo.toString();
    }

    private static void finNaturalUnaVez() throws Exception {
        ClipFalso clip = new ClipFalso();
        Sonda sonda = new Sonda();
        try (Motor motor = new Motor(clip)) {
            motor.reproducir(mono, 70, false, sonda);
            esperar(() -> sonda.inicios.get() == 1, "inicio");
            List<LineListener> antiguos = List.copyOf(clip.oyentes);
            clip.emitir(antiguos, LineEvent.Type.STOP, clip.frames);
            clip.emitir(antiguos, LineEvent.Type.STOP, clip.frames);
            esperar(() -> sonda.finales.get() == 1 && clip.cierres.get() == 1, "fin natural y liberación");
            vaciarEdt();
            verificar(sonda.eventos.equals(List.of("inicio", "fin")), "inicio antes del único fin");
            verificar(sonda.errores.get() == 0, "fin normal sin error");
            verificar(!sonda.fueraEdt && !clip.operacionEnEdt, "callbacks EDT; dispositivo fuera de EDT");
            verificar(clip.hilo != null && clip.hilo.isDaemon(), "worker daemon");
        }
    }

    private static void finSincronoConservaOrden() throws Exception {
        ClipFalso clip = new ClipFalso();
        clip.finEnStart = true;
        Sonda sonda = new Sonda();
        try (Motor motor = new Motor(clip)) {
            motor.reproducir(mono, 100, false, sonda);
            esperar(() -> sonda.finales.get() == 1, "audio muy corto");
            verificar(sonda.eventos.equals(List.of("inicio", "fin")), "fin dentro de start mantiene orden");
        }
    }

    private static void detenerNoEsTerminar() throws Exception {
        ClipFalso clip = new ClipFalso();
        Sonda sonda = new Sonda();
        try (Motor motor = new Motor(clip)) {
            motor.reproducir(mono, 100, false, sonda);
            esperar(() -> sonda.inicios.get() == 1, "inicio antes de detener");
            clip.posicion = clip.frames; // Incluso detener en el último frame no avanza.
            SwingUtilities.invokeAndWait(motor.reproductor::detener);
            esperar(() -> clip.cierres.get() == 1, "detener libera clip");
            vaciarEdt();
            verificar(sonda.finales.get() == 0 && sonda.errores.get() == 0, "detener no equivale a fin/error");
            verificar(clip.paradas.get() == 1 && !clip.operacionEnEdt, "parada nativa una vez y fuera de EDT");
        }
    }

    private static void cancelarEventoEncolado() throws Exception {
        ClipFalso clip = new ClipFalso();
        Sonda sonda = new Sonda();
        CountDownLatch bloqueado = new CountDownLatch(1);
        CountDownLatch continuar = new CountDownLatch(1);
        try (Motor motor = new Motor(clip)) {
            motor.reproducir(mono, 100, false, sonda);
            esperar(() -> sonda.inicios.get() == 1, "inicio antes de encolar fin");
            SwingUtilities.invokeLater(() -> {
                bloqueado.countDown();
                esperarLatch(continuar);
            });
            esperarLatch(bloqueado);
            clip.emitir(LineEvent.Type.STOP, clip.frames);
            motor.reproductor.detener();
            continuar.countDown();
            vaciarEdt();
            verificar(sonda.finales.get() == 0, "cancelación invalida fin ya encolado en Swing");
        } finally { continuar.countDown(); }
    }

    private static void cambiarDuranteCarga() throws Exception {
        ClipFalso antiguo = new ClipFalso();
        ClipFalso nuevo = new ClipFalso();
        antiguo.permitirOpen = new CountDownLatch(1);
        Sonda primera = new Sonda();
        Sonda segunda = new Sonda();
        try (Motor motor = new Motor(antiguo, nuevo)) {
            motor.reproducir(mono, 100, false, primera);
            esperarLatch(antiguo.entroOpen);
            SwingUtilities.invokeAndWait(() -> motor.reproducir(estereo, 70, false, segunda));
            antiguo.permitirOpen.countDown();
            esperar(() -> segunda.inicios.get() == 1, "pista nueva tras carga cancelada");
            vaciarEdt();
            verificar(antiguo.inicios.get() == 0 && antiguo.cierres.get() == 1, "carga vieja no empieza y libera");
            verificar(primera.eventos.isEmpty(), "carga antigua no envía avisos");
            verificar(nuevo.inicios.get() == 1 && segunda.errores.get() == 0, "nueva pista arranca");
        } finally { antiguo.permitirOpen.countDown(); }
    }

    private static void cerrarDuranteCarga() throws Exception {
        ClipFalso clip = new ClipFalso();
        clip.permitirOpen = new CountDownLatch(1);
        Sonda sonda = new Sonda();
        Motor motor = new Motor(clip);
        try {
            motor.reproducir(mono, 100, false, sonda);
            esperarLatch(clip.entroOpen);
            // Si close intentase esperar al dispositivo, este invokeAndWait no volvería.
            SwingUtilities.invokeAndWait(() -> {
                motor.reproductor.close();
                motor.reproductor.close();
            });
            clip.permitirOpen.countDown();
            esperar(() -> clip.cierres.get() == 1, "cierre durante carga");
            esperar(() -> !clip.hilo.isAlive(), "terminación del executor cerrado");
            vaciarEdt();
            verificar(clip.inicios.get() == 0 && sonda.eventos.isEmpty(), "cerrar no reproduce ni avisa");
            verificar(clip.cierres.get() == 1 && !clip.operacionEnEdt, "close idempotente y asíncrono");
            boolean rechazado = false;
            try { motor.reproducir(mono, 70, false, sonda); }
            catch (IllegalStateException esperado) { rechazado = true; }
            verificar(rechazado, "reproductor cerrado rechaza pistas nuevas");
        } finally {
            clip.permitirOpen.countDown();
            motor.close();
        }
    }

    private static void liberarAntesDeSiguientePista() throws Exception {
        ClipFalso viejo = new ClipFalso();
        ClipFalso nuevo = new ClipFalso();
        viejo.permitirClose = new CountDownLatch(1);
        Sonda primera = new Sonda();
        Sonda segunda = new Sonda();
        try (Motor motor = new Motor(viejo, nuevo)) {
            motor.reproducir(mono, 100, false, primera);
            esperar(() -> primera.inicios.get() == 1, "pista previa");
            List<LineListener> antiguos = List.copyOf(viejo.oyentes);
            motor.reproducir(mono, 70, false, segunda);
            esperarLatch(viejo.entroClose);
            verificar(nuevo.inicios.get() == 0 && nuevo.entroOpen.getCount() == 1,
                    "nueva pista espera la liberación nativa de la anterior");
            viejo.emitir(antiguos, LineEvent.Type.STOP, viejo.frames);
            viejo.permitirClose.countDown();
            esperar(() -> segunda.inicios.get() == 1, "siguiente pista tras cierre");
            vaciarEdt();
            verificar(primera.finales.get() == 0 && primera.errores.get() == 0, "evento obsoleto ignorado");
            verificar(viejo.cierres.get() == 1, "pista anterior cerrada");
        } finally { viejo.permitirClose.countDown(); }
    }

    private static void volumenYFormato() throws Exception {
        for (int volumen : new int[]{0, 50, 100}) {
            for (String ruta : List.of(mono, estereo)) {
                ClipFalso clip = new ClipFalso();
                Sonda sonda = new Sonda();
                try (Motor motor = new Motor(clip)) {
                    motor.reproducir(ruta, volumen, false, sonda);
                    esperar(() -> sonda.inicios.get() == 1, "volumen " + volumen);
                    for (int i = 0; i < MUESTRAS.length; i++) {
                        int muestra = (short) ((clip.datos[i * 2] & 255) | (clip.datos[i * 2 + 1] << 8));
                        int esperada = (int) Math.round(MUESTRAS[i] * volumen / 100.0);
                        verificar(muestra == esperada, "ganancia real " + volumen + " muestra " + i);
                    }
                    verificar(clip.formato.getSampleSizeInBits() == 16 && !clip.formato.isBigEndian(), "PCM firmado 16 LE");
                    verificar(clip.formato.getSampleRate() == (ruta.equals(mono) ? 44100f : 48000f), "mantiene frecuencia");
                    verificar(clip.formato.getChannels() == (ruta.equals(mono) ? 1 : 2), "mantiene canales");
                }
            }
        }
    }

    private static void bucleSinFin() throws Exception {
        ClipFalso clip = new ClipFalso();
        Sonda sonda = new Sonda();
        try (Motor motor = new Motor(clip)) {
            motor.reproducir(estereo, 70, true, sonda);
            esperar(() -> sonda.inicios.get() == 1, "bucle");
            verificar(clip.repeticiones == Clip.LOOP_CONTINUOUSLY, "bucle continuo");
            verificar(clip.inicios.get() == 1, "bucle comienza una vez");
            clip.posicion = clip.frames;
            motor.reproductor.detener();
            esperar(() -> clip.cierres.get() == 1, "bucle cancelado");
            vaciarEdt();
            verificar(sonda.finales.get() == 0 && sonda.errores.get() == 0, "detener bucle no termina historia");
        }
    }

    private static void errorDeRecursosYDispositivo() throws Exception {
        for (String ruta : List.of("battlelegends/audio/archivo-inexistente.wav", invalido)) {
            Sonda sonda = new Sonda();
            try (Motor motor = new Motor(new ClipFalso())) {
                motor.reproducir(ruta, 70, false, sonda);
                esperar(() -> sonda.errores.get() == 1, "error de recurso");
                verificar(sonda.inicios.get() == 0 && sonda.finales.get() == 0 && !sonda.fueraEdt,
                        "recurso ausente/roto avisa en EDT sin avanzar");
            }
        }
        Sonda sonda = new Sonda();
        try (ReproductorJavaSound reproductor = new ReproductorJavaSound(() -> {
            throw new LineUnavailableException("Sin dispositivo en la prueba");
        })) {
            reproductor.reproducir(mono, 70, sonda::inicio, sonda::fin, sonda::error);
            esperar(() -> sonda.errores.get() == 1, "error de dispositivo");
            verificar(sonda.inicios.get() == 0 && sonda.finales.get() == 0 && !sonda.fueraEdt,
                    "sin dispositivo avisa en EDT sin avanzar");
        }
    }

    private static void interrupcionNoAvanza() throws Exception {
        ClipFalso clip = new ClipFalso();
        Sonda sonda = new Sonda();
        try (Motor motor = new Motor(clip)) {
            motor.reproducir(mono, 100, false, sonda);
            esperar(() -> sonda.inicios.get() == 1, "audio antes de interrupción");
            List<LineListener> antiguos = List.copyOf(clip.oyentes);
            clip.emitir(antiguos, LineEvent.Type.STOP, 1);
            clip.emitir(antiguos, LineEvent.Type.STOP, clip.frames);
            esperar(() -> sonda.errores.get() == 1 && clip.cierres.get() == 1, "error de interrupción");
            vaciarEdt();
            verificar(sonda.finales.get() == 0, "STOP antes de fin no avanza");
            verificar(sonda.errores.get() == 1 && !sonda.fueraEdt, "interrupción notifica una vez en EDT");
        }
    }

    private static void validarArgumentos() throws Exception {
        try (Motor motor = new Motor(new ClipFalso())) {
            for (int volumen : new int[]{-1, 101}) {
                boolean rechazado = false;
                try { motor.reproducir(mono, volumen, false, new Sonda()); }
                catch (IllegalArgumentException esperado) { rechazado = true; }
                verificar(rechazado, "volumen fuera de rango rechazado");
            }
        }
    }

    private static void verificar(boolean condicion, String mensaje) {
        comprobaciones++;
        if (!condicion) throw new AssertionError(mensaje);
    }

    private static void esperar(BooleanSupplier condicion, String descripcion) throws Exception {
        long limite = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        while (!condicion.getAsBoolean() && System.nanoTime() < limite) Thread.sleep(5);
        verificar(condicion.getAsBoolean(), "Tiempo agotado: " + descripcion);
    }

    private static void esperarLatch(CountDownLatch latch) {
        try {
            if (!latch.await(5, TimeUnit.SECONDS)) throw new AssertionError("Tiempo agotado en dispositivo simulado");
        } catch (InterruptedException error) {
            Thread.currentThread().interrupt();
            throw new AssertionError(error);
        }
    }

    private static void vaciarEdt() throws Exception { SwingUtilities.invokeAndWait(() -> { }); }

    private static final class Sonda {
        final AtomicInteger inicios = new AtomicInteger();
        final AtomicInteger finales = new AtomicInteger();
        final AtomicInteger errores = new AtomicInteger();
        final List<String> eventos = new CopyOnWriteArrayList<>();
        volatile boolean fueraEdt;

        void inicio() { revisarEdt(); eventos.add("inicio"); inicios.incrementAndGet(); }
        void fin() { revisarEdt(); eventos.add("fin"); finales.incrementAndGet(); }
        void error(String mensaje) { revisarEdt(); eventos.add("error"); errores.incrementAndGet(); }
        private void revisarEdt() { fueraEdt |= !SwingUtilities.isEventDispatchThread(); }
    }

    private static final class Motor implements AutoCloseable {
        final List<ClipFalso> clips;
        final ReproductorJavaSound reproductor;

        Motor(ClipFalso... clips) {
            this.clips = List.of(clips);
            Queue<ClipFalso> pendientes = new ArrayDeque<>(this.clips);
            reproductor = new ReproductorJavaSound(() -> {
                ClipFalso clip = pendientes.remove();
                clip.revisarHilo();
                return clip.proxy;
            });
        }

        void reproducir(String ruta, int volumen, boolean bucle, Sonda sonda) {
            reproductor.reproducir(ruta, volumen, bucle, sonda::inicio, sonda::fin, sonda::error);
        }

        @Override public void close() throws Exception {
            reproductor.close();
            for (ClipFalso clip : clips) {
                if (clip.hilo != null) esperar(() -> !clip.hilo.isAlive(), "worker libera y termina");
            }
        }
    }

    private static final class ClipFalso implements InvocationHandler {
        final Clip proxy = (Clip) Proxy.newProxyInstance(Clip.class.getClassLoader(), new Class<?>[]{Clip.class}, this);
        final List<LineListener> oyentes = new CopyOnWriteArrayList<>();
        final CountDownLatch entroOpen = new CountDownLatch(1);
        final CountDownLatch entroClose = new CountDownLatch(1);
        final AtomicInteger inicios = new AtomicInteger();
        final AtomicInteger paradas = new AtomicInteger();
        final AtomicInteger cierres = new AtomicInteger();
        volatile CountDownLatch permitirOpen;
        volatile CountDownLatch permitirClose;
        volatile Thread hilo;
        volatile boolean operacionEnEdt;
        volatile boolean finEnStart;
        volatile boolean abierto;
        volatile boolean activo;
        volatile long posicion;
        volatile long frames;
        volatile int repeticiones;
        volatile byte[] datos;
        volatile AudioFormat formato;

        void revisarHilo() { hilo = Thread.currentThread(); operacionEnEdt |= SwingUtilities.isEventDispatchThread(); }

        void emitir(LineEvent.Type tipo, long posicion) { emitir(List.copyOf(oyentes), tipo, posicion); }

        void emitir(List<LineListener> lista, LineEvent.Type tipo, long posicion) {
            this.posicion = posicion;
            if (tipo == LineEvent.Type.STOP) activo = false;
            LineEvent evento = new LineEvent(proxy, tipo, posicion);
            lista.forEach(oyente -> oyente.update(evento));
        }

        @Override public Object invoke(Object proxy, Method metodo, Object[] args) {
            String nombre = metodo.getName();
            if (nombre.equals("equals")) return proxy == args[0];
            if (nombre.equals("hashCode")) return System.identityHashCode(proxy);
            if (nombre.equals("toString")) return "ClipFalso";
            switch (nombre) {
                case "addLineListener" -> oyentes.add((LineListener) args[0]);
                case "removeLineListener" -> oyentes.remove(args[0]);
                case "open" -> {
                    revisarHilo();
                    entroOpen.countDown();
                    if (permitirOpen != null) esperarLatch(permitirOpen);
                    formato = (AudioFormat) args[0];
                    datos = Arrays.copyOfRange((byte[]) args[1], (int) args[2], (int) args[2] + (int) args[3]);
                    frames = datos.length / formato.getFrameSize();
                    abierto = true;
                }
                case "start", "loop" -> {
                    revisarHilo();
                    if (nombre.equals("loop")) repeticiones = (int) args[0];
                    inicios.incrementAndGet();
                    activo = true;
                    if (finEnStart) emitir(LineEvent.Type.STOP, frames);
                }
                case "stop" -> {
                    revisarHilo();
                    paradas.incrementAndGet();
                    emitir(LineEvent.Type.STOP, posicion);
                }
                case "close" -> {
                    revisarHilo();
                    entroClose.countDown();
                    if (permitirClose != null) esperarLatch(permitirClose);
                    abierto = false;
                    activo = false;
                    cierres.incrementAndGet();
                    emitir(LineEvent.Type.CLOSE, posicion);
                }
                case "getFrameLength" -> { return (int) frames; }
                case "getFramePosition" -> { return (int) posicion; }
                case "getLongFramePosition" -> { return posicion; }
                case "getFormat" -> { return formato; }
                case "isOpen" -> { return abierto; }
                case "isActive", "isRunning" -> { return activo; }
                case "getLineInfo" -> { return new DataLine.Info(Clip.class, formato); }
                default -> { }
            }
            Class<?> tipo = metodo.getReturnType();
            if (tipo == boolean.class) return false;
            if (tipo == int.class) return 0;
            if (tipo == long.class) return 0L;
            if (tipo == float.class) return 0f;
            return null;
        }
    }
}
