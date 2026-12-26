# saas-pricing-unit-economics

The `unitecon` Scala library and command line compute gross margin, LTV, CAC, CAC payback and break-even users for a SaaS product. Input is a costs file with infrastructure and LLM costs, churn, CAC and candidate plans. Math uses exact `BigDecimal`; figures are rounded half-up to 2 decimals for display. Every assumption is listed in the output. Figures are projections from the stated inputs, not facts. The code makes no network calls, reads no environment variables and does not execute the analysed input.

## Install

Requires JDK 21 and sbt. Package: `io.github.trysac:saas-pricing-unit-economics`, package `io.github.trysac.saas_pricing_unit_economics`. The library has no runtime dependencies beyond the Scala standard library.

```sh
sbt compile
sbt test
```

## Use it in an agent

To use it in an agent, copy the folder `skill/saas-pricing-unit-economics/` to where it looks for skills (Claude Code: `~/.claude/skills/`), start a new session and ask for the task ("At what price do I sell this?") or call `/saas-pricing-unit-economics`.

## Usage

```sh
unitecon margin <costs.yaml> [--format json|md]
unitecon ltv <costs.yaml> [--format json|md]
unitecon plans <costs.yaml> [--format json|md]
unitecon rules [--format json|md]
```

Library example (the same path the CLI uses):

```scala
import io.github.trysac.saas_pricing_unit_economics.*

val costs = Costs.parse(Cli.readFile("costs.yaml"))
val analysis = Engine.analyze(costs)
val findings = Engine.findings(costs, analysis, Command.Ltv)
println(Report.render(Command.Ltv, costs, analysis, findings, OutputFormat.Md))
```

Output excerpt for a costs file with one plan at 50 and 100 users, churn 0.05, CAC 100:

```text
- ltv: 800.00
- ltv_cac: 8.00
- payback_months: 2.50
```

Public API summary:

- `Costs.parse(source: String): Costs` validates a costs file. Throws `UniteconException` with code `invalid_input` or `invalid_yaml`, or `input_too_large`.
- `Engine.analyze(costs: Costs): Analysis` computes margin, break-even, LTV, LTV/CAC and payback. Undefined values are `None`.
- `Engine.findings(costs, analysis, cmd: Command): List[Finding]` evaluates rules SK061-R01 to R07 for a command.
- `Report.render(...)` and `Report.rules(fmt)` render JSON or Markdown.
- `Cli.run(args, read, out, err): Int` returns the exit code; `Cli.readFile(path)` reads a UTF-8 file up to 1048576 characters.
- `Text.normalize(input): String` trims and lower-cases text; throws `BlankInputException` for blank input.

Limits: input at most 1048576 characters and 5000 lines, nesting depth 8, at most 100 plans, plan names at most 100 characters, churn in (0, 1], CAC above 0, `margin_threshold` default 70 and at most 100.

Rules SK061-R01 to SK061-R07 are listed by `unitecon rules`. The `margin` command evaluates R01, R02, R06 and R07; `ltv` evaluates R03, R04, R05 and R07; `plans` evaluates all rules.

## Exit codes

| Code | Meaning |
|---|---|
| 0 | No findings |
| 1 | One or more findings |
| 2 | Usage error or invalid input |

## Security

See [docs/SECURITY.md](docs/SECURITY.md) for the threat model and its limits.
