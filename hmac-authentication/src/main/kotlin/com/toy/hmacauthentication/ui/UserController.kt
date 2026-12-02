package com.toy.hmacauthentication.ui

import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RestController

@RestController
class UserController {

  @GetMapping("/users/me")
  fun me(@AuthenticationPrincipal jwt: Jwt): UserResponse = UserResponse(requireNotNull(jwt.subject))

  data class UserResponse(val userId: String)
}
