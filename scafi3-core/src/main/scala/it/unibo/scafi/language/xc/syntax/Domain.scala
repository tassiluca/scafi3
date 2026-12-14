package it.unibo.scafi.language.xc.syntax

object Domain:

  opaque type Scope = DomainScope

  case class DomainScope(var path: Seq[String], var invocationCount: Int):
    def advanceInvocationCount(): Unit = invocationCount += 1
    def updated(cnd: Boolean): DomainScope = DomainScope(this.path.appended(cnd.toString), this.invocationCount)

  def groundScope: Scope = DomainScope(Seq.empty, 0)

  def partition[T](cond: Boolean)(th: Scope ?=> T)(el: Scope ?=> T)(using scope: Scope): T =
    val newScope = scope.updated(cond)
    // val thRes = th(using newScope)
    // val elRes = el(using newScope)
    if cond then th(using newScope) else el(using newScope)

  extension (scope: Scope) inline private[xc] def raw: DomainScope = scope

  // just to showcase syntactic sugar
  extension (scope: Scope) def updated(cnd: Boolean): Scope = scope.updated(cnd)
end Domain
