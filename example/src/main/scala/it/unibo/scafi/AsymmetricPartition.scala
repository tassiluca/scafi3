package it.unibo.scafi

import it.unibo.scafi.ScopedBuildingBlocks.{ runSimulation, scopedSeen, seen, Lang }
import it.unibo.scafi.language.xc.syntax.Domain.{ partition, Scope }
import it.unibo.scafi.libraries.All.*

/**
 * Expected (`after` is outside the partition, everyone should see everyone):
 * {{{
 *   0 -> [after@1]   1 -> [after@0, after@2]   2 -> [after@1, after@3]   3 -> [after@2]
 * }}}
 * Predicted with the current implementation:
 * {{{
 *   0 -> [after@1]   1 -> [after@0]            2 -> [after@3, then2@1]   3 -> [after@2]
 * }}}
 */
object AsymmetricPartition:
  def asymmetricPartition(using Lang, Scope): List[String] =
    partition(localId < 2) {
      println(s"[$localId--then branch] Scope is: ${summon[Scope]}")
      scopedSeen("then") // 0 - 1
      scopedSeen("then2") // 2 - 3
    } {
      println(s"[$localId--else branch] Scope is ${summon[Scope]}")
      scopedSeen("else") // 0 - 1
    }
    println(s"[$localId--main] Scope is ${summon[Scope]}")
    scopedSeen("after") // then <-> 4-5; else <-> 2,3

  @main def runAsymmetricPartition(): Unit = runSimulation("asymmetric-partition.yml")
