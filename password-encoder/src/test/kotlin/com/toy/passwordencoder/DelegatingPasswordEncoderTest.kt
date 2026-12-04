package com.toy.passwordencoder

import org.junit.jupiter.api.Test
import org.springframework.security.crypto.argon2.Argon2PasswordEncoder
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder
import org.springframework.security.crypto.factory.PasswordEncoderFactories
import org.springframework.security.crypto.password.DelegatingPasswordEncoder
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DelegatingPasswordEncoderTest {

  private val rawPassword = "password1234!"

  @Test
  fun `PasswordEncoderFactories 기본 인코더는 bcrypt prefix 를 붙인다`() {
    val passwordEncoder = PasswordEncoderFactories.createDelegatingPasswordEncoder()

    val hash = passwordEncoder.encode(rawPassword)!!

    println(hash)
    assertTrue(hash.startsWith("{bcrypt}"))
    assertTrue(passwordEncoder.matches(rawPassword, hash))
  }

  @Test
  fun `prefix 로 알고리즘을 판별해 서로 다른 알고리즘 해시를 모두 검증한다`() {
    val passwordEncoder = PasswordEncoderFactories.createDelegatingPasswordEncoder()
    val bcryptHash = "{bcrypt}" + BCryptPasswordEncoder().encode(rawPassword)
    val argon2Hash = "{argon2@SpringSecurity_v5_8}" + Argon2PasswordEncoder.defaultsForSpringSecurity_v5_8().encode(rawPassword)

    assertTrue(passwordEncoder.matches(rawPassword, bcryptHash))
    assertTrue(passwordEncoder.matches(rawPassword, argon2Hash))
  }

  @Test
  fun `idForEncode 와 다른 prefix 해시는 upgradeEncoding 대상이다`() {
    val passwordEncoder = DelegatingPasswordEncoder(
      "argon2",
      mapOf(
        "bcrypt" to BCryptPasswordEncoder(),
        "argon2" to Argon2PasswordEncoder.defaultsForSpringSecurity_v5_8(),
      ),
    )
    val bcryptHash = "{bcrypt}" + BCryptPasswordEncoder().encode(rawPassword)
    val argon2Hash = passwordEncoder.encode(rawPassword)!!

    assertTrue(passwordEncoder.upgradeEncoding(bcryptHash))
    assertFalse(passwordEncoder.upgradeEncoding(argon2Hash))
  }

  @Test
  fun `bcrypt cost 를 올리면 낮은 cost 해시는 upgradeEncoding 대상이다`() {
    val passwordEncoder = BCryptPasswordEncoder(12)
    val cost10Hash = BCryptPasswordEncoder(10).encode(rawPassword)!!
    val cost12Hash = passwordEncoder.encode(rawPassword)!!

    assertTrue(passwordEncoder.matches(rawPassword, cost10Hash))
    assertTrue(passwordEncoder.upgradeEncoding(cost10Hash))
    assertFalse(passwordEncoder.upgradeEncoding(cost12Hash))
  }

  @Test
  fun `prefix 없는 레거시 해시는 defaultPasswordEncoderForMatches 로 검증한다`() {
    val legacyHash = BCryptPasswordEncoder().encode(rawPassword)!!
    val passwordEncoder = DelegatingPasswordEncoder("bcrypt", mapOf("bcrypt" to BCryptPasswordEncoder()))

    assertFailsWith<IllegalArgumentException> { passwordEncoder.matches(rawPassword, legacyHash) }

    passwordEncoder.setDefaultPasswordEncoderForMatches(BCryptPasswordEncoder())
    assertTrue(passwordEncoder.matches(rawPassword, legacyHash))
  }
}
