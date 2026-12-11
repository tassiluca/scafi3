package it.unibo.scafi.alignment

import it.unibo.scafi.alignment.ScopedBuildingBlocks.{ runSimulation, scopedSeen, Lang }
import it.unibo.scafi.language.xc.syntax.Domain.{ partition, Scope }
import it.unibo.scafi.libraries.All.*

/**
 * Bug 2 — nested partitions. The identity of a domain is only the *innermost* boolean (plus the call position), and
 * `partition` never narrows the scope's devices. Devices 1 (outer = true) and 2 (outer = false) both have inner = true,
 * so they align although they live in different outer branches.
 *
 * Expected:
 * {{{
 *   0 -> [A@1]   1 -> [A@0]   2 -> [B@3]   3 -> [B@2]
 * }}}
 * Predicted with the current implementation:
 * {{{
 *   0 -> [A@1]   1 -> [A@0, B@2]   2 -> [A@1, B@3]   3 -> [B@2]
 * }}}
 */
object NestedPartition:
  def nestedPartition(using Lang, Scope): List[String] =
    partition(localId < 2) {
      partition(true)(scopedSeen("A"))(scopedSeen("A-unreachable"))
    } {
      partition(true)(scopedSeen("B"))(scopedSeen("B-unreachable"))
    }

  @main def runNestedPartition(): Unit = runSimulation("nested-partition.yml")
