package com.toy.hmacauthentication.common.hmac

import java.security.MessageDigest
import java.util.Base64
import java.util.HexFormat
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

object HmacSignature {

  const val SCHEME = "HMAC-SHA256"
  private const val MAC_ALGORITHM = "HmacSHA256"

  fun canonicalRequest(
    method: String,
    path: String,
    rawQuery: String?,
    timestamp: Long,
    body: ByteArray,
  ): String = listOf(
    method.uppercase(),
    path.ifEmpty { "/" },
    canonicalQuery(rawQuery),
    timestamp.toString(),
    sha256Hex(body),
  ).joinToString("\n")

  fun sign(secret: String, canonicalRequest: String): String {
    val mac = Mac.getInstance(MAC_ALGORITHM).apply {
      init(SecretKeySpec(secret.toByteArray(Charsets.UTF_8), MAC_ALGORITHM))
    }

    return Base64.getEncoder().encodeToString(mac.doFinal(canonicalRequest.toByteArray(Charsets.UTF_8)))
  }

  fun matches(expected: String, actual: String): Boolean =
    MessageDigest.isEqual(expected.toByteArray(Charsets.UTF_8), actual.toByteArray(Charsets.UTF_8))

  private fun canonicalQuery(rawQuery: String?): String =
    rawQuery.orEmpty().split("&").filter { it.isNotEmpty() }.sorted().joinToString("&")

  private fun sha256Hex(body: ByteArray): String =
    HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(body))
}
