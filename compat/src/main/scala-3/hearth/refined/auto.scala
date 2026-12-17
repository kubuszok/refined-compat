package hearth
package refined

import eu.timepit.refined.api.{Inference, RefType, Refined, Validate}

import scala.language.implicitConversions
import scala.quoted.*

private class RefinedMacros(q: Quotes) extends MacroCommonsScala3(using q), RefinedMacro

object auto {

  implicit inline def autoRefineV[T, P](inline t: T)(implicit
      inline v: Validate[T, P]
  ): Refined[T, P] = ${ Macros.autoRefineV[T, P]('t, 'v) }

  implicit inline def autoInfer[T, A, B](inline ta: Refined[T, A])(implicit
      inline ir: Inference[A, B]
  ): Refined[T, B] = ${ Macros.autoInfer[T, A, B]('ta, 'ir) }

  implicit def autoUnwrap[F[_, _], T, P](tp: F[T, P])(implicit rt: RefType[F]): T =
    rt.unwrap(tp)
}

private object Macros {

  def autoRefineV[T: Type, P: Type](
      t: Expr[T],
      v: Expr[Validate[T, P]]
  )(using q: Quotes): Expr[Refined[T, P]] =
    new RefinedMacros(q).autoRefineImpl[T, P](t, withConstantPaths[T, P](v))

  def autoInfer[T: Type, A: Type, B: Type](
      ta: Expr[Refined[T, A]],
      ir: Expr[Inference[A, B]]
  )(using q: Quotes): Expr[Refined[T, B]] =
    new RefinedMacros(q).autoInferImpl[T, A, B](ta, ir)

  def refineMV[T: Type, P: Type](
      t: Expr[T],
      v: Expr[Validate[T, P]]
  )(using q: Quotes): Expr[Refined[T, P]] =
    new RefinedMacros(q).refineMVImpl[T, P](t, withConstantPaths[T, P](v))

  def applyRef[FTP: Type, T: Type, P: Type](
      t: Expr[T],
      v: Expr[Validate[T, P]]
  )(using q: Quotes): Expr[FTP] =
    new RefinedMacros(q).applyRefImpl[FTP, T, P](t, withConstantPaths[T, P](v))

  /** On Scala 3 the type `Obj.x.type` of a `final val x = "..."` is a path to `x`, not the constant type `"..."` (Scala
    * 2 replaces it with the constant type). Refined's `Validate` for a predicate such as `MatchesRegex[Obj.x.type]`
    * then contains `ValueOf[Obj.x.type]`, and evaluating it at compile time loads `Obj`, which fails when `Obj` is
    * compiled in the same run. So every such path in `P` is replaced with the constant type of its val, and `Validate`
    * is summoned again for the resulting predicate: it has the same meaning and holds only literals. `v` is returned
    * unchanged when `P` has no such path or no `Validate` is found for the new predicate.
    */
  private def withConstantPaths[T: Type, P: Type](v: Expr[Validate[T, P]])(using q: Quotes): Expr[Validate[T, P]] = {
    import q.reflect.*

    var replaced = false
    def replace(tpe: TypeRepr): TypeRepr = tpe.dealias match {
      case ref: TermRef =>
        ref.widenTermRefByName match {
          case constant: ConstantType =>
            replaced = true
            constant
          case _ => ref
        }
      case AppliedType(tycon, args) => tycon.appliedTo(args.map(replace))
      case other                    => other
    }

    replace(TypeRepr.of[P]).asType match {
      case '[p] if replaced =>
        Expr.summon[Validate[T, p]] match {
          case Some(constantValidate) => '{ $constantValidate.asInstanceOf[Validate[T, P]] }
          case None                   => v
        }
      case _ => v
    }
  }
}
