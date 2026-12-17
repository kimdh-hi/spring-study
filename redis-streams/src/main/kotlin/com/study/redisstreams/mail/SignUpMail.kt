package com.study.redisstreams.mail

data class SignUpMail(val email: String, val name: String) {
  companion object {
    const val STREAM = "mail:sign-up"
  }
}
