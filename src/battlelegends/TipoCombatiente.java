package battlelegends;

public enum TipoCombatiente {
    RUNNER("Runner", "Mago", 100, 22, 8),
    MERC("Merc", "Guerrero", 120, 20, 10),
    ARQUERO("Armero", "Arquero", 100, 18, 6);

    private final String nombre;
    private final String especialidad;
    private final int vida;
    private final int ataque;
    private final int defensa;

    TipoCombatiente(String nombre, String especialidad, int vida, int ataque, int defensa) {
        this.nombre = nombre;
        this.especialidad = especialidad;
        this.vida = vida;
        this.ataque = ataque;
        this.defensa = defensa;
    }

    public Personaje crearJugador() {
        return new Jugador(nombre, nombre, vida, ataque, defensa);
    }

    public Personaje crearRival(String dificultad) {
        if ("Fácil".equals(dificultad)) {
            return crearRival(80, 85, 80, dificultad);
        }
        if ("Difícil".equals(dificultad)) {
            return crearRival(120, 115, 110, dificultad);
        }
        return crearRival(100, 100, 100, "Normal");
    }

    private Personaje crearRival(int porcentajeVida, int porcentajeAtaque,
            int porcentajeDefensa, String dificultad) {
        return new Enemigo(nombre, nombre,
                Math.max(1, vida * porcentajeVida / 100),
                Math.max(1, ataque * porcentajeAtaque / 100),
                Math.max(0, defensa * porcentajeDefensa / 100), dificultad);
    }

    @Override
    public String toString() {
        return nombre + " (" + especialidad + ")";
    }
}
