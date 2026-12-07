package battlelegends;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import javax.swing.JOptionPane;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;

public class MenuPrincipal {

    private int opcion;
    private final Configuracion configuracion;
    private final SistemaGuardado sistemaGuardado;

    public MenuPrincipal() {
        configuracion = new Configuracion();
        sistemaGuardado = new SistemaGuardado();
        SistemaLogros.getInstancia().setOyente(logro -> JOptionPane.showMessageDialog(
                null,
                "¡Logro desbloqueado!\\n\\n" + logro.getNombre() + "\\n" + logro.getDescripcion(),
                "BATTLE LEGENDS - Logro",
                JOptionPane.INFORMATION_MESSAGE
        ));
    }

    public void mostrarMenu() {
        String[] opciones = {
            "Modo Historia", "Continuar partida", "Modo Batalla",
            "Configuración", "Logros", "Salir"
        };
        SistemaSonido.tocarMusica("ambiente");
        do {
            opcion = JOptionPane.showOptionDialog(
                    null,
                    new FondoPanel("BATTLE LEGENDS", "Bienvenido a BATTLE LEGENDS"),
                    "Menú Principal",
                    JOptionPane.DEFAULT_OPTION,
                    JOptionPane.PLAIN_MESSAGE,
                    null,
                    opciones,
                    opciones[0]
            );
            seleccionarModo();
        } while (opcion != 5 && opcion != JOptionPane.CLOSED_OPTION);
        SistemaSonido.detenerMusica();
    }

    public void seleccionarModo() {
        switch (opcion) {
            case 0: iniciarNuevaHistoria(); break;
            case 1: continuarPartida(); break;
            case 2: new ModoBatalla(configuracion.getDificultad()).iniciar(); break;
            case 3: abrirConfiguracion(); break;
            case 4: mostrarLogros(); break;
            default: break;
        }
    }

    public void iniciarNuevaHistoria() {
        ModoHistoria historia = new ModoHistoria(GuionHistoria.crear());
        historia.iniciarHistoria();
        if (historia.isCompletada()) {
            int ir = JOptionPane.showConfirmDialog(null,
                    "El Muro Negro te espera.\\n¿Entrar al Modo Batalla?",
                    "BATTLE LEGENDS", JOptionPane.YES_NO_OPTION);
            if (ir == JOptionPane.YES_OPTION) {
                new ModoBatalla(configuracion.getDificultad()).iniciar();
            }
        }
    }

    public void abrirConfiguracion() {
        configuracion.mostrarConfiguracion();
    }

    public void mostrarLogros() {
        SistemaLogros sistema = SistemaLogros.getInstancia();
        StringBuilder sb = new StringBuilder();
        sb.append("Desbloqueados: ").append(sistema.contarDesbloqueados())
                .append(" / ").append(sistema.total()).append("\\n\\n");
        for (Logro l : sistema.getLogros()) {
            sb.append(l.isDesbloqueado() ? "[X] " : "[ ] ")
                    .append(l.getNombre()).append("\\n      ")
                    .append(l.getDescripcion()).append("\\n");
        }
        JTextArea area = new JTextArea(sb.toString());
        area.setEditable(false);
        area.setBackground(Color.BLACK);
        area.setForeground(new Color(0, 240, 255));
        area.setFont(new Font("Monospaced", Font.PLAIN, 14));
        JScrollPane scroll = new JScrollPane(area);
        scroll.setPreferredSize(new Dimension(480, 340));
        JOptionPane.showMessageDialog(null, scroll,
                "BATTLE LEGENDS - Logros", JOptionPane.PLAIN_MESSAGE);
    }

    public void continuarPartida() {
        Partida partida = sistemaGuardado.cargarPartida();
        if (partida == null) {
            JOptionPane.showMessageDialog(null, "No hay ninguna partida guardada.",
                    "Continuar partida", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        ModoHistoria historia = new ModoHistoria(GuionHistoria.crear());
        if (!historia.iniciarHistoriaDesde(partida.getEscenarioActual())) {
            JOptionPane.showMessageDialog(null, "El escenario guardado no existe.",
                    "Error al cargar", JOptionPane.WARNING_MESSAGE);
        }
    }
}
