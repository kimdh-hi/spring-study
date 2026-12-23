package com.toy.redisstreams.notification

import com.toy.redisstreams.common.stream.StreamMessage
import com.toy.redisstreams.common.stream.StreamType

data class SendPushCommand(
  val deviceToken: String,
  val title: String,
) : StreamMessage {

  override val streamType: StreamType get() = StreamType.PUSH_SEND
}
