package com.toy.hmacauthentication.support

import com.toy.hmacauthentication.common.hmac.HmacAuthorization
import com.toy.hmacauthentication.common.hmac.HmacSignature
import java.time.Clock
import org.springframework.http.HttpHeaders
import org.springframework.http.HttpRequest
import org.springframework.http.client.ClientHttpRequestExecution
import org.springframework.http.client.ClientHttpRequestInterceptor
import org.springframework.http.client.ClientHttpResponse

class HmacSigningInterceptor(
  private val clientId: String,
  private val secret: String,
  private val clock: Clock = Clock.systemUTC(),
) : ClientHttpRequestInterceptor {

  override fun intercept(
    request: HttpRequest,
    body: ByteArray,
    execution: ClientHttpRequestExecution,
  ): ClientHttpResponse {
    val timestamp = clock.instant().epochSecond
    val canonicalRequest = HmacSignature.canonicalRequest(
      method = request.method.name(),
      path = request.uri.rawPath,
      rawQuery = request.uri.rawQuery,
      timestamp = timestamp,
      body = body,
    )
    val hmacAuthorization = HmacAuthorization(clientId, timestamp, HmacSignature.sign(secret, canonicalRequest))
    request.headers.set(HttpHeaders.AUTHORIZATION, hmacAuthorization.toHeaderValue())

    return execution.execute(request, body)
  }
}
