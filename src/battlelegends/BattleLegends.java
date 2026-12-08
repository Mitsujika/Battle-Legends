package battlelegends;

import javax.swing.SwingUtilities;
import javax.swing.JOptionPane;
import java.util.List;

public class BattleLegends {
    public static final String VERSION = "1.3.0";

    public static void main(String[] args) {
        if (args.length > 0 && "--version".equals(args[0])) {
            System.out.println("Battle Legends " + VERSION);
            return;
        }
        if (args.length > 0 && "--comprobar-integracion".equals(args[0])) {
            try {
                DiagnosticoIntegracion.comprobar();
            } catch (Exception error) {
                System.err.println("La comprobación de integración falló: " + error.getMessage());
                error.printStackTrace();
                System.exit(1);
            }
            return;
        }
        if (args.length > 0 && "--comprobar-recursos".equals(args[0])) {
            List<String> faltantes = RecursosJuego.comprobarObligatorios();
            faltantes.addAll(RecursosJuego.comprobarAudios());
            if (faltantes.isEmpty()) {
                System.out.println("Battle Legends: fondos, historia, personajes, seis narraciones y tres músicas disponibles.");
            } else {
                System.err.println("No se encontraron los recursos: " + String.join(", ", faltantes));
                System.exit(1);
            }
            return;
        }
        SwingUtilities.invokeLater(() -> {
            TemaJuego.aplicar();
            List<String> faltantes = RecursosJuego.comprobarObligatorios();
            if (!faltantes.isEmpty()) {
                JOptionPane.showMessageDialog(null,
                        "No se encontraron estos archivos del juego:\n\n"
                        + String.join("\n", faltantes)
                        + "\n\nAbre el proyecto completo o ejecuta Iniciar-Battle-Legends.bat.",
                        "Battle Legends - Recursos incompletos", JOptionPane.ERROR_MESSAGE);
                return;
            }
            new MenuPrincipal().mostrarMenu();
        });
    }
    
}
