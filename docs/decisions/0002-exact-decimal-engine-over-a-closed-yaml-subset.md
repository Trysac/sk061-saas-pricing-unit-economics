# Exact decimal engine over a closed YAML subset

Status: accepted (generated, pending human review)

## Context

The skill must give reproducible pricing numbers from a costs file, offline, with every assumption visible, and must work as a deterministic CLI. No dependencies are allowed, and a full YAML parser is both unavailable and a larger attack surface than needed.

## Decision

Implement a small indentation-based YAML subset parser (maps, one list of maps, scalars, comments) with explicit size and depth limits and strict key validation. Do all arithmetic in scala BigDecimal with 34-digit precision and round half-up to two decimals only for display. Rules are pure functions over the analysis; reports are built as a JSON tree rendered to JSON or Markdown, and each report lists its assumptions and states that figures are projections.

## Consequences

Output is byte-identical across runs and independent of locale and environment. Unknown or malformed input fails with exit 2 instead of silently producing numbers. Users cannot use full YAML features such as anchors, flow style or multi-line scalars. The lite awk scripts are floating point and approximate; only the CLI is exact.
