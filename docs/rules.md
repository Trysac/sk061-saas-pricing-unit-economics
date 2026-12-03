# Rules

All rules are heuristics over the stated inputs; they flag risks and do not prove outcomes.

## SK061-R01 Gross margin below the threshold

- What: a plan whose gross margin is below `margin_threshold` (default 70 percent), or a free plan
  with positive cost.
- Why: a margin below the threshold leaves no room for support, sales and growth.
- Fix: raise the price, cap usage or reduce per-user cost.
- Caveat: fixed costs are split equally across users, which can distort individual plans.

## SK061-R02 Plan with uncapped usage

- What: a plan without `usage_cap`.
- Why: heavy users can push the LLM cost above the price.
- Fix: set a token cap per user or add overage pricing.
- Caveat: the plan is costed at the average `llm.tokens_per_user`, not worst-case usage.

## SK061-R03 Churn missing

- What: no `churn` value.
- Why: LTV cannot be computed without churn.
- Fix: add the monthly churn rate, or a clearly labelled estimate.
- Caveat: an estimate is a projection, not a fact.

## SK061-R04 LTV/CAC below 3

- What: LTV divided by CAC is below 3.
- Why: acquisition costs are not recovered with a safe multiple.
- Fix: lower CAC, raise margin or reduce churn.
- Caveat: the 3 benchmark is a common rule of thumb, and LTV assumes constant churn.

## SK061-R05 CAC payback above 12 months

- What: payback is longer than 12 months, or gross profit per user is not positive.
- Why: cash is tied up long and churn can erase the customer before payback.
- Fix: lower CAC or raise gross profit per user.
- Caveat: uses blended gross profit across all plans.

## SK061-R06 LLM cost omitted

- What: no complete `llm` section.
- Why: token cost is often the largest variable cost of an LLM product; omitting it overstates margin.
- Fix: add tokens per user and price per million tokens.
- Caveat: the report assumes an LLM cost of 0 and says so.

## SK061-R07 Currency not declared

- What: no `currency`.
- Why: figures without a currency cannot be compared or checked.
- Fix: add a 3-letter code such as USD.
- Caveat: no currency conversion is done.
