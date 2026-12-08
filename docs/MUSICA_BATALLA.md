# Música de los escenarios de batalla

## Asignación de las tres pistas

Cada escenario utiliza el audio entregado por el usuario que corresponde a su ambiente.
Las pistas se reproducen en bucle mientras la ventana de combate permanece abierta.

| Escenario | MP3 original | WAV incluido | Duración PCM |
| --- | --- | --- | --- |
| Ruinas Industriales | `Carretera del Páramo.mp3` | `ruinas-industriales.wav` | 193.248000 s |
| Ciudad del Eclipse | `Ciudad Invadida al Atardecer.mp3` | `ciudad-del-eclipse.wav` | 204.000000 s |
| Núcleo de Control | `Puesto Militar - Trinchera.mp3` | `nucleo-de-control.wav` | 198.048000 s |

Los WAV se encuentran en `src/battlelegends/musica/`. Su duración total es **595.296000 segundos** y su tamaño conjunto es **114,296,964 bytes** antes de comprimir el proyecto.

## Reproducción durante el juego

`CatalogoMusica` asigna una pista a cada escenario. `MusicaBatalla` controla una sesión de audio y `ModoBatalla` la enlaza con la apertura y cierre de la ventana.

- La pista empieza al abrir el combate, con el volumen de la configuración compartida; si el modo se creó sin configuración, usa 70 %.
- La música continúa durante los turnos, el resultado, los logros y la cinemática final; no se reinicia con cada acción.
- Al volver al menú o cerrar la ventana se cancela la carga pendiente, se detiene la pista y se libera el reproductor.
- La siguiente batalla crea su propia sesión y selecciona la pista del escenario elegido.
- Un error del dispositivo de sonido o del archivo se informa de forma discreta y permite continuar el combate.

La carga y apertura del audio se realizan fuera del hilo gráfico. El juego usa Java Sound con los WAV incluidos; no necesita FFmpeg para ejecutarse.

## Conservación del audio

Los tres MP3 de entrada contienen audio estéreo a 48 000 Hz y una imagen de portada. Se conserva el audio a **48 000 Hz, dos canales y PCM signed de 16 bits little endian**. Se excluye la portada del WAV. No se aplican recortes, normalización, filtros ni cambios de velocidad. Los MP3 originales permanecen sin cambios.

Comando de conversión de la primera pista:

```sh
ffmpeg -nostdin -v error -y -i "Carretera del Páramo.mp3" \
  -map 0:a:0 -vn -map_metadata -1 -ac 2 -ar 48000 \
  -c:a pcm_s16le -bitexact "ruinas-industriales.wav"
```

Para cada pista se verificó con `ffprobe` que solo hubiera un flujo de audio PCM de 16 bits, 48 000 Hz y dos canales. Después se decodificó el MP3 original a PCM de referencia con FFmpeg y se comparó ese flujo, byte por byte, con las muestras almacenadas dentro del WAV. Las tres comparaciones fueron idénticas. Las duraciones de la tabla se calculan con el número real de muestras, sin usar temporizadores para la reproducción.

El ajuste de volumen ocurre durante la reproducción y no modifica los archivos originales ni los WAV incluidos.

## Integridad de los recursos

Desde la raíz del proyecto:

```sh
sha256sum -c test/musica-batalla.sha256
```

| WAV | SHA-256 del archivo completo |
| --- | --- |
| `ruinas-industriales.wav` | `764a21a35ad145cec20ad34ee95c69c49d90c50b57ce5cd7821309cedcfe4cd5` |
| `ciudad-del-eclipse.wav` | `a1bbeb378f788acbff34fc8479f2fa959d681c4f0a1281d4cf012f6e4e4a35e1` |
| `nucleo-de-control.wav` | `4fb5c5f1c4c5e7562f8d2f9937adb0aad3ae8c98244bbf506a77364e98aeb4d2` |

## Identificación de los originales

| MP3 original | SHA-256 |
| --- | --- |
| `Carretera del Páramo.mp3` | `3ef6fb571d3d425ad6d4a825c94157c3096c69610be24b257fc4c937d08a3b06` |
| `Ciudad Invadida al Atardecer.mp3` | `d801bec41fdf9ddbe03aeb66d04908c091958ee3fec32e0ad9d620513f11c1c9` |
| `Puesto Militar - Trinchera.mp3` | `7100466aa278a724dfc1ca29365c236e2f3eb5babbf52b39a29683f80e85c3f8` |

## Número de muestras y contenido PCM

Una trama contiene una muestra de cada canal. Las huellas de esta tabla se calculan únicamente sobre los datos PCM, sin la cabecera WAV.

| Recurso | Tramas estéreo a 48 000 Hz | SHA-256 del PCM |
| --- | ---: | --- |
| `ruinas-industriales.wav` | 9275904 | `a41f218546963eef5b88f10613d5e963b372a970b610328b3a18a69f48300f5d` |
| `ciudad-del-eclipse.wav` | 9792000 | `6cce47ab03cde049468fc3473a92b8e65b918a0607f8cf3412582267ca450d70` |
| `nucleo-de-control.wav` | 9506304 | `deabfe082908950e452887e05344faee131218c1d73d1b05b6c9aee890cb0713` |
