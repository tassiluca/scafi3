package it.unibo.scafi

import it.unibo.alchemist.boundary.LoadAlchemist
import it.unibo.scafi.alchemist.device.sensors.AlchemistEnvironmentVariables
import it.unibo.scafi.alchemist.device.sensors.AlchemistEnvironmentVariables.get as sensor
import it.unibo.scafi.language.AggregateFoundation
import it.unibo.scafi.language.common.syntax.BranchingSyntax
import it.unibo.scafi.language.fc.syntax.FieldCalculusSyntax
import it.unibo.scafi.language.xc.FieldBasedSharedData
import it.unibo.scafi.language.xc.syntax.Domain.{Scope, partition}
import it.unibo.scafi.language.xc.syntax.{Domain, ExchangeSyntax}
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
    // val neighbor = countNeighbors(using l, Domain.scope(isObstacle))
    // val distance = gradient(using l, Domain.scope(isObstacle))
    // if isObstacle then neighborsCount

  def countNeighbors(using Lang, Scope): Double =
    evolve(Double.MaxValue)(prev => scopedExchange(1)(v => returning(v.sum) send 1).onlySelf)

  def gradient(using Lang, Scope): Double =
    evolve(Double.MaxValue): prev =>
      mux(sensor[Boolean]("source"))(0.0):
        scopedExchange(prev)(n => returning(n.withoutSelf.min + 1.0) send prev).onlySelf

  // this is just syntactic sugar over
    // ```
    // given s: Scope = isObstacle
    //
    // val neighborCounts = evolve(MaxValue)(prev => scopedExchange(1)(v => returning(v.sum) send 1)(using s).onlySelf)
    //                                                                                              ^^^^^^^^^
    // val gradient =
    //   evolve(Double.MaxValue): prev =>
    //     mux(sensor[Boolean]("source"))(0.0):
    //       scopedExchange(prev)(n => returning(n.withoutSelf.min + 1.0) send prev)(using s).onlySelf
    //                                                                              ^^^^^^^^^
    // if s then neighborCounts else gradient
    // ```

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
