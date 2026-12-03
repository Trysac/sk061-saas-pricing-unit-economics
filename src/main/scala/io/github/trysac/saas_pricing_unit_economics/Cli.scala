package io.github.trysac.saas_pricing_unit_economics

import java.io.IOException
import java.nio.charset.StandardCharsets
import java.nio.file.{Files, InvalidPathException, Paths}
import scala.annotation.tailrec

/** The unitecon command line, with injectable I/O so it is deterministic and testable. */
object Cli {

  /** Usage text. */
  val Usage: String =
    "usage: unitecon <margin|ltv|plans> <costs.yaml> [--format json|md]\n" +
      "       unitecon rules [--format json|md]\n"

  private def usage(message: String): UniteconException = UniteconException("usage", message)

  /** Runs the CLI and returns the exit code: 0 no findings, 1 findings, 2 usage or input error. */
  def run(
      args: Seq[String],
      read: String => String,
      out: String => Unit,
      err: String => Unit,
  ): Int =
    try execute(args, read, out)
    catch {
      case e: UniteconException =>
        err("error [" + e.code + "]: " + e.getMessage + "\n" + Usage)
        2
    }

  /** Reads a UTF-8 file of at most [[Yaml.MaxChars]] bytes. */
  def readFile(path: String): String =
    try {
      val p = Paths.get(path)
      if (Files.size(p) > Yaml.MaxChars)
        throw UniteconException("input_too_large", "input file is too large")
      Files.readString(p, StandardCharsets.UTF_8)
    } catch {
      case _: IOException | _: InvalidPathException =>
        throw UniteconException("read_error", "cannot read input file")
    }

  @tailrec
  private def flags(
      rest: List[String],
      pos: List[String],
      fmt: OutputFormat,
  ): (List[String], OutputFormat) = rest match {
    case Nil                   => (pos.reverse, fmt)
    case "--format" :: v :: tl =>
      val next = v match {
        case "json" => OutputFormat.Json
        case "md"   => OutputFormat.Md
        case _      => throw usage("--format must be json or md")
      }
      flags(tl, pos, next)
    case "--format" :: Nil            => throw usage("--format needs a value")
    case f :: _ if f.startsWith("--") => throw usage("unknown flag " + f)
    case p :: tl                      => flags(tl, p :: pos, fmt)
  }

  private def execute(args: Seq[String], read: String => String, out: String => Unit): Int =
    if (args.isEmpty) throw usage("missing command")
    else if (args.head == "--help" || args.head == "-h") {
      out(Usage)
      0
    } else {
      val (pos, fmt) = flags(args.tail.toList, Nil, OutputFormat.Json)
      args.head match {
        case "rules" =>
          if (pos.nonEmpty) throw usage("rules takes no file")
          out(Report.rules(fmt))
          0
        case "margin" => analyse(Command.Margin, pos, fmt, read, out)
        case "ltv"    => analyse(Command.Ltv, pos, fmt, read, out)
        case "plans"  => analyse(Command.Plans, pos, fmt, read, out)
        case other    => throw usage("unknown command " + other.take(40))
      }
    }

  private def analyse(
      cmd: Command,
      pos: List[String],
      fmt: OutputFormat,
      read: String => String,
      out: String => Unit,
  ): Int = pos match {
    case List(path) =>
      val costs = Costs.parse(read(path))
      val analysis = Engine.analyze(costs)
      val fs = Engine.findings(costs, analysis, cmd)
      out(Report.render(cmd, costs, analysis, fs, fmt))
      if (fs.isEmpty) 0 else 1
    case _ => throw usage("expected exactly one costs file")
  }
}
