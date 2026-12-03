package io.github.trysac.saas_pricing_unit_economics

import java.util.Locale

/** Output format. */
enum OutputFormat {
  case Json, Md
}

/** Report rendering. */
object Report {

  private val Null: Json = JRaw("null")
  private val Note = "Figures are projections from the stated assumptions, not facts."

  private def n(b: BigDecimal): Json = JRaw(Fmt.f(b))
  private def no(o: Option[BigDecimal]): Json = o.fold[Json](Null)(n)

  /** Renders the report of `cmd` in `fmt`. */
  def render(
      cmd: Command,
      c: Costs,
      a: Analysis,
      fs: List[Finding],
      fmt: OutputFormat,
  ): String = emit(document(cmd, c, a, fs), fmt)

  /** Renders the rule catalogue. */
  def rules(fmt: OutputFormat): String = {
    val items = Rules.All.map((id, title) => JObj(List("id" -> JStr(id), "title" -> JStr(title))))
    emit(JObj(List("rules" -> JArr(items))), fmt)
  }

  private def emit(doc: JObj, fmt: OutputFormat): String = fmt match {
    case OutputFormat.Json => Json.render(doc) + "\n"
    case OutputFormat.Md   => Markdown.render(doc)
  }

  private def planJson(r: PlanResult): Json = JObj(
    List(
      "name" -> JStr(r.plan.name),
      "price" -> n(r.plan.price),
      "users" -> n(r.plan.users),
      "usage_cap" -> no(r.plan.usageCap),
      "tokens_per_user" -> n(r.tokens),
      "llm_cost_per_user" -> n(r.llmCost),
      "variable_cost_per_user" -> n(r.variableCost),
      "fixed_cost_per_user" -> n(r.fixedCost),
      "unit_profit" -> n(r.unitProfit),
      "gross_margin_pct" -> no(r.marginPct),
    ),
  )

  private def document(cmd: Command, c: Costs, a: Analysis, fs: List[Finding]): JObj = {
    val head: List[(String, Json)] = List(
      "tool" -> JStr("unitecon"),
      "command" -> JStr(cmd.toString.toLowerCase(Locale.ROOT)),
      "currency" -> c.currency.fold[Json](Null)(JStr(_)),
      "projection" -> JRaw("true"),
      "note" -> JStr(Note),
    )
    val margin: (String, Json) = "margin" -> JObj(
      List(
        "gross_margin_pct" -> no(a.marginPct),
        "threshold_pct" -> n(c.marginThresholdPct),
        "revenue" -> n(a.revenue),
        "total_cost" -> n(a.totalCost),
        "gross_profit" -> n(a.grossProfit),
        "total_users" -> n(a.totalUsers),
        "break_even_users" -> no(a.breakEvenUsers),
      ),
    )
    val ltv: List[(String, Json)] = List(
      "churn_monthly" -> no(c.churn),
      "ltv" -> no(a.ltv),
      "cac" -> no(c.cac),
      "ltv_cac" -> no(a.ltvCac),
      "payback_months" -> no(a.paybackMonths),
    )
    val plans: (String, Json) = "plans" -> JArr(a.plans.map(planJson))
    val body: List[(String, Json)] = cmd match {
      case Command.Margin => List(margin, plans)
      case Command.Ltv    => ltv
      case Command.Plans  => margin :: ltv ::: List(plans)
    }
    val findings: (String, Json) = "findings" -> JArr(
      fs.map(f =>
        JObj(
          List("rule" -> JStr(f.rule), "subject" -> JStr(f.subject), "message" -> JStr(f.message)),
        ),
      ),
    )
    val notes: (String, Json) = "assumptions" -> JArr(assumptions(c, a).map(JStr(_)))
    JObj(head ::: body ::: List(findings, notes))
  }

  private def assumptions(c: Costs, a: Analysis): List[String] = {
    val threshold = Fmt.p(c.marginThresholdPct) + (if (c.thresholdDeclared) "" else " (default)")
    List(
      "currency: " + c.currency.getOrElse("undeclared"),
      "margin_threshold_pct: " + threshold,
      c.churn.fold("churn: not provided; LTV and LTV/CAC are not computed")(x =>
        "churn (monthly rate): " + Fmt.p(x),
      ),
      c.cac.fold("cac: not provided; LTV/CAC and payback are not computed")(x =>
        "cac: " + Fmt.p(x),
      ),
      c.infraFixed.fold("infra_fixed: not provided; assumed 0")(x =>
        "infra_fixed (monthly): " + Fmt.p(x),
      ),
      c.infraPerUser.fold("infra_per_user: not provided; assumed 0")(x =>
        "infra_per_user (monthly): " + Fmt.p(x),
      ),
      c.llm.fold("llm: not provided; LLM cost assumed 0")(l =>
        "llm: tokens_per_user " + Fmt.p(l.tokensPerUser) +
          ", price_per_million_tokens " + Fmt.p(l.pricePerMillion),
      ),
      "fixed costs are split equally across " + Fmt.p(a.totalUsers) + " users of all plans",
      "plans without usage_cap are costed at llm.tokens_per_user",
      "LTV = gross profit per user per month / monthly churn",
      "payback_months = cac / gross profit per user per month",
      "decimal math is exact (34 digits); output is rounded half-up to 2 decimals",
      "all figures are projections from the stated inputs, not facts",
    )
  }
}

/** Generic Markdown rendering of a report tree. */
object Markdown {

  private def plain(j: Json): String = j match {
    case JStr(v) => v
    case JRaw(v) => v
    case other   => Json.render(other)
  }

  private def cell(j: Json): String = plain(j).replace("|", "\\|")

  /** Renders `doc` as Markdown: scalars as bullets, objects as lists, object arrays as tables. */
  def render(doc: JObj): String = {
    val body = doc.fields.flatMap {
      case (k, JObj(fs)) =>
        List("", "## " + k, "") ::: fs.map((a, b) => "- " + a + ": " + plain(b))
      case (k, JArr(Nil)) => List("", "## " + k, "", "none")
      case (k, JArr(items @ (JObj(cols) :: _))) if items.forall {
            case JObj(_) => true
            case _       => false
          } =>
        val keys = cols.map(_._1)
        val rows = items.collect { case JObj(fs) =>
          fs.map((_, v) => cell(v)).mkString("| ", " | ", " |")
        }
        List(
          "",
          "## " + k,
          "",
          keys.mkString("| ", " | ", " |"),
          keys.map(_ => "---").mkString("|", "|", "|"),
        ) ::: rows
      case (k, JArr(items)) => List("", "## " + k, "") ::: items.map(i => "- " + plain(i))
      case (k, v)           => List("- " + k + ": " + plain(v))
    }
    ("# unitecon report" :: "" :: body).mkString("", "\n", "\n")
  }
}
