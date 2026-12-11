package it.unibo.scafi.alignment

import it.unibo.scafi.alignment.ScopedBuildingBlocks.{ runSimulation, scopedSeen, Lang }
import it.unibo.scafi.language.xc.syntax.Domain.{ partition, Scope }
import it.unibo.scafi.libraries.All.*

object NestedPartition:
  def nestedPartition(using Lang, Scope): List[String] =
    partition(localId < 2) {
      scopedSeen("A")
    } {
      scopedSeen("B")
      scopedSeen("C")
    }
    scopedSeen("D")

  @main def runNestedPartition(): Unit = runSimulation("nested-partition.yml")
