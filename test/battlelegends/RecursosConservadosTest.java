package battlelegends;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;

/** Compara los recursos empaquetados con la versión visual aceptada antes de la ampliación. */
public final class RecursosConservadosTest {
    public static void main(String[] args) throws Exception {
        int comprobados = 0;
        for (String linea : Files.readAllLines(Path.of("test/recursos-originales.sha256"), StandardCharsets.UTF_8)) {
            if (linea.isBlank()) continue;
            String[] partes = linea.split("\t", 2);
            try (var entrada = RecursosJuego.class.getResourceAsStream("/" + partes[1])) {
                if (entrada == null) throw new AssertionError("Falta el recurso empaquetado: " + partes[1]);
                String real = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(entrada.readAllBytes()));
                if (!real.equals(partes[0])) throw new AssertionError("Recurso original modificado: " + partes[1]);
                comprobados++;
            }
        }
        if (comprobados != 17) throw new AssertionError("El inventario original debe contener 17 recursos.");
        System.out.println("OK: " + comprobados + " fondos, viñetas, hojas de personajes y GIF idénticos al original.");
    }
}
