package battlelegends;

/**
 * Un logro del juego.
 */
public class Logro {

    private final String id;
    private final String nombre;
    private final String descripcion;
    private boolean desbloqueado;

    public Logro(String id, String nombre, String descripcion) {
        this.id = id;
        this.nombre = nombre;
        this.descripcion = descripcion;
        this.desbloqueado = false;
    }

    public String getId() {
        return id;
    }

    public String getNombre() {
        return nombre;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public boolean isDesbloqueado() {
        return desbloqueado;
    }

    void setDesbloqueado(boolean desbloqueado) {
        this.desbloqueado = desbloqueado;
    }
}
