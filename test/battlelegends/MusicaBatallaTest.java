package battlelegends;

import battlelegends.audio.ReproductorAudio;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.swing.SwingUtilities;

/** Revisa selección, bucle y cierre sin depender de altavoces ni mezcladores del equipo. */
public final class MusicaBatallaTest {
    private static int checks;

    private static void comprobar(boolean condicion, String mensaje) {
        checks++;
        if (!condicion) throw new AssertionError(mensaje);
    }

    private static final class AudioFalso implements ReproductorAudio {
        int inicios;
        int cierres;
        int detenciones;
        int volumen;
        String ruta;
        boolean bucle;
        boolean activo;
        boolean fallar;
        Runnable fin;
        Consumer<String> error;

        @Override
        public void reproducir(String ruta, int volumen, boolean enBucle, Runnable alIniciar,
                Runnable alTerminar, Consumer<String> alError) {
            inicios++;
            this.ruta = ruta;
            this.volumen = volumen;
            this.bucle = enBucle;
            this.fin = alTerminar;
            this.error = alError;
            if (fallar) throw new IllegalStateException("Dispositivo ocupado");
            activo = true;
            alIniciar.run();
        }

        @Override
        public void detener() {
            detenciones++;
            activo = false;
        }

        @Override
        public void close() {
            cierres++;
            activo = false;
        }
    }

    private static void comprobarCiclo() {
        Escenario[] escenarios = CatalogoEscenarios.crearEscenarios();
        CatalogoMusica[] pistas = CatalogoMusica.values();
        List<String> avisos = new ArrayList<>();
        for (int i = 0; i < escenarios.length; i++) {
            AudioFalso audio = new AudioFalso();
            MusicaBatalla sesion = new MusicaBatalla(audio, escenarios[i], 37, avisos::add);
            comprobar(audio.inicios == 0, "No suena antes de abrir la batalla");
            sesion.iniciar();
            comprobar(audio.inicios == 1 && audio.activo, "La ventana inicia una pista");
            comprobar(pistas[i].getRutaAudio().equals(audio.ruta), "La pista corresponde al escenario");
            comprobar(audio.volumen == 37, "Respeta el volumen de la sesión");
            comprobar(audio.bucle, "La música de combate se repite en bucle");
            sesion.iniciar();
            comprobar(audio.inicios == 1, "Eventos repetidos no superponen ni reinician la pista");
            audio.fin.run();
            comprobar(audio.activo && audio.cierres == 0 && audio.detenciones == 0,
                    "Un callback de fin no cierra el combate ni cambia de pista");
            audio.error.accept("Aviso de audio");
            comprobar(avisos.remove(0).equals("Aviso de audio"), "El aviso es no modal e independiente del combate");
            sesion.close();
            comprobar(!audio.activo && audio.cierres == 1, "Cerrar la ventana libera el reproductor");
            sesion.close();
            sesion.iniciar();
            audio.error.accept("Aviso tardío");
            comprobar(audio.cierres == 1 && audio.inicios == 1 && avisos.isEmpty(),
                    "windowClosed y finally son idempotentes y descartan avisos tardíos");
        }

        AudioFalso sinAbrir = new AudioFalso();
        MusicaBatalla cancelada = new MusicaBatalla(sinAbrir, escenarios[0], 70, avisos::add);
        cancelada.close();
        cancelada.iniciar();
        comprobar(sinAbrir.inicios == 0 && sinAbrir.cierres == 1,
                "Cerrar antes de windowOpened impide iniciar una pista pendiente");

        AudioFalso error = new AudioFalso();
        error.fallar = true;
        MusicaBatalla sinDispositivo = new MusicaBatalla(error, escenarios[0], 70, avisos::add);
        sinDispositivo.iniciar();
        comprobar(avisos.size() == 1 && avisos.get(0).contains("Dispositivo ocupado"),
                "Un fallo de inicio se comunica sin propagarlo al combate");
        sinDispositivo.close();
        comprobar(error.cierres == 1, "También se libera una sesión que no logró reproducir");

        for (int volumen : new int[] {-1, 0, 100, 101}) {
            AudioFalso audio = new AudioFalso();
            try (MusicaBatalla sesion = new MusicaBatalla(audio, escenarios[0], volumen, avisos::add)) {
                sesion.iniciar();
                comprobar(audio.volumen == Math.max(0, Math.min(100, volumen)),
                        "Se preserva silencio y se limita el volumen al rango admitido");
            }
        }

        comprobar(CatalogoMusica.paraEscenario(new Escenario("  NUCLEO DE CONTROL  ", ""))
                .orElseThrow() == CatalogoMusica.NUCLEO_DE_CONTROL,
                "El catálogo tolera variación de mayúsculas y tilde");
        for (Escenario escenario : new Escenario[] {null, new Escenario(null, ""),
                new Escenario("Escenario nuevo", "")}) {
            AudioFalso audio = new AudioFalso();
            try (MusicaBatalla sesion = new MusicaBatalla(audio, escenario, 70, avisos::add)) {
                sesion.iniciar();
                comprobar(audio.inicios == 0, "Un escenario sin asignación no toma música arbitraria");
            }
            comprobar(audio.cierres == 1, "Se cierra el motor aunque el escenario no tenga música");
        }
    }

    private static void comprobarWav() throws Exception {
        long[] tramasEsperadas = {9275904L, 9792000L, 9506304L};
        CatalogoMusica[] pistas = CatalogoMusica.values();
        for (int i = 0; i < pistas.length; i++) {
            URL recurso = MusicaBatallaTest.class.getResource(pistas[i].getRutaAudio());
            comprobar(recurso != null, "La música se incluye como recurso del classpath/JAR");
            try (AudioInputStream entrada = AudioSystem.getAudioInputStream(recurso)) {
                AudioFormat formato = entrada.getFormat();
                comprobar(formato.getEncoding() == AudioFormat.Encoding.PCM_SIGNED,
                        "Java Sound reconoce audio PCM signed");
                comprobar(formato.getSampleSizeInBits() == 16 && !formato.isBigEndian(),
                        "El WAV usa PCM16 little endian");
                comprobar(formato.getChannels() == 2 && formato.getSampleRate() == 48000,
                        "Se conservan estéreo y 48 kHz de la fuente");
                comprobar(entrada.getFrameLength() == tramasEsperadas[i],
                        "Se conserva la duración exacta de cada pista");
            }
        }
    }

    public static void main(String[] args) throws Exception {
        SwingUtilities.invokeAndWait(MusicaBatallaTest::comprobarCiclo);
        comprobarWav();
        System.out.println("OK: " + checks + " comprobaciones de música, recursos y ciclo de batalla.");
    }
}
