package it.unibo.scafi.context.xc

import it.unibo.scafi.context.AggregateContext
import it.unibo.scafi.context.common.BranchingContext
import it.unibo.scafi.language.xc.{ ExchangeLanguage, FieldBasedSharedData }
import it.unibo.scafi.language.xc.calculus.ExchangeCalculus
import it.unibo.scafi.message.{ CodableFromTo, Import, InboundMessage, OutboundMessage, ValueTree }
import it.unibo.scafi.runtime.network.NetworkManager
import it.unibo.scafi.utils.AlignmentManager
import it.unibo.scafi.message.Codables.forBooleansInBinaryFormat

/**
 * @tparam ID
 *   the type of the device identifier.
 */
trait ExchangeAggregateContext[ID](
    override val localId: ID,
    override val importFromInboundMessages: Import[ID],
    override val selfMessagesFromPreviousRound: ValueTree,
) extends AggregateContext,
      BranchingContext,
      ExchangeLanguage,
      ExchangeCalculus,
      FieldBasedSharedData,
      InboundMessage,
      OutboundMessage,
      AlignmentManager:
  override type DeviceId = ID

  override def xc[Format, Value: CodableFromTo[Format]](init: SharedData[Value])(
      f: SharedData[Value] => (SharedData[Value], SharedData[Value]),
  ): SharedData[Value] =
    alignmentScope("exchange"): () =>
      val field = Field(init(localId), alignedDevices.toSet, alignedMessages)
      val (ret, send) = f(field)
      writeValue(send.default, send.alignedValues)
      ret

  override protected def scopedXc[Format, Value: CodableFromTo[Format]](scope: (Boolean, Set[DeviceId]))(
      init: SharedData[Value],
  )(f: SharedData[Value] => (SharedData[Value], SharedData[Value])): SharedData[Value] =
    val (myCnd, scopeDevices) = scope
    val conditionSlot = currentCounter
    advanceCounter
    val valueSlot = currentCounter
    advanceCounter
    writeValueAt(conditionSlot)(myCnd)
    val neighborConditions = messagesAt[Array[Byte], Boolean](conditionSlot) // the conditions evaluated from neighbors
    val neighborValues = messagesAt[Format, Value](valueSlot).filter: (deviceId, _) => // domain restriction
      scopeDevices.contains(deviceId) && neighborConditions.get(deviceId).contains(myCnd)
    val selfValue =
      if selfMessageAt[Array[Byte], Boolean](conditionSlot).contains(myCnd)
      then selfMessageAt(valueSlot).map(localId -> _)
      else None
    val alignedMessages = neighborValues ++ selfValue
    val field = Field(init(localId), alignedMessages.keySet + localId, alignedMessages)
    val (ret, send) = f(field)
    writeValueAt(valueSlot)(send.default, send.alignedValues)
    ret

  override def align[T](token: String)(body: () => T): T = alignmentScope(token)(body)
end ExchangeAggregateContext

object ExchangeAggregateContext:
  def exchangeContextFactory[ID, Network <: NetworkManager { type DeviceId = ID }](
      network: Network,
      selfMessagesFromPreviousRound: ValueTree,
  ): ExchangeAggregateContext[ID] =
    new ExchangeAggregateContext[ID](network.localId, network.receive, selfMessagesFromPreviousRound) {}
