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
    val response = postTo(signedRestClient(CLIENT_ID, SECRET), BODY)

    assertEquals(HttpStatus.OK, response.statusCode)
    assertEquals("service-a", response.body)
  }

  @Test
  fun `request without signature is rejected`() {
    val response = postTo(restClient(), BODY)

    assertEquals(HttpStatus.UNAUTHORIZED, response.statusCode)
    assertEquals(HmacSignature.SCHEME, response.headers.getFirst(HttpHeaders.WWW_AUTHENTICATE))
  }

  @Test
  fun `request signed with wrong secret is rejected`() {
    val response = postTo(signedRestClient(CLIENT_ID, "wrong-secret"), BODY)

    assertEquals(HttpStatus.UNAUTHORIZED, response.statusCode)
  }

  @Test
  fun `request from unknown client is rejected`() {
    assertEquals(HttpStatus.UNAUTHORIZED, postTo(signedRestClient("unknown-service", SECRET), BODY).statusCode)
  }

  @Test
  fun `request with tampered body is rejected`() {
    val authorization = authorizationFor(BODY)

    val response = postTo(restClient(), """{"productCode":"P-100","quantity":999}""", authorization)

    assertEquals(HttpStatus.UNAUTHORIZED, response.statusCode)
  }

  @Test
  fun `request with expired timestamp is rejected`() {
    val pastClock = Clock.offset(Clock.systemUTC(), Duration.ofMinutes(-10))

    val response = postTo(signedRestClient(CLIENT_ID, SECRET, pastClock), BODY)

    assertEquals(HttpStatus.UNAUTHORIZED, response.statusCode)
  }

  @Test
  fun `service-b is forbidden from service-a api`() {
    val response = postTo(signedRestClient(SERVICE_B_CLIENT_ID, SERVICE_B_SECRET), BODY)

    assertEquals(HttpStatus.FORBIDDEN, response.statusCode)
  }

  @Test
  fun `service-b can access service-b api`() {
    val response = postTo(signedRestClient(SERVICE_B_CLIENT_ID, SERVICE_B_SECRET), BODY, path = SERVICE_B_PATH)

    assertEquals(HttpStatus.OK, response.statusCode)
    assertEquals("service-b", response.body)
  }

  @Test
  fun `service-a is forbidden from service-b api`() {
    val response = postTo(signedRestClient(CLIENT_ID, SECRET), BODY, path = SERVICE_B_PATH)

    assertEquals(HttpStatus.FORBIDDEN, response.statusCode)
  }

  @Test
  fun `service-b signature with service-a client id is rejected`() {
    val response = postTo(signedRestClient(CLIENT_ID, SERVICE_B_SECRET), BODY, path = SERVICE_B_PATH)

    assertEquals(HttpStatus.UNAUTHORIZED, response.statusCode)
  }

  private fun authorizationFor(body: String): String {
    val timestamp = Instant.now().epochSecond
    val canonicalRequest = HmacSignature.canonicalRequest("POST", SERVICE_A_PATH, null, timestamp, body.toByteArray())
    return HmacAuthorization(CLIENT_ID, timestamp, HmacSignature.sign(SECRET, canonicalRequest)).toHeaderValue()
  }

  private fun postTo(
    restClient: RestClient,
    body: String,
    authorization: String? = null,
    path: String = SERVICE_A_PATH,
  ): ResponseEntity<String> =
    restClient.post()
      .uri(path)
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
    private const val CLIENT_ID = "service-a"
    private const val SECRET = "c2VydmljZS1hLXNoYXJlZC1zZWNyZXQta2V5"
    private const val SERVICE_B_CLIENT_ID = "service-b"
    private const val SERVICE_B_SECRET = "c2VydmljZS1iLXNoYXJlZC1zZWNyZXQta2V5"
    private const val SERVICE_A_PATH = "/internal/service-a"
    private const val SERVICE_B_PATH = "/internal/service-b"
    private const val BODY = """{"productCode":"P-100","quantity":2}"""
  }
}
