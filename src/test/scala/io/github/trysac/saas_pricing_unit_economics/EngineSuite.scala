package io.github.trysac.saas_pricing_unit_economics

/** Tests of validation, the calculations and every rule (positive and negative). */
class EngineSuite extends munit.FunSuite {
  import Fixtures.base
  import Rules.{R01, R02, R03, R04, R05, R06, R07}

  private def rules(yaml: String, cmd: Command = Command.Plans): List[String] = {
    val c = Costs.parse(yaml)
    Engine.findings(c, Engine.analyze(c), cmd).map(_.rule)
  }

  private def r2(b: BigDecimal): BigDecimal = b.setScale(2, BigDecimal.RoundingMode.HALF_UP)

  private val noCap = base.replace("    usage_cap: 1000000\n", "")
  private val noLlm =
    base.replace("llm:\n  tokens_per_user: 1000000\n  price_per_million_tokens: 3\n", "")

  test("reference figures match the manual calculation") {
    val a = Engine.analyze(Costs.parse(base))
    assertEquals(a.marginPct.map(r2), Some(BigDecimal("80.00")))
    assertEquals(a.revenue, BigDecimal(5000))
    assertEquals(a.totalCost, BigDecimal(1000))
    assertEquals(a.grossProfit, BigDecimal(4000))
    assertEquals(a.breakEvenUsers.map(r2), Some(BigDecimal("11.11")))
    assertEquals(a.ltv.map(r2), Some(BigDecimal("800.00")))
    assertEquals(a.ltvCac.map(r2), Some(BigDecimal("8.00")))
    assertEquals(a.paybackMonths.map(r2), Some(BigDecimal("2.50")))
  }

  private val cases: Seq[(String, String, List[String])] = Seq(
    ("base has no findings", base, Nil),
    ("R01 low margin", base.replace("price: 50", "price: 20"), List(R01, R04)),
    ("R01 negative margin", base.replace("price: 50", "price: 5"), List(R01, R04, R05)),
    ("R01 free plan with cost", base.replace("price: 50", "price: 0"), List(R01, R04, R05)),
    (
      "R01 threshold above margin",
      base.replace("margin_threshold: 70", "margin_threshold: 85"),
      List(R01),
    ),
    (
      "R01 margin equal to threshold",
      base.replace("margin_threshold: 70", "margin_threshold: 80"),
      Nil,
    ),
    ("R02 uncapped usage", noCap, List(R02)),
    ("R03 churn missing", base.replace("churn: 0.05\n", ""), List(R03)),
    ("R03 churn empty", base.replace("churn: 0.05", "churn:"), List(R03)),
    ("R04 low LTV/CAC", base.replace("cac: 100", "cac: 267"), List(R04)),
    ("R04 LTV/CAC above 3", base.replace("cac: 100", "cac: 266"), Nil),
    ("R04 and R05 with high CAC", base.replace("cac: 100", "cac: 1000"), List(R04, R05)),
    (
      "R05 slow payback only",
      base.replace("churn: 0.05", "churn: 0.02").replace("cac: 100", "cac: 600"),
      List(R05),
    ),
    ("R05 payback of exactly 12 months", base.replace("cac: 100", "cac: 480"), List(R04)),
    ("R06 LLM omitted", noLlm, List(R06)),
    (
      "R06 LLM empty",
      base.replace("llm:\n  tokens_per_user: 1000000\n  price_per_million_tokens: 3\n", "llm:\n"),
      List(R06),
    ),
    ("R07 currency missing", base.replace("currency: USD\n", ""), List(R07)),
    ("no findings with more users", base.replace("users: 100", "users: 1000"), Nil),
    (
      "R01 with expensive LLM",
      base.replace("price_per_million_tokens: 3", "price_per_million_tokens: 20"),
      List(R01),
    ),
    ("no findings with a low cap", base.replace("usage_cap: 1000000", "usage_cap: 100000"), Nil),
    ("zero users gives no LTV findings", base.replace("users: 100", "users: 0"), Nil),
  )

  for ((label, yaml, want) <- cases)
    test(label) {
      assertEquals(rules(yaml), want)
    }

  test("commands evaluate only their rules") {
    assertEquals(rules(base.replace("churn: 0.05\n", ""), Command.Margin), Nil)
    assertEquals(rules(base.replace("churn: 0.05\n", ""), Command.Ltv), List(R03))
    assertEquals(rules(noCap, Command.Ltv), Nil)
    assertEquals(rules(noCap, Command.Margin), List(R02))
    assertEquals(rules(noLlm, Command.Ltv), Nil)
    assertEquals(rules(noLlm, Command.Margin), List(R06))
  }

  test("free plan has no margin percentage and an R01 finding") {
    val c = Costs.parse(base.replace("price: 50", "price: 0"))
    val a = Engine.analyze(c)
    assertEquals(a.plans.head.marginPct, None)
    assertEquals(a.marginPct, None)
    assert(Engine.findings(c, a, Command.Margin).head.message.contains("negative"))
  }

  test("zero users leaves per-user figures undefined") {
    val a = Engine.analyze(Costs.parse(base.replace("users: 100", "users: 0")))
    assertEquals(a.gpPerUser, None)
    assertEquals(a.breakEvenUsers, None)
    assertEquals(a.paybackMonths, None)
  }

  test("two plans share fixed costs and only the unprofitable one is flagged") {
    val yaml = base + "  - name: Free\n    price: 0\n    users: 100\n    usage_cap: 100000\n"
    val c = Costs.parse(yaml)
    val a = Engine.analyze(c)
    val fs = Engine.findings(c, a, Command.Plans)
    assertEquals(fs.map(f => (f.rule, f.subject)), List((R01, "Free")))
    assertEquals(a.plans.head.marginPct, Some(BigDecimal(85)))
    assertEquals(a.revenue, BigDecimal(5000))
    assertEquals(a.grossProfit, BigDecimal(3770))
  }

  test("messages carry the computed numbers") {
    val c = Costs.parse(base.replace("price: 50", "price: 20"))
    val fs = Engine.findings(c, Engine.analyze(c), Command.Plans)
    assert(fs.head.message.contains("50.00% is below the 70.00% threshold"))
    assert(fs(1).message.contains("2.00"))
  }

  test("rule catalogue lists seven ids") {
    assertEquals(Rules.All.map(_._1), List(R01, R02, R03, R04, R05, R06, R07))
  }

  private val invalid: Seq[(String, String)] = Seq(
    ("unknown key", base + "bogus: 1\n"),
    ("text instead of number", base.replace("churn: 0.05", "churn: abc")),
    ("negative number", base.replace("cac: 100", "cac: -5")),
    ("churn zero", base.replace("churn: 0.05", "churn: 0")),
    ("churn above one", base.replace("churn: 0.05", "churn: 2")),
    ("cac zero", base.replace("cac: 100", "cac: 0")),
    ("bad currency", base.replace("USD", "usd")),
    ("threshold above 100", base.replace("margin_threshold: 70", "margin_threshold: 101")),
    (
      "llm scalar",
      base
        .replace("llm:\n  tokens_per_user: 1000000\n  price_per_million_tokens: 3\n", "llm: yes\n"),
    ),
    ("llm unknown key", base.replace("tokens_per_user: 1000000", "tokens: 1")),
    ("llm missing price", base.replace("  price_per_million_tokens: 3\n", "")),
    ("llm missing tokens", base.replace("  tokens_per_user: 1000000\n", "")),
    ("plans missing", "currency: USD\n"),
    ("plans scalar", "plans: x\n"),
    ("plan without name", base.replace("  - name: Pro\n    price: 50", "  - price: 50")),
    ("plan without price", base.replace("    price: 50\n", "")),
    ("plan without users", base.replace("    users: 100\n", "")),
    ("plan unknown key", base + "    colour: red\n"),
    ("plan name too long", base.replace("name: Pro", "name: " + "x" * 101)),
    ("mapping where scalar expected", base.replace("churn: 0.05\n", "churn:\n  x: 1\n")),
    ("too many plans", "plans:\n" + "  - name: P\n    price: 1\n    users: 1\n" * 101),
  )

  for ((label, yaml) <- invalid)
    test(s"rejects $label") {
      val e = intercept[UniteconException](Costs.parse(yaml))
      assertEquals(e.code, "invalid_input")
    }
}
