package com.toy.passwordencoder

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.context.properties.ConfigurationPropertiesScan
import org.springframework.boot.runApplication

@SpringBootApplication
@ConfigurationPropertiesScan
class PasswordEncoderApplication

fun main(args: Array<String>) {
  runApplication<PasswordEncoderApplication>(*args)
}
