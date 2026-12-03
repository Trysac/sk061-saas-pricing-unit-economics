# Formulas

Costs file (YAML subset):

```yaml
currency: USD
margin_threshold: 70
churn: 0.05
cac: 100
infra_fixed: 500
infra_per_user: 2
llm:
  tokens_per_user: 1000000
  price_per_million_tokens: 3
plans:
  - name: Pro
    price: 50
    users: 100
    usage_cap: 1000000
```

- LLM cost per user = tokens x price per million / 1,000,000.
- Fixed share per user = infra_fixed / total users of all plans.
- Unit profit = price - infra_per_user - LLM cost - fixed share.
- Gross margin % = unit profit / price x 100.
- Gross profit per user = (revenue - total cost) / total users.
- LTV = gross profit per user / monthly churn.
- Payback months = CAC / gross profit per user.
- Break-even users = fixed costs / contribution per user.

Example: price 50, cost 2 + 3 + 5 = 10, margin 80 percent, LTV 40 / 0.05 = 800, LTV/CAC 8,
payback 2.5 months.
