package com.study.redisstreams.user

import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RestController

@RestController
class UserController(private val userService: UserService) {

  @PostMapping("/users")
  fun signUp(@RequestBody request: SignUpRequest) = mapOf("id" to userService.signUp(request))
}
