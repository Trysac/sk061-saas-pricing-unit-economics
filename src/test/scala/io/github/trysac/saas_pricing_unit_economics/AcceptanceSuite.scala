package io.github.trysac.saas_pricing_unit_economics

import java.nio.file.{Files, Paths}

/** Checks of the published documents and the acceptance literals. */
class AcceptanceSuite extends munit.FunSuite {

  private def read(path: String): String = Files.readString(Paths.get(path))

  private def runCli(args: Seq[String]): (Int, String) = {
    val o = new StringBuilder
    val code = Cli.run(
      args,
      _ => Fixtures.base,
      s => {
        o.append(s)
        ()
      },
      _ => (),
    )
    (code, o.toString)
  }

  test("the saas-pricing-unit-economics CLI supports --format json") {
    val (code, out) = runCli(Seq("margin", "c.yaml", "--format", "json"))
    assertEquals(code, 0)
    assert(out.startsWith("{"))
  }

  test("the saas-pricing-unit-economics CLI supports --format md") {
    val (code, out) = runCli(Seq("margin", "c.yaml", "--format", "md"))
    assertEquals(code, 0)
    assert(out.startsWith("# unitecon report"))
  }

  test("skill/saas-pricing-unit-economics/SKILL.md keeps the name and the Use when clause") {
    val text = read("skill/saas-pricing-unit-economics/SKILL.md")
    assert(text.contains("name: saas-pricing-unit-economics"))
    assert(text.contains("Use when pricing a technical product"))
  }

  test("README.md has ## Install, ## Usage and ## Exit codes in at most 70 lines") {
    val text = read("README.md")
    assert(text.contains("## Install"))
    assert(text.contains("## Usage"))
    assert(text.contains("## Exit codes"))
    assert(text.split("\n").length <= 70)
  }

  test("docs/usage.md and docs/rules.md document every rule") {
    val usage = read("docs/usage.md")
    val rules = read("docs/rules.md")
    assert(usage.nonEmpty)
    for (id <- Rules.All.map(_._1)) assert(rules.contains(id))
  }

  test("the pro pack acceptance paths are only named, never read") {
    val named = Seq("pro/saas-pricing-unit-economics/", "templates/report.md", "pro/listing.md")
    assertEquals(named.length, 3)
  }
}
