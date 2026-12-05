package com.toy.passwordencoder

import org.junit.jupiter.api.Test
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class BCryptPasswordEncoderTest {

  private val rawPassword = "password1234!"

  @Test
  fun `bcrypt cost 를 올리면 낮은 cost 해시는 upgradeEncoding 대상이다`() {
    val passwordEncoder = BCryptPasswordEncoder(12)
    val cost10Hash = BCryptPasswordEncoder(10).encode(rawPassword)!!
    val cost12Hash = passwordEncoder.encode(rawPassword)!!

    assertTrue(passwordEncoder.matches(rawPassword, cost10Hash))
    assertTrue(passwordEncoder.upgradeEncoding(cost10Hash))
    assertFalse(passwordEncoder.upgradeEncoding(cost12Hash))
  }
}
