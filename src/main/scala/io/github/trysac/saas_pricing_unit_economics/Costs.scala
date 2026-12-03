package io.github.trysac.saas_pricing_unit_economics

/** LLM usage and price. */
final case class LlmCosts(tokensPerUser: BigDecimal, pricePerMillion: BigDecimal)

/** A candidate plan. `usageCap` is the monthly token cap per user. */
final case class PlanInput(
    name: String,
    price: BigDecimal,
    users: BigDecimal,
    usageCap: Option[BigDecimal],
)

/** The validated costs file. */
final case class Costs(
    currency: Option[String],
    marginThresholdPct: BigDecimal,
    thresholdDeclared: Boolean,
    churn: Option[BigDecimal],
    cac: Option[BigDecimal],
    infraFixed: Option[BigDecimal],
    infraPerUser: Option[BigDecimal],
    llm: Option[LlmCosts],
    plans: List[PlanInput],
)

/** Validation of the costs file. */
object Costs {

  /** Maximum number of plans. */
  val MaxPlans: Int = 100

  private val TopKeys = Set(
    "currency",
    "margin_threshold",
    "churn",
    "cac",
    "infra_fixed",
    "infra_per_user",
    "llm",
    "plans",
  )
  private val PlanKeys = Set("name", "price", "users", "usage_cap")
  private val LlmKeys = Set("tokens_per_user", "price_per_million_tokens")
  private val NumberRe = """\d{1,15}(\.\d{1,10})?""".r
  private val CurrencyRe = "[A-Z]{3}".r

  private def bad(message: String): UniteconException =
    UniteconException("invalid_input", message)

  private def checkKeys(o: Obj, allowed: Set[String], where: String): Unit =
    o.fields.keys.toList.sorted
      .find(k => !allowed.contains(k))
      .foreach(k => throw bad(s"unknown key '$k' in $where"))

  private def scalar(o: Obj, key: String): Option[String] =
    o.fields.get(key) match {
      case None            => None
      case Some(Scalar(v)) => if (v.isEmpty) None else Some(v)
      case Some(_)         => throw bad(s"'$key' must be a scalar")
    }

  private def number(o: Obj, key: String): Option[BigDecimal] =
    scalar(o, key).map { v =>
      if (!NumberRe.matches(v)) throw bad(s"'$key' must be a non-negative decimal number")
      BigDecimal(v)
    }

  private def plan(o: Obj): PlanInput = {
    checkKeys(o, PlanKeys, "plan")
    val name = scalar(o, "name").getOrElse(throw bad("each plan needs a name"))
    if (name.length > 100) throw bad("plan name is longer than 100 characters")
    val price = number(o, "price").getOrElse(throw bad("each plan needs a price"))
    val users = number(o, "users").getOrElse(throw bad("each plan needs users"))
    PlanInput(name, price, users, number(o, "usage_cap"))
  }

  /** Parses and validates a costs file; throws [[UniteconException]] when it is invalid. */
  def parse(source: String): Costs = {
    val root = Yaml.parse(source)
    checkKeys(root, TopKeys, "top level")
    val currency = scalar(root, "currency").map { c =>
      if (!CurrencyRe.matches(c)) throw bad("'currency' must be a 3-letter upper-case code")
      c
    }
    val threshold = number(root, "margin_threshold").map { t =>
      if (t > Fmt.Hundred) throw bad("'margin_threshold' must be at most 100")
      t
    }
    val churn = number(root, "churn").map { c =>
      if (c <= Fmt.Zero || c > BigDecimal(1)) throw bad("'churn' must be in (0, 1]")
      c
    }
    val cac = number(root, "cac").map { c =>
      if (c <= Fmt.Zero) throw bad("'cac' must be greater than 0")
      c
    }
    val llm = root.fields.get("llm") match {
      case None | Some(Scalar("")) => None
      case Some(o: Obj)            =>
        checkKeys(o, LlmKeys, "llm")
        (number(o, "tokens_per_user"), number(o, "price_per_million_tokens")) match {
          case (Some(t), Some(p)) => Some(LlmCosts(t, p))
          case _ => throw bad("llm needs tokens_per_user and price_per_million_tokens")
        }
      case Some(_) => throw bad("'llm' must be a mapping")
    }
    val plans = root.fields.get("plans") match {
      case Some(Arr(items)) =>
        if (items.length > MaxPlans) throw bad("too many plans")
        items.map(plan)
      case _ => throw bad("'plans' must be a non-empty list")
    }
    Costs(
      currency,
      threshold.getOrElse(BigDecimal(70)),
      threshold.isDefined,
      churn,
      cac,
      number(root, "infra_fixed"),
      number(root, "infra_per_user"),
      llm,
      plans,
    )
  }
}
