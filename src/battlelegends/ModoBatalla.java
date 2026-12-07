package battlelegends;

import java.util.ArrayList;
import java.util.List;
import javax.swing.JOptionPane;

/**
 * Modo Batalla: el jugador elige un luchador y enfrenta 3 rondas contra
 * enemigos controlados por IA. La dificultad (Configuración) cambia las
 * estadísticas de los enemigos y qué tan inteligentes son.
 */
public class ModoBatalla {

    private static final int RONDAS = 3;

    private final String dificultad;
    private final SistemaLogros logros = SistemaLogros.getInstancia();

    public ModoBatalla() {
        this("Normal");
    }

    public ModoBatalla(String dificultad) {
        this.dificultad = (dificultad != null) ? dificultad : "Normal";
    }

    public void iniciar() {
        Jugador jugador = elegirLuchador();
        if (jugador == null) {
            return;
        }

        InteligenciaEnemiga.Nivel nivel = InteligenciaEnemiga.Nivel.desdeTexto(dificultad);
        List<Enemigo> enemigos = crearEnemigos(nivel);

        for (int i = 0; i < enemigos.size(); i++) {
            Enemigo enemigo = enemigos.get(i);

            JOptionPane.showMessageDialog(null,
                    new FondoPanel("RONDA " + (i + 1) + " / " + enemigos.size(),
                            "Enemigo: " + enemigo.getNombre() + "\n" + enemigo.getRol()
                            + "\nIA: " + dificultad),
                    "BATTLE LEGENDS", JOptionPane.PLAIN_MESSAGE);

            PantallaCombate pantalla = new PantallaCombate(jugador, enemigo, i + 1, enemigos.size());
            PantallaCombate.Resultado resultado = pantalla.mostrar();

            if (resultado == PantallaCombate.Resultado.ABANDONO) {
                return;
            }
            if (resultado == PantallaCombate.Resultado.DERROTA) {
                JOptionPane.showMessageDialog(null,
                        new FondoPanel("DERROTA",
                                "Caíste en la ronda " + (i + 1) + " de " + enemigos.size()
                                + ".\nInténtalo de nuevo."),
                        "BATTLE LEGENDS", JOptionPane.PLAIN_MESSAGE);
                return;
            }

            // Entre rondas el jugador recupera parte de su vida y un reparo
            jugador.recuperar(0.35);
        }

        logros.desbloquear(SistemaLogros.CAMPEON);
        JOptionPane.showMessageDialog(null,
                new FondoPanel("¡CAMPEÓN!",
                        jugador.getNombre() + " superó las " + enemigos.size() + " rondas."),
                "BATTLE LEGENDS", JOptionPane.PLAIN_MESSAGE);
    }

    private Jugador elegirLuchador() {
        Jugador[] luchadores = {Jugador.guerrero(), Jugador.arquero(), Jugador.karma()};
        String[] opciones = {
            luchadores[0].getNombre() + " (" + luchadores[0].getRol() + ")",
            luchadores[1].getNombre() + " (" + luchadores[1].getRol() + ")",
            luchadores[2].getNombre() + " (" + luchadores[2].getRol() + ")"
        };

        StringBuilder detalle = new StringBuilder("Elige tu luchador\n");
        for (Jugador j : luchadores) {
            detalle.append("\n").append(j.getNombre()).append(": VIDA ").append(j.getVidaMaxima())
                    .append("  ATK ").append(j.getAtaque()).append("  DEF ").append(j.getDefensa());
        }

        int seleccion = JOptionPane.showOptionDialog(
                null,
                new FondoPanel("MODO BATALLA", detalle.toString()),
                "Modo Batalla",
                JOptionPane.DEFAULT_OPTION,
                JOptionPane.PLAIN_MESSAGE,
                null,
                opciones,
                opciones[0]
        );

        if (seleccion < 0 || seleccion >= luchadores.length) {
            return null;
        }
        return luchadores[seleccion];
    }

    static List<Enemigo> crearEnemigos(InteligenciaEnemiga.Nivel nivel) {
        double escala = (nivel == InteligenciaEnemiga.Nivel.FACIL) ? 0.85
                : (nivel == InteligenciaEnemiga.Nivel.DIFICIL) ? 1.15 : 1.0;

        List<Enemigo> lista = new ArrayList<>();
        lista.add(new Enemigo("Dron Centinela", "Unidad de vigilancia",
                escalar(70, escala), escalar(14, escala), escalar(3, escala), nivel));
        lista.add(new Enemigo("Ciber-Asesino", "Cazador de la red",
                escalar(90, escala), escalar(17, escala), escalar(5, escala), nivel));
        lista.add(new Enemigo("Guardián del Muro Negro", "Jefe final",
                escalar(120, escala), escalar(20, escala), escalar(7, escala), nivel));
        return lista;
    }

    private static int escalar(int valor, double factor) {
        return Math.max(1, (int) Math.round(valor * factor));
    }
}
