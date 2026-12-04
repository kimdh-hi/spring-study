package com.toy.passwordencoder.member

import org.springframework.security.core.userdetails.User
import org.springframework.security.core.userdetails.UserDetails
import org.springframework.security.core.userdetails.UserDetailsPasswordService
import org.springframework.security.core.userdetails.UserDetailsService
import org.springframework.security.core.userdetails.UsernameNotFoundException
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class MemberUserDetailsService(
  private val memberRepository: MemberRepository,
) : UserDetailsService, UserDetailsPasswordService {

  @Transactional(readOnly = true)
  override fun loadUserByUsername(username: String): UserDetails {
    val member = memberRepository.findByUsername(username) ?: throw UsernameNotFoundException(username)
    return User.withUsername(member.username).password(member.password).build()
  }

  @Transactional
  override fun updatePassword(user: UserDetails, newPassword: String?): UserDetails {
    val member = memberRepository.findByUsername(user.username) ?: throw UsernameNotFoundException(user.username)
    member.changePassword(requireNotNull(newPassword))
    return User.withUserDetails(user).password(newPassword).build()
  }
}
