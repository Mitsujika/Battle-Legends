package battlelegends;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Frame;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.EnumMap;
import java.util.Map;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.Timer;
import javax.swing.border.LineBorder;

/**
 * Pantalla de combate por turnos: el jugador elige una acción y el enemigo
 * responde con su IA. Se dibuja sobre el fondo animado (FondoPanel).
 */
public class PantallaCombate {

    public enum Resultado { VICTORIA, DERROTA, ABANDONO }

    private static final Color CIAN = new Color(0, 240, 255);
    private static final Color MAGENTA = new Color(255, 40, 160);

    private final Jugador jugador;
    private final Enemigo enemigo;
    private final int ronda;
    private final int totalRondas;
    private final Combate combate;
    private final SistemaLogros logros = SistemaLogros.getInstancia();

    private final Arena arena;
    private JProgressBar barraJugador;
    private JProgressBar barraEnemigo;
    private JLabel infoJugador;
    private JLabel infoEnemigo;
    private JLabel lblTurno;
    private AreaRegistro registro;
    private final Map<Accion, JButton> botones = new EnumMap<>(Accion.class);
    private JButton btnContinuar;

    private JDialog dialogo;
    private Resultado resultado = Resultado.ABANDONO;
    private boolean terminado = false;
    private int defensasEnCombate = 0;
    private int danioInicio = 0;
    private Accion ultimaAccionJugador = null;
    private Consumer<Logro> oyenteAnterior;

    public PantallaCombate(Jugador jugador, Enemigo enemigo, int ronda, int totalRondas) {
        this.jugador = jugador;
        this.enemigo = enemigo;
        this.ronda = ronda;
        this.totalRondas = totalRondas;
        this.combate = new Combate(jugador, enemigo);
        this.arena = new Arena();
        construirInterfaz();
    }

    // ------------------------------------------------------------------
    // Interfaz
    // ------------------------------------------------------------------

    private void construirInterfaz() {
        arena.setLayout(new BorderLayout(8, 8));
        arena.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
        arena.setPreferredSize(new Dimension(820, 600));

        // Parte superior: estado de ambos combatientes
        JPanel superior = new JPanel(new GridLayout(1, 2, 14, 0));
        superior.setOpaque(false);

        barraJugador = crearBarra(CIAN, jugador.getVidaMaxima());
        barraEnemigo = crearBarra(MAGENTA, enemigo.getVidaMaxima());
        infoJugador = crearEtiqueta();
        infoEnemigo = crearEtiqueta();
        superior.add(crearPanelEstado(jugador, barraJugador, infoJugador, CIAN));
        superior.add(crearPanelEstado(enemigo, barraEnemigo, infoEnemigo, MAGENTA));
        arena.add(superior, BorderLayout.NORTH);

        // Parte inferior: registro y botones
        JPanel inferior = new JPanel(new BorderLayout(6, 6));
        inferior.setOpaque(false);

        registro = new AreaRegistro();
        JScrollPane scroll = new JScrollPane(registro);
        scroll.setPreferredSize(new Dimension(100, 105));
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.setBorder(new LineBorder(new Color(0, 240, 255, 150), 1));
        inferior.add(scroll, BorderLayout.CENTER);

        JPanel acciones = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 4));
        acciones.setOpaque(false);
        for (Accion a : Accion.values()) {
            JButton b = crearBoton(a.getEtiqueta());
            b.addActionListener(e -> accionJugador(a));
            botones.put(a, b);
            acciones.add(b);
        }
        btnContinuar = crearBoton("Continuar");
        btnContinuar.setVisible(false);
        btnContinuar.addActionListener(e -> cerrar());
        acciones.add(btnContinuar);

        lblTurno = new JLabel("", JLabel.CENTER);
        lblTurno.setForeground(Color.WHITE);
        lblTurno.setFont(new Font("Monospaced", Font.BOLD, 13));

        JPanel sur = new JPanel(new BorderLayout());
        sur.setOpaque(false);
        sur.add(lblTurno, BorderLayout.NORTH);
        sur.add(acciones, BorderLayout.CENTER);
        inferior.add(sur, BorderLayout.SOUTH);

        arena.add(inferior, BorderLayout.SOUTH);
    }

    private JProgressBar crearBarra(Color color, int max) {
        JProgressBar barra = new JProgressBar(0, max);
        barra.setStringPainted(true);
        barra.setForeground(color);
        barra.setBackground(new Color(10, 10, 25));
        barra.setBorder(new LineBorder(color, 1));
        barra.setFont(new Font("Monospaced", Font.BOLD, 12));
        return barra;
    }

    private JLabel crearEtiqueta() {
        JLabel l = new JLabel(" ");
        l.setForeground(new Color(220, 255, 255));
        l.setFont(new Font("Monospaced", Font.PLAIN, 12));
        return l;
    }

    private JPanel crearPanelEstado(Personaje p, JProgressBar barra, JLabel info, Color color) {
        PanelCristal panel = new PanelCristal(color);
        panel.setLayout(new GridLayout(3, 1, 0, 3));
        JLabel nombre = new JLabel(p.getNombre() + "  [" + p.getRol() + "]");
        nombre.setForeground(color);
        nombre.setFont(new Font("Monospaced", Font.BOLD, 14));
        panel.add(nombre);
        panel.add(barra);
        panel.add(info);
        return panel;
    }

    private JButton crearBoton(String texto) {
        JButton b = new JButton(texto);
        b.setFocusPainted(false);
        b.setBackground(new Color(12, 8, 34));
        b.setForeground(CIAN);
        b.setFont(new Font("Monospaced", Font.BOLD, 14));
        b.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(CIAN, 2), BorderFactory.createEmptyBorder(6, 14, 6, 14)));
        return b;
    }

    JPanel getPanel() {
        return arena;
    }

    // ------------------------------------------------------------------
    // Flujo del combate
    // ------------------------------------------------------------------

    /** Muestra la ventana (modal) y devuelve el resultado al cerrarse. */
    public Resultado mostrar() {
        oyenteAnterior = logros.getOyente();
        logros.setOyente(l -> log("*** LOGRO DESBLOQUEADO: " + l.getNombre() + " - " + l.getDescripcion()));

        dialogo = new JDialog((Frame) null,
                "BATTLE LEGENDS - Ronda " + ronda + "/" + totalRondas, true);
        dialogo.setContentPane(arena);
        dialogo.setDefaultCloseOperation(JDialog.DO_NOTHING_ON_CLOSE);
        dialogo.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                if (terminado) {
                    cerrar();
                    return;
                }
                int r = JOptionPane.showConfirmDialog(dialogo,
                        "¿Abandonar el combate?", "Salir", JOptionPane.YES_NO_OPTION);
                if (r == JOptionPane.YES_OPTION) {
                    cerrar();
                }
            }
        });
        dialogo.pack();
        dialogo.setLocationRelativeTo(null);

        prepararLogica();
        dialogo.setVisible(true);

        logros.setOyente(oyenteAnterior);
        return resultado;
    }

    /** Inicia la lógica del combate (separado para poder probarlo sin ventana). */
    void prepararLogica() {
        combate.iniciarCombate();
        logros.desbloquear(SistemaLogros.PRIMER_COMBATE);
        danioInicio = jugador.getDanioRecibidoTotal();
        log("Ronda " + ronda + "/" + totalRondas + ": " + jugador.getNombre() + " VS " + enemigo.getNombre()
                + " (IA " + enemigo.getNivelIA().name().toLowerCase() + ")");
        empezarTurnoJugador();
    }

    Resultado getResultado() {
        return resultado;
    }

    private void empezarTurnoJugador() {
        jugador.iniciarTurno();
        actualizarInterfaz();
        habilitarBotones(true);
    }

    private void accionJugador(Accion accion) {
        if (terminado) {
            return;
        }
        habilitarBotones(false);
        ultimaAccionJugador = accion;

        int vidaEnemigoAntes = enemigo.getVida();
        int vidaJugadorAntes = jugador.getVida();
        log("> " + combate.ejecutarAccion(jugador, enemigo, accion));
        arena.animar(true, enemigo.getVida() < vidaEnemigoAntes);

        switch (accion) {
            case DEFENDER:
                defensasEnCombate++;
                if (defensasEnCombate >= 3) {
                    logros.desbloquear(SistemaLogros.MURO_NEGRO);
                }
                break;
            case ESPECIAL:
                logros.desbloquear(SistemaLogros.GOLPE_MAESTRO);
                break;
            case CURAR:
                if (jugador.getVida() > vidaJugadorAntes) {
                    logros.desbloquear(SistemaLogros.AUTORREPARACION);
                }
                break;
            default:
                break;
        }

        actualizarInterfaz();
        if (!enemigo.estaVivo()) {
            terminarCombate(true);
            return;
        }

        Timer pausa = new Timer(800, e -> turnoEnemigo());
        pausa.setRepeats(false);
        pausa.start();
    }

    private void turnoEnemigo() {
        enemigo.iniciarTurno();
        Accion decision = enemigo.decidirAccion(jugador);
        log("[IA] " + enemigo.getNombre() + " " + enemigo.getRazonIA() + ".");

        int vidaJugadorAntes = jugador.getVida();
        log("> " + combate.ejecutarAccion(enemigo, jugador, decision));
        arena.animar(false, jugador.getVida() < vidaJugadorAntes);
        enemigo.observarAccionRival(ultimaAccionJugador);

        actualizarInterfaz();
        if (!jugador.estaVivo()) {
            terminarCombate(false);
            return;
        }
        combate.avanzarTurno();
        empezarTurnoJugador();
    }

    private void terminarCombate(boolean victoria) {
        terminado = true;
        habilitarBotones(false);

        if (victoria) {
            resultado = Resultado.VICTORIA;
            log("=== VICTORIA: " + enemigo.getNombre() + " ha sido derrotado ===");
            SistemaSonido.efecto("victoria");
            logros.desbloquear(SistemaLogros.PRIMERA_VICTORIA);
            if (jugador.getDanioRecibidoTotal() - danioInicio == 0) {
                logros.desbloquear(SistemaLogros.INTOCABLE);
            }
            if (jugador.getVida() * 10 < jugador.getVidaMaxima()) {
                logros.desbloquear(SistemaLogros.AL_LIMITE);
            }
            if (enemigo.getNivelIA() == InteligenciaEnemiga.Nivel.DIFICIL) {
                logros.desbloquear(SistemaLogros.SIN_PIEDAD);
            }
            int victorias = logros.incrementarContador(SistemaLogros.CONTADOR_VICTORIAS);
            if (victorias >= 5) {
                logros.desbloquear(SistemaLogros.CAZADOR_DE_IA);
            }
        } else {
            resultado = Resultado.DERROTA;
            log("=== DERROTA: " + jugador.getNombre() + " ha caído ===");
            SistemaSonido.efecto("derrota");
        }
        btnContinuar.setVisible(true);
        arena.revalidate();
        arena.repaint();
    }

    private void cerrar() {
        if (dialogo != null) {
            dialogo.dispose();
        }
    }

    // ------------------------------------------------------------------
    // Actualización de la interfaz
    // ------------------------------------------------------------------

    private void actualizarInterfaz() {
        barraJugador.setValue(jugador.getVida());
        barraJugador.setString(jugador.getVida() + " / " + jugador.getVidaMaxima());
        barraEnemigo.setValue(enemigo.getVida());
        barraEnemigo.setString(enemigo.getVida() + " / " + enemigo.getVidaMaxima());
        infoJugador.setText(describir(jugador));
        infoEnemigo.setText(describir(enemigo));
        lblTurno.setText(terminado ? "Combate finalizado" : "Turno " + combate.getTurno() + " - elige tu acción");

        JButton curar = botones.get(Accion.CURAR);
        curar.setText("Reparar (" + jugador.getCuracionesRestantes() + ")");
        JButton esp = botones.get(Accion.ESPECIAL);
        esp.setText(jugador.getEnfriamientoEspecial() > 0
                ? "Especial (" + jugador.getEnfriamientoEspecial() + ")" : "Especial");
    }

    private String describir(Personaje p) {
        return "ATK " + p.getAtaque() + "  DEF " + p.getDefensa()
                + "  Reparos " + p.getCuracionesRestantes()
                + (p.isDefendiendo() ? "  [GUARDIA]" : "");
    }

    private void habilitarBotones(boolean activo) {
        for (Accion a : Accion.values()) {
            boolean ok = activo;
            if (a == Accion.CURAR) {
                ok = activo && jugador.puedeCurar();
            } else if (a == Accion.ESPECIAL) {
                ok = activo && jugador.puedeUsarEspecial();
            }
            botones.get(a).setEnabled(ok);
        }
    }

    private void log(String texto) {
        registro.append(texto + "\n");
        registro.setCaretPosition(registro.getDocument().getLength());
    }

    // Para pruebas automáticas
    void simularClick(Accion a) {
        botones.get(a).doClick();
    }

    boolean estaTerminado() {
        return terminado;
    }

    String getRegistro() {
        return registro.getText();
    }

    // ------------------------------------------------------------------
    // Componentes visuales
    // ------------------------------------------------------------------

    /** Panel translúcido con borde de neón. */
    private static class PanelCristal extends JPanel {
        private final Color borde;

        PanelCristal(Color borde) {
            this.borde = borde;
            setOpaque(false);
            setBorder(BorderFactory.createEmptyBorder(6, 10, 6, 10));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(new Color(0, 0, 0, 170));
            g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 14, 14);
            g2.setColor(borde);
            g2.setStroke(new BasicStroke(2f));
            g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 14, 14);
            g2.dispose();
            super.paintComponent(g);
        }
    }

    /** Área de texto con fondo translúcido. */
    private static class AreaRegistro extends JTextArea {
        AreaRegistro() {
            setEditable(false);
            setOpaque(false);
            setLineWrap(true);
            setWrapStyleWord(true);
            setForeground(new Color(210, 255, 255));
            setFont(new Font("Monospaced", Font.PLAIN, 12));
            setBorder(BorderFactory.createEmptyBorder(4, 8, 4, 8));
        }

        @Override
        protected void paintComponent(Graphics g) {
            g.setColor(new Color(0, 0, 0, 175));
            g.fillRect(0, 0, getWidth(), getHeight());
            super.paintComponent(g);
        }
    }

    /** Fondo animado con los dos luchadores dibujados encima. */
    private class Arena extends FondoPanel {
        private int ataqueJugador = 0;
        private int ataqueEnemigo = 0;
        private int golpeJugador = 0;
        private int golpeEnemigo = 0;

        Arena() {
            super(null, null);
        }

        void animar(boolean atacaJugador, boolean hubieGolpe) {
            SistemaSonido.efecto(hubieGolpe ? "golpe" : "ataque");
            if (atacaJugador) {
                ataqueJugador = 12;
                if (hubieGolpe) {
                    golpeEnemigo = 10;
                }
            } else {
                ataqueEnemigo = 12;
                if (hubieGolpe) {
                    golpeJugador = 10;
                }
            }
        }

        @Override
        protected void alAvanzarAnimacion() {
            if (ataqueJugador > 0) ataqueJugador--;
            if (ataqueEnemigo > 0) ataqueEnemigo--;
            if (golpeJugador > 0) golpeJugador--;
            if (golpeEnemigo > 0) golpeEnemigo--;
        }

        @Override
        protected void paintComponent(Graphics g0) {
            super.paintComponent(g0);
            Graphics2D g = (Graphics2D) g0.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int w = getWidth();
            int h = getHeight();
            int base = (int) (h * 0.665);
            int alto = (int) (h * 0.26);

            dibujarLuchador(g, (int) (w * 0.22), base, alto, CIAN, 1,
                    ataqueJugador, golpeJugador, jugador.isDefendiendo(), false);
            dibujarLuchador(g, (int) (w * 0.78), base, alto, MAGENTA, -1,
                    ataqueEnemigo, golpeEnemigo, enemigo.isDefendiendo(), true);
            g.dispose();
        }

        private void trazo(Graphics2D g, Color color, int x1, int y1, int x2, int y2) {
            g.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), 50));
            g.setStroke(new BasicStroke(11f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.drawLine(x1, y1, x2, y2);
            g.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), 130));
            g.setStroke(new BasicStroke(6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.drawLine(x1, y1, x2, y2);
            g.setColor(Color.WHITE);
            g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.drawLine(x1, y1, x2, y2);
        }

        private void dibujarLuchador(Graphics2D g, int x, int base, int alto, Color color, int dir,
                int ataque, int golpe, boolean guardia, boolean robot) {
            int avance = (int) (Math.sin(ataque / 12.0 * Math.PI) * alto * 0.45) * dir;
            int temblor = golpe > 0 ? ((getTick() % 2 == 0) ? 4 : -4) : 0;
            int cx = x + avance + temblor;
            Color c = (golpe > 0 && getTick() % 2 == 0) ? new Color(255, 80, 80) : color;

            // Sombra
            g.setColor(new Color(0, 0, 0, 120));
            g.fillOval(cx - alto / 4, base - 5, alto / 2, 10);

            int cabezaR = (int) (alto * 0.09);
            int cabezaY = base - (int) (alto * 0.86);
            int cuelloY = cabezaY + cabezaR;
            int caderaY = base - (int) (alto * 0.42);
            int hombroY = cuelloY + (int) (alto * 0.08);

            // Piernas
            trazo(g, c, cx, caderaY, cx - (int) (alto * 0.13), base);
            trazo(g, c, cx, caderaY, cx + (int) (alto * 0.13), base);
            // Torso
            trazo(g, c, cx, cuelloY, cx, caderaY);
            // Brazo trasero
            trazo(g, c, cx, hombroY, cx - dir * (int) (alto * 0.12), hombroY + (int) (alto * 0.18));
            // Brazo delantero con arma (se levanta al atacar)
            int manoX = cx + dir * (int) (alto * 0.20);
            int manoY = hombroY + (int) (alto * (ataque > 0 ? 0.0 : 0.14));
            trazo(g, c, cx, hombroY, manoX, manoY);
            trazo(g, MAGENTA.equals(color) ? new Color(255, 120, 60) : new Color(120, 255, 160),
                    manoX, manoY, manoX + dir * (int) (alto * 0.22), manoY - (int) (alto * 0.10));

            // Cabeza
            g.setColor(new Color(10, 4, 28));
            if (robot) {
                g.fillRect(cx - cabezaR, cabezaY - cabezaR, cabezaR * 2, cabezaR * 2);
                g.setColor(c);
                g.setStroke(new BasicStroke(2f));
                g.drawRect(cx - cabezaR, cabezaY - cabezaR, cabezaR * 2, cabezaR * 2);
                g.setColor(new Color(255, 60, 60));
                g.fillRect(cx - cabezaR + 3, cabezaY - 3, cabezaR * 2 - 6, 5);
                trazo(g, c, cx, cabezaY - cabezaR, cx, cabezaY - cabezaR - 10);
            } else {
                g.fillOval(cx - cabezaR, cabezaY - cabezaR, cabezaR * 2, cabezaR * 2);
                g.setColor(c);
                g.setStroke(new BasicStroke(2f));
                g.drawOval(cx - cabezaR, cabezaY - cabezaR, cabezaR * 2, cabezaR * 2);
                g.setColor(CIAN);
                g.fillRect(cx + (dir > 0 ? 0 : -cabezaR + 2), cabezaY - 2, cabezaR - 2, 4);
            }

            // Escudo de energía cuando se defiende
            if (guardia) {
                int sw = (int) (alto * 0.30);
                int sh = (int) (alto * 0.80);
                int sx = cx + dir * (int) (alto * 0.22) - sw / 2;
                int sy = base - (int) (alto * 0.90);
                g.setColor(new Color(0, 240, 255, 55));
                g.fillOval(sx, sy, sw, sh);
                g.setColor(new Color(0, 240, 255, 200));
                g.setStroke(new BasicStroke(2f));
                g.drawOval(sx, sy, sw, sh);
            }
        }
    }
}
