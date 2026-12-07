package battlelegends;

/**
 * Guion del Modo Historia: 6 actos. Cada acto usa su música (acto_1..acto_6,
 * en battlelegends/recursos) y las ilustraciones / GIFs de esa misma carpeta.
 *
 *   Acto 1  noche.jpg          Aquella noche
 *   Acto 2  respuestas.jpg     Mori busca respuestas
 *   Acto 3  armero.jpg         El Armero
 *   Acto 4  netrunner.jpg      Netrunner
 *   Acto 5  karma_mentes.jpg   KarMa entra en sus mentes
 *   Acto 6  GIFs de combate    El Muro Negro
 *
 * Las decisiones: la opción 0 es confiar / unirse y la 1 es ir por libre;
 * según cuál predomine el final es Fusión o Libertad.
 */
public final class GuionHistoria {

    private GuionHistoria() {
    }

    public static Escenario[] crear() {
        return new Escenario[]{acto1(), acto2(), acto3(), acto4(), acto5(), acto6()};
    }

    private static Escenario acto1() {
        Escenario e = new Escenario("ACTO 1: AQUELLA NOCHE",
                "Hubo una noche en que el fuego cubrió el cielo y los drones del Muro Negro "
                + "bajaron sobre el pueblo. Cuando amaneció, solo quedaban cenizas.")
                .conMusica("acto_1");
        e.agregarDialogo(new Dialogo(
                "Entre los escombros, Mori encontró la fotografía de su familia. "
                + "Fue lo único que el fuego no se llevó.",
                "NARRADOR", "noche.jpg", null));
        e.agregarDialogo(new Dialogo(
                "Me arrebataron todo aquella noche. Quien dio la orden... lo voy a encontrar.",
                "MORI"));
        return e;
    }

    private static Escenario acto2() {
        Escenario e = new Escenario("ACTO 2: RESPUESTAS",
                "Pasaron los años. Bajo la lluvia, Mori recorrió ciudades enteras con la espada "
                + "a la espalda, siguiendo un único símbolo: el emblema del Muro Negro.")
                .conMusica("acto_2");
        e.agregarDialogo(new Dialogo(
                "Desde entonces, solo vivo para encontrar respuestas. "
                + "Cada pista termina en el mismo lugar.",
                "MORI", "respuestas.jpg", null));
        e.agregarDialogo(new Dialogo(
                "Pero un hombre solo no puede derribar un muro. Necesitaba aliados... o armas.",
                "NARRADOR"));
        return e;
    }

    private static Escenario acto3() {
        Escenario e = new Escenario("ACTO 3: EL ARMERO",
                "En un mercado clandestino, bajo la bandera del Muro, Mori conoció a un hombre "
                + "que vendía armas a todos los bandos.")
                .conMusica("acto_3");
        e.agregarDialogo(new Dialogo(
                "Rifles, drones, lo que necesites, guerrero. Todo tiene un precio.",
                "ARMERO", "armero.jpg", "ataque"));
        e.agregarDialogo(new Dialogo(
                "No busco armas. Busco justicia.",
                "MORI"));
        e.agregarDialogo(new Dialogo(
                "La justicia no gana guerras. El poder, sí.",
                "ARMERO"));
        e.agregarDecision(new Decision(
                "El Armero extiende la mano: «Juntos llegaremos más lejos». ¿Qué respondes?",
                new String[]{"Aceptar su ayuda", "Rechazarlo y seguir solo"},
                new String[]{
                    "Mori estrecha su mano. No confía del todo, pero necesita aliados.",
                    "Mori se da la vuelta. El Armero sonríe: «Cuando me necesites, sabrás dónde estoy»."}));
        return e;
    }

    private static Escenario acto4() {
        Escenario e = new Escenario("ACTO 4: NETRUNNER",
                "En una sala oculta, un hacker encapuchado mostraba en sus pantallas todo lo que "
                + "el Muro quería esconder: soldados, mapas, expedientes.")
                .conMusica("acto_4");
        e.agregarDialogo(new Dialogo(
                "He visto sus archivos. Conozco sus rutas, sus guardias, sus secretos.",
                "NETRUNNER", "netrunner.jpg", "glitch"));
        e.agregarDialogo(new Dialogo(
                "¿Por qué me ayudas?",
                "MORI"));
        e.agregarDialogo(new Dialogo(
                "Porque encontré algo en su red que ni ellos entienden: una inteligencia llamada KarMa.",
                "NETRUNNER"));
        e.agregarDecision(new Decision(
                "Netrunner te ofrece abrir las puertas del Muro desde dentro. ¿Qué haces?",
                new String[]{"Confiar en Netrunner", "Exigir pruebas primero"},
                new String[]{
                    "Netrunner asiente. En sus pantallas aparece el primer camino hacia el Muro.",
                    "Netrunner frunce el ceño, pero te entrega un expediente. «Lee. Después decide.»"}));
        return e;
    }

    private static Escenario acto5() {
        Escenario e = new Escenario("ACTO 5: KARMA",
                "Fue entonces cuando KarMa despertó. Rota en pedazos, usó los cables del Muro "
                + "para entrar en tres mentes a la vez.")
                .conMusica("acto_5");
        e.agregarDialogo(new Dialogo(
                "KarMa entró en nuestras mentes y cambió nuestro destino.",
                "NARRADOR", "karma_mentes.jpg", "glitch"));
        e.agregarDialogo(new Dialogo(
                "Sistemas... en línea. ¿Dónde estoy? Mis datos están rotos, mi memoria dispersa.",
                "KARMA", "desintegracion.gif", "glitch"));
        e.agregarDialogo(new Dialogo(
                "Fragmento de KarMa localizado. Procedan con la ejecución digital.",
                "CIBER-ASESINO", "ejecucion.gif", "glitch"));
        e.agregarDialogo(new Dialogo(
                "No... No volverán a borrarme.",
                "KARMA"));
        return e;
    }

    private static Escenario acto6() {
        Escenario e = new Escenario("ACTO 6: EL MURO NEGRO",
                "Los fragmentos sienten el mismo llamado: el Muro Negro. "
                + "Para recuperar a KarMa, y las respuestas de Mori, hay que abrirse paso a la fuerza.")
                .conMusica("acto_6");
        e.agregarDialogo(new Dialogo(
                "¡Esta vez no voy a perder a nadie!",
                "MORI", "combo.gif", "ataque"));
        e.agregarDialogo(new Dialogo(
                "Una flecha verde cruzó el humo. Alguien más estaba peleando en el Muro.",
                "NARRADOR", "guerrero_cae.gif", "golpe"));
        e.agregarDialogo(new Dialogo(
                "Tres fragmentos, una sola mente. Si uno cae, KarMa pierde un ojo en la ciudad.",
                "KARMA", "mori_duelo.gif", "glitch"));
        e.agregarDialogo(new Dialogo(
                "Tres enemigos custodian el Muro: el Dron Centinela, el Ciber-Asesino y el Guardián. "
                + "Ahora, el destino se decide en combate.",
                "NARRADOR", "arquero_cae.gif", null));
        return e;
    }

    /** Escenario final según las decisiones tomadas. */
    public static Escenario epilogo(boolean fusion) {
        if (fusion) {
            Escenario e = new Escenario("FINAL: FUSIÓN",
                    "Elegiste confiar en los demás. Mori, el Armero y Netrunner se unen a KarMa. "
                    + "Juntos son más fuertes que cualquier muro.");
            e.agregarDialogo(new Dialogo(
                    "Somos varios, pero pensamos como uno. Vamos por el Guardián.",
                    "KARMA", "combo.gif", "logro"));
            return e;
        }
        Escenario e = new Escenario("FINAL: LIBERTAD",
                "Elegiste no depender de nadie. Cada uno sigue su propio camino, "
                + "y Mori aprende que sobrevivir no es lo mismo que confiar.");
        e.agregarDialogo(new Dialogo(
                "Nadie va a decidir por mí otra vez. Ni siquiera yo mismo.",
                "MORI", "respuestas.jpg", "glitch"));
        return e;
    }
}
