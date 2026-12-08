package battlelegends;

public abstract class Personaje {
    protected String nombre;
    protected String rol;
    protected int vida;
    protected int ataque;
    protected int defensa;

    public Personaje(String nombre, int vida, int ataque, int defensa) {
        this.nombre = nombre;
        this.rol = nombre;
        this.vida = vida;
        this.ataque = ataque;
        this.defensa = defensa;
    }

    public Personaje(String nombre, String rol, int vida, int ataque, int defensa) {
        this.nombre = nombre;
        this.rol = (rol != null && !rol.isEmpty()) ? rol : nombre;
        this.vida = vida;
        this.ataque = ataque;
        this.defensa = defensa;
    }

    public void atacar(Personaje objetivo) {
        ejecutarAtaque(objetivo, false);
    }

    /** Punto de extensión: un enemigo puede decidir si ejecuta este ataque. */
    public int ejecutarAtaque(Personaje objetivo, boolean objetivoDefendido) {
        if (objetivo == null) {
            return 0;
        }
        int danioCalculado = calcularDanio(objetivo, false);
        if (objetivoDefendido) {
            danioCalculado = Math.max(1, (danioCalculado + 1) / 2);
        }
        System.out.println(this.nombre + " (" + this.rol + ") ataca a "
                + objetivo.nombre + " (" + objetivo.rol + ") por " + danioCalculado + " de daño.");
        int vidaAnterior = objetivo.getVida();
        objetivo.recibirDanio(danioCalculado);
        return vidaAnterior - objetivo.getVida();
    }

    public int calcularDanio(Personaje objetivo, boolean habilidad) {
        if (objetivo == null) {
            return 0;
        }
        int potencia = habilidad ? ataque * 3 / 2 : ataque;
        return Math.max(1, potencia - objetivo.getDefensa());
    }

    public int usarHabilidad(Personaje objetivo) {
        if (objetivo == null) {
            return 0;
        }
        int antes = objetivo.getVida();
        int danio = calcularDanio(objetivo, true);
        System.out.println(nombre + " usa su habilidad por " + danio + " de daño.");
        objetivo.recibirDanio(danio);
        return antes - objetivo.getVida();
    }

    /** La curación valida el límite sin exponer una asignación de vida al exterior. */
    public int recuperarVida(int cantidad, int limite) {
        int antes = vida;
        if (cantidad > 0 && vida < limite) {
            vida = (int) Math.min((long) limite, (long) vida + cantidad);
        }
        return vida - antes;
    }

    /** Usado al reiniciar una batalla con sus estadísticas iniciales. */
    public void restablecerVida(int vidaInicial) {
        vida = Math.max(0, vidaInicial);
    }

    public void recibirDanio(int danio) {
        this.vida = Math.max(0, this.vida - Math.max(0, danio));
        System.out.println(this.nombre + " recibe " + danio + " de daño. Vida restante: " + this.vida);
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

    public int getAtaque() {
        return ataque;
    }

    public int getDefensa() {
        return defensa;
    }
}
