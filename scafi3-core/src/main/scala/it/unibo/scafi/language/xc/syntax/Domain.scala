package it.unibo.scafi.language.xc.syntax

object Domain:

  opaque type Scope = DomainScope

  case class DomainScope(condition: Boolean, alignedDevices: Set[Int]) // todo: here Int for DeviceId

  def scope(cnd: Boolean, devices: Set[Int]): Scope = DomainScope(cnd, devices)

//  def where[T](cond: Boolean)(body: Scope ?=> T): T = body(using cond)

  def partition[T](cond: Boolean)(th: Scope ?=> T)(el: Scope ?=> T)(using oldScope: Scope): T =
    val newScope = scope(cond && oldScope.condition, oldScope.alignedDevices)
    val thRes = th(using newScope)
    val elRes = el(using newScope)
    if cond then thRes else elRes

  extension (scope: Scope) inline private[xc] def raw: (Boolean, Set[Int]) = (scope.condition, scope.alignedDevices)
