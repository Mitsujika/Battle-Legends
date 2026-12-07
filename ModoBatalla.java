package battlelegends;

import java.io.File;
import java.util.Scanner;
import javax.swing.ImageIcon;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.SwingUtilities;

public class ModoBatalla {
    private static class CombatienteBase extends Personaje {
        public CombatienteBase(String nombre, String rol, int vida, int ataque, int defensa) {
            super(nombre, rol, vida, ataque, defensa);
        }
    }

    private Personaje jugadorSeleccionado;
    private Personaje enemigoSeleccionado;
    private String dificultad;
    private Combate combateActual;
    private boolean goreActivado;

    private static final String CARPETA_GIFS = "gifs" + File.separator;

    // GIFs de Runner / Retrunner (ejecución y desintegración)
    private static final String GIF_RUNNER_DERROTA_MERC = "Ejecución digital en ciudad neón (1)_2.gif";
    private static final String GIF_RUNNER_DERROTA_ARQUERO = "Desintegración digital en la ciudad cyberpunk (1)_3.gif";

    // GIFs de Merc
    private static final String GIF_MERC_DERROTA_ARQUERO = "Combate cyberpunk_ caída del arquero (1)_3.gif";
    private static final String GIF_MERC_DERROTA_RUNNER = "Combo cibernético en la ciudad neón (1)_2.gif";

    // GIFs de Arquero
    private static final String GIF_ARQUERO_DERROTA_RUNNER = "Mori_duelo_neon_2.gif";
    private static final String GIF_ARQUERO_DERROTA_MERC = "Duelo neón_ caída del guerrero (1)_4.gif";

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
        this.dificultad = dificultad;
    }

    public void iniciarEnfrentamiento() {
        if (jugadorSeleccionado == null) {
            jugadorSeleccionado = new CombatienteBase("Runner", "Runner", 100, 22, 8);
        }
        if (enemigoSeleccionado == null) {
            enemigoSeleccionado = new CombatienteBase("Arquero", "Arquero", 100, 18, 6);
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
        return rol.contains("arque");
    }

    private boolean esMerc(String rol) {
        return rol.contains("merc");
    }

    private void mostrarGifPorResultado() {
        if (combateActual == null) {
            return;
        }
        Personaje ganador = combateActual.verificarGanador();
        if (ganador == null) {
            return;
        }

        Personaje perdedor = (ganador == jugadorSeleccionado) ? enemigoSeleccionado : jugadorSeleccionado;
        String rolGanador = ganador.getRol().toLowerCase();
        String rolPerdedor = perdedor.getRol().toLowerCase();

        String gifAUsar = null;

        if (esRunner(rolGanador) && esMerc(rolPerdedor)) {
            gifAUsar = GIF_RUNNER_DERROTA_MERC;
        } else if (esRunner(rolGanador) && esArquero(rolPerdedor)) {
            gifAUsar = GIF_RUNNER_DERROTA_ARQUERO;
        } else if (esMerc(rolGanador) && esArquero(rolPerdedor)) {
            gifAUsar = GIF_MERC_DERROTA_ARQUERO;
        } else if (esMerc(rolGanador) && esRunner(rolPerdedor)) {
            gifAUsar = GIF_MERC_DERROTA_RUNNER;
        } else if (esArquero(rolGanador) && esRunner(rolPerdedor)) {
            gifAUsar = GIF_ARQUERO_DERROTA_RUNNER;
        } else if (esArquero(rolGanador) && esMerc(rolPerdedor)) {
            gifAUsar = GIF_ARQUERO_DERROTA_MERC;
        }

        if (gifAUsar == null) {
            System.out.println("No hay GIF Gore configurado para " + ganador.getRol() + " derrotando a " + perdedor.getRol() + ".");
            return;
        }

        File archivoGif = new File(CARPETA_GIFS + gifAUsar);
        if (!archivoGif.exists()) {
            System.out.println("Aviso: No se encontró el GIF en -> " + archivoGif.getAbsolutePath());
            return;
        }

        System.out.println("Mostrando animación Gore: " + gifAUsar);
        SwingUtilities.invokeLater(() -> {
            JFrame ventana = new JFrame("Battle Legends - " + ganador.getRol() + " derrota a " + perdedor.getRol());
            ventana.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
            JLabel etiquetaGif = new JLabel(new ImageIcon(archivoGif.getPath()));
            ventana.add(etiquetaGif);
            ventana.pack();
            ventana.setLocationRelativeTo(null);
            ventana.setVisible(true);
        });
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
