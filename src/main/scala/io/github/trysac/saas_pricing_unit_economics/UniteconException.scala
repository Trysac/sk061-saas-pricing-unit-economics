package io.github.trysac.saas_pricing_unit_economics

/** Base error of the library; `code` is a stable machine-readable identifier. */
class UniteconException(val code: String, message: String)
    extends IllegalArgumentException(UniteconException.clip(message))

/** Helpers of [[UniteconException]]. */
object UniteconException {

  /** Caps a message at 200 characters. */
  def clip(message: String): String = message.take(200)
}
