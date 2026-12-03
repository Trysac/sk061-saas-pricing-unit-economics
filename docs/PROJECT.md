# Project record

## Objective

Compute gross margin, LTV, CAC and plan structure for a technical SaaS product from infrastructure and LLM costs in a costs file. Exact decimal math; every assumption is listed in the output. Figures are projections from the stated inputs, not facts.

## Scope

- In scope: the costs file format, the `margin`, `ltv`, `plans` and `rules` commands, rules SK061-R01 to R07, JSON and Markdown output, and the public API documented in [README.md](../README.md).
- Out of scope: market research and competitor pricing; taxes and accounting; any network access; any dependency beyond the Scala standard library without an accepted decision.

## Timeline

| Date | Event |
|---|---|
| 2026 | Repository created from the factory utility template. |

## Effort metrics

Measured values only; a value that has not been measured stays "pending measurement".

| Metric | Value |
|---|---|
| Tokens (input / output) | 665922 / 95570 |
| Hours (human) | pending measurement |
| Cost (USD) | 0.9448 |

## Factory run sk061 (measured from API usage)

| Date (UTC) | Phase | Model | Batch | Input | Output | Cache write | Cache read | Cost (USD) |
|---|---|---|---|---|---|---|---|---|
| 2026-12-03 | generation | claude-sonnet-5-5 | yes | 4688 | 77444 | 6514 | 0 | 0.4049 |
| 2026-12-03 | fix-1 | claude-sonnet-5-5 | no | 10 | 1843 | 12038 | 92169 | 0.1081 |
| 2026-12-03 | fix-2 | claude-sonnet-5-5 | no | 16 | 2480 | 14974 | 156024 | 0.1403 |
| 2026-12-03 | audit | claude-sonnet-5-5 | no | 18 | 5535 | 33408 | 221048 | 0.1610 |
| 2026-12-03 | fix-3 | claude-sonnet-5-5 | no | 16 | 1949 | 12894 | 157563 | 0.1238 |
| 2026-12-03 | docs | claude-haiku-5-5 | no | 34370 | 6319 | 0 | 0 | 0.0066 |

Total: $0.9448. Prices: Anthropic list prices. Providers serve the current version of each model id, so the date tells which version answered; versions, launch stages and price sources per line are in the factory's model register (docs/MODELS.md).
