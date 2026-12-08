package battlelegends;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.GradientPaint;
import java.awt.GridLayout;
import java.awt.LayoutManager;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.SwingConstants;
import javax.swing.Timer;
import battlelegends.Combate.Accion;
import battlelegends.SpritesCombatiente.Estado;
import battlelegends.SpritesCombatiente.Efecto;
import battlelegends.logros.Logro;

public class PanelBatalla extends JPanel {

    private static final Color FONDO = TemaJuego.FONDO;
    private static final Color ACENTO = TemaJuego.ACENTO;
    private static final int MOVIMIENTO_MS = 260;

    private enum Fase {
        LISTO, ACERCAR_JUGADOR, ATAQUE_JUGADOR, REGRESAR_JUGADOR,
        ACERCAR_ENEMIGO, ATAQUE_ENEMIGO, REGRESAR_ENEMIGO, DESENLACE
    }

    private final Combate combate;
    private final Consumer<Personaje> alFinalizar;
    private final JProgressBar vidaJugador;
    private final JProgressBar vidaEnemigo;
    private final JLabel estado;
    private final JLabel registro;
    private final JLabel progresoBatalla;
    private final JButton atacar;
    private final JButton habilidad;
    private final JButton defender;
    private final JButton curar;
    private final JButton logros;
    private final JButton verAnimacionFinal;
    private Runnable animacionFinal;
    private final BufferedImage imagenFondo;
    private final Timer animador;
    private Fase fase = Fase.LISTO;
    private long relojMs;
    private long faseMs;
    private long ultimoTickNanos;
    private long impactoJugadorMs = -1;
    private long impactoEnemigoMs = -1;
    private boolean impactoAplicado;
    private Accion accionJugador = Accion.ATACAR;
    private boolean finalNotificado;
    private boolean cerrado;
    private int turnoActivo;
    private int vidaRecuperada;
    private long curacionMs = -1;
    private int danioCausado;
    private int danioRecibido;
    private int duracionDesenlace;

    private static class PanelSuperpuesto extends JPanel {
        PanelSuperpuesto(LayoutManager layout) {
            super(layout);
            setOpaque(false);
            setBorder(BorderFactory.createEmptyBorder(10, 14, 10, 14));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D fondo = (Graphics2D) graphics.create();
            fondo.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            fondo.setPaint(new GradientPaint(0, 0, new Color(10, 17, 28, 236),
                    0, getHeight(), new Color(9, 14, 24, 214)));
            fondo.fillRoundRect(0, 0, getWidth(), getHeight(), 18, 18);
            fondo.setColor(new Color(113, 159, 183, 100));
            fondo.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 18, 18);
            fondo.dispose();
            super.paintComponent(graphics);
        }
    }

    public PanelBatalla(Combate combate, Escenario escenario, Runnable volverAlMenu,
            Consumer<Personaje> alFinalizar) {
        super(new BorderLayout(0, 10));
        this.combate = Objects.requireNonNull(combate, "El combate es obligatorio");
        this.alFinalizar = Objects.requireNonNull(alFinalizar, "La acción final es obligatoria");
        Objects.requireNonNull(escenario, "El escenario es obligatorio");
        Objects.requireNonNull(volverAlMenu, "La acción de regreso es obligatoria");
        Personaje jugador = Objects.requireNonNull(combate.getParticipante1(), "Falta el jugador");
        Personaje enemigo = Objects.requireNonNull(combate.getParticipante2(), "Falta el enemigo");
        imagenFondo = escenario.cargarImagen();
        animador = new Timer(33, event -> tick());
        animador.setCoalesce(true);

        setName("panel-batalla");
        setBackground(FONDO);
        setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));
        setPreferredSize(tamanoInicial());

        vidaJugador = crearBarra("vida-jugador", combate.getVidaMaximaParticipante1(), TemaJuego.CIAN);
        vidaEnemigo = crearBarra("vida-enemigo", combate.getVidaMaximaParticipante2(), ACENTO);
        JPanel participantes = new JPanel(new GridLayout(1, 2, 20, 0));
        participantes.setOpaque(false);
        participantes.add(crearParticipante("Jugador", jugador, vidaJugador));
        participantes.add(crearParticipante("Enemigo", enemigo, vidaEnemigo));
        JPanel cabecera = new PanelSuperpuesto(new BorderLayout(0, 8));
        JLabel nombreEscenario = new JLabel(escenario.getNombre(), SwingConstants.CENTER);
        nombreEscenario.setName("nombre-escenario");
        nombreEscenario.setForeground(TemaJuego.TEXTO);
        nombreEscenario.setFont(TemaJuego.fuente(Font.BOLD, 18));
        cabecera.add(nombreEscenario, BorderLayout.NORTH);
        cabecera.add(participantes, BorderLayout.CENTER);
        add(cabecera, BorderLayout.NORTH);

        if (imagenFondo == null) {
            JLabel aviso = new JLabel("Fondo del escenario no disponible.", SwingConstants.CENTER);
            aviso.setForeground(Color.WHITE);
            add(aviso, BorderLayout.CENTER);
        }

        JPanel controles = new PanelSuperpuesto(new BorderLayout(0, 8));
        estado = new JLabel("", SwingConstants.CENTER);
        estado.setName("estado-batalla");
        estado.setForeground(ACENTO);
        estado.setFont(TemaJuego.fuente(Font.BOLD, 15));
        controles.add(estado, BorderLayout.NORTH);

        registro = new JLabel("Elige Atacar, Defenderse, Habilidad especial o Reparar/curar.", SwingConstants.CENTER);
        registro.setName("registro-batalla");
        registro.setForeground(TemaJuego.TEXTO);
        registro.setFont(TemaJuego.fuente(Font.PLAIN, 13));
        progresoBatalla = new JLabel("Completa la batalla para guardar tu progreso y desbloquear logros.", SwingConstants.CENTER);
        progresoBatalla.setName("estado-progreso-batalla");
        progresoBatalla.setForeground(TemaJuego.SECUNDARIO);
        progresoBatalla.setFont(TemaJuego.fuente(Font.PLAIN, 12));
        JPanel mensajes = new JPanel(new GridLayout(0, 1, 0, 3));
        mensajes.setOpaque(false);
        mensajes.add(registro);
        mensajes.add(progresoBatalla);
        controles.add(mensajes, BorderLayout.CENTER);

        JPanel botones = new JPanel(new GridLayout(1, 4, 8, 0));
        botones.setOpaque(false);
        botones.setPreferredSize(new Dimension(540, 32));
        atacar = new JButton("Atacar");
        atacar.setName("atacar");
        atacar.setToolTipText("Atacas una vez y el enemigo contraataca si sigue con vida.");
        atacar.addActionListener(event -> iniciarTurno(Accion.ATACAR));
        habilidad = new JButton("Habilidad especial");
        habilidad.setName("habilidad");
        habilidad.setToolTipText("Ataque especial: 150 % de ataque antes de defensa. Disponible cada tres turnos.");
        habilidad.addActionListener(event -> iniciarTurno(Accion.HABILIDAD));
        defender = new JButton("Defenderse");
        defender.setName("defender");
        defender.setToolTipText("Consume un turno y reduce a la mitad el daño del contraataque.");
        defender.addActionListener(event -> iniciarTurno(Accion.DEFENDER));
        curar = new JButton("Reparar/curar");
        curar.setName("curar");
        curar.setToolTipText("Recupera hasta un 30 % de tu vida máxima. Consume un turno; recarga en tres turnos.");
        curar.addActionListener(event -> iniciarTurno(Accion.CURAR));

        JButton reiniciar = new JButton("Reiniciar batalla");
        reiniciar.setName("reiniciar");
        reiniciar.addActionListener(event -> reiniciarBatalla());
        logros = new JButton("Logros");
        logros.setName("logros-batalla");
        logros.setToolTipText("Consulta tus logros, requisitos e historial de batallas.");
        logros.addActionListener(event -> {
            if (!cerrado && !estaAnimando()) {
                PanelLogros.mostrar(this, () -> { }, "Volver a la batalla");
            }
        });
        verAnimacionFinal = new JButton("Ver animación");
        verAnimacionFinal.setName("ver-animacion-final");
        verAnimacionFinal.addActionListener(event -> {
            if (!cerrado && !estaAnimando() && combate.verificarGanador() != null
                    && animacionFinal != null) {
                animacionFinal.run();
            }
        });
        JButton volver = new JButton("Volver al menú");
        volver.setName("volver");
        volver.addActionListener(event -> {
            detenerAnimaciones();
            volverAlMenu.run();
        });
        TemaJuego.estilizarBoton(atacar, true);
        for (JButton boton : new JButton[] {defender, habilidad, curar, reiniciar, verAnimacionFinal, logros, volver}) {
            TemaJuego.estilizarBoton(boton, false);
        }
        for (JButton boton : new JButton[] {atacar, defender, habilidad, curar}) {
            boton.setFont(TemaJuego.fuente(Font.BOLD, 12));
            boton.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(boton == atacar ? ACENTO : TemaJuego.BORDE),
                    BorderFactory.createEmptyBorder(5, 5, 5, 5)));
        }
        habilidad.setForeground(TemaJuego.CIAN);
        curar.setForeground(TemaJuego.VERDE);
        botones.add(atacar);
        botones.add(defender);
        botones.add(habilidad);
        botones.add(curar);
        JPanel navegacion = new JPanel(new GridLayout(1, 4, 8, 0));
        navegacion.setOpaque(false);
        navegacion.setPreferredSize(new Dimension(540, 28));
        for (JButton boton : new JButton[] {reiniciar, verAnimacionFinal, logros, volver}) {
            boton.setFont(TemaJuego.fuente(Font.PLAIN, 12));
            boton.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(TemaJuego.BORDE),
                    BorderFactory.createEmptyBorder(3, 4, 3, 4)));
        }
        navegacion.add(reiniciar);
        navegacion.add(verAnimacionFinal);
        navegacion.add(logros);
        navegacion.add(volver);
        JPanel acciones = new JPanel(new GridLayout(2, 1, 0, 7));
        acciones.setOpaque(false);
        acciones.add(botones);
        acciones.add(navegacion);
        controles.add(acciones, BorderLayout.SOUTH);
        add(controles, BorderLayout.SOUTH);
        actualizarEstado();
    }

    /** Expone el resultado del guardado sin abrir un diálogo sobre las animaciones. */
    public void mostrarProgreso(List<Logro> nuevos, String errorGuardado) {
        List<Logro> desbloqueados = List.copyOf(Objects.requireNonNull(nuevos, "Los logros son obligatorios"));
        if (errorGuardado != null) {
            progresoBatalla.setForeground(ACENTO);
            progresoBatalla.setText("No se pudo guardar el progreso. Abre Logros para revisar.");
            progresoBatalla.setToolTipText(errorGuardado);
        } else if (desbloqueados.isEmpty()) {
            progresoBatalla.setForeground(TemaJuego.SECUNDARIO);
            progresoBatalla.setText("Batalla guardada. Consulta tus logros e historial en Logros.");
            progresoBatalla.setToolTipText(null);
        } else {
            progresoBatalla.setForeground(TemaJuego.VERDE);
            String nombres = String.join(" · ", desbloqueados.stream().limit(2).map(Logro::nombre).toList());
            progresoBatalla.setText((desbloqueados.size() == 1 ? "¡Logro desbloqueado! "
                    : "¡" + desbloqueados.size() + " logros desbloqueados! ") + nombres
                    + (desbloqueados.size() > 2 ? "…" : ""));
            progresoBatalla.setToolTipText(String.join(" · ", desbloqueados.stream().map(Logro::nombre).toList()));
        }
        repaint();
    }

    /** Permite volver a ver la cinemática de un resultado cuando el turno ha terminado. */
    public void configurarAnimacionFinal(Runnable accion) {
        animacionFinal = accion;
        actualizarEstado();
    }

    @Override
    public void addNotify() {
        super.addNotify();
        cerrado = false;
        ultimoTickNanos = System.nanoTime();
        animador.start();
    }

    @Override
    public void removeNotify() {
        detenerAnimaciones();
        super.removeNotify();
    }

    private void tick() {
        long ahora = System.nanoTime();
        long transcurrido = Math.max(1, Math.min(120, (ahora - ultimoTickNanos) / 1_000_000));
        ultimoTickNanos = ahora;
        avanzarAnimacion(transcurrido);
    }

    private void detenerAnimaciones() {
        cerrado = true;
        animador.stop();
        combate.cancelarTurno();
        fase = Fase.LISTO;
        faseMs = 0;
        actualizarEstado();
    }

    private Dimension tamanoInicial() {
        Dimension pantalla = GraphicsEnvironment.isHeadless()
                ? new Dimension(1280, 800)
                : GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds().getSize();
        int ancho = Math.min(1100, Math.max(640, pantalla.width - 100));
        int alto = Math.max(440, (int) Math.round(ancho * 9.0 / 16.0));
        int altoMaximo = Math.max(440, pantalla.height - 140);
        if (alto > altoMaximo) {
            alto = altoMaximo;
            ancho = (int) Math.round(alto * 16.0 / 9.0);
        }
        return new Dimension(ancho, alto);
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        if (getWidth() <= 0 || getHeight() <= 0) {
            return;
        }
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        if (imagenFondo != null) {
            double escala = Math.max((double) getWidth() / imagenFondo.getWidth(),
                    (double) getHeight() / imagenFondo.getHeight());
            int ancho = (int) Math.ceil(imagenFondo.getWidth() * escala);
            int alto = (int) Math.ceil(imagenFondo.getHeight() * escala);
            g.drawImage(imagenFondo, (getWidth() - ancho) / 2, (getHeight() - alto) / 2,
                    ancho, alto, this);
        }
        Component cabecera = ((BorderLayout) getLayout()).getLayoutComponent(BorderLayout.NORTH);
        Component controles = ((BorderLayout) getLayout()).getLayoutComponent(BorderLayout.SOUTH);
        int techo = cabecera == null ? 120 : cabecera.getY() + cabecera.getHeight() + 8;
        int suelo = controles == null ? getHeight() - 130 : controles.getY() - 28;
        int altura = Math.max(20, Math.min((int) (getHeight() * 0.36), suelo - techo - 30));
        int distancia = Math.max(0, getWidth() / 2 - altura);
        int xJugador = getWidth() / 4 + (int) Math.round(distancia * avance(true));
        int xEnemigo = getWidth() * 3 / 4 - (int) Math.round(distancia * avance(false));
        pintarCombatiente(g, true, xJugador, suelo, altura);
        pintarCombatiente(g, false, xEnemigo, suelo, altura);
        pintarEfectos(g, xJugador, xEnemigo, suelo, altura);
        pintarDefensaYCuracion(g, xJugador, suelo, altura);
        g.dispose();
    }

    private void pintarCombatiente(Graphics2D g, boolean jugador, int x, int suelo, int altura) {
        Personaje p = jugador ? combate.getParticipante1() : combate.getParticipante2();
        Estado accion = accion(jugador);
        long tiempo = tiempoAccion(jugador, accion);
        SpritesCombatiente.dibujar(g, p, accion, tiempo, x, suelo, altura, jugador);
        String nombre = p.getNombre() + (p.estaVivo() ? "" : " · DERROTADO");
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 13));
        FontMetrics fm = g.getFontMetrics();
        int ancho = fm.stringWidth(nombre) + 20;
        int y = suelo - altura - 29;
        g.setColor(new Color(9, 15, 25, 210));
        g.fillRoundRect(x - ancho / 2, y, ancho, 24, 9, 9);
        g.setColor(p.estaVivo() ? Color.WHITE : ACENTO);
        g.drawString(nombre, x - fm.stringWidth(nombre) / 2, y + 17);
    }

    private Estado accion(boolean jugador) {
        Personaje p = jugador ? combate.getParticipante1() : combate.getParticipante2();
        if (!p.estaVivo()) {
            return Estado.DERROTA;
        }
        if (fase == Fase.DESENLACE && combate.verificarGanador() == p
                && seAcerca(jugador) && faseMs < MOVIMIENTO_MS) {
            return Estado.CAMINAR;
        }
        if (jugador && (fase == Fase.ACERCAR_JUGADOR || fase == Fase.REGRESAR_JUGADOR)
                || !jugador && (fase == Fase.ACERCAR_ENEMIGO || fase == Fase.REGRESAR_ENEMIGO)) {
            return Estado.CAMINAR;
        }
        if (jugador && fase == Fase.ATAQUE_JUGADOR) {
            return switch (accionJugador) {
                case HABILIDAD -> Estado.HABILIDAD;
                case ATACAR -> Estado.ATACAR;
                case DEFENDER, CURAR -> Estado.REPOSO;
            };
        }
        if (!jugador && fase == Fase.ATAQUE_ENEMIGO) {
            return Estado.ATACAR;
        }
        long impacto = jugador ? impactoJugadorMs : impactoEnemigoMs;
        if (impacto >= 0 && relojMs - impacto < SpritesCombatiente.duracion(p, Estado.HERIDO)) {
            return Estado.HERIDO;
        }
        return Estado.REPOSO;
    }

    private long tiempoAccion(boolean jugador, Estado accion) {
        if (accion == Estado.HERIDO || accion == Estado.DERROTA) {
            long impacto = jugador ? impactoJugadorMs : impactoEnemigoMs;
            return impacto < 0 ? 0 : relojMs - impacto;
        }
        return accion == Estado.REPOSO ? relojMs : faseMs;
    }

    private double avance(boolean jugador) {
        if (!seAcerca(jugador)) {
            return 0;
        }
        Fase acercar = jugador ? Fase.ACERCAR_JUGADOR : Fase.ACERCAR_ENEMIGO;
        Fase atacarFase = jugador ? Fase.ATAQUE_JUGADOR : Fase.ATAQUE_ENEMIGO;
        Fase regresar = jugador ? Fase.REGRESAR_JUGADOR : Fase.REGRESAR_ENEMIGO;
        if (fase == acercar) return Math.min(1, (double) faseMs / MOVIMIENTO_MS);
        if (fase == atacarFase) return 1;
        if (fase == regresar) return Math.max(0, 1 - (double) faseMs / MOVIMIENTO_MS);
        Personaje p = jugador ? combate.getParticipante1() : combate.getParticipante2();
        if (fase == Fase.DESENLACE && combate.verificarGanador() == p) {
            return Math.max(0, 1 - (double) faseMs / MOVIMIENTO_MS);
        }
        return 0;
    }

    private void pintarEfectos(Graphics2D g, int xJugador, int xEnemigo, int suelo, int altura) {
        int centroY = suelo - altura / 2;
        if (fase == Fase.ATAQUE_JUGADOR || fase == Fase.ATAQUE_ENEMIGO) {
            boolean jugador = fase == Fase.ATAQUE_JUGADOR;
            Personaje atacante = jugador ? combate.getParticipante1() : combate.getParticipante2();
            boolean accionOfensiva = !jugador || accionJugador == Accion.ATACAR || accionJugador == Accion.HABILIDAD;
            boolean proyectil = accionOfensiva && (esArquero(atacante) || esMago(atacante)
                    || jugador && accionJugador == Accion.HABILIDAD);
            double progreso = (double) faseMs / duracionFase();
            if (proyectil && progreso >= 0.25 && progreso < 0.55) {
                double recorrido = (progreso - 0.25) / 0.30;
                int origen = jugador ? xJugador : xEnemigo;
                int destino = jugador ? xEnemigo : xJugador;
                int x = (int) Math.round(origen + (destino - origen) * recorrido);
                SpritesCombatiente.dibujarEfecto(g, atacante, Efecto.PROYECTIL,
                        (long) (recorrido * SpritesCombatiente.duracionEfecto(atacante, Efecto.PROYECTIL)),
                        x, centroY, altura / 4, jugador);
            }
        }
        pintarImpacto(g, combate.getParticipante2(), impactoJugadorMs, danioRecibido,
                xJugador, centroY, altura, false);
        pintarImpacto(g, combate.getParticipante1(), impactoEnemigoMs, danioCausado,
                xEnemigo, centroY, altura, true);
    }

    private void pintarImpacto(Graphics2D g, Personaje atacante, long inicio, int danio,
            int x, int y, int altura, boolean miraDerecha) {
        if (inicio < 0 || relojMs - inicio >= 650) return;
        long tiempo = relojMs - inicio;
        if (tiempo < SpritesCombatiente.duracionEfecto(atacante, Efecto.IMPACTO)) {
            SpritesCombatiente.dibujarEfecto(g, atacante, Efecto.IMPACTO, tiempo,
                    x, y, altura / 2, miraDerecha);
        }
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 24));
        String texto = "−" + danio;
        int textoX = x - g.getFontMetrics().stringWidth(texto) / 2;
        int textoY = y - altura / 2 + 30 - (int) (tiempo / 30);
        g.setColor(new Color(0, 0, 0, 200));
        g.drawString(texto, textoX + 2, textoY + 2);
        g.setColor(new Color(255, 223, 117));
        g.drawString(texto, textoX, textoY);
    }

    private void pintarDefensaYCuracion(Graphics2D original, int x, int suelo, int altura) {
        Graphics2D g = (Graphics2D) original.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        if (accionJugador == Accion.DEFENDER && estaAnimando()) {
            int ancho = (int) (altura * 0.85);
            int alto = (int) (altura * 1.10);
            g.setColor(new Color(80, 210, 255, 45));
            g.fillOval(x - ancho / 2, suelo - alto, ancho, alto);
            g.setStroke(new BasicStroke(3));
            g.setColor(new Color(130, 235, 255, 210));
            g.drawOval(x - ancho / 2, suelo - alto, ancho, alto);
        }
        if (curacionMs >= 0 && relojMs - curacionMs < 700) {
            long tiempo = relojMs - curacionMs;
            float alpha = (float) (1 - tiempo / 700.0);
            g.setComposite(AlphaComposite.SrcOver.derive(alpha));
            g.setColor(new Color(90, 255, 170));
            g.setStroke(new BasicStroke(3));
            int ancho = altura / 2 + (int) (tiempo * altura / 1400);
            g.drawOval(x - ancho / 2, suelo - ancho, ancho, ancho);
            g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 22));
            String texto = "+" + vidaRecuperada + " PV";
            g.drawString(texto, x - g.getFontMetrics().stringWidth(texto) / 2,
                    suelo - altura + 25 - (int) (tiempo / 35));
            int centroY = suelo - altura / 2;
            g.fillRoundRect(x - 4, centroY - 16, 8, 32, 3, 3);
            g.fillRoundRect(x - 16, centroY - 4, 32, 8, 3, 3);
        }
        g.dispose();
    }

    private boolean esArquero(Personaje p) {
        String rol = p.getRol() == null ? "" : p.getRol().toLowerCase(Locale.ROOT);
        return rol.contains("arque") || rol.contains("armero");
    }

    private boolean esMago(Personaje p) {
        String rol = p.getRol() == null ? "" : p.getRol().toLowerCase(Locale.ROOT);
        return rol.contains("runner") || rol.contains("mago");
    }

    private boolean seAcerca(boolean jugador) {
        Personaje p = jugador ? combate.getParticipante1() : combate.getParticipante2();
        return !esArquero(p) && !esMago(p) && (!jugador || accionJugador == Accion.ATACAR);
    }

    private void iniciarTurno(Accion accion) {
        if (cerrado || estaAnimando() || !combate.puedeRealizar(accion)
                || !combate.comenzarTurno()) {
            return;
        }
        accionJugador = accion;
        turnoActivo = combate.getTurno();
        danioCausado = 0;
        danioRecibido = 0;
        vidaRecuperada = 0;
        curacionMs = -1;
        impactoJugadorMs = -1;
        impactoEnemigoMs = -1;
        registro.setText(switch (accion) {
            case ATACAR -> "Preparando ataque…";
            case HABILIDAD -> "Preparando habilidad especial…";
            case DEFENDER -> "Defensa: recibirás la mitad del daño enemigo este turno.";
            case CURAR -> "Reparación: recuperarás hasta el 30 % de tu vida máxima.";
        });
        cambiarFase(seAcerca(true) ? Fase.ACERCAR_JUGADOR : Fase.ATAQUE_JUGADOR);
    }

    /** El mismo reloj alimenta Swing y las pruebas deterministas, siempre desde el EDT. */
    void avanzarAnimacion(long milisegundos) {
        if (cerrado || milisegundos <= 0) return;
        long restante = milisegundos;
        while (restante > 0 && estaAnimando() && !cerrado) {
            int duracion = duracionFase();
            long siguiente = duracion;
            boolean faseAtaque = fase == Fase.ATAQUE_JUGADOR || fase == Fase.ATAQUE_ENEMIGO;
            long momentoImpacto = Math.round(duracion * 0.55);
            if (faseAtaque && !impactoAplicado) siguiente = momentoImpacto;
            long paso = Math.min(restante, Math.max(0, siguiente - faseMs));
            relojMs += paso;
            faseMs += paso;
            restante -= paso;
            if (faseAtaque && !impactoAplicado && faseMs >= momentoImpacto) {
                aplicarImpacto();
            }
            if (faseMs >= duracion) siguienteFase();
        }
        if (!cerrado) relojMs += restante;
        repaint();
    }

    boolean estaAnimando() {
        return fase != Fase.LISTO;
    }

    private int duracionFase() {
        return switch (fase) {
            case ACERCAR_JUGADOR, REGRESAR_JUGADOR, ACERCAR_ENEMIGO, REGRESAR_ENEMIGO -> MOVIMIENTO_MS;
            case ATAQUE_JUGADOR -> switch (accionJugador) {
                case ATACAR -> Math.max(1, SpritesCombatiente.duracion(combate.getParticipante1(), Estado.ATACAR));
                case HABILIDAD -> Math.max(1, SpritesCombatiente.duracion(combate.getParticipante1(), Estado.HABILIDAD));
                case DEFENDER -> 650;
                case CURAR -> 900;
            };
            case ATAQUE_ENEMIGO -> Math.max(1, SpritesCombatiente.duracion(combate.getParticipante2(), Estado.ATACAR));
            case DESENLACE -> Math.max(1, duracionDesenlace);
            case LISTO -> 1;
        };
    }

    private void aplicarImpacto() {
        impactoAplicado = true;
        if (fase == Fase.ATAQUE_JUGADOR) {
            switch (accionJugador) {
                case ATACAR, HABILIDAD -> {
                    danioCausado = combate.atacarJugador(accionJugador == Accion.HABILIDAD);
                    impactoEnemigoMs = relojMs;
                    registro.setText(combate.getParticipante1().getNombre() + " causa " + danioCausado + " de daño.");
                }
                case DEFENDER -> {
                    combate.defenderJugador();
                    registro.setText("Escudo activo: daño del contraataque reducido al 50 %.");
                }
                case CURAR -> {
                    vidaRecuperada = combate.curarJugador();
                    curacionMs = relojMs;
                    registro.setText("Has recuperado " + vidaRecuperada + " PV. El enemigo prepara su respuesta.");
                }
            }
        } else {
            danioRecibido = combate.contraatacar();
            impactoJugadorMs = relojMs;
            registro.setText(combate.getParticipante2().getNombre() + " contraataca: " + danioRecibido + " de daño.");
        }
        actualizarEstado();
    }

    private void cambiarFase(Fase siguiente) {
        fase = siguiente;
        faseMs = 0;
        impactoAplicado = false;
        actualizarEstado();
    }

    private void siguienteFase() {
        switch (fase) {
            case ACERCAR_JUGADOR -> cambiarFase(Fase.ATAQUE_JUGADOR);
            case ATAQUE_JUGADOR -> {
                if (combate.verificarGanador() != null) prepararDesenlace();
                else if (seAcerca(true)) cambiarFase(Fase.REGRESAR_JUGADOR);
                else prepararContraataque();
            }
            case REGRESAR_JUGADOR -> prepararContraataque();
            case ACERCAR_ENEMIGO -> cambiarFase(Fase.ATAQUE_ENEMIGO);
            case ATAQUE_ENEMIGO -> {
                if (combate.verificarGanador() != null) prepararDesenlace();
                else if (seAcerca(false)) cambiarFase(Fase.REGRESAR_ENEMIGO);
                else completarTurno();
            }
            case REGRESAR_ENEMIGO, DESENLACE -> completarTurno();
            case LISTO -> { }
        }
    }

    private void prepararContraataque() {
        cambiarFase(seAcerca(false) ? Fase.ACERCAR_ENEMIGO : Fase.ATAQUE_ENEMIGO);
    }

    private void prepararDesenlace() {
        boolean pierdeJugador = !combate.getParticipante1().estaVivo();
        Personaje derrotado = pierdeJugador ? combate.getParticipante1() : combate.getParticipante2();
        long inicio = pierdeJugador ? impactoJugadorMs : impactoEnemigoMs;
        duracionDesenlace = (int) Math.max(MOVIMIENTO_MS,
                SpritesCombatiente.duracion(derrotado, Estado.DERROTA) - (relojMs - inicio));
        cambiarFase(Fase.DESENLACE);
    }

    private void completarTurno() {
        combate.terminarTurno();
        fase = Fase.LISTO;
        faseMs = 0;
        registro.setText("Turno " + turnoActivo + ": " + switch (accionJugador) {
            case ATACAR, HABILIDAD -> "causaste " + danioCausado + " de daño y recibiste " + danioRecibido + ".";
            case DEFENDER -> "te defendiste y recibiste " + danioRecibido + " de daño reducido.";
            case CURAR -> "recuperaste " + vidaRecuperada + " PV y recibiste " + danioRecibido + " de daño.";
        });
        actualizarEstado();
        Personaje ganador = combate.verificarGanador();
        if (!cerrado && ganador != null && !finalNotificado) {
            finalNotificado = true;
            alFinalizar.accept(ganador);
        }
    }

    private void reiniciarBatalla() {
        if (cerrado) return;
        fase = Fase.LISTO;
        faseMs = 0;
        relojMs = 0;
        impactoJugadorMs = -1;
        impactoEnemigoMs = -1;
        combate.reiniciarCombate();
        finalNotificado = false;
        accionJugador = Accion.ATACAR;
        curacionMs = -1;
        registro.setText("Batalla reiniciada. Elige tu acción para comenzar de nuevo.");
        progresoBatalla.setText("Completa la batalla para guardar tu progreso y desbloquear logros.");
        progresoBatalla.setForeground(TemaJuego.SECUNDARIO);
        progresoBatalla.setToolTipText(null);
        animacionFinal = null;
        actualizarEstado();
    }

    private JProgressBar crearBarra(String nombre, int vidaInicial, Color color) {
        JProgressBar barra = new JProgressBar(0, Math.max(1, vidaInicial));
        barra.setName(nombre);
        TemaJuego.estilizarBarra(barra, color);
        barra.setStringPainted(true);
        barra.setFont(TemaJuego.fuente(Font.BOLD, 11));
        barra.setPreferredSize(new Dimension(260, 19));
        return barra;
    }

    private JPanel crearParticipante(String lado, Personaje personaje, JProgressBar barra) {
        JPanel panel = new JPanel(new BorderLayout(0, 6));
        panel.setOpaque(false);
        String rol = personaje.getRol().toLowerCase(Locale.ROOT);
        String especialidad = rol.contains("runner") || rol.contains("mago") ? "Mago"
                : rol.contains("merc") || rol.contains("guerrero") ? "Guerrero" : "Arquero";
        JLabel etiqueta = new JLabel(lado + ": " + personaje.getNombre() + " · " + especialidad);
        etiqueta.setForeground(TemaJuego.TEXTO);
        etiqueta.setFont(TemaJuego.fuente(Font.BOLD, 13));
        panel.add(etiqueta, BorderLayout.NORTH);
        panel.add(barra, BorderLayout.CENTER);
        return panel;
    }

    private void actualizarEstado() {
        actualizarBarra(vidaJugador, combate.getParticipante1().getVida());
        actualizarBarra(vidaEnemigo, combate.getParticipante2().getVida());
        Personaje ganador = combate.verificarGanador();
        boolean puedeActuar = !cerrado && !estaAnimando() && ganador == null;
        logros.setEnabled(!cerrado && !estaAnimando());
        verAnimacionFinal.setEnabled(!cerrado && !estaAnimando() && ganador != null && animacionFinal != null);
        verAnimacionFinal.setToolTipText(animacionFinal != null
                ? "Vuelve a ver la animación final de esta batalla."
                : "Disponible al terminar un duelo entre personajes distintos.");
        atacar.setEnabled(puedeActuar);
        int faltan = combate.getTurnosRestantesHabilidad();
        habilidad.setEnabled(puedeActuar && combate.puedeRealizar(Accion.HABILIDAD));
        habilidad.setText(faltan == 0 ? "Habilidad especial" : "Habilidad (" + faltan + " turno" + (faltan == 1 ? "" : "s") + ")");
        defender.setEnabled(puedeActuar);
        int faltaCuracion = combate.getTurnosRestantesCuracion();
        curar.setEnabled(puedeActuar && combate.puedeRealizar(Accion.CURAR));
        curar.setText(faltaCuracion == 0 ? "Reparar/curar" : "Curar (" + faltaCuracion + " turno" + (faltaCuracion == 1 ? "" : "s") + ")");
        curar.setToolTipText(combate.getParticipante1().getVida() >= vidaJugador.getMaximum()
                ? "Tu vida está completa. Podrás curarte cuando recibas daño."
                : "Recupera hasta un 30 % de tu vida máxima y consume un turno. Recarga en tres turnos.");
        if (estaAnimando()) {
            boolean rival = fase == Fase.ACERCAR_ENEMIGO || fase == Fase.ATAQUE_ENEMIGO
                    || fase == Fase.REGRESAR_ENEMIGO;
            estado.setText(fase == Fase.DESENLACE ? "El combate ha terminado…"
                    : "Turno " + turnoActivo + " · " + (rival ? "Contraataque enemigo" : switch (accionJugador) {
                        case ATACAR -> "Tu ataque";
                        case HABILIDAD -> "Habilidad especial";
                        case DEFENDER -> "Defensa";
                        case CURAR -> "Reparación / curación";
                    }));
        } else if (ganador == combate.getParticipante1()) {
            estado.setText("¡Victoria! " + ganador.getNombre() + " gana la batalla.");
        } else if (ganador != null) {
            estado.setText("Derrota. " + ganador.getNombre() + " gana la batalla.");
        } else {
            estado.setText("Turno " + combate.getTurno() + " · Elige tu acción");
        }
        repaint();
    }

    private void actualizarBarra(JProgressBar barra, int vida) {
        barra.setValue(vida);
        barra.setString(vida + " / " + barra.getMaximum() + " PV");
    }
}
