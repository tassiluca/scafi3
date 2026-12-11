package it.unibo.scafi.alignment

import it.unibo.alchemist.boundary.LoadAlchemist
import it.unibo.scafi.alchemist.device.sensors.AlchemistEnvironmentVariables
import it.unibo.scafi.language.AggregateFoundation
import it.unibo.scafi.language.common.syntax.BranchingSyntax
import it.unibo.scafi.language.fc.syntax.FieldCalculusSyntax
import it.unibo.scafi.language.xc.FieldBasedSharedData
import it.unibo.scafi.language.xc.syntax.Domain.Scope
import it.unibo.scafi.language.xc.syntax.ExchangeSyntax
import it.unibo.scafi.libraries.All.*
import it.unibo.scafi.libraries.All.given
import it.unibo.scafi.message.Codables
import it.unibo.scafi.message.Codables.forInMemoryCommunications
import it.unibo.scafi.sensors.DistanceSensor

object ScopedBuildingBlocks:
  type Lang = AggregateFoundation { type DeviceId = Int } & FieldBasedSharedData & FieldCalculusSyntax &
    BranchingSyntax & ExchangeSyntax & DistanceSensor[Double] & AlchemistEnvironmentVariables

  def scopedSeen(tag: String)(using Lang, Scope): List[String] =
    val mine = s"$tag@$localId"
    scopedExchange(mine)(n => returning(n) send mine).withoutSelf.toList.sorted

  def seen(tag: String)(using Lang): List[String] =
    val mine = s"$tag@$localId"
    exchange(mine)(n => returning(n) send mine).withoutSelf.toList.sorted

  def round(using Lang, Scope): Int = scopedEvolve(0)(_ + 1)

  def scopedEvolve[V](initial: V)(evolution: V => V)(using Lang, Scope) : V =
    scopedExchange(None)(nones =>
      val previousValue = nones(localId).getOrElse(initial)
      nones.set(localId, Some(evolution(previousValue))),
    )(localId).get

  def scopedNValues[V](expr: V)(using lang: Lang, s: Scope): lang.SharedData[V] =
    scopedExchange(expr)(nv => returning(nv) send expr)

  def runSimulation(yml: String): Unit =
    val simulationFile = getClass.getResource(s"/it/unibo/scafi/alignment/$yml")
    val loader = LoadAlchemist.from(simulationFile)
    val simulation = loader.getDefault[Any, Nothing]()
    simulation.run()
end ScopedBuildingBlocks
