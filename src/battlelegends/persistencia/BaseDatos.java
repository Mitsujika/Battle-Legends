package battlelegends.persistencia;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/** H2 embebido: una base de datos local, sin servidor ni credenciales remotas. */
public final class BaseDatos {
    private static final Object INICIALIZACION = new Object();
    private final Path carpeta;
    private final String url;

    public BaseDatos(Path carpeta) {
        this.carpeta = carpeta.toAbsolutePath().normalize();
        if (this.carpeta.toString().contains(";")) {
            throw new IllegalArgumentException("La carpeta de datos no puede contener punto y coma.");
        }
        url = "jdbc:h2:file:" + this.carpeta.resolve("battlelegends")
                + ";DB_CLOSE_ON_EXIT=FALSE";
        try {
            Files.createDirectories(this.carpeta);
            Class.forName("org.h2.Driver");
            synchronized (INICIALIZACION) {
                inicializar();
            }
        } catch (IOException | ClassNotFoundException | SQLException e) {
            throw new IllegalStateException("No se pudo abrir la base de datos en " + this.carpeta + ".", e);
        }
    }

    public Path getCarpeta() { return carpeta; }

    public Connection conectar() throws SQLException {
        return DriverManager.getConnection(url, "sa", "");
    }

    private void inicializar() throws SQLException {
        try (Connection conexion = conectar(); Statement sql = conexion.createStatement()) {
            sql.executeUpdate("CREATE TABLE IF NOT EXISTS BL_CONTROL (ID INT PRIMARY KEY, VERSION INT NOT NULL)");
            sql.executeUpdate("INSERT INTO BL_CONTROL (ID, VERSION) SELECT 1, 1 "
                    + "WHERE NOT EXISTS (SELECT 1 FROM BL_CONTROL WHERE ID = 1)");
            try (ResultSet version = sql.executeQuery("SELECT VERSION FROM BL_CONTROL WHERE ID = 1")) {
                if (!version.next() || version.getInt(1) != 1) {
                    throw new SQLException("La versión de esta base de datos no es compatible.");
                }
            }
            sql.executeUpdate("CREATE TABLE IF NOT EXISTS BL_RESULTADOS ("
                    + "ID VARCHAR(80) PRIMARY KEY, JUGADOR VARCHAR(80) NOT NULL, RIVAL VARCHAR(80) NOT NULL, "
                    + "DIFICULTAD VARCHAR(40) NOT NULL, ESCENARIO VARCHAR(160) NOT NULL, VICTORIA BOOLEAN NOT NULL, "
                    + "TURNOS INT NOT NULL, VIDA_RESTANTE INT NOT NULL, VIDA_MAXIMA INT NOT NULL, "
                    + "ATAQUES INT NOT NULL, DEFENSAS INT NOT NULL, HABILIDADES INT NOT NULL, "
                    + "CURACIONES INT NOT NULL, FECHA BIGINT NOT NULL)");
            sql.executeUpdate("CREATE TABLE IF NOT EXISTS BL_LOGROS ("
                    + "ID VARCHAR(80) PRIMARY KEY, NOMBRE VARCHAR(120) NOT NULL, DESCRIPCION VARCHAR(500) NOT NULL, "
                    + "RAREZA VARCHAR(40) NOT NULL, DESBLOQUEADO BOOLEAN NOT NULL, FECHA BIGINT NOT NULL)");
            sql.executeUpdate("CREATE TABLE IF NOT EXISTS BL_CONFIGURACION ("
                    + "CLAVE VARCHAR(80) PRIMARY KEY, VALOR VARCHAR(4096) NOT NULL)");
        }
    }

    /** El bloqueo serializa las escrituras de resultados y evita perder hitos acumulados. */
    public static void bloquearEscritura(Connection conexion) throws SQLException {
        try (Statement sql = conexion.createStatement();
                ResultSet fila = sql.executeQuery("SELECT VERSION FROM BL_CONTROL WHERE ID = 1 FOR UPDATE")) {
            if (!fila.next()) throw new SQLException("No se encontró el control de la base de datos.");
        }
    }
}
