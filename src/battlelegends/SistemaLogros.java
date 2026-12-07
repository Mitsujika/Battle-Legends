package battlelegends;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.function.Consumer;

/**
 * Administra los logros del juego y los guarda en
 * ~/.battlelegends/logros.properties para que no se pierdan al cerrar.
 */
public class SistemaLogros {

    public static final String PRIMER_COMBATE = "primer_combate";
    public static final String PRIMERA_VICTORIA = "primera_victoria";
    public static final String INTOCABLE = "intocable";
    public static final String AL_LIMITE = "al_limite";
    public static final String GOLPE_MAESTRO = "golpe_maestro";
    public static final String MURO_NEGRO = "muro_negro";
    public static final String AUTORREPARACION = "autorreparacion";
    public static final String CAZADOR_DE_IA = "cazador_de_ia";
    public static final String SIN_PIEDAD = "sin_piedad";
    public static final String CAMPEON = "campeon";
    public static final String HISTORIA = "historia";

    public static final String CONTADOR_VICTORIAS = "contador.victorias";

    private static SistemaLogros instancia;

    private final Map<String, Logro> logros = new LinkedHashMap<>();
    private final Properties datos = new Properties();
    private final Path archivo;
    private Consumer<Logro> oyente;

    public static synchronized SistemaLogros getInstancia() {
        if (instancia == null) {
            instancia = new SistemaLogros();
        }
        return instancia;
    }

    private SistemaLogros() {
        archivo = Paths.get(System.getProperty("user.home"), ".battlelegends", "logros.properties");

        registrar(PRIMER_COMBATE, "Primer Contacto", "Inicia tu primer combate.");
        registrar(PRIMERA_VICTORIA, "Primera Victoria", "Derrota a un enemigo.");
        registrar(INTOCABLE, "Intocable", "Derrota a un enemigo sin recibir daño.");
        registrar(AL_LIMITE, "Al Límite", "Gana un combate con menos del 10% de vida.");
        registrar(GOLPE_MAESTRO, "Golpe Maestro", "Usa un ataque especial.");
        registrar(MURO_NEGRO, "Muro Negro", "Defiéndete 3 veces en un mismo combate.");
        registrar(AUTORREPARACION, "Autorreparación", "Repárate durante un combate.");
        registrar(CAZADOR_DE_IA, "Cazador de IA", "Derrota a 5 enemigos en total.");
        registrar(SIN_PIEDAD, "Sin Piedad", "Gana un combate en dificultad Difícil.");
        registrar(CAMPEON, "Campeón de Battle Legends", "Completa las 3 rondas del Modo Batalla.");
        registrar(HISTORIA, "El Despertar de KarMa", "Completa el escenario del Modo Historia.");

        cargar();
    }

    private void registrar(String id, String nombre, String descripcion) {
        logros.put(id, new Logro(id, nombre, descripcion));
    }

    public synchronized boolean desbloquear(String id) {
        Logro logro = logros.get(id);
        if (logro == null || logro.isDesbloqueado()) {
            return false;
        }
        logro.setDesbloqueado(true);
        datos.setProperty("logro." + id, "true");
        guardar();

        SistemaSonido.efecto("logro");
        if (oyente != null) {
            oyente.accept(logro);
        } else {
            System.out.println("[LOGRO] " + logro.getNombre() + " - " + logro.getDescripcion());
        }
        return true;
    }

    public synchronized int incrementarContador(String clave) {
        int valor = getContador(clave) + 1;
        datos.setProperty(clave, String.valueOf(valor));
        guardar();
        return valor;
    }

    public synchronized int getContador(String clave) {
        try {
            return Integer.parseInt(datos.getProperty(clave, "0"));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    public synchronized List<Logro> getLogros() {
        return new ArrayList<>(logros.values());
    }

    public synchronized int contarDesbloqueados() {
        int n = 0;
        for (Logro l : logros.values()) {
            if (l.isDesbloqueado()) {
                n++;
            }
        }
        return n;
    }

    public int total() {
        return logros.size();
    }

    public Consumer<Logro> getOyente() {
        return oyente;
    }

    public void setOyente(Consumer<Logro> oyente) {
        this.oyente = oyente;
    }

    private void cargar() {
        try (InputStream in = Files.newInputStream(archivo)) {
            datos.load(in);
        } catch (IOException e) {
            return; // primera vez: aún no existe el archivo
        }
        for (Logro l : logros.values()) {
            l.setDesbloqueado("true".equals(datos.getProperty("logro." + l.getId())));
        }
    }

    private void guardar() {
        try {
            Files.createDirectories(archivo.getParent());
            try (OutputStream out = Files.newOutputStream(archivo)) {
                datos.store(out, "Battle Legends - logros");
            }
        } catch (IOException e) {
            System.out.println("No se pudo guardar el progreso de logros: " + e.getMessage());
        }
    }
}
