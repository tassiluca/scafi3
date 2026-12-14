package it.unibo.scafi

import it.unibo.alchemist.boundary.LoadAlchemist
import it.unibo.scafi.ScopedBuildingBlocks.scopedEvolve
import it.unibo.scafi.alchemist.device.sensors.AlchemistEnvironmentVariables
import it.unibo.scafi.alchemist.device.sensors.AlchemistEnvironmentVariables.get as sensor
import it.unibo.scafi.language.AggregateFoundation
import it.unibo.scafi.language.common.syntax.BranchingSyntax
import it.unibo.scafi.language.fc.syntax.FieldCalculusSyntax
import it.unibo.scafi.language.xc.FieldBasedSharedData
import it.unibo.scafi.language.xc.syntax.Domain.{partition, Scope}
import it.unibo.scafi.language.xc.syntax.ExchangeSyntax
import it.unibo.scafi.libraries.All
import it.unibo.scafi.libraries.All.*
import it.unibo.scafi.libraries.All.given
import it.unibo.scafi.message.Codables.forInMemoryCommunications
import it.unibo.scafi.sensors.DistanceSensor

object Gradient:
  private type Lang = AggregateFoundation { type DeviceId = Int } & FieldBasedSharedData & FieldCalculusSyntax &
    BranchingSyntax & ExchangeSyntax & DistanceSensor[Double] & AlchemistEnvironmentVariables

  def gradientWithObstacle(using Lang, Scope): Double =
    val isObstacle = sensor[Boolean]("obstacle")
    partition(isObstacle) { countNeighbors } { gradient }
//  Desugared:
//    given Scope = summon[Scope].updated(isObstacle)
//    val neighborsCount = countNeighbors
//    val distance = gradient
//    if isObstacle then neighborsCount else distance

  def countNeighbors(using Lang, Scope): Double =
    scopedEvolve(Double.MaxValue)(prev => scopedExchange(1)(v => returning(v.sum) send 1).onlySelf)

  def gradient(using Lang, Scope): Double =
    scopedEvolve(Double.MaxValue): prev =>
      mux(sensor[Boolean]("source"))(0.0):
        scopedExchange(prev)(n => returning(n.withoutSelf.min + 1.0) send prev).onlySelf

    // Equivalent formulation using branch:
    // ```
    //    branch(isNotObstacle) {
    //      evolve(Double.MaxValue): prev =>
    //        mux(sensor[Boolean]("source"))(0.0):
    //          val nvalues = neighborValues(prev)
    //          nvalues.withoutSelf.min + 1.0
    //    } {
    //      evolve(1)(prev => neighborValues(1).sum)
    //    }
    // ```

  @main
  def run(): Unit =
    val simulationFile = getClass.getResource("/it/unibo/scafi/gradient.yml")
    val loader = LoadAlchemist.from(simulationFile)
    val simulation = loader.getDefault[Any, Nothing]()
    simulation.run()
end Gradient
