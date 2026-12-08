package battlelegends;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Font;
import java.lang.reflect.InvocationTargetException;
import java.net.URL;
import java.util.concurrent.atomic.AtomicBoolean;
import javax.swing.BorderFactory;
import javax.swing.ImageIcon;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;

public class Cinematica {

    private final String tipo;
    private final String recurso;
    private JDialog ventanaActual;
    private boolean detenida;

    public Cinematica(String tipo, String recurso) {
        this.tipo = tipo;
        this.recurso = recurso;
    }

    public void reproducir() {
        reproducirConContinuacion();
    }

    public boolean reproducirConContinuacion() {
        if (SwingUtilities.isEventDispatchThread()) {
            return mostrarEnEdt();
        }

        AtomicBoolean continuar = new AtomicBoolean();
        try {
            SwingUtilities.invokeAndWait(() -> continuar.set(mostrarEnEdt()));
        } catch (InterruptedException e) {
            detener();
            Thread.currentThread().interrupt();
            return false;
        } catch (InvocationTargetException e) {
            throw new IllegalStateException("No se pudo mostrar la cinemática.", e.getCause());
        }
        return continuar.get();
    }

    private boolean mostrarEnEdt() {
        if (ventanaActual != null) {
            return false;
        }
        detenida = false;
        JPanel panel = crearPanel();
        String[] opciones = {"Comenzar historia", "Volver al menú"};
        JOptionPane selector = new JOptionPane(panel, JOptionPane.PLAIN_MESSAGE,
                JOptionPane.DEFAULT_OPTION, null, opciones, opciones[0]);
        try {
            ventanaActual = selector.createDialog(null, "BATTLE LEGENDS - Modo Historia");
            ventanaActual.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
            ventanaActual.setResizable(false);
            ventanaActual.setVisible(true);
            return !detenida && opciones[0].equals(selector.getValue());
        } finally {
            if (ventanaActual != null) {
                ventanaActual.dispose();
                ventanaActual = null;
            }
            liberarAnimacion(panel);
        }
    }

    JPanel crearPanel() {
        JPanel panel = new JPanel(new BorderLayout(0, 14));
        panel.setName("cinematica-historia");
        panel.setBackground(new Color(18, 20, 29));
        panel.setBorder(BorderFactory.createEmptyBorder(18, 20, 18, 20));

        JLabel titulo = new JLabel(tipo, SwingConstants.CENTER);
        titulo.setForeground(new Color(255, 100, 116));
        titulo.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 20));
        panel.add(titulo, BorderLayout.NORTH);

        ImageIcon animacion = cargarAnimacion();
        JLabel imagen = new JLabel("", animacion, SwingConstants.CENTER);
        imagen.setName("gif-historia");
        imagen.setOpaque(true);
        imagen.setBackground(Color.BLACK);
        imagen.setForeground(Color.WHITE);
        if (animacion == null) {
            imagen.setText("La cinemática no está disponible. Puedes continuar con la historia.");
        }
        panel.add(imagen, BorderLayout.CENTER);

        JLabel ayuda = new JLabel("Pulsa Comenzar historia cuando quieras continuar.", SwingConstants.CENTER);
        ayuda.setForeground(Color.WHITE);
        ayuda.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 14));
        panel.add(ayuda, BorderLayout.SOUTH);
        return panel;
    }

    ImageIcon cargarAnimacion() {
        URL ubicacion = RecursosJuego.localizar(recurso);
        if (ubicacion == null) {
            return null;
        }
        // ImageIcon conserva el productor de fotogramas y la velocidad del GIF original.
        ImageIcon animacion = new ImageIcon(ubicacion);
        if (animacion.getIconWidth() <= 0 || animacion.getIconHeight() <= 0) {
            animacion.getImage().flush();
            return null;
        }
        return animacion;
    }

    public void detener() {
        Runnable cerrar = () -> {
            detenida = true;
            if (ventanaActual != null) {
                ventanaActual.dispose();
            }
        };
        if (SwingUtilities.isEventDispatchThread()) {
            cerrar.run();
        } else {
            SwingUtilities.invokeLater(cerrar);
        }
    }

    private void liberarAnimacion(JPanel panel) {
        for (Component componente : panel.getComponents()) {
            if (componente instanceof JLabel) {
                JLabel etiqueta = (JLabel) componente;
                if (etiqueta.getIcon() instanceof ImageIcon) {
                    ImageIcon animacion = (ImageIcon) etiqueta.getIcon();
                    etiqueta.setIcon(null);
                    animacion.getImage().flush();
                }
            }
        }
    }
}
