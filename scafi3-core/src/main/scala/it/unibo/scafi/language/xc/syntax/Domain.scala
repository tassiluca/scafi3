package it.unibo.scafi.language.xc.syntax

object Domain:

  opaque type Scope = DomainScope

  case class DomainScope(condition: List[Boolean])

  def scope(condition: Boolean): Scope = DomainScope(condition :: Nil)
  def scope(conditions: List[Boolean]): Scope = DomainScope(conditions)

  // this should not exist, but added just for explaining...
  extension (s: Scope) def +(cnd: Boolean): Scope = DomainScope(s.condition.appended(cnd))

  def partition[T](cond: Boolean)(th: Scope ?=> T)(el: Scope ?=> T)(using oldScope: Scope): T =
    val newScope = scope(oldScope.condition.appended(cond))
    // val thRes = th(using newScope)
    // val elRes = el(using newScope)
    if cond then th(using newScope) else el(using newScope)

  extension (scope: Scope) inline private[xc] def raw: List[Boolean] = scope.condition
