# Usage

```text
unitecon <margin|ltv|plans> <costs.yaml> [--format json|md]
unitecon rules [--format json|md]
unitecon --help
```

- `margin`: gross margin, break-even users and per-plan costs; rules R01, R02, R06, R07.
- `ltv`: churn, LTV, CAC, LTV/CAC and payback months; rules R03, R04, R05, R07.
- `plans`: everything above; all rules.
- `rules`: the rule catalogue.
- `--format json` (default) or `--format md`. Output order is stable and byte-identical across runs.

## Costs file

A small YAML subset: mappings, one list of plan mappings, scalars, `#` comments (preceded by a space).
Numbers are non-negative decimals (at most 15 integer and 10 fraction digits). Unknown keys are
rejected. Limits: 1048576 characters, 5000 lines, nesting depth 8, 100 plans.

```yaml
currency: USD            # 3 upper-case letters; absent triggers R07
margin_threshold: 70     # percent, default 70
churn: 0.05              # monthly rate in (0, 1]; absent triggers R03
cac: 100                 # cost to acquire one customer
infra_fixed: 500         # monthly fixed infrastructure
infra_per_user: 2        # monthly infrastructure per user
llm:                     # absent triggers R06
  tokens_per_user: 1000000
  price_per_million_tokens: 3
plans:
  - name: Pro
    price: 50            # monthly price per user
    users: 100           # expected users
    usage_cap: 1000000   # monthly tokens per user; absent triggers R02
```

## Calculation

- Fixed costs are split equally across the users of all plans.
- Plan unit profit = price - infra_per_user - LLM cost - fixed share; margin = profit / price.
- Plans without `usage_cap` are costed at `llm.tokens_per_user`.
- LTV = blended gross profit per user per month / churn; payback = CAC / that profit.
- Math is exact (34 digits); output is rounded half-up to 2 decimals. Every run lists its
  assumptions.

## Exit codes

`0` no findings, `1` findings, `2` usage error or invalid input (message `error [code]: ...` on
stderr; codes `usage`, `invalid_yaml`, `invalid_input`, `input_too_large`, `read_error`).
