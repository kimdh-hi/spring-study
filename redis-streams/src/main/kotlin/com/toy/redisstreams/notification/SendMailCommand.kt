package com.toy.redisstreams.notification

import com.toy.redisstreams.common.stream.StreamMessage
import com.toy.redisstreams.common.stream.StreamType

data class SendMailCommand(
  val email: String,
  val subject: String,
) : StreamMessage {

  override val streamType: StreamType get() = StreamType.MAIL_SEND
}
