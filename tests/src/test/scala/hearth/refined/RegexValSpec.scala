package hearth
package refined

import eu.timepit.refined.api.Refined
import eu.timepit.refined.boolean.Or
import eu.timepit.refined.refineV
import eu.timepit.refined.string.MatchesRegex
import hearth.refined.auto._

// Regex patterns referenced from a predicate by the singleton type of a val (`MatchesRegex[Patterns.cat.type]`).
object Patterns {
  final val cat = "^(cat)[a-z]{3}$"
  final val dog = "^(dog)[0-9]{2}$"
  val notConstant = "^(owl)[a-z]{3}$"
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
      import eu.timepit.refined.boolean.Or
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

  test("literal type: the regex written in the type") {
    val x: String Refined MatchesRegex["""^(cat)[a-z]{3}$"""] = "catemu"
    assertEquals(x.value, "catemu")
  }
}
