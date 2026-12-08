package battlelegends;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LayoutManager;
import java.awt.RenderingHints;
import javax.swing.AbstractButton;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.UIManager;
import javax.swing.plaf.basic.BasicButtonUI;
import javax.swing.plaf.basic.BasicArrowButton;
import javax.swing.plaf.basic.BasicComboBoxUI;
import javax.swing.plaf.basic.BasicGraphicsUtils;
import javax.swing.plaf.basic.BasicProgressBarUI;
import javax.swing.plaf.basic.BasicTabbedPaneUI;

/** Estilo compartido de Swing. No contiene reglas ni estado del juego. */
public final class TemaJuego {
    public static final Color FONDO = new Color(10, 13, 20);
    public static final Color SUPERFICIE = new Color(21, 28, 40);
    public static final Color BORDE = new Color(43, 55, 72);
    public static final Color TEXTO = new Color(238, 242, 250);
    public static final Color SECUNDARIO = new Color(149, 164, 186);
    public static final Color ACENTO = new Color(255, 96, 119);
    public static final Color CIAN = new Color(99, 216, 237);
    public static final Color VERDE = new Color(89, 213, 173);

    private TemaJuego() { }

    public static Font fuente(int estilo, int tamano) {
        return new Font("Segoe UI", estilo, tamano);
    }

    public static void aplicar() {
        for (String clave : new String[] {"Panel.background", "OptionPane.background", "Viewport.background"}) {
            UIManager.put(clave, FONDO);
        }
        for (String clave : new String[] {"Label.foreground", "OptionPane.messageForeground", "CheckBox.foreground"}) {
            UIManager.put(clave, TEXTO);
        }
        for (String clave : new String[] {"Label.font", "Button.font", "ComboBox.font", "CheckBox.font",
                "OptionPane.messageFont", "OptionPane.buttonFont", "TextField.font", "Table.font"}) {
            UIManager.put(clave, fuente(Font.PLAIN, 13));
        }
        UIManager.put("Button.background", SUPERFICIE);
        UIManager.put("Button.foreground", TEXTO);
        UIManager.put("Button.disabledText", SECUNDARIO);
        UIManager.put("CheckBox.background", FONDO);
        UIManager.put("CheckBox.focus", CIAN);
        UIManager.put("ComboBox.background", SUPERFICIE);
        UIManager.put("ComboBox.foreground", TEXTO);
        UIManager.put("ComboBox.selectionBackground", BORDE);
        UIManager.put("ComboBox.selectionForeground", TEXTO);
        UIManager.put("List.background", SUPERFICIE);
        UIManager.put("List.foreground", TEXTO);
        UIManager.put("TextField.background", SUPERFICIE);
        UIManager.put("TextField.foreground", TEXTO);
        UIManager.put("TextField.caretForeground", CIAN);
        UIManager.put("ScrollBar.background", FONDO);
        UIManager.put("ScrollBar.thumb", BORDE);
        UIManager.put("ScrollBar.width", 10);
        UIManager.put("ToolTip.background", SUPERFICIE);
        UIManager.put("ToolTip.foreground", TEXTO);
    }

    public static void estilizarBoton(JButton boton, boolean principal) {
        boton.setOpaque(false);
        boton.setContentAreaFilled(false);
        boton.setBorderPainted(false);
        boton.setFocusPainted(false);
        boton.setRolloverEnabled(true);
        boton.setFont(fuente(Font.BOLD, 12));
        boton.setForeground(principal ? FONDO : TEXTO);
        boton.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        boton.setBorder(BorderFactory.createEmptyBorder(9, 14, 9, 14));
        boton.setUI(new BasicButtonUI() {
            @Override protected void paintText(Graphics g, AbstractButton b, java.awt.Rectangle r, String texto) {
                g.setColor(b.isEnabled() ? b.getForeground() : SECUNDARIO);
                g.setFont(b.getFont());
                BasicGraphicsUtils.drawStringUnderlineCharAt(g, texto, b.getDisplayedMnemonicIndex(),
                        r.x, r.y + g.getFontMetrics().getAscent());
            }
            @Override public void paint(Graphics graphics, JComponent component) {
                AbstractButton b = (AbstractButton) component;
                Graphics2D g = (Graphics2D) graphics.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                boolean activo = b.isEnabled();
                boolean sobre = b.getModel().isRollover() || b.hasFocus();
                Color arriba = principal && activo ? ACENTO : SUPERFICIE;
                Color abajo = principal && activo ? new Color(231, 72, 104) : new Color(16, 23, 34);
                if (sobre && activo && !principal) arriba = new Color(35, 50, 68);
                if (b.getModel().isPressed() && activo) abajo = arriba.darker();
                g.setPaint(new GradientPaint(0, 0, arriba, 0, b.getHeight(), abajo));
                g.fillRoundRect(0, 0, b.getWidth() - 1, b.getHeight() - 1, 12, 12);
                g.setColor(activo && sobre ? CIAN : principal && activo ? ACENTO : BORDE);
                g.setStroke(new BasicStroke(b.hasFocus() ? 2f : 1f));
                g.drawRoundRect(1, 1, b.getWidth() - 3, b.getHeight() - 3, 12, 12);
                g.dispose();
                super.paint(graphics, component);
            }
        });
    }

    public static void estilizarBarra(JProgressBar barra, Color color) {
        barra.setBackground(new Color(11, 17, 26));
        barra.setForeground(color);
        barra.setFont(fuente(Font.BOLD, 12));
        barra.setBorder(BorderFactory.createLineBorder(BORDE));
        barra.setUI(new BasicProgressBarUI() {
            @Override protected Color getSelectionBackground() { return TEXTO; }
            @Override protected Color getSelectionForeground() { return FONDO; }
        });
    }

    public static void estilizarCombo(JComboBox<?> combo) {
        combo.setUI(new BasicComboBoxUI() {
            @Override protected JButton createArrowButton() {
                JButton flecha = new BasicArrowButton(javax.swing.SwingConstants.SOUTH,
                        SUPERFICIE, SUPERFICIE, CIAN, SUPERFICIE);
                flecha.setBorder(BorderFactory.createEmptyBorder());
                return flecha;
            }
        });
        combo.setBackground(SUPERFICIE);
        combo.setForeground(TEXTO);
        combo.setFont(fuente(Font.PLAIN, 14));
        combo.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(BORDE),
                BorderFactory.createEmptyBorder(4, 6, 4, 6)));
        combo.setFocusable(true);
        combo.setRenderer(new DefaultListCellRenderer() {
            @Override public java.awt.Component getListCellRendererComponent(javax.swing.JList<?> lista,
                    Object valor, int indice, boolean elegido, boolean foco) {
                super.getListCellRendererComponent(lista, valor, indice, elegido, foco);
                setBackground(elegido ? BORDE : SUPERFICIE);
                setForeground(TEXTO);
                setFont(fuente(Font.PLAIN, 14));
                setBorder(BorderFactory.createEmptyBorder(5, 7, 5, 7));
                return this;
            }
        });
    }

    public static void estilizarTabla(JTable tabla) {
        tabla.setBackground(SUPERFICIE);
        tabla.setForeground(TEXTO);
        tabla.setFont(fuente(Font.PLAIN, 13));
        tabla.setRowHeight(44);
        tabla.setSelectionBackground(new Color(39, 64, 81));
        tabla.setSelectionForeground(TEXTO);
        tabla.setGridColor(BORDE);
        tabla.setShowVerticalLines(false);
        tabla.setIntercellSpacing(new java.awt.Dimension(0, 1));
        tabla.getTableHeader().setBackground(FONDO);
        tabla.getTableHeader().setForeground(SECUNDARIO);
        tabla.getTableHeader().setFont(fuente(Font.BOLD, 12));
        tabla.getTableHeader().setPreferredSize(new java.awt.Dimension(0, 38));
    }

    public static void estilizarPestanas(JTabbedPane tabs) {
        tabs.setBackground(FONDO);
        tabs.setForeground(SECUNDARIO);
        tabs.setFont(fuente(Font.BOLD, 13));
        tabs.setBorder(BorderFactory.createEmptyBorder());
        tabs.setUI(new BasicTabbedPaneUI() {
            @Override protected void installDefaults() {
                super.installDefaults();
                tabInsets = new java.awt.Insets(11, 17, 11, 17);
                contentBorderInsets = new java.awt.Insets(1, 0, 0, 0);
            }
            @Override protected void paintTabBackground(Graphics g, int p, int i, int x, int y, int w, int h, boolean selected) {
                g.setColor(selected ? SUPERFICIE : FONDO);
                g.fillRect(x, y, w, h);
                if (selected) { g.setColor(CIAN); g.fillRect(x + 7, y + h - 3, w - 14, 3); }
            }
            @Override protected void paintTabBorder(Graphics g, int p, int i, int x, int y, int w, int h, boolean s) { }
            @Override protected void paintContentBorder(Graphics g, int p, int selected) { }
            @Override protected void paintFocusIndicator(Graphics g, int p, java.awt.Rectangle[] rs, int i,
                    java.awt.Rectangle icon, java.awt.Rectangle text, boolean selected) { }
        });
    }

    public static JPanel panelTarjeta(LayoutManager layout) {
        JPanel panel = new JPanel(layout) {
            @Override protected void paintComponent(Graphics graphics) {
                Graphics2D g = (Graphics2D) graphics.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g.setColor(SUPERFICIE);
                g.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 18, 18);
                g.setColor(BORDE);
                g.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 18, 18);
                g.dispose();
                super.paintComponent(graphics);
            }
        };
        panel.setOpaque(false);
        panel.setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));
        return panel;
    }
}
