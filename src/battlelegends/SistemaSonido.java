
package battlelegends;

public class SistemaSonido {

    private String musica;
    private String efectos;

    public SistemaSonido() {
        musica = "musica_principal";
        efectos = "efecto_predeterminado";
    }

    public void reproducirMusica() {
        System.out.println("Reproduciendo musica: " + musica);
    }

    public void reproducirEfecto() {
        System.out.println("Reproduciendo efecto: " + efectos);
    }

    public void ajustarVolumen() {
        System.out.println("Ajustando volumen del juego...");
    }

    public void ajustarVolumen(int volumen) {

        if (volumen >= 0 && volumen <= 100) {
            System.out.println("Volumen del sonido: " + volumen + "%");
        }
    }
}
