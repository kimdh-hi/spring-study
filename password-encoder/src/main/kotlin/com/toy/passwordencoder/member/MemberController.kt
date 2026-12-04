package com.toy.passwordencoder.member

import org.springframework.security.core.Authentication
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/members")
class MemberController(
  private val memberService: MemberService,
) {

  @PostMapping("/sign-up")
  fun signUp(@RequestBody signUpRequest: SignUpRequest): MemberResponse =
    MemberResponse.from(memberService.signUp(signUpRequest.username, signUpRequest.password))

  @GetMapping("/me")
  fun me(authentication: Authentication): MemberResponse =
    MemberResponse.from(memberService.find(authentication.name))
}

data class SignUpRequest(
  val username: String,
  val password: String,
)

data class MemberResponse(
  val username: String,
  val passwordHash: String,
) {
  companion object {
    fun from(member: Member) = MemberResponse(member.username, member.password)
  }
}
