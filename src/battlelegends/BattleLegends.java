package battlelegends;

import javax.swing.SwingUtilities;

public class BattleLegends {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new MenuPrincipal().mostrarMenu());
    }
}
