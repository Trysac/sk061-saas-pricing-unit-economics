# Testing

## Running

```sh
sbt test
```

## Policy

- Tests exercise the public API and the command line. They assert returned values, exit codes, error codes and output text.
- Property tests (`property(...)` with `forAll`) check idempotence and absence of surrounding whitespace for `Text.normalize`.
- Tests are deterministic: no network, no wall clock, no environment reads. Output is compared across two runs.
- Every rule has at least one positive and one negative case in `EngineSuite`.

## Tests that exist

- `EngineSuite.scala`: reference figures against a manual calculation; a table of rule cases (R01 to R07, including boundary values); command filtering; free plans and zero users; two-plan shared fixed costs; invalid costs file cases.
- `CliSuite.scala`: `margin`, `ltv` and `plans` output and exit codes; findings in JSON and Markdown; byte-identical runs; exact half-up rounding; invalid YAML and invalid costs (exit 2); usage errors; missing files; `--help`; `rules`; `readFile` size and path errors; JSON escaping and nesting; Markdown pipe escaping.
- `YamlSuite.scala`: parsing of scalars, maps, lists, quotes and comments; CRLF input; invalid documents; nesting depth, character and line limits.
- `TextSuite.scala`: `Text.normalize` trimming, lower-casing and blank-input rejection.
- `TextPropertiesSuite.scala`: ScalaCheck properties of `Text.normalize`.
- `AcceptanceSuite.scala`: acceptance checks on the CLI formats and on documentation files.
- `Fixtures.scala`: inline sample costs file used by the suites; it is data only and never executed.

## Layout

Tests live in `src/test/scala/io/github/trysac/saas_pricing_unit_economics/`, one `*Suite.scala` class per area. Fixtures are inline in `Fixtures.scala`.
