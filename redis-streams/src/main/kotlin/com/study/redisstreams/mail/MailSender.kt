package com.study.redisstreams.mail

import org.slf4j.LoggerFactory
import org.springframework.stereotype.Component

@Component
class MailSender {

  private val log = LoggerFactory.getLogger(javaClass)

  fun sendWelcome(email: String, name: String) {
    log.info("[MAIL] to={} subject=Welcome, {}", email, name)
  }
}
