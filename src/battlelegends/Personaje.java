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
        if (objetivo == null) {
            return;
        }
        int danioCalculado = Math.max(1, this.ataque - objetivo.defensa);
        System.out.println(this.nombre + " (" + this.rol + ") ataca a "
                + objetivo.nombre + " (" + objetivo.rol + ") por " + danioCalculado + " de daño.");
        objetivo.recibirDanio(danioCalculado);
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
}
