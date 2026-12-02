package com.toy.hmacauthentication.infra.config

import java.time.Duration
import org.springframework.boot.context.properties.ConfigurationProperties

@ConfigurationProperties("hmac")
data class HmacProperties(
  val allowedClockSkew: Duration,
  val clients: Map<String, String> = emptyMap(),
)
