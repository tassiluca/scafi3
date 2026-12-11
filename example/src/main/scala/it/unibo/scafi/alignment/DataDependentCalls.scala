package it.unibo.scafi.alignment

import it.unibo.scafi.alignment.ScopedBuildingBlocks.{ runSimulation, seen, Lang }
import it.unibo.scafi.language.xc.syntax.Domain.Scope
import it.unibo.scafi.libraries.All.*

object DataDependentCalls:
  def dataDependentCalls(using Lang, Scope): List[String] =
    if localId == 1 then
      val _ = seen("extra")
    seen("main")

  @main def runDataDependentCalls(): Unit = runSimulation("data-dependent-calls.yml")
