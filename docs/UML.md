# UML de los componentes implementados

Estos diagramas representan la ampliación real del código. El recorrido de historia sigue siendo lineal y conserva sus paneles y recursos. Las asociaciones indican colaboración; no atribuyen una relación de composición donde los objetos se reciben desde fuera.

## Presentación de la versión 1.3.0

| Clase | Responsabilidad |
| --- | --- |
| `PanelMenuPrincipal` | Dibuja las tarjetas del menú y entrega el índice elegido al controlador. |
| `MenuPrincipal` | Abre Historia, Batalla, Configuración, Escenarios o Logros; conserva las rutas del juego. |
| `TemaJuego` | Centraliza colores, fuentes y estilos de controles Swing. No contiene reglas de combate. |
| `PanelBatalla` | Presenta personajes, animaciones, acciones, avisos de logros y acceso a la cinemática final. |
| `ModoBatalla` | Prepara participantes y resultado, conserva la opción de cinemática y entrega los nuevos logros a la vista. |
| `PanelLogros` | Consulta el progreso real y presenta logros, historial e importación/exportación. |
| `EscenaHistoria` | Relaciona una viñeta con su narración o declara el fondo negro final. |
| `PanelHistoria` | Coordina seis escenas, navegación manual, repetición y avance por fin natural del audio. |
| `MusicaBatalla` | Mantiene una pista en bucle durante la vida de la ventana de combate. |
| `CatalogoMusica` | Asigna una de las tres canciones a cada escenario. |
| `ReproductorAudio` | Contrato inyectable de reproducción, cancelación y cierre. |
| `ReproductorJavaSound` | Decodifica WAV, aplica volumen y libera el dispositivo fuera del hilo de Swing. |

La presentación depende del modelo existente. Los cambios visuales no modifican
`Combate`, `Personaje`, sus subclases ni las reglas Scala.

## Combate y estrategia del enemigo

```mermaid
classDiagram
direction TB
class Personaje {
  <<abstract>>
  #String nombre
  #int vida
  #int ataque
  #int defensa
  +atacar(Personaje)
  +ejecutarAtaque(Personaje, boolean) int
  +recibirDanio(int)
  +recuperarVida(int, int) int
}
class Jugador
class Enemigo {
  -EstrategiaEnemiga ia
  +seleccionarAccion(Personaje)
  +ejecutarAtaque(Personaje, boolean) int
}
class EstrategiaEnemiga {
  <<interface>>
  +seleccionarAccion(Personaje, Personaje)
}
class InteligenciaArtificial {
  +analizarSituacion(Personaje, Personaje)
  +seleccionarAccion(Personaje, Personaje)
}
class Combate {
  -String idBatalla
  -int turno
  +comenzarTurno() boolean
  +puedeRealizar(Accion) boolean
  +atacarJugador(boolean) int
  +defenderJugador() boolean
  +curarJugador() int
  +contraatacar() int
  +verificarGanador() Personaje
  +reiniciarCombate()
}
class PanelBatalla
Personaje <|-- Jugador
Personaje <|-- Enemigo
EstrategiaEnemiga <|.. InteligenciaArtificial
Enemigo --> EstrategiaEnemiga : consulta
Combate --> "2" Personaje : participantes
PanelBatalla --> Combate : acciones y estado
```

## Logros y adaptación entre Java y Scala

```mermaid
classDiagram
direction TB
class ModoBatalla
class ProgresoJuego {
  +registrarBatalla(ResultadoBatalla)
  +listarLogros()
  +historial()
  +exportar(Path)
  +importar(Path)
}
class SistemaLogros {
  +catalogo()
  +verificarLogros(ResultadoBatalla, int, List)
}
class MotorLogros {
  <<interface>>
  +evaluar(ResultadoBatalla, int)
  +descripcion() String
}
class AdaptadorScalaLogros
class ReglasLogrosScala {
  +evaluar(boolean, String, int, int, int, int) String[]
}
class CargadorComponentes {
  +crear(String, Class) T
}
ModoBatalla --> ProgresoJuego : resultado final
ProgresoJuego --> SistemaLogros : evalua
SistemaLogros --> MotorLogros : contrato
MotorLogros <|.. AdaptadorScalaLogros
AdaptadorScalaLogros ..> ReglasLogrosScala : invoca por Reflection
ProgresoJuego ..> CargadorComponentes : proveedor configurado
CargadorComponentes ..> MotorLogros : valida el tipo
```

## Persistencia y genéricos

```mermaid
classDiagram
direction TB
class EntidadPersistente {
  <<interface>>
  +id() String
}
class ResultadoBatalla {
  <<record>>
}
class Logro {
  <<record>>
  +desbloquear(long) Logro
}
class Repositorio~T~ {
  <<interface>>
  +buscar(String)
  +listar()
  +guardar(T)
  +eliminar(String) boolean
}
class RepositorioJdbc~T~ {
  <<abstract>>
}
class RepositorioResultadosJdbc
class RepositorioLogrosJdbc
EntidadPersistente <|.. ResultadoBatalla
EntidadPersistente <|.. Logro
Repositorio~T~ <|.. RepositorioJdbc~T~
RepositorioJdbc~T~ <|-- RepositorioResultadosJdbc
RepositorioJdbc~T~ <|-- RepositorioLogrosJdbc
RepositorioResultadosJdbc --> ResultadoBatalla : convierte filas
RepositorioLogrosJdbc --> Logro : convierte filas
```

El parámetro de tipo tiene el límite `T extends EntidadPersistente`. `BaseDatos` proporciona conexiones JDBC. `ProgresoJuego` coordina repositorios y transacciones, y `SistemaGuardado` se ocupa de la copia serializada del progreso.

## Recorrido de un turno y un resultado

1. El botón solicita una acción a `PanelBatalla`.
2. `Combate.puedeRealizar` verifica el estado y los enfriamientos.
3. La animación avanza; en el impacto se aplica la acción al modelo.
4. Si el rival vive, su estrategia permite el contraataque clásico.
5. El modelo termina el turno y la vista actualiza las barras.
6. Al finalizar la batalla, `ModoBatalla` entrega un `ResultadoBatalla` a `ProgresoJuego`.
7. El motor Scala calcula los logros mediante el adaptador; la transacción JDBC guarda resultado y desbloqueos.
8. `ModoBatalla` recibe los logros nuevos y `PanelBatalla` muestra el aviso del resultado.
9. `PanelLogros` consulta el progreso guardado para mostrar logros e historial desde el menú o el combate.
