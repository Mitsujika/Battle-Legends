package battlelegends;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.Locale;

/** Animaciones recortadas de las hojas originales suministradas con el proyecto. */
public final class SpritesCombatiente {

    public enum Estado { REPOSO, CAMINAR, ATACAR, HABILIDAD, HERIDO, DERROTA }
    public enum Efecto { PROYECTIL, IMPACTO }

    private static final int ALTURA_CUERPO = 80;

    private SpritesCombatiente() {
    }

    private record Recorte(int x, int y, int derecha, int abajo, int pieX, int pieY,
            int[] excluir) {
        Recorte sin(int x, int y, int derecha, int abajo) {
            int[] zonas = Arrays.copyOf(excluir, excluir.length + 4);
            zonas[excluir.length] = x;
            zonas[excluir.length + 1] = y;
            zonas[excluir.length + 2] = derecha;
            zonas[excluir.length + 3] = abajo;
            return new Recorte(this.x, this.y, this.derecha, this.abajo, pieX, pieY, zonas);
        }
    }

    private record Fotograma(BufferedImage imagen, int pivoteX, int pivoteY) {
    }

    private record Secuencia(Fotograma[] cuadros, int intervalo, boolean repetir) {
        int duracion() {
            return cuadros.length * intervalo;
        }

        Fotograma cuadro(long tiempoMs) {
            long numero = Math.max(0, tiempoMs) / intervalo;
            int indice = repetir ? (int) (numero % cuadros.length)
                    : (int) Math.min(numero, cuadros.length - 1);
            return cuadros[indice];
        }
    }

    private static final class Atlas {
        final EnumMap<Estado, Secuencia> acciones = new EnumMap<>(Estado.class);
        final EnumMap<Efecto, Secuencia> efectos = new EnumMap<>(Efecto.class);
    }

    private static final class Hojas {
        static final Atlas MERC = cargarEspadachin();
        static final Atlas RUNNER = crearRunner(MERC);
        static final Atlas ARQUERO = cargarArquero();
    }

    public static boolean disponible(Personaje personaje) {
        return atlas(personaje) != null;
    }

    public static int duracion(Personaje personaje, Estado estado) {
        Secuencia secuencia = secuencia(personaje, estado);
        return secuencia == null ? 0 : secuencia.duracion();
    }

    public static int numeroFotogramas(Personaje personaje, Estado estado) {
        Secuencia secuencia = secuencia(personaje, estado);
        return secuencia == null ? 0 : secuencia.cuadros.length;
    }

    /** La altura es corporal: los arcos, espadas y efectos conservan su tamaño relativo. */
    public static boolean dibujar(Graphics2D g, Personaje personaje, Estado estado,
            long tiempoMs, int centroX, int sueloY, int altura, boolean miraDerecha) {
        Secuencia secuencia = secuencia(personaje, estado);
        if (g == null || secuencia == null || altura <= 0) {
            return false;
        }
        dibujarCuadro(g, secuencia.cuadro(tiempoMs), centroX, sueloY,
                (double) altura / ALTURA_CUERPO, miraDerecha);
        return true;
    }

    public static int duracionEfecto(Personaje personaje, Efecto efecto) {
        Atlas atlas = atlas(personaje);
        Secuencia secuencia = atlas == null ? null : atlas.efectos.get(efecto);
        return secuencia == null ? 0 : secuencia.duracion();
    }

    /** Dibuja los efectos separados originales, con centro y escala estables. */
    public static boolean dibujarEfecto(Graphics2D g, Personaje personaje, Efecto efecto,
            long tiempoMs, int centroX, int centroY, int altura, boolean miraDerecha) {
        Atlas atlas = atlas(personaje);
        Secuencia secuencia = atlas == null ? null : atlas.efectos.get(efecto);
        if (g == null || secuencia == null || altura <= 0) {
            return false;
        }
        int alturaMaxima = Arrays.stream(secuencia.cuadros)
                .mapToInt(cuadro -> cuadro.imagen.getHeight()).max().orElse(1);
        dibujarCuadro(g, secuencia.cuadro(tiempoMs), centroX, centroY,
                (double) altura / alturaMaxima, miraDerecha);
        return true;
    }

    private static void dibujarCuadro(Graphics2D origen, Fotograma cuadro, int x, int y,
            double escala, boolean miraDerecha) {
        Graphics2D g = (Graphics2D) origen.create();
        try {
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                    RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            g.translate(x, y);
            g.scale(miraDerecha ? escala : -escala, escala);
            g.drawImage(cuadro.imagen, -cuadro.pivoteX, -cuadro.pivoteY, null);
        } finally {
            g.dispose();
        }
    }

    private static Atlas atlas(Personaje personaje) {
        if (personaje == null || personaje.getRol() == null) {
            return null;
        }
        String rol = personaje.getRol().toLowerCase(Locale.ROOT);
        if (rol.contains("armero") || rol.contains("arque")) {
            return Hojas.ARQUERO;
        }
        if (rol.contains("runner") || rol.contains("mago")) {
            return Hojas.RUNNER;
        }
        return rol.contains("merc") || rol.contains("guerrero") ? Hojas.MERC : null;
    }

    private static Secuencia secuencia(Personaje personaje, Estado estado) {
        Atlas atlas = atlas(personaje);
        return atlas == null ? null : atlas.acciones.get(estado == null ? Estado.REPOSO : estado);
    }

    private static Atlas cargarEspadachin() {
        BufferedImage hoja = RecursosJuego.cargarImagen("/battlelegends/personajes/espadachin.png");
        if (hoja == null) {
            return null;
        }
        Atlas atlas = new Atlas();
        accion(atlas, hoja, false, Estado.REPOSO, 150,
                r(12,43,77,130,54,126), r(101,43,164,130,141,126),
                r(185,43,246,130,226,126), r(272,43,333,130,312,126),
                r(357,43,420,130,397,126), r(443,43,506,130,483,126));
        accion(atlas, hoja, false, Estado.CAMINAR, 75,
                r(537,43,620,132,596,127), r(626,43,704,132,677,127),
                r(706,43,776,132,756,127), r(786,43,852,132,835,127),
                r(858,43,922,132,911,127), r(934,43,1001,132,985,127),
                r(1006,43,1074,132,1060,127), r(1076,43,1147,132,1133,127),
                r(1149,43,1213,132,1204,127), r(1215,43,1280,132,1261,127));
        accion(atlas, hoja, false, Estado.ATACAR, 75,
                r(17,176,100,255,62,250), r(117,176,214,255,160,250),
                r(220,176,313,255,270,250), r(331,176,422,255,389,250),
                r(446,176,578,255,507,250), r(580,170,703,255,626,250),
                r(704,158,849,255,749,250), r(860,176,963,255,913,250),
                r(971,176,1070,255,1020,250), r(1082,176,1157,255,1127,250),
                r(1190,176,1267,255,1244,250));
        accion(atlas, hoja, false, Estado.HABILIDAD, 95,
                r(24,302,112,384,70,378), r(117,302,201,384,159,378),
                r(207,300,292,384,250,378),
                r(296,294,416,384,351,378).sin(403,340,416,367),
                r(398,286,513,384,447,378).sin(398,286,432,338)
                        .sin(398,338,409,345).sin(398,367,422,384),
                r(516,294,604,384,552,378),
                r(604,286,695,384,648,378), r(695,285,830,384,750,378),
                r(835,282,950,385,886,378), r(950,275,1076,386,1013,378),
                r(1076,275,1188,386,1128,378), r(1194,302,1262,384,1239,378));
        accion(atlas, hoja, false, Estado.HERIDO, 75,
                r(17,430,83,509,54,504), r(98,427,175,509,141,504),
                r(182,427,249,509,223,504), r(257,430,327,509,305,504),
                r(335,430,408,509,382,504), r(412,430,484,509,461,504),
                r(490,430,559,509,537,504), r(568,430,635,509,612,504),
                r(647,430,714,509,687,504));
        accion(atlas, hoja, false, Estado.DERROTA, 100,
                r(13,555,74,631,54,625), r(80,555,140,631,116,625),
                r(144,555,205,631,178,625), r(210,555,274,631,244,625),
                r(275,555,344,631,310,625), r(348,555,427,631,388,625),
                r(432,555,513,631,474,625), r(515,555,599,631,556,625),
                r(600,555,686,631,643,625), r(686,555,777,631,734,625));
        efecto(atlas, hoja, false, Efecto.PROYECTIL, 75,
                e(773,432,839,474), e(850,432,937,474), e(941,432,1035,474),
                e(1041,432,1143,474), e(1149,432,1276,474));
        efecto(atlas, hoja, false, Efecto.IMPACTO, 100,
                e(909,539,1007,632), e(1008,539,1094,632), e(1094,539,1186,632));
        return atlas;
    }

    private static Atlas crearRunner(Atlas merc) {
        if (merc == null) {
            return null;
        }
        Atlas runner = new Atlas();
        runner.acciones.putAll(merc.acciones);
        runner.efectos.putAll(merc.efectos);
        Fotograma[] magia = merc.acciones.get(Estado.HABILIDAD).cuadros;
        runner.acciones.put(Estado.REPOSO,
                new Secuencia(new Fotograma[] {magia[0], magia[1], magia[2]}, 150, true));
        runner.acciones.put(Estado.ATACAR,
                new Secuencia(new Fotograma[] {magia[0], magia[1], magia[2], magia[5],
                    magia[6], magia[7], magia[2]}, 110, false));
        return runner;
    }

    private static Atlas cargarArquero() {
        BufferedImage hoja = RecursosJuego.cargarImagen("/battlelegends/personajes/arquero.png");
        if (hoja == null) {
            return null;
        }
        Atlas atlas = new Atlas();
        accion(atlas, hoja, true, Estado.REPOSO, 150,
                r(20,43,94,130,55,125), r(103,43,168,130,136,125),
                r(184,43,250,130,217,125), r(266,43,328,130,297,125),
                r(347,43,410,130,378,125), r(426,43,490,130,458,125),
                r(503,43,568,130,538,125));
        accion(atlas, hoja, true, Estado.CAMINAR, 75,
                r(570,43,638,130,608,125), r(638,43,710,130,678,125),
                r(716,43,777,130,749,125), r(787,43,845,130,820,125),
                r(854,43,913,130,889,125), r(926,43,982,130,958,125),
                r(995,43,1054,130,1029,125), r(1062,43,1125,130,1098,125),
                r(1135,43,1201,130,1170,125), r(1210,43,1271,130,1239,125));
        accion(atlas, hoja, true, Estado.ATACAR, 100,
                r(35,176,105,253,69,253), r(178,173,259,258,218,253),
                r(322,173,395,258,357,253), r(477,173,558,258,511,253),
                r(637,173,754,258,677,253), r(805,173,926,258,846,253),
                r(978,173,1067,258,1016,253), r(1149,173,1225,258,1185,253));
        accion(atlas, hoja, true, Estado.HABILIDAD, 140,
                r(40,299,138,373,88,367), r(217,282,324,373,262,367),
                r(402,278,507,373,448,367), r(582,278,809,373,635,367),
                r(864,291,1003,373,965,367), r(1108,294,1248,373,1182,367));
        accion(atlas, hoja, true, Estado.HERIDO, 95,
                r(43,421,102,505,78,499), r(166,418,233,505,199,499),
                r(288,418,352,505,320,499), r(406,418,469,505,443,499),
                r(519,418,584,505,557,499), r(633,418,708,505,676,499));
        accion(atlas, hoja, true, Estado.DERROTA, 130,
                r(29,551,91,631,58,625), r(117,551,169,631,144,625),
                r(208,551,271,631,239,625), r(305,551,382,631,344,625),
                r(402,551,509,631,460,625), r(530,551,658,631,597,625));
        efecto(atlas, hoja, true, Efecto.PROYECTIL, 85,
                e(785,426,850,456), e(891,426,979,456),
                e(1010,426,1115,456), e(1139,426,1254,456));
        efecto(atlas, hoja, true, Efecto.IMPACTO, 120,
                e(896,533,984,613), e(1017,533,1120,613));
        return atlas;
    }

    private static Recorte r(int x, int y, int derecha, int abajo, int pieX, int pieY) {
        return new Recorte(x, y, derecha, abajo, pieX, pieY, new int[0]);
    }

    private static Recorte e(int x, int y, int derecha, int abajo) {
        return r(x, y, derecha, abajo, (x + derecha) / 2, (y + abajo) / 2);
    }

    private static void accion(Atlas atlas, BufferedImage hoja, boolean gris, Estado estado,
            int intervalo, Recorte... recortes) {
        boolean repetir = estado == Estado.REPOSO || estado == Estado.CAMINAR;
        atlas.acciones.put(estado, cortar(hoja, gris, intervalo, repetir, recortes));
    }

    private static void efecto(Atlas atlas, BufferedImage hoja, boolean gris, Efecto efecto,
            int intervalo, Recorte... recortes) {
        atlas.efectos.put(efecto, cortar(hoja, gris, intervalo, false, recortes));
    }

    private static Secuencia cortar(BufferedImage hoja, boolean gris, int intervalo,
            boolean repetir, Recorte... recortes) {
        Fotograma[] cuadros = new Fotograma[recortes.length];
        for (int i = 0; i < recortes.length; i++) {
            Recorte r = recortes[i];
            BufferedImage imagen = transparentar(hoja.getSubimage(r.x, r.y,
                    r.derecha - r.x, r.abajo - r.y), gris);
            // Algunos dibujos de la hoja se solapan en su caja rectangular.
            // Estas zonas contienen exclusivamente partes del fotograma vecino.
            for (int zona = 0; zona < r.excluir.length; zona += 4) {
                for (int y = r.excluir[zona + 1]; y < r.excluir[zona + 3]; y++) {
                    for (int x = r.excluir[zona]; x < r.excluir[zona + 2]; x++) {
                        imagen.setRGB(x - r.x, y - r.y, 0);
                    }
                }
            }
            cuadros[i] = new Fotograma(imagen, r.pieX - r.x, r.pieY - r.y);
        }
        return new Secuencia(cuadros, intervalo, repetir);
    }

    /** Se elimina el fondo conectado a los bordes; el negro interior del personaje se conserva. */
    private static BufferedImage transparentar(BufferedImage original, boolean gris) {
        int ancho = original.getWidth();
        int alto = original.getHeight();
        int[] pixeles = original.getRGB(0, 0, ancho, alto, null, 0, ancho);
        int[] base = gris ? colorDelBorde(pixeles, ancho, alto) : new int[] {0, 0, 0};
        int[][] fondos = new int[alto][];
        for (int y = 0; y < alto; y++) {
            // El gris de la hoja varía con la compresión y con el resplandor de los rótulos.
            fondos[y] = gris ? colorDeFila(pixeles, ancho, y, base) : base;
        }
        boolean[] eliminado = new boolean[pixeles.length];
        ArrayDeque<Integer> pendientes = new ArrayDeque<>();
        int tolerancia = gris ? 15 : 16;
        for (int x = 0; x < ancho; x++) {
            semilla(x, pixeles, fondos, ancho, tolerancia, eliminado, pendientes);
            semilla((alto - 1) * ancho + x, pixeles, fondos, ancho, tolerancia, eliminado, pendientes);
        }
        for (int y = 0; y < alto; y++) {
            semilla(y * ancho, pixeles, fondos, ancho, tolerancia, eliminado, pendientes);
            semilla(y * ancho + ancho - 1, pixeles, fondos, ancho, tolerancia, eliminado, pendientes);
        }
        while (!pendientes.isEmpty()) {
            int posicion = pendientes.removeFirst();
            int x = posicion % ancho;
            int y = posicion / ancho;
            if (x > 0) semilla(posicion - 1, pixeles, fondos, ancho, tolerancia, eliminado, pendientes);
            if (x + 1 < ancho) semilla(posicion + 1, pixeles, fondos, ancho, tolerancia, eliminado, pendientes);
            if (y > 0) semilla(posicion - ancho, pixeles, fondos, ancho, tolerancia, eliminado, pendientes);
            if (y + 1 < alto) semilla(posicion + ancho, pixeles, fondos, ancho, tolerancia, eliminado, pendientes);
        }
        BufferedImage salida = new BufferedImage(ancho, alto, BufferedImage.TYPE_INT_ARGB);
        for (int i = 0; i < pixeles.length; i++) {
            if (eliminado[i]) {
                pixeles[i] = 0;
            } else {
                int x = i % ancho;
                int y = i / ancho;
                int[] fondo = fondos[y];
                boolean borde = (x > 0 && eliminado[i - 1])
                        || (x + 1 < ancho && eliminado[i + 1])
                        || (y > 0 && eliminado[i - ancho])
                        || (y + 1 < alto && eliminado[i + ancho]);
                int distancia = distancia(pixeles[i], fondo);
                if (borde && distancia < tolerancia + 16) {
                    int alfa = Math.max(20, (distancia - tolerancia) * 255 / 16);
                    int rojo = quitarMate((pixeles[i] >> 16) & 255, fondo[0], alfa);
                    int verde = quitarMate((pixeles[i] >> 8) & 255, fondo[1], alfa);
                    int azul = quitarMate(pixeles[i] & 255, fondo[2], alfa);
                    pixeles[i] = (alfa << 24) | (rojo << 16) | (verde << 8) | azul;
                }
            }
        }
        salida.setRGB(0, 0, ancho, alto, pixeles, 0, ancho);
        return salida;
    }

    private static void semilla(int posicion, int[] pixeles, int[][] fondos, int ancho, int tolerancia,
            boolean[] eliminado, ArrayDeque<Integer> pendientes) {
        if (!eliminado[posicion] && distancia(pixeles[posicion], fondos[posicion / ancho]) <= tolerancia) {
            eliminado[posicion] = true;
            pendientes.add(posicion);
        }
    }

    private static int distancia(int rgb, int[] fondo) {
        return Math.max(Math.abs(((rgb >> 16) & 255) - fondo[0]),
                Math.max(Math.abs(((rgb >> 8) & 255) - fondo[1]),
                        Math.abs((rgb & 255) - fondo[2])));
    }

    private static int quitarMate(int color, int fondo, int alfa) {
        return Math.max(0, Math.min(255, (color * 255 - fondo * (255 - alfa)) / alfa));
    }

    private static int[] colorDeFila(int[] pixeles, int ancho, int fila, int[] base) {
        int total = 6;
        int[][] canales = new int[3][total];
        int posicion = 0;
        for (int x = 0; x < 3; x++) {
            agregarColor(canales, posicion++, pixeles[fila * ancho + x]);
            agregarColor(canales, posicion++, pixeles[fila * ancho + ancho - 1 - x]);
        }
        int[] mediana = new int[3];
        for (int i = 0; i < 3; i++) {
            Arrays.sort(canales[i]);
            mediana[i] = (canales[i][total / 2 - 1] + canales[i][total / 2]) / 2;
        }
        // Una espada o un arco pueden alcanzar el borde: no deben convertirse en el color del fondo.
        return Math.abs(mediana[0] - base[0]) > 12
                || Math.abs(mediana[1] - base[1]) > 12
                || Math.abs(mediana[2] - base[2]) > 45 ? base : mediana;
    }

    private static int[] colorDelBorde(int[] pixeles, int ancho, int alto) {
        int total = ancho * 2 + alto * 2;
        int[][] canales = new int[3][total];
        int posicion = 0;
        for (int x = 0; x < ancho; x++) {
            agregarColor(canales, posicion++, pixeles[x]);
            agregarColor(canales, posicion++, pixeles[(alto - 1) * ancho + x]);
        }
        for (int y = 0; y < alto; y++) {
            agregarColor(canales, posicion++, pixeles[y * ancho]);
            agregarColor(canales, posicion++, pixeles[y * ancho + ancho - 1]);
        }
        int[] mediana = new int[3];
        for (int i = 0; i < 3; i++) {
            Arrays.sort(canales[i]);
            mediana[i] = canales[i][total / 2];
        }
        return mediana;
    }

    private static void agregarColor(int[][] canales, int posicion, int rgb) {
        canales[0][posicion] = (rgb >> 16) & 255;
        canales[1][posicion] = (rgb >> 8) & 255;
        canales[2][posicion] = rgb & 255;
    }
}
