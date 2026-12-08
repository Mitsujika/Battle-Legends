package battlelegends;

import battlelegends.logros.Logro;
import battlelegends.logros.ProgresoJuego;
import battlelegends.logros.ResultadoBatalla;
import java.awt.BorderLayout;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Dialog;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.awt.Window;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JScrollPane;
import javax.swing.JScrollBar;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JViewport;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.SwingConstants;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.TableCellRenderer;
import javax.swing.plaf.basic.BasicScrollBarUI;

/** Consulta aditiva del progreso; no modifica la presentación del combate o la historia. */
public final class PanelLogros extends JPanel {
    private final ProgresoJuego progreso;
    private final Runnable alImportar;
    private final JLabel resumen = new JLabel();
    private final JLabel estado = new JLabel("El progreso se guarda al terminar cada batalla.");
    private final JLabel porcentaje = new JLabel("0 %");
    private final JLabel cantidadBatallas = new JLabel("0");
    private final JLabel cantidadVictorias = new JLabel("0");
    private final JProgressBar avance = new JProgressBar();
    private final DefaultTableModel logros = modelo("Estado", "Logro", "Descripción", "Rareza");
    private final DefaultTableModel historial = modelo("Fecha", "Personaje", "Rival", "Dificultad", "Resultado", "Turnos");
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")
            .withZone(ZoneId.systemDefault());

    public PanelLogros(ProgresoJuego progreso, Runnable volver, Runnable alImportar) {
        this(progreso, volver, alImportar, "Volver al menú");
    }

    public PanelLogros(ProgresoJuego progreso, Runnable volver, Runnable alImportar, String textoRegreso) {
        super(new BorderLayout(0, 18));
        this.progreso = java.util.Objects.requireNonNull(progreso);
        this.alImportar = java.util.Objects.requireNonNull(alImportar);
        setName("panel-logros");
        setBorder(BorderFactory.createEmptyBorder(24, 24, 22, 24));
        setBackground(TemaJuego.FONDO);
        setPreferredSize(new Dimension(1040, 750));

        JPanel cabecera = new JPanel(new BorderLayout(0, 18));
        cabecera.setOpaque(false);
        JPanel presentacion = new JPanel(new BorderLayout(16, 0));
        presentacion.setOpaque(false);
        presentacion.add(new Emblema(), BorderLayout.WEST);
        JPanel titulos = new JPanel(new BorderLayout(0, 5));
        titulos.setOpaque(false);
        JLabel seccion = etiqueta("BATTLE LEGENDS  /  ARCHIVO DE COMBATE", 11, TemaJuego.CIAN, Font.BOLD);
        JLabel titulo = etiqueta("Logros y batallas", 28, TemaJuego.TEXTO, Font.BOLD);
        resumen.setForeground(TemaJuego.SECUNDARIO);
        resumen.setFont(TemaJuego.fuente(Font.PLAIN, 13));
        resumen.setName("resumen-logros");
        titulos.add(seccion, BorderLayout.NORTH);
        titulos.add(titulo, BorderLayout.CENTER);
        titulos.add(resumen, BorderLayout.SOUTH);
        presentacion.add(titulos, BorderLayout.CENTER);
        cabecera.add(presentacion, BorderLayout.NORTH);
        cabecera.add(tarjetaProgreso(), BorderLayout.CENTER);
        add(cabecera, BorderLayout.NORTH);

        JTabbedPane pestanas = new JTabbedPane();
        TemaJuego.estilizarPestanas(pestanas);
        pestanas.addTab("Logros", tabla(logros, "tabla-logros"));
        pestanas.addTab("Historial de batallas", tabla(historial, "tabla-historial"));
        pestanas.setForegroundAt(0, TemaJuego.TEXTO);
        pestanas.addChangeListener(evento -> {
            for (int i = 0; i < pestanas.getTabCount(); i++) {
                pestanas.setForegroundAt(i, i == pestanas.getSelectedIndex() ? TemaJuego.TEXTO : TemaJuego.SECUNDARIO);
            }
        });
        add(pestanas, BorderLayout.CENTER);

        JPanel pie = new JPanel(new BorderLayout(0, 10));
        pie.setOpaque(false);
        estado.setForeground(TemaJuego.SECUNDARIO);
        estado.setFont(TemaJuego.fuente(Font.PLAIN, 12));
        estado.setName("estado-progreso");
        pie.add(estado, BorderLayout.NORTH);
        JPanel botones = new JPanel(new BorderLayout(12, 0));
        botones.setOpaque(false);
        JPanel copias = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        copias.setOpaque(false);
        JButton exportar = new JButton("Exportar progreso");
        TemaJuego.estilizarBoton(exportar, false);
        exportar.setFont(TemaJuego.fuente(Font.BOLD, 12));
        exportar.setName("exportar-progreso");
        exportar.addActionListener(evento -> exportar());
        JButton importar = new JButton("Importar progreso");
        TemaJuego.estilizarBoton(importar, false);
        importar.setFont(TemaJuego.fuente(Font.BOLD, 12));
        importar.setName("importar-progreso");
        importar.addActionListener(evento -> importar());
        JButton regresar = new JButton(java.util.Objects.requireNonNull(textoRegreso));
        TemaJuego.estilizarBoton(regresar, true);
        regresar.setFont(TemaJuego.fuente(Font.BOLD, 12));
        regresar.setName("volver-logros");
        regresar.addActionListener(evento -> volver.run());
        copias.add(exportar);
        copias.add(importar);
        botones.add(copias, BorderLayout.WEST);
        botones.add(regresar, BorderLayout.EAST);
        pie.add(botones, BorderLayout.SOUTH);
        add(pie, BorderLayout.SOUTH);
        actualizar();
    }

    public void actualizar() {
        List<Logro> lista = progreso.listarLogros();
        List<ResultadoBatalla> batallas = progreso.historial();
        logros.setRowCount(0);
        lista.forEach(logro -> logros.addRow(new Object[] {
            logro.desbloqueado() ? "Desbloqueado" : "Pendiente", logro.nombre(),
            logro.descripcion(), logro.rareza()
        }));
        historial.setRowCount(0);
        batallas.stream().sorted(java.util.Comparator.comparingLong(ResultadoBatalla::fechaEpochMillis).reversed())
                .forEach(batalla -> historial.addRow(new Object[] {
                    FECHA.format(Instant.ofEpochMilli(batalla.fechaEpochMillis())), batalla.jugador(),
                    batalla.rival(), batalla.dificultad(), batalla.victoria() ? "Victoria" : "Derrota", batalla.turnos()
                }));
        long desbloqueados = lista.stream().filter(Logro::desbloqueado).count();
        long victorias = batallas.stream().filter(ResultadoBatalla::victoria).count();
        resumen.setText(desbloqueados + " de " + lista.size() + " logros  ·  "
                + batallas.size() + " batallas  ·  " + victorias + " victorias");
        avance.setMaximum(Math.max(1, lista.size()));
        avance.setValue((int) desbloqueados);
        avance.setToolTipText(desbloqueados + " de " + lista.size() + " logros desbloqueados");
        porcentaje.setText((lista.isEmpty() ? 0 : Math.round(100.0 * desbloqueados / lista.size())) + " %");
        cantidadBatallas.setText(Integer.toString(batallas.size()));
        cantidadVictorias.setText(Long.toString(victorias));
    }

    private static JLabel etiqueta(String texto, int tamano, Color color, int estilo) {
        JLabel etiqueta = new JLabel(texto);
        etiqueta.setForeground(color);
        etiqueta.setFont(TemaJuego.fuente(estilo, tamano));
        return etiqueta;
    }

    private JPanel tarjetaProgreso() {
        JPanel tarjeta = TemaJuego.panelTarjeta(new BorderLayout(24, 0));
        tarjeta.setBorder(BorderFactory.createEmptyBorder(14, 18, 14, 18));
        JPanel progresoVisual = new JPanel(new BorderLayout(0, 9));
        progresoVisual.setOpaque(false);
        JPanel encabezado = new JPanel(new BorderLayout());
        encabezado.setOpaque(false);
        encabezado.add(etiqueta("PROGRESO DE LOGROS", 11, TemaJuego.SECUNDARIO, Font.BOLD), BorderLayout.WEST);
        porcentaje.setForeground(TemaJuego.VERDE);
        porcentaje.setFont(TemaJuego.fuente(Font.BOLD, 15));
        encabezado.add(porcentaje, BorderLayout.EAST);
        progresoVisual.add(encabezado, BorderLayout.NORTH);
        avance.setName("avance-logros");
        TemaJuego.estilizarBarra(avance, TemaJuego.VERDE);
        avance.setStringPainted(false);
        avance.setPreferredSize(new Dimension(200, 10));
        progresoVisual.add(avance, BorderLayout.SOUTH);
        tarjeta.add(progresoVisual, BorderLayout.CENTER);
        JPanel estadisticas = new JPanel(new GridLayout(1, 2, 24, 0));
        estadisticas.setOpaque(false);
        estadisticas.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 1, 0, 0, TemaJuego.BORDE),
                BorderFactory.createEmptyBorder(0, 24, 0, 0)));
        estadisticas.add(estadistica("BATALLAS", cantidadBatallas, TemaJuego.TEXTO));
        estadisticas.add(estadistica("VICTORIAS", cantidadVictorias, TemaJuego.CIAN));
        tarjeta.add(estadisticas, BorderLayout.EAST);
        return tarjeta;
    }

    private static JPanel estadistica(String titulo, JLabel cantidad, Color color) {
        JPanel bloque = new JPanel(new BorderLayout(0, 3));
        bloque.setOpaque(false);
        bloque.add(etiqueta(titulo, 10, TemaJuego.SECUNDARIO, Font.BOLD), BorderLayout.NORTH);
        cantidad.setForeground(color);
        cantidad.setFont(TemaJuego.fuente(Font.BOLD, 24));
        bloque.add(cantidad, BorderLayout.CENTER);
        return bloque;
    }

    private static DefaultTableModel modelo(String... columnas) {
        return new DefaultTableModel(columnas, 0) {
            @Override public boolean isCellEditable(int fila, int columna) { return false; }
        };
    }

    private JScrollPane tabla(DefaultTableModel modelo, String nombre) {
        JTable tabla = new JTable(modelo) {
            @Override public String getToolTipText(java.awt.event.MouseEvent evento) {
                int fila = rowAtPoint(evento.getPoint());
                int columna = columnAtPoint(evento.getPoint());
                return fila < 0 || columna < 0 ? null : String.valueOf(getValueAt(fila, columna));
            }

            @Override public boolean getScrollableTracksViewportWidth() {
                return getParent() instanceof JViewport vista && vista.getWidth() >= getMinimumSize().width;
            }
        };
        tabla.setName(nombre);
        TemaJuego.estilizarTabla(tabla);
        tabla.setRowHeight(42);
        tabla.setIntercellSpacing(new Dimension(0, 1));
        tabla.setShowVerticalLines(false);
        tabla.setShowHorizontalLines(false);
        tabla.setGridColor(TemaJuego.BORDE);
        tabla.setFillsViewportHeight(true);
        tabla.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabla.setAutoCreateRowSorter(true);
        tabla.setDefaultRenderer(Object.class, new TextoCelda());
        tabla.getTableHeader().setPreferredSize(new Dimension(100, 34));
        tabla.getTableHeader().setDefaultRenderer(new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable t, Object valor,
                    boolean seleccionada, boolean foco, int fila, int columna) {
                super.getTableCellRendererComponent(t, valor, seleccionada, foco, fila, columna);
                setBackground(TemaJuego.FONDO);
                setForeground(TemaJuego.SECUNDARIO);
                setFont(TemaJuego.fuente(Font.BOLD, 11));
                setHorizontalAlignment(SwingConstants.LEFT);
                setHorizontalTextPosition(SwingConstants.LEFT);
                setIcon(null);
                if (t.getRowSorter() != null && !t.getRowSorter().getSortKeys().isEmpty()) {
                    javax.swing.RowSorter.SortKey orden = t.getRowSorter().getSortKeys().getFirst();
                    if (orden.getColumn() == t.convertColumnIndexToModel(columna)) {
                        setIcon(javax.swing.UIManager.getIcon(orden.getSortOrder() == javax.swing.SortOrder.ASCENDING
                                ? "Table.ascendingSortIcon" : "Table.descendingSortIcon"));
                    }
                }
                setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createMatteBorder(0, 0, 1, 0, TemaJuego.BORDE),
                        BorderFactory.createEmptyBorder(0, 12, 0, 12)));
                return this;
            }
        });
        if (modelo == logros) {
            int[] anchos = {140, 220, 500, 90};
            int[] minimos = {130, 170, 240, 80};
            for (int i = 0; i < anchos.length; i++) {
                tabla.getColumnModel().getColumn(i).setPreferredWidth(anchos[i]);
                tabla.getColumnModel().getColumn(i).setMinWidth(minimos[i]);
            }
            tabla.getColumnModel().getColumn(0).setCellRenderer(new InsigniaCelda());
            tabla.getColumnModel().getColumn(3).setCellRenderer(new InsigniaCelda());
        } else {
            int[] anchos = {170, 150, 150, 150, 130, 90};
            for (int i = 0; i < anchos.length; i++) {
                tabla.getColumnModel().getColumn(i).setPreferredWidth(anchos[i]);
                tabla.getColumnModel().getColumn(i).setMinWidth(i == 0 ? 145 : i == 5 ? 65 : 100);
            }
            tabla.getColumnModel().getColumn(4).setCellRenderer(new InsigniaCelda());
        }
        JScrollPane desplazamiento = new JScrollPane(tabla);
        desplazamiento.setBorder(BorderFactory.createLineBorder(TemaJuego.BORDE));
        desplazamiento.getViewport().setBackground(TemaJuego.SUPERFICIE);
        desplazamiento.getVerticalScrollBar().setUnitIncrement(42);
        estilizarDesplazamiento(desplazamiento.getVerticalScrollBar());
        estilizarDesplazamiento(desplazamiento.getHorizontalScrollBar());
        desplazamiento.setColumnHeaderView(tabla.getTableHeader());
        return desplazamiento;
    }

    private static void estilizarDesplazamiento(JScrollBar barra) {
        barra.setBackground(TemaJuego.FONDO);
        barra.setUI(new BasicScrollBarUI() {
            @Override protected void configureScrollBarColors() {
                trackColor = TemaJuego.FONDO;
                thumbColor = TemaJuego.BORDE;
            }

            private JButton sinFlecha() {
                JButton boton = new JButton();
                boton.setPreferredSize(new Dimension(0, 0));
                boton.setMinimumSize(new Dimension(0, 0));
                boton.setMaximumSize(new Dimension(0, 0));
                return boton;
            }

            @Override protected JButton createDecreaseButton(int orientacion) { return sinFlecha(); }
            @Override protected JButton createIncreaseButton(int orientacion) { return sinFlecha(); }

            @Override protected void paintThumb(Graphics grafico, JComponent componente, java.awt.Rectangle limites) {
                if (limites.isEmpty() || !barra.isEnabled()) return;
                Graphics2D g = (Graphics2D) grafico.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g.setColor(isThumbRollover() ? TemaJuego.CIAN : TemaJuego.BORDE);
                g.fillRoundRect(limites.x + 2, limites.y + 2,
                        Math.max(4, limites.width - 4), Math.max(4, limites.height - 4), 6, 6);
                g.dispose();
            }
        });
    }

    private static Color fondoFila(int fila, boolean seleccionada) {
        return seleccionada ? new Color(39, 55, 76)
                : fila % 2 == 0 ? TemaJuego.SUPERFICIE : new Color(17, 24, 35);
    }

    private static final class TextoCelda extends DefaultTableCellRenderer {
        @Override public Component getTableCellRendererComponent(JTable tabla, Object valor,
                boolean seleccionada, boolean foco, int fila, int columna) {
            super.getTableCellRendererComponent(tabla, valor, seleccionada, foco, fila, columna);
            setBackground(fondoFila(fila, seleccionada));
            setForeground(columna == 2 && "tabla-logros".equals(tabla.getName())
                    ? TemaJuego.SECUNDARIO : TemaJuego.TEXTO);
            setFont(TemaJuego.fuente(columna == 1 ? Font.BOLD : Font.PLAIN, 13));
            setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 12));
            setHorizontalAlignment("tabla-historial".equals(tabla.getName()) && columna == 5
                    ? SwingConstants.CENTER : SwingConstants.LEFT);
            return this;
        }
    }

    /** Badge pintado, independiente de símbolos o fuentes instaladas. */
    private static final class InsigniaCelda extends JComponent implements TableCellRenderer {
        private String texto;
        private Color fondo;
        private Color tinta;

        @Override public Component getTableCellRendererComponent(JTable tabla, Object valor,
                boolean seleccionada, boolean foco, int fila, int columna) {
            texto = String.valueOf(valor);
            fondo = fondoFila(fila, seleccionada);
            tinta = switch (texto) {
                case "Desbloqueado", "Victoria" -> TemaJuego.VERDE;
                case "Derrota", "Épico" -> TemaJuego.ACENTO;
                case "Raro" -> TemaJuego.CIAN;
                default -> TemaJuego.SECUNDARIO;
            };
            setFont(TemaJuego.fuente(Font.BOLD, 11));
            return this;
        }

        @Override protected void paintComponent(Graphics grafico) {
            Graphics2D g = (Graphics2D) grafico.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(fondo);
            g.fillRect(0, 0, getWidth(), getHeight());
            g.setFont(getFont());
            int ancho = g.getFontMetrics().stringWidth(texto) + 18;
            int x = (getWidth() - ancho) / 2;
            int y = (getHeight() - 24) / 2;
            g.setColor(new Color(tinta.getRed(), tinta.getGreen(), tinta.getBlue(), 24));
            g.fillRoundRect(x, y, ancho, 24, 9, 9);
            g.setColor(new Color(tinta.getRed(), tinta.getGreen(), tinta.getBlue(), 65));
            g.drawRoundRect(x, y, ancho - 1, 23, 9, 9);
            g.setColor(tinta);
            g.drawString(texto, x + 9, y + 16);
            g.dispose();
        }
    }

    private static final class Emblema extends JComponent {
        Emblema() { setPreferredSize(new Dimension(58, 68)); }

        @Override protected void paintComponent(Graphics grafico) {
            Graphics2D g = (Graphics2D) grafico.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int x = getWidth() / 2;
            int y = getHeight() / 2;
            g.setColor(TemaJuego.SUPERFICIE);
            g.fillRoundRect(0, y - 28, 57, 56, 14, 14);
            g.setColor(TemaJuego.BORDE);
            g.drawRoundRect(0, y - 28, 57, 56, 14, 14);
            g.setStroke(new BasicStroke(2));
            g.setColor(TemaJuego.ACENTO);
            g.drawPolygon(new int[] {x, x + 14, x, x - 14}, new int[] {y - 20, y, y + 20, y}, 4);
            g.setColor(TemaJuego.CIAN);
            g.drawPolygon(new int[] {x, x + 6, x, x - 6}, new int[] {y - 9, y, y + 9, y}, 4);
            g.dispose();
        }
    }

    private JFileChooser selector() {
        JFileChooser selector = new JFileChooser();
        selector.setFileFilter(new FileNameExtensionFilter("Progreso de Battle Legends (*.blsave)", "blsave"));
        return selector;
    }

    private void exportar() {
        JFileChooser selector = selector();
        selector.setSelectedFile(new java.io.File("Battle-Legends-progreso.blsave"));
        if (selector.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
        Path destino = selector.getSelectedFile().toPath();
        if (!destino.getFileName().toString().toLowerCase(java.util.Locale.ROOT).endsWith(".blsave")) {
            destino = destino.resolveSibling(destino.getFileName() + ".blsave");
        }
        if (Files.exists(destino) && JOptionPane.showConfirmDialog(this,
                "¿Reemplazar la copia de progreso seleccionada?", "Exportar progreso",
                JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;
        try {
            progreso.exportar(destino);
            estado.setText("Copia de progreso guardada: " + destino.getFileName());
        } catch (IllegalStateException error) {
            mostrarError("No se pudo exportar el progreso", error);
        }
    }

    private void importar() {
        JFileChooser selector = selector();
        if (selector.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) return;
        try {
            progreso.importar(selector.getSelectedFile().toPath());
            alImportar.run();
            actualizar();
            estado.setText("Progreso importado. Las batallas repetidas se cuentan una sola vez.");
        } catch (IllegalStateException error) {
            mostrarError("No se pudo importar el progreso", error);
        }
    }

    private void mostrarError(String mensaje, IllegalStateException error) {
        estado.setText(mensaje + ". Tu progreso actual se conserva.");
        JOptionPane.showMessageDialog(this, mensaje + ".\n" + error.getMessage(),
                "Progreso", JOptionPane.ERROR_MESSAGE);
    }

    public static void mostrar(Component padre, Runnable alImportar) {
        mostrar(padre, alImportar, "Volver al menú");
    }

    public static void mostrar(Component padre, Runnable alImportar, String textoRegreso) {
        Window propietario = padre instanceof Window ventanaPadre ? ventanaPadre
                : padre == null ? null : SwingUtilities.getWindowAncestor(padre);
        JDialog ventana = new JDialog(propietario,
                "BATTLE LEGENDS - Logros", Dialog.ModalityType.APPLICATION_MODAL);
        try {
            ventana.setContentPane(new PanelLogros(ProgresoJuego.instancia(), ventana::dispose, alImportar, textoRegreso));
            ventana.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
            ventana.pack();
            java.awt.Rectangle pantalla = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
            ventana.setSize(Math.min(ventana.getWidth(), pantalla.width - 24),
                    Math.min(ventana.getHeight(), pantalla.height - 24));
            ventana.setMinimumSize(new Dimension(Math.min(550, ventana.getWidth()), Math.min(500, ventana.getHeight())));
            ventana.setLocationRelativeTo(padre);
            ventana.setVisible(true);
        } catch (IllegalStateException error) {
            JOptionPane.showMessageDialog(padre, "No se pudo abrir el progreso.\n" + error.getMessage(),
                    "Logros", JOptionPane.ERROR_MESSAGE);
        } finally {
            ventana.dispose();
        }
    }
}
