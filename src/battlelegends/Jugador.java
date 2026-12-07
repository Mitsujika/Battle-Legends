package battlelegends;

/**
 * Personaje controlado por el jugador. Incluye tres luchadores base.
 */
public class Jugador extends Personaje {

    public Jugador(String nombre, String rol, int vida, int ataque, int defensa) {
        super(nombre, rol, vida, ataque, defensa);
    }

    public static Jugador guerrero() {
        return new Jugador("Mori", "Guerrero Neón", 120, 22, 8);
    }

    public static Jugador arquero() {
        return new Jugador("Arquero", "Francotirador Cibernético", 90, 28, 4);
    }

    public static Jugador karma() {
        return new Jugador("KarMa", "IA Fragmentada", 110, 21, 6);
    }
}
