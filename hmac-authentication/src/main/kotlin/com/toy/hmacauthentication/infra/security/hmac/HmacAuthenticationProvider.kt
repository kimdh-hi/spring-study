package com.toy.hmacauthentication.infra.security.hmac

import com.toy.hmacauthentication.common.hmac.HmacSignature
import com.toy.hmacauthentication.infra.config.HmacProperties
import java.time.Duration
import java.time.Instant
import org.springframework.security.authentication.AuthenticationProvider
import org.springframework.security.authentication.BadCredentialsException
import org.springframework.security.core.Authentication
import org.springframework.stereotype.Component

@Component
class HmacAuthenticationProvider(
  private val hmacProperties: HmacProperties,
) : AuthenticationProvider {

  override fun authenticate(authentication: Authentication): Authentication {
    val hmacRequest = (authentication as HmacAuthenticationToken).credentials
      ?: throw BadCredentialsException("Missing HMAC request")
    val hmacAuthorization = hmacRequest.hmacAuthorization

    val skew = Duration.between(Instant.ofEpochSecond(hmacAuthorization.timestamp), Instant.now()).abs()
    if (skew > hmacProperties.allowedClockSkew) {
      throw BadCredentialsException("Request timestamp is outside the allowed window")
    }

    val secret = hmacProperties.clients[hmacAuthorization.clientId]
      ?: throw BadCredentialsException("Invalid signature")
    val expectedSignature = HmacSignature.sign(secret, hmacRequest.canonicalRequest())
    if (!HmacSignature.matches(expectedSignature, hmacAuthorization.signature)) {
      throw BadCredentialsException("Invalid signature")
    }

    return HmacAuthenticationToken.authenticated(hmacAuthorization.clientId)
  }

  override fun supports(authentication: Class<*>): Boolean =
    HmacAuthenticationToken::class.java.isAssignableFrom(authentication)
}
