package com.toy.passwordencoder.infra.security

import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.security.crypto.argon2.Argon2PasswordEncoder
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder
import org.springframework.security.crypto.password.DelegatingPasswordEncoder
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.security.crypto.password.Pbkdf2PasswordEncoder
import org.springframework.security.crypto.scrypt.SCryptPasswordEncoder

@Configuration
class PasswordEncoderConfig {

  @Bean
  fun passwordEncoder(passwordEncoderProperties: PasswordEncoderProperties): PasswordEncoder {
    val bcrypt = passwordEncoderProperties.bcrypt
    val argon2 = passwordEncoderProperties.argon2
    val scrypt = passwordEncoderProperties.scrypt
    val pbkdf2 = passwordEncoderProperties.pbkdf2
    val bCryptPasswordEncoder = BCryptPasswordEncoder(bcrypt.strength)
    val encoders = mapOf(
      "bcrypt" to bCryptPasswordEncoder,
      "argon2" to Argon2PasswordEncoder(
        argon2.saltLength,
        argon2.hashLength,
        argon2.parallelism,
        argon2.memory,
        argon2.iterations,
      ),
      "scrypt" to SCryptPasswordEncoder(
        scrypt.cpuCost,
        scrypt.memoryCost,
        scrypt.parallelization,
        scrypt.keyLength,
        scrypt.saltLength,
      ),
      "pbkdf2" to Pbkdf2PasswordEncoder(
        pbkdf2.secret,
        pbkdf2.saltLength,
        pbkdf2.iterations,
        pbkdf2.algorithm,
      ),
    )
    return DelegatingPasswordEncoder(passwordEncoderProperties.idForEncode, encoders).apply {
      setDefaultPasswordEncoderForMatches(bCryptPasswordEncoder)
    }
  }
}
