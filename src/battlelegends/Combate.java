package battlelegends;

import java.util.UUID;

public class Combate {
    public enum Accion { ATACAR, DEFENDER, HABILIDAD, CURAR }
    public static final int ENFRIAMIENTO_HABILIDAD = 3;
    private final Personaje participante1;
    private final Personaje participante2;
    private int turno;
    private final int vidaInicialParticipante1;
    private final int vidaInicialParticipante2;
    private boolean turnoEnCurso;
    private boolean ataqueJugadorAplicado;
    private boolean contraataqueAplicado;
    private boolean defensaActiva;
    private String idBatalla;
    private int proximoTurnoHabilidad = 1;
    private int proximoTurnoCuracion = 1;
    private int ataquesRealizados;
    private int defensasRealizadas;
    private int habilidadesRealizadas;
    private int curacionesRealizadas;
    private int turnosCompletados;

    public Combate(Personaje participante1, Personaje participante2) {
        this.participante1 = participante1;
        this.participante2 = participante2;
        this.vidaInicialParticipante1 = participante1 != null ? participante1.getVida() : 100;
        this.vidaInicialParticipante2 = participante2 != null ? participante2.getVida() : 100;
        this.turno = 1;
        this.idBatalla = UUID.randomUUID().toString();
    }

    public void iniciarCombate() {
        prepararNuevaBatalla();
        System.out.println("=== INICIO DE COMBATE ===");
        if (participante1 != null && participante2 != null) {
            System.out.println(participante1.getNombre() + " [" + participante1.getRol() + "] VS "
                    + participante2.getNombre() + " [" + participante2.getRol() + "]");
        }
    }

    /** Camino síncrono conservado para el modo de consola. */
    public void procesarTurno() {
        if (!comenzarTurno()) {
            return;
        }
        atacarJugador(false);
        contraatacar();
        terminarTurno();
    }

    /** Reserva un turno; cada impacto solo puede aplicarse una vez. */
    public boolean comenzarTurno() {
        if (turnoEnCurso || participante1 == null || participante2 == null
                || !participante1.estaVivo() || !participante2.estaVivo()) {
            return false;
        }
        turnoEnCurso = true;
        ataqueJugadorAplicado = false;
        contraataqueAplicado = false;
        defensaActiva = false;
        System.out.println("--- Turno " + turno + " ---");
        return true;
    }

    public int atacarJugador(boolean habilidad) {
        Accion accion = habilidad ? Accion.HABILIDAD : Accion.ATACAR;
        if (!turnoEnCurso || !puedeRealizar(accion)) {
            return 0;
        }
        ataqueJugadorAplicado = true;
        int antes = participante2.getVida();
        if (habilidad) {
            participante1.usarHabilidad(participante2);
            proximoTurnoHabilidad = turno + ENFRIAMIENTO_HABILIDAD;
            habilidadesRealizadas++;
        } else {
            participante1.atacar(participante2);
            ataquesRealizados++;
        }
        return antes - participante2.getVida();
    }

    public boolean defenderJugador() {
        if (!turnoEnCurso || !puedeRealizar(Accion.DEFENDER)) {
            return false;
        }
        ataqueJugadorAplicado = true;
        defensaActiva = true;
        defensasRealizadas++;
        return true;
    }

    public int curarJugador() {
        if (!turnoEnCurso || !puedeRealizar(Accion.CURAR)) {
            return 0;
        }
        ataqueJugadorAplicado = true;
        int antes = participante1.getVida();
        int recuperacion = Math.max(1, vidaInicialParticipante1 * 30 / 100);
        participante1.recuperarVida(recuperacion, vidaInicialParticipante1);
        proximoTurnoCuracion = turno + ENFRIAMIENTO_HABILIDAD;
        curacionesRealizadas++;
        return participante1.getVida() - antes;
    }

    public int contraatacar() {
        if (!turnoEnCurso || !ataqueJugadorAplicado || contraataqueAplicado
                || verificarGanador() != null) {
            return 0;
        }
        contraataqueAplicado = true;
        int antes = participante1.getVida();
        if (defensaActiva) {
            participante2.ejecutarAtaque(participante1, true);
        } else {
            participante2.atacar(participante1);
        }
        return antes - participante1.getVida();
    }

    public void terminarTurno() {
        if (turnoEnCurso && ataqueJugadorAplicado) {
            turno++;
            turnosCompletados++;
        }
        cancelarTurno();
    }

    /** Descarta los impactos pendientes al cerrar o reiniciar la vista. */
    public void cancelarTurno() {
        turnoEnCurso = false;
        ataqueJugadorAplicado = false;
        contraataqueAplicado = false;
        defensaActiva = false;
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
        prepararNuevaBatalla();
        if (participante1 != null) {
            participante1.restablecerVida(vidaInicialParticipante1);
        }
        if (participante2 != null) {
            participante2.restablecerVida(vidaInicialParticipante2);
        }
        System.out.println("Combate reiniciado. Turno actual: " + turno);
    }

    private void prepararNuevaBatalla() {
        cancelarTurno();
        idBatalla = UUID.randomUUID().toString();
        turno = 1;
        turnosCompletados = 0;
        ataquesRealizados = 0;
        defensasRealizadas = 0;
        habilidadesRealizadas = 0;
        curacionesRealizadas = 0;
        proximoTurnoHabilidad = 1;
        proximoTurnoCuracion = 1;
    }

    /** Consulta compartida por la interfaz, la consola y las pruebas del modelo. */
    public boolean puedeRealizar(Accion accion) {
        if (accion == null || participante1 == null || participante2 == null
                || !participante1.estaVivo() || !participante2.estaVivo()
                || turnoEnCurso && ataqueJugadorAplicado) {
            return false;
        }
        return switch (accion) {
            case ATACAR, DEFENDER -> true;
            case HABILIDAD -> turno >= proximoTurnoHabilidad;
            case CURAR -> turno >= proximoTurnoCuracion
                    && participante1.getVida() < vidaInicialParticipante1;
        };
    }

    public int getProximoTurnoHabilidad() {
        return proximoTurnoHabilidad;
    }

    public int getProximoTurnoCuracion() {
        return proximoTurnoCuracion;
    }

    public int getTurnosRestantesHabilidad() {
        return Math.max(0, proximoTurnoHabilidad - turno);
    }

    public int getTurnosRestantesCuracion() {
        return Math.max(0, proximoTurnoCuracion - turno);
    }

    public String getIdBatalla() {
        return idBatalla;
    }

    public int getTurnosCompletados() {
        return turnosCompletados;
    }

    public int getAtaquesRealizados() {
        return ataquesRealizados;
    }

    public int getDefensasRealizadas() {
        return defensasRealizadas;
    }

    public int getHabilidadesRealizadas() {
        return habilidadesRealizadas;
    }

    public int getCuracionesRealizadas() {
        return curacionesRealizadas;
    }

    public Personaje getParticipante1() {
        return participante1;
    }

    public Personaje getParticipante2() {
        return participante2;
    }

    public int getVidaMaximaParticipante1() {
        return vidaInicialParticipante1;
    }

    public int getVidaMaximaParticipante2() {
        return vidaInicialParticipante2;
    }

    public int getTurno() {
        return turno;
    }
}
