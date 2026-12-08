package battlelegends.scala

/** Reglas puras. No acceden a Swing, JDBC ni clases Java del juego. */
final class ReglasLogrosScala {
  def evaluar(victoria: Boolean, dificultad: String, victoriasPrevias: Int,
              defensas: Int, habilidades: Int, curaciones: Int): Array[String] = {
    require(victoriasPrevias >= 0 && defensas >= 0 && habilidades >= 0 && curaciones >= 0,
      "Los contadores de la batalla deben ser no negativos")

    val condiciones: Vector[(String, Boolean)] = Vector(
      "primera_batalla" -> true,
      "primera_victoria" -> victoria,
      "tres_victorias" -> (victoria && victoriasPrevias + 1 >= 3),
      "victoria_dificil" -> (victoria && "Difícil" == dificultad),
      "defensor" -> (defensas > 0),
      "habilidad_especial" -> (habilidades > 0),
      "recuperacion" -> (curaciones > 0)
    )
    condiciones.filter { case (_, cumplida) => cumplida }
      .map { case (id, _) => id }.toArray
  }
}
