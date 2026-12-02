package com.toy.hmacauthentication.infra.config

import org.springframework.boot.context.properties.ConfigurationProperties

@ConfigurationProperties("jwt")
data class JwtProperties(
  val secret: String,
)
