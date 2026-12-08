package battlelegends.reglas;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Modifier;
import java.util.Objects;

/** Carga por configuración un componente que respete un contrato Java. */
public final class CargadorComponentes {
    private CargadorComponentes() { }

    public static <T> T crear(String nombreClase, Class<T> contrato) {
        Objects.requireNonNull(contrato, "contrato");
        if (nombreClase == null || nombreClase.isBlank()) {
            throw new IllegalArgumentException("Falta la clase del componente configurado.");
        }
        try {
            Class<?> encontrada = Class.forName(nombreClase, false, contrato.getClassLoader());
            if (!contrato.isAssignableFrom(encontrada)
                    || !Modifier.isPublic(encontrada.getModifiers())
                    || Modifier.isAbstract(encontrada.getModifiers())) {
                throw new IllegalArgumentException("La clase " + nombreClase
                        + " debe ser pública, concreta e implementar " + contrato.getName() + ".");
            }
            return encontrada.asSubclass(contrato).getConstructor().newInstance();
        } catch (InvocationTargetException e) {
            throw new IllegalStateException("No se pudo iniciar el componente " + nombreClase + ".", e.getCause());
        } catch (ReflectiveOperationException | LinkageError e) {
            throw new IllegalStateException("No se pudo cargar " + nombreClase
                    + ". Comprueba el nombre, el constructor público y las dependencias.", e);
        }
    }
}
