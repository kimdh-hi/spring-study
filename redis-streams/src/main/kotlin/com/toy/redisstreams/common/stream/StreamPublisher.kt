package com.toy.redisstreams.common.stream

import org.springframework.data.redis.connection.RedisStreamCommands.TrimOptions
import org.springframework.data.redis.connection.RedisStreamCommands.XAddOptions
import org.springframework.data.redis.connection.stream.StreamRecords
import org.springframework.data.redis.core.StringRedisTemplate
import org.springframework.stereotype.Component
import tools.jackson.databind.json.JsonMapper

@Component
class StreamPublisher(
  private val stringRedisTemplate: StringRedisTemplate,
  private val jsonMapper: JsonMapper,
  private val streamMetrics: StreamMetrics,
) {

  fun publish(message: StreamMessage) {
    val record = StreamRecords
      .string(mapOf(PAYLOAD_FIELD to jsonMapper.writeValueAsString(message)))
      .withStreamKey(message.streamType.key)
    stringRedisTemplate.opsForStream<String, String>()
      .add(record, XAddOptions.trim(TrimOptions.maxLen(50_000).approximate()))
    streamMetrics.record(message.streamType, StreamOutcome.PUBLISHED)
  }

  companion object {
    const val PAYLOAD_FIELD = "payload"
  }
}
