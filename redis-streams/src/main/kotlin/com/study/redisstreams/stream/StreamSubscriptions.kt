package com.study.redisstreams.stream

import org.slf4j.LoggerFactory
import org.springframework.data.redis.connection.stream.Consumer
import org.springframework.data.redis.connection.stream.MapRecord
import org.springframework.data.redis.connection.stream.ReadOffset
import org.springframework.data.redis.connection.stream.StreamOffset
import org.springframework.data.redis.core.StringRedisTemplate
import org.springframework.stereotype.Component
import tools.jackson.databind.json.JsonMapper
import java.net.InetAddress

@Component
class StreamSubscriptions(
  private val container: StreamContainer,
  private val redis: StringRedisTemplate,
  private val json: JsonMapper,
  handlers: List<StreamHandler<*>>,
) {

  private val log = LoggerFactory.getLogger(javaClass)
  private val consumerName = InetAddress.getLocalHost().hostName

  init {
    handlers.forEach { subscribe(it) }
  }

  private fun subscribe(handler: StreamHandler<*>) {
    createGroupIfAbsent(handler.stream, handler.group)

    val consumer = Consumer.from(handler.group, consumerName)
    val offset = StreamOffset.create(handler.stream, ReadOffset.lastConsumed())
    container.receive(consumer, offset) { record -> onMessage(handler, record) }
  }

  private fun onMessage(handler: StreamHandler<*>, record: MapRecord<String, String, String>) {
    try {
      handler.handleJson(json, record.value.getValue(StreamPublisher.PAYLOAD))
      redis.opsForStream<String, String>().acknowledge(handler.group, record)
    } catch (e: Exception) {
      log.warn("Failed to handle stream={} id={}: {}", handler.stream, record.id, e.message)
    }
  }

  private fun createGroupIfAbsent(stream: String, group: String) {
    val ops = redis.opsForStream<String, String>()
    val exists = redis.hasKey(stream) && ops.groups(stream).any { it.groupName() == group }
    if (!exists) ops.createGroup(stream, ReadOffset.from("0"), group)
  }
}
