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
  type Lang = AggregateFoundation { type DeviceId = Int } & FieldBasedSharedData & FieldCalculusSyntax &
    ExchangeSyntax & BranchingSyntax & AlchemistEnvironmentVariables

  // Sensors

  def isSource(using AlchemistEnvironmentVariables): Boolean = sensor[Boolean]("source")

  def isTarget(using AlchemistEnvironmentVariables): Boolean = sensor[Boolean]("target")

  def isObstacle(using AlchemistEnvironmentVariables): Boolean = sensor[Boolean]("obstacle")

  // Programs

  def gradientWithObstacles(using Lang): Double = partition(isObstacle)(neighborsCount)(gradient)

  def channelWithObstacles(using Lang) = partition(isObstacle)(-1)(channel)

  def channel(using Aggregate): Boolean =
    distanceTo(isTarget) + distanceTo(isSource) <= distanceBetween(isSource, isTarget) + 1

  def neighborsCount(using Aggregate): Double =
    exchange(1)(nv => returning(nfold[Int, Int](0)(_ + _)(nv)) send 1).onlySelf

  def gradient(using Aggregate) =
    evolve(Double.PositiveInfinity): prev =>
      mux(isSource)(0.0):
        exchange(prev)(nv => returning(nfold(Double.MaxValue)(math.min)(nv) + 1.0) send prev).onlySelf

  // Building blocks

  def distanceTo(using Aggregate)(source: Boolean) =
    G(source, initial = 0.0, acc = _ + 1.0, metric = neighborValues(1))

  def distanceBetween(using Aggregate)(source: Boolean, target: Boolean) =
    broadcast(source, distanceTo(target))

  def broadcast[V](using Aggregate)(source: Boolean, value: V) =
    G(source, initial = value, acc = identity, metric = neighborValues(1))

  def G[V](using lang: Aggregate)(source: Boolean, initial: V, acc: V => V, metric: => lang.SharedData[Double]) =
    evolve((Double.PositiveInfinity, initial)): prev =>
      mux(source)((0.0, initial)):
        exchange(prev): nv =>
          val nValuesWithDistances = nv.map2(metric):
            case ((nDist, nValue), nMetric) => (nDist + nMetric, nValue)
          val (minDist, valueAtMinDist) = nfold(base = (Double.PositiveInfinity, initial))(
            f = (acc, v: (Double, V)) => if v._1 < acc._1 then v else acc,
          )(nValuesWithDistances)
          returning((minDist, acc(valueAtMinDist))) send prev
        .onlySelf
    ._2

  // Constructs

  final class Aggregate(using val lang: Lang)(val scope: lang.SharedData[List[Boolean]]):
    export lang.SharedData

  def partition[T](using lang: Aggregate)(condition: Boolean)(th: Aggregate ?=> T)(el: Aggregate ?=> T): T =
    given Aggregate = Aggregate(lang.scope.map2(neighborValues(condition))(_ :+ _))
    val thRes = th
    val elRes = el
    if condition then thRes else elRes

  def nfold[A, B](using lang: Aggregate)(base: A)(f: (A, B) => A)(data: lang.SharedData[B]): A =
    val alignedData = data.map2(lang.scope):
      case (b, cnd) => when(cnd == lang.scope.onlySelf)(b)
    alignedData.foldLeft(base):
      case (acc, Some(b)) => f(acc, b)
      case (acc, None) => acc

  // Utils + mains

  inline given aggregateLang(using agg: Aggregate): agg.lang.type = agg.lang
  inline given rootAggregate(using lang: Lang): Aggregate = Aggregate(Nil)

  def runSimulation(projectPath: String): Unit =
    val simulationFile = getClass.getResource(projectPath)
    val loader = LoadAlchemist.from(simulationFile)
    val simulation = loader.getDefault[Any, Nothing]()
    simulation.run()

  @main
  def runChannel(): Unit = runSimulation("/it/unibo/scafi/channel.yml")

  @main
  def runGradient(): Unit = runSimulation("/it/unibo/scafi/gradient.yml")
end BranchingTests
