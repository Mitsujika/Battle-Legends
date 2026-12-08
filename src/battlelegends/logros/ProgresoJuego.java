package battlelegends.logros;

import battlelegends.persistencia.BaseDatos;
import battlelegends.persistencia.RepositorioLogrosJdbc;
import battlelegends.persistencia.RepositorioResultadosJdbc;
import battlelegends.persistencia.SistemaGuardado;
import battlelegends.reglas.CargadorComponentes;
import battlelegends.reglas.MotorLogros;
import java.io.IOException;
import java.io.InputStream;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Properties;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Fachada del progreso. Swing solo conoce esta API, no SQL ni Reflection. */
public final class ProgresoJuego implements AutoCloseable {
    private static ProgresoJuego compartido;
    private final BaseDatos baseDatos;
    private final SistemaLogros sistemaLogros;
    private final SistemaGuardado guardado = new SistemaGuardado();
    private volatile boolean cerrado;

    public ProgresoJuego(Path carpetaDatos) {
        this(carpetaDatos, new Properties());
    }

    /** El segundo constructor permite verificar o sustituir explícitamente el motor configurado. */
    public ProgresoJuego(Path carpetaDatos, Properties ajustes) {
        Objects.requireNonNull(carpetaDatos, "carpetaDatos");
        Properties propiedades = leerPropiedades(carpetaDatos);
        propiedades.putAll(Objects.requireNonNull(ajustes, "ajustes"));
        MotorLogros motor;
        try {
            motor = CargadorComponentes.crear(propiedades.getProperty("motor.logros"), MotorLogros.class);
        } catch (IllegalArgumentException error) {
            throw new IllegalStateException("La configuración del motor de logros no es válida.", error);
        }
        sistemaLogros = new SistemaLogros(motor);
        try {
            baseDatos = new BaseDatos(carpetaDatos);
        } catch (IllegalArgumentException error) {
            throw new IllegalStateException("La carpeta configurada para el progreso no es válida.", error);
        }
        transaccion(conexion -> {
            RepositorioLogrosJdbc repositorio = new RepositorioLogrosJdbc(conexion);
            for (Logro plantilla : SistemaLogros.catalogo()) {
                Optional<Logro> existente = repositorio.buscar(plantilla.id());
                Logro actualizado = existente.filter(Logro::desbloqueado)
                        .map(logro -> plantilla.desbloquear(logro.fecha())).orElse(plantilla);
                repositorio.guardar(actualizado);
            }
            return null;
        });
    }

    public static synchronized ProgresoJuego instancia() {
        if (compartido == null || compartido.cerrado) {
            String configurada = System.getProperty("battlelegends.datos");
            Path carpeta = configurada == null || configurada.isBlank()
                    ? Path.of(System.getProperty("user.home"), "BattleLegends", "datos") : Path.of(configurada);
            compartido = new ProgresoJuego(carpeta);
        }
        return compartido;
    }

    /** El mismo UUID jamás añade otra victoria ni desbloquea dos veces un logro. */
    public synchronized List<Logro> registrarBatalla(ResultadoBatalla resultado) {
        Objects.requireNonNull(resultado, "resultado");
        return transaccion(conexion -> registrarDentro(conexion, resultado));
    }

    private List<Logro> registrarDentro(Connection conexion, ResultadoBatalla resultado) throws SQLException {
        RepositorioResultadosJdbc resultados = new RepositorioResultadosJdbc(conexion);
        if (resultados.buscar(resultado.id()).isPresent()) return List.of();
        RepositorioLogrosJdbc logros = new RepositorioLogrosJdbc(conexion);
        List<Logro> nuevos = sistemaLogros.verificarLogros(resultado, resultados.contarVictorias(), logros.listar());
        resultados.guardar(resultado);
        for (Logro logro : nuevos) logros.guardar(logro);
        return nuevos;
    }

    public synchronized List<Logro> listarLogros() {
        return consultar(conexion -> {
            Map<String, Logro> guardados = new RepositorioLogrosJdbc(conexion).listar().stream()
                    .collect(Collectors.toMap(Logro::id, Function.identity()));
            return SistemaLogros.catalogo().stream()
                    .map(logro -> guardados.getOrDefault(logro.id(), logro)).toList();
        });
    }

    /** Más reciente primero; los repositorios mantienen su orden cronológico para reconstrucciones. */
    public synchronized List<ResultadoBatalla> historial() {
        // List forma parte de SequencedCollection en Java 21: reversed conserva el orden inverso.
        return consultar(conexion -> List.copyOf(new RepositorioResultadosJdbc(conexion).listar().reversed()));
    }

    public synchronized Optional<String> leerConfiguracion(String clave) {
        validarClave(clave);
        return consultar(conexion -> {
            try (PreparedStatement sql = conexion.prepareStatement("SELECT VALOR FROM BL_CONFIGURACION WHERE CLAVE = ?")) {
                sql.setString(1, clave);
                try (ResultSet filas = sql.executeQuery()) {
                    return filas.next() ? Optional.of(filas.getString(1)) : Optional.empty();
                }
            }
        });
    }

    public synchronized void guardarConfiguracion(Map<String, String> valores) {
        SistemaGuardado.validarConfiguracion(valores);
        Map<String, String> copia = Map.copyOf(valores);
        transaccion(conexion -> { guardarConfiguracionDentro(conexion, copia, false); return null; });
    }

    public synchronized void exportar(Path destino) {
        SistemaGuardado.RespaldoProgreso respaldo = transaccion(conexion ->
                new SistemaGuardado.RespaldoProgreso(1,
                        new java.util.ArrayList<>(new RepositorioResultadosJdbc(conexion).listar()),
                        new LinkedHashMap<>(leerConfiguracionCompleta(conexion))));
        guardado.guardar(destino, respaldo.resultados(), respaldo.configuracion());
    }

    /** Fusiona por UUID; conserva resultados y preferencias que ya existían. */
    public synchronized void importar(Path origen) {
        comprobarAbierto();
        SistemaGuardado.RespaldoProgreso respaldo = guardado.cargar(origen);
        transaccion(conexion -> {
            List<ResultadoBatalla> ordenados = respaldo.resultados().stream()
                    .sorted(Comparator.comparingLong(ResultadoBatalla::fechaEpochMillis)
                            .thenComparing(ResultadoBatalla::id)).toList();
            for (ResultadoBatalla resultado : ordenados) registrarDentro(conexion, resultado);
            guardarConfiguracionDentro(conexion, respaldo.configuracion(), true);
            return null;
        });
    }

    public Path getCarpetaDatos() { return baseDatos.getCarpeta(); }

    public synchronized String diagnostico() {
        return consultar(conexion -> "Persistencia: " + conexion.getMetaData().getDatabaseProductName()
                + " " + conexion.getMetaData().getDatabaseProductVersion() + " mediante JDBC\n"
                + "Motor de logros: " + sistemaLogros.descripcionMotor() + "\n"
                + "Datos locales: " + getCarpetaDatos());
    }

    @Override
    public synchronized void close() {
        // Cada operación ya cerró su conexión; no quedan bloqueos ni archivos abiertos por esta fachada.
        cerrado = true;
    }

    private static Map<String, String> leerConfiguracionCompleta(Connection conexion) throws SQLException {
        Map<String, String> valores = new LinkedHashMap<>();
        try (PreparedStatement sql = conexion.prepareStatement("SELECT CLAVE, VALOR FROM BL_CONFIGURACION ORDER BY CLAVE");
                ResultSet filas = sql.executeQuery()) {
            while (filas.next()) valores.put(filas.getString(1), filas.getString(2));
        }
        return valores;
    }

    private static void guardarConfiguracionDentro(Connection conexion, Map<String, String> valores,
            boolean conservarExistentes) throws SQLException {
        Map<String, String> anteriores = conservarExistentes ? leerConfiguracionCompleta(conexion) : Map.of();
        try (PreparedStatement sql = conexion.prepareStatement(
                "MERGE INTO BL_CONFIGURACION (CLAVE, VALOR) KEY(CLAVE) VALUES (?, ?)")) {
            for (Map.Entry<String, String> entrada : valores.entrySet()) {
                if (conservarExistentes && anteriores.containsKey(entrada.getKey())) continue;
                sql.setString(1, entrada.getKey());
                sql.setString(2, entrada.getValue());
                sql.addBatch();
            }
            sql.executeBatch();
        }
    }

    private static Properties leerPropiedades(Path carpeta) {
        Properties propiedades = new Properties();
        propiedades.setProperty("motor.logros", "battlelegends.reglas.AdaptadorScalaLogros");
        try (InputStream entrada = ProgresoJuego.class.getResourceAsStream("/battlelegends/rubrica.properties")) {
            if (entrada != null) propiedades.load(new java.io.InputStreamReader(entrada, StandardCharsets.UTF_8));
            Path externa = carpeta.resolve("rubrica.properties");
            if (Files.isRegularFile(externa)) {
                try (Reader lector = Files.newBufferedReader(externa, StandardCharsets.UTF_8)) {
                    propiedades.load(lector);
                }
            }
            return propiedades;
        } catch (IOException e) {
            throw new IllegalStateException("No se pudo leer la configuración del motor de logros.", e);
        }
    }

    private static void validarClave(String clave) {
        if (clave == null || clave.isBlank() || clave.length() > 80 || clave.indexOf('\0') >= 0) {
            throw new IllegalArgumentException("Clave de configuración no válida.");
        }
    }

    private void comprobarAbierto() {
        if (cerrado) throw new IllegalStateException("El servicio de progreso ya está cerrado.");
    }

    private <T> T consultar(TrabajoSql<T> trabajo) {
        comprobarAbierto();
        try (Connection conexion = baseDatos.conectar()) {
            return trabajo.ejecutar(conexion);
        } catch (SQLException e) {
            throw new IllegalStateException("No se pudieron consultar los datos de Battle Legends.", e);
        }
    }

    private <T> T transaccion(TrabajoSql<T> trabajo) {
        comprobarAbierto();
        try (Connection conexion = baseDatos.conectar()) {
            conexion.setAutoCommit(false);
            try {
                BaseDatos.bloquearEscritura(conexion);
                T resultado = trabajo.ejecutar(conexion);
                conexion.commit();
                return resultado;
            } catch (SQLException | RuntimeException e) {
                try { conexion.rollback(); } catch (SQLException secundaria) { e.addSuppressed(secundaria); }
                throw e;
            }
        } catch (SQLException e) {
            throw new IllegalStateException("No se pudo guardar el progreso. La operación se canceló completa.", e);
        }
    }

    @FunctionalInterface
    private interface TrabajoSql<T> {
        T ejecutar(Connection conexion) throws SQLException;
    }
}
