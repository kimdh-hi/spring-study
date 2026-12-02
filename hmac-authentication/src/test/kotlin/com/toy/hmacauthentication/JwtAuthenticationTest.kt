package com.toy.hmacauthentication

import com.toy.hmacauthentication.support.HmacSigningInterceptor
import com.toy.hmacauthentication.support.JwtTokenFactory
import java.time.Duration
import java.time.Instant
import kotlin.test.assertEquals
import kotlin.test.assertTrue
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
class JwtAuthenticationTest {

  @Value("\${local.server.port}")
  private var port: Int = 0

  @Value("\${jwt.secret}")
  private lateinit var secret: String

  @Test
  fun `request with valid jwt is authenticated`() {
    val response = getMe(JwtTokenFactory(secret).create(USER_ID))

    assertEquals(HttpStatus.OK, response.statusCode)
    assertEquals("""{"userId":"$USER_ID"}""", response.body)
  }

  @Test
  fun `request without jwt is rejected`() {
    val response = getMe(null)

    assertEquals(HttpStatus.UNAUTHORIZED, response.statusCode)
    assertTrue(response.headers.getFirst(HttpHeaders.WWW_AUTHENTICATE).orEmpty().startsWith("Bearer"))
  }

  @Test
  fun `jwt signed with wrong key is rejected`() {
    val response = getMe(JwtTokenFactory("another-jwt-hs256-secret-key-at-least-32-bytes").create(USER_ID))

    assertEquals(HttpStatus.UNAUTHORIZED, response.statusCode)
  }

  @Test
  fun `expired jwt is rejected`() {
    val issuedAt = Instant.now().minus(Duration.ofHours(1))

    val response = getMe(JwtTokenFactory(secret).create(USER_ID, issuedAt, Duration.ofMinutes(10)))

    assertEquals(HttpStatus.UNAUTHORIZED, response.statusCode)
  }

  @Test
  fun `hmac signed request is rejected by jwt api`() {
    val response = restClientBuilder()
      .requestInterceptor(HmacSigningInterceptor(HMAC_CLIENT_ID, HMAC_SECRET))
      .build()
      .get()
      .uri(ME_PATH)
      .retrieve()
      .toEntity<String>()

    assertEquals(HttpStatus.UNAUTHORIZED, response.statusCode)
    assertTrue(response.headers.getFirst(HttpHeaders.WWW_AUTHENTICATE).orEmpty().startsWith("Bearer"))
  }

  @Test
  fun `jwt is rejected by internal api`() {
    val response = restClientBuilder().build()
      .post()
      .uri("/internal/service-a")
      .contentType(MediaType.APPLICATION_JSON)
      .header(HttpHeaders.AUTHORIZATION, "Bearer ${JwtTokenFactory(secret).create(USER_ID)}")
      .body("""{"productCode":"P-100","quantity":2}""")
      .retrieve()
      .toEntity<String>()

    assertEquals(HttpStatus.UNAUTHORIZED, response.statusCode)
    assertEquals("HMAC-SHA256", response.headers.getFirst(HttpHeaders.WWW_AUTHENTICATE))
  }

  private fun getMe(token: String?): ResponseEntity<String> =
    restClientBuilder().build()
      .get()
      .uri(ME_PATH)
      .headers { headers -> token?.let { headers.setBearerAuth(it) } }
      .retrieve()
      .toEntity<String>()

  private fun restClientBuilder(): RestClient.Builder =
    RestClient.builder()
      .baseUrl("http://localhost:$port")
      .defaultStatusHandler({ true }) { _, _ -> }

  companion object {
    private const val ME_PATH = "/users/me"
    private const val USER_ID = "user-1"
    private const val HMAC_CLIENT_ID = "service-a"
    private const val HMAC_SECRET = "c2VydmljZS1hLXNoYXJlZC1zZWNyZXQta2V5"
  }
}
