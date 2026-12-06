package battlelegends;

public class OpcionGore {

    private boolean goreActivado;

    public OpcionGore() {
        goreActivado = false;
    }

    public void habilitarGore() {
        goreActivado = true;
    }

    public void deshabilitarGore() {
        goreActivado = false;
    }

    public boolean estaActivado() {
        return goreActivado;
    }
}