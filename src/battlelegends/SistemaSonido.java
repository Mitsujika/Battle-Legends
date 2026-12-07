package battlelegends;

import java.util.HashMap;
import java.util.Map;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.FloatControl;
import javax.sound.sampled.LineEvent;

/**
 * Sistema de sonido de Battle Legends.
 *
 * No necesita archivos de audio: la música y los efectos se sintetizan por
 * código (igual que el fondo animado se dibuja por código). El volumen es
 * compartido por todas las instancias, así que el que se elige en
 * Configuración afecta a todo el juego.
 *
 * Música: "ambiente" (menú y combate) e "historia" (sintetizadas) y los
 * archivos acto_1..acto_6 (WAV en battlelegends/recursos) del Modo Historia.
 * Efectos: blip, golpe, ataque, glitch, curar, logro, victoria, derrota.
 *
 * Si el equipo no tiene salida de audio, el juego sigue funcionando en silencio.
 */
public class SistemaSonido {

    private static final float FS = 22050f;
    private static final AudioFormat FORMATO = new AudioFormat(FS, 16, 1, true, false);

    /** Audio listo para un Clip: formato + bytes PCM. */
    private static final class Pista {
        final AudioFormat formato;
        final byte[] datos;

        Pista(AudioFormat formato, byte[] datos) {
            this.formato = formato;
            this.datos = datos;
        }
    }

    private static final Map<String, Pista> cache = new HashMap<>();
    private static int volumen = 70;
    private static boolean disponible = true;
    private static Clip musicaClip;
    private static String musicaActual;

    private String musica;
    private String efectos;

    public SistemaSonido() {
        musica = "ambiente";
        efectos = "blip";
    }

    // ------------------------------------------------------------------
    // API de instancia (la que ya usaba el proyecto)
    // ------------------------------------------------------------------

    public void reproducirMusica() {
        tocarMusica(musica);
    }

    public void reproducirEfecto() {
        efecto(efectos);
    }

    public void ajustarVolumen() {
        ajustarVolumen(volumen);
    }

    public void ajustarVolumen(int nuevoVolumen) {
        if (nuevoVolumen >= 0 && nuevoVolumen <= 100) {
            volumen = nuevoVolumen;
            aplicarVolumen(musicaClip);
        }
    }

    // ------------------------------------------------------------------
    // API estática (cómodo desde cualquier clase)
    // ------------------------------------------------------------------

    public static synchronized void tocarMusica(String nombre) {
        if (!disponible) {
            return;
        }
        if (nombre != null && nombre.equals(musicaActual) && musicaClip != null && musicaClip.isRunning()) {
            return;
        }
        detenerMusica();
        try {
            Pista pista = obtener(nombre);
            if (pista == null) {
                return;
            }
            Clip clip = AudioSystem.getClip();
            clip.open(pista.formato, pista.datos, 0, pista.datos.length);
            aplicarVolumen(clip);
            clip.loop(Clip.LOOP_CONTINUOUSLY);
            musicaClip = clip;
            musicaActual = nombre;
        } catch (Throwable t) {
            disponible = false;
        }
    }

    public static synchronized void detenerMusica() {
        if (musicaClip != null) {
            try {
                musicaClip.stop();
                musicaClip.close();
            } catch (Throwable ignorado) {
                // sin audio
            }
        }
        musicaClip = null;
        musicaActual = null;
    }

    public static void efecto(String nombre) {
        if (!disponible || nombre == null || volumen == 0) {
            return;
        }
        Thread hilo = new Thread(() -> {
            try {
                Pista pista = obtener(nombre);
                if (pista == null) {
                    return;
                }
                Clip clip = AudioSystem.getClip();
                clip.open(pista.formato, pista.datos, 0, pista.datos.length);
                aplicarVolumen(clip);
                clip.addLineListener(e -> {
                    if (e.getType() == LineEvent.Type.STOP) {
                        clip.close();
                    }
                });
                clip.start();
            } catch (Throwable t) {
                disponible = false;
            }
        }, "efecto-" + nombre);
        hilo.setDaemon(true);
        hilo.start();
    }

    private static void aplicarVolumen(Clip clip) {
        if (clip == null) {
            return;
        }
        try {
            FloatControl c = (FloatControl) clip.getControl(FloatControl.Type.MASTER_GAIN);
            float db = (volumen <= 0) ? c.getMinimum()
                    : (float) (20.0 * Math.log10(volumen / 100.0));
            c.setValue(Math.max(c.getMinimum(), Math.min(c.getMaximum(), db)));
        } catch (Throwable ignorado) {
            // el dispositivo no permite ajustar volumen
        }
    }

    /**
     * Busca primero un archivo WAV en battlelegends/recursos (por ejemplo
     * "acto_1" -> recursos/acto_1.wav). Si no existe, usa el sonido sintetizado;
     * y si es un "acto_N" sin archivo, la música de historia sintetizada.
     */
    private static synchronized Pista obtener(String nombre) {
        Pista pista = cache.get(nombre);
        if (pista == null) {
            pista = cargarWav(nombre);
            if (pista == null) {
                byte[] datos = generar(nombre);
                if (datos == null && nombre != null && nombre.startsWith("acto_")) {
                    datos = generar("historia");
                }
                if (datos != null) {
                    pista = new Pista(FORMATO, datos);
                }
            }
            if (pista != null) {
                cache.put(nombre, pista);
            }
        }
        return pista;
    }

    private static Pista cargarWav(String nombre) {
        if (nombre == null) {
            return null;
        }
        java.net.URL url = SistemaSonido.class.getResource("recursos/" + nombre + ".wav");
        if (url == null) {
            return null;
        }
        try (javax.sound.sampled.AudioInputStream ais = AudioSystem.getAudioInputStream(url)) {
            return new Pista(ais.getFormat(), ais.readAllBytes());
        } catch (Exception e) {
            return null;
        }
    }

    // ------------------------------------------------------------------
    // Síntesis
    // ------------------------------------------------------------------

    /** Devuelve PCM de 16 bits mono, o null si el nombre no existe. */
    static byte[] generar(String nombre) {
        if (nombre == null) {
            return null;
        }
        switch (nombre) {
            case "ambiente":
                return aBytes(musica(90, new double[][]{
                    {220.00, 261.63, 329.63}, {174.61, 220.00, 261.63},
                    {261.63, 329.63, 392.00}, {196.00, 246.94, 293.66}}, true), 0.9);
            case "historia":
                return aBytes(musica(66, new double[][]{
                    {146.83, 174.61, 220.00}, {116.54, 146.83, 174.61},
                    {196.00, 233.08, 293.66}, {220.00, 277.18, 329.63}}, false), 0.9);
            case "blip": {
                float[] b = new float[(int) (FS * 0.05)];
                tono(b, 0, 0.04, 880, 0.30, 2, 0.002, 0.03);
                return aBytes(b, 1.0);
            }
            case "golpe": {
                float[] b = new float[(int) (FS * 0.30)];
                ruido(b, 0, 0.22, 0.7, 14);
                barrido(b, 0, 0.30, 170, 45, 0.9, 1);
                return aBytes(b, 1.0);
            }
            case "ataque": {
                float[] b = new float[(int) (FS * 0.22)];
                barrido(b, 0, 0.20, 380, 1300, 0.4, 1);
                ruido(b, 0, 0.18, 0.15, 10);
                return aBytes(b, 1.0);
            }
            case "glitch": {
                float[] b = new float[(int) (FS * 0.40)];
                java.util.Random r = new java.util.Random(11);
                int i = 0;
                while (i < b.length) {
                    int len = 120 + r.nextInt(900);
                    float v = (r.nextFloat() * 2 - 1) * (r.nextInt(3) == 0 ? 0.0f : 0.5f);
                    for (int k = 0; k < len && i < b.length; k++, i++) {
                        b[i] = v * (1f - (float) i / b.length);
                    }
                }
                return aBytes(b, 1.0);
            }
            case "curar": {
                float[] b = new float[(int) (FS * 0.40)];
                barrido(b, 0, 0.38, 300, 950, 0.5, 0);
                return aBytes(b, 1.0);
            }
            case "logro": {
                float[] b = new float[(int) (FS * 0.75)];
                double[] f = {523.25, 659.25, 783.99, 1046.50};
                for (int i = 0; i < f.length; i++) {
                    tono(b, i * 0.09, 0.40, f[i], 0.35, 0, 0.005, 0.30);
                }
                return aBytes(b, 1.0);
            }
            case "victoria": {
                float[] b = new float[(int) (FS * 1.10)];
                double[] f = {392.00, 493.88, 587.33, 783.99};
                for (int i = 0; i < f.length; i++) {
                    tono(b, i * 0.14, 0.30, f[i], 0.28, 2, 0.005, 0.18);
                }
                tono(b, 0.56, 0.50, 783.99, 0.30, 0, 0.01, 0.40);
                return aBytes(b, 1.0);
            }
            case "derrota": {
                float[] b = new float[(int) (FS * 1.20)];
                double[] f = {392.00, 329.63, 261.63, 196.00};
                for (int i = 0; i < f.length; i++) {
                    tono(b, i * 0.22, 0.34, f[i], 0.30, 1, 0.01, 0.25);
                }
                return aBytes(b, 1.0);
            }
            default:
                return null;
        }
    }

    /** Pad de acordes + bajo (+ arpegio opcional). Un compás por acorde; el bucle es continuo. */
    private static float[] musica(double bpm, double[][] acordes, boolean arpegio) {
        double beat = 60.0 / bpm;
        double compas = beat * 4;
        float[] b = new float[(int) (FS * compas * acordes.length)];
        for (int c = 0; c < acordes.length; c++) {
            double t0 = c * compas;
            for (double f : acordes[c]) {
                tono(b, t0, compas, f, 0.10, 3, 0.45, 0.9);
                tono(b, t0, compas, f * 1.003, 0.05, 1, 0.6, 0.9);
            }
            double raiz = acordes[c][0] / 2;
            for (int k = 0; k < 4; k++) {
                tono(b, t0 + k * beat, beat * 0.95, raiz, 0.28, 0, 0.01, beat * 0.6);
            }
            if (arpegio) {
                for (int k = 0; k < 8; k++) {
                    double f = acordes[c][k % 3] * 2;
                    tono(b, t0 + k * beat / 2, beat / 2, f, 0.06, 2, 0.003, beat / 2);
                }
            } else {
                tono(b, t0 + beat * 2, beat * 2, acordes[c][2] * 2, 0.07, 0, 0.02, beat * 1.8);
            }
        }
        return b;
    }

    /** onda: 0 seno, 1 sierra, 2 cuadrada, 3 triangular. */
    private static void tono(float[] b, double t0, double dur, double freq, double amp,
            int onda, double ataque, double rel) {
        int ini = (int) (t0 * FS);
        int n = (int) (dur * FS);
        for (int i = 0; i < n && ini + i < b.length; i++) {
            double t = i / FS;
            double env = Math.min(1.0, t / Math.max(ataque, 1e-4))
                    * Math.max(0.0, Math.min(1.0, (dur - t) / Math.max(rel, 1e-4)));
            double fase = (freq * t) % 1.0;
            double v;
            switch (onda) {
                case 1:
                    v = 2 * fase - 1;
                    break;
                case 2:
                    v = fase < 0.5 ? 1 : -1;
                    break;
                case 3:
                    v = 4 * Math.abs(fase - 0.5) - 1;
                    break;
                default:
                    v = Math.sin(2 * Math.PI * fase);
            }
            b[ini + i] += (float) (v * env * amp);
        }
    }

    private static void barrido(float[] b, double t0, double dur, double f0, double f1,
            double amp, int onda) {
        int ini = (int) (t0 * FS);
        int n = (int) (dur * FS);
        double fase = 0;
        for (int i = 0; i < n && ini + i < b.length; i++) {
            double p = (double) i / n;
            double f = f0 + (f1 - f0) * p;
            fase = (fase + f / FS) % 1.0;
            double v = (onda == 1) ? 2 * fase - 1 : Math.sin(2 * Math.PI * fase);
            b[ini + i] += (float) (v * amp * Math.min(1.0, 8 * (1 - p)) * Math.min(1.0, i / 80.0));
        }
    }

    private static void ruido(float[] b, double t0, double dur, double amp, double caida) {
        java.util.Random r = new java.util.Random(5);
        int ini = (int) (t0 * FS);
        int n = (int) (dur * FS);
        for (int i = 0; i < n && ini + i < b.length; i++) {
            double t = i / FS;
            b[ini + i] += (float) ((r.nextDouble() * 2 - 1) * amp * Math.exp(-caida * t));
        }
    }

    private static byte[] aBytes(float[] b, double volumenMaestro) {
        float pico = 0.0001f;
        for (float v : b) {
            pico = Math.max(pico, Math.abs(v));
        }
        double escala = (0.8 / pico) * volumenMaestro;
        byte[] out = new byte[b.length * 2];
        for (int i = 0; i < b.length; i++) {
            int s = (int) Math.max(-32768, Math.min(32767, b[i] * escala * 32767));
            out[2 * i] = (byte) (s & 0xFF);
            out[2 * i + 1] = (byte) ((s >> 8) & 0xFF);
        }
        return out;
    }
}
