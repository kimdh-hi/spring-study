package com.toy.hmacauthentication.ui

import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RestController

@RestController
class InternalController {

  @PostMapping("/internal/service-a")
  fun serviceA(): String = "service-a"

  @PostMapping("/internal/service-b")
  fun serviceB(): String = "service-b"
}
