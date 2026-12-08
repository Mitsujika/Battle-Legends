package battlelegends.persistencia;

import battlelegends.logros.Logro;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public final class RepositorioLogrosJdbc extends RepositorioJdbc<Logro> {
    public RepositorioLogrosJdbc(Connection conexion) {
        super(conexion, "BL_LOGROS", "ID");
    }

    @Override
    public void guardar(Logro logro) throws SQLException {
        try (PreparedStatement sql = conexion.prepareStatement("MERGE INTO BL_LOGROS "
                + "(ID, NOMBRE, DESCRIPCION, RAREZA, DESBLOQUEADO, FECHA) KEY(ID) VALUES (?, ?, ?, ?, ?, ?)")) {
            sql.setString(1, logro.id());
            sql.setString(2, logro.nombre());
            sql.setString(3, logro.descripcion());
            sql.setString(4, logro.rareza());
            sql.setBoolean(5, logro.desbloqueado());
            sql.setLong(6, logro.fecha());
            sql.executeUpdate();
        }
    }

    @Override
    protected Logro leer(ResultSet fila) throws SQLException {
        return new Logro(fila.getString("ID"), fila.getString("NOMBRE"), fila.getString("DESCRIPCION"),
                fila.getString("RAREZA"), fila.getBoolean("DESBLOQUEADO"), fila.getLong("FECHA"));
    }
}
