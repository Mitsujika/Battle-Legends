import java.io.IOException;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.OpenOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.nio.file.attribute.FileTime;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Properties;
import java.util.Set;
import java.util.jar.Attributes;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import java.util.jar.JarOutputStream;
import java.util.jar.Manifest;

/** Regresión aislada de Run File, Reflection y bloqueos de JAR; ejecutar con JDK 21. */
public final class VerificarCompilacion {
    private static final Path RAIZ = Path.of("").toAbsolutePath().normalize();
    private static final boolean WINDOWS = System.getProperty("os.name")
            .toLowerCase(Locale.ROOT).startsWith("windows");
    private static final String LEGACY = "battlelegends-reglas-scala.jar";
    private static final String SCALA_LIBRARY = "scala-library-2.13.18.jar";
    private static int comprobaciones;

    public static void main(String[] args) throws Exception {
        long inicio = System.nanoTime();
        if (!Files.isRegularFile(RAIZ.resolve("tools/ConstruirProyecto.java"))) {
            throw new IllegalStateException("Ejecuta esta prueba desde la carpeta completa del proyecto.");
        }
        verificarConfiguracion();
        Path temporal = Files.createTempDirectory("Battle Legends bloqueo Windows (1) ");
        try {
            prepararFixture(temporal);
            Path antiguo = temporal.resolve("lib").resolve(LEGACY);
            crearSentinela(antiguo);
            byte[] hash = sha256(antiguo);
            FileTime fecha = Files.getLastModifiedTime(antiguo);
            Path fuente = temporal.resolve("src-scala/battlelegends/scala/ReglasLogrosScala.scala");
            Path fuenteAntigua = fuente.resolveSibling("ClaseAntigua.scala");
            Files.writeString(fuente, fuente("uno"), StandardCharsets.UTF_8);
            Files.writeString(fuenteAntigua,
                    "package battlelegends.scala\nfinal class ClaseAntigua\n", StandardCharsets.UTF_8);

            // NetBeans puede mantener abierto un JAR que perteneció al classpath anterior.
            // Windows usa opciones que deniegan expresamente reemplazar y escribir ese archivo.
            try (JarFile lector = new JarFile(antiguo.toFile());
                    FileChannel bloqueo = abrirSentinela(antiguo)) {
                comprobar(lector.getJarEntry("sentinela.txt") != null, "Se mantiene abierto el JAR anterior.");
                if (WINDOWS) comprobarBloqueoNativo(antiguo);
                else System.out.println("Este host no es Windows: se verifica archivo abierto y sentinela, no un bloqueo nativo de Windows.");

                compilar(temporal, "Primera compilación con JAR antiguo abierto");
                comprobar("uno".equals(version(temporal)), "Se carga el bytecode recién compilado desde un directorio.");
                comprobar(Files.isRegularFile(temporal.resolve("build/scala-classes/battlelegends/scala/ClaseAntigua.class")),
                        "La clase Scala adicional se generó.");
                comprobarSentinela(antiguo, hash, fecha);

                Files.writeString(fuente, fuente("dos"), StandardCharsets.UTF_8);
                Files.delete(fuenteAntigua);
                compilar(temporal, "Cambio de fuente y eliminación de una clase Scala");
                comprobar("dos".equals(version(temporal)), "La modificación de Scala se usa realmente.");
                comprobar(!Files.exists(temporal.resolve("build/scala-classes/battlelegends/scala/ClaseAntigua.class")),
                        "No quedan clases Scala obsoletas.");
                comprobarSentinela(antiguo, hash, fecha);

                compilar(temporal, "Repetición de Ejecutar archivo sin cambios");
                comprobar("dos".equals(version(temporal)), "Una compilación repetida conserva la fuente vigente.");
                comprobarSentinela(antiguo, hash, fecha);

                Files.writeString(fuente,
                        "package battlelegends.scala\nfinal class ReglasLogrosScala { def version(): String = }\n",
                        StandardCharsets.UTF_8);
                Proceso fallo = ejecutar(temporal);
                comprobar(fallo.codigo() != 0, "Un error Scala detiene la compilación.");
                comprobar(fallo.salida().contains(".scala") && fallo.salida().toLowerCase(Locale.ROOT).contains("error"),
                        "El fallo corresponde al fuente Scala inválido, no a un error distinto.");
                comprobar(!Files.exists(temporal.resolve("build/scala-classes/battlelegends/scala/ReglasLogrosScala.class")),
                        "Un error de compilación no deja disponible la clase Scala anterior.");
                comprobarSentinela(antiguo, hash, fecha);

                Files.writeString(fuente, fuente("dos"), StandardCharsets.UTF_8);
                verificarDistribucion(temporal);
                verificarNetBeans(temporal);
                comprobarSentinela(antiguo, hash, fecha);
            }
        } finally {
            try (var rutas = Files.walk(temporal)) {
                for (Path ruta : rutas.sorted(Comparator.reverseOrder()).toList()) Files.deleteIfExists(ruta);
            }
        }
        double segundos = (System.nanoTime() - inicio) / 1_000_000_000.0;
        System.out.printf(Locale.ROOT,
                "OK: %d comprobaciones de compilación, JAR anterior intacto, fuentes actuales y limpieza de clases (%.1f s).%n",
                comprobaciones, segundos);
    }

    private static void verificarConfiguracion() throws IOException {
        Properties propiedades = new Properties();
        try (var lector = Files.newBufferedReader(RAIZ.resolve("nbproject/project.properties"), StandardCharsets.UTF_8)) {
            propiedades.load(lector);
        }
        comprobar("false".equals(propiedades.getProperty("compile.on.save")),
                "Compile on Save debe desactivarse para ejecutar los hooks del proyecto mixto.");
        for (String nombre : propiedades.stringPropertyNames()) {
            if (nombre.contains("classpath")) {
                comprobar(!propiedades.getProperty(nombre).contains(LEGACY),
                        "El JAR generado anterior no pertenece a " + nombre + ".");
            }
        }
        try (var entrada = Files.newInputStream(RAIZ.resolve("manifest.mf"))) {
            String cp = new Manifest(entrada).getMainAttributes().getValue(Attributes.Name.CLASS_PATH);
            comprobar(cp == null || !cp.contains(LEGACY), "El manifiesto no depende del JAR generado anterior.");
        }
    }

    private static void prepararFixture(Path destino) throws IOException {
        copiar(RAIZ.resolve("tools/ConstruirProyecto.java"), destino.resolve("tools/ConstruirProyecto.java"));
        copiar(RAIZ.resolve("lib/SHA256SUMS"), destino.resolve("lib/SHA256SUMS"));
        copiar(RAIZ.resolve("lib/TERCEROS.txt"), destino.resolve("lib/TERCEROS.txt"));
        for (String linea : Files.readAllLines(RAIZ.resolve("lib/SHA256SUMS"), StandardCharsets.UTF_8)) {
            if (linea.isBlank() || linea.startsWith("#")) continue;
            String[] partes = linea.trim().split("\\s+", 2);
            if (partes.length != 2) throw new IOException("Manifiesto de dependencias inválido.");
            Path relativo = Path.of(partes[1]).normalize();
            if (relativo.isAbsolute() || relativo.startsWith("..")) throw new IOException("Ruta de dependencia fuera del proyecto.");
            copiar(RAIZ.resolve(relativo), destino.resolve(relativo));
        }
        Path principal = destino.resolve("src/battlelegends/BattleLegends.java");
        Files.createDirectories(principal.getParent());
        Files.writeString(principal, "package battlelegends; public final class BattleLegends {\n"
                + "  public static void main(String[] args) {\n"
                + "    System.out.println(new battlelegends.scala.ReglasLogrosScala().version());\n"
                + "  }\n}\n", StandardCharsets.UTF_8);
        Files.createDirectories(destino.resolve("src-scala/battlelegends/scala"));
    }

    private static void copiar(Path origen, Path destino) throws IOException {
        Files.createDirectories(destino.getParent());
        Files.copy(origen, destino, StandardCopyOption.REPLACE_EXISTING);
    }

    private static String fuente(String marca) {
        return "package battlelegends.scala\nfinal class ReglasLogrosScala {\n"
                + "  def version(): String = Vector(\"" + marca + "\").mkString\n}\n";
    }

    private static void crearSentinela(Path ruta) throws IOException {
        Manifest manifiesto = new Manifest();
        manifiesto.getMainAttributes().put(Attributes.Name.MANIFEST_VERSION, "1.0");
        try (JarOutputStream salida = new JarOutputStream(Files.newOutputStream(ruta), manifiesto)) {
            salida.putNextEntry(new JarEntry("sentinela.txt"));
            salida.write("Esta copia antigua no se modifica ni se usa al compilar.\n".getBytes(StandardCharsets.UTF_8));
            salida.closeEntry();
        }
    }

    private static FileChannel abrirSentinela(Path ruta) throws ReflectiveOperationException, IOException {
        Set<OpenOption> opciones = new HashSet<>();
        opciones.add(StandardOpenOption.READ);
        if (WINDOWS) {
            Class<?> extensiones = Class.forName("com.sun.nio.file.ExtendedOpenOption");
            opciones.add((OpenOption) extensiones.getField("NOSHARE_DELETE").get(null));
            opciones.add((OpenOption) extensiones.getField("NOSHARE_WRITE").get(null));
        }
        return FileChannel.open(ruta, opciones);
    }

    private static void comprobarBloqueoNativo(Path antiguo) throws IOException {
        Path reemplazo = antiguo.resolveSibling("reemplazo-de-prueba.jar");
        Files.copy(antiguo, reemplazo);
        boolean denegado = false;
        try {
            Files.move(reemplazo, antiguo, StandardCopyOption.REPLACE_EXISTING);
        } catch (java.nio.file.FileSystemException esperado) {
            denegado = true;
        } finally {
            Files.deleteIfExists(reemplazo);
        }
        comprobar(denegado, "El bloqueo nativo de Windows debe impedir reemplazar el JAR abierto.");
        boolean escrituraDenegada = false;
        try (FileChannel intento = FileChannel.open(antiguo, StandardOpenOption.WRITE)) {
            // Abrir sin escribir permite verificar el bloqueo sin dañar el archivo.
        } catch (java.nio.file.FileSystemException esperado) {
            escrituraDenegada = true;
        }
        comprobar(escrituraDenegada, "El bloqueo nativo de Windows debe impedir abrir el JAR para escritura.");
        System.out.println("Windows: reemplazo y escritura denegados sobre " + antiguo.getFileName() + ".");
    }

    private static void comprobarSentinela(Path ruta, byte[] hash, FileTime fecha) throws Exception {
        comprobar(Arrays.equals(hash, sha256(ruta)), "El JAR anterior conserva su contenido.");
        comprobar(fecha.equals(Files.getLastModifiedTime(ruta)), "El JAR anterior conserva su fecha de modificación.");
    }

    private static byte[] sha256(Path ruta) throws Exception {
        return MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(ruta));
    }

    private static String version(Path temporal) throws Exception {
        URL[] urls = {
            temporal.resolve("build/scala-classes").toUri().toURL(),
            temporal.resolve("lib").resolve(SCALA_LIBRARY).toUri().toURL()
        };
        try (URLClassLoader cargador = new URLClassLoader(urls, ClassLoader.getPlatformClassLoader())) {
            Class<?> clase = Class.forName("battlelegends.scala.ReglasLogrosScala", true, cargador);
            Object instancia = clase.getConstructor().newInstance();
            return (String) clase.getMethod("version").invoke(instancia);
        }
    }

    private static void compilar(Path carpeta, String fase) throws Exception {
        System.out.println(fase + "...");
        Proceso proceso = ejecutar(carpeta);
        comprobar(proceso.codigo() == 0, fase + " debe finalizar correctamente.\n" + proceso.salida());
    }

    private static void verificarDistribucion(Path carpeta) throws Exception {
        System.out.println("Compilación standalone e integración Java/Scala en el JAR principal...");
        Proceso primera = ejecutar(carpeta, new String[0]);
        comprobar(primera.codigo() == 0, "La distribución standalone debe compilar.\n" + primera.salida());
        Path ejecutable = carpeta.resolve("ejecutable/BattleLegends.jar");
        List<Path> archivos = List.of(ejecutable,
                carpeta.resolve("ejecutable/lib").resolve(SCALA_LIBRARY),
                carpeta.resolve("ejecutable/lib/h2-2.5.252.jar"));
        List<byte[]> hashes = new ArrayList<>();
        List<FileTime> fechas = new ArrayList<>();
        List<FileChannel> bloqueos = new ArrayList<>();
        try (JarFile jar = new JarFile(ejecutable.toFile())) {
            comprobar(jar.getJarEntry("battlelegends/scala/ReglasLogrosScala.class") != null,
                    "Las clases Scala se empaquetan dentro del JAR principal.");
            String cp = jar.getManifest().getMainAttributes().getValue(Attributes.Name.CLASS_PATH);
            comprobar(cp != null && !cp.contains(LEGACY), "La distribución no usa el módulo Scala antiguo.");
            comprobar(!Files.exists(carpeta.resolve("ejecutable/lib").resolve(LEGACY)),
                    "No se copia el módulo Scala antiguo a la distribución.");
            for (Path archivo : archivos) {
                hashes.add(sha256(archivo));
                fechas.add(Files.getLastModifiedTime(archivo));
                bloqueos.add(abrirSentinela(archivo));
                if (WINDOWS) comprobarBloqueoNativo(archivo);
            }
            System.out.println("Recompilación sin cambios con ejecutable y bibliotecas abiertos...");
            Proceso segunda = ejecutar(carpeta, new String[0]);
            comprobar(segunda.codigo() == 0,
                    "Recompilar sin cambios no debe escribir los JAR abiertos.\n" + segunda.salida());
            for (int i = 0; i < archivos.size(); i++) {
                comprobarSentinela(archivos.get(i), hashes.get(i), fechas.get(i));
            }
            Process proceso = new ProcessBuilder(java(), "-jar", ejecutable.toString())
                    .directory(carpeta.getParent().toFile()).redirectErrorStream(true).start();
            String salida = new String(proceso.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
            comprobar(proceso.waitFor() == 0 && salida.trim().equals("dos"),
                    "El JAR ejecutable carga las reglas Scala vigentes desde otra carpeta.\n" + salida);
        } finally {
            for (FileChannel bloqueo : bloqueos) bloqueo.close();
        }
    }

    private static void verificarNetBeans(Path carpeta) throws Exception {
        System.out.println("NetBeans desde carpeta limpia, componentes Reflection y clases antiguas...");
        Path menu = carpeta.resolve("src/battlelegends/MenuPrincipal.java");
        Path componente = carpeta.resolve("src/battlelegends/reglas/AdaptadorScalaLogros.java");
        Path eliminada = carpeta.resolve("src/battlelegends/ClaseEliminada.java");
        Path recurso = carpeta.resolve("src/battlelegends/recurso-prueba.txt");
        Path gif = carpeta.resolve("gifs/prueba.gif");
        Files.createDirectories(componente.getParent());
        Files.createDirectories(gif.getParent());
        Files.writeString(menu, fuenteMenu("anterior"), StandardCharsets.UTF_8);
        Files.writeString(componente, "package battlelegends.reglas;\n"
                + "public final class AdaptadorScalaLogros {\n"
                + "  public static String version() { return \"Reflection\"; }\n}\n", StandardCharsets.UTF_8);
        Files.writeString(eliminada, "package battlelegends; public final class ClaseEliminada {}\n", StandardCharsets.UTF_8);
        Files.writeString(recurso, "recurso anterior", StandardCharsets.UTF_8);
        Files.writeString(gif, "GIF89a", StandardCharsets.US_ASCII);
        comprobar(!Files.exists(carpeta.resolve("build/classes")), "La prueba de NetBeans parte sin clases compiladas.");
        Proceso primera = ejecutar(carpeta, "--netbeans");
        comprobar(primera.codigo() == 0, "Run File debe compilar desde una carpeta limpia.\n" + primera.salida());
        comprobar("Reflection".equals(versionClaseNetBeans(carpeta, "battlelegends.reglas.AdaptadorScalaLogros")),
                "Se compila y carga una clase Java referida solo por su nombre, sin dependencias directas.");
        comprobar("anterior".equals(versionClaseNetBeans(carpeta, "battlelegends.MenuPrincipal")),
                "Se prepara la versión anterior del menú para reproducir la mezcla de clases.");
        comprobar(Files.exists(carpeta.resolve("build/classes/battlelegends/scala/ReglasLogrosScala.class")),
                "Las reglas Scala forman parte de las clases que ejecuta NetBeans.");
        comprobar(Files.mismatch(gif, carpeta.resolve("build/classes/battlelegends/gifs/prueba.gif")) == -1,
                "NetBeans recibe también los GIF del proyecto.");

        Path claseMenu = carpeta.resolve("build/classes/battlelegends/MenuPrincipal.class");
        Files.setLastModifiedTime(claseMenu, FileTime.fromMillis(System.currentTimeMillis() + 60_000));
        Files.writeString(menu, fuenteMenu("Logros y animaciones actuales"), StandardCharsets.UTF_8);
        Files.setLastModifiedTime(menu, FileTime.fromMillis(1_000));
        Files.delete(eliminada);
        Files.writeString(recurso, "recurso actualizado", StandardCharsets.UTF_8);
        Files.setLastModifiedTime(recurso, FileTime.fromMillis(1_000));
        comprobar(Files.getLastModifiedTime(claseMenu).compareTo(Files.getLastModifiedTime(menu)) > 0,
                "La clase obsoleta es más reciente que el fuente extraído, como ocurre al reutilizar carpetas.");
        Proceso segunda = ejecutar(carpeta, "--netbeans");
        comprobar(segunda.codigo() == 0, "Run File debe actualizar todas las clases sin depender de su fecha.\n" + segunda.salida());
        comprobar("Logros y animaciones actuales".equals(versionClaseNetBeans(carpeta, "battlelegends.MenuPrincipal")),
                "La versión nueva sustituye el menú antiguo aunque el fuente tenga una fecha anterior.");
        comprobar("Reflection".equals(versionClaseNetBeans(carpeta, "battlelegends.reglas.AdaptadorScalaLogros")),
                "El componente Reflection continúa disponible en ejecuciones sucesivas.");
        comprobar(!Files.exists(carpeta.resolve("build/classes/battlelegends/ClaseEliminada.class")),
                "No quedan clases Java eliminadas de las fuentes.");
        comprobar(Files.mismatch(recurso, carpeta.resolve("build/classes/battlelegends/recurso-prueba.txt")) == -1,
                "Los recursos también se actualizan aunque el ZIP tenga una fecha anterior.");

        Files.writeString(menu, "package battlelegends; public class MenuPrincipal { sintaxis invalida }\n", StandardCharsets.UTF_8);
        Proceso fallo = ejecutar(carpeta, "--netbeans");
        comprobar(fallo.codigo() != 0 && fallo.salida().contains("MenuPrincipal.java"),
                "Un error Java detiene Run File antes de abrir el juego.");
        comprobar(!Files.exists(claseMenu), "Un error Java no deja listo para ejecutar el menú obsoleto.");
    }

    private static String fuenteMenu(String valor) {
        return "package battlelegends; public final class MenuPrincipal {\n"
                + "  public static String version() { return \"" + valor + "\"; }\n}\n";
    }

    private static String versionClaseNetBeans(Path carpeta, String nombre) throws Exception {
        URL[] urls = {
            carpeta.resolve("build/classes").toUri().toURL(),
            carpeta.resolve("lib").resolve(SCALA_LIBRARY).toUri().toURL()
        };
        try (URLClassLoader cargador = new URLClassLoader(urls, ClassLoader.getPlatformClassLoader())) {
            return (String) Class.forName(nombre, true, cargador).getMethod("version").invoke(null);
        }
    }

    private static Proceso ejecutar(Path carpeta) throws IOException, InterruptedException {
        return ejecutar(carpeta, "--scala-only");
    }

    private static String java() {
        String nombre = WINDOWS ? "java.exe" : "java";
        return Path.of(System.getProperty("java.home"), "bin", nombre).toString();
    }

    private static Proceso ejecutar(Path carpeta, String... opciones) throws IOException, InterruptedException {
        List<String> comando = new ArrayList<>(List.of(java(), "tools/ConstruirProyecto.java"));
        comando.addAll(Arrays.asList(opciones));
        Process proceso = new ProcessBuilder(comando)
                .directory(carpeta.toFile()).redirectErrorStream(true).start();
        String salida = new String(proceso.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        return new Proceso(proceso.waitFor(), salida);
    }

    private static void comprobar(boolean condicion, String mensaje) {
        comprobaciones++;
        if (!condicion) throw new AssertionError(mensaje);
    }

    private record Proceso(int codigo, String salida) { }
}
