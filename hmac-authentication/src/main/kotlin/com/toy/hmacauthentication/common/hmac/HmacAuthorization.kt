package com.toy.hmacauthentication.common.hmac

data class HmacAuthorization(
  val clientId: String,
  val timestamp: Long,
  val signature: String,
) {

  fun toHeaderValue(): String =
    """${HmacSignature.SCHEME} clientId="$clientId", timestamp="$timestamp", signature="$signature""""

  companion object {

    private val PARAMETER = Regex("""(\w+)="([^"]*)"""")

    fun parse(headerValue: String): HmacAuthorization? {
      if (!headerValue.startsWith("${HmacSignature.SCHEME} ")) return null
      val parameters = PARAMETER.findAll(headerValue.removePrefix(HmacSignature.SCHEME))
        .associate { it.groupValues[1] to it.groupValues[2] }
      return HmacAuthorization(
        clientId = parameters["clientId"]?.takeIf { it.isNotBlank() } ?: return null,
        timestamp = parameters["timestamp"]?.toLongOrNull() ?: return null,
        signature = parameters["signature"]?.takeIf { it.isNotBlank() } ?: return null,
      )
    }
  }
}
