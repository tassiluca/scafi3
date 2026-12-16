package it.unibo.scafi

import it.unibo.alchemist.boundary.LoadAlchemist
import it.unibo.scafi.alchemist.device.sensors.AlchemistEnvironmentVariables
import it.unibo.scafi.alchemist.device.sensors.AlchemistEnvironmentVariables.get as sensor
import it.unibo.scafi.language.AggregateFoundation
import it.unibo.scafi.language.fc.syntax.FieldCalculusSyntax
import it.unibo.scafi.libraries.All.*
import it.unibo.scafi.message.Codables.given
import it.unibo.scafi.language.common.syntax.BranchingSyntax
import it.unibo.scafi.language.xc.syntax.{ ExchangeSyntax, ReturnSending }
import it.unibo.scafi.language.xc.FieldBasedSharedData
import cats.syntax.all.*
import Option.when

object BranchingTests:
  private type Lang = AggregateFoundation { type DeviceId = Int } & FieldBasedSharedData & FieldCalculusSyntax &
    ExchangeSyntax & BranchingSyntax & AlchemistEnvironmentVariables

  def isSource(using AlchemistEnvironmentVariables): Boolean = sensor[Boolean]("source")

  def isTarget(using AlchemistEnvironmentVariables): Boolean = sensor[Boolean]("target")

  def isObstacle(using AlchemistEnvironmentVariables): Boolean = sensor[Boolean]("obstacle")

  def gradientWithObstacles(using lang: Lang): Double =
    val neighborsObstacles = neighborValues(isObstacle)
    val grad = gradient(using lang, neighborsObstacles)
    val count = neighborsCount(using lang, neighborsObstacles)
    if isObstacle then count else grad

  def channelWithObstacles(using lang: Lang) =
    val neighborsObstacles = neighborValues(isObstacle)
    if isObstacle then -1 else channel(using lang, neighborsObstacles)

  def channel(using l: Lang, m: l.SharedData[Boolean]) =
    distanceTo(isTarget) + distanceTo(isSource) <= distanceBetween(isSource, isTarget) + 1

  def neighborsCount(using lang: Lang, mask: lang.SharedData[Boolean]): Double =
    exchange(1)(nv => returning(nfold[Int, Int](0)(_ + _)(nv)) send 1).onlySelf

  def gradient(using lang: Lang, mask: lang.SharedData[Boolean]) =
    evolve(Double.PositiveInfinity): prev =>
      mux(isSource)(0.0):
        exchange(prev)(nv => returning(nfold(Double.MaxValue)(math.min)(nv) + 1.0) send prev).onlySelf

  def distanceTo(using lang: Lang, mask: lang.SharedData[Boolean])(source: Boolean) =
    G(source, initial = 0.0, acc = _ + 1.0, metric = neighborValues(1))

  def distanceBetween(using lang: Lang, mask: lang.SharedData[Boolean])(source: Boolean, target: Boolean) =
    broadcast(source, distanceTo(target))

  def broadcast[V](using lang: Lang, mask: lang.SharedData[Boolean])(source: Boolean, value: V) =
    G(source, initial = value, acc = identity, metric = neighborValues(1))

  def G[Value](using
      lang: Lang,
      mask: lang.SharedData[Boolean],
  )(source: Boolean, initial: Value, acc: Value => Value, metric: => lang.SharedData[Double]) =
    evolve((Double.PositiveInfinity, initial)): prev =>
      mux(source)((0.0, initial)):
        exchange(prev): nv =>
          val nValuesWithDistances = nv.map2(metric):
            case ((nDist, nValue), nMetric) => (nDist + nMetric, nValue)
          val (minDist, valueAtMinDist) = nfold(base = (Double.PositiveInfinity, initial))(
            f = (acc, v: (Double, Value)) => if v._1 < acc._1 then v else acc,
          )(nValuesWithDistances)
          returning((minDist, acc(valueAtMinDist))) send prev
        .onlySelf
    ._2

  def nfold[A, B](using
      lang: Lang,
      mask: lang.SharedData[Boolean],
  )(base: A)(f: (A, B) => A)(data: lang.SharedData[B]): A =
    val alignedData = data.map2(mask):
      case (b, cnd) => when(cnd == mask.onlySelf)(b)
    alignedData.foldLeft(base):
      case (acc, Some(b)) => f(acc, b)
      case (acc, None) => acc

  @main
  def runChannel(): Unit =
    val simulationFile = getClass.getResource("/it/unibo/scafi/channel.yml")
    val loader = LoadAlchemist.from(simulationFile)
    val simulation = loader.getDefault[Any, Nothing]()
    simulation.run()

  @main
  def runGradient(): Unit =
    val simulationFile = getClass.getResource("/it/unibo/scafi/gradient.yml")
    val loader = LoadAlchemist.from(simulationFile)
    val simulation = loader.getDefault[Any, Nothing]()
    simulation.run()
end BranchingTests
