package com.toy.redisstreams.notification

import com.toy.redisstreams.common.stream.StreamHandler
import com.toy.redisstreams.common.stream.StreamType
import java.time.Duration
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Component

@Component
class MailSendHandler : StreamHandler<SendMailCommand> {

  private val logger = LoggerFactory.getLogger(javaClass)

  override val streamType = StreamType.MAIL_SEND
  override val messageType = SendMailCommand::class
  override val concurrency = 4
  override val maxAge: Duration = Duration.ofHours(24)

  override fun handle(message: SendMailCommand) {
    require(message.email.isNotBlank()) { "email is blank" }
    logger.info("Mail sent, subject={}", message.subject)
  }
}
