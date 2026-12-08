# Battle Legends 1.3.0

Proyecto Java Swing para NetBeans, configurado para Java 21.

Esta entrega incluye el menú visual, los tres personajes animados, las cuatro
acciones de combate y el sistema de logros. Añade las seis narraciones de la
historia y una canción para cada escenario de batalla. La carpeta del ZIP se llama
**Battle-Legends-1.3.0** y el proyecto aparece como **BattleLegends 1.3.0** en
NetBeans. El menú muestra esa misma versión para distinguirla de entregas anteriores.

## Ejecutar directamente en Windows

1. Descomprime la carpeta completa del ZIP.
2. Abre **Iniciar-Battle-Legends.bat**.

La entrega incluye `ejecutable/BattleLegends.jar` con los fondos, las viñetas,
los personajes, las animaciones y los nueve audios incorporados. Solo necesita Java 21 o superior;
no requiere compilar desde NetBeans. En Linux o macOS se puede ejecutar `sh iniciar.sh`.

## Ejecutar en NetBeans

1. Cierra el proyecto anterior y abre la carpeta **Battle-Legends-1.3.0** en NetBeans.
2. Comprueba que la plataforma Java del proyecto sea un JDK 21.
3. Ejecuta **Clean and Build** y después **Run Project** (F6).

La clase principal es `battlelegends.BattleLegends`.

También se admite **Run File / Ejecutar archivo** (Shift+F6). El proyecto tiene
**Compile on Save / Compilar al guardar desactivado** para ejecutar siempre
la compilación conjunta Java/Scala mediante Ant. Tanto F6 como Shift+F6
reconstruyen **todas** las clases y los recursos en `build/classes/`, incluidos
los componentes cargados mediante Reflection. Se eliminan las clases de una
compilación anterior aunque tengan una fecha más reciente que las fuentes.
Scala se integra en ese directorio; no se reemplaza un JAR que NetBeans pueda
tener abierto. Los recursos se copian en `compile-single`
y el cargador también puede localizarlos junto al proyecto. Las rutas con
espacios y paréntesis son compatibles.

Si vienes de una versión que mostraba el error de archivo ocupado con
`battlelegends-reglas-scala.jar`, cierra el juego y el proyecto anterior una
vez, extrae esta entrega en una carpeta nueva y abre esa carpeta en NetBeans.
No necesitas cerrar el IDE entre las siguientes ejecuciones.

Si la consola muestra una ruta como `Battle-Legends-fondos-y-cinematica (1)` o
ves un menú pequeño sin Logros y una batalla con solo Atacar, estás ejecutando
una entrega anterior. Comprueba la ruta y abre la carpeta de la versión 1.3.0.

Para reconstruir el ejecutable fuera de NetBeans, usa **construir.bat** en
Windows o `bash construir.sh` en Linux/macOS con un JDK 21 instalado.

## Interfaz visual

El menú usa uno de los escenarios originales como fondo, con tarjetas para
Batalla, Historia, Logros y Escenarios. Configuración y Salir permanecen
accesibles. El tema oscuro con acentos rojo y cian se comparte con el combate,
las barras de vida, la preparación de batalla, la configuración y los logros.
La historia conserva las cinco imágenes completas y añade una sexta escena
completamente negra. Cada escena reproduce su narración antes de avanzar.

Los botones de combate mantienen las cuatro acciones originales y sus reglas.
Se añaden accesos a Logros y a la repetición de la cinemática final, junto con
un aviso de los logros que se acaban de desbloquear. Los cambios visuales no
alteran el daño, la defensa, la curación ni los tiempos de recarga.

## Escenarios

El menú **Escenarios** permite seleccionar y ver cualquiera de estas ilustraciones:

- **Ruinas Industriales**: exterior destruido con luces rojas.
- **Ciudad del Eclipse**: ciudad futurista al atardecer.
- **Núcleo de Control**: laboratorio con pantallas holográficas.

Las imágenes suministradas se han convertido de WebP a PNG sin cambiar sus
píxeles ni dimensiones. Están en `src/battlelegends/escenarios/` y se cargan
como recursos del classpath, por lo que también se incluyen en el JAR al
compilar desde NetBeans. La vista conserva la proporción y muestra la imagen
completa, con un aviso si falta algún recurso.

## Modo Historia

La historia comienza directamente con las cinco viñetas suministradas y termina
con una escena negra. Se reproducen los audios del acto 1 al acto 6, en este orden:

1. «Me arrebataron todo aquella noche.»
2. «Desde entonces, solo vivo para encontrar respuestas.»
3. «Armero luchaba por poder, no por justicia.»
4. «Netrunner conocía los secretos de nuestros enemigos.»
5. «KarMa entró en nuestras mentes y cambió nuestro destino.»
6. Fondo completamente negro, sin texto ni controles visibles, con el audio final.

Cada ilustración se muestra completa, conservando su proporción y su texto.
Al terminar naturalmente un audio, comienza la escena siguiente. Al terminar
el sexto audio se vuelve al menú. El avance usa el evento de finalización del
sonido, por lo que no depende de un tiempo fijo calculado con antelación.

En las primeras cinco escenas, **Anterior**, **Siguiente**, **Repetir audio**
y **Volver al menú** están fuera de la ilustración. Cambiar de escena o salir
cancela el audio anterior. Las flechas izquierda/derecha y **Escape** funcionan
también durante la pantalla negra. Al abrir otra vez Modo Historia, vuelve a
empezar en «Me arrebataron todo».

La narración utiliza el volumen guardado en **Configuración**. Un volumen de
0 % silencia el audio y conserva el avance automático. Si el dispositivo o el
archivo falla, se puede continuar manualmente; una interrupción no salta escenas.

Estas cinco viñetas reemplazan la introducción anterior y el recorrido por
los fondos de batalla. Sus PNG se encuentran en `src/battlelegends/historia/`.
Los audios están en `src/battlelegends/historia/audio/`; la secuencia, los
formatos y la comprobación de integridad se describen en `docs/HISTORIA_AUDIO.md`.

## Modo Batalla

1. Pulsa **Modo Batalla** en el menú principal.
2. Elige a tu personaje y al rival: **Runner (Mago)**, **Merc (Guerrero)** o
   **Armero (Arquero)**.
3. Selecciona uno de los tres escenarios, la dificultad y si deseas activar Gore.
4. Pulsa **Iniciar batalla** y elige una de las cuatro acciones de combate.
5. Observa la animación, las barras de vida y el registro del turno. Si el
   rival sobrevive a tu acción, ejecuta su contraataque. Al terminar la batalla
   aparece el resultado y se bloquean las acciones.
6. **Reiniciar batalla** restaura la vida y el turno inicial; **Volver al menú**
   o cerrar la ventana regresa al menú principal.

### Música por escenario

| Escenario | Música incluida |
| --- | --- |
| Ruinas Industriales | Carretera del Páramo |
| Ciudad del Eclipse | Ciudad Invadida al Atardecer |
| Núcleo de Control | Puesto Militar - Trinchera |

La canción empieza al abrir el combate y se repite mientras esa ventana
permanezca abierta, incluidos el resultado y la cinemática final. Salir al menú
o cerrar la ventana detiene la música. Reiniciar el combate no reinicia la pista.
El volumen se toma de **Configuración** al abrir la batalla.

Los WAV incluidos permiten usar Java Sound sin instalar reproductores ni
descargar dependencias. Los originales conservan su contenido y duración;
la conversión y las sumas de integridad están en `docs/MUSICA_BATALLA.md`.

### Acciones conservadas

| Acción | Efecto |
| --- | --- |
| Atacar | Ataque normal de espada, magia o arco según el personaje. |
| Defenderse | Consume el turno y reduce a la mitad el daño del siguiente contraataque, redondeando hacia arriba. |
| Habilidad especial | Usa la animación especial y un ataque de potencia ×1,5 antes de restar la defensa. Se puede usar cada tres turnos. |
| Reparar/curar | Recupera el 30 % de la vida máxima, sin superarla. Consume el turno y después recibe el contraataque. Se puede usar cada tres turnos y se desactiva con la vida completa. |

Mientras se desarrolla una acción se bloquean nuevos ataques. Reiniciar o
salir cancela las animaciones pendientes. El daño se aplica en el impacto;
un enemigo derrotado no contraataca.

El combate es por turnos y la imagen elegida ocupa **todo el fondo de la
ventana de batalla**. Las barras de vida, el turno y los botones se muestran
encima, sobre paneles translúcidos. Al ampliar la ventana, el fondo se adapta
sin estirarse y se recortan los bordes necesarios para cubrir toda el área.

Los personajes usan los fotogramas originales de las hojas adjuntas:
**Merc** usa la espada, **Runner** las poses y los efectos de magia azul y
**Armero** el arco. Runner utiliza los cuadros mágicos de la misma hoja que
Merc: los adjuntos del espadachín eran dos copias idénticas. Las hojas únicas
están en `src/battlelegends/personajes/`; se conservan completas y el juego
separa los fotogramas y elimina el fondo de la hoja al dibujarlos.

Hay animaciones de reposo, desplazamiento, ataque, habilidad, daño y derrota.
Defenderse añade un escudo y Reparar/curar un efecto de recuperación sobre el
personaje. Los nombres y las barras identifican cada lado.

La dificultad modifica la vida, el ataque y la defensa del rival. Los valores
iniciales de dificultad y Gore se toman de **Configuración**. La dificultad
elegida en la preparación se aplica a esa batalla; la opción de reproducir
automáticamente la cinemática final se conserva para las siguientes batallas.

Los personajes se animan siempre. La casilla **Cinemática final (Gore)** controla
la reproducción automática del GIF al terminar. El botón **Ver animación**
permite verlo o repetirlo después del resultado aunque la reproducción automática
esté desactivada. Las partidas entre personajes del mismo rol conservan sus
ataques y la animación de derrota, pero no tienen un GIF final propio; la
preparación lo indica. Al hacer **Clean and Build**, los seis GIF
de `gifs/` se copian al classpath y quedan incluidos en el JAR.

El GIF anterior de la introducción se conserva entre los recursos del
proyecto, pero ya no se muestra al entrar en Modo Historia.

## Ampliación para la rúbrica

La opción **Logros** permite consultar siete logros y el historial de batallas.
Está disponible en el menú y desde el combate. Los nuevos desbloqueos se anuncian
al terminar y los fallos de guardado se muestran en pantalla.
Los resultados se guardan al terminar cada combate y permanecen al cerrar el
juego. **Exportar progreso** e **Importar progreso** permiten trasladarlos mediante
una copia `.blsave`. Los ajustes de Configuración se conservan al aplicar cambios.

Se incluyen un módulo Scala real para las reglas de logros, un adaptador cargado
con Reflection, persistencia JDBC con H2, repositorios genéricos y pruebas
reproducibles. Las dependencias vienen dentro del proyecto; el juego funciona
sin conexión a internet y mantiene los recursos y el balance anteriores.

- Guía de implementación y exposición: [docs/GUIA_RUBRICA.md](docs/GUIA_RUBRICA.md).
- Diagramas de clases actuales: [docs/UML.md](docs/UML.md).
- Dependencias y compilación: [docs/DEPENDENCIAS.md](docs/DEPENDENCIAS.md).
- Pruebas: **probar.bat** en Windows o **bash probar.sh** en Linux/macOS.

Para iniciar directamente, conserva **ejecutable/BattleLegends.jar** junto con
su carpeta **ejecutable/lib**. El JAR principal contiene las clases Java y
Scala del juego; las bibliotecas externas Scala y H2 están en `ejecutable/lib`.
Para compilar o trabajar en NetBeans, abre la carpeta completa y usa un
JDK 21 o posterior.

La base de datos local se crea dentro de `BattleLegends/datos` en la carpeta
personal del usuario. Se guardan batallas terminadas, logros y preferencias;
no se reanuda una batalla interrumpida a mitad de turno.
