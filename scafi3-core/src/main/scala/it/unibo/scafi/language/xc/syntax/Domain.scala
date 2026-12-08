package it.unibo.scafi.language.xc.syntax

object Domain:

  opaque type Scope = Boolean

  def where[T](cond: Boolean)(body: Scope ?=> T): T = body(using cond)

  extension (scope: Scope) private[xc] inline def asBoolean: Boolean = scope
