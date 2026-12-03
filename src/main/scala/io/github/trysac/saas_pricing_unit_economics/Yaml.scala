package io.github.trysac.saas_pricing_unit_economics

import scala.annotation.tailrec

/** A parsed YAML node. */
sealed trait Node

/** A scalar value, unquoted; empty when the key has no value. */
final case class Scalar(value: String) extends Node

/** A mapping. */
final case class Obj(fields: Map[String, Node]) extends Node

/** A list of mappings. */
final case class Arr(items: List[Obj]) extends Node

/** Parser of the small YAML subset the costs file uses: maps, lists of maps, scalars, comments. */
object Yaml {

  /** Maximum accepted input length in characters. */
  val MaxChars: Int = 1048576

  /** Maximum accepted number of lines. */
  val MaxLines: Int = 5000

  /** Maximum nesting depth. */
  val MaxDepth: Int = 8

  private final case class Line(indent: Int, text: String, no: Int)

  private def err(message: String): UniteconException =
    UniteconException("invalid_yaml", message)

  /** Parses `source` into a mapping; throws [[UniteconException]] on any invalid input. */
  def parse(source: String): Obj = {
    if (source.length > MaxChars)
      throw UniteconException("input_too_large", "input exceeds 1048576 characters")
    val raw = source.linesIterator.toVector
    if (raw.length > MaxLines)
      throw UniteconException("input_too_large", "input exceeds 5000 lines")
    val lines = raw.zipWithIndex.flatMap { (text, idx) =>
      if (text.contains('\t')) throw err(s"tab character on line ${idx + 1}")
      val code = stripComment(text)
      if (code.trim.isEmpty) None
      else Some(Line(code.length - code.stripLeading().length, code.trim, idx + 1))
    }
    if (lines.isEmpty) throw err("document is empty")
    parseMap(lines, 1)
  }

  private def stripComment(line: String): String =
    if (line.trim.startsWith("#")) ""
    else {
      val i = line.indexOf(" #")
      if (i >= 0) line.take(i) else line
    }

  private def unquote(v: String): String =
    if (v.length >= 2 && (v.head == '"' || v.head == '\'') && v.last == v.head)
      v.substring(1, v.length - 1)
    else if (v.head == '"' || v.head == '\'') throw err("unterminated quote")
    else v

  private def parseMap(ls: Vector[Line], depth: Int): Obj = {
    if (depth > MaxDepth) throw err("nesting is too deep")
    val base = ls.head.indent

    @tailrec def loop(i: Int, acc: Map[String, Node]): Map[String, Node] =
      if (i >= ls.length) acc
      else {
        val line = ls(i)
        if (line.indent != base) throw err(s"bad indentation on line ${line.no}")
        val colon = line.text.indexOf(':')
        if (colon <= 0 || line.text.startsWith("- "))
          throw err(s"expected key: value on line ${line.no}")
        val key = line.text.take(colon).trim
        val rest = line.text.drop(colon + 1).trim
        if (acc.contains(key)) throw err(s"duplicate key on line ${line.no}")
        val children = ls.drop(i + 1).takeWhile(_.indent > base)
        val node: Node =
          if (rest.nonEmpty) {
            if (children.nonEmpty) throw err(s"unexpected nesting on line ${line.no}")
            Scalar(unquote(rest))
          } else if (children.isEmpty) Scalar("")
          else if (children.head.text.startsWith("- ")) parseList(children, depth + 1)
          else parseMap(children, depth + 1)
        loop(i + 1 + children.length, acc + (key -> node))
      }

    Obj(loop(0, Map.empty))
  }

  private def parseList(ls: Vector[Line], depth: Int): Arr = {
    val base = ls.head.indent
    val starts = ls.indices.filter(i => ls(i).indent == base)
    starts.foreach { i =>
      if (!ls(i).text.startsWith("- ")) throw err(s"expected list item on line ${ls(i).no}")
    }
    val bounds = starts :+ ls.length
    val items = starts.indices.map { k =>
      val seg = ls.slice(bounds(k), bounds(k + 1))
      val first = seg.head
      val head = Line(base + 2, first.text.drop(2).trim, first.no)
      parseMap(head +: seg.tail, depth + 1)
    }
    Arr(items.toList)
  }
}
