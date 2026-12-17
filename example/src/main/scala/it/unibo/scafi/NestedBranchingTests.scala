package it.unibo.scafi

import it.unibo.alchemist.boundary.LoadAlchemist
import it.unibo.scafi.alchemist.device.sensors.AlchemistEnvironmentVariables
import it.unibo.scafi.alchemist.device.sensors.AlchemistEnvironmentVariables.{ get as sensor, set as publish }
import it.unibo.scafi.language.AggregateFoundation
import it.unibo.scafi.language.common.syntax.BranchingSyntax
import it.unibo.scafi.language.fc.syntax.FieldCalculusSyntax
import it.unibo.scafi.language.xc.FieldBasedSharedData
import it.unibo.scafi.language.xc.syntax.{ ExchangeSyntax, ReturnSending }
import it.unibo.scafi.libraries.All.*
import it.unibo.scafi.message.Codables.given
import BranchingTests.{ partition, nfold }

object NestedBranchingTests:
  private type Lang = AggregateFoundation { type DeviceId = Int } & FieldBasedSharedData & FieldCalculusSyntax &
    ExchangeSyntax & BranchingSyntax & AlchemistEnvironmentVariables

  def regionA(using AlchemistEnvironmentVariables): Boolean = sensor[Boolean]("regionA")

  def regionB(using AlchemistEnvironmentVariables): Boolean = sensor[Boolean]("regionB")

  def source(using AlchemistEnvironmentVariables): Boolean = sensor[Boolean]("source")

  def nestedBranches(using lang: Lang): Double =
    val reference = withBranches
    val flat = withoutBranch
    publish("reference", reference)
    publish("wrong", flat != reference)
    publish("count", flat)
    flat

  def withBranches(using lang: Lang): Double =
    given lang.SharedData[List[Boolean]] = List(true)
    branch(regionA)(branch(regionB)(neighborsCount )(neighborsCount))(neighborsCount)

  def withoutBranch(using Lang): Double =
    partition(regionA)(partition(regionB)(neighborsCount)(neighborsCount))(neighborsCount)

  def neighborsCount(using lang: Lang, mask: lang.SharedData[List[Boolean]]): Double =
    exchange(0.0)(nv => returning(nfold(0.0)((acc, _) => acc + 1.0)(nv)) send 1.0).onlySelf

  @main
  def runNestedBranches(): Unit =
    val simulationFile = getClass.getResource("/it/unibo/scafi/nested-branches.yml")
    val loader = LoadAlchemist.from(simulationFile)
    val simulation = loader.getDefault[Any, Nothing]()
    simulation.run()
end NestedBranchingTests
