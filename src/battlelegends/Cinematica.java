package battlelegends;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.Toolkit;
import java.net.URL;
import javax.swing.JDialog;
import javax.swing.JPanel;

/**
 * Cinemática de la historia: una imagen (normalmente un GIF animado) guardada
 * en el paquete battlelegends/recursos. "tipo" describe el recurso ("gif") y
 * "recurso" es el nombre del archivo, por ejemplo "combo.gif".
 */
public class Cinematica {

    private String tipo;
    private String recurso;
    private Image imagen;
    private JDialog ventana;

    public Cinematica(String tipo, String recurso) {
        this.tipo = tipo;
        this.recurso = recurso;
    }

    public String getTipo() {
        return tipo;
    }

    public String getRecurso() {
        return recurso;
    }

    /** Carga la imagen (animada si es GIF). Devuelve null si el archivo no existe. */
    public Image getImagen() {
        if (imagen == null && recurso != null) {
            URL url = Cinematica.class.getResource("recursos/" + recurso);
            if (url != null) {
                imagen = Toolkit.getDefaultToolkit().getImage(url);
            }
        }
        return imagen;
    }

    public void reproducir() {
        SistemaSonido.efecto("glitch");
        ventana = new JDialog((java.awt.Frame) null, "BATTLE LEGENDS", true);
        ventana.add(new PanelImagen(getImagen()));
        ventana.pack();
        ventana.setResizable(false);
        ventana.setLocationRelativeTo(null);
        ventana.setVisible(true);
    }

    public void detener() {
        if (ventana != null) {
            ventana.dispose();
            ventana = null;
        }
    }

    /**
     * Panel que dibuja una imagen escalada al tamaño del panel conservando la
     * proporción. Al ser el ImageObserver, el GIF se anima solo.
     */
    public static class PanelImagen extends JPanel {

        private Image imagen;

        public PanelImagen(Image imagen) {
            this.imagen = imagen;
            setBackground(Color.BLACK);
            setPreferredSize(new Dimension(640, 356));
        }

        public void setImagen(Image imagen) {
            this.imagen = imagen;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g0) {
            super.paintComponent(g0);
            if (imagen == null) {
                return;
            }
            int iw = imagen.getWidth(this);
            int ih = imagen.getHeight(this);
            if (iw <= 0 || ih <= 0) {
                return; // aún cargando; se vuelve a pintar cuando llegue
            }
            Graphics2D g = (Graphics2D) g0.create();
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                    RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            double esc = Math.max((double) getWidth() / iw, (double) getHeight() / ih);
            int w = (int) Math.round(iw * esc);
            int h = (int) Math.round(ih * esc);
            g.drawImage(imagen, (getWidth() - w) / 2, (getHeight() - h) / 2, w, h, this);
            g.dispose();
        }
    }
}
