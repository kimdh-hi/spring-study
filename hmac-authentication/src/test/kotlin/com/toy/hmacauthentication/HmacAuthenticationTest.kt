package com.toy.hmacauthentication

import com.toy.hmacauthentication.common.hmac.HmacAuthorization
import com.toy.hmacauthentication.common.hmac.HmacSignature
import com.toy.hmacauthentication.support.HmacSigningInterceptor
import java.time.Clock
import java.time.Duration
import java.time.Instant
import kotlin.test.assertEquals
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Value
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.http.HttpHeaders
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity
import org.springframework.web.client.RestClient
import org.springframework.web.client.toEntity

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class HmacAuthenticationTest {

  @Value("\${local.server.port}")
  private var port: Int = 0

  @Test
  fun `signed request is authenticated`() {
    val response = postTest(signedRestClient(CLIENT_ID, SECRET), BODY)

    assertEquals(HttpStatus.OK, response.statusCode)
    assertEquals("test", response.body)
  }

  @Test
  fun `request without signature is rejected`() {
    val response = postTest(restClient(), BODY)

    assertEquals(HttpStatus.UNAUTHORIZED, response.statusCode)
    assertEquals(HmacSignature.SCHEME, response.headers.getFirst(HttpHeaders.WWW_AUTHENTICATE))
  }

  @Test
  fun `request signed with wrong secret is rejected`() {
    val response = postTest(signedRestClient(CLIENT_ID, "wrong-secret"), BODY)

    assertEquals(HttpStatus.UNAUTHORIZED, response.statusCode)
  }

  @Test
  fun `request from unknown client is rejected`() {
    assertEquals(HttpStatus.UNAUTHORIZED, postTest(signedRestClient("unknown-service", SECRET), BODY).statusCode)
  }

  @Test
  fun `request with tampered body is rejected`() {
    val authorization = authorizationFor(BODY)

    val response = postTest(restClient(), """{"productCode":"P-100","quantity":999}""", authorization)

    assertEquals(HttpStatus.UNAUTHORIZED, response.statusCode)
  }

  @Test
  fun `request with expired timestamp is rejected`() {
    val pastClock = Clock.offset(Clock.systemUTC(), Duration.ofMinutes(-10))

    val response = postTest(signedRestClient(CLIENT_ID, SECRET, pastClock), BODY)

    assertEquals(HttpStatus.UNAUTHORIZED, response.statusCode)
  }

  private fun authorizationFor(body: String): String {
    val timestamp = Instant.now().epochSecond
    val canonicalRequest = HmacSignature.canonicalRequest("POST", TEST_PATH, null, timestamp, body.toByteArray())
    return HmacAuthorization(CLIENT_ID, timestamp, HmacSignature.sign(SECRET, canonicalRequest)).toHeaderValue()
  }

  private fun postTest(restClient: RestClient, body: String, authorization: String? = null): ResponseEntity<String> =
    restClient.post()
      .uri(TEST_PATH)
      .contentType(MediaType.APPLICATION_JSON)
      .headers { headers -> authorization?.let { headers.set(HttpHeaders.AUTHORIZATION, it) } }
      .body(body)
      .retrieve()
      .toEntity<String>()

  private fun signedRestClient(clientId: String, secret: String, clock: Clock = Clock.systemUTC()): RestClient =
    restClientBuilder().requestInterceptor(HmacSigningInterceptor(clientId, secret, clock)).build()

  private fun restClient(): RestClient = restClientBuilder().build()

  private fun restClientBuilder(): RestClient.Builder =
    RestClient.builder()
      .baseUrl("http://localhost:$port")
      .defaultStatusHandler({ true }) { _, _ -> }

  companion object {
    private const val CLIENT_ID = "order-service"
    private const val SECRET = "b3JkZXItc2VydmljZS1zaGFyZWQtc2VjcmV0LWtleQ=="
    private const val TEST_PATH = "/api/test"
    private const val BODY = """{"productCode":"P-100","quantity":2}"""
  }
}
