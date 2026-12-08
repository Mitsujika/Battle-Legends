package battlelegends;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Frame;
import java.awt.GridLayout;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JSlider;
import javax.swing.SwingUtilities;
import java.util.Map;
import battlelegends.logros.ProgresoJuego;

public class Configuracion {

    private int volumen;
    private String dificultad;
    private boolean gore;
    private OpcionGore opcionGore;
    private SistemaSonido sistemaSonido;

    public Configuracion() {
        volumen = 70;
        dificultad = "Normal";
        gore = false;

        opcionGore = new OpcionGore();
        sistemaSonido = new SistemaSonido();
        cargarPreferenciasGuardadas();
    }

    /** Recupera ajustes, manteniendo los valores actuales si no hay datos válidos. */
    public void cargarPreferenciasGuardadas() {
        try {
            ProgresoJuego progreso = ProgresoJuego.instancia();
            progreso.leerConfiguracion("volumen").ifPresent(valor -> {
                try {
                    int guardado = Integer.parseInt(valor);
                    if (guardado >= 0 && guardado <= 100) volumen = guardado;
                } catch (NumberFormatException ignorada) { }
            });
            progreso.leerConfiguracion("dificultad").filter(valor ->
                    "Fácil".equals(valor) || "Normal".equals(valor) || "Difícil".equals(valor))
                    .ifPresent(valor -> dificultad = valor);
            progreso.leerConfiguracion("gore").filter(valor ->
                    "true".equals(valor) || "false".equals(valor))
                    .ifPresent(valor -> gore = Boolean.parseBoolean(valor));
            if (gore) opcionGore.habilitarGore();
            else opcionGore.deshabilitarGore();
        } catch (IllegalStateException error) {
            System.err.println("No se pudieron recuperar los ajustes: " + error.getMessage());
        }
    }

    public void guardarPreferencias() {
        ProgresoJuego.instancia().guardarConfiguracion(Map.of(
                "volumen", Integer.toString(volumen), "dificultad", dificultad,
                "gore", Boolean.toString(gore)));
    }

    public int getVolumen() {
        return volumen;
    }

    public void mostrarConfiguracion() {
        if (!SwingUtilities.isEventDispatchThread()) {
            SwingUtilities.invokeLater(this::mostrarConfiguracion);
            return;
        }
        JDialog ventana = new JDialog((Frame) null, "BATTLE LEGENDS - Configuración", true);
        ventana.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        ventana.setContentPane(crearPanelConfiguracion(ventana::dispose));
        ventana.pack();
        ventana.setResizable(false);
        ventana.setLocationRelativeTo(null);
        ventana.setVisible(true);
    }

    JPanel crearPanelConfiguracion(Runnable volver) {
        JPanel contenido = new JPanel(new BorderLayout(0, 16));
        contenido.setName("panel-configuracion");
        contenido.setBackground(TemaJuego.FONDO);
        contenido.setBorder(BorderFactory.createEmptyBorder(22, 24, 22, 24));
        contenido.setPreferredSize(new Dimension(560, 445));

        JPanel cabecera = new JPanel(new BorderLayout(0, 8));
        cabecera.setOpaque(false);
        JLabel titulo = new JLabel("Configuración");
        titulo.setForeground(TemaJuego.TEXTO);
        titulo.setFont(TemaJuego.fuente(Font.BOLD, 26));
        JLabel subtitulo = new JLabel("Ajusta tu próxima batalla. Tus preferencias se conservan.");
        subtitulo.setForeground(TemaJuego.SECUNDARIO);
        subtitulo.setFont(TemaJuego.fuente(Font.PLAIN, 13));
        cabecera.add(titulo, BorderLayout.NORTH);
        cabecera.add(subtitulo, BorderLayout.CENTER);
        contenido.add(cabecera, BorderLayout.NORTH);

        JPanel opciones = TemaJuego.panelTarjeta(new GridLayout(3, 1, 0, 14));
        JSlider volumenElegido = new JSlider(0, 100, volumen);
        volumenElegido.setName("volumen-configuracion");
        volumenElegido.setOpaque(false);
        volumenElegido.setForeground(TemaJuego.CIAN);
        volumenElegido.setBackground(TemaJuego.SUPERFICIE);
        volumenElegido.setToolTipText("Volumen del juego entre 0 y 100 %.");
        JLabel valorVolumen = etiqueta("Volumen · " + volumen + " %");
        volumenElegido.addChangeListener(event -> valorVolumen.setText("Volumen · " + volumenElegido.getValue() + " %"));
        JPanel volumenPanel = new JPanel(new BorderLayout(0, 4));
        volumenPanel.setOpaque(false);
        volumenPanel.add(valorVolumen, BorderLayout.NORTH);
        volumenPanel.add(volumenElegido, BorderLayout.CENTER);
        opciones.add(volumenPanel);

        JComboBox<String> dificultadElegida = new JComboBox<>(new String[] {"Fácil", "Normal", "Difícil"});
        dificultadElegida.setName("dificultad-configuracion");
        dificultadElegida.setSelectedItem(dificultad);
        TemaJuego.estilizarCombo(dificultadElegida);
        JPanel dificultadPanel = new JPanel(new BorderLayout(0, 5));
        dificultadPanel.setOpaque(false);
        dificultadPanel.add(etiqueta("Dificultad"), BorderLayout.NORTH);
        dificultadPanel.add(dificultadElegida, BorderLayout.CENTER);
        opciones.add(dificultadPanel);

        JCheckBox animacion = new JCheckBox("Reproducir automáticamente la cinemática final (Gore)", gore);
        animacion.setName("gore-configuracion");
        animacion.setOpaque(false);
        animacion.setForeground(TemaJuego.TEXTO);
        animacion.setFont(TemaJuego.fuente(Font.PLAIN, 12));
        animacion.setToolTipText("Solo afecta a la cinemática final; los personajes se animan siempre.");
        JPanel animacionPanel = new JPanel(new BorderLayout(0, 4));
        animacionPanel.setOpaque(false);
        animacionPanel.add(animacion, BorderLayout.CENTER);
        JLabel detalle = new JLabel("Los movimientos, ataques y habilidades siempre están animados.");
        detalle.setForeground(TemaJuego.SECUNDARIO);
        detalle.setFont(TemaJuego.fuente(Font.PLAIN, 11));
        animacionPanel.add(detalle, BorderLayout.SOUTH);
        opciones.add(animacionPanel);
        contenido.add(opciones, BorderLayout.CENTER);

        JLabel estado = new JLabel(" ");
        estado.setName("estado-configuracion");
        estado.setForeground(TemaJuego.SECUNDARIO);
        estado.setFont(TemaJuego.fuente(Font.PLAIN, 12));
        JButton guardar = new JButton("Aplicar cambios");
        guardar.setName("aplicar-configuracion");
        TemaJuego.estilizarBoton(guardar, true);
        guardar.addActionListener(event -> {
            cambiarVolumen(volumenElegido.getValue());
            cambiarDificultad((String) dificultadElegida.getSelectedItem());
            if (animacion.isSelected()) activarGore();
            else desactivarGore();
            try {
                guardarPreferencias();
                estado.setForeground(TemaJuego.VERDE);
                estado.setText("Preferencias guardadas para tus próximas partidas.");
                estado.setToolTipText(null);
            } catch (IllegalStateException error) {
                estado.setForeground(TemaJuego.ACENTO);
                estado.setText("Los cambios se aplicaron a esta sesión, pero no se pudieron guardar.");
                estado.setToolTipText(error.getMessage());
            }
        });
        JButton cerrar = new JButton("Volver al menú");
        cerrar.setName("volver-configuracion");
        TemaJuego.estilizarBoton(cerrar, false);
        cerrar.addActionListener(event -> volver.run());
        JPanel botones = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        botones.setOpaque(false);
        botones.add(cerrar);
        botones.add(guardar);
        JPanel pie = new JPanel(new BorderLayout(0, 9));
        pie.setOpaque(false);
        pie.add(estado, BorderLayout.NORTH);
        pie.add(botones, BorderLayout.SOUTH);
        contenido.add(pie, BorderLayout.SOUTH);
        return contenido;
    }

    private static JLabel etiqueta(String texto) {
        JLabel etiqueta = new JLabel(texto);
        etiqueta.setForeground(TemaJuego.TEXTO);
        etiqueta.setFont(TemaJuego.fuente(Font.BOLD, 13));
        return etiqueta;
    }

    public void cambiarVolumen(int nuevoVolumen) {
        if (nuevoVolumen >= 0 && nuevoVolumen <= 100) {
            volumen = nuevoVolumen;
            sistemaSonido.ajustarVolumen();
        } else {
            JOptionPane.showMessageDialog(
                null,
                "El volumen debe estar entre 0 y 100."
            );
        }
    }

    public void cambiarDificultad(String nuevaDificultad) {
        dificultad = nuevaDificultad;
    }

    public String getDificultad() {
        return dificultad;
    }

    public boolean isGoreActivado() {
        return gore;
    }

    public void activarGore() {
        opcionGore.habilitarGore();
        gore = true;
    }

    public void desactivarGore() {
        opcionGore.deshabilitarGore();
        gore = false;
    }

    public void aplicarCambios() {
        try {
            guardarPreferencias();
        } catch (IllegalStateException error) {
            JOptionPane.showMessageDialog(null,
                    "Los ajustes se aplicaron a esta sesión, pero no se pudieron guardar.\n"
                    + error.getMessage(), "Configuración", JOptionPane.WARNING_MESSAGE);
            return;
        }
        JOptionPane.showMessageDialog(
            null,
            "¡Configuración aplicada correctamente!"
        );
    }
}
