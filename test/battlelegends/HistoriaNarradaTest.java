package battlelegends;

import battlelegends.audio.ReproductorAudio;
import java.awt.Component;
import java.awt.Container;
import java.awt.Graphics2D;
import java.awt.event.ActionEvent;
import java.awt.image.BufferedImage;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import javax.imageio.ImageIO;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;

/** Prueba la historia narrada sin depender de altavoces ni de una pantalla. */
public final class HistoriaNarradaTest {
    private static final String[] ARCHIVOS = {"01-aquella-noche", "02-respuestas", "03-armero",
        "04-netrunner", "05-karma", "06-epilogo"};
    private static final String[] TEXTOS = {"«Me arrebataron todo aquella noche.»",
        "Desde entonces, solo vivo para encontrar respuestas.",
        "Armero luchaba por poder, no por justicia.",
        "Netrunner conocía los secretos de nuestros enemigos.",
        "KarMa entró en nuestras mentes y cambió nuestro destino."};
    private static final Path SALIDA = Path.of("build/test-results/historia-narrada");
    private static int comprobaciones;

    public static void main(String[] args) throws Exception {
        comprobarRecursos();
        edt(TemaJuego::aplicar);
        Files.createDirectories(SALIDA);
        recorridoAutomatico();
        cambiosManualesYTeclado();
        erroresYReintento();
        cierreExternoYEscenaSinAudio();
        System.out.println("OK: " + comprobaciones + " comprobaciones de historia narrada: "
                + "seis audios PCM, cinco viñetas originales, avance natural único, cancelación, "
                + "repetición, volumen, errores, teclado y pantalla final completamente negra.");
    }

    private static void comprobarRecursos() throws Exception {
        EscenaHistoria[] escenas = CatalogoEscenarios.crearHistoriaNarrada();
        exigir(escenas.length == 6, "Cinco imágenes y un sexto acto negro");
        double duracionTotal = 0;
        for (int i = 0; i < escenas.length; i++) {
            EscenaHistoria escena = escenas[i];
            exigir(ruta(i).equals(escena.rutaAudio()), "Audio de acto " + (i + 1));
            exigir(escena.fondoNegro() == (i == 5), "Solo el sexto acto es negro");
            if (i < 5) exigir(TEXTOS[i].equals(escena.ilustracion().getNombre()), "Orden narrativo " + i);
            else exigir(escena.ilustracion().cargarImagen() == null, "El acto negro no necesita imagen");
            var url = HistoriaNarradaTest.class.getResource(escena.rutaAudio());
            exigir(url != null, "Audio empaquetado " + escena.rutaAudio());
            try (AudioInputStream audio = AudioSystem.getAudioInputStream(url)) {
                AudioFormat formato = audio.getFormat();
                exigir(AudioFormat.Encoding.PCM_SIGNED.equals(formato.getEncoding()), "PCM firmado " + i);
                exigir(formato.getSampleSizeInBits() == 16 && !formato.isBigEndian(), "PCM16 little-endian " + i);
                exigir(formato.getChannels() == 1 && formato.getFrameSize() == 2, "Narración mono " + i);
                exigir(formato.getSampleRate() == 44100f, "Frecuencia original 44.1 kHz " + i);
                exigir(audio.getFrameLength() > 0, "Narración no vacía " + i);
                long leidos = 0;
                byte[] bloque = new byte[8192];
                for (int n; (n = audio.read(bloque)) != -1;) leidos += n;
                exigir(leidos == audio.getFrameLength() * formato.getFrameSize(), "Audio completo " + i);
                duracionTotal += audio.getFrameLength() / (double) formato.getFrameRate();
            }
        }
        exigir(Math.abs(duracionTotal - 121.756735) < .001, "Se conserva la duración conjunta de los seis audios");
        int vinietas = 0;
        for (String linea : Files.readAllLines(Path.of("test/recursos-originales.sha256"), StandardCharsets.UTF_8)) {
            String[] partes = linea.split("\t", 2);
            if (partes.length != 2 || !partes[1].startsWith("battlelegends/historia/")) continue;
            try (var entrada = HistoriaNarradaTest.class.getResourceAsStream("/" + partes[1])) {
                exigir(entrada != null, "Viñeta empaquetada " + partes[1]);
                String sha = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(entrada.readAllBytes()));
                exigir(sha.equals(partes[0]), "Viñeta original sin modificaciones " + partes[1]);
                vinietas++;
            }
        }
        exigir(vinietas == 5, "Verificadas las cinco imágenes originales");
    }

    private static void recorridoAutomatico() throws Exception {
        Contexto c = contexto(37);
        edt(() -> {
            exigir(c.audio.tomas.isEmpty(), "Crear el panel no reproduce antes de mostrar la ventana");
            c.panel.iniciarNarracion();
            c.panel.iniciarNarracion();
            exigir(c.audio.tomas.size() == 1, "Inicio idempotente");
            exigir(c.panel.getIndiceActual() == 0, "La narración comienza en la primera imagen");
        });
        for (int i = 0; i < 6; i++) {
            final int acto = i;
            Toma toma = c.audio.ultima();
            edt(() -> {
                exigir(c.panel.getIndiceActual() == acto, "Acto automático " + (acto + 1));
                exigir(toma.ruta.equals(ruta(acto)), "Audio sincronizado con acto " + acto);
                exigir(toma.volumen == 37 && !toma.bucle, "Narración con volumen configurado y sin bucle");
                exigir(c.fin.get() == 0 && c.menu.get() == 0, "No termina antes del sexto audio");
                toma.inicio.run();
            });
            vaciarEventos();
            edt(() -> exigir(etiqueta(c.panel, "estado-audio-historia").getText().contains("Reproduciendo audio " + (acto + 1)),
                    "Se comunica el audio en reproducción " + acto));
            if (i == 5) comprobarNegro(c.panel, "final-automatico");
            edt(() -> { toma.fin.run(); toma.fin.run(); });
            vaciarEventos();
            edt(() -> {
                if (acto < 5) {
                    exigir(c.panel.getIndiceActual() == acto + 1, "Un fin natural avanza una escena");
                    exigir(c.audio.tomas.size() == acto + 2, "Un fin duplicado no salta audio");
                } else {
                    exigir(c.panel.isFinalizada() && c.fin.get() == 1, "El sexto audio completa la historia");
                    exigir(c.audio.cierres == 1 && c.audio.activa == null, "Se libera el reproductor al finalizar");
                }
            });
        }
        edt(() -> {
            c.panel.siguiente(); c.panel.anterior(); c.panel.volverAlMenu();
            c.panel.repetirNarracion(); c.panel.iniciarNarracion(); c.panel.liberarAudio();
            c.audio.ultima().fin.run();
        });
        vaciarEventos();
        edt(() -> exigir(c.fin.get() == 1 && c.menu.get() == 0 && c.audio.cierres == 1
                && c.audio.tomas.size() == 6, "Fin, cierre y callbacks tardíos son idempotentes"));
    }

    private static void cambiosManualesYTeclado() throws Exception {
        Contexto c = contexto(70);
        edt(c.panel::iniciarNarracion);
        Toma primera = c.audio.ultima();
        edt(() -> {
            // El fin ya está encolado cuando el usuario decide saltar la primera escena.
            primera.fin.run();
            tecla(c.panel, "RIGHT");
        });
        vaciarEventos();
        edt(() -> {
            exigir(c.panel.getIndiceActual() == 1 && c.audio.tomas.size() == 2, "Siguiente cancela el fin encolado");
            exigir(primera.cancelada, "La narración anterior se detiene al avanzar");
            exigir(c.audio.ultima().ruta.equals(ruta(1)), "La segunda imagen reproduce el segundo acto");
        });
        Toma segunda = c.audio.ultima();
        edt(() -> {
            c.volumen.set(-15);
            tecla(c.panel, "LEFT");
            segunda.fin.run();
        });
        vaciarEventos();
        edt(() -> {
            exigir(c.panel.getIndiceActual() == 0 && c.audio.tomas.size() == 3, "Anterior regresa y descarta el fin anterior");
            exigir(segunda.cancelada && c.audio.ultima().volumen == 0, "Anterior detiene audio y respeta silencio");
            c.panel.anterior();
            exigir(c.audio.tomas.size() == 3, "No retrocede ni reinicia antes de la primera escena");
        });
        Toma antesDeRepetir = c.audio.ultima();
        edt(() -> {
            c.volumen.set(150);
            c.panel.repetirNarracion();
            antesDeRepetir.fin.run();
        });
        vaciarEventos();
        edt(() -> {
            exigir(c.panel.getIndiceActual() == 0 && c.audio.tomas.size() == 4, "Repetir no avanza la imagen");
            exigir(antesDeRepetir.cancelada && c.audio.ultima().ruta.equals(ruta(0)), "Repetir cancela y vuelve al audio actual");
            exigir(c.audio.ultima().volumen == 100, "Volumen acotado a 100");
            for (int i = 0; i < 5; i++) c.panel.siguiente();
            exigir(c.panel.getIndiceActual() == 5 && c.audio.ultima().ruta.equals(ruta(5)), "Navegación manual llega al acto negro");
        });
        comprobarNegro(c.panel, "final-manual");
        Toma negro = c.audio.ultima();
        edt(() -> {
            tecla(c.panel, "LEFT");
            negro.fin.run();
        });
        vaciarEventos();
        edt(() -> {
            exigir(c.panel.getIndiceActual() == 4 && negro.cancelada, "La flecha izquierda funciona en la pantalla negra");
            exigir(c.audio.ultima().ruta.equals(ruta(4)), "Regresa al audio de KarMa");
            exigir(hayBotonVisible(c.panel), "Al regresar reaparecen los controles de la imagen");
            c.panel.siguiente();
        });
        Toma ultimo = c.audio.ultima();
        edt(() -> {
            tecla(c.panel, "ESCAPE");
            ultimo.fin.run();
            c.panel.volverAlMenu();
        });
        vaciarEventos();
        edt(() -> exigir(c.menu.get() == 1 && c.fin.get() == 0 && !c.panel.isFinalizada()
                && c.audio.cierres == 1 && ultimo.cancelada, "Escape desde negro vuelve al menú y cancela el audio sin completar"));
    }

    private static void erroresYReintento() throws Exception {
        Contexto c = contexto(45);
        edt(c.panel::iniciarNarracion);
        Toma fallida = c.audio.ultima();
        edt(() -> fallida.error.accept("Dispositivo de prueba no disponible"));
        vaciarEventos();
        edt(() -> {
            exigir(c.panel.getIndiceActual() == 0 && c.audio.tomas.size() == 1, "Un error no salta la narración");
            exigir(etiqueta(c.panel, "estado-audio-historia").getText().contains("No se pudo reproducir"), "Error visible y recuperable");
            fallida.fin.run();
        });
        vaciarEventos();
        edt(() -> {
            exigir(c.panel.getIndiceActual() == 0, "El fin posterior de un audio fallido no avanza");
            c.panel.repetirNarracion();
            c.audio.ultima().inicio.run();
            fallida.error.accept("Error tardío que no debe sustituir el estado actual");
        });
        vaciarEventos();
        edt(() -> {
            exigir(c.audio.tomas.size() == 2 && c.panel.getIndiceActual() == 0, "Reintento conserva la imagen");
            exigir(etiqueta(c.panel, "estado-audio-historia").getText().contains("Reproduciendo audio 1"), "Ignora un error obsoleto tras repetir");
            c.audio.ultima().fin.run();
        });
        vaciarEventos();
        edt(() -> {
            exigir(c.panel.getIndiceActual() == 1, "Un reintento completado continúa la historia");
            for (int i = 1; i < 5; i++) c.panel.siguiente();
            c.audio.ultima().error.accept("Error de prueba en sexto acto");
        });
        vaciarEventos();
        comprobarNegro(c.panel, "final-con-error");
        edt(() -> tecla(c.panel, "ESCAPE"));
    }

    private static void cierreExternoYEscenaSinAudio() throws Exception {
        Contexto c = contexto(80);
        edt(c.panel::iniciarNarracion);
        Toma pendiente = c.audio.ultima();
        edt(() -> {
            c.panel.liberarAudio(); c.panel.liberarAudio();
            pendiente.fin.run(); pendiente.inicio.run();
            pendiente.error.accept("Error después de cerrar");
            c.panel.iniciarNarracion(); c.panel.repetirNarracion();
        });
        vaciarEventos();
        edt(() -> exigir(c.audio.cierres == 1 && c.audio.tomas.size() == 1 && pendiente.cancelada
                && c.panel.getIndiceActual() == 0 && c.fin.get() == 0,
                "Liberar al cerrar descarta callbacks y no reinicia sonido"));

        AudioFalso sinAudio = new AudioFalso();
        AtomicInteger fin = new AtomicInteger();
        AtomicReference<PanelHistoria> referencia = new AtomicReference<>();
        edt(() -> {
            EscenaHistoria[] manual = {new EscenaHistoria(new Escenario("Escena manual", ""), null, true)};
            PanelHistoria panel = new PanelHistoria(manual, sinAudio, () -> 25, fin::incrementAndGet, () -> {});
            referencia.set(panel);
            panel.iniciarNarracion();
        });
        vaciarEventos();
        edt(() -> {
            PanelHistoria panel = referencia.get();
            exigir(sinAudio.tomas.isEmpty() && !panel.isFinalizada(), "Una escena sin audio espera navegación manual");
            tecla(panel, "RIGHT");
            exigir(fin.get() == 1 && panel.isFinalizada() && sinAudio.cierres == 1, "La navegación manual sigue disponible sin audio");
        });
    }

    private static Contexto contexto(int volumen) throws Exception {
        AtomicReference<Contexto> referencia = new AtomicReference<>();
        edt(() -> {
            AudioFalso audio = new AudioFalso();
            AtomicInteger nivel = new AtomicInteger(volumen), fin = new AtomicInteger(), menu = new AtomicInteger();
            PanelHistoria panel = new PanelHistoria(CatalogoEscenarios.crearHistoriaNarrada(), audio, nivel::get,
                    fin::incrementAndGet, menu::incrementAndGet);
            referencia.set(new Contexto(panel, audio, nivel, fin, menu));
        });
        return referencia.get();
    }

    private static void comprobarNegro(PanelHistoria panel, String nombre) throws Exception {
        edt(() -> {
            for (int[] tamano : new int[][] {{1200, 775}, {800, 500}, {480, 320}}) {
                panel.setSize(tamano[0], tamano[1]);
                disponer(panel);
                exigir(!hayBotonVisible(panel), "El acto negro oculta todos los botones");
                BufferedImage imagen = new BufferedImage(tamano[0], tamano[1], BufferedImage.TYPE_INT_RGB);
                Graphics2D g = imagen.createGraphics();
                try { panel.printAll(g); } finally { g.dispose(); }
                int[] pixeles = imagen.getRGB(0, 0, imagen.getWidth(), imagen.getHeight(), null, 0, imagen.getWidth());
                exigir(Arrays.stream(pixeles).allMatch(pixel -> (pixel & 0x00ffffff) == 0),
                        "Pantalla totalmente negra, sin texto ni cabecera, a " + tamano[0] + "x" + tamano[1]);
                try {
                    ImageIO.write(imagen, "png", SALIDA.resolve(nombre + "-" + tamano[0] + ".png").toFile());
                } catch (java.io.IOException e) { throw new AssertionError(e); }
            }
        });
    }

    private static void disponer(Container padre) {
        padre.doLayout();
        for (Component hijo : padre.getComponents()) if (hijo instanceof Container contenedor) disponer(contenedor);
    }

    private static boolean hayBotonVisible(Container padre) {
        for (Component hijo : padre.getComponents()) {
            if (!hijo.isVisible()) continue;
            if (hijo instanceof JButton) return true;
            if (hijo instanceof Container contenedor && hayBotonVisible(contenedor)) return true;
        }
        return false;
    }

    private static JLabel etiqueta(Container padre, String nombre) {
        for (Component hijo : padre.getComponents()) {
            if (nombre.equals(hijo.getName()) && hijo instanceof JLabel etiqueta) return etiqueta;
            if (hijo instanceof Container contenedor) {
                JLabel encontrada = etiqueta(contenedor, nombre);
                if (encontrada != null) return encontrada;
            }
        }
        return null;
    }

    private static void tecla(PanelHistoria panel, String nombre) {
        Object llave = panel.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).get(KeyStroke.getKeyStroke(nombre));
        exigir(llave != null && panel.getActionMap().get(llave) != null, "Tecla registrada: " + nombre);
        panel.getActionMap().get(llave).actionPerformed(new ActionEvent(panel, ActionEvent.ACTION_PERFORMED, nombre));
    }

    private static String ruta(int indice) { return "/battlelegends/historia/audio/" + ARCHIVOS[indice] + ".wav"; }
    private static void edt(Runnable accion) throws Exception { SwingUtilities.invokeAndWait(accion); }
    private static void vaciarEventos() throws Exception { edt(() -> {}); edt(() -> {}); }
    private static void exigir(boolean condicion, String mensaje) {
        comprobaciones++;
        if (!condicion) throw new AssertionError(mensaje);
    }

    private record Contexto(PanelHistoria panel, AudioFalso audio, AtomicInteger volumen,
                            AtomicInteger fin, AtomicInteger menu) {}

    private static final class Toma {
        final String ruta;
        final int volumen;
        final boolean bucle;
        final Runnable inicio, fin;
        final Consumer<String> error;
        boolean cancelada;
        Toma(String ruta, int volumen, boolean bucle, Runnable inicio, Runnable fin, Consumer<String> error) {
            this.ruta = ruta; this.volumen = volumen; this.bucle = bucle;
            this.inicio = inicio; this.fin = fin; this.error = error;
        }
    }

    private static final class AudioFalso implements ReproductorAudio {
        final List<Toma> tomas = new ArrayList<>();
        Toma activa;
        int cierres;
        @Override public void reproducir(String ruta, int volumen, boolean bucle,
                Runnable inicio, Runnable fin, Consumer<String> error) {
            exigir(SwingUtilities.isEventDispatchThread(), "El panel solicita audio desde Swing");
            exigir(cierres == 0 && activa == null, "No se superponen narraciones ni se reproduce después del cierre");
            activa = new Toma(ruta, volumen, bucle, inicio, fin, error);
            tomas.add(activa);
        }
        @Override public void detener() {
            if (activa != null) activa.cancelada = true;
            activa = null;
        }
        @Override public void close() { cierres++; detener(); }
        Toma ultima() { return tomas.get(tomas.size() - 1); }
    }
}
