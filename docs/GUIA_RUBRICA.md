# Battle Legends: ampliación para el sílabo y la rúbrica

## Alcance

Esta ampliación conserva la historia de cinco viñetas, los tres escenarios, las hojas de personajes, los GIF, las cuatro acciones y los valores de combate de la entrega anterior. Añade progreso persistente, logros y componentes técnicos que se pueden explicar y probar. La nueva opción **Logros** del menú permite consultar y trasladar el progreso.

La versión 1.3.0 mantiene esos componentes y añade seis narraciones (cinco
viñetas y un final negro) y tres canciones de batalla. El contrato de audio
se prueba con una salida simulada y archivos WAV reales, sin depender de un
dispositivo de sonido durante las pruebas automatizadas.

Los 17 recursos gráficos originales se verifican mediante SHA-256 en `test/recursos-originales.sha256`. Los controles de espera de habilidades se trasladaron al modelo: el comportamiento del juego se conserva, pero las reglas también se aplican cuando no hay una ventana gráfica.

## Relación con la rúbrica fotografiada

| Criterio | Máximo | Evidencia en esta versión |
| --- | --- | --- |
| Comprensión y UML | 2 | Diagramas de las clases implementadas en `docs/UML.md`, explicación de responsabilidades y recorrido de una acción. La comprensión individual debe demostrarse durante la defensa. |
| POO y arquitectura limpia | 4 | Clase abstracta `Personaje`, clases concretas `Jugador` y `Enemigo`, estrategia `EstrategiaEnemiga`, modelo `Combate` separado del renderizado, servicio `ProgresoJuego`, motor de reglas y repositorios. |
| Adaptación y Reflection | 3 | `CargadorComponentes.crear()` carga por configuración una implementación del contrato `MotorLogros`. `AdaptadorScalaLogros` adapta la firma del módulo Scala y la invoca mediante Reflection. |
| Java-Scala y JVM | 2,5 | Fuente Scala real compilada antes de Java. Java llama las reglas Scala para cada resultado guardado. Ambos módulos se ejecutan dentro de la misma JVM. |
| Colecciones, genéricos y funcional | 2 | `Repositorio<T extends EntidadPersistente>`, implementación genérica JDBC, listas y mapas tipados, interfaz funcional de estrategia, streams Java y `Vector.filter/map` en Scala. |
| JDBC y configuración | 1,5 | Base H2 local, JDBC, consultas parametrizadas, CRUD, transacciones, configuraciones del juego guardadas y selección del motor mediante propiedades. |
| Pruebas y calidad | 2 | Suite reproducible incluida bajo `test/`, pruebas de reglas y persistencia, regresión de batalla/historia, recursos inalterados, regresión de compilación/Reflection y scripts para Windows/Linux. |
| GitHub y defensa | 3 | Workflow de pruebas y documentación incluidos. Los commits, PR, revisiones y aportes individuales en el repositorio remoto deben corresponder al trabajo real del equipo; no los crea un ZIP. |

La tabla identifica evidencia técnica, no asigna una nota ni garantiza puntaje completo. El sílabo no enumera Scala o Reflection, pero la rúbrica fotografiada sí; esta versión aporta ejemplos funcionales de ambos. El significado exacto de “Adaptación” y los niveles de logro deben confirmarse con el docente.

## Qué se añadió y cómo probarlo

### Logros e historial

1. Abre una batalla desde el menú habitual.
2. Completa la batalla. Se registra su resultado automáticamente.
3. Vuelve al menú y abre **Logros**.
4. Consulta los logros y la pestaña **Historial de batallas**.
5. Cierra y vuelve a abrir el juego: el progreso continúa disponible.

Hay siete logros: Primer combate, Primera victoria, Veterano (tres victorias), Contra todo pronóstico (ganar en Difícil), Guardia firme (defenderse), Poder desatado (usar habilidad) y Segunda oportunidad (curarse). Las acciones cuentan al terminar una batalla, aunque el resultado sea derrota, excepto los logros que expresamente exigen victoria.

Una batalla tiene un UUID. El servicio guarda el resultado una sola vez aunque reciba dos notificaciones. Reiniciar la batalla crea otra identidad y reinicia sus contadores, sin borrar el historial previo. Salir de una batalla inconclusa no registra una victoria ni un resultado final.

### Guardado y configuración

La base de datos embebida H2 se crea en `BattleLegends/datos` dentro de la carpeta personal del usuario. En Windows, normalmente será `C:\Users\<usuario>\BattleLegends\datos`. No requiere instalar un servidor de base de datos, crear cuentas remotas ni conectarse a internet.

La propiedad de Java `battlelegends.datos` permite elegir otra carpeta, por ejemplo en pruebas. La clase `Configuracion` carga volumen, dificultad y gore; **Aplicar cambios** los conserva para futuras sesiones.

Se guardan resultados de batallas terminadas, logros y preferencias. Esta entrega no implementa la reanudación exacta de una animación o de una batalla interrumpida a mitad de turno.

### Serialización

En **Logros**, **Exportar progreso** crea una copia `.blsave`; **Importar progreso** recupera una copia compatible y combina sus resultados con los existentes, sin contar de nuevo las mismas batallas. Esta función serializa datos, no ventanas Swing, hilos ni objetos de animación.

`SistemaGuardado` valida el formato y filtra las clases permitidas al deserializar. La escritura del respaldo usa un archivo temporal antes de reemplazar el destino. La base de datos sigue siendo el almacenamiento habitual; la copia sirve para trasladar el progreso.

## Explicación de los componentes

### Combate, personajes e IA

`Combate` recibe dos personajes y controla turnos, disponibilidad de acciones, daño, curación, enfriamientos y resultado. `PanelBatalla` recibe clics, ejecuta la animación y pide al modelo aplicar el efecto en el momento del impacto.

`Jugador` y `Enemigo` heredan de `Personaje`. `Enemigo` sobrescribe `ejecutarAtaque()` y consulta una `EstrategiaEnemiga`. Esto permite sustituir la estrategia mediante el mismo contrato.

La implementación `InteligenciaArtificial` es deliberadamente una IA determinista por reglas: verifica que ambos personajes sigan vivos y permite el contraataque clásico. La dificultad mantiene los modificadores de vida, ataque y defensa anteriores. No se presenta como aprendizaje automático ni se añaden nuevas decisiones del rival que cambien el balance.

Los campos protegidos de `Personaje` se conservaron para compatibilidad, pero el modelo ahora modifica la vida mediante métodos (`recibirDanio`, `recuperarVida`, `restablecerVida`).

### Reflection y adaptación

El recurso `src/battlelegends/rubrica.properties` configura:

```properties
motor.logros=battlelegends.reglas.AdaptadorScalaLogros
```

`CargadorComponentes` lee el nombre de la clase, la carga y verifica que sea pública, concreta y compatible con `MotorLogros`. Después obtiene su constructor público sin argumentos y crea una instancia. No fuerza acceso a miembros privados.

El adaptador obtiene el método `evaluar` del módulo Scala y lo invoca con tipos comunes de la JVM. Convierte el arreglo de identificadores devuelto por Scala en un conjunto Java que utiliza `SistemaLogros`. Así el resto del juego depende del contrato `MotorLogros`, sin depender directamente de detalles del lenguaje Scala.

No se confunde este mecanismo con importar `InvocationTargetException`: las operaciones dinámicas de carga, verificación, construcción e invocación se ejecutan realmente.

La clase configurada también debe estar compilada. Como su nombre aparece en una propiedad, el compilador no puede tratar ese texto como una dependencia Java directa. Por eso la ejecución desde NetBeans ahora compila todas las fuentes del proyecto, incluso al usar **Ejecutar archivo**, antes de cargar el adaptador mediante Reflection.

### Java-Scala y programación funcional

La fuente `src-scala/battlelegends/scala/ReglasLogrosScala.scala` contiene una clase con una función que recibe victoria, dificultad, victorias previas y contadores de acciones. Construye un `Vector` de condiciones, filtra las cumplidas y transforma el resultado en identificadores.

La lógica es pura: no abre ventanas ni conexiones. Java se encarga de la interfaz y la persistencia; Scala calcula las reglas de desbloqueo. El código Scala se compila a bytecode en `build/scala-classes`, se integra en las clases de la aplicación y se empaqueta dentro del JAR principal junto con Java. Ambos lenguajes se ejecutan en la misma JVM.

En Java también se usan operaciones funcionales para contar victorias, filtrar logros, crear mapas y ordenar el historial.

### Genéricos, JDBC y transacciones

`EntidadPersistente` exige un identificador. `Repositorio<T extends EntidadPersistente>` define buscar, listar, guardar y eliminar. El límite de tipos evita usar el repositorio con objetos que no proporcionan identidad.

`RepositorioJdbc<T>` comparte el recorrido de resultados y la gestión de sentencias. `RepositorioResultadosJdbc` y `RepositorioLogrosJdbc` especifican el SQL y la conversión de filas a sus tipos concretos. Las consultas con datos del usuario usan `PreparedStatement`.

`ProgresoJuego` coordina una transacción: comprueba si el resultado ya existe, evalúa las reglas y guarda el resultado con los nuevos logros. Si una operación falla, se revierte la transacción. El identificador único y el bloqueo de escritura impiden sumar dos veces una misma batalla.

## Cómo compilar y comprobar

Requisito: JDK 21 o posterior. Las dependencias se distribuyen en el proyecto; no se necesita Maven, sbt ni un plugin Scala para abrirlo en NetBeans.

En Windows:

```bat
construir.bat
probar.bat
Iniciar-Battle-Legends.bat
```

En Linux/macOS:

```sh
bash construir.sh
bash probar.sh
sh iniciar.sh
```

Comprobaciones del ejecutable:

```sh
java -jar ejecutable/BattleLegends.jar --comprobar-recursos
java -jar ejecutable/BattleLegends.jar --comprobar-integracion
```

La segunda comprobación crea una base temporal independiente del usuario y verifica Scala, Reflection, JDBC, reapertura del guardado y exportación/importación. Los scripts de pruebas también aíslan sus datos. Los informes quedan en `build/test-results/` y el proceso termina con error si falla una comprobación.

Para NetBeans, abre la carpeta completa del proyecto y utiliza **Clean and Build** y **Run Project**. También puedes usar **Run File / Ejecutar archivo**. Ambas rutas de compilación Ant llaman a:

```sh
java tools/ConstruirProyecto.java --netbeans
```

Esta opción limpia `build/classes` y reconstruye todas las fuentes Java y Scala con sus imágenes, GIF y configuración. Incluye las clases cargadas solo mediante Reflection y evita conservar un menú o una batalla de otra versión por tener archivos `.class` más recientes que las fuentes. No genera ni reemplaza JARs del classpath de NetBeans. `compile.on.save=false` mantiene activa esta ruta completa. Conserva las carpetas `lib`, `tools`, `src-scala`, `src`, `gifs` y `nbproject`.

El constructor normal genera `ejecutable/BattleLegends.jar`; Ant genera su distribución en `dist/BattleLegends.jar`. Ambas distribuciones incorporan las clases Scala dentro del JAR principal y necesitan las bibliotecas de su carpeta `lib`. Para la demostración, inicia la copia de la entrega que acabas de compilar.

La regresión de compilación se ejecuta por separado:

```sh
java tools/VerificarCompilacion.java
```

La última ejecución local en Linux superó **58 comprobaciones** sobre archivos abiertos, Java/Scala, componentes Reflection, actualización de clases y recursos, y errores del compilador. Entre sus casos hay una carpeta limpia y una clase antigua con fecha posterior al fuente, que reproduce el riesgo de mezclar entregas. En Windows la herramienta añade comprobaciones de bloqueo nativo. Este resultado local no demuestra que se haya ejecutado una ventana gráfica en Windows ni que GitHub Actions haya terminado correctamente.

Al actualizar desde la versión anterior, cierra una vez el juego y el proyecto anterior, extrae el ZIP corregido en una carpeta nueva y abre ese proyecto. No hace falta cerrar NetBeans después de cada ejecución. Los detalles de la corrección del archivo ocupado están en `docs/DEPENDENCIAS.md`.

Los detalles de versiones, licencias, hashes y compilación están en `docs/DEPENDENCIAS.md`.

## Guion breve para exponer Combate y Logros

> Mi módulo controla el combate y el progreso de logros. Combate mantiene dos personajes, administra los turnos y valida las cuatro acciones. Cada acción modifica el modelo y la interfaz representa el resultado con animaciones y barras de vida. Los tiempos de espera se comprueban en el modelo, por lo que no dependen únicamente de que un botón esté deshabilitado.
>
> Al terminar una batalla se crea un resultado con identidad única y sus estadísticas. El sistema de logros utiliza un contrato Java; una implementación configurada se carga mediante Reflection y adapta un módulo escrito en Scala. Ese módulo evalúa las condiciones con colecciones y funciones. Los resultados y los logros se guardan mediante JDBC en una transacción, evitando duplicados.
>
> También incorporamos una interfaz genérica de repositorio y copias de progreso mediante serialización. Las pruebas comprueban las reglas, la persistencia, la integración entre lenguajes y que se mantengan los escenarios y el comportamiento anterior del combate.

Antes de exponer, ubica en el IDE cada clase citada, ejecuta las pruebas y realiza una demostración de una batalla seguida de una consulta de logros. La documentación ayuda a preparar la defensa; la explicación debe reflejar lo que cada integrante comprende y realizó.

## GitHub

La carpeta `.github/workflows` contiene una propuesta ejecutable de CI para Linux y Windows. Incluye la suite del juego, la regresión `VerificarCompilacion` y los diagnósticos del JAR. El workflow solo se ejecutará en GitHub cuando estos cambios se publiquen y el repositorio permita Actions. La entrega descargable no demuestra que exista una ejecución remota exitosa.

El equipo debe subir los cambios a su repositorio, revisar el diff y registrar sus aportes reales. No se fabrican PR, revisiones, issues, resultados de Actions ni autorías para completar la rúbrica.
