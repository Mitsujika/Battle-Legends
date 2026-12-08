package battlelegends;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Dialog;
import java.awt.Dimension;
import java.awt.Frame;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.GridLayout;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.Toolkit;
import java.awt.Window;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.net.URL;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Scanner;
import javax.swing.JButton;
import javax.swing.BorderFactory;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.ImageIcon;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import battlelegends.logros.Logro;
import battlelegends.logros.ProgresoJuego;
import battlelegends.logros.ResultadoBatalla;

public class ModoBatalla {
    private Personaje jugadorSeleccionado;
    private Personaje enemigoSeleccionado;
    private String dificultad = "Normal";
    private Combate combateActual;
    private boolean goreActivado;
    private Escenario escenarioSeleccionado;
    private final Configuracion configuracionCompartida;
    private String errorGuardado;
    private String errorPreferencias;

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
        this(false);
    }

    public ModoBatalla(boolean goreActivado) {
        this.goreActivado = goreActivado;
        this.configuracionCompartida = null;
    }

    /** Comparte la elección del menú y conserva la reproducción automática entre sesiones. */
    public ModoBatalla(Configuracion configuracion) {
        this.configuracionCompartida = Objects.requireNonNull(configuracion, "La configuración es obligatoria");
        this.goreActivado = configuracion.isGoreActivado();
        seleccionarDificultad(configuracion.getDificultad());
    }

    public void configurarGore(boolean activar) {
        this.goreActivado = activar;
        errorPreferencias = null;
        if (configuracionCompartida == null) return;
        if (activar) configuracionCompartida.activarGore();
        else configuracionCompartida.desactivarGore();
        try {
            // La selección de batalla no reemplaza volumen ni dificultad guardados.
            ProgresoJuego.instancia().guardarConfiguracion(Map.of("gore", Boolean.toString(activar)));
        } catch (IllegalStateException error) {
            errorPreferencias = "La elección se mantiene en esta sesión, pero no se pudo guardar.\n"
                    + error.getMessage();
            System.err.println(errorPreferencias);
        }
    }

    public boolean isGoreActivado() {
        return goreActivado;
    }

    public String getErrorGuardado() {
        return errorGuardado;
    }

    String getErrorPreferencias() {
        return errorPreferencias;
    }

    public void solicitarOpcionGore(Scanner scanner) {
        while (true) {
            System.out.print("¿Reproducir automáticamente la cinemática final (Gore)? (S/N): ");
            String respuesta = scanner.nextLine().trim().toLowerCase();
            if (respuesta.equals("s") || respuesta.equals("si") || respuesta.equals("sí")) {
                configurarGore(true);
                System.out.println("Cinemática final automática activada. Los personajes siempre se animan.");
                break;
            } else if (respuesta.equals("n") || respuesta.equals("no")) {
                configurarGore(false);
                System.out.println("Cinemática final automática desactivada. Los personajes siguen animados.");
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
        JCheckBox gore = new JCheckBox("Reproducir automáticamente", goreActivado);
        gore.setName("animacion-final-automatica");
        gore.setOpaque(false);
        gore.setForeground(TemaJuego.TEXTO);
        gore.setFont(TemaJuego.fuente(Font.PLAIN, 13));
        gore.setToolTipText("Al terminar podrás ver o repetir la cinemática disponible aunque esta opción esté desactivada.");
        for (JComboBox<?> combo : new JComboBox<?>[] {jugador, enemigo, escenario, nivel}) {
            TemaJuego.estilizarCombo(combo);
        }

        JPanel seleccion = new JPanel(new GridLayout(0, 2, 12, 12));
        seleccion.setOpaque(false);
        seleccion.add(etiquetaSeleccion("Tu personaje"));
        seleccion.add(jugador);
        seleccion.add(etiquetaSeleccion("Rival"));
        seleccion.add(enemigo);
        seleccion.add(etiquetaSeleccion("Escenario"));
        seleccion.add(escenario);
        seleccion.add(etiquetaSeleccion("Dificultad"));
        seleccion.add(nivel);
        seleccion.add(etiquetaSeleccion("Cinemática final (Gore)"));
        seleccion.add(gore);

        JLabel disponibilidad = new JLabel();
        disponibilidad.setName("disponibilidad-animacion-final");
        disponibilidad.setForeground(TemaJuego.SECUNDARIO);
        disponibilidad.setFont(TemaJuego.fuente(Font.PLAIN, 12));
        Runnable describirAnimacion = () -> disponibilidad.setText(jugador.getSelectedItem() == enemigo.getSelectedItem()
                ? "<html><body style='width:430px'>Este duelo no tiene una cinemática final propia porque ambos personajes son iguales. "
                        + "Sus ataques, habilidades y derrota sí se animan.</body></html>"
                : "<html><body style='width:430px'>Este duelo tiene una cinemática final. Al terminar podrás verla o repetirla "
                        + "con el botón Ver animación.</body></html>");
        jugador.addActionListener(event -> describirAnimacion.run());
        enemigo.addActionListener(event -> describirAnimacion.run());
        describirAnimacion.run();
        JPanel contenido = TemaJuego.panelTarjeta(new BorderLayout(0, 18));
        JPanel cabecera = new JPanel(new BorderLayout(0, 9));
        cabecera.setOpaque(false);
        JLabel titulo = new JLabel("Prepara tu combate");
        titulo.setForeground(TemaJuego.TEXTO);
        titulo.setFont(TemaJuego.fuente(Font.BOLD, 24));
        JLabel detalle = new JLabel("<html>Elige tu personaje, rival y escenario.<br>"
                + "Los personajes siempre se animan durante la batalla.</html>");
        detalle.setForeground(TemaJuego.SECUNDARIO);
        detalle.setFont(TemaJuego.fuente(Font.PLAIN, 13));
        cabecera.add(titulo, BorderLayout.NORTH);
        cabecera.add(detalle, BorderLayout.CENTER);
        contenido.add(cabecera, BorderLayout.NORTH);
        contenido.add(seleccion, BorderLayout.CENTER);
        contenido.add(disponibilidad, BorderLayout.SOUTH);

        String[] opciones = {"Iniciar batalla", "Volver al menú"};
        JOptionPane selector = new JOptionPane(contenido, JOptionPane.PLAIN_MESSAGE,
                JOptionPane.DEFAULT_OPTION, null, opciones, opciones[0]);
        JDialog dialogo = selector.createDialog(null, "BATTLE LEGENDS - Preparar batalla");
        estilizarOpciones(dialogo, opciones[0], opciones[1]);
        dialogo.pack();
        dialogo.setLocationRelativeTo(null);
        dialogo.setVisible(true);
        Object respuesta = selector.getValue();
        dialogo.dispose();
        if (!opciones[0].equals(respuesta)) {
            return;
        }

        seleccionarDificultad((String) nivel.getSelectedItem());
        configurarGore(gore.isSelected());
        if (errorPreferencias != null) {
            JOptionPane.showMessageDialog(null, errorPreferencias,
                    "Preferencia de animación", JOptionPane.WARNING_MESSAGE);
        }
        prepararEnfrentamiento((TipoCombatiente) jugador.getSelectedItem(),
                (TipoCombatiente) enemigo.getSelectedItem(), (Escenario) escenario.getSelectedItem());
        mostrarCombate();
    }

    private static JLabel etiquetaSeleccion(String texto) {
        JLabel etiqueta = new JLabel(texto);
        etiqueta.setForeground(TemaJuego.TEXTO);
        etiqueta.setFont(TemaJuego.fuente(Font.BOLD, 13));
        return etiqueta;
    }

    private static void estilizarOpciones(Container raiz, String principal, String secundaria) {
        for (Component componente : raiz.getComponents()) {
            if (componente instanceof JButton boton
                    && (principal.equals(boton.getText()) || secundaria.equals(boton.getText()))) {
                TemaJuego.estilizarBoton(boton, principal.equals(boton.getText()));
            } else if (componente instanceof Container contenedor) {
                estilizarOpciones(contenedor, principal, secundaria);
            }
        }
    }

    Combate prepararEnfrentamiento(TipoCombatiente jugador, TipoCombatiente enemigo,
            Escenario escenario) {
        seleccionarPersonajes(jugador.crearJugador(), enemigo.crearRival(dificultad));
        errorGuardado = null;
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
                    List<Logro> nuevos = registrarResultado();
                    String gif = nombreGifDelResultado();
                    if (ventana.getContentPane() instanceof PanelBatalla actual) {
                        actual.mostrarProgreso(nuevos, errorGuardado);
                        actual.configurarAnimacionFinal(gif != null && localizarGif(gif) != null
                                ? () -> mostrarGifPorResultado(ventana) : null);
                    }
                    if (goreActivado && gif != null) {
                        mostrarGifPorResultado(ventana);
                    }
                });
        ventana.setContentPane(panel);
        ventana.pack();
        ventana.setMinimumSize(ventana.getSize());
        ventana.setResizable(true);
        ventana.setLocationRelativeTo(null);
        MusicaBatalla musica = new MusicaBatalla(escenarioSeleccionado,
                configuracionCompartida == null ? 70 : configuracionCompartida.getVolumen(),
                mensaje -> {
                    panel.setToolTipText("Música no disponible. " + mensaje);
                    System.err.println("[Música de batalla] " + mensaje);
                });
        ventana.addWindowListener(new WindowAdapter() {
            @Override
            public void windowOpened(WindowEvent evento) {
                musica.iniciar();
            }

            @Override
            public void windowClosed(WindowEvent evento) {
                musica.close();
            }
        });
        try {
            ventana.setVisible(true);
        } finally {
            musica.close();
        }
    }

    public void iniciarEnfrentamiento() {
        if (jugadorSeleccionado == null) {
            jugadorSeleccionado = new Jugador("Runner", "Runner", 100, 22, 8);
        }
        if (enemigoSeleccionado == null) {
            enemigoSeleccionado = new Enemigo("Armero", "Armero", 100, 18, 6, "Normal");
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
            System.out.println("Cinemática final automática desactivada; las animaciones de combate permanecen activas.");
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
        String gifAUsar = nombreGifDelResultado();
        if (gifAUsar == null) return;
        Personaje ganador = combateActual.verificarGanador();
        Personaje perdedor = ganador == jugadorSeleccionado ? enemigoSeleccionado : jugadorSeleccionado;

        URL recurso = localizarGif(gifAUsar);
        if (recurso == null) {
            avisarAnimacion(padre, "No se encontró la cinemática final: " + gifAUsar);
            return;
        }
        // Una imagen independiente permite repetir la cinemática desde el principio.
        ImageIcon animacion = new ImageIcon(Toolkit.getDefaultToolkit().createImage(recurso));
        if (animacion.getIconWidth() <= 0 || animacion.getIconHeight() <= 0) {
            avisarAnimacion(padre, "No se pudo abrir la cinemática final: " + gifAUsar);
            return;
        }

        System.out.println("Mostrando animación Gore: " + gifAUsar);
        Runnable mostrar = () -> {
            Window duena = padre instanceof Window ventana ? ventana
                    : padre == null ? null : SwingUtilities.getWindowAncestor(padre);
            JDialog visor = new JDialog(duena,
                    "Battle Legends - " + ganador.getRol() + " derrota a " + perdedor.getRol(),
                    Dialog.ModalityType.APPLICATION_MODAL);
            visor.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
            PanelAnimacion vista = new PanelAnimacion(animacion);
            Dimension pantalla = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds().getSize();
            int anchoMaximo = Math.max(1, Math.min(960, pantalla.width - 80));
            int altoMaximo = Math.max(1, pantalla.height - 160);
            double escala = Math.min((double) anchoMaximo / animacion.getIconWidth(),
                    (double) altoMaximo / animacion.getIconHeight());
            vista.setPreferredSize(new Dimension(Math.max(1, (int) (animacion.getIconWidth() * escala)),
                    Math.max(1, (int) (animacion.getIconHeight() * escala))));
            JButton cerrar = new JButton("Volver a la batalla");
            TemaJuego.estilizarBoton(cerrar, false);
            cerrar.addActionListener(event -> visor.dispose());
            JPanel pie = new JPanel(new BorderLayout(16, 0));
            pie.setBackground(TemaJuego.FONDO);
            pie.setBorder(BorderFactory.createEmptyBorder(12, 16, 12, 16));
            JLabel titulo = new JLabel("CINEMÁTICA FINAL");
            titulo.setForeground(TemaJuego.CIAN);
            titulo.setFont(TemaJuego.fuente(Font.BOLD, 12));
            pie.add(titulo, BorderLayout.WEST);
            pie.add(cerrar, BorderLayout.EAST);
            visor.add(vista, BorderLayout.CENTER);
            visor.add(pie, BorderLayout.SOUTH);
            visor.pack();
            visor.setLocationRelativeTo(padre);
            visor.setVisible(true);
        };
        if (SwingUtilities.isEventDispatchThread()) {
            mostrar.run();
        } else {
            SwingUtilities.invokeLater(mostrar);
        }
    }

    String nombreGifDelResultado() {
        if (combateActual == null) return null;
        Personaje ganador = combateActual.verificarGanador();
        if (ganador == null) return null;
        Personaje perdedor = ganador == jugadorSeleccionado ? enemigoSeleccionado : jugadorSeleccionado;
        return obtenerNombreGif(ganador.getRol(), perdedor.getRol());
    }

    private void avisarAnimacion(Component padre, String mensaje) {
        System.err.println(mensaje);
        Runnable mostrar = () -> JOptionPane.showMessageDialog(padre, mensaje,
                "Cinemática final", JOptionPane.WARNING_MESSAGE);
        if (SwingUtilities.isEventDispatchThread()) mostrar.run();
        else SwingUtilities.invokeLater(mostrar);
    }

    /** Dibuja la imagen animada original; el observador Swing recibe cada fotograma. */
    static final class PanelAnimacion extends JPanel {
        private final ImageIcon animacion;

        PanelAnimacion(ImageIcon animacion) {
            this.animacion = Objects.requireNonNull(animacion, "La animación es obligatoria");
            setName("animacion-final");
            setBackground(Color.BLACK);
            animacion.setImageObserver(this);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            if (getWidth() <= 0 || getHeight() <= 0) return;
            double escala = Math.min((double) getWidth() / animacion.getIconWidth(),
                    (double) getHeight() / animacion.getIconHeight());
            int ancho = Math.max(1, (int) (animacion.getIconWidth() * escala));
            int alto = Math.max(1, (int) (animacion.getIconHeight() * escala));
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g.drawImage(animacion.getImage(), (getWidth() - ancho) / 2, (getHeight() - alto) / 2,
                    ancho, alto, this);
            g.dispose();
        }

        @Override
        public boolean imageUpdate(Image imagen, int informacion, int x, int y, int ancho, int alto) {
            // Al cerrar el visor se deja de observar el GIF y no se retiene la ventana.
            return isShowing() && super.imageUpdate(imagen, informacion, x, y, ancho, alto);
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

    public List<Logro> registrarResultado() {
        errorGuardado = null;
        if (combateActual == null) {
            return List.of();
        }
        Personaje ganador = combateActual.verificarGanador();
        if (ganador != null) {
            System.out.println("Ganador del enfrentamiento: " + ganador.getNombre()
                    + " [" + ganador.getRol() + "] (Dificultad: "
                    + (dificultad != null ? dificultad : "Normal") + ")");
            try {
                return ProgresoJuego.instancia().registrarBatalla(new ResultadoBatalla(
                        combateActual.getIdBatalla(), jugadorSeleccionado.getNombre(),
                        enemigoSeleccionado.getNombre(), dificultad != null ? dificultad : "Normal",
                        escenarioSeleccionado != null ? escenarioSeleccionado.getNombre() : "Combate libre",
                        ganador == jugadorSeleccionado, combateActual.getTurnosCompletados(),
                        jugadorSeleccionado.getVida(), combateActual.getVidaMaximaParticipante1(),
                        combateActual.getAtaquesRealizados(), combateActual.getDefensasRealizadas(),
                        combateActual.getHabilidadesRealizadas(), combateActual.getCuracionesRealizadas(),
                        System.currentTimeMillis()));
            } catch (IllegalStateException error) {
                // Un problema de almacenamiento no interrumpe la batalla ni su animación final.
                errorGuardado = "No se pudo guardar el resultado ni los logros de esta batalla: " + error.getMessage();
                System.err.println(errorGuardado);
            }
        }
        return List.of();
    }
}
