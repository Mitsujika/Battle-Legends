package battlelegends;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GradientPaint;
import java.awt.RenderingHints;
import java.util.Random;
import javax.swing.JPanel;
import javax.swing.Timer;

/**
 * Fondo animado estilo ciudad cyberpunk (cielo neón, sol retro, edificios con
 * ventanas, suelo en cuadrícula y lluvia). Se dibuja por código, así que no
 * depende de ningún archivo de imagen.
 *
 * Puede mostrar un título y un subtítulo encima. Otras clases pueden heredar
 * de FondoPanel y agregar sus propios componentes encima del fondo.
 */
public class FondoPanel extends JPanel {

    private static final Color CIAN = new Color(0, 240, 255);
    private static final Color MAGENTA = new Color(255, 40, 160);

    // Edificios normalizados: {x, ancho, alto}
    private final double[][] edificiosLejanos;
    private final double[][] edificiosCercanos;
    private final int[] semillaLejanos;
    private final int[] semillaCercanos;

    // Lluvia normalizada
    private final double[] lluviaX = new double[90];
    private final double[] lluviaY = new double[90];
    private final double[] lluviaV = new double[90];

    private final Timer reloj;
    private long tick = 0;

    private String titulo;
    private String subtitulo;

    public FondoPanel() {
        this(null, null);
    }

    public FondoPanel(String titulo, String subtitulo) {
        this.titulo = titulo;
        this.subtitulo = subtitulo;
        setPreferredSize(new Dimension(560, 300));
        setOpaque(true);

        Random r = new Random(7);
        edificiosLejanos = generarEdificios(r, 16, 0.30, 0.55);
        edificiosCercanos = generarEdificios(r, 10, 0.40, 0.80);
        semillaLejanos = new int[edificiosLejanos.length];
        semillaCercanos = new int[edificiosCercanos.length];
        for (int i = 0; i < semillaLejanos.length; i++) {
            semillaLejanos[i] = r.nextInt(1000);
        }
        for (int i = 0; i < semillaCercanos.length; i++) {
            semillaCercanos[i] = r.nextInt(1000);
        }
        for (int i = 0; i < lluviaX.length; i++) {
            lluviaX[i] = r.nextDouble();
            lluviaY[i] = r.nextDouble();
            lluviaV[i] = 0.015 + r.nextDouble() * 0.02;
        }

        reloj = new Timer(40, e -> {
            tick++;
            for (int i = 0; i < lluviaY.length; i++) {
                lluviaY[i] += lluviaV[i];
                lluviaX[i] -= lluviaV[i] * 0.25;
                if (lluviaY[i] > 1.0) {
                    lluviaY[i] = 0;
                    lluviaX[i] = 0.1 + Math.random() * 1.0;
                }
            }
            alAvanzarAnimacion();
            repaint();
        });
    }

    /** Hook para que las clases hijas animen sus propias cosas en cada cuadro. */
    protected void alAvanzarAnimacion() {
    }

    protected long getTick() {
        return tick;
    }

    public void setTextos(String titulo, String subtitulo) {
        this.titulo = titulo;
        this.subtitulo = subtitulo;
        repaint();
    }

    @Override
    public void addNotify() {
        super.addNotify();
        reloj.start();
    }

    @Override
    public void removeNotify() {
        reloj.stop();
        super.removeNotify();
    }

    private double[][] generarEdificios(Random r, int cantidad, double altoMin, double altoMax) {
        double[][] res = new double[cantidad][3];
        double paso = 1.15 / cantidad;
        for (int i = 0; i < cantidad; i++) {
            res[i][0] = -0.05 + i * paso;
            res[i][1] = paso * (0.85 + r.nextDouble() * 0.5);
            res[i][2] = altoMin + r.nextDouble() * (altoMax - altoMin);
        }
        return res;
    }

    @Override
    protected void paintComponent(Graphics g0) {
        super.paintComponent(g0);
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) {
            g.dispose();
            return;
        }
        int horizonte = (int) (h * 0.68);

        // Cielo
        g.setPaint(new GradientPaint(0, 0, new Color(8, 2, 32), 0, horizonte, new Color(120, 10, 110)));
        g.fillRect(0, 0, w, horizonte);

        // Sol retro con franjas
        int radio = (int) (Math.min(w, h) * 0.30);
        int cx = w / 2;
        int cy = horizonte - (int) (radio * 0.45);
        g.setPaint(new GradientPaint(0, cy - radio, new Color(255, 230, 90),
                0, cy + radio, new Color(255, 40, 140)));
        g.fillOval(cx - radio, cy - radio, radio * 2, radio * 2);
        g.setColor(new Color(40, 4, 60));
        for (int i = 0; i < 6; i++) {
            int yy = cy + (int) (radio * (0.05 + i * 0.16));
            int grosor = Math.max(1, (int) (radio * (0.02 + i * 0.018)));
            g.fillRect(cx - radio, yy, radio * 2, grosor);
        }

        // Edificios
        dibujarEdificios(g, edificiosLejanos, semillaLejanos, w, horizonte,
                new Color(24, 6, 48), false, 0.35);
        dibujarEdificios(g, edificiosCercanos, semillaCercanos, w, horizonte,
                new Color(12, 4, 28), true, 1.0);

        // Suelo
        g.setPaint(new GradientPaint(0, horizonte, new Color(30, 0, 50), 0, h, new Color(6, 0, 16)));
        g.fillRect(0, horizonte, w, h - horizonte);
        dibujarCuadricula(g, w, h, horizonte);

        // Resplandor del horizonte
        g.setPaint(new GradientPaint(0, horizonte - 6, new Color(255, 40, 160, 0),
                0, horizonte, new Color(255, 40, 160, 200)));
        g.fillRect(0, horizonte - 6, w, 6);
        g.setColor(CIAN);
        g.fillRect(0, horizonte, w, 2);

        // Lluvia
        g.setColor(new Color(150, 220, 255, 90));
        g.setStroke(new BasicStroke(1f));
        for (int i = 0; i < lluviaX.length; i++) {
            int x = (int) (lluviaX[i] * w);
            int y = (int) (lluviaY[i] * h);
            g.drawLine(x, y, x - 3, y + 12);
        }

        // Líneas de escaneo y viñeta
        g.setColor(new Color(0, 0, 0, 38));
        for (int y = 0; y < h; y += 3) {
            g.drawLine(0, y, w, y);
        }
        g.setPaint(new GradientPaint(0, 0, new Color(0, 0, 0, 120), 0, h / 5, new Color(0, 0, 0, 0)));
        g.fillRect(0, 0, w, h / 5);

        dibujarTextos(g, w, h);
        g.dispose();
    }

    private void dibujarEdificios(Graphics2D g, double[][] edificios, int[] semillas,
            int w, int horizonte, Color color, boolean cercanos, double brilloVentanas) {
        for (int i = 0; i < edificios.length; i++) {
            int bx = (int) (edificios[i][0] * w);
            int bw = Math.max(8, (int) (edificios[i][1] * w));
            int bh = (int) (edificios[i][2] * horizonte);
            int by = horizonte - bh;

            g.setColor(color);
            g.fillRect(bx, by, bw, bh);

            // Borde de neón en la parte superior
            Color neon = (i % 2 == 0) ? CIAN : MAGENTA;
            g.setColor(new Color(neon.getRed(), neon.getGreen(), neon.getBlue(), cercanos ? 200 : 90));
            g.fillRect(bx, by, bw, 2);

            // Ventanas
            int celda = cercanos ? 9 : 7;
            int columnas = Math.max(1, (bw - 6) / celda);
            int filas = Math.max(1, (bh - 10) / (celda + 3));
            for (int c = 0; c < columnas; c++) {
                for (int f = 0; f < filas; f++) {
                    int hash = ((c * 73856093) ^ (f * 19349663) ^ (semillas[i] * 83492791)) & 255;
                    if (hash < 95) {
                        boolean parpadea = hash % 11 == 0;
                        if (parpadea && ((tick / 8 + hash) % 5 == 0)) {
                            continue;
                        }
                        Color base = (hash % 3 == 0) ? CIAN : (hash % 3 == 1 ? new Color(255, 210, 80) : MAGENTA);
                        g.setColor(new Color(base.getRed(), base.getGreen(), base.getBlue(),
                                (int) (200 * brilloVentanas)));
                        g.fillRect(bx + 4 + c * celda, by + 8 + f * (celda + 3), celda - 4, celda - 2);
                    }
                }
            }

            // Cartel de neón que parpadea en algunos edificios cercanos
            if (cercanos && i % 3 == 1 && ((tick / 10) % 7 != 0)) {
                g.setColor(new Color(MAGENTA.getRed(), MAGENTA.getGreen(), MAGENTA.getBlue(), 220));
                g.fillRect(bx + bw / 4, by + bh / 3, bw / 2, 5);
                g.setColor(new Color(255, 40, 160, 60));
                g.fillRect(bx + bw / 4 - 3, by + bh / 3 - 3, bw / 2 + 6, 11);
            }
        }
    }

    private void dibujarCuadricula(Graphics2D g, int w, int h, int horizonte) {
        g.setStroke(new BasicStroke(1f));
        int alto = h - horizonte;

        // Líneas horizontales que avanzan hacia el jugador
        for (int i = 0; i < 12; i++) {
            double t = ((i + (tick % 40) / 40.0) / 12.0);
            double curva = t * t;
            int y = horizonte + (int) (curva * alto);
            g.setColor(new Color(255, 40, 160, (int) (40 + 150 * curva)));
            g.drawLine(0, y, w, y);
        }
        // Líneas que convergen en el punto de fuga
        int cx = w / 2;
        for (int i = -12; i <= 12; i++) {
            int xAbajo = cx + i * (w / 10);
            g.setColor(new Color(0, 240, 255, 90));
            g.drawLine(cx + i * (w / 90), horizonte, xAbajo, h);
        }
    }

    private void dibujarTextos(Graphics2D g, int w, int h) {
        if (titulo != null && !titulo.isEmpty()) {
            int tam = Math.max(18, Math.min(w / 12, 46));
            Font fuente = new Font("Monospaced", Font.BOLD, tam);
            g.setFont(fuente);
            FontMetrics fm = g.getFontMetrics();
            int tx = (w - fm.stringWidth(titulo)) / 2;
            int ty = (int) (h * 0.20) + fm.getAscent() / 2;
            g.setColor(new Color(255, 40, 160, 90));
            g.drawString(titulo, tx - 3, ty + 3);
            g.setColor(new Color(0, 240, 255, 110));
            g.drawString(titulo, tx + 3, ty - 2);
            g.setColor(Color.WHITE);
            g.drawString(titulo, tx, ty);
        }
        if (subtitulo != null && !subtitulo.isEmpty()) {
            Font fuente = new Font("Monospaced", Font.PLAIN, Math.max(12, Math.min(w / 36, 16)));
            g.setFont(fuente);
            FontMetrics fm = g.getFontMetrics();
            String[] lineas = subtitulo.split("\n");
            int altoTotal = lineas.length * (fm.getHeight() + 2);
            int y = h - altoTotal - 14;
            g.setColor(new Color(0, 0, 0, 150));
            int anchoMax = 0;
            for (String l : lineas) {
                anchoMax = Math.max(anchoMax, fm.stringWidth(l));
            }
            g.fillRoundRect((w - anchoMax) / 2 - 12, y - fm.getAscent() - 2,
                    anchoMax + 24, altoTotal + 8, 12, 12);
            g.setColor(new Color(220, 255, 255));
            for (String l : lineas) {
                g.drawString(l, (w - fm.stringWidth(l)) / 2, y);
                y += fm.getHeight() + 2;
            }
        }
    }
}
