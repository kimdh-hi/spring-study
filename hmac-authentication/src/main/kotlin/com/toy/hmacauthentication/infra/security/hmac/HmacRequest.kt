package com.toy.hmacauthentication.infra.security.hmac

import com.toy.hmacauthentication.common.hmac.HmacAuthorization
import com.toy.hmacauthentication.common.hmac.HmacSignature

class HmacRequest(
  val hmacAuthorization: HmacAuthorization,
  private val method: String,
  private val path: String,
  private val rawQuery: String?,
  private val body: ByteArray,
) {

  fun canonicalRequest(): String =
    HmacSignature.canonicalRequest(
      method = method,
      path = path,
      rawQuery = rawQuery,
      timestamp = hmacAuthorization.timestamp,
      body = body,
    )

  companion object {

    fun of(hmacAuthorization: HmacAuthorization, request: CachedBodyHttpServletRequest) =
      HmacRequest(hmacAuthorization, request.method, request.requestURI, request.queryString, request.body)
  }
}
