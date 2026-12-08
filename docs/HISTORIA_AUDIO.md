# Narración del modo Historia

## Secuencia de seis escenas

Los audios entregados por el usuario se asignan por el número de acto de su
nombre original, del 1 al 6. Las primeras cinco escenas conservan las imágenes
de la historia. La sexta usa un fondo completamente negro, sin texto,
cabecera ni botones visibles, mientras suena el acto 6.

| Escena | MP3 original | Recurso de ejecución | Imagen o fondo | Duración del WAV |
| --- | --- | --- | --- | --- |
| 1 | `Phanteon-acto 1.mp3` | `01-aquella-noche.wav` | 01-aquella-noche.png | 16.901 s |
| 2 | `Phanteon-acto 2.mp3` | `02-respuestas.wav` | 02-respuestas.png | 21.577 s |
| 3 | `Phanteon-acto 3.mp3` | `03-armero.wav` | 03-armero.png | 23.092 s |
| 4 | `Phanteon-acto 4.mp3` | `04-netrunner.wav` | 04-netrunner.png | 18.547 s |
| 5 | `Phanteon-acto 5.mp3` | `05-karma.wav` | 05-karma.png | 18.965 s |
| 6 | `Phanteon-acto 6.mp3` | `06-epilogo.wav` | Fondo negro, sin archivo de imagen | 22.674 s |

Los recursos de ejecución están en `src/battlelegends/historia/audio/`.
Las imágenes se encuentran en `src/battlelegends/historia/`.
La duración total de los seis WAV es **121.757 segundos**
(aproximadamente 2 minutos y 2 segundos). Ocupan **10,739,208 bytes**
en conjunto, antes de comprimir el ZIP.

Las duraciones de esta tabla describen los recursos. El avance entre escenas
se produce al finalizar naturalmente la reproducción, sin usar estos números
como un temporizador fijo. La navegación manual detiene el audio anterior.

## Controles y ciclo de reproducción

La narración empieza cuando la ventana ya es visible. En las primeras cinco
escenas hay botones Anterior, Siguiente, Repetir audio y Volver al menú. Las
flechas izquierda/derecha y Escape siguen funcionando en la sexta escena,
aunque su contenido permanezca totalmente negro. Al terminar el acto 6 se
cierra la historia y se vuelve al menú. Una nueva visita comienza en el acto 1.

`PanelHistoria` conserva el índice y descarta los eventos de audios cancelados;
un final duplicado o tardío no salta otra escena. `ReproductorJavaSound` carga y
libera el dispositivo fuera de Swing, entrega avisos en el hilo gráfico y
distingue el final natural de una parada manual. El volumen se toma de la
configuración del juego; 0 % conserva el avance, con audio en silencio.

Si la reproducción falla, la escena no se salta automáticamente. En las
ilustraciones se permite repetir o continuar; en el fondo negro permanecen
las teclas de navegación y Escape. El diagnóstico se escribe también en consola.

## Formato y conservación del contenido

Se generaron WAV de **PCM signed de 16 bits, little endian, 44 100 Hz y un canal
mono**, a partir de los seis MP3 originales, que ya tenían 44 100 Hz y un canal.
La conversión no incluye recortes, normalización, cambios de velocidad, filtros
ni audio añadido. Los archivos MP3 originales no se modificaron.

Para cada archivo se decodificó el MP3 a PCM de 16 bits y se compararon esas
muestras, byte por byte, con los datos PCM del WAV. Las seis comparaciones
fueron idénticas. También se verificaron el formato, el número de canales,
la frecuencia de muestreo y el número de muestras de cada WAV.

Ejemplo del comando usado para el acto 1:

```sh
ffmpeg -nostdin -v error -y -i "Phanteon-acto 1.mp3" \
  -map 0:a:0 -map_metadata -1 -ac 1 -ar 44100 -c:a pcm_s16le -bitexact \
  "01-aquella-noche.wav"
```

FFmpeg se usa para preparar los recursos de desarrollo; no es necesario
instalarlo para ejecutar el juego con los WAV incluidos.

## Integridad de los WAV incluidos

El manifiesto `test/audio-historia.sha256` contiene las sumas y las rutas
relativas al proyecto. Se puede comprobar desde su raíz con:

```sh
sha256sum -c test/audio-historia.sha256
```

| Recurso | SHA-256 del archivo WAV completo |
| --- | --- |
| `01-aquella-noche.wav` | `8681fa5dc9236259f06b488ca2e3f32c0a36f289e23bcf39ef8e71cfbaccd652` |
| `02-respuestas.wav` | `4d4428bf69e7e669a16df912fcfd0b1c5de77edd2f24312545713aa4db8621c3` |
| `03-armero.wav` | `5b1cf3c0bd65610bb5b0760f27fd97700bb5002a84a6ee58c1cfada2c9c0f04e` |
| `04-netrunner.wav` | `b8f70ae9935619a10cebb57519876c4a18425f630652c0ff7083297b1db8d2ce` |
| `05-karma.wav` | `87ffaf6839fc8d798ab5602d64726e29f0dbc4010075bd9f8541b02ef89b9407` |
| `06-epilogo.wav` | `2b90c2fe77d1961fb42e508f5fa24881ca03e9a3837f8d86420157fd8c598447` |

## Identificación de los originales

Estas sumas permiten identificar los seis MP3 suministrados. Los archivos de
entrada se conservaron sin modificaciones durante la conversión.

| Original | SHA-256 |
| --- | --- |
| `Phanteon-acto 1.mp3` | `2769f2ea1473a6df619ea1d98509bf4ed3bb788d0180d7687d8ec9fcd450e267` |
| `Phanteon-acto 2.mp3` | `e270ffcb2fa706b9e0215aee5bbfbc88c7510210ab678f81704194f691bb11b2` |
| `Phanteon-acto 3.mp3` | `b67eb32262b8c4b93bba588d1abf708f176273ac8b0ba6f5a62ec840e968f3bd` |
| `Phanteon-acto 4.mp3` | `343789a77d8ac6d7c6e99ff9a00cee810346666a290ee5217d2a88d1ae860956` |
| `Phanteon-acto 5.mp3` | `c999f73c0cb0676aa4939cf2ef0763e28280045f152e6c79a4d0dc0d8baf2da0` |
| `Phanteon-acto 6.mp3` | `dc730c12884d7d9ed6679a3c490908ad98e6526358591ebc98684e60c7b6de61` |
