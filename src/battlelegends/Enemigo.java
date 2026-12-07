package battlelegends;

/**
 * Enemigo controlado por una inteligencia artificial (ver InteligenciaEnemiga).
 */
public class Enemigo extends Personaje {

    private final InteligenciaEnemiga ia;

    public Enemigo(String nombre, String rol, int vida, int ataque, int defensa,
            InteligenciaEnemiga.Nivel nivel) {
        super(nombre, rol, vida, ataque, defensa);
        this.ia = new InteligenciaEnemiga(nivel);
    }

    /** La IA analiza al rival y elige qué hacer en este turno. */
    public Accion decidirAccion(Personaje rival) {
        return ia.decidir(this, rival);
    }

    /** La IA aprende de lo que hizo el rival (se llama al final de cada turno). */
    public void observarAccionRival(Accion accion) {
        ia.observar(accion);
    }

    public String getRazonIA() {
        return ia.getUltimaRazon();
    }

    public InteligenciaEnemiga.Nivel getNivelIA() {
        return ia.getNivel();
    }
}
