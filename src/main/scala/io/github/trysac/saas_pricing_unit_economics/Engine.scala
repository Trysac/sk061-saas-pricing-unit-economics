package io.github.trysac.saas_pricing_unit_economics

import io.github.trysac.saas_pricing_unit_economics.Fmt.{Hundred, Million, Zero}

/** The report a command produces. */
enum Command {
  case Margin, Ltv, Plans
}

/** One rule violation. */
final case class Finding(rule: String, subject: String, message: String)

/** Figures of one plan. */
final case class PlanResult(
    plan: PlanInput,
    tokens: BigDecimal,
    llmCost: BigDecimal,
    variableCost: BigDecimal,
    fixedCost: BigDecimal,
    unitProfit: BigDecimal,
    marginPct: Option[BigDecimal],
)

/** Figures of the whole product. */
final case class Analysis(
    plans: List[PlanResult],
    totalUsers: BigDecimal,
    revenue: BigDecimal,
    totalCost: BigDecimal,
    grossProfit: BigDecimal,
    marginPct: Option[BigDecimal],
    gpPerUser: Option[BigDecimal],
    breakEvenUsers: Option[BigDecimal],
    ltv: Option[BigDecimal],
    ltvCac: Option[BigDecimal],
    paybackMonths: Option[BigDecimal],
)

/** Rule ids, titles and the commands they apply to. */
object Rules {

  /** Gross margin below the threshold. */
  val R01 = "SK061-R01"

  /** Plan with uncapped usage. */
  val R02 = "SK061-R02"

  /** Churn missing. */
  val R03 = "SK061-R03"

  /** LTV/CAC below 3. */
  val R04 = "SK061-R04"

  /** CAC payback above 12 months. */
  val R05 = "SK061-R05"

  /** LLM cost omitted. */
  val R06 = "SK061-R06"

  /** Currency not declared. */
  val R07 = "SK061-R07"

  /** Every rule with its title, in id order. */
  val All: List[(String, String)] = List(
    R01 -> "Gross margin below the threshold",
    R02 -> "Plan with uncapped usage",
    R03 -> "Churn missing",
    R04 -> "LTV/CAC below 3",
    R05 -> "CAC payback longer than 12 months",
    R06 -> "LLM cost omitted",
    R07 -> "Currency not declared",
  )

  /** Whether rule `id` is evaluated by command `cmd`. */
  def applies(cmd: Command, id: String): Boolean = cmd match {
    case Command.Plans  => true
    case Command.Margin => Set(R01, R02, R06, R07).contains(id)
    case Command.Ltv    => Set(R03, R04, R05, R07).contains(id)
  }
}

/** Exact decimal unit-economics calculations and rule checks. */
object Engine {

  /** Computes margin, LTV, CAC payback and break-even from validated costs. */
  def analyze(c: Costs): Analysis = {
    val infraFixed = c.infraFixed.getOrElse(Zero)
    val perUser = c.infraPerUser.getOrElse(Zero)
    val totalUsers = c.plans.map(_.users).sum
    val fixedPerUser = if (totalUsers > Zero) infraFixed / totalUsers else Zero
    val plans = c.plans.map { p =>
      val tokens = p.usageCap.orElse(c.llm.map(_.tokensPerUser)).getOrElse(Zero)
      val llmCost = c.llm.fold(Zero)(l => tokens * l.pricePerMillion / Million)
      val variable = perUser + llmCost
      val profit = p.price - variable - fixedPerUser
      val pct = if (p.price > Zero) Some(profit / p.price * Hundred) else None
      PlanResult(p, tokens, llmCost, variable, fixedPerUser, profit, pct)
    }
    val revenue = plans.map(r => r.plan.price * r.plan.users).sum
    val variableTotal = plans.map(r => r.variableCost * r.plan.users).sum
    val totalCost = infraFixed + variableTotal
    val gp = revenue - totalCost
    val gpUser = if (totalUsers > Zero) Some(gp / totalUsers) else None
    val contribution = if (totalUsers > Zero) (revenue - variableTotal) / totalUsers else Zero
    Analysis(
      plans,
      totalUsers,
      revenue,
      totalCost,
      gp,
      if (revenue > Zero) Some(gp / revenue * Hundred) else None,
      gpUser,
      if (contribution > Zero) Some(infraFixed / contribution) else None,
      gpUser.flatMap(g => c.churn.map(ch => g / ch)),
      gpUser.flatMap(g => c.churn.flatMap(ch => c.cac.map(k => g / ch / k))),
      gpUser.filter(_ > Zero).flatMap(g => c.cac.map(k => k / g)),
    )
  }

  /** Evaluates the rules of `cmd`; sorted by rule id, then subject. */
  def findings(c: Costs, a: Analysis, cmd: Command): List[Finding] =
    List
      .concat(r01(c, a), r02(a), r03(c), r04(a), r05(c, a), r06(c), r07(c))
      .filter(f => Rules.applies(cmd, f.rule))
      .sortBy(f => (f.rule, f.subject))

  private def r01(c: Costs, a: Analysis): List[Finding] = a.plans.flatMap { r =>
    r.marginPct match {
      case Some(p) if p < c.marginThresholdPct =>
        List(
          Finding(
            Rules.R01,
            r.plan.name,
            s"gross margin ${Fmt.f(p)}% is below the ${Fmt.f(c.marginThresholdPct)}% threshold",
          ),
        )
      case None if r.unitProfit < Zero =>
        List(
          Finding(
            Rules.R01,
            r.plan.name,
            "price is 0 and unit cost is positive; margin is negative",
          ),
        )
      case _ => Nil
    }
  }

  private def r02(a: Analysis): List[Finding] =
    a.plans.filter(_.plan.usageCap.isEmpty).map { r =>
      Finding(Rules.R02, r.plan.name, "plan has no usage_cap; usage is uncapped")
    }

  private def r03(c: Costs): List[Finding] =
    if (c.churn.isEmpty) List(Finding(Rules.R03, "-", "churn is missing; LTV cannot be computed"))
    else Nil

  private def r04(a: Analysis): List[Finding] =
    a.ltvCac.filter(_ < Fmt.Three).toList.map { r =>
      Finding(Rules.R04, "-", s"LTV/CAC ${Fmt.f(r)} is below 3")
    }

  private def r05(c: Costs, a: Analysis): List[Finding] = (c.cac, a.gpPerUser) match {
    case (Some(_), Some(_)) =>
      a.paybackMonths match {
        case None =>
          List(
            Finding(Rules.R05, "-", "gross profit per user is not positive; CAC is never recovered"),
          )
        case Some(m) if m > Fmt.Twelve =>
          List(Finding(Rules.R05, "-", s"CAC payback ${Fmt.f(m)} months exceeds 12"))
        case _ => Nil
      }
    case _ => Nil
  }

  private def r06(c: Costs): List[Finding] =
    if (c.llm.isEmpty) List(Finding(Rules.R06, "-", "LLM cost is omitted; assumed 0")) else Nil

  private def r07(c: Costs): List[Finding] =
    if (c.currency.isEmpty) List(Finding(Rules.R07, "-", "currency is not declared")) else Nil
}
