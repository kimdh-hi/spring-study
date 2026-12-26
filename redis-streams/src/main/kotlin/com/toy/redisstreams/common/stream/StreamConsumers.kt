package com.toy.redisstreams.common.stream

import jakarta.annotation.PreDestroy
import java.time.Duration
import org.slf4j.LoggerFactory
import org.springframework.core.task.SimpleAsyncTaskExecutor
import org.springframework.data.redis.connection.RedisStreamCommands.XDelOptions
import org.springframework.data.redis.connection.stream.Consumer
import org.springframework.data.redis.connection.stream.MapRecord
import org.springframework.data.redis.connection.stream.ReadOffset
import org.springframework.data.redis.connection.stream.StreamOffset
import org.springframework.data.redis.core.StringRedisTemplate
import org.springframework.data.redis.stream.StreamMessageListenerContainer
import org.springframework.data.redis.stream.StreamMessageListenerContainer.StreamReadRequest
import org.springframework.stereotype.Component
import tools.jackson.databind.json.JsonMapper

@Component
class StreamConsumers(
  streamHandlers: List<StreamHandler<*>>,
  private val streamMessageListenerContainer: StreamMessageListenerContainer<String, MapRecord<String, String, String>>,
  stringRedisTemplate: StringRedisTemplate,
  private val jsonMapper: JsonMapper,
  private val streamMetrics: StreamMetrics,
) {

  private val logger = LoggerFactory.getLogger(javaClass)
  private val streamOperations = stringRedisTemplate.opsForStream<String, String>()
  private val handlerExecutors = streamHandlers.associate { it.streamType to createHandlerExecutor(it) }

  init {
    streamHandlers.forEach {
      createGroup(it.streamType)
      subscribe(it)
    }
  }

  @PreDestroy
  fun close() {
    handlerExecutors.values.parallelStream().forEach { it.close() }
  }

  private fun createHandlerExecutor(handler: StreamHandler<*>) =
    SimpleAsyncTaskExecutor("stream-${handler.streamType.key}-").apply {
      setVirtualThreads(true)
      concurrencyLimit = handler.concurrency
      setTaskTerminationTimeout(Duration.ofSeconds(10).toMillis())
    }

  private fun subscribe(handler: StreamHandler<*>) {
    val handlerExecutor = handlerExecutors.getValue(handler.streamType)
    val streamReadRequest = StreamReadRequest
      .builder(StreamOffset.create(handler.streamType.key, ReadOffset.lastConsumed()))
      .consumer(Consumer.from(GROUP, "worker"))
      .autoAcknowledge(false) // true: NOACK(PEL 저장X), false: PEL 등록 후 직접 ACK 필요(XACKDEL은 PEL에 있는 메시지만 삭제)
      .cancelOnError { false }
      .errorHandler { recoverAfterPollFailure(handler.streamType, it) }
      .build()
    streamMessageListenerContainer.register(streamReadRequest) { record ->
      handlerExecutor.execute { process(handler, record) }
    }
  }

  private fun recoverAfterPollFailure(streamType: StreamType, failure: Throwable) {
    if (!streamMessageListenerContainer.isRunning) return
    logger.warn("stream {} polling failed, retrying", streamType.key, failure)
    Thread.sleep(Duration.ofSeconds(1))
    createGroup(streamType)
  }

  private fun createGroup(streamType: StreamType) {
    try {
      streamOperations.createGroup(streamType.key, ReadOffset.from("0"), GROUP)
    } catch (exception: Exception) {
      if (exception.cause?.message?.contains("BUSYGROUP") != true) {
        logger.warn("stream {} group not created", streamType.key, exception)
      }
    }
  }

  private fun <T : StreamMessage> process(handler: StreamHandler<T>, record: MapRecord<String, String, String>) {
    val outcome = if (isExpired(handler, record)) {
      logger.warn("stream {} message {} expired", handler.streamType.key, record.id)
      StreamOutcome.EXPIRED
    } else {
      handle(handler, record)
    }
    
    // XACKDEL: PEL 제거(XACK)와 stream 엔트리 삭제(XDEL)를 원자적으로 처리
    streamOperations.acknowledgeAndDelete(handler.streamType.key, GROUP, XDelOptions.defaults(), record.id)
    streamMetrics.record(handler.streamType, outcome)
  }

  private fun <T : StreamMessage> handle(
    handler: StreamHandler<T>,
    record: MapRecord<String, String, String>,
  ): StreamOutcome = try {
    handler.handle(jsonMapper.readValue(record.value[StreamPublisher.PAYLOAD_FIELD], handler.messageType.java))
    StreamOutcome.HANDLED
  } catch (exception: Exception) {
    logger.warn("stream {} message {} failed, cause={}", handler.streamType.key, record.id, exception.toString())
    StreamOutcome.FAILED
  }

  private fun isExpired(handler: StreamHandler<*>, record: MapRecord<String, String, String>): Boolean =
    System.currentTimeMillis() - requireNotNull(record.id.timestamp) > handler.maxAge.toMillis()

  companion object {
    const val GROUP = "redis-streams"
  }
}
