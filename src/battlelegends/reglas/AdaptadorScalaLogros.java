package battlelegends.reglas;

import battlelegends.logros.ResultadoBatalla;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.Set;

/** Adaptador Java del módulo Scala. La firma usa tipos JVM para evitar conversiones ambiguas. */
public final class AdaptadorScalaLogros implements MotorLogros {
    private final Object motorScala;
    private final Method evaluar;

    public AdaptadorScalaLogros() {
        try {
            Class<?> tipo = Class.forName("battlelegends.scala.ReglasLogrosScala");
            motorScala = tipo.getConstructor().newInstance();
            evaluar = tipo.getMethod("evaluar", boolean.class, String.class,
                    int.class, int.class, int.class, int.class);
            if (evaluar.getReturnType() != String[].class) {
                throw new IllegalStateException("El motor Scala debe devolver un arreglo de identificadores.");
            }
        } catch (ReflectiveOperationException | LinkageError e) {
            throw new IllegalStateException("No se encontró el módulo Scala compilado. Reconstruye el proyecto completo.", e);
        }
    }

    @Override
    public Set<String> evaluar(ResultadoBatalla resultado, int victoriasPrevias) {
        try {
            String[] ids = (String[]) evaluar.invoke(motorScala, resultado.victoria(),
                    resultado.dificultad(), victoriasPrevias, resultado.defensas(),
                    resultado.habilidades(), resultado.curaciones());
            if (ids == null || Arrays.stream(ids).anyMatch(id -> id == null || id.isBlank())) {
                throw new IllegalStateException("El motor Scala devolvió identificadores inválidos.");
            }
            return new LinkedHashSet<>(Arrays.asList(ids));
        } catch (InvocationTargetException e) {
            throw new IllegalStateException("Falló la evaluación de logros en Scala.", e.getCause());
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("No se pudo invocar la firma pública del motor Scala.", e);
        }
    }

    @Override
    public String descripcion() {
        return "ReglasLogrosScala: módulo Scala invocado mediante Reflection desde Java";
    }
}
