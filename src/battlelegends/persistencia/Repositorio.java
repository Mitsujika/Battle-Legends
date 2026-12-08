package battlelegends.persistencia;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

/** CRUD genérico: el límite de T exige que toda entidad tenga un identificador. */
public interface Repositorio<T extends EntidadPersistente> {
    Optional<T> buscar(String id) throws SQLException;
    List<T> listar() throws SQLException;
    void guardar(T entidad) throws SQLException;
    boolean eliminar(String id) throws SQLException;
}
