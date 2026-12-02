package com.toy.hmacauthentication.support

import java.time.Duration
import java.time.Instant
import javax.crypto.spec.SecretKeySpec
import com.nimbusds.jose.jwk.source.ImmutableSecret
import org.springframework.security.oauth2.jose.jws.MacAlgorithm
import org.springframework.security.oauth2.jwt.JwsHeader
import org.springframework.security.oauth2.jwt.JwtClaimsSet
import org.springframework.security.oauth2.jwt.JwtEncoderParameters
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder

class JwtTokenFactory(secret: String) {

  private val nimbusJwtEncoder =
    NimbusJwtEncoder(ImmutableSecret(SecretKeySpec(secret.toByteArray(Charsets.UTF_8), "HmacSHA256")))

  fun create(subject: String, issuedAt: Instant = Instant.now(), ttl: Duration = Duration.ofMinutes(30)): String {
    val jwtClaimsSet = JwtClaimsSet.builder()
      .subject(subject)
      .issuedAt(issuedAt)
      .expiresAt(issuedAt.plus(ttl))
      .build()
    val jwsHeader = JwsHeader.with(MacAlgorithm.HS256).build()
    return nimbusJwtEncoder.encode(JwtEncoderParameters.from(jwsHeader, jwtClaimsSet)).tokenValue
  }
}
