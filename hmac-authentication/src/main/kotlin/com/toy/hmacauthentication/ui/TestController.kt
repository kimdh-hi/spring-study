package com.toy.hmacauthentication.ui

import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RestController

@RestController
class TestController {

  @PostMapping("/api/test")
  fun test(): String = "test"
}
