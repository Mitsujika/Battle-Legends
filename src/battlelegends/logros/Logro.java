package battlelegends.logros;

import battlelegends.persistencia.EntidadPersistente;
import java.io.Serializable;
import java.util.Objects;

/** Estado inmutable: desbloquear devuelve una nueva versión del mismo logro. */
public record Logro(String id, String nombre, String descripcion, String rareza,
        boolean desbloqueado, long fecha) implements EntidadPersistente, Serializable {
    private static final long serialVersionUID = 1L;

    public Logro {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(nombre, "nombre");
        Objects.requireNonNull(descripcion, "descripcion");
        Objects.requireNonNull(rareza, "rareza");
        if (id.isBlank() || id.length() > 80 || nombre.isBlank() || nombre.length() > 120
                || descripcion.length() > 500 || rareza.length() > 40
                || fecha < 0 || desbloqueado != (fecha > 0)) {
            throw new IllegalArgumentException("El estado del logro no es válido.");
        }
    }

    public Logro desbloquear(long instante) {
        return desbloqueado ? this : new Logro(id, nombre, descripcion, rareza, true, instante);
    }

    public String getNombre() { return nombre; }
    public String getDescripcion() { return descripcion; }
    public String getRareza() { return rareza; }
    public boolean isDesbloqueado() { return desbloqueado; }
    public boolean consultarEstado() { return desbloqueado; }
}
