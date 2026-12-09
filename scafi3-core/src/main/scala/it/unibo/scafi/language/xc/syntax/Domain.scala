package it.unibo.scafi.language.xc.syntax

object Domain:

  opaque type Scope = Boolean

  def where[T](cond: Boolean)(body: Scope ?=> T): T = body(using cond)

  // essentially, a mux with a given Scope
  def partition[T](cond: Boolean)(th: Scope ?=> T)(el: Scope ?=> T): T =
    given Scope = cond
    if cond then th else el

  extension (scope: Scope) inline private[xc] def asBoolean: Boolean = scope
