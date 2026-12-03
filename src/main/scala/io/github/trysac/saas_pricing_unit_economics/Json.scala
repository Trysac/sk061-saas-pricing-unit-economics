package io.github.trysac.saas_pricing_unit_economics

/** Minimal JSON tree used by the reports. */
sealed trait Json

/** A JSON string. */
final case class JStr(value: String) extends Json

/** A raw JSON token: number, boolean or null. */
final case class JRaw(value: String) extends Json

/** A JSON array. */
final case class JArr(items: List[Json]) extends Json

/** A JSON object with stable field order. */
final case class JObj(fields: List[(String, Json)]) extends Json

/** JSON rendering. */
object Json {

  /** Renders `j` with two-space indentation. */
  def render(j: Json): String = go(j, 0)

  /** Quotes and escapes a string for JSON. */
  def quote(s: String): String = "\"" + s.flatMap(escape) + "\""

  private def escape(c: Char): String = c match {
    case '"'          => "\\\""
    case '\\'         => "\\\\"
    case '\n'         => "\\n"
    case '\r'         => "\\r"
    case '\t'         => "\\t"
    case _ if c < ' ' => "\\u" + "%04x".format(c.toInt)
    case _            => c.toString
  }

  private def go(j: Json, level: Int): String = {
    val pad = "  " * (level + 1)
    val end = "  " * level
    j match {
      case JStr(v)     => quote(v)
      case JRaw(v)     => v
      case JArr(Nil)   => "[]"
      case JArr(items) =>
        items.map(i => pad + go(i, level + 1)).mkString("[\n", ",\n", "\n" + end + "]")
      case JObj(Nil) => "{}"
      case JObj(fs)  =>
        fs.map((k, v) => pad + quote(k) + ": " + go(v, level + 1))
          .mkString("{\n", ",\n", "\n" + end + "}")
    }
  }
}

/** Number constants and formatting. */
object Fmt {

  /** Zero. */
  val Zero: BigDecimal = BigDecimal(0)

  /** One hundred. */
  val Hundred: BigDecimal = BigDecimal(100)

  /** One million. */
  val Million: BigDecimal = BigDecimal(1000000)

  /** The LTV/CAC floor. */
  val Three: BigDecimal = BigDecimal(3)

  /** The payback ceiling in months. */
  val Twelve: BigDecimal = BigDecimal(12)

  /** Rounds half-up to two decimals and prints without exponent. */
  def f(b: BigDecimal): String =
    b.setScale(2, BigDecimal.RoundingMode.HALF_UP).bigDecimal.toPlainString

  /** Prints the exact value without exponent or trailing zeros. */
  def p(b: BigDecimal): String = b.bigDecimal.stripTrailingZeros.toPlainString
}
