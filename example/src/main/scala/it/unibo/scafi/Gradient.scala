package it.unibo.scafi

import it.unibo.alchemist.boundary.LoadAlchemist
import it.unibo.scafi.alchemist.device.sensors.AlchemistEnvironmentVariables
import it.unibo.scafi.alchemist.device.sensors.AlchemistEnvironmentVariables.get as sensor
import it.unibo.scafi.language.AggregateFoundation
import it.unibo.scafi.language.fc.syntax.FieldCalculusSyntax
import it.unibo.scafi.language.xc.FieldBasedSharedData
import it.unibo.scafi.language.xc.syntax.{ExchangeSyntax, ReturnSending}
import it.unibo.scafi.libraries.All
import it.unibo.scafi.libraries.All.*
import it.unibo.scafi.libraries.All.given
import it.unibo.scafi.sensors.DistanceSensor
import it.unibo.scafi.sensors.DistanceSensor.senseDistance
import it.unibo.scafi.message.Codables.forInMemoryCommunications

object Gradient:
  private type Lang = AggregateFoundation { type DeviceId = Int } & FieldBasedSharedData &
    FieldCalculusSyntax & ExchangeSyntax & DistanceSensor[Double] &
    AlchemistEnvironmentVariables

  def gradientWithObstacle(using lang: Lang): Double = {
    val isNotObstacle = !sensor[Boolean]("obstacle")
    gradient(where = isNotObstacle)
  }

  def gradient(using lang: Lang)(where: Boolean): Double =
    evolve(Double.MaxValue): prev =>
      mux(sensor[Boolean]("source"))(0.0):
        scopedExchange(prev)(nvalues => returning(nvalues.withoutSelf.min + 1.0) send prev)(using where).onlySelf

  @main
  def run(): Unit =
    val simulationFile = getClass.getResource("/it/unibo/scafi/gradient.yml")
    val loader = LoadAlchemist.from(simulationFile)
    val simulation = loader.getDefault[Any, Nothing]()
    simulation.run()
