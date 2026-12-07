package battlelegends;

/**
 * Acciones que puede realizar un combatiente en su turno.
 */
public enum Accion {
    ATACAR("Atacar"),
    DEFENDER("Defender"),
    CURAR("Reparar"),
    ESPECIAL("Especial");

    private final String etiqueta;

    Accion(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }
}
