---
name: saas-pricing-unit-economics
description: "Compute gross margin, CAC/LTV and plan structure for a technical product from real infra and LLM costs in a costs file. Exact decimal math; all assumptions listed in the output. Use when pricing a technical product or checking its margin, CAC and LTV."
metadata:
  version: "1.0.0"
---

# saas-pricing-unit-economics (lite)

## When to use

- "At what price do I sell this?"
- "Compute the margin with my LLM costs."
- "LTV and CAC of my product."
- "Design the Free, Pro and Team plans."
- A `costs.yaml` file is present.

## When NOT to use

- Optimizing LLM token spend itself: use llm-finops.
- Cutting cloud commitments: use finops-savings-plan.
- Market research or competitor pricing: the skill computes margins from your costs file and has no market data.
- Build, buy or adopt decisions for a component: use build-vs-buy-decision.
- Revenue forecasts for investors: outputs are unit economics with listed assumptions, not a financial model.

## Agent flow

1. Collect fixed costs, per-user costs and token usage into `costs.yaml` (format in
   `references/formulas.md`). Ask the user for any missing figure; never invent one.
2. Run `sh scripts/margin.sh costs.yaml`.
3. Read the findings (`file:line: RULE message`) and fix the costs file or the plans.
4. Compute CAC, LTV and payback by hand with the formulas in `references/formulas.md`.
5. Check high-usage and low-usage cases with `references/checklist.md`.
6. Point out plans with negative margin and recommend usage caps and prices.
7. Say clearly that every number is a projection from the stated assumptions, and list them.

## Scripts

`scripts/margin.sh <costs.yaml>` checks rules SK061-R01 (margin below threshold), R02 (uncapped
usage), R03 (churn missing), R06 (LLM cost omitted) and R07 (currency not declared). It prints
`file:line: RULE message` and exits 0 without findings, 1 with findings, 2 on a usage error. It
needs only sh and awk, no build. awk uses floating point, so its figures are approximate; the
full CLI is exact. Each plan must start with `- name:`.

## Limits

No market research, competitor prices, taxes or accounting. Use only on your own product data.
