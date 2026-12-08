# Dependencias y compilación reproducible

El proyecto compila Java y Scala para la JVM de Java 21. La entrega contiene
las bibliotecas necesarias para compilar y ejecutar **sin conexión a Internet**.
Se necesita un **JDK 21 o posterior** para construir y probar; para abrir el
ejecutable basta un entorno Java 21 o posterior.

## Bibliotecas fijadas

| Artefacto | Versión | Uso |
| --- | --- | --- |
| `org.scala-lang:scala-library` | 2.13.18 | Biblioteca de ejecución de Scala. |
| `org.scala-lang:scala-compiler` | 2.13.18 | Compilar el módulo Scala; no se carga al jugar. |
| `org.scala-lang:scala-reflect` | 2.13.18 | Dependencia del compilador Scala; no se carga al jugar. |
| `com.h2database:h2` | 2.5.252 | Motor local de base de datos accesible mediante JDBC. |

La presencia de `scala-reflect` como dependencia del compilador no es la
evidencia de Reflection del proyecto. Esa evidencia es el adaptador Java que
crea e invoca el motor de reglas Scala mediante la API de reflexión de Java.

Los binarios originales se obtuvieron de estas URLs de Maven Central:

- https://repo.maven.apache.org/maven2/org/scala-lang/scala-library/2.13.18/scala-library-2.13.18.jar
- https://repo.maven.apache.org/maven2/org/scala-lang/scala-compiler/2.13.18/scala-compiler-2.13.18.jar
- https://repo.maven.apache.org/maven2/org/scala-lang/scala-reflect/2.13.18/scala-reflect-2.13.18.jar
- https://repo.maven.apache.org/maven2/com/h2database/h2/2.5.252/h2-2.5.252.jar

Se comparó cada descarga con su archivo `.sha1` publicado en la misma URL.
El archivo `lib/SHA256SUMS` registra además los SHA-256 de los cuatro binarios.
El constructor verifica esos SHA-256 antes de compilar y se detiene si falta
una biblioteca o su contenido ha cambiado.

## Comandos

Windows:

```bat
construir.bat
probar.bat
Iniciar-Battle-Legends.bat
```

Linux y macOS:

```sh
sh construir.sh
sh probar.sh
sh iniciar.sh
```

Los scripts usan el mismo programa, `tools/ConstruirProyecto.java`, mediante
el lanzador de código fuente de Java. Así no necesitan Maven, sbt, un plugin
de Scala ni que el ejecutable `javac` figure por separado en el PATH. El JDK
seleccionado debe contener su compilador; `JAVA_HOME` permite seleccionarlo.

El proceso sigue este orden:

1. Verifica las dependencias y limpia el directorio de clases de la salida
   seleccionada para evitar conservar clases de versiones anteriores.
2. Compila `src-scala/` con Scala 2.13.18 y `-release:21` en
   `build/scala-classes/`.
3. Compila todas las fuentes de `src/` con las clases Scala disponibles en
   el classpath, `--release 21` y símbolos de depuración `-g`. Si el entorno es exactamente Java 21
   y tiene compilador pero omite `lib/ct.sym`, usa `-source 21 -target 21`
   con las API del mismo Java 21. En un JDK posterior se requiere `ct.sym`
   para conservar la compatibilidad de las API.
4. Integra las clases Scala, imágenes, GIF y configuración en el directorio
   de clases de la aplicación.
5. Genera `ejecutable/BattleLegends.jar` con las clases Java y Scala del juego,
   y distribuye las dos bibliotecas externas de ejecución, `scala-library`
   y H2, en `ejecutable/lib/`.
6. Si se usa `probar`, compila `test/` y ejecuta `battlelegends.PruebasProyecto`
   contra el JAR y las bibliotecas de la entrega, con un directorio temporal
   de datos y modo gráfico desactivado.

El constructor también permite elegir explícitamente la salida:

| Comando desde la raíz del proyecto | Resultado |
| --- | --- |
| `java tools/ConstruirProyecto.java` | Compilación completa y distribución en `ejecutable/`. |
| `java tools/ConstruirProyecto.java --test` | La misma distribución, seguida de la suite de pruebas. |
| `java tools/ConstruirProyecto.java --netbeans` | Compilación completa Java/Scala y copia de recursos en `build/classes/`; no genera ni reemplaza JARs. |
| `java tools/ConstruirProyecto.java --scala-only` | Compila únicamente `src-scala/` en `build/scala-classes/`, útil para comprobar el módulo por separado. |

No se descarga nada en estos pasos. **Conserva `ejecutable/lib/` junto al JAR**
si copias el ejecutable a otro equipo. El manifiesto del JAR referencia esas
bibliotecas mediante rutas relativas.

## NetBeans y Ant

`build.xml` redefine los objetivos `-do-compile` y `-do-compile-single` para
ejecutar `compilar-netbeans`, que llama al constructor con `--netbeans`.
Tanto **Run Project** como **Run File / Ejecutar archivo** reconstruyen todas
las fuentes Java y Scala y copian los recursos a `build/classes/`. Run File
mantiene la clase de inicio seleccionada, aunque la compilación incluya el
proyecto completo. El archivo generado `nbproject/build-impl.xml` no se modifica.

Esta compilación completa es necesaria por dos motivos comprobados:

- `AdaptadorScalaLogros` se carga por su nombre desde una propiedad. Compilar
  solo `BattleLegends.java` y sus dependencias directas no garantizaba generar
  la clase del adaptador; una extracción limpia podía fallar con
  `ClassNotFoundException` al abrir el progreso.
- Una carpeta reutilizada podía conservar un `MenuPrincipal.class` o clases
  de batalla antiguas cuya fecha fuera posterior a las fuentes del ZIP.
  Ahora se limpia la salida y se compilan todas las fuentes actuales,
  independientemente de esas fechas. También se retiran clases y recursos
  que ya no pertenecen al proyecto.

Los errores de Java o Scala detienen la construcción antes de ejecutar el
juego. El constructor no sustituye una compilación fallida por clases de la
entrega anterior.

El proyecto fija `compile.on.save=false` para que NetBeans utilice los objetivos
Ant de este proyecto mixto. No necesita un plugin Scala. No actives **Compile
on Save / Compilar al guardar** para este proyecto: esa ruta puede omitir los
pasos de compilación completa y copia de recursos.

`nbproject/project.properties` declara explícitamente las bibliotecas. El JAR
generado por Ant queda en `dist/BattleLegends.jar`, con sus dependencias en
`dist/lib/`. El objetivo Ant `probar-proyecto` ejecuta la misma suite que los
scripts; no requiere JUnit ni descargas adicionales.

### Corrección del bloqueo de archivos en Windows

La versión anterior regeneraba `lib/battlelegends-reglas-scala.jar` cada vez
que se ejecutaba un archivo. Ese JAR pertenecía al classpath de NetBeans y podía
permanecer abierto por el IDE o por un juego en ejecución; Windows impedía
reemplazarlo. La versión corregida compila el código Scala en un directorio de
clases y lo integra en la salida de la aplicación. El JAR separado del módulo
ya no se utiliza ni se sobrescribe.

Para pasar de la entrega anterior a esta versión, cierra la ventana del juego
y el proyecto anterior en NetBeans una vez, extrae el ZIP corregido en otra
carpeta y abre ese proyecto. Después puedes utilizar **Run File** normalmente
sin cerrar NetBeans entre ejecuciones. Si reconstruyes el ejecutable mientras
ese mismo ejecutable está abierto, cierra primero la ventana del juego.

La prueba de regresión de esta corrección se ejecuta desde la carpeta del
proyecto con un JDK 21 o posterior:

```text
java tools/VerificarCompilacion.java
```

La última ejecución local en Linux superó **58 comprobaciones**. La prueba
trabaja en una carpeta temporal, conserva abierto un JAR de la versión
anterior y comprueba:

- Actualización de fuentes Scala, eliminación de clases obsoletas y rechazo
  de errores de compilación.
- Construcción del ejecutable con Scala integrado y ejecución desde otra
  carpeta.
- Reconstrucción sin cambios con el ejecutable y las bibliotecas abiertos,
  conservando su contenido y fecha de modificación.
- Compilación `--netbeans` desde una carpeta limpia, carga de un componente
  referido solo mediante Reflection, sustitución de un menú antiguo con
  fecha posterior al fuente y actualización de recursos con fecha anterior.
- Eliminación de clases Java retiradas y detención ante errores Java sin
  conservar disponible el menú obsoleto.

En Windows añade comprobaciones con bloqueos nativos que impiden reemplazar
y abrir los JAR para escritura. La ejecución Linux verifica archivos abiertos
y hashes, pero no reproduce ese bloqueo del sistema operativo. La prueba es
de compilación e integración; no acredita una sesión gráfica en Windows.

La configuración del proyecto continúa utilizando la plataforma `JDK_21`.
En otro NetBeans, selecciona un JDK 21 en las propiedades del proyecto si esa
plataforma todavía no está registrada.

## GitHub Actions

`.github/workflows/pruebas.yml` prepara la ejecución en Linux y Windows con
Java 21: compila y prueba, ejecuta `tools/VerificarCompilacion.java`, comprueba
los recursos del JAR y verifica la integración Java/Scala/JDBC. El workflow se ejecutará cuando el código se
publique en un repositorio con GitHub Actions habilitado. Tener el archivo
no significa que ya se haya ejecutado remotamente.

## Licencias y referencias

Se incluyen los archivos originales de licencia y avisos en `lib/licencias/`.
`lib/TERCEROS.txt` identifica los componentes redistribuidos y sus licencias.

- Scala 2.13.18: https://www.scala-lang.org/download/2.13.18.html
- Compatibilidad Scala/JDK: https://docs.scala-lang.org/overviews/jdk-compatibility/overview.html
- H2 2.5.252: https://www.h2database.com/html/download.html
- Licencias H2: https://www.h2database.com/html/license.html
- Checkout de GitHub Actions: https://github.com/actions/checkout
- Configuración de Java en GitHub Actions: https://github.com/actions/setup-java

Estas versiones están fijadas para que todos los miembros del equipo usen
los mismos binarios. Las reglas Scala son código de este proyecto: se compilan
a partir de la fuente incluida y quedan dentro del JAR principal de la aplicación.
