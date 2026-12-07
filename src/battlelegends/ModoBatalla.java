package battlelegends;

import java.awt.Component;
import java.awt.Frame;
import java.awt.GridLayout;
import java.net.URL;
import java.util.Locale;
import java.util.Scanner;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.ImageIcon;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;

public class ModoBatalla {
    private static class CombatienteBase extends Personaje {
        public CombatienteBase(String nombre, String rol, int vida, int ataque, int defensa) {
            super(nombre, rol, vida, ataque, defensa);
        }
    }

    private Personaje jugadorSeleccionado;
    private Personaje enemigoSeleccionado;
    private String dificultad = "Normal";
    private Combate combateActual;
    private boolean goreActivado;
    private Escenario escenarioSeleccionado;

    // GIFs de Runner / Retrunner (ejecución y desintegración)
    private static final String GIF_RUNNER_DERROTA_MERC = "Ejecución digital en ciudad neón (1).gif";
    private static final String GIF_RUNNER_DERROTA_ARQUERO = "Desintegración digital en la ciudad cyberpunk (1).gif";

    // GIFs de Merc
    private static final String GIF_MERC_DERROTA_ARQUERO = "Combate cyberpunk_ caída del arquero (1).gif";
    private static final String GIF_MERC_DERROTA_RUNNER = "Combo cibernético en la ciudad neón (1).gif";

    // GIFs de Arquero
    private static final String GIF_ARQUERO_DERROTA_RUNNER = "Mori_duelo_neon.gif";
    private static final String GIF_ARQUERO_DERROTA_MERC = "Duelo neón_ caída del guerrero (1).gif";

    public ModoBatalla() {
        this.goreActivado = false;
    }

    public ModoBatalla(boolean goreActivado) {
        this.goreActivado = goreActivado;
    }

    public void configurarGore(boolean activar) {
        this.goreActivado = activar;
    }

    public boolean isGoreActivado() {
        return goreActivado;
    }

    public void solicitarOpcionGore(Scanner scanner) {
        while (true) {
            System.out.print("¿Deseas activar la opción GORE para ver las animaciones? (S/N): ");
            String respuesta = scanner.nextLine().trim().toLowerCase();
            if (respuesta.equals("s") || respuesta.equals("si") || respuesta.equals("sí")) {
                this.goreActivado = true;
                System.out.println("Opción Gore: SÍ (animaciones activadas).");
                break;
            } else if (respuesta.equals("n") || respuesta.equals("no")) {
                this.goreActivado = false;
                System.out.println("Opción Gore: NO (no se mostrarán animaciones).");
                break;
            } else {
                System.out.println("Entrada no válida. Escribe 'S' para Sí o 'N' para No.");
            }
        }
    }

    public void seleccionarPersonajes(Personaje jugador, Personaje enemigo) {
        this.jugadorSeleccionado = jugador;
        this.enemigoSeleccionado = enemigo;
    }

    public void seleccionarDificultad(String dificultad) {
        this.dificultad = "Fácil".equals(dificultad) || "Difícil".equals(dificultad)
                ? dificultad : "Normal";
    }

    public void mostrarSeleccion() {
        if (!SwingUtilities.isEventDispatchThread()) {
            SwingUtilities.invokeLater(this::mostrarSeleccion);
            return;
        }

        JComboBox<TipoCombatiente> jugador = new JComboBox<>(TipoCombatiente.values());
        JComboBox<TipoCombatiente> enemigo = new JComboBox<>(TipoCombatiente.values());
        enemigo.setSelectedItem(TipoCombatiente.ARQUERO);
        JComboBox<Escenario> escenario = new JComboBox<>(CatalogoEscenarios.crearEscenarios());
        JComboBox<String> nivel = new JComboBox<>(new String[] {"Fácil", "Normal", "Difícil"});
        nivel.setSelectedItem(dificultad);
        JCheckBox gore = new JCheckBox("Activar animación final", goreActivado);

        JPanel seleccion = new JPanel(new GridLayout(0, 2, 12, 12));
        seleccion.add(new JLabel("Tu personaje:"));
        seleccion.add(jugador);
        seleccion.add(new JLabel("Rival:"));
        seleccion.add(enemigo);
        seleccion.add(new JLabel("Escenario:"));
        seleccion.add(escenario);
        seleccion.add(new JLabel("Dificultad:"));
        seleccion.add(nivel);
        seleccion.add(new JLabel("Gore:"));
        seleccion.add(gore);

        String[] opciones = {"Iniciar batalla", "Volver al menú"};
        int respuesta = JOptionPane.showOptionDialog(null, seleccion,
                "BATTLE LEGENDS - Preparar batalla", JOptionPane.DEFAULT_OPTION,
                JOptionPane.PLAIN_MESSAGE, null, opciones, opciones[0]);
        if (respuesta != 0) {
            return;
        }

        seleccionarDificultad((String) nivel.getSelectedItem());
        configurarGore(gore.isSelected());
        prepararEnfrentamiento((TipoCombatiente) jugador.getSelectedItem(),
                (TipoCombatiente) enemigo.getSelectedItem(), (Escenario) escenario.getSelectedItem());
        mostrarCombate();
    }

    Combate prepararEnfrentamiento(TipoCombatiente jugador, TipoCombatiente enemigo,
            Escenario escenario) {
        seleccionarPersonajes(jugador.crearJugador(), enemigo.crearRival(dificultad));
        escenarioSeleccionado = escenario;
        combateActual = new Combate(jugadorSeleccionado, enemigoSeleccionado);
        combateActual.iniciarCombate();
        return combateActual;
    }

    private void mostrarCombate() {
        JDialog ventana = new JDialog((Frame) null,
                "BATTLE LEGENDS - " + escenarioSeleccionado.getNombre() + " - " + dificultad, true);
        ventana.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        PanelBatalla panel = new PanelBatalla(combateActual, escenarioSeleccionado, ventana::dispose,
                ganador -> {
                    registrarResultado();
                    if (goreActivado) {
                        mostrarGifPorResultado(ventana);
                    }
                });
        ventana.setContentPane(panel);
        ventana.pack();
        ventana.setMinimumSize(ventana.getSize());
        ventana.setResizable(true);
        ventana.setLocationRelativeTo(null);
        ventana.setVisible(true);
    }

    public void iniciarEnfrentamiento() {
        if (jugadorSeleccionado == null) {
            jugadorSeleccionado = new CombatienteBase("Runner", "Runner", 100, 22, 8);
        }
        if (enemigoSeleccionado == null) {
            enemigoSeleccionado = new CombatienteBase("Armero", "Armero", 100, 18, 6);
        }

        combateActual = new Combate(jugadorSeleccionado, enemigoSeleccionado);
        combateActual.iniciarCombate();

        while (combateActual.verificarGanador() == null) {
            combateActual.procesarTurno();
        }

        registrarResultado();

        if (goreActivado) {
            mostrarGifPorResultado();
        } else {
            System.out.println("Opción Gore desactivada: no se muestran animaciones.");
        }
    }

    private boolean esRunner(String rol) {
        return rol.contains("runner") || rol.contains("retrunner");
    }

    private boolean esArquero(String rol) {
        return rol.contains("arque") || rol.contains("armero");
    }

    private boolean esMerc(String rol) {
        return rol.contains("merc");
    }

    private void mostrarGifPorResultado() {
        mostrarGifPorResultado(null);
    }

    private void mostrarGifPorResultado(Component padre) {
        if (combateActual == null) {
            return;
        }
        Personaje ganador = combateActual.verificarGanador();
        if (ganador == null) {
            return;
        }

        Personaje perdedor = (ganador == jugadorSeleccionado) ? enemigoSeleccionado : jugadorSeleccionado;
        String gifAUsar = obtenerNombreGif(ganador.getRol(), perdedor.getRol());

        if (gifAUsar == null) {
            System.out.println("No hay GIF Gore configurado para " + ganador.getRol() + " derrotando a " + perdedor.getRol() + ".");
            return;
        }

        URL recurso = localizarGif(gifAUsar);
        if (recurso == null) {
            System.out.println("Aviso: No se encontró el GIF " + gifAUsar);
            return;
        }
        ImageIcon animacion = new ImageIcon(recurso);
        if (animacion.getIconWidth() <= 0 || animacion.getIconHeight() <= 0) {
            System.out.println("Aviso: No se pudo abrir el GIF " + gifAUsar);
            return;
        }

        System.out.println("Mostrando animación Gore: " + gifAUsar);
        Runnable mostrar = () -> JOptionPane.showMessageDialog(padre, new JLabel(animacion),
                "Battle Legends - " + ganador.getRol() + " derrota a " + perdedor.getRol(),
                JOptionPane.PLAIN_MESSAGE);
        if (SwingUtilities.isEventDispatchThread()) {
            mostrar.run();
        } else {
            SwingUtilities.invokeLater(mostrar);
        }
    }

    String obtenerNombreGif(String ganador, String perdedor) {
        String rolGanador = ganador.toLowerCase(Locale.ROOT);
        String rolPerdedor = perdedor.toLowerCase(Locale.ROOT);
        if (esRunner(rolGanador) && esMerc(rolPerdedor)) {
            return GIF_RUNNER_DERROTA_MERC;
        }
        if (esRunner(rolGanador) && esArquero(rolPerdedor)) {
            return GIF_RUNNER_DERROTA_ARQUERO;
        }
        if (esMerc(rolGanador) && esArquero(rolPerdedor)) {
            return GIF_MERC_DERROTA_ARQUERO;
        }
        if (esMerc(rolGanador) && esRunner(rolPerdedor)) {
            return GIF_MERC_DERROTA_RUNNER;
        }
        if (esArquero(rolGanador) && esRunner(rolPerdedor)) {
            return GIF_ARQUERO_DERROTA_RUNNER;
        }
        if (esArquero(rolGanador) && esMerc(rolPerdedor)) {
            return GIF_ARQUERO_DERROTA_MERC;
        }
        return null;
    }

    URL localizarGif(String nombre) {
        return RecursosJuego.localizar("/battlelegends/gifs/" + nombre);
    }

    public void registrarResultado() {
        if (combateActual == null) {
            return;
        }
        Personaje ganador = combateActual.verificarGanador();
        if (ganador != null) {
            System.out.println("Ganador del enfrentamiento: " + ganador.getNombre()
                    + " [" + ganador.getRol() + "] (Dificultad: "
                    + (dificultad != null ? dificultad : "Normal") + ")");
        }
    }
}
