package battlelegends;

import java.util.Optional;

/** Regresión ejecutable sin bibliotecas de pruebas: falla con AssertionError. */
public final class ModeloRubricaTest {
    private static int comprobaciones;

    private static void verificar(boolean condicion, String mensaje) {
        comprobaciones++;
        if (!condicion) throw new AssertionError(mensaje);
    }

    private static void completarTurno(Combate combate) {
        combate.contraatacar();
        combate.terminarTurno();
    }

    private static void verificarTiposYBalance() {
        Personaje jugador = TipoCombatiente.MERC.crearJugador();
        Personaje facil = TipoCombatiente.MERC.crearRival("Fácil");
        Personaje dificil = TipoCombatiente.MERC.crearRival("Difícil");
        verificar(jugador instanceof Jugador, "La fábrica crea un Jugador concreto");
        verificar(facil instanceof Enemigo, "La fábrica crea un Enemigo concreto");
        verificar(jugador.getVida() == 120 && jugador.getAtaque() == 20
                && jugador.getDefensa() == 10, "Merc conserva sus estadísticas originales");
        verificar(facil.getVida() == 96 && facil.getAtaque() == 17
                && facil.getDefensa() == 8, "Se conserva el balance fácil");
        verificar(dificil.getVida() == 144 && dificil.getAtaque() == 23
                && dificil.getDefensa() == 11, "Se conserva el balance difícil");
        verificar(TipoCombatiente.RUNNER.crearJugador().getRol().equals("Runner")
                && TipoCombatiente.ARQUERO.crearJugador().getNombre().equals("Armero"),
                "Roles y nombres usados por sprites/GIF se conservan");
        verificar(TipoCombatiente.MERC.crearRival(null).getVida() == 120,
                "Dificultad desconocida conserva la opción Normal");
    }

    private static void verificarAccionesSinInterfaz() {
        Personaje jugador = TipoCombatiente.MERC.crearJugador();
        Personaje rival = TipoCombatiente.RUNNER.crearRival("Normal");
        Combate combate = new Combate(jugador, rival);
        verificar(!combate.puedeRealizar(Combate.Accion.CURAR), "No curar con vida completa");
        verificar(combate.comenzarTurno(), "Se reserva el turno inicial");
        verificar(combate.curarJugador() == 0, "Curación inválida no se aplica");
        verificar(combate.defenderJugador(), "Una acción inválida no consume la acción válida");
        verificar(!combate.defenderJugador(), "Una defensa no se cuenta dos veces");
        verificar(combate.contraatacar() == 6, "Defender reduce 12 de daño a 6");
        verificar(combate.contraatacar() == 0, "No se duplica el contraataque");
        combate.terminarTurno();
        verificar(jugador.getVida() == 114 && combate.getTurno() == 2, "Turno de defensa exacto");

        combate.comenzarTurno();
        verificar(combate.atacarJugador(true) == 22, "Habilidad mantiene potencia 150% menos defensa");
        verificar(combate.atacarJugador(true) == 0, "Un impacto no se duplica");
        completarTurno(combate);
        verificar(jugador.getVida() == 102, "Defensa no dura más de un turno");
        verificar(combate.getTurnosRestantesHabilidad() == 2,
                "Modelo informa el mismo enfriamiento que antes mostraba la vista");

        combate.comenzarTurno();
        verificar(combate.curarJugador() == 18, "Curación de 36 se limita a 120 PV máximos");
        verificar(combate.getTurnosRestantesCuracion() == 3, "Curación tiene enfriamiento propio");
        completarTurno(combate);
        verificar(jugador.getVida() == 108, "Curarse no evita el contraataque");

        combate.comenzarTurno();
        verificar(combate.atacarJugador(true) == 0, "El modelo rechaza habilidad durante enfriamiento");
        verificar(combate.curarJugador() == 0, "El modelo rechaza curación durante enfriamiento");
        verificar(combate.atacarJugador(false) == 12, "Se puede escoger otra acción disponible");
        completarTurno(combate);
        verificar(combate.puedeRealizar(Combate.Accion.HABILIDAD), "Habilidad disponible en turno 5");
        verificar(!combate.puedeRealizar(Combate.Accion.CURAR), "Curación no comparte el contador especial");
        verificar(combate.getDefensasRealizadas() == 1 && combate.getHabilidadesRealizadas() == 1
                && combate.getCuracionesRealizadas() == 1 && combate.getAtaquesRealizados() == 1,
                "Contadores excluyen impactos duplicados y acciones rechazadas");
        verificar(combate.getTurnosCompletados() == 4, "Se registran cuatro turnos completos");
    }

    private static void verificarIdentidadYReinicio() {
        Combate combate = new Combate(TipoCombatiente.RUNNER.crearJugador(),
                TipoCombatiente.MERC.crearRival("Normal"));
        String inicial = combate.getIdBatalla();
        combate.iniciarCombate();
        String nueva = combate.getIdBatalla();
        verificar(!inicial.equals(nueva), "Iniciar asigna una identidad nueva");
        combate.comenzarTurno();
        combate.atacarJugador(true);
        completarTurno(combate);
        combate.cancelarTurno();
        verificar(nueva.equals(combate.getIdBatalla()), "Cancelar no crea una nueva partida");
        combate.reiniciarCombate();
        verificar(!nueva.equals(combate.getIdBatalla()), "La revancha tiene otra identidad para los logros");
        verificar(combate.getParticipante1().getVida() == 100
                && combate.getParticipante2().getVida() == 120, "Reinicio restaura ambas vidas");
        verificar(combate.getTurnosCompletados() == 0 && combate.getHabilidadesRealizadas() == 0
                && combate.getAtaquesRealizados() == 0 && combate.getDefensasRealizadas() == 0
                && combate.getCuracionesRealizadas() == 0, "Reinicio limpia estadísticas");
        verificar(combate.getTurno() == 1 && combate.getTurnosRestantesHabilidad() == 0
                && combate.getTurnosRestantesCuracion() == 0, "Reinicio limpia enfriamientos");
    }

    private static void verificarPolimorfismoEIA() {
        Personaje objetivo = new Jugador("Objetivo", 100, 20, 10);
        int[] decisiones = {0};
        EstrategiaEnemiga noAtacar = (enemigo, rival) -> {
            decisiones[0]++;
            return Optional.empty();
        };
        Personaje enemigo = new Enemigo("Merc", "Merc", 120, 20, 10, "Normal", noAtacar);
        enemigo.atacar(objetivo);
        verificar(decisiones[0] == 1 && objetivo.getVida() == 100,
                "Referencia Personaje ejecuta polimórficamente la estrategia de Enemigo");
        InteligenciaArtificial ia = new InteligenciaArtificial("Normal");
        verificar(ia.analizarSituacion(enemigo, objetivo).danioPrevisto() == 10,
                "Análisis de IA utiliza estadísticas reales");
        verificar(ia.seleccionarAccion(enemigo, objetivo).orElseThrow() == Combate.Accion.ATACAR,
                "IA clásica conserva ataque como respuesta");
        objetivo.recibirDanio(100);
        verificar(ia.seleccionarAccion(enemigo, objetivo).isEmpty(), "IA no ataca a un derrotado");
        verificar(ia.seleccionarAccion(null, objetivo).isEmpty(), "IA tolera participante ausente");

        Combate incompleto = new Combate(null, null);
        incompleto.iniciarCombate();
        verificar(!incompleto.comenzarTurno() && !incompleto.puedeRealizar(Combate.Accion.ATACAR),
                "Un combate incompleto no permite acciones");
        verificar(incompleto.atacarJugador(false) == 0 && incompleto.contraatacar() == 0,
                "Las acciones fuera de turno no producen daño");
    }

    public static void main(String[] args) {
        verificarTiposYBalance();
        verificarAccionesSinInterfaz();
        verificarIdentidadYReinicio();
        verificarPolimorfismoEIA();
        System.out.println("OK: " + comprobaciones + " comprobaciones de modelo, balance, IA y enfriamientos.");
    }
}
