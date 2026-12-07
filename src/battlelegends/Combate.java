package battlelegends;

public class Combate {
    private Personaje participante1;
    private Personaje participante2;
    private int turno;
    private final int vidaInicialParticipante1;
    private final int vidaInicialParticipante2;

    public Combate(Personaje participante1, Personaje participante2) {
        this.participante1 = participante1;
        this.participante2 = participante2;
        this.vidaInicialParticipante1 = (participante1 != null) ? participante1.getVida() : 100;
        this.vidaInicialParticipante2 = (participante2 != null) ? participante2.getVida() : 100;
        this.turno = 1;
    }

    public void iniciarCombate() {
        if (participante1 == null || participante2 == null) {
            return;
        }
        this.turno = 1;
        System.out.println("=== INICIO DE COMBATE ===");
        System.out.println(participante1.getNombre() + " [" + participante1.getRol() + "] VS "
                + participante2.getNombre() + " [" + participante2.getRol() + "]");
    }

    public void procesarTurno() {
        if (verificarGanador() != null) {
            return;
        }

        System.out.println("--- Turno " + turno + " ---");
        participante1.atacar(participante2);

        if (verificarGanador() == null) {
            participante2.atacar(participante1);
        }

        turno++;
    }

    public Personaje verificarGanador() {
        if (participante1 == null || participante2 == null) {
            return null;
        }
        if (!participante1.estaVivo() && participante2.estaVivo()) {
            return participante2;
        }
        if (!participante2.estaVivo() && participante1.estaVivo()) {
            return participante1;
        }
        return null;
    }

    public void reiniciarCombate() {
        if (participante1 != null) {
            participante1.vida = this.vidaInicialParticipante1;
            participante1.reiniciarEstadoCombate();
        }
        if (participante2 != null) {
            participante2.vida = this.vidaInicialParticipante2;
            participante2.reiniciarEstadoCombate();
        }
        this.turno = 1;
        System.out.println("Combate reiniciado. Turno actual: " + this.turno);
    }

    public Personaje getParticipante1() {
        return participante1;
    }

    public Personaje getParticipante2() {
        return participante2;
    }

    public int getTurno() {
        return turno;
    }

    // ---- Combate por acciones (nuevo) ----

    /** Verdadero si alguno de los dos ya no está vivo. */
    public boolean estaTerminado() {
        return participante1 == null || participante2 == null
                || !participante1.estaVivo() || !participante2.estaVivo();
    }

    /** Pasa al siguiente turno (se llama al terminar una ronda completa). */
    public void avanzarTurno() {
        turno++;
    }

    /**
     * Ejecuta la acción elegida por "actor" sobre "objetivo" y devuelve un texto
     * que describe lo ocurrido. Antes de llamarlo, el actor debe haber llamado
     * a iniciarTurno().
     */
    public String ejecutarAccion(Personaje actor, Personaje objetivo, Accion accion) {
        if (actor == null || objetivo == null || accion == null) {
            return "";
        }
        if (accion == Accion.ESPECIAL && !actor.puedeUsarEspecial()) {
            accion = Accion.ATACAR;
        }

        switch (accion) {
            case DEFENDER:
                actor.setDefendiendo(true);
                return actor.getNombre() + " levanta la guardia (recibirá la mitad de daño).";

            case CURAR:
                if (!actor.puedeCurar()) {
                    return actor.getNombre() + " intenta repararse, pero no puede.";
                }
                int cantidad = Math.max(1, (int) Math.round(actor.getVidaMaxima() * 0.30));
                int curado = actor.usarCuracion(cantidad);
                return actor.getNombre() + " se repara y recupera " + curado + " de vida.";

            case ESPECIAL:
                int danioEsp = Math.max(1,
                        (int) Math.round(actor.getAtaque() * 1.8) - objetivo.getDefensa() / 2);
                int antesEsp = objetivo.getVida();
                objetivo.recibirDanio(danioEsp, true);
                actor.activarEnfriamientoEspecial();
                return actor.getNombre() + " lanza un ATAQUE ESPECIAL a " + objetivo.getNombre()
                        + " y causa " + (antesEsp - objetivo.getVida()) + " de daño (ignora la guardia).";

            default:
                int danio = Math.max(1, actor.getAtaque() - objetivo.getDefensa());
                boolean guardia = objetivo.isDefendiendo();
                int antes = objetivo.getVida();
                objetivo.recibirDanio(danio);
                return actor.getNombre() + " ataca a " + objetivo.getNombre() + " y causa "
                        + (antes - objetivo.getVida()) + " de daño"
                        + (guardia ? " (reducido por la guardia)." : ".");
        }
    }
}
