import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.List;
import java.util.jar.Attributes;
import java.util.jar.JarEntry;
import java.util.jar.JarOutputStream;
import java.util.jar.Manifest;
import javax.tools.ToolProvider;

/** Compilacion offline de Scala y Java. Ejecutar desde la raiz con JDK 21. */
public final class ConstruirProyecto {
    private static final Path RAIZ = Path.of("").toAbsolutePath().normalize();
    private static final String SCALA = "2.13.18";
    private static final String H2 = "2.5.252";
    private static final Path CLASES_SCALA = Path.of("build/scala-classes");
    private static final List<Path> RUNTIME = List.of(
            Path.of("lib/scala-library-" + SCALA + ".jar"),
            Path.of("lib/h2-" + H2 + ".jar"));

    public static void main(String[] args) throws Exception {
        if (Runtime.version().feature() < 21 || ToolProvider.getSystemJavaCompiler() == null) {
            throw new IllegalStateException("Usa un JDK 21 o posterior para compilar. Para jugar basta Java 21.");
        }
        if (!Files.isRegularFile(Path.of("src/battlelegends/BattleLegends.java"))) {
            throw new IllegalStateException("Ejecuta construir/probar desde la carpeta completa del proyecto.");
        }
        List<String> opciones = Arrays.asList(args);
        if (opciones.stream().anyMatch(a -> !List.of("--test", "--scala-only", "--netbeans").contains(a))
                || opciones.contains("--netbeans") && opciones.size() > 1
                || opciones.contains("--scala-only") && opciones.size() > 1) {
            throw new IllegalArgumentException("Opciones: --test, --scala-only o --netbeans (una sola opcion).");
        }
        verificarDependencias();
        boolean netbeans = opciones.contains("--netbeans");
        Path clases = Path.of(netbeans ? "build/classes" : "build/standalone-classes");
        // Run File tambien debe compilar componentes referidos solo por Reflection.
        // Limpiar evita mezclar clases antiguas aunque sean mas recientes que el ZIP.
        if (!opciones.contains("--scala-only")) limpiar(clases);
        compilarScala();
        if (opciones.contains("--scala-only")) return;
        List<Path> classpathCompilacion = new ArrayList<>(RUNTIME);
        classpathCompilacion.addFirst(CLASES_SCALA);
        compilarJava(Path.of("src"), clases, classpath(classpathCompilacion));
        // El modulo propio se incluye como clases, no como un JAR mutable en lib/.
        copiarRecursos(CLASES_SCALA, clases);
        copiarRecursos(Path.of("src"), clases);
        copiarRecursos(Path.of("gifs"), clases.resolve("battlelegends/gifs"));
        if (netbeans) {
            System.out.println("NetBeans: proyecto completo compilado en build/classes (Java, Scala y recursos).");
            return;
        }
        crearJar(clases, Path.of("ejecutable/BattleLegends.jar"), true);
        for (Path biblioteca : RUNTIME) {
            Path destino = Path.of("ejecutable/lib").resolve(biblioteca.getFileName());
            Files.createDirectories(destino.getParent());
            copiarSiCambio(biblioteca, destino);
        }
        copiarRecursos(Path.of("lib/licencias"), Path.of("ejecutable/lib/licencias"));
        copiarSiCambio(Path.of("lib/TERCEROS.txt"), Path.of("ejecutable/lib/TERCEROS.txt"));
        System.out.println("Compilado: ejecutable/BattleLegends.jar (Java + Scala + JDBC, sin descargas).");
        if (opciones.contains("--test")) probar();
    }

    private static void verificarDependencias() throws Exception {
        Path sumas = Path.of("lib/SHA256SUMS");
        if (!Files.isRegularFile(sumas)) throw new IOException("Falta lib/SHA256SUMS.");
        for (String linea : Files.readAllLines(sumas, StandardCharsets.UTF_8)) {
            if (linea.isBlank() || linea.startsWith("#")) continue;
            String[] partes = linea.trim().split("\\s+", 2);
            if (partes.length != 2) throw new IOException("Entrada SHA256 invalida: " + linea);
            Path archivo = Path.of(partes[1]);
            if (!Files.isRegularFile(archivo)) throw new IOException("Falta " + archivo + ". Extrae el ZIP completo.");
            String actual = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(Files.readAllBytes(archivo)));
            if (!actual.equalsIgnoreCase(partes[0])) throw new IOException("SHA256 no coincide: " + archivo);
        }
    }

    private static void compilarScala() throws Exception {
        Path clases = CLASES_SCALA;
        limpiar(clases);
        List<Path> fuentes = fuentes(Path.of("src-scala"), ".scala");
        if (fuentes.isEmpty()) throw new IOException("No hay fuentes Scala en src-scala.");
        List<Path> compilador = List.of(
                Path.of("tools/scala/scala-compiler-" + SCALA + ".jar"),
                Path.of("tools/scala/scala-reflect-" + SCALA + ".jar"),
                Path.of("lib/scala-library-" + SCALA + ".jar"));
        List<String> comando = new ArrayList<>(List.of(java(), "-cp", classpath(compilador),
                "scala.tools.nsc.Main", "-encoding", "UTF-8", "-release:21", "-deprecation", "-feature",
                "-classpath", "lib/scala-library-" + SCALA + ".jar", "-d", clases.toString()));
        fuentes.forEach(p -> comando.add(p.toString()));
        ejecutar(comando);
        System.out.println("Scala compilado: build/scala-classes (sin reemplazar bibliotecas de NetBeans).");
    }

    private static void compilarJava(Path origen, Path destino, String cp) throws Exception {
        List<Path> archivos = fuentes(origen, ".java");
        if (archivos.isEmpty()) throw new IOException("No hay fuentes Java en " + origen);
        Files.createDirectories(destino);
        List<String> parametros = new ArrayList<>();
        if (Files.isRegularFile(Path.of(System.getProperty("java.home"), "lib", "ct.sym"))) {
            parametros.addAll(List.of("--release", "21"));
        } else if (Runtime.version().feature() == 21) {
            // Algunas distribuciones incluyen jdk.compiler pero omiten ct.sym.
            // En Java 21 las API del host ya son las API de destino.
            parametros.addAll(List.of("-source", "21", "-target", "21"));
        } else {
            throw new IOException("Este JDK no incluye lib/ct.sym. Usa un JDK completo para compilar hacia Java 21.");
        }
        parametros.addAll(List.of("-g", "-encoding", "UTF-8", "-classpath", cp, "-d", destino.toString()));
        archivos.forEach(p -> parametros.add(p.toString()));
        int resultado = ToolProvider.getSystemJavaCompiler().run(null, System.out, System.err,
                parametros.toArray(String[]::new));
        if (resultado != 0) throw new IOException("Fallo la compilacion de " + origen + ". Revisa el error anterior.");
    }

    private static void probar() throws Exception {
        Path destino = Path.of("build/test-classes");
        limpiar(destino);
        List<Path> cp = new ArrayList<>();
        cp.add(Path.of("ejecutable/BattleLegends.jar"));
        RUNTIME.forEach(p -> cp.add(Path.of("ejecutable/lib").resolve(p.getFileName())));
        compilarJava(Path.of("test"), destino, classpath(cp));
        cp.addFirst(destino);
        Path datos = Files.createTempDirectory("battlelegends-pruebas-");
        try {
            ejecutar(List.of(java(), "-Djava.awt.headless=true", "-Dbattlelegends.datos=" + datos,
                    "-cp", classpath(cp), "battlelegends.PruebasProyecto"));
            System.out.println("Pruebas completas. No se han usado los datos personales del jugador.");
        } finally {
            borrarArbol(datos);
        }
    }

    private static List<Path> fuentes(Path directorio, String extension) throws IOException {
        if (!Files.isDirectory(directorio)) return List.of();
        try (var paths = Files.walk(directorio)) {
            return paths.filter(Files::isRegularFile).filter(p -> p.toString().endsWith(extension)).sorted().toList();
        }
    }

    private static void copiarRecursos(Path origen, Path destino) throws IOException {
        if (!Files.isDirectory(origen)) return;
        try (var paths = Files.walk(origen)) {
            for (Path p : paths.filter(Files::isRegularFile).toList()) {
                if (p.toString().endsWith(".java") || p.toString().endsWith(".form")) continue;
                Path copia = destino.resolve(origen.relativize(p));
                Files.createDirectories(copia.getParent());
                copiarSiCambio(p, copia);
            }
        }
    }

    private static void crearJar(Path clases, Path archivo, boolean aplicacion) throws IOException {
        Files.createDirectories(archivo.getParent());
        Manifest manifest = new Manifest();
        manifest.getMainAttributes().put(Attributes.Name.MANIFEST_VERSION, "1.0");
        if (aplicacion) {
            manifest.getMainAttributes().put(Attributes.Name.MAIN_CLASS, "battlelegends.BattleLegends");
            manifest.getMainAttributes().put(Attributes.Name.CLASS_PATH,
                    String.join(" ", RUNTIME.stream().map(p -> "lib/" + p.getFileName()).toList()));
        }
        Path temporal = Files.createTempFile(archivo.toAbsolutePath().getParent(),
                archivo.getFileName().toString() + ".", ".tmp");
        try {
            try (JarOutputStream jar = new JarOutputStream(Files.newOutputStream(temporal));
                    var paths = Files.walk(clases)) {
                JarEntry cabecera = new JarEntry("META-INF/MANIFEST.MF");
                cabecera.setTime(0L);
                jar.putNextEntry(cabecera);
                manifest.write(jar);
                jar.closeEntry();
                for (Path p : paths.filter(Files::isRegularFile).sorted().toList()) {
                    String nombre = clases.relativize(p).toString().replace(File.separatorChar, '/');
                    if (nombre.equalsIgnoreCase("META-INF/MANIFEST.MF")) continue;
                    JarEntry entrada = new JarEntry(nombre);
                    entrada.setTime(0L);
                    jar.putNextEntry(entrada);
                    Files.copy(p, jar);
                    jar.closeEntry();
                }
            }
            if (Files.isRegularFile(archivo) && Files.mismatch(temporal, archivo) == -1) {
                return; // Un ejecutable identico puede estar abierto sin impedir otra compilacion.
            }
            try {
                Files.move(temporal, archivo, StandardCopyOption.REPLACE_EXISTING);
            } catch (IOException error) {
                throw new IOException("No se pudo actualizar " + archivo
                        + ". Cierra la ventana del juego si estas ejecutando ese JAR y vuelve a compilar."
                        + " No es necesario cerrar NetBeans.", error);
            }
        } finally {
            Files.deleteIfExists(temporal);
        }
    }

    /** Evita intentar escribir una biblioteca que Windows puede tener abierta para lectura. */
    private static void copiarSiCambio(Path origen, Path destino) throws IOException {
        if (Files.isRegularFile(destino) && Files.mismatch(origen, destino) == -1) return;
        Files.copy(origen, destino, StandardCopyOption.REPLACE_EXISTING);
    }

    private static String classpath(List<Path> paths) {
        return String.join(File.pathSeparator, paths.stream().map(Path::toString).toList());
    }

    private static String java() {
        String nombre = System.getProperty("os.name").toLowerCase().contains("win") ? "java.exe" : "java";
        return Path.of(System.getProperty("java.home"), "bin", nombre).toString();
    }

    private static void ejecutar(List<String> comando) throws Exception {
        int estado = new ProcessBuilder(comando).directory(RAIZ.toFile()).inheritIO().start().waitFor();
        if (estado != 0) throw new IOException("El proceso termino con codigo " + estado + ": " + comando.get(0));
    }

    private static void limpiar(Path path) throws IOException {
        if (!path.toAbsolutePath().normalize().startsWith(RAIZ.resolve("build"))) {
            throw new IOException("Solo se limpian directorios generados dentro de build.");
        }
        borrarArbol(path);
        Files.createDirectories(path);
    }

    private static void borrarArbol(Path path) throws IOException {
        if (!Files.exists(path)) return;
        try (var paths = Files.walk(path)) {
            for (Path p : paths.sorted(Comparator.reverseOrder()).toList()) Files.delete(p);
        }
    }
}
