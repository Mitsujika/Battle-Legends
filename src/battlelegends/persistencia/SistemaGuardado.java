package battlelegends.persistencia;

import battlelegends.logros.ResultadoBatalla;
import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.IOException;
import java.io.ObjectInputFilter;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.Serializable;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Exportación de datos, nunca de objetos Swing. Importar no ejecuta clases arbitrarias. */
public final class SistemaGuardado {
    private static final int VERSION = 1;
    private static final long MAX_BYTES = 20L * 1024 * 1024;
    private static final int MAX_RESULTADOS = 10_000;

    public record RespaldoProgreso(int version, ArrayList<ResultadoBatalla> resultados,
            LinkedHashMap<String, String> configuracion) implements Serializable {
        private static final long serialVersionUID = 1L;
        public RespaldoProgreso {
            resultados = new ArrayList<>(resultados);
            configuracion = new LinkedHashMap<>(configuracion);
        }
        @Override public ArrayList<ResultadoBatalla> resultados() { return new ArrayList<>(resultados); }
        @Override public LinkedHashMap<String, String> configuracion() { return new LinkedHashMap<>(configuracion); }
    }

    public void guardar(Path destino, List<ResultadoBatalla> resultados, Map<String, String> configuracion) {
        RespaldoProgreso respaldo = new RespaldoProgreso(VERSION,
                new ArrayList<>(resultados), new LinkedHashMap<>(configuracion));
        validar(respaldo);
        Path absoluto = destino.toAbsolutePath().normalize();
        if (absoluto.getFileName().toString().endsWith(".mv.db")) {
            throw new IllegalArgumentException("El respaldo no debe reemplazar una base de datos H2.");
        }
        Path temporal = null;
        try {
            Files.createDirectories(absoluto.getParent());
            temporal = Files.createTempFile(absoluto.getParent(), "battle-legends-", ".tmp");
            try (ObjectOutputStream salida = new ObjectOutputStream(
                    new BufferedOutputStream(Files.newOutputStream(temporal)))) {
                salida.writeObject(respaldo);
            }
            try {
                Files.move(temporal, absoluto, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temporal, absoluto, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            throw new IllegalStateException("No se pudo guardar el respaldo en " + absoluto + ".", e);
        } finally {
            if (temporal != null) {
                try { Files.deleteIfExists(temporal); } catch (IOException ignored) { }
            }
        }
    }

    public RespaldoProgreso cargar(Path origen) {
        try {
            if (Files.size(origen) > MAX_BYTES) {
                throw new IOException("El respaldo supera el tamaño máximo de 20 MiB.");
            }
            try (ObjectInputStream entrada = new ObjectInputStream(
                    new BufferedInputStream(Files.newInputStream(origen)))) {
                entrada.setObjectInputFilter(SistemaGuardado::filtrar);
                Object objeto = entrada.readObject();
                if (!(objeto instanceof RespaldoProgreso respaldo) || entrada.read() != -1) {
                    throw new IOException("El archivo no contiene un respaldo de Battle Legends.");
                }
                validar(respaldo);
                return respaldo;
            }
        } catch (IOException | ClassNotFoundException | IllegalArgumentException e) {
            throw new IllegalStateException("No se pudo importar el respaldo. El archivo no es válido o compatible.", e);
        }
    }

    private static ObjectInputFilter.Status filtrar(ObjectInputFilter.FilterInfo info) {
        if (info.depth() > 20 || info.references() > 200_000 || info.streamBytes() > MAX_BYTES
                || info.arrayLength() > MAX_RESULTADOS * 2L) {
            return ObjectInputFilter.Status.REJECTED;
        }
        Class<?> tipo = info.serialClass();
        if (tipo == null) return ObjectInputFilter.Status.UNDECIDED;
        if (tipo.isArray()) {
            Class<?> elemento = tipo.getComponentType();
            return elemento == Object.class || elemento == Map.Entry.class
                    ? ObjectInputFilter.Status.ALLOWED : ObjectInputFilter.Status.REJECTED;
        }
        return tipo == RespaldoProgreso.class || tipo == ResultadoBatalla.class
                || tipo == String.class || tipo == ArrayList.class
                || tipo == LinkedHashMap.class || tipo == java.util.HashMap.class
                ? ObjectInputFilter.Status.ALLOWED : ObjectInputFilter.Status.REJECTED;
    }

    private static void validar(RespaldoProgreso respaldo) {
        if (respaldo.version() != VERSION || respaldo.resultados().size() > MAX_RESULTADOS) {
            throw new IllegalArgumentException("Versión o número de resultados no compatible.");
        }
        for (Object resultado : respaldo.resultados()) {
            if (!(resultado instanceof ResultadoBatalla)) {
                throw new IllegalArgumentException("Un resultado del respaldo no es válido.");
            }
        }
        validarConfiguracion(respaldo.configuracion());
    }

    public static void validarConfiguracion(Map<?, ?> configuracion) {
        if (configuracion == null || configuracion.size() > 128) {
            throw new IllegalArgumentException("La configuración tiene un tamaño no válido.");
        }
        for (Map.Entry<?, ?> entrada : configuracion.entrySet()) {
            if (!(entrada.getKey() instanceof String clave) || clave.isBlank() || clave.length() > 80
                    || !(entrada.getValue() instanceof String valor) || valor.length() > 4096
                    || clave.indexOf('\0') >= 0 || valor.indexOf('\0') >= 0) {
                throw new IllegalArgumentException("La configuración contiene un dato no válido.");
            }
            if (clave.equals("volumen")) {
                try {
                    int volumen = Integer.parseInt(valor);
                    if (volumen < 0 || volumen > 100) throw new NumberFormatException();
                } catch (NumberFormatException e) {
                    throw new IllegalArgumentException("El volumen guardado debe estar entre 0 y 100.", e);
                }
            }
            if (clave.equals("dificultad") && !List.of("Fácil", "Normal", "Difícil").contains(valor)) {
                throw new IllegalArgumentException("La dificultad guardada no es válida.");
            }
            if (clave.equals("gore") && !valor.equals("true") && !valor.equals("false")) {
                throw new IllegalArgumentException("La opción gore guardada no es válida.");
            }
        }
    }
}
