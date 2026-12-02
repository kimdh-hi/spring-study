package com.toy.hmacauthentication

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.context.properties.ConfigurationPropertiesScan
import org.springframework.boot.runApplication

@SpringBootApplication
@ConfigurationPropertiesScan
class HmacAuthenticationApplication

fun main(args: Array<String>) {
  runApplication<HmacAuthenticationApplication>(*args)
}
