package com.toy.redisstreams.common.stream

import java.time.Duration
import kotlin.reflect.KClass

enum class StreamType(val key: String) {
  MAIL_SEND("mail:send"),
  PUSH_SEND("push:send"),
}

interface StreamMessage {
  val streamType: StreamType
}

interface StreamHandler<T : StreamMessage> {
  val streamType: StreamType
  val messageType: KClass<T>
  val concurrency: Int
  val maxAge: Duration

  fun handle(message: T)
}
