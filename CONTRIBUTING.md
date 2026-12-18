# Contributing

## Where does a fix belong?

refined-compat is a thin layer: its macros (`compat/src/main/scala/hearth/refined/RefinedMacro.scala` and the
per-version adapters) take the value and refined's `Validate` (or `Inference`) instance, evaluate both at compile time
with [Hearth](https://github.com/kubuszok/hearth)'s `Expr.semiEval`, and run the validation. Almost all of the work
happens in `semiEval`.

So when a refinement fails to compile with `Cannot evaluate expression at compile time: ...`,
`Cannot evaluate Validate[...] at compile time: ...` or `Cannot evaluate Inference[...] at compile time: ...`, the
bug is most likely in Hearth: `semiEval` cannot evaluate some tree (a kind of reference, a method, a type such as
`ValueOf[x.type]`) that it should. Please fix it there rather than here:

1. Reproduce it in Hearth with `Expr.semiEval` on the same expression or implicit (Hearth's test suite has a
   `testSemiEval` fixture for this), and open an issue or a pull request in
   [kubuszok/hearth](https://github.com/kubuszok/hearth).
2. Here, add a test for the refined-level case to `tests/` and update the Hearth version once the fix is released (or
   a snapshot is published).

Avoid working around `semiEval` in this repository (rewriting types or trees before evaluating them, re-summoning
instances, special-casing predicates): every other Hearth user would keep hitting the same bug, and the workaround
has to be removed again once Hearth is fixed.

What does belong here:

- the macro entry points and their signatures (`autoRefineV`, `autoInfer`, `refineMV`, `RefinedTypeOpsM`, ...),
- error messages produced by this library,
- tests that pin refined-level behaviour (predicates, `Or`/`And`/`Not`, inference),
- documentation, including the migration notes in the README.

## Building and testing

The build uses [sbt-kubuszok](https://github.com/kubuszok/sbt-kubuszok) and cross-compiles to Scala 2.13 and 3 on
JVM, Scala.js and Scala Native. `sbt testAll` runs every test, and `sbt mima` checks binary compatibility.
Run the tests for both Scala versions before opening a pull request: Scala 2 and Scala 3 trees differ, and a fix for
one is often not needed for (or breaks) the other.
