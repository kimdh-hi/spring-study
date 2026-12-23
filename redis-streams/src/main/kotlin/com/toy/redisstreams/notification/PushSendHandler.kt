package com.toy.redisstreams.notification

import com.toy.redisstreams.common.stream.StreamHandler
import com.toy.redisstreams.common.stream.StreamType
import java.time.Duration
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Component

@Component
class PushSendHandler : StreamHandler<SendPushCommand> {

  private val logger = LoggerFactory.getLogger(javaClass)

  override val streamType = StreamType.PUSH_SEND
  override val messageType = SendPushCommand::class
  override val concurrency = 16
  override val maxAge: Duration = Duration.ofHours(1)

  override fun handle(message: SendPushCommand) {
    require(message.deviceToken.isNotBlank()) { "deviceToken is blank" }
    logger.info("Push sent, title={}", message.title)
  }
}
