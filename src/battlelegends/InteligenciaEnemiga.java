package battlelegends;

import java.util.EnumMap;
import java.util.Map;
import java.util.Random;

/**
 * IA de los enemigos basada en puntajes (utilidad).
 *
 * En cada turno evalúa cada acción posible con un puntaje que depende de:
 *  - cuánto daño haría y si puede rematar al rival,
 *  - su propia salud (se repara si está débil),
 *  - si el rival se está defendiendo (el especial atraviesa la guardia),
 *  - un patrón aprendido: recuerda qué acciones usa el jugador y, si predice
 *    un ataque, prefiere defenderse.
 * Luego agrega un poco de azar. La dificultad cambia cuánto "aprende" y
 * cuánto se equivoca: Fácil casi no predice y comete errores; Difícil
 * aprovecha todo el análisis.
 */
public class InteligenciaEnemiga {

    public enum Nivel {
        FACIL(4.0, 0.0, 0.15),
        NORMAL(2.0, 0.5, 0.0),
        DIFICIL(0.6, 1.0, 0.0);

        final double ruido;
        final double pesoPrediccion;
        final double probAccionAlAzar;

        Nivel(double ruido, double pesoPrediccion, double probAccionAlAzar) {
            this.ruido = ruido;
            this.pesoPrediccion = pesoPrediccion;
            this.probAccionAlAzar = probAccionAlAzar;
        }

        /** Convierte el texto de Configuracion ("Fácil", "Normal", "Difícil"). */
        public static Nivel desdeTexto(String texto) {
            if (texto == null) {
                return NORMAL;
            }
            String t = texto.toLowerCase();
            if (t.startsWith("f")) {
                return FACIL;
            }
            if (t.startsWith("d")) {
                return DIFICIL;
            }
            return NORMAL;
        }
    }

    private final Nivel nivel;
    private final Random azar = new Random();
    private final Map<Accion, Integer> historial = new EnumMap<>(Accion.class);
    private int totalObservadas = 0;
    private Accion ultimaDelRival = null;
    private String ultimaRazon = "";

    public InteligenciaEnemiga(Nivel nivel) {
        this.nivel = (nivel != null) ? nivel : Nivel.NORMAL;
    }

    public Nivel getNivel() {
        return nivel;
    }

    public String getUltimaRazon() {
        return ultimaRazon;
    }

    /** Registra una acción del rival para detectar patrones. */
    public void observar(Accion accion) {
        if (accion == null) {
            return;
        }
        historial.merge(accion, 1, Integer::sum);
        totalObservadas++;
        ultimaDelRival = accion;
    }

    /** Porcentaje (0..1) de veces que el rival usó acciones ofensivas. */
    private double tendenciaOfensiva() {
        if (totalObservadas == 0) {
            return 0.5;
        }
        int ofensivas = historial.getOrDefault(Accion.ATACAR, 0)
                + historial.getOrDefault(Accion.ESPECIAL, 0);
        double global = (double) ofensivas / totalObservadas;
        boolean ultimaOfensiva = ultimaDelRival == Accion.ATACAR
                || ultimaDelRival == Accion.ESPECIAL;
        return 0.7 * global + 0.3 * (ultimaOfensiva ? 1.0 : 0.0);
    }

    public Accion decidir(Personaje yo, Personaje rival) {
        Map<Accion, Double> puntaje = new EnumMap<>(Accion.class);

        double ratioVida = (double) yo.getVida() / Math.max(1, yo.getVidaMaxima());
        int danioAtaque = Math.max(1, yo.getAtaque() - rival.getDefensa());
        if (rival.isDefendiendo()) {
            danioAtaque = (danioAtaque + 1) / 2;
        }
        int danioEspecial = Math.max(1,
                (int) Math.round(yo.getAtaque() * 1.8) - rival.getDefensa() / 2);

        boolean puedeRematarAtaque = danioAtaque >= rival.getVida();
        boolean puedeRematarEspecial = danioEspecial >= rival.getVida();

        // Atacar
        double sAtacar = 10.0 * Math.min(1.0, (double) danioAtaque / Math.max(1, rival.getVida()))
                + (puedeRematarAtaque ? 100 : 0);
        puntaje.put(Accion.ATACAR, sAtacar);

        // Especial (el daño atraviesa la guardia del rival)
        if (yo.puedeUsarEspecial()) {
            double sEsp = 11.0 * Math.min(1.0, (double) danioEspecial / Math.max(1, rival.getVida()))
                    + (puedeRematarEspecial ? 100 : 0)
                    + (rival.isDefendiendo() ? 4 : 0);
            puntaje.put(Accion.ESPECIAL, sEsp);
        }

        // Repararse (solo si está dañado)
        double umbralCurar = (nivel == Nivel.FACIL) ? 0.5 : 0.7;
        if (yo.puedeCurar() && ratioVida <= umbralCurar) {
            double sCurar = (1.0 - ratioVida) * 12.0 + (ratioVida < 0.3 ? 6 : 0);
            puntaje.put(Accion.CURAR, sCurar);
        }

        // Defender: sube si predice que el rival atacará o si está débil
        double tendencia = tendenciaOfensiva();
        double sDefender = 1.5
                + nivel.pesoPrediccion * 5.0 * Math.max(0, tendencia - 0.4)
                + (ratioVida < 0.5 ? 2 : 0)
                - (yo.isDefendiendo() ? 3 : 0);
        puntaje.put(Accion.DEFENDER, sDefender);

        // Errores propios de la dificultad baja: a veces actúa al azar
        if (nivel.probAccionAlAzar > 0 && azar.nextDouble() < nivel.probAccionAlAzar) {
            Accion[] opciones = puntaje.keySet().toArray(new Accion[0]);
            Accion elegida = opciones[azar.nextInt(opciones.length)];
            ultimaRazon = "se confunde y actúa sin pensar";
            return elegida;
        }

        // Elegir el mejor puntaje con algo de ruido
        Accion mejor = Accion.ATACAR;
        double mejorValor = Double.NEGATIVE_INFINITY;
        for (Map.Entry<Accion, Double> e : puntaje.entrySet()) {
            double valor = e.getValue() + azar.nextGaussian() * nivel.ruido;
            if (valor > mejorValor) {
                mejorValor = valor;
                mejor = e.getKey();
            }
        }

        ultimaRazon = explicar(mejor, ratioVida, puedeRematarAtaque || puedeRematarEspecial,
                rival.isDefendiendo(), tendencia);
        return mejor;
    }

    private String explicar(Accion accion, double ratioVida, boolean puedeRematar,
            boolean rivalDefiende, double tendencia) {
        switch (accion) {
            case CURAR:
                return "detecta que su integridad es baja y prioriza repararse";
            case DEFENDER:
                if (totalObservadas >= 2 && tendencia > 0.5 && nivel.pesoPrediccion > 0) {
                    return "predice tu ataque (" + Math.round(tendencia * 100)
                            + "% de tus movimientos son ofensivos)";
                }
                return "adopta una postura defensiva";
            case ESPECIAL:
                if (puedeRematar) {
                    return "calcula que puede rematarte con el especial";
                }
                return rivalDefiende
                        ? "usa el especial para atravesar tu guardia"
                        : "carga un ataque especial";
            default:
                return puedeRematar ? "calcula que puede rematarte"
                        : "evalúa que atacar es lo más rentable";
        }
    }
}
