package battlelegends;

public abstract class Personaje {
    public static final int CURACIONES_INICIALES = 2;
    public static final int ENFRIAMIENTO_ESPECIAL = 3;

    protected String nombre;
    protected String rol;
    protected int vida;
    protected int ataque;
    protected int defensa;

    // Estado de combate (nuevo)
    protected int vidaMaxima;
    protected boolean defendiendo;
    protected int curacionesRestantes = CURACIONES_INICIALES;
    protected int enfriamientoEspecial;
    protected int danioRecibidoTotal;

    public Personaje(String nombre, int vida, int ataque, int defensa) {
        this.nombre = nombre;
        this.rol = nombre;
        this.vida = vida;
        this.vidaMaxima = vida;
        this.ataque = ataque;
        this.defensa = defensa;
    }

    public Personaje(String nombre, String rol, int vida, int ataque, int defensa) {
        this.nombre = nombre;
        this.rol = (rol != null && !rol.isEmpty()) ? rol : nombre;
        this.vida = vida;
        this.vidaMaxima = vida;
        this.ataque = ataque;
        this.defensa = defensa;
    }

    public void atacar(Personaje objetivo) {
        if (objetivo == null) {
            return;
        }
        int danioCalculado = Math.max(1, this.ataque - objetivo.defensa);
        System.out.println(this.nombre + " (" + this.rol + ") ataca a "
                + objetivo.nombre + " (" + objetivo.rol + ") por " + danioCalculado + " de daño.");
        objetivo.recibirDanio(danioCalculado);
    }

    public void recibirDanio(int danio) {
        recibirDanio(danio, false);
    }

    /**
     * Aplica daño. Si el personaje se está defendiendo, el daño se reduce a la
     * mitad, salvo que el golpe ignore la guardia (ataque especial).
     */
    public void recibirDanio(int danio, boolean ignorarGuardia) {
        int danioReal = Math.max(0, danio);
        if (defendiendo && !ignorarGuardia) {
            danioReal = (danioReal + 1) / 2;
        }
        int vidaAntes = this.vida;
        this.vida = Math.max(0, this.vida - danioReal);
        this.danioRecibidoTotal += vidaAntes - this.vida;
        System.out.println(this.nombre + " recibe " + danioReal + " de daño. Vida restante: " + this.vida);
    }

    public boolean estaVivo() {
        return this.vida > 0;
    }

    public String getNombre() {
        return nombre;
    }

    public String getRol() {
        return rol;
    }

    public int getVida() {
        return vida;
    }

    // ---- Métodos nuevos de combate ----

    public int getVidaMaxima() {
        return vidaMaxima;
    }

    public int getAtaque() {
        return ataque;
    }

    public int getDefensa() {
        return defensa;
    }

    public boolean isDefendiendo() {
        return defendiendo;
    }

    public void setDefendiendo(boolean defendiendo) {
        this.defendiendo = defendiendo;
    }

    public int getCuracionesRestantes() {
        return curacionesRestantes;
    }

    public int getEnfriamientoEspecial() {
        return enfriamientoEspecial;
    }

    public int getDanioRecibidoTotal() {
        return danioRecibidoTotal;
    }

    public boolean puedeCurar() {
        return estaVivo() && curacionesRestantes > 0 && vida < vidaMaxima;
    }

    public boolean puedeUsarEspecial() {
        return estaVivo() && enfriamientoEspecial == 0;
    }

    /** Se llama al comenzar el turno propio: termina la guardia y baja el enfriamiento. */
    public void iniciarTurno() {
        defendiendo = false;
        if (enfriamientoEspecial > 0) {
            enfriamientoEspecial--;
        }
    }

    public void activarEnfriamientoEspecial() {
        enfriamientoEspecial = ENFRIAMIENTO_ESPECIAL;
    }

    /** Gasta una reparación y devuelve la vida realmente recuperada. */
    public int usarCuracion(int cantidad) {
        if (curacionesRestantes <= 0) {
            return 0;
        }
        curacionesRestantes--;
        int antes = vida;
        vida = Math.min(vidaMaxima, vida + Math.max(0, cantidad));
        return vida - antes;
    }

    /** Recupera un porcentaje de la vida máxima (entre rondas). */
    public void recuperar(double fraccion) {
        if (!estaVivo()) {
            return;
        }
        vida = Math.min(vidaMaxima, vida + (int) Math.round(vidaMaxima * fraccion));
        if (curacionesRestantes < CURACIONES_INICIALES) {
            curacionesRestantes++;
        }
        enfriamientoEspecial = 0;
        defendiendo = false;
    }

    public void reiniciarEstadoCombate() {
        defendiendo = false;
        curacionesRestantes = CURACIONES_INICIALES;
        enfriamientoEspecial = 0;
        danioRecibidoTotal = 0;
    }
}
