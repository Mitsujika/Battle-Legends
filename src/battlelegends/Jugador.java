package battlelegends;

/** Personaje cuyas acciones se eligen desde los controles del combate. */
public final class Jugador extends Personaje {
    public Jugador(String nombre, int vida, int ataque, int defensa) {
        super(nombre, vida, ataque, defensa);
    }

    public Jugador(String nombre, String rol, int vida, int ataque, int defensa) {
        super(nombre, rol, vida, ataque, defensa);
    }

    /** El mismo ataque se puede ejecutar desde una vista gráfica o desde pruebas. */
    public int ejecutarAtaque(Personaje objetivo) {
        return ejecutarAtaque(objetivo, false);
    }
}
