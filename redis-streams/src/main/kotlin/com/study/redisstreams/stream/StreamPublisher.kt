package com.study.redisstreams.stream

import org.springframework.data.redis.connection.RedisStreamCommands.XAddOptions
import org.springframework.data.redis.core.StringRedisTemplate
import org.springframework.stereotype.Component
import org.springframework.transaction.support.TransactionSynchronization
import org.springframework.transaction.support.TransactionSynchronizationManager
import tools.jackson.databind.json.JsonMapper

@Component
class StreamPublisher(
  private val redis: StringRedisTemplate,
  private val json: JsonMapper,
) {

  fun publish(stream: String, event: Any) {
    if (!TransactionSynchronizationManager.isSynchronizationActive()) return add(stream, event)
    TransactionSynchronizationManager.registerSynchronization(object : TransactionSynchronization {
      override fun afterCommit() = add(stream, event)
    })
  }

  private fun add(stream: String, event: Any) {
    redis.opsForStream<String, String>().add(
      stream,
      mapOf(PAYLOAD to json.writeValueAsString(event)),
      XAddOptions.maxlen(10_000).approximateTrimming(true),
    )
  }

  companion object {
    const val PAYLOAD = "payload"
  }
}
