package com.toy.passwordencoder.member

import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class MemberService(
  private val memberRepository: MemberRepository,
  private val passwordEncoder: PasswordEncoder,
) {

  @Transactional
  fun signUp(username: String, rawPassword: String): Member =
    memberRepository.save(Member(username, passwordEncoder.encode(rawPassword)!!))

  @Transactional(readOnly = true)
  fun find(username: String): Member =
    memberRepository.findByUsername(username) ?: throw NoSuchElementException(username)
}
