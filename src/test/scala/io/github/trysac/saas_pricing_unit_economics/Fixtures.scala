package io.github.trysac.saas_pricing_unit_economics

/** Inline inert sample costs files, never executed. */
object Fixtures {

  /** A healthy costs file: 80 percent margin, LTV 800, CAC 100, payback 2.5 months. */
  val base: String = """|currency: USD
    |margin_threshold: 70
    |churn: 0.05
    |cac: 100
    |infra_fixed: 500
    |infra_per_user: 2
    |llm:
    |  tokens_per_user: 1000000
    |  price_per_million_tokens: 3
    |plans:
    |  - name: Pro
    |    price: 50
    |    users: 100
    |    usage_cap: 1000000
    |""".stripMargin
}
