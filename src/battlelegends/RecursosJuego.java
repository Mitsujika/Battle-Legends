package battlelegends;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import javax.imageio.ImageIO;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.UnsupportedAudioFileException;

/** Localiza los recursos tanto en el JAR como al ejecutar un archivo en NetBeans. */
public final class RecursosJuego {

    private static final String[] OBLIGATORIOS = {
        "battlelegends/escenarios/ruinas-industriales.png",
        "battlelegends/escenarios/ciudad-del-eclipse.png",
        "battlelegends/escenarios/nucleo-de-control.png",
        "battlelegends/historia/01-aquella-noche.png",
        "battlelegends/historia/02-respuestas.png",
        "battlelegends/historia/03-armero.png",
        "battlelegends/historia/04-netrunner.png",
        "battlelegends/historia/05-karma.png",
        "battlelegends/personajes/espadachin.png",
        "battlelegends/personajes/arquero.png"
    };

    private RecursosJuego() {
    }

    public static URL localizar(String ruta) {
        if (ruta == null || ruta.isBlank()) {
            return null;
        }
        String relativa = ruta.replace('\\', '/');
        while (relativa.startsWith("/")) {
            relativa = relativa.substring(1);
        }
        Path archivoRelativo = Paths.get(relativa).normalize();
        if (archivoRelativo.isAbsolute() || archivoRelativo.startsWith("..")) {
            return null;
        }

        URL recurso = RecursosJuego.class.getResource("/" + relativa);
        if (recurso != null) {
            return recurso;
        }

        Set<Path> bases = new LinkedHashSet<>();
        try {
            if (RecursosJuego.class.getProtectionDomain().getCodeSource() != null) {
                URL ubicacion = RecursosJuego.class.getProtectionDomain().getCodeSource().getLocation();
                if ("file".equals(ubicacion.getProtocol())) {
                    Path origen = Paths.get(ubicacion.toURI()).toAbsolutePath().normalize();
                    agregarBases(bases, Files.isDirectory(origen) ? origen : origen.getParent());
                }
            }
        } catch (URISyntaxException | SecurityException e) {
            // El classpath o la carpeta del proyecto siguen siendo alternativas válidas.
        }
        agregarBases(bases, Paths.get("").toAbsolutePath().normalize());

        for (Path base : bases) {
            URL encontrada = archivo(base.resolve(archivoRelativo));
            if (encontrada != null) {
                return encontrada;
            }
            if (relativa.startsWith("battlelegends/gifs/")) {
                encontrada = archivo(base.resolve("gifs").resolve(archivoRelativo.getFileName()));
                if (encontrada != null) {
                    return encontrada;
                }
            }
        }
        return null;
    }

    private static void agregarBases(Set<Path> bases, Path origen) {
        Path actual = origen;
        for (int nivel = 0; actual != null && nivel < 4; nivel++, actual = actual.getParent()) {
            bases.add(actual);
            bases.add(actual.resolve("src"));
        }
    }

    private static URL archivo(Path ruta) {
        if (Files.isRegularFile(ruta)) {
            try {
                return ruta.toUri().toURL();
            } catch (IOException e) {
                System.err.println("No se pudo abrir el recurso: " + ruta);
            }
        }
        return null;
    }

    public static BufferedImage cargarImagen(String ruta) {
        URL recurso = localizar(ruta);
        if (recurso != null) {
            try {
                return ImageIO.read(recurso);
            } catch (IOException e) {
                System.err.println("No se pudo leer la imagen " + ruta + ": " + e.getMessage());
            }
        }
        return null;
    }

    public static List<String> comprobarObligatorios() {
        List<String> faltantes = new ArrayList<>();
        for (String recurso : OBLIGATORIOS) {
            if (cargarImagen(recurso) == null) {
                faltantes.add(recurso);
            }
        }
        return faltantes;
    }

    /** Comprueba cabeceras sin abrir altavoces ni cargar las canciones en memoria. */
    public static List<String> comprobarAudios() {
        List<String> rutas = new ArrayList<>();
        for (EscenaHistoria escena : CatalogoEscenarios.crearHistoriaNarrada()) {
            rutas.add(escena.rutaAudio());
        }
        for (CatalogoMusica pista : CatalogoMusica.values()) rutas.add(pista.getRutaAudio());
        List<String> faltantes = new ArrayList<>();
        for (String ruta : rutas) {
            URL recurso = localizar(ruta);
            if (recurso == null) {
                faltantes.add(ruta);
                continue;
            }
            try (AudioInputStream audio = AudioSystem.getAudioInputStream(recurso)) {
                if (audio.getFrameLength() <= 0 || audio.getFormat().getSampleRate() <= 0) {
                    faltantes.add(ruta);
                }
            } catch (IOException | UnsupportedAudioFileException error) {
                faltantes.add(ruta);
            }
        }
        return faltantes;
    }
}
