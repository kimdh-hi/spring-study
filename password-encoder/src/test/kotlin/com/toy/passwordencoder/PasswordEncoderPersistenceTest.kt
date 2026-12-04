package com.toy.passwordencoder

import com.toy.passwordencoder.member.Member
import com.toy.passwordencoder.member.MemberRepository
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.security.crypto.argon2.Argon2PasswordEncoder
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.security.crypto.password.Pbkdf2PasswordEncoder
import org.springframework.security.crypto.scrypt.SCryptPasswordEncoder
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@SpringBootTest
class PasswordEncoderPersistenceTest @Autowired constructor(
  private val memberRepository: MemberRepository,
  private val passwordEncoder: PasswordEncoder,
) {

  private val rawPassword = "password1234!"

  private val encoders = mapOf(
    "bcrypt" to BCryptPasswordEncoder(10),
    "argon2" to Argon2PasswordEncoder.defaultsForSpringSecurity_v5_8(),
    "scrypt" to SCryptPasswordEncoder.defaultsForSpringSecurity_v4_1(),
  )

  @ParameterizedTest
  @ValueSource(strings = ["bcrypt", "argon2", "scrypt"])
  fun `파라미터가 해시에 포함된 알고리즘은 앱 설정과 파라미터가 달라도 검증된다`(id: String) {
    val storedHash = saveAndLoad("self-describing-$id", "{$id}" + encoders.getValue(id).encode(rawPassword))

    assertTrue(passwordEncoder.matches(rawPassword, storedHash))
    assertTrue(passwordEncoder.upgradeEncoding(storedHash))
  }

  @Test
  fun `pbkdf2 는 해시에 iterations 가 없어 앱 설정과 다르면 검증에 실패한다`() {
    val iterations310kHash = saveAndLoad("pbkdf2-310k", "{pbkdf2}" + Pbkdf2PasswordEncoder.defaultsForSpringSecurity_v5_8().encode(rawPassword))
    val iterations600kHash = saveAndLoad(
      "pbkdf2-600k",
      "{pbkdf2}" + Pbkdf2PasswordEncoder("", 16, 600_000, Pbkdf2PasswordEncoder.SecretKeyFactoryAlgorithm.PBKDF2WithHmacSHA256).encode(rawPassword),
    )

    assertFalse(passwordEncoder.matches(rawPassword, iterations310kHash))
    assertTrue(passwordEncoder.matches(rawPassword, iterations600kHash))
  }

  private fun saveAndLoad(username: String, hash: String): String {
    val memberId = memberRepository.save(Member(username, hash)).id!!
    val storedHash = memberRepository.findById(memberId).orElseThrow().password
    println("%-20s length=%3d %s".format(username, storedHash.length, storedHash))
    return storedHash
  }
}
