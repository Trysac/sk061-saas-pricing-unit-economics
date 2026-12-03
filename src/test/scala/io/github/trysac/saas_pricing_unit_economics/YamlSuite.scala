package io.github.trysac.saas_pricing_unit_economics

/** Tests of the YAML subset parser. */
class YamlSuite extends munit.FunSuite {

  private def code(src: String): String = intercept[UniteconException](Yaml.parse(src)).code

  test("parses scalars, maps, lists, quotes and comments") {
    val src = "# top\na: 1\nb:\n  c: x # note\ne:\nlist:\n  - n: 'q'\n    m: 2\n  - n: w\n"
    val want = Obj(
      Map(
        "a" -> Scalar("1"),
        "b" -> Obj(Map("c" -> Scalar("x"))),
        "e" -> Scalar(""),
        "list" -> Arr(
          List(
            Obj(Map("n" -> Scalar("q"), "m" -> Scalar("2"))),
            Obj(Map("n" -> Scalar("w"))),
          ),
        ),
      ),
    )
    assertEquals(Yaml.parse(src), want)
  }

  test("accepts CRLF line endings") {
    assertEquals(Yaml.parse("a: 1\r\nb: 2\r\n").fields("a"), Scalar("1"))
  }

  for (
    src <- Seq(
      "",
      "# only comment",
      "\ta: 1",
      "a: 1\na: 2",
      "just text",
      "a: 1\n  b: 2",
      "a:\n  b: 1\n c: 2",
      "a: 'x",
      "l:\n  - x",
      "l:\n  -",
      "l:\n  - a: 1\n  b: 2",
      "l:\n  - a: 1\n     b: 2",
      "- a: 1",
    )
  )
    test(s"rejects invalid document ${src.length}: ${src.take(12).replace("\n", "|")}") {
      assertEquals(code(src), "invalid_yaml")
    }

  test("rejects nesting deeper than the limit") {
    val deep = (0 until 10).map(i => ("  " * i) + s"k$i:").mkString("\n") + " leaf"
    assertEquals(code(deep), "invalid_yaml")
  }

  test("rejects too many characters and too many lines") {
    assertEquals(code("a: 1\n" * 210000), "input_too_large")
    assertEquals(code("k: 1\n" * 5001), "input_too_large")
  }

  test("error messages stay short") {
    assertEquals(UniteconException.clip("x" * 500).length, 200)
  }
}
