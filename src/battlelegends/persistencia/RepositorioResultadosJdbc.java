package battlelegends.persistencia;

import battlelegends.logros.ResultadoBatalla;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/** La conexión la administra el servicio para compartir una única transacción. */
public final class RepositorioResultadosJdbc extends RepositorioJdbc<ResultadoBatalla> {
    public RepositorioResultadosJdbc(Connection conexion) {
        super(conexion, "BL_RESULTADOS", "FECHA, ID");
    }

    public int contarVictorias() throws SQLException {
        try (PreparedStatement sql = conexion.prepareStatement("SELECT COUNT(*) FROM BL_RESULTADOS WHERE VICTORIA = ?")) {
            sql.setBoolean(1, true);
            try (ResultSet filas = sql.executeQuery()) {
                filas.next();
                return filas.getInt(1);
            }
        }
    }

    @Override
    public void guardar(ResultadoBatalla r) throws SQLException {
        try (PreparedStatement sql = conexion.prepareStatement("MERGE INTO BL_RESULTADOS "
                + "(ID, JUGADOR, RIVAL, DIFICULTAD, ESCENARIO, VICTORIA, TURNOS, VIDA_RESTANTE, "
                + "VIDA_MAXIMA, ATAQUES, DEFENSAS, HABILIDADES, CURACIONES, FECHA) KEY(ID) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)")) {
            sql.setString(1, r.id());
            sql.setString(2, r.jugador());
            sql.setString(3, r.rival());
            sql.setString(4, r.dificultad());
            sql.setString(5, r.escenario());
            sql.setBoolean(6, r.victoria());
            sql.setInt(7, r.turnos());
            sql.setInt(8, r.vidaRestante());
            sql.setInt(9, r.vidaMaxima());
            sql.setInt(10, r.ataques());
            sql.setInt(11, r.defensas());
            sql.setInt(12, r.habilidades());
            sql.setInt(13, r.curaciones());
            sql.setLong(14, r.fechaEpochMillis());
            sql.executeUpdate();
        }
    }

    @Override
    protected ResultadoBatalla leer(ResultSet f) throws SQLException {
        return new ResultadoBatalla(f.getString("ID"), f.getString("JUGADOR"), f.getString("RIVAL"),
                f.getString("DIFICULTAD"), f.getString("ESCENARIO"), f.getBoolean("VICTORIA"),
                f.getInt("TURNOS"), f.getInt("VIDA_RESTANTE"), f.getInt("VIDA_MAXIMA"),
                f.getInt("ATAQUES"), f.getInt("DEFENSAS"), f.getInt("HABILIDADES"),
                f.getInt("CURACIONES"), f.getLong("FECHA"));
    }
}
