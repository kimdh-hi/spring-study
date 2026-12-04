package com.toy.passwordencoder

import com.toy.passwordencoder.member.Member
import com.toy.passwordencoder.member.MemberRepository
import org.hamcrest.Matchers.startsWith
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.http.MediaType
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.post
import kotlin.test.assertTrue

@SpringBootTest
@AutoConfigureMockMvc
class MemberAuthenticationTest @Autowired constructor(
  private val mockMvc: MockMvc,
  private val memberRepository: MemberRepository,
) {

  private val rawPassword = "password1234!"

  @Test
  fun `회원가입 시 idForEncode 알고리즘으로 저장되고 HTTP Basic 인증에 성공한다`() {
    mockMvc.post("/members/sign-up") {
      contentType = MediaType.APPLICATION_JSON
      content = """{"username":"sign-up-user","password":"$rawPassword"}"""
    }.andExpect {
      status { isOk() }
      jsonPath("$.passwordHash") { value(startsWith("{argon2}")) }
    }

    mockMvc.get("/members/me") {
      with(httpBasic("sign-up-user", rawPassword))
    }.andExpect {
      status { isOk() }
    }
  }

  @Test
  fun `비밀번호가 틀리면 401 응답한다`() {
    memberRepository.save(Member("wrong-password-user", "{bcrypt}" + BCryptPasswordEncoder().encode(rawPassword)))

    mockMvc.get("/members/me") {
      with(httpBasic("wrong-password-user", "wrong-password"))
    }.andExpect {
      status { isUnauthorized() }
    }
  }

  @Test
  fun `bcrypt 레거시 해시는 로그인 성공 시 argon2 로 재해싱된다`() {
    memberRepository.save(Member("legacy-bcrypt-user", "{bcrypt}" + BCryptPasswordEncoder().encode(rawPassword)))

    mockMvc.get("/members/me") {
      with(httpBasic("legacy-bcrypt-user", rawPassword))
    }.andExpect {
      status { isOk() }
    }

    val upgradedHash = memberRepository.findByUsername("legacy-bcrypt-user")!!.password
    println(upgradedHash)
    assertTrue(upgradedHash.startsWith("{argon2}"))
  }

  @Test
  fun `prefix 없는 레거시 bcrypt 해시도 로그인 후 argon2 로 재해싱된다`() {
    memberRepository.save(Member("legacy-no-prefix-user", BCryptPasswordEncoder().encode(rawPassword)!!))

    mockMvc.get("/members/me") {
      with(httpBasic("legacy-no-prefix-user", rawPassword))
    }.andExpect {
      status { isOk() }
    }

    assertTrue(memberRepository.findByUsername("legacy-no-prefix-user")!!.password.startsWith("{argon2}"))
  }
}
