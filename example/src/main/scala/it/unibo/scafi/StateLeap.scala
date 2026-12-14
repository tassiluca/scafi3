package it.unibo.scafi

import it.unibo.scafi.alignment.ScopedBuildingBlocks.{ round, runSimulation, scopedEvolve, Lang }
import it.unibo.scafi.language.xc.syntax.Domain.{ partition, Scope }

/*
 * Expected: 1, 2, 3, 4, 5, ..., 50, 1001, 1002, ...
 */
object StateLeap:
  def stateLeap(using Lang, Scope): Int =
    partition(round <= 50) {
      scopedEvolve(0)(_ + 1)
    } {
      scopedEvolve(1_000)(_ + 1)
    }

  @main def runStateLeap(): Unit = runSimulation("state-leap.yml")
