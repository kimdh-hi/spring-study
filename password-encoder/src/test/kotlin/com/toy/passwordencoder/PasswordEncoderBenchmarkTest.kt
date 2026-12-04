package com.toy.passwordencoder

import org.junit.jupiter.api.Test
import org.springframework.security.crypto.argon2.Argon2PasswordEncoder
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.security.crypto.password.Pbkdf2PasswordEncoder
import org.springframework.security.crypto.scrypt.SCryptPasswordEncoder
import kotlin.system.measureNanoTime

class PasswordEncoderBenchmarkTest {

  private val rawPassword = "password1234!"

  @Test
  fun `bcrypt cost 별 해시 소요 시간`() {
    (4..14).forEach { strength ->
      benchmark("bcrypt cost=$strength", BCryptPasswordEncoder(strength))
    }
  }

  @Test
  fun `알고리즘 별 해시 소요 시간`() {
    benchmark("bcrypt cost=10 (default)", BCryptPasswordEncoder())
    benchmark("bcrypt cost=12", BCryptPasswordEncoder(12))
    benchmark("argon2 v5_2 (m=4MiB,t=3)", Argon2PasswordEncoder.defaultsForSpringSecurity_v5_2())
    benchmark("argon2 v5_8 (m=16MiB,t=2)", Argon2PasswordEncoder.defaultsForSpringSecurity_v5_8())
    benchmark("argon2 OWASP (m=19MiB,t=2)", Argon2PasswordEncoder(16, 32, 1, 19456, 2))
    benchmark("argon2 (m=64MiB,t=3)", Argon2PasswordEncoder(16, 32, 1, 65536, 3))
    benchmark("scrypt v4_1 (N=2^14,r=8)", SCryptPasswordEncoder.defaultsForSpringSecurity_v4_1())
    benchmark("scrypt v5_8 (N=2^16,r=8)", SCryptPasswordEncoder.defaultsForSpringSecurity_v5_8())
    benchmark("pbkdf2 v5_8 (310k,SHA256)", Pbkdf2PasswordEncoder.defaultsForSpringSecurity_v5_8())
    benchmark(
      "pbkdf2 OWASP (600k,SHA256)",
      Pbkdf2PasswordEncoder("", 16, 600_000, Pbkdf2PasswordEncoder.SecretKeyFactoryAlgorithm.PBKDF2WithHmacSHA256),
    )
  }

  private fun benchmark(name: String, passwordEncoder: PasswordEncoder) {
    passwordEncoder.encode(rawPassword)
    val repeat = 3
    val nanos = (1..repeat).sumOf { measureNanoTime { passwordEncoder.encode(rawPassword) } }
    println("%-28s %8.1f ms".format(name, nanos / repeat / 1_000_000.0))
  }
}
