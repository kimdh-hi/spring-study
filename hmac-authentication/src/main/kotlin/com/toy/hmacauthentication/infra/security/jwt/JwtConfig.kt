package com.toy.hmacauthentication.infra.security.jwt

import com.toy.hmacauthentication.infra.config.JwtProperties
import javax.crypto.spec.SecretKeySpec
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.security.oauth2.jose.jws.MacAlgorithm
import org.springframework.security.oauth2.jwt.JwtDecoder
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder

@Configuration
class JwtConfig {

  @Bean
  fun jwtDecoder(jwtProperties: JwtProperties): JwtDecoder =
    NimbusJwtDecoder.withSecretKey(SecretKeySpec(jwtProperties.secret.toByteArray(Charsets.UTF_8), "HmacSHA256"))
      .macAlgorithm(MacAlgorithm.HS256)
      .build()
}
