package battlelegends;

import java.awt.Component;
import java.awt.Container;
import java.awt.event.ActionEvent;
import javax.swing.JButton;
import javax.swing.JProgressBar;
import javax.swing.SwingUtilities;

public final class AccionesBatallaTest {
    static int checks;
    static void check(boolean condition, String text) {
        checks++;
        if (!condition) throw new AssertionError(text);
    }
    static Component find(Container root, String name) {
        for (Component c : root.getComponents()) {
            if (name.equals(c.getName())) return c;
            if (c instanceof Container child) {
                Component found = find(child, name);
                if (found != null) return found;
            }
        }
        return null;
    }
    static final class Fixture {
        final Personaje player;
        final Personaje enemy;
        final Combate combat;
        final PanelBatalla panel;
        int finished;
        int back;
        Fixture(TipoCombatiente type) {
            player = type.crearJugador();
            enemy = TipoCombatiente.MERC.crearRival("Normal");
            combat = new Combate(player, enemy);
            panel = new PanelBatalla(combat, CatalogoEscenarios.crearEscenarios()[1],
                    () -> back++, winner -> finished++);
        }
        JButton button(String name) { return (JButton) find(panel, name); }
        void queued(String name) {
            JButton b = button(name);
            for (var listener : b.getActionListeners())
                listener.actionPerformed(new ActionEvent(b, ActionEvent.ACTION_PERFORMED, "queued"));
        }
        void click(String name) { button(name).doClick(0); }
        void finish() {
            for (int i=0; i<300 && panel.estaAnimando(); i++) panel.avanzarAnimacion(50);
            check(!panel.estaAnimando(), "La acción debe terminar");
            check(((JProgressBar) find(panel,"vida-jugador")).getValue()==player.getVida(), "Barra jugador sincronizada");
            check(((JProgressBar) find(panel,"vida-enemigo")).getValue()==enemy.getVida(), "Barra rival sincronizada");
        }
    }
    static void testFourActions() {
        for (TipoCombatiente type : TipoCombatiente.values()) {
            Fixture f = new Fixture(type);
            int initial = f.player.getVida();
            int normal = Math.max(1, f.enemy.ataque - f.player.defensa);
            check(!f.button("curar").isEnabled(), "No se cura con vida completa");
            f.queued("curar");
            check(!f.panel.estaAnimando() && f.combat.getTurno()==1, "Curación inválida no consume turno");
            int enemyBefore = f.enemy.getVida();
            f.click("defender");
            check(f.panel.estaAnimando(), "Defender debe animarse");
            for (String action : new String[]{"atacar","defender","habilidad","curar"}) {
                check(!f.button(action).isEnabled(), "Bloquear " + action + " durante acción");
                f.queued(action);
            }
            check(f.player.getVida()==initial, "No hay daño antes del reloj de impacto");
            f.finish();
            check(f.enemy.getVida()==enemyBefore, "Defender no daña al enemigo");
            check(f.player.getVida()==initial-(normal+1)/2, "Defensa reduce daño a la mitad");
            check(f.combat.getTurno()==2, "Defensa consume exactamente un turno");

            int hp=f.player.getVida();
            int enemyHp=f.enemy.getVida();
            f.click("atacar");
            f.finish();
            check(f.player.getVida()==hp-normal, "Defensa no persiste al siguiente turno");
            check(f.enemy.getVida()==enemyHp-Math.max(1,f.player.ataque-f.enemy.defensa), "Ataque normal conserva daño");

            enemyHp=f.enemy.getVida();
            f.click("habilidad");
            f.finish();
            check(f.enemy.getVida()==enemyHp-Math.max(1,f.player.ataque*3/2-f.enemy.defensa), "Habilidad aplica potencia 150% antes de defensa");
            check(!f.button("habilidad").isEnabled(), "Enfriamiento especial tras uso");
            int turn=f.combat.getTurno();
            f.queued("habilidad");
            check(!f.panel.estaAnimando() && f.combat.getTurno()==turn, "Evento pendiente no elude enfriamiento");
            f.click("defender"); f.finish();
            check(!f.button("habilidad").isEnabled(), "Especial sigue en enfriamiento después de un turno");
            f.click("defender"); f.finish();
            check(f.button("habilidad").isEnabled(), "Especial disponible tres turnos después del uso");
            f.click("volver");
        }
    }
    static void testHealing() {
        Fixture f=new Fixture(TipoCombatiente.RUNNER);
        int maximum=f.player.getVida();
        for(int i=0;i<3;i++) { f.click("atacar"); f.finish(); }
        int before=f.player.getVida();
        int enemyBefore=f.enemy.getVida();
        int normal=Math.max(1,f.enemy.ataque-f.player.defensa);
        check(f.button("curar").isEnabled(), "Curación disponible tras recibir daño");
        f.click("curar"); f.finish();
        check(f.player.getVida()==Math.min(maximum,before+maximum*30/100)-normal, "Curación30% y después contraataque");
        check(f.enemy.getVida()==enemyBefore, "Curar no golpea al enemigo");
        check(!f.button("curar").isEnabled(), "Curación entra en enfriamiento");
        f.queued("curar");
        check(!f.panel.estaAnimando(), "No se elude enfriamiento de curación");
        f.click("defender"); f.finish();
        check(!f.button("curar").isEnabled(), "Enfriamiento curación primer turno");
        f.click("defender"); f.finish();
        check(f.button("curar").isEnabled(), "Curación vuelve a estar disponible");
        f.click("curar");
        boolean reachedMax=false;
        for(int i=0;i<300 && f.panel.estaAnimando();i++) {
            f.panel.avanzarAnimacion(20);
            check(f.player.getVida()<=maximum, "Curación nunca sobrepasa máximo");
            if(f.player.getVida()==maximum) reachedMax=true;
        }
        check(reachedMax,"Se comprueba el límite de vida en el fotograma de curación");
        f.finish();
        f.click("reiniciar");
        check(f.player.getVida()==maximum && f.combat.getTurno()==1, "Reinicio tras curar restaura partida");
        check(f.button("habilidad").isEnabled() && !f.button("curar").isEnabled(),"Reinicio restaura disponibilidad");
        f.click("volver");
    }
    static void testCancelAndDefeat() {
        Fixture f=new Fixture(TipoCombatiente.RUNNER);
        f.click("habilidad");
        f.panel.avanzarAnimacion(900);
        f.click("reiniciar");
        int p=f.player.getVida(), e=f.enemy.getVida();
        f.panel.avanzarAnimacion(20000);
        check(p==f.player.getVida() && e==f.enemy.getVida() && f.combat.getTurno()==1,
                "Reinicio cancela impactos y turnos pendientes");
        check(f.finished==0,"Reinicio no notifica resultado");
        f.click("atacar"); f.panel.avanzarAnimacion(30); f.click("volver");
        f.panel.avanzarAnimacion(20000); f.queued("atacar");
        check(p==f.player.getVida() && e==f.enemy.getVida(),"Salir cancela ataques posteriores");
        check(f.back==1 && f.finished==0,"Volver no finaliza combate");

        Fixture victory=new Fixture(TipoCombatiente.MERC);
        victory.enemy.recibirDanio(victory.enemy.getVida()-1);
        p=victory.player.getVida();
        victory.click("atacar");
        boolean sawDefeat=false;
        for(int i=0;i<300 && victory.panel.estaAnimando();i++) {
            victory.panel.avanzarAnimacion(20);
            if(!victory.enemy.estaVivo() && victory.panel.estaAnimando()) {
                sawDefeat=true;
                check(victory.finished==0,"Callback espera a la animación de derrota");
            }
        }
        check(sawDefeat,"La derrota tiene tiempo de animación visible");
        check(victory.finished==1 && victory.player.getVida()==p,"Rival derrotado no contraataca, callback único");
        victory.panel.avanzarAnimacion(20000); victory.queued("atacar");
        check(victory.finished==1,"Resultado no se repite");
        for(String action:new String[]{"atacar","defender","habilidad","curar"})
            check(!victory.button(action).isEnabled(),"Acciones bloqueadas tras resultado");
        victory.click("volver");
    }
    public static void main(String[] args) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            testFourActions(); testHealing(); testCancelAndDefeat();
            ModoBatalla mode=new ModoBatalla();
            check(mode.obtenerNombreGif("Armero","Runner").equals(mode.obtenerNombreGif("Arquero","Runner")),"Armero conserva GIF de arquero");
            check(TipoCombatiente.ARQUERO.crearJugador().getNombre().equals("Armero"),"Nombre visible Armero");
        });
        System.out.println("OK: "+checks+" comprobaciones de cuatro acciones, enfriamientos, impacto, reinicio, salida y derrota.");
    }
}
