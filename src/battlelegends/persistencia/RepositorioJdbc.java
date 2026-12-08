package battlelegends.persistencia;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/** Implementación genérica reutilizada por resultados y logros; cada subclase mapea sus filas. */
public abstract class RepositorioJdbc<T extends EntidadPersistente> implements Repositorio<T> {
    protected final Connection conexion;
    private final String tabla;
    private final String orden;

    protected RepositorioJdbc(Connection conexion, String tabla, String orden) {
        this.conexion = Objects.requireNonNull(conexion);
        if (!tabla.matches("[A-Z_]+") || !orden.matches("[A-Z_, ]+")) {
            throw new IllegalArgumentException("Los identificadores SQL deben ser constantes del repositorio.");
        }
        this.tabla = tabla;
        this.orden = orden;
    }

    protected abstract T leer(ResultSet fila) throws SQLException;

    @Override
    public Optional<T> buscar(String id) throws SQLException {
        try (PreparedStatement sql = conexion.prepareStatement("SELECT * FROM " + tabla + " WHERE ID = ?")) {
            sql.setString(1, id);
            try (ResultSet filas = sql.executeQuery()) {
                return filas.next() ? Optional.of(leer(filas)) : Optional.empty();
            }
        }
    }

    @Override
    public List<T> listar() throws SQLException {
        List<T> resultados = new ArrayList<>();
        try (PreparedStatement sql = conexion.prepareStatement("SELECT * FROM " + tabla + " ORDER BY " + orden);
                ResultSet filas = sql.executeQuery()) {
            while (filas.next()) resultados.add(leer(filas));
        }
        return List.copyOf(resultados);
    }

    @Override
    public boolean eliminar(String id) throws SQLException {
        try (PreparedStatement sql = conexion.prepareStatement("DELETE FROM " + tabla + " WHERE ID = ?")) {
            sql.setString(1, id);
            return sql.executeUpdate() > 0;
        }
    }
}
