package battlelegends;

import battlelegends.logros.Logro;
import battlelegends.logros.ProgresoJuego;
import battlelegends.logros.ResultadoBatalla;
import battlelegends.persistencia.BaseDatos;
import battlelegends.persistencia.Repositorio;
import battlelegends.persistencia.RepositorioLogrosJdbc;
import battlelegends.persistencia.RepositorioResultadosJdbc;
import battlelegends.persistencia.SistemaGuardado;
import battlelegends.reglas.AdaptadorScalaLogros;
import battlelegends.reglas.CargadorComponentes;
import battlelegends.reglas.MotorLogros;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.Serializable;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.UUID;

/** Pruebas de integración reales: JDBC H2, bytecode Scala, Reflection y archivos serializados. */
public final class ProgresoRubricaTest {
    private static int comprobaciones;
    private static boolean objetoNoPermitidoEjecutado;

    public static void main(String[] args) throws Exception {
        Path temporal = Files.createTempDirectory("Battle Legends pruebas de progreso ");
        try {
            verificarScalaYReflection();
            verificarPersistenciaYLogros(temporal);
            verificarCrudGenerico(temporal);
            verificarTransaccion(temporal);
            verificarConcurrencia(temporal);
            verificarConfiguracionDeMotor(temporal);
            System.out.println("OK: " + comprobaciones
                    + " comprobaciones de JDBC, logros, Scala, Reflection, genéricos y serialización.");
        } finally {
            try (var rutas = Files.walk(temporal)) {
                for (Path ruta : rutas.sorted(Comparator.reverseOrder()).toList()) Files.deleteIfExists(ruta);
            }
        }
    }

    private static void verificarScalaYReflection() {
        MotorLogros motor = CargadorComponentes.crear(AdaptadorScalaLogros.class.getName(), MotorLogros.class);
        Set<String> obtenidos = motor.evaluar(resultado(true, "Difícil", 1, 1, 1), 2);
        comprobar(obtenidos.equals(Set.of("primera_batalla", "primera_victoria", "tres_victorias",
                "victoria_dificil", "defensor", "habilidad_especial", "recuperacion")),
                "El bytecode Scala debe evaluar las siete reglas reales.");
        comprobar(motor.descripcion().contains("Scala"), "El adaptador informa el motor real.");
        falla(() -> CargadorComponentes.crear("java.lang.String", MotorLogros.class),
                "Reflection rechaza una clase que no implementa el contrato.");
        falla(() -> CargadorComponentes.crear("battlelegends.NoExiste", MotorLogros.class),
                "Reflection informa una clase inexistente.");
        falla(() -> CargadorComponentes.crear(SinConstructorPublico.class.getName(), MotorLogros.class),
                "Reflection exige un constructor público compatible.");
        falla(() -> motor.evaluar(resultado(false, "Normal", 0, 0, 0), -1),
                "La excepción de Scala llega como un error controlado en Java.");
    }

    private static void verificarPersistenciaYLogros(Path temporal) throws Exception {
        Path datos = temporal.resolve("datos originales (1)");
        Path respaldo = temporal.resolve("mi progreso.blbackup");
        ResultadoBatalla derrota = resultado(false, "Normal", 0, 0, 0);
        ResultadoBatalla victoria = resultado(true, "Difícil", 1, 1, 1);
        try (ProgresoJuego progreso = new ProgresoJuego(datos)) {
            comprobar(progreso.listarLogros().size() == 7, "El catálogo tiene siete logros.");
            comprobar(progreso.listarLogros().stream().noneMatch(Logro::desbloqueado), "Una instalación nueva comienza sin logros.");
            comprobar(ids(progreso.registrarBatalla(derrota)).equals(Set.of("primera_batalla")),
                    "Perder completa una batalla, pero no concede una victoria.");
            comprobar(progreso.registrarBatalla(derrota).isEmpty(), "Repetir el callback no vuelve a desbloquear.");
            comprobar(progreso.historial().size() == 1, "El mismo UUID se guarda una sola vez.");
            comprobar(ids(progreso.registrarBatalla(victoria)).equals(Set.of("primera_victoria", "victoria_dificil",
                    "defensor", "habilidad_especial", "recuperacion")), "Las acciones reales desbloquean sus logros.");
            progreso.registrarBatalla(victoria);
            comprobar(!desbloqueado(progreso, "tres_victorias"), "Un callback repetido no aumenta las victorias acumuladas.");
            progreso.registrarBatalla(resultado(true, "Normal", 0, 0, 0));
            comprobar(!desbloqueado(progreso, "tres_victorias"), "Dos victorias todavía no desbloquean Veterano.");
            progreso.registrarBatalla(resultado(true, "Normal", 0, 0, 0));
            comprobar(desbloqueado(progreso, "tres_victorias"), "La tercera victoria desbloquea Veterano.");
            comprobar(progreso.listarLogros().stream().allMatch(Logro::desbloqueado), "Los siete logros están desbloqueados.");
            comprobar(progreso.historial().size() == 4, "Solo se guardan las cuatro batallas únicas.");
            progreso.guardarConfiguracion(Map.of("volumen", "70", "dificultad", "Difícil", "gore", "true"));
            comprobar(progreso.leerConfiguracion("dificultad").orElseThrow().equals("Difícil"), "Configuración escrita con JDBC.");
            progreso.guardarConfiguracion(Map.of("volumen", "60"));
            comprobar(progreso.leerConfiguracion("volumen").orElseThrow().equals("60"), "La configuración se actualiza.");
            falla(() -> progreso.guardarConfiguracion(Map.of("volumen", "500")), "Se rechaza una configuración fuera de rango.");
            comprobar(progreso.leerConfiguracion("volumen").orElseThrow().equals("60"), "Una configuración inválida no modifica la anterior.");
            comprobar(progreso.leerConfiguracion("inexistente").isEmpty(), "Una preferencia inexistente se expresa mediante Optional.");
            String textoSql = "Merc'); DROP TABLE BL_LOGROS; --";
            progreso.guardarConfiguracion(Map.of("nombre", textoSql));
            comprobar(progreso.leerConfiguracion("nombre").orElseThrow().equals(textoSql), "PreparedStatement conserva texto con caracteres SQL.");
            comprobar(progreso.listarLogros().size() == 7, "El texto SQL de un dato no altera las tablas.");
            comprobar(progreso.diagnostico().contains("H2") && progreso.diagnostico().contains("Scala"),
                    "El diagnóstico identifica la base de datos y el módulo Scala reales.");
            progreso.exportar(respaldo);
            comprobar(Files.size(respaldo) > 0, "Se escribió un respaldo serializado.");
        }
        try (ProgresoJuego reabierto = new ProgresoJuego(datos)) {
            comprobar(reabierto.historial().size() == 4, "Las partidas sobreviven al cierre y reapertura de H2.");
            comprobar(reabierto.listarLogros().stream().allMatch(Logro::desbloqueado), "Los logros sobreviven al cierre y reapertura.");
            comprobar(reabierto.leerConfiguracion("volumen").orElseThrow().equals("60"), "Las preferencias sobreviven al cierre.");
        }
        try (ProgresoJuego destino = new ProgresoJuego(temporal.resolve("datos importados"))) {
            destino.guardarConfiguracion(Map.of("volumen", "25"));
            destino.registrarBatalla(derrota);
            destino.importar(respaldo);
            comprobar(destino.historial().size() == 4, "Importar fusiona resultados y evita duplicar los que ya existían.");
            comprobar(destino.listarLogros().stream().allMatch(Logro::desbloqueado), "Importar reconstruye los logros desde las batallas.");
            comprobar(destino.leerConfiguracion("volumen").orElseThrow().equals("25"), "Importar conserva las preferencias ya existentes.");
            comprobar(destino.leerConfiguracion("gore").orElseThrow().equals("true"), "Importar recupera preferencias faltantes.");
            destino.importar(respaldo);
            comprobar(destino.historial().size() == 4, "Importar dos veces tampoco duplica partidas.");
            Path texto = temporal.resolve("no-es-respaldo.txt");
            Files.writeString(texto, "No es un archivo serializado");
            falla(() -> destino.importar(texto), "Se rechaza un archivo que no es respaldo.");
            Path objeto = temporal.resolve("tipo-no-permitido.bin");
            escribirObjeto(objeto, new ObjetoNoPermitido());
            falla(() -> destino.importar(objeto), "El filtro de deserialización rechaza clases ajenas.");
            comprobar(!objetoNoPermitidoEjecutado, "No se ejecuta readObject de una clase rechazada.");
            Path version = temporal.resolve("version-futura.bin");
            escribirObjeto(version, new SistemaGuardado.RespaldoProgreso(99, new ArrayList<>(), new LinkedHashMap<>()));
            falla(() -> destino.importar(version), "Se rechaza un respaldo de versión desconocida.");
            comprobar(destino.historial().size() == 4, "Los archivos inválidos no borran ni alteran el progreso.");
        }
        ProgresoJuego cerrado = new ProgresoJuego(temporal.resolve("cerrado"));
        cerrado.close();
        falla(cerrado::historial, "Una fachada cerrada no permite operar.");
        falla(() -> resultadoConVida(-1), "Los DTO rechazan estadísticas inválidas antes de JDBC.");
    }

    private static void verificarCrudGenerico(Path temporal) throws Exception {
        BaseDatos base = new BaseDatos(temporal.resolve("CRUD"));
        try (Connection conexion = base.conectar()) {
            Repositorio<ResultadoBatalla> resultados = new RepositorioResultadosJdbc(conexion);
            ResultadoBatalla original = resultado(false, "Normal", 0, 0, 0);
            resultados.guardar(original);
            comprobar(resultados.buscar(original.id()).orElseThrow().equals(original), "Repositorio genérico crea y consulta un resultado.");
            ResultadoBatalla actualizado = new ResultadoBatalla(original.id(), "Runner", "Armero", "Normal", "Ruinas",
                    true, 4, 50, 100, 4, 0, 0, 0, original.fechaEpochMillis());
            resultados.guardar(actualizado);
            comprobar(resultados.listar().size() == 1 && resultados.buscar(original.id()).orElseThrow().victoria(),
                    "Repositorio genérico actualiza sin duplicar.");
            comprobar(resultados.eliminar(original.id()), "Repositorio genérico elimina un registro existente.");
            comprobar(!resultados.eliminar(original.id()) && resultados.listar().isEmpty(), "Eliminar un registro inexistente devuelve false.");
            Repositorio<Logro> logros = new RepositorioLogrosJdbc(conexion);
            Logro logro = new Logro("prueba", "Prueba CRUD", "Registro de prueba", "Común", false, 0);
            logros.guardar(logro);
            comprobar(logros.buscar("prueba").orElseThrow().equals(logro), "El mismo contrato genérico también trabaja con Logro.");
            logros.guardar(logro.desbloquear(System.currentTimeMillis()));
            comprobar(logros.buscar("prueba").orElseThrow().desbloqueado(), "El repositorio de logros actualiza su estado.");
            comprobar(logros.eliminar("prueba") && logros.listar().isEmpty(), "CRUD completo del repositorio de logros.");
        }
    }

    private static void verificarTransaccion(Path temporal) throws Exception {
        Path ruta = temporal.resolve("rollback");
        try (ProgresoJuego progreso = new ProgresoJuego(ruta)) {
            BaseDatos base = new BaseDatos(ruta);
            try (Connection conexion = base.conectar(); Statement sql = conexion.createStatement()) {
                sql.executeUpdate("ALTER TABLE BL_LOGROS ADD CONSTRAINT PRUEBA_FALLO "
                        + "CHECK (ID <> 'primera_victoria' OR DESBLOQUEADO = FALSE)");
            }
            falla(() -> progreso.registrarBatalla(resultado(true, "Normal", 0, 0, 0)),
                    "Un fallo JDBC durante el desbloqueo se informa.");
            comprobar(progreso.historial().isEmpty(), "Rollback cancela el resultado que ya se había insertado.");
            comprobar(progreso.listarLogros().stream().noneMatch(Logro::desbloqueado),
                    "Rollback también cancela los logros anteriores al fallo.");
            Path respaldo = temporal.resolve("respaldo para rollback.blbackup");
            new SistemaGuardado().guardar(respaldo,
                    List.of(resultado(false, "Normal", 0, 0, 0), resultado(true, "Normal", 0, 0, 0)), Map.of());
            falla(() -> progreso.importar(respaldo), "Un fallo a mitad de una importación cancela toda la importación.");
            comprobar(progreso.historial().isEmpty(), "Una importación fallida no deja resultados parciales.");
            comprobar(progreso.listarLogros().stream().noneMatch(Logro::desbloqueado),
                    "Una importación fallida no deja logros parciales.");
            try (Connection conexion = base.conectar(); Statement sql = conexion.createStatement()) {
                sql.executeUpdate("ALTER TABLE BL_LOGROS DROP CONSTRAINT PRUEBA_FALLO");
            }
            progreso.importar(respaldo);
            comprobar(progreso.historial().size() == 2, "Se puede reintentar el respaldo después de corregir el fallo.");
        }
    }

    private static void verificarConcurrencia(Path temporal) throws Exception {
        Path ruta = temporal.resolve("callbacks concurrentes");
        try (ProgresoJuego primero = new ProgresoJuego(ruta);
                ProgresoJuego segundo = new ProgresoJuego(ruta);
                var ejecutor = java.util.concurrent.Executors.newFixedThreadPool(3)) {
            List<ResultadoBatalla> resultados = List.of(resultado(true, "Normal", 0, 0, 0),
                    resultado(true, "Normal", 0, 0, 0), resultado(true, "Normal", 0, 0, 0));
            List<java.util.concurrent.Callable<List<Logro>>> tareas = new ArrayList<>();
            for (ResultadoBatalla resultado : resultados) {
                tareas.add(() -> primero.registrarBatalla(resultado));
                tareas.add(() -> segundo.registrarBatalla(resultado));
            }
            for (var tarea : ejecutor.invokeAll(tareas)) tarea.get(10, java.util.concurrent.TimeUnit.SECONDS);
            comprobar(primero.historial().size() == 3, "Dos fachadas concurrentes no duplican los mismos UUID.");
            comprobar(desbloqueado(primero, "tres_victorias"), "Los bloqueos JDBC conservan los hitos de victorias concurrentes.");
            comprobar(segundo.historial().size() == 3, "Ambas fachadas consultan el mismo estado confirmado.");
        }
    }

    private static void verificarConfiguracionDeMotor(Path temporal) {
        Properties opciones = new Properties();
        opciones.setProperty("motor.logros", MotorVacio.class.getName());
        try (ProgresoJuego progreso = new ProgresoJuego(temporal.resolve("otro motor"), opciones)) {
            comprobar(progreso.registrarBatalla(resultado(true, "Normal", 0, 0, 0)).isEmpty(),
                    "Cambiar la configuración carga otra implementación sin modificar el servicio.");
            comprobar(progreso.historial().size() == 1, "Un motor alternativo no impide guardar resultados.");
        }
        opciones.setProperty("motor.logros", "java.lang.String");
        falla(() -> new ProgresoJuego(temporal.resolve("motor inválido"), opciones),
                "Una configuración incompatible produce un diagnóstico y no se ignora silenciosamente.");
    }

    private static Set<String> ids(List<Logro> logros) {
        return logros.stream().map(Logro::id).collect(java.util.stream.Collectors.toSet());
    }

    private static boolean desbloqueado(ProgresoJuego progreso, String id) {
        return progreso.listarLogros().stream().anyMatch(logro -> logro.id().equals(id) && logro.desbloqueado());
    }

    private static ResultadoBatalla resultado(boolean victoria, String dificultad, int defensas, int habilidades, int curaciones) {
        return new ResultadoBatalla(UUID.randomUUID().toString(), "Runner", "Armero", dificultad, "Ruinas Industriales",
                victoria, 6, victoria ? 50 : 0, 100, 3, defensas, habilidades, curaciones, System.currentTimeMillis());
    }

    private static ResultadoBatalla resultadoConVida(int vida) {
        return new ResultadoBatalla(UUID.randomUUID().toString(), "Runner", "Merc", "Normal", "Ruinas",
                false, 1, vida, 100, 1, 0, 0, 0, System.currentTimeMillis());
    }

    private static void escribirObjeto(Path ruta, Object objeto) throws IOException {
        try (ObjectOutputStream salida = new ObjectOutputStream(Files.newOutputStream(ruta))) { salida.writeObject(objeto); }
    }

    private static void comprobar(boolean condicion, String mensaje) {
        comprobaciones++;
        if (!condicion) throw new AssertionError(mensaje);
    }

    private static void falla(Runnable operacion, String mensaje) {
        comprobaciones++;
        try { operacion.run(); } catch (RuntimeException esperada) { return; }
        throw new AssertionError(mensaje);
    }

    public static final class MotorVacio implements MotorLogros {
        public MotorVacio() { }
        @Override public Set<String> evaluar(ResultadoBatalla resultado, int victoriasPrevias) { return Set.of(); }
    }

    public static final class SinConstructorPublico implements MotorLogros {
        private SinConstructorPublico() { }
        @Override public Set<String> evaluar(ResultadoBatalla resultado, int victoriasPrevias) { return Set.of(); }
    }

    private static final class ObjetoNoPermitido implements Serializable {
        private static final long serialVersionUID = 1L;
        private void readObject(ObjectInputStream entrada) throws IOException, ClassNotFoundException {
            objetoNoPermitidoEjecutado = true;
            entrada.defaultReadObject();
        }
    }
}
