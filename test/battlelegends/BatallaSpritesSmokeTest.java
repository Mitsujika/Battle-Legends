package battlelegends;

import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.event.ActionEvent;
import java.awt.image.BufferedImage;
import java.io.File;
import java.lang.reflect.Field;
import java.net.URL;
import java.util.HashSet;
import java.util.Set;
import javax.imageio.ImageIO;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JProgressBar;
import javax.swing.SwingUtilities;

public final class BatallaSpritesSmokeTest {
    private static int checks;
    private static int matches;
    private static int victories;
    private static int defeats;
    private static final Set<String> scenarios = new HashSet<>();

    private static void check(boolean condition, String message) {
        checks++;
        if (!condition) throw new AssertionError(message);
    }

    private static Component find(Container root, String name) {
        for (Component component : root.getComponents()) {
            if (name.equals(component.getName())) return component;
            if (component instanceof Container) {
                Component result = find((Container) component, name);
                if (result != null) return result;
            }
        }
        return null;
    }

    private static boolean hasLabel(Container root, String text) {
        for (Component component : root.getComponents()) {
            if (component instanceof JLabel && text.equals(((JLabel) component).getText())) return true;
            if (component instanceof Container && hasLabel((Container) component, text)) return true;
        }
        return false;
    }

    private static int imageCount(Container root) {
        int count = 0;
        for (Component component : root.getComponents()) {
            if (component instanceof JLabel) {
                var icon = ((JLabel) component).getIcon();
                if (icon instanceof ImageIcon && icon.getIconWidth() > 0 && icon.getIconHeight() > 0) count++;
            }
            if (component instanceof Container) count += imageCount((Container) component);
        }
        return count;
    }

    private static void verifyBars(PanelBatalla panel, Combate battle, int playerMax, int enemyMax) {
        JProgressBar player = (JProgressBar) find(panel, "vida-jugador");
        JProgressBar enemy = (JProgressBar) find(panel, "vida-enemigo");
        check(player.getMaximum() == playerMax && enemy.getMaximum() == enemyMax, "Máximos de vida incorrectos");
        check(player.getValue() == battle.getParticipante1().getVida(), "Barra del jugador desincronizada");
        check(enemy.getValue() == battle.getParticipante2().getVida(), "Barra del enemigo desincronizada");
        check(player.getString().equals(player.getValue() + " / " + playerMax + " PV"), "Texto de vida del jugador incorrecto");
        check(enemy.getString().equals(enemy.getValue() + " / " + enemyMax + " PV"), "Texto de vida del enemigo incorrecto");
    }

    private static void clickTurn(PanelBatalla panel, Combate battle, int playerMax, int enemyMax) {
        Personaje player = battle.getParticipante1();
        Personaje enemy = battle.getParticipante2();
        int previousTurn = battle.getTurno();
        int expectedEnemy = Math.max(0, enemy.getVida() - Math.max(1, player.ataque - enemy.defensa));
        int expectedPlayer = expectedEnemy == 0 ? player.getVida()
                : Math.max(0, player.getVida() - Math.max(1, enemy.ataque - player.defensa));
        ((JButton) find(panel, "atacar")).doClick(0);
        terminarAnimacion(panel);
        check(player.getVida() == expectedPlayer, "Daño al jugador incorrecto");
        check(enemy.getVida() == expectedEnemy, "Daño al enemigo incorrecto");
        check(battle.getTurno() == previousTurn + 1, "Debe avanzar exactamente un turno por clic");
        check(((JLabel) find(panel, "registro-batalla")).getText().startsWith("Turno " + previousTurn + ":"),
                "Registro del turno incorrecto");
        verifyBars(panel, battle, playerMax, enemyMax);
    }

    private static void terminarAnimacion(PanelBatalla panel) {
        int steps = 0;
        while (panel.estaAnimando() && steps++ < 200) panel.avanzarAnimacion(100);
        check(!panel.estaAnimando(), "El turno animado debe finalizar");
    }

    private static void playMatch(PanelBatalla panel, Combate battle, int playerMax, int enemyMax) {
        int clicks = 0;
        while (battle.verificarGanador() == null && clicks < 250) {
            clickTurn(panel, battle, playerMax, enemyMax);
            clicks++;
        }
        check(battle.verificarGanador() != null, "El combate debe terminar en un número finito de turnos");
        matches++;
        JButton attack = (JButton) find(panel, "atacar");
        check(!attack.isEnabled(), "Atacar debe desactivarse al terminar");
        JLabel status = (JLabel) find(panel, "estado-batalla");
        if (battle.verificarGanador() == battle.getParticipante1()) {
            victories++;
            check(status.getText().startsWith("¡Victoria!"), "Falta el estado de victoria");
        } else {
            defeats++;
            check(status.getText().startsWith("Derrota."), "Falta el estado de derrota");
        }
    }

    private static void testMatches() {
        Escenario[] available = CatalogoEscenarios.crearEscenarios();
        int caseNumber = 0;
        for (String difficulty : new String[] {"Fácil", "Normal", "Difícil"}) {
            for (TipoCombatiente playerType : TipoCombatiente.values()) {
                for (TipoCombatiente enemyType : TipoCombatiente.values()) {
                    Escenario scenario = available[caseNumber++ % available.length];
                    scenarios.add(scenario.getNombre());
                    ModoBatalla mode = new ModoBatalla();
                    mode.seleccionarDificultad(difficulty);
                    Combate battle = mode.prepararEnfrentamiento(playerType, enemyType, scenario);
                    check(battle.getParticipante1() != battle.getParticipante2(), "Los combatientes deben ser objetos distintos");
                    check(battle.getTurno() == 1 && battle.verificarGanador() == null, "El combate debe empezar activo en turno 1");
                    int playerMax = battle.getParticipante1().getVida();
                    int enemyMax = battle.getParticipante2().getVida();
                    int[] callback = {0, 0};
                    PanelBatalla panel = new PanelBatalla(battle, scenario, () -> callback[1]++, winner -> {
                        check(SwingUtilities.isEventDispatchThread(), "La notificación debe ocurrir en el EDT");
                        check(winner == battle.verificarGanador(), "La notificación debe identificar al ganador real");
                        callback[0]++;
                    });
                    check(hasLabel(panel, scenario.getNombre()), "El escenario seleccionado debe ser visible");
                    check(imageCount(panel) == 0, "El fondo de batalla se pinta en el panel y no como tarjeta ImageIcon");
                    check(panel.getPreferredSize().height < 730, "El panel de batalla debe caber en pantalla habitual");
                    verifyBars(panel, battle, playerMax, enemyMax);
                    JButton attack = (JButton) find(panel, "atacar");
                    JButton restart = (JButton) find(panel, "reiniciar");
                    JButton back = (JButton) find(panel, "volver");

                    // Resetear a mitad de una partida también debe restaurar todo el estado.
                    clickTurn(panel, battle, playerMax, enemyMax);
                    restart.doClick(0);
                    check(battle.getTurno() == 1 && battle.getParticipante1().getVida() == playerMax
                            && battle.getParticipante2().getVida() == enemyMax, "Reinicio parcial incorrecto");
                    check(callback[0] == 0 && attack.isEnabled(), "Reiniciar una partida activa no debe finalizarla");
                    verifyBars(panel, battle, playerMax, enemyMax);

                    playMatch(panel, battle, playerMax, enemyMax);
                    check(callback[0] == 1, "El resultado debe notificarse una sola vez");
                    int finalTurn = battle.getTurno();
                    int finalPlayer = battle.getParticipante1().getVida();
                    int finalEnemy = battle.getParticipante2().getVida();
                    attack.doClick(0);
                    for (var listener : attack.getActionListeners()) {
                        listener.actionPerformed(new ActionEvent(attack, ActionEvent.ACTION_PERFORMED, "queued"));
                    }
                    check(battle.getTurno() == finalTurn && battle.getParticipante1().getVida() == finalPlayer
                            && battle.getParticipante2().getVida() == finalEnemy, "Una acción posterior al final debe ignorarse");
                    check(callback[0] == 1, "Las acciones posteriores no deben repetir el resultado");

                    restart.doClick(0);
                    check(battle.getTurno() == 1 && battle.verificarGanador() == null && attack.isEnabled(),
                            "Reiniciar tras acabar debe abrir una nueva partida");
                    check(battle.getParticipante1().getVida() == playerMax && battle.getParticipante2().getVida() == enemyMax,
                            "El reinicio final debe restaurar las vidas máximas");
                    check(((JLabel) find(panel, "registro-batalla")).getText().startsWith("Batalla reiniciada."),
                            "El registro debe explicar que se reinició");
                    verifyBars(panel, battle, playerMax, enemyMax);
                    playMatch(panel, battle, playerMax, enemyMax);
                    check(callback[0] == 2, "La revancha debe notificar su propio resultado");
                    back.doClick(0);
                    check(callback[1] == 1, "Volver debe ejecutar la acción de regreso");
                }
            }
        }
        check(scenarios.size() == 3, "Deben comprobarse los tres escenarios");
        check(victories > 0 && defeats > 0, "Deben cubrirse victorias y derrotas");
    }

    private static void testConfigurationAndMenu() throws Exception {
        Configuracion configuration = new Configuracion();
        check("Normal".equals(configuration.getDificultad()) && !configuration.isGoreActivado(), "Configuración inicial incorrecta");
        configuration.cambiarDificultad("Difícil");
        configuration.activarGore();
        ModoBatalla battleMode = new ModoBatalla(configuration.isGoreActivado());
        battleMode.seleccionarDificultad(configuration.getDificultad());
        check(battleMode.isGoreActivado(), "Gore debe conservarse al preparar la batalla");
        Escenario scenario = CatalogoEscenarios.crearEscenarios()[0];
        Combate difficult = battleMode.prepararEnfrentamiento(TipoCombatiente.RUNNER, TipoCombatiente.MERC, scenario);
        check(difficult.getParticipante2().getVida() == 144 && difficult.getParticipante2().ataque == 23
                && difficult.getParticipante2().defensa == 11, "Difícil debe ajustar las estadísticas del rival");
        battleMode.seleccionarDificultad("Fácil");
        Combate easy = battleMode.prepararEnfrentamiento(TipoCombatiente.RUNNER, TipoCombatiente.MERC, scenario);
        check(easy.getParticipante2().getVida() == 96 && easy.getParticipante2().ataque == 17
                && easy.getParticipante2().defensa == 8, "Fácil debe ajustar las estadísticas del rival");
        check(easy.getParticipante1() != difficult.getParticipante1()
                && easy.getParticipante2() != difficult.getParticipante2(), "Cada nueva batalla debe crear combatientes nuevos");
        battleMode.seleccionarDificultad(null);
        Combate normal = battleMode.prepararEnfrentamiento(TipoCombatiente.RUNNER, TipoCombatiente.MERC, scenario);
        check(normal.getParticipante2().getVida() == 120 && normal.getParticipante2().ataque == 20
                && normal.getParticipante2().defensa == 10, "Dificultad desconocida debe usar Normal");
        configuration.desactivarGore();
        battleMode.configurarGore(configuration.isGoreActivado());
        check(!battleMode.isGoreActivado(), "Gore debe poder desactivarse");

        class MenuSpy extends MenuPrincipal {
            int calls;
            @Override public void abrirModoBatalla() { calls++; }
        }
        MenuSpy menu = new MenuSpy();
        Field option = MenuPrincipal.class.getDeclaredField("opcion");
        option.setAccessible(true);
        option.setInt(menu, 1);
        menu.seleccionarModo();
        check(menu.calls == 1, "La opción 1 del menú debe abrir Modo Batalla");
        option.setInt(menu, -1);
        menu.seleccionarModo();
        option.setInt(menu, 5); // Salir: Logros se añadió antes en el menú.
        menu.seleccionarModo();
        check(menu.calls == 1, "Cerrar o salir del menú no debe abrir una batalla");
    }

    private static void testGifs(String protocol) {
        ModoBatalla mode = new ModoBatalla();
        Set<String> files = new HashSet<>();
        for (String winner : new String[] {"Runner", "Merc", "Arquero"}) {
            for (String loser : new String[] {"Runner", "Merc", "Arquero"}) {
                String filename = mode.obtenerNombreGif(winner, loser);
                if (winner.equals(loser)) {
                    check(filename == null, "No debe inventarse un GIF para roles iguales");
                    continue;
                }
                check(filename != null, "Falta animación para " + winner + " / " + loser);
                files.add(filename);
                URL url = mode.localizarGif(filename);
                check(url != null && protocol.equals(url.getProtocol()), "GIF no cargado desde " + protocol + ": " + filename);
                ImageIcon image = new ImageIcon(url);
                check(image.getIconWidth() > 0 && image.getIconHeight() > 0, "GIF no decodificable: " + filename);
            }
        }
        check(files.size() == 6, "Deben existir seis animaciones distintas");
        check(mode.localizarGif("no-existe.gif") == null, "Un GIF ausente debe devolver null");
        check(mode.obtenerNombreGif("RUNNER", "MERC").equals(mode.obtenerNombreGif("Runner", "Merc")),
                "Los roles del GIF no deben depender de mayúsculas");
    }

    private static void layout(Container root) {
        root.doLayout();
        for (Component child : root.getComponents()) if (child instanceof Container) layout((Container) child);
    }

    private static void render(String path) throws Exception {
        ModoBatalla mode = new ModoBatalla();
        Escenario scenario = CatalogoEscenarios.crearEscenarios()[1];
        Combate battle = mode.prepararEnfrentamiento(TipoCombatiente.RUNNER, TipoCombatiente.ARQUERO, scenario);
        PanelBatalla panel = new PanelBatalla(battle, scenario, () -> {}, winner -> {});
        ((JButton) find(panel, "atacar")).doClick(0);
        terminarAnimacion(panel);
        ((JButton) find(panel, "atacar")).doClick(0);
        terminarAnimacion(panel);
        Dimension dimension = panel.getPreferredSize();
        panel.setSize(dimension);
        layout(panel);
        BufferedImage image = new BufferedImage(dimension.width, dimension.height, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = image.createGraphics();
        panel.printAll(graphics);
        graphics.dispose();
        ImageIO.write(image, "png", new File(path));
        System.out.println("Renderizado de batalla: " + dimension.width + "x" + dimension.height + " -> " + path);
    }

    public static void main(String[] args) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            try {
                testConfigurationAndMenu();
                testMatches();
                testGifs(args[0]);
                render(args[1]);
            } catch (Exception exception) {
                throw new RuntimeException(exception);
            }
        });
        System.out.println("OK: " + checks + " comprobaciones; " + matches + " partidas completas; "
                + victories + " victorias, " + defeats + " derrotas; tres escenarios; seis GIF desde " + args[0] + ".");
    }
}
