# Verificación de Battle Legends 1.3.0

Fecha local: 7 de diciembre de 2026 (America/Bogota).

## Resultado de las pruebas

Se ejecutó `bash probar.sh` con Java 21 y las dependencias incluidas. Los **14 grupos** finalizaron correctamente. La suite utiliza el JAR de la entrega y
carpetas de datos temporales; no modifica las partidas del jugador.

| Grupo | Resultado observado |
| --- | --- |
| acciones | OK: 306 comprobaciones de cuatro acciones, enfriamientos, impacto, reinicio, salida y derrota. |
| animaciones-finales | OK: 45 comprobaciones de cinemáticas, preferencias y avisos de logros. |
| audio | OK: 134 comprobaciones de decodificación WAV, volumen, callbacks EDT, fin natural, bucles, cancelación, liberación y errores; salida simulada. |
| batallas | OK: 5467 comprobaciones; 54 partidas completas; 34 victorias, 20 derrotas; tres escenarios; seis GIF desde jar. |
| diagnostico | OK: Java/Scala, Reflection, JDBC, persistencia y serialización verificados. |
| historia | HISTORIA OK: 5 viñetas exactas; recursos 1600x900 íntegros; 15 renders sin controles superpuestos; Anterior/Siguiente/Finalizar/menú/flechas/Escape/reinicio/cierre único. |
| historia-narrada | OK: 216 comprobaciones de los seis actos, avance automático, cancelación, repetición, volumen, errores y pantalla final completamente negra. |
| integracion-ui | OK: 100 comprobaciones de combate, logros, preferencias y navegación. |
| logros-visibles | OK: 142 comprobaciones de avisos, acceso a logros, reproducción final y diseño 640/1100. |
| menu-visual | OK: 57 comprobaciones del menú, seis opciones y diseño 760/1000. |
| modelo | OK: 42 comprobaciones de modelo, balance, IA y enfriamientos. |
| musica-batalla | OK: 59 comprobaciones de la asignación por escenario, WAV reales, volumen, bucle y cierre de la sesión. |
| progreso | OK: 61 comprobaciones de JDBC, logros, Scala, Reflection, genéricos y serialización. |
| recursos-originales | OK: 17 fondos, viñetas, hojas de personajes y GIF idénticos al original. |

## Funciones conservadas

- Los 17 PNG/GIF originales coinciden por SHA-256.
- Se completaron 54 partidas de regresión: 34 victorias y 20 derrotas.
- Atacar, Defenderse, Habilidad especial y Reparar/curar conservan daño,
  defensa, curación y recargas. Las fuentes del modelo de combate, personajes,
  inteligencia artificial y las reglas Scala de logros no se modificaron.
- Las cinco viñetas mantienen el orden desde «Me arrebataron todo» hasta KarMa,
  con sus imágenes completas. Se añade una sexta escena negra con el acto 6;
  la navegación por teclado permanece disponible también en ella.
- Los siete logros, el historial, JDBC, Reflection, Scala y la exportación e
  importación del progreso siguen activos.

## Narración y música

Los seis MP3 narrados y las tres canciones suministradas se convirtieron a WAV
PCM de 16 bits. La narración conserva 44,1 kHz mono; la música, 48 kHz estéreo.
Se verificaron las muestras decodificadas de los nueve originales frente a sus
WAV: coinciden byte por byte. Las sumas de los WAV se incluyen en los dos
manifiestos bajo `test/`. No se recortó, aceleró ni añadió contenido.

La historia avanza por el evento de final natural de cada audio. Se verificó que
los eventos duplicados, cancelados o tardíos no saltan escenas, y que Anterior,
Siguiente, Repetir y salir cancelan la reproducción previa. Un fallo no avanza
automáticamente. La sexta escena se renderizó en nueve combinaciones de estado
y tamaño (1200×775, 800×500 y 480×320): todos los píxeles fueron negros, sin
cabecera, texto ni botones. Las flechas y Escape continuaron funcionando.

Cada batalla recibe una pista mediante `CatalogoMusica`. La sesión reproduce en
bucle, usa el volumen de Configuración y cierra el reproductor al salir. Se
verificó el volumen real 0/50/100 sobre PCM mono y estéreo, el cierre durante una
carga pendiente y que detener un clip no se confunde con terminar la narración.

Las pruebas decodifican los archivos con Java Sound y usan una salida Clip
simulada para controlar los eventos. No verifican sonido físico por altavoces;
esa comprobación corresponde al equipo donde se ejecuta el juego.

## Interfaz y animaciones conservadas

Se conserva la interfaz aprobada por el usuario. El menú visual ofrece las seis
rutas originales del controlador y muestra la versión 1.3.0. El combate conserva
sus cuatro acciones y añade accesos visibles a Logros y a la cinemática del
resultado. Los desbloqueos y los fallos de guardado se anuncian en pantalla.

Se verificó la geometría de los controles del combate a 640×440 y 1100×619,
la del menú a 760×540 y 1000×620, y la configuración a 560×445. Las capturas
`menu.png`, `batalla.png` y `logros.png` de esta carpeta proceden directamente
de los paneles Swing, sin retocar sus imágenes. Los logros desbloqueados de la
captura son datos temporales de prueba y no se incluyen como progreso inicial.

En la entrega 1.2.1, además de los avances deterministas del reloj, una prueba aislada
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

En la entrega 1.2.1, `java tools/VerificarCompilacion.java` pasó **58 comprobaciones** en Linux,
incluidas clase solo referida por Reflection, clase antigua con fecha futura,
recursos con fechas anteriores, clases eliminadas, errores de compilación sin
reutilización de bytecode antiguo y bibliotecas mantenidas abiertas.

## Alcance y reproducción

La verificación Ant final se realizó sobre otra copia limpia en una ruta con
espacios y paréntesis, sin `build`, `dist`, `ejecutable` ni configuración privada
previos. Los cuatro comandos finalizaron con código 0: `compile-single` y los
diagnósticos de versión, recursos e integración desde `build/classes`, sin un
JAR de la aplicación en el classpath. La versión devuelta fue **1.3.0** y
`AdaptadorScalaLogros.class` quedó presente. Los nueve WAV de `build/classes`
coinciden por SHA-256 con sus fuentes. El proceso de construcción que evita
reemplazar bibliotecas Scala abiertas no se modificó en esta entrega.

No se ejecutó NetBeans en Windows ni el workflow remoto de GitHub Actions.
Las comprobaciones de bloqueo nativo de Windows están incluidas en la prueba,
pero su resultado no se atribuye al entorno local Linux. La validación visual
se realizó mediante renderizados de Swing y pruebas de su temporizador.

Para repetir la suite, usa `probar.bat` o `bash probar.sh`; los informes quedan
en `build/test-results/`. Los errores que algunas pruebas provocan de forma
intencional, como una carpeta de datos inválida, se registran en su informe.
