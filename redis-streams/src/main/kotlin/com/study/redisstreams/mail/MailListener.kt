package com.study.redisstreams.mail

import com.study.redisstreams.stream.StreamHandler
import org.springframework.stereotype.Component

@Component
class MailListener(
  private val mailSender: MailSender,
) : StreamHandler<SignUpMail>(SignUpMail.STREAM, GROUP, SignUpMail::class.java) {

  override fun handle(event: SignUpMail) {
    mailSender.sendWelcome(event.email, event.name)
  }

  companion object {
    const val GROUP = "mail-sender"
  }
}
