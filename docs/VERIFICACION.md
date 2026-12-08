# Verificación de Battle Legends 1.2.1

Fecha local: 7 de diciembre de 2026 (America/Bogota).

## Resultado de las pruebas

Se ejecutó `bash probar.sh` con Java 21 y las dependencias incluidas. Los **11 grupos** finalizaron correctamente. La suite utiliza el JAR de la entrega y
carpetas de datos temporales; no modifica las partidas del jugador.

| Grupo | Resultado observado |
| --- | --- |
| acciones | OK: 306 comprobaciones de cuatro acciones, enfriamientos, impacto, reinicio, salida y derrota. |
| animaciones-finales | OK: 45 comprobaciones de cinemáticas, preferencias y avisos de logros. |
| batallas | OK: 5467 comprobaciones; 54 partidas completas; 34 victorias, 20 derrotas; tres escenarios; seis GIF desde jar. |
| diagnostico | OK: Java/Scala, Reflection, JDBC, persistencia y serialización verificados. |
| historia | HISTORIA OK: 5 viñetas exactas; recursos 1600x900 íntegros; 15 renders sin controles superpuestos; Anterior/Siguiente/Finalizar/menú/flechas/Escape/reinicio/cierre único. |
| integracion-ui | OK: 100 comprobaciones de combate, logros, preferencias y navegación. |
| logros-visibles | OK: 142 comprobaciones de avisos, acceso a logros, reproducción final y diseño 640/1100. |
| menu-visual | OK: 57 comprobaciones del menú, seis opciones y diseño 760/1000. |
| modelo | OK: 42 comprobaciones de modelo, balance, IA y enfriamientos. |
| progreso | OK: 61 comprobaciones de JDBC, logros, Scala, Reflection, genéricos y serialización. |
| recursos-originales | OK: 17 fondos, viñetas, hojas de personajes y GIF idénticos al original. |

## Funciones conservadas

- Los 17 PNG/GIF originales coinciden por SHA-256.
- Se completaron 54 partidas de regresión: 34 victorias y 20 derrotas.
- Atacar, Defenderse, Habilidad especial y Reparar/curar conservan daño,
  defensa, curación y recargas. Las fuentes del modelo de combate, personajes,
  inteligencia artificial y las reglas Scala de logros no se modificaron.
- Las cinco viñetas mantienen el orden desde «Me arrebataron todo» hasta KarMa,
  con sus imágenes completas y todos sus controles de navegación.
- Los siete logros, el historial, JDBC, Reflection, Scala y la exportación e
  importación del progreso siguen activos.

## Interfaz y animaciones

La interfaz se rediseñó a petición del usuario. El menú visual ofrece las seis
rutas originales del controlador y muestra la versión 1.2.1. El combate conserva
sus cuatro acciones y añade accesos visibles a Logros y a la cinemática del
resultado. Los desbloqueos y los fallos de guardado se anuncian en pantalla.

Se verificó la geometría de los controles del combate a 640×440 y 1100×619,
la del menú a 760×540 y 1000×620, y la configuración a 560×445. Las capturas
`menu.png`, `batalla.png` y `logros.png` de esta carpeta proceden directamente
de los paneles Swing, sin retocar sus imágenes. Los logros desbloqueados de la
captura son datos temporales de prueba y no se incluyen como progreso inicial.

Además de los avances deterministas del reloj en la suite, una prueba aislada
activó el **Timer real de Swing** desde el JAR: avanzó 752 ms, cambió 68 252
píxeles en el área de combate y completó un turno. El GIF emitió cinco
actualizaciones de fotograma. El visor escalado de la cinemática también se
comprobó con su imagen animada original; sus capturas separadas 800 ms tuvieron
207 588 píxeles distintos. Estas comprobaciones acreditan movimiento real en
Swing, pero se hicieron sin un escritorio gráfico de Windows.

La selección de cinemática automática persiste sin sobrescribir volumen ni
dificultad. Los seis GIF mantienen varios fotogramas. Para duelos entre el mismo
personaje se informa que no hay una cinemática específica; se conservan los
ataques y la animación de derrota.

## Defectos reproducidos y corregidos en NetBeans

1. **Clase cargada por Reflection ausente.** En una extracción limpia, el antiguo
   `compile-single` omitía `AdaptadorScalaLogros`, que se carga por su nombre.
   Se reprodujo `ClassNotFoundException` aunque Ant anunciase `BUILD SUCCESSFUL`.
2. **Clases antiguas conservadas.** Se reprodujo un `MenuPrincipal.class` previo,
   sin Logros, que persistía porque su fecha era posterior a la nueva fuente.
3. **Biblioteca Scala bloqueada en Windows.** Se conserva la corrección que
   elimina la sustitución del JAR de Scala durante la compilación de NetBeans.

La nueva opción `java tools/ConstruirProyecto.java --netbeans` limpia
`build/classes` y compila todas las fuentes Java/Scala y todos los recursos.
Los targets de compilación normal y de un archivo utilizan este mismo recorrido.
Los componentes cargados por Reflection quedan incluidos y las fechas de un ZIP
no pueden conservar una clase antigua. El proceso no sustituye JARs del IDE.

`java tools/VerificarCompilacion.java` pasó **58 comprobaciones** en Linux,
incluidas clase solo referida por Reflection, clase antigua con fecha futura,
recursos con fechas anteriores, clases eliminadas, errores de compilación sin
reutilización de bytecode antiguo y bibliotecas mantenidas abiertas.

## Alcance y reproducción

La verificación Ant final se realizó sobre otra copia limpia en una ruta con
espacios, sin `build`, `dist` ni `ejecutable` previos. Los nueve comandos
finalizaron con código 0: `compile-single`, versión/recursos/integración desde
`build/classes`, prueba de temporizador, `jar` y los tres diagnósticos del JAR
de Ant. La versión devuelta fue **1.2.1** y `AdaptadorScalaLogros.class` quedó
presente. El registro de carga acreditó 30 clases del juego desde
`build/classes`, sin un JAR de la aplicación en ese classpath. También desde
esas clases se completó un turno con el Timer real y se recibieron cinco
actualizaciones de fotograma del GIF.

No se ejecutó NetBeans en Windows ni el workflow remoto de GitHub Actions.
Las comprobaciones de bloqueo nativo de Windows están incluidas en la prueba,
pero su resultado no se atribuye al entorno local Linux. La validación visual
se realizó mediante renderizados de Swing y pruebas de su temporizador.

Para repetir la suite, usa `probar.bat` o `bash probar.sh`; los informes quedan
en `build/test-results/`. Los errores que algunas pruebas provocan de forma
intencional, como una carpeta de datos inválida, se registran en su informe.
