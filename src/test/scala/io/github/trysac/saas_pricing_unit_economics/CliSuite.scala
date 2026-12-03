package io.github.trysac.saas_pricing_unit_economics

import java.nio.file.Files

/** End-to-end tests of the command line and the JSON/Markdown output. */
class CliSuite extends munit.FunSuite {
  import Fixtures.base

  private final case class Result(code: Int, out: String, err: String)

  private def run(args: Seq[String], file: String = base): Result = {
    val o = new StringBuilder
    val e = new StringBuilder
    val code = Cli.run(
      args,
      p =>
        if (p == "c.yaml") file
        else throw UniteconException("read_error", "cannot read input file"),
      s => {
        o.append(s)
        ()
      },
      s => {
        e.append(s)
        ()
      },
    )
    Result(code, o.toString, e.toString)
  }

  test("margin reports the reference margin as JSON and exits 0") {
    val r = run(Seq("margin", "c.yaml", "--format", "json"))
    assertEquals(r.code, 0)
    assert(r.out.contains("\"gross_margin_pct\": 80.00"))
    assert(r.out.contains("\"break_even_users\": 11.11"))
    assert(r.out.contains("\"findings\": []"))
    assert(r.out.contains("projections from the stated inputs, not facts"))
  }

  test("ltv reports LTV, CAC and payback without the plans") {
    val r = run(Seq("ltv", "c.yaml"))
    assertEquals(r.code, 0)
    assert(r.out.contains("\"ltv\": 800.00"))
    assert(r.out.contains("\"ltv_cac\": 8.00"))
    assert(r.out.contains("\"payback_months\": 2.50"))
    assert(!r.out.contains("\"plans\""))
  }

  test("plans renders Markdown with a table and the assumptions") {
    val r = run(Seq("plans", "c.yaml", "--format", "md"))
    assertEquals(r.code, 0)
    assert(r.out.startsWith("# unitecon report\n"))
    assert(r.out.contains("## plans"))
    assert(r.out.contains("| name | price |"))
    assert(r.out.contains("- payback_months: 2.50"))
    assert(r.out.contains("## findings\n\nnone"))
    assert(r.out.contains("## assumptions"))
  }

  test("findings give exit code 1 and appear in both formats") {
    val yaml = base.replace("    usage_cap: 1000000\n", "")
    val j = run(Seq("margin", "c.yaml"), yaml)
    assertEquals(j.code, 1)
    assert(j.out.contains("\"rule\": \"SK061-R02\""))
    val m = run(Seq("margin", "c.yaml", "--format", "md"), yaml)
    assertEquals(m.code, 1)
    assert(m.out.contains("| SK061-R02 | Pro |"))
  }

  test("output is byte-identical across 2 runs") {
    val a = run(Seq("plans", "c.yaml"))
    val b = run(Seq("plans", "c.yaml"))
    assertEquals(a, b)
  }

  test("rounding is exact and half-up") {
    val yaml =
      "currency: USD\nplans:\n  - name: Tiny\n    price: 0.125\n    users: 1\n    usage_cap: 1\n"
    val r = run(Seq("margin", "c.yaml"), yaml)
    assert(r.out.contains("\"revenue\": 0.13"))
    assert(r.out.contains("\"price\": 0.13"))
  }

  test("invalid YAML exits 2 with a stable code") {
    val r = run(Seq("margin", "c.yaml"), "a: [1\n\tb")
    assertEquals(r.code, 2)
    assert(r.err.contains("error [invalid_yaml]"))
    assertEquals(r.out, "")
  }

  test("invalid costs exit 2") {
    val r = run(Seq("plans", "c.yaml"), base + "bogus: 1\n")
    assertEquals(r.code, 2)
    assert(r.err.contains("error [invalid_input]"))
  }

  for (
    args <- Seq(
      Seq.empty[String],
      Seq("bogus", "c.yaml"),
      Seq("margin"),
      Seq("margin", "c.yaml", "extra"),
      Seq("margin", "c.yaml", "--format"),
      Seq("margin", "c.yaml", "--format", "xml"),
      Seq("margin", "c.yaml", "--bogus"),
      Seq("rules", "c.yaml"),
    )
  )
    test(s"usage error exits 2: ${args.mkString(" ")}") {
      val r = run(args)
      assertEquals(r.code, 2)
      assert(r.err.contains("usage:"))
    }

  test("missing file exits 2") {
    val r = run(Seq("margin", "missing.yaml"))
    assertEquals(r.code, 2)
    assert(r.err.contains("read_error"))
  }

  test("help exits 0") {
    val r = run(Seq("--help"))
    assertEquals(r.code, 0)
    assertEquals(r.out, Cli.Usage)
  }

  test("rules lists every id in both formats") {
    val j = run(Seq("rules"))
    val m = run(Seq("rules", "--format", "md"))
    assertEquals(j.code, 0)
    assertEquals(m.code, 0)
    for (id <- Rules.All.map(_._1)) {
      assert(j.out.contains(id))
      assert(m.out.contains(id))
    }
  }

  test("readFile reads a real file and rejects missing or oversized ones") {
    val p = Files.createTempFile("costs", ".yaml")
    try {
      Files.writeString(p, base)
      assertEquals(Cli.readFile(p.toString), base)
      Files.writeString(p, "a: 1\n" * 210000)
      assertEquals(intercept[UniteconException](Cli.readFile(p.toString)).code, "input_too_large")
    } finally Files.delete(p)
    assertEquals(
      intercept[UniteconException](Cli.readFile("/nonexistent/x.yaml")).code,
      "read_error",
    )
    assertEquals(intercept[UniteconException](Cli.readFile("bad\u0000path")).code, "read_error")
  }

  test("JSON rendering escapes strings and nests") {
    val tricky = "a\"b\\c\n\r\t" + 1.toChar.toString
    assertEquals(Json.quote(tricky), "\"a\\\"b\\\\c\\n\\r\\t\\u0001\"")
    assertEquals(Json.render(JObj(Nil)), "{}")
    assertEquals(
      Json.render(JObj(List("a" -> JArr(List(JRaw("1"))), "b" -> JStr("x")))),
      "{\n  \"a\": [\n    1\n  ],\n  \"b\": \"x\"\n}",
    )
  }

  test("Markdown escapes table pipes and renders lists of strings") {
    val doc = JObj(
      List(
        "t" -> JArr(List(JObj(List("k" -> JStr("a|b"))))),
        "s" -> JArr(List(JStr("one"))),
        "o" -> JObj(List("x" -> JRaw("1"))),
      ),
    )
    val md = Markdown.render(doc)
    assert(md.contains("| a\\|b |"))
    assert(md.contains("- one"))
    assert(md.contains("- x: 1"))
    assertEquals(Markdown.render(JObj(List("m" -> JArr(List(JArr(Nil)))))).contains("[]"), true)
  }
}
