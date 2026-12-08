package battlelegends;

public final class CatalogoEscenarios {

    private static final String CARPETA = "/battlelegends/escenarios/";

    private CatalogoEscenarios() {
    }

    public static Escenario[] crearEscenarios() {
        return new Escenario[] {
            new Escenario(
                "Ruinas Industriales",
                "Una zona devastada a las afueras del Muro Negro. Entre estructuras "
                    + "derrumbadas y balizas rojas, los protagonistas buscan una ruta hacia la ciudad.",
                CARPETA + "ruinas-industriales.png"
            ),
            new Escenario(
                "Ciudad del Eclipse",
                "La ciudadela domina el horizonte al atardecer. Sus torres y antenas vigilan "
                    + "los accesos a las instalaciones donde se investiga a KarMa.",
                CARPETA + "ciudad-del-eclipse.png"
            ),
            new Escenario(
                "Núcleo de Control",
                "En el corazón del complejo, pantallas holográficas iluminan la sala de control. "
                    + "Aquí convergen las señales de los fragmentos de KarMa.",
                CARPETA + "nucleo-de-control.png"
            )
        };
    }

    public static Escenario[] crearHistoria() {
        String carpetaHistoria = "/battlelegends/historia/";
        // Los textos ya forman parte de las ilustraciones originales.
        // El nombre también sirve como descripción accesible de cada viñeta.
        return new Escenario[] {
            new Escenario("«Me arrebataron todo aquella noche.»", "",
                    carpetaHistoria + "01-aquella-noche.png"),
            new Escenario("Desde entonces, solo vivo para encontrar respuestas.", "",
                    carpetaHistoria + "02-respuestas.png"),
            new Escenario("Armero luchaba por poder, no por justicia.", "",
                    carpetaHistoria + "03-armero.png"),
            new Escenario("Netrunner conocía los secretos de nuestros enemigos.", "",
                    carpetaHistoria + "04-netrunner.png"),
            new Escenario("KarMa entró en nuestras mentes y cambió nuestro destino.", "",
                    carpetaHistoria + "05-karma.png")
        };
    }

    /** Cinco imágenes originales y un sexto acto completamente negro. */
    public static EscenaHistoria[] crearHistoriaNarrada() {
        Escenario[] imagenes = crearHistoria();
        String carpeta = "/battlelegends/historia/audio/";
        String[] archivos = {"01-aquella-noche.wav", "02-respuestas.wav", "03-armero.wav",
            "04-netrunner.wav", "05-karma.wav", "06-epilogo.wav"};
        EscenaHistoria[] escenas = new EscenaHistoria[6];
        for (int i = 0; i < imagenes.length; i++) {
            escenas[i] = new EscenaHistoria(imagenes[i], carpeta + archivos[i], false);
        }
        escenas[5] = new EscenaHistoria(new Escenario("Fondo negro final", ""),
                carpeta + archivos[5], true);
        return escenas;
    }
}
