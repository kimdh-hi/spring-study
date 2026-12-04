package com.toy.passwordencoder.infra.security

import org.springframework.boot.context.properties.ConfigurationProperties
import org.springframework.security.crypto.password.Pbkdf2PasswordEncoder

@ConfigurationProperties("password-encoder")
data class PasswordEncoderProperties(
  val idForEncode: String,
  val bcrypt: Bcrypt,
  val argon2: Argon2,
  val scrypt: Scrypt,
  val pbkdf2: Pbkdf2,
) {
  data class Bcrypt(
    val strength: Int,
  )

  data class Argon2(
    val saltLength: Int,
    val hashLength: Int,
    val parallelism: Int,
    val memory: Int,
    val iterations: Int,
  )

  data class Scrypt(
    val cpuCost: Int,
    val memoryCost: Int,
    val parallelization: Int,
    val keyLength: Int,
    val saltLength: Int,
  )

  data class Pbkdf2(
    val secret: String,
    val saltLength: Int,
    val iterations: Int,
    val algorithm: Pbkdf2PasswordEncoder.SecretKeyFactoryAlgorithm,
  )
}
