package battlelegends;

import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JLabel;
import javax.swing.BorderFactory;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.awt.Dimension;

public class Dialogo {

    private String texto;
    private String personajeEmisor;
    private String imagen;   // GIF opcional que se muestra con esta línea
    private String efecto;   // efecto de sonido opcional al aparecer

    public Dialogo(String texto, String personajeEmisor) {
        this(texto, personajeEmisor, null, null);
    }

    public Dialogo(String texto, String personajeEmisor, String imagen, String efecto) {
        this.texto = texto;
        this.personajeEmisor = personajeEmisor;
        this.imagen = imagen;
        this.efecto = efecto;
    }

    public String getTexto() {
        return texto;
    }

    public String getPersonajeEmisor() {
        return personajeEmisor;
    }

    public String getImagen() {
        return imagen;
    }

    public String getEfecto() {
        return efecto;
    }

    public void mostrarDialogo() {

        JPanel panel = new JPanel(new BorderLayout(10, 15));
        panel.setBackground(Color.BLACK);
        panel.setBorder(
            BorderFactory.createEmptyBorder(20, 25, 20, 25)
        );
        panel.setPreferredSize(new Dimension(450, 160));

        JLabel personaje = new JLabel(personajeEmisor);
        personaje.setForeground(Color.YELLOW);
        personaje.setFont(new Font("Monospaced", Font.BOLD, 20));

        JLabel mensaje = new JLabel(
            "<html><div style='width:390px; color:white;'>"
            + texto + "</div></html>"
        );
        mensaje.setForeground(Color.WHITE);
        mensaje.setFont(new Font("Monospaced", Font.PLAIN, 15));

        panel.add(personaje, BorderLayout.NORTH);
        panel.add(mensaje, BorderLayout.CENTER);

        JOptionPane.showMessageDialog(
            null,
            panel,
            "BATTLE LEGENDS",
            JOptionPane.PLAIN_MESSAGE
        );
    }

    public void siguienteDialogo() {
        // El avance de la secuencia lo gestiona VisorHistoria.
    }
}
