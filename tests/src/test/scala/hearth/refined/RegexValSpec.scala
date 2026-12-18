package hearth
package refined

import eu.timepit.refined.api.Refined
import eu.timepit.refined.boolean.{And, Or}
import eu.timepit.refined.numeric.{Greater, Less}
import eu.timepit.refined.refineV
import eu.timepit.refined.string.{EndsWith, MatchesRegex, StartsWith}
import hearth.refined.auto._

// Regex patterns referenced from a predicate by the singleton type of a val (`MatchesRegex[Patterns.cat.type]`).
object Patterns {
  final val cat = "^(cat)[a-z]{3}$"
  final val dog = "^(dog)[0-9]{2}$"
  val notConstant = "^(owl)[a-z]{3}$"
}

// Other predicates that take their parameter from the singleton type of a constant val.
object Limits {
  final val prefix = "cat"
  final val suffix = "fox"
  final val min = 10
  final val max = 20
}

final class RegexValSpec extends munit.FunSuite {

  type Cat = MatchesRegex[Patterns.cat.type]
  type CatOrDog = MatchesRegex[Patterns.cat.type] Or MatchesRegex[Patterns.dog.type]

  test("final val: autoRefineV accepts a matching literal") {
    val x: String Refined Cat = "catfox"
    assertEquals(x.value, "catfox")
  }

  test("final val: autoRefineV rejects a non-matching literal at compile time") {
    assert(compileErrors("""
      import eu.timepit.refined.api.Refined
      import eu.timepit.refined.string.MatchesRegex
      import hearth.refined.auto._
      val x: String Refined MatchesRegex[hearth.refined.Patterns.cat.type] = "foxcat"
    """).contains("Predicate failed"))
  }

  test("final val: predicates combined with Or") {
    val x: String Refined CatOrDog = "dog42"
    assertEquals(x.value, "dog42")
    assert(compileErrors("""
      import eu.timepit.refined.api.Refined
      import eu.timepit.refined.boolean.{And, Or}
import eu.timepit.refined.numeric.{Greater, Less}
      import eu.timepit.refined.string.MatchesRegex
      import hearth.refined.auto._
      val x: String Refined (MatchesRegex[hearth.refined.Patterns.cat.type] Or MatchesRegex[hearth.refined.Patterns.dog.type]) = "dogfox"
    """).contains("Predicate failed"))
  }

  test("final val: refineMV") {
    val x = hearth.refined.refineMV[Cat]("catowl")
    assertEquals(x.value, "catowl")
  }

  test("final val: RefinedTypeOpsM") {
    type CatString = String Refined Cat
    object CatString extends RefinedTypeOpsM[CatString, String]
    assertEquals(CatString("catbat").value, "catbat")
  }

  test("val without final: compile-time validation fails, refineV works at runtime") {
    assert(compileErrors("""
      import eu.timepit.refined.api.Refined
      import eu.timepit.refined.string.MatchesRegex
      import hearth.refined.auto._
      val x: String Refined MatchesRegex[hearth.refined.Patterns.notConstant.type] = "owlfox"
    """).contains("Cannot evaluate Validate"))
    assertEquals(refineV[MatchesRegex[Patterns.notConstant.type]]("owlfox").map(_.value), Right("owlfox"))
  }

  test("final val: StartsWith and EndsWith") {
    val x: String Refined StartsWith[Limits.prefix.type] = "catfish"
    assertEquals(x.value, "catfish")
    val y: String Refined EndsWith[Limits.suffix.type] = "arcticfox"
    assertEquals(y.value, "arcticfox")
    assert(compileErrors("""
      import eu.timepit.refined.api.Refined
      import eu.timepit.refined.string.StartsWith
      import hearth.refined.auto._
      val x: String Refined StartsWith[hearth.refined.Limits.prefix.type] = "dogfish"
    """).contains("Predicate failed"))
  }

  test("final val: numeric bounds") {
    val x: Int Refined Greater[Limits.min.type] = 15
    assertEquals(x.value, 15)
    val y: Int Refined (Greater[Limits.min.type] And Less[Limits.max.type]) = 15
    assertEquals(y.value, 15)
    assert(compileErrors("""
      import eu.timepit.refined.api.Refined
      import eu.timepit.refined.numeric.Less
      import hearth.refined.auto._
      val x: Int Refined Less[hearth.refined.Limits.max.type] = 25
    """).contains("Predicate failed"))
  }

  test("literal type: the regex written in the type") {
    val x: String Refined MatchesRegex["""^(cat)[a-z]{3}$"""] = "catemu"
    assertEquals(x.value, "catemu")
  }
}
