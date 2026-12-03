# Architecture

## Purpose

`io.github.trysac:saas-pricing-unit-economics` is a small Scala 3 library with a command line front end. It parses a costs file, computes unit economics with exact decimal arithmetic, evaluates rules SK061-R01 to R07, and renders JSON or Markdown. The package is `io.github.trysac.saas_pricing_unit_economics`.

## Shape

```text
Main -> Cli (args, injected read/out/err)
          |-- Costs.parse -> Yaml.parse (YAML subset)
          |-- Engine.analyze -> Analysis
          |-- Engine.findings -> Rules
          +-- Report.render -> Json / Markdown
```

- **Public API**: the public declarations of the package: `Costs`, `Engine`, `Rules`, `Report`, `Markdown`, `Json`, `Fmt`, `Text`, `Cli`, `Yaml`, and the exception classes.
- **Errors**: invalid input throws `UniteconException` (with a stable `code`) or `BlankInputException`, both `IllegalArgumentException` subclasses. `Cli.run` maps them to exit code 2 and a message on the error stream.
- **Side effects**: `Cli.readFile` is the only file read; `Main` writes to stdout and stderr. `Cli.run` takes its reader and writers as parameters, so tests run it without I/O.
- **Determinism**: findings are sorted by rule id and subject; JSON keeps field order.

## Quality contract

Tests are described in [TESTING.md](TESTING.md).

## Decisions

No architecture decision records are included in the reviewed code.
