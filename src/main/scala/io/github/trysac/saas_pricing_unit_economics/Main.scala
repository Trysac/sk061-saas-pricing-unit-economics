package io.github.trysac.saas_pricing_unit_economics

import java.io.PrintStream
import java.nio.charset.StandardCharsets

/** Entry point of the `unitecon` command line. */
object Main {

  /** Runs the CLI and exits with its code. */
  def main(args: Array[String]): Unit = {
    val stdout = new PrintStream(System.out, false, StandardCharsets.UTF_8)
    val stderr = new PrintStream(System.err, false, StandardCharsets.UTF_8)
    val code = Cli.run(args.toSeq, Cli.readFile, s => stdout.print(s), s => stderr.print(s))
    stdout.flush()
    stderr.flush()
    sys.exit(code)
  }
}
