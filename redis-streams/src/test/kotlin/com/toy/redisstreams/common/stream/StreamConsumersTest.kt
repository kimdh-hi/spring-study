package com.toy.redisstreams.common.stream

import com.toy.redisstreams.support.RedisContainerConfig
import io.micrometer.core.instrument.simple.SimpleMeterRegistry
import java.time.Duration
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.awaitility.Awaitility.await
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.data.redis.test.autoconfigure.DataRedisTest
import org.springframework.context.annotation.Import
import org.springframework.data.redis.connection.stream.MapRecord
import org.springframework.data.redis.connection.stream.RecordId
import org.springframework.data.redis.connection.stream.StreamRecords
import org.springframework.data.redis.core.StringRedisTemplate
import org.springframework.data.redis.stream.StreamMessageListenerContainer
import tools.jackson.module.kotlin.jacksonMapperBuilder

@DataRedisTest
@Import(RedisContainerConfig::class)
class StreamConsumersTest {

  @Autowired
  private lateinit var stringRedisTemplate: StringRedisTemplate

  private val stream = StreamType.MAIL_SEND.key
  private val jsonMapper = jacksonMapperBuilder().build()
  private val meterRegistry = SimpleMeterRegistry()
  private val streamMetrics = StreamMetrics(meterRegistry)
  private val streamPublisher by lazy { StreamPublisher(stringRedisTemplate, jsonMapper, streamMetrics) }
  private val handledMessages = CopyOnWriteArrayList<TestMessage>()
  private val closeActions = mutableListOf<() -> Unit>()

  @BeforeEach
  fun reset() {
    stringRedisTemplate.delete(stream)
  }

  @AfterEach
  fun close() {
    closeActions.forEach { it() }
  }

  @Test
  fun `소비 시작 전후에 발행한 메시지를 모두 처리하고 삭제`() {
    streamPublisher.publish(TestMessage("before"))
    startConsumers()
    streamPublisher.publish(TestMessage("after"))

    await().until { handledMessages.size == 2 && length() == 0L }
    assertEquals(setOf(TestMessage("before"), TestMessage("after")), handledMessages.toSet())
    await().until { count(StreamOutcome.PUBLISHED) == 2.0 && count(StreamOutcome.HANDLED) == 2.0 }
    assertEquals(0L, pendingCount())
  }

  @Test
  fun `실패한 메시지와 역직렬화할 수 없는 메시지는 재전달 없이 삭제`() {
    val brokenAttempts = AtomicInteger()
    startConsumers {
      if (it.label == "broken") {
        brokenAttempts.incrementAndGet()
        error("boom")
      }
      handledMessages += it
    }

    streamPublisher.publish(TestMessage("broken"))
    stringRedisTemplate.opsForStream<String, String>().add(stream, mapOf(StreamPublisher.PAYLOAD_FIELD to "not-json"))
    streamPublisher.publish(TestMessage("ok"))

    await().until { brokenAttempts.get() == 1 && handledMessages.size == 1 && length() == 0L }
    Thread.sleep(2_500)
    assertEquals(1, brokenAttempts.get())
    assertEquals(listOf(TestMessage("ok")), handledMessages.toList())
    assertEquals(2.0, count(StreamOutcome.FAILED))
    assertEquals(1.0, count(StreamOutcome.HANDLED))
    assertEquals(0L, length())
    assertEquals(0L, pendingCount())
  }

  @Test
  fun `maxAge가 지난 메시지는 핸들러 호출 없이 삭제`() {
    val expiredRecord = StreamRecords
      .string(mapOf(StreamPublisher.PAYLOAD_FIELD to jsonMapper.writeValueAsString(TestMessage("expired"))))
      .withStreamKey(stream)
      .withId(RecordId.of(System.currentTimeMillis() - Duration.ofMinutes(2).toMillis(), 0))
    stringRedisTemplate.opsForStream<String, String>().add(expiredRecord)
    streamPublisher.publish(TestMessage("fresh"))
    startConsumers()

    await().until { handledMessages.size == 1 && length() == 0L }
    assertEquals(listOf(TestMessage("fresh")), handledMessages.toList())
    await().until { count(StreamOutcome.EXPIRED) == 1.0 && count(StreamOutcome.HANDLED) == 1.0 }
  }

  @Test
  fun `concurrency만큼만 동시에 처리`() {
    val release = CountDownLatch(1)
    val twoStarted = CountDownLatch(2)
    val threeStarted = CountDownLatch(3)
    startConsumers(concurrency = 2) {
      twoStarted.countDown()
      threeStarted.countDown()
      release.await()
      handledMessages += it
    }

    try {
      repeat(3) { streamPublisher.publish(TestMessage("blocked-$it")) }
      assertTrue(twoStarted.await(10, TimeUnit.SECONDS))
      assertFalse(threeStarted.await(300, TimeUnit.MILLISECONDS))
    } finally {
      release.countDown()
    }
    await().until { handledMessages.size == 3 && length() == 0L }
  }

  @Test
  fun `stream이 삭제되어도 소비 그룹을 다시 만들고 소비 재개`() {
    startConsumers()
    streamPublisher.publish(TestMessage("first"))
    await().until { handledMessages.size == 1 && length() == 0L }

    stringRedisTemplate.delete(stream)
    streamPublisher.publish(TestMessage("second"))

    await().until { handledMessages.size == 2 && length() == 0L }
  }

  @Test
  fun `컨테이너가 멈추면 새 메시지는 stream에 보존`() {
    val streamMessageListenerContainer = startConsumers()
    streamPublisher.publish(TestMessage("first"))
    await().until { handledMessages.size == 1 && length() == 0L }

    streamMessageListenerContainer.stop()
    Thread.sleep(2_500)
    streamPublisher.publish(TestMessage("second"))
    Thread.sleep(2_500)

    assertEquals(listOf(TestMessage("first")), handledMessages.toList())
    assertEquals(1L, length())
    assertEquals(0L, pendingCount())
  }

  @Test
  fun `종료 시 처리 중인 메시지 완료까지 대기`() {
    val started = CountDownLatch(1)
    startConsumers {
      started.countDown()
      Thread.sleep(1_000)
      handledMessages += it
    }
    streamPublisher.publish(TestMessage("slow"))
    assertTrue(started.await(10, TimeUnit.SECONDS))
    assertEquals(1L, pendingCount())

    close()

    assertEquals(listOf(TestMessage("slow")), handledMessages.toList())
    assertEquals(0L, length())
    assertEquals(0L, pendingCount())
  }

  private fun startConsumers(
    concurrency: Int = 4,
    action: (TestMessage) -> Unit = { handledMessages += it },
  ): StreamMessageListenerContainer<String, MapRecord<String, String, String>> {
    val streamMessageListenerContainer =
      StreamConfig().streamMessageListenerContainer(requireNotNull(stringRedisTemplate.connectionFactory))
    val streamConsumers = StreamConsumers(
      listOf(TestHandler(concurrency, action)),
      streamMessageListenerContainer,
      stringRedisTemplate,
      jsonMapper,
      streamMetrics,
    )
    closeActions += {
      streamMessageListenerContainer.stop()
      streamConsumers.close()
    }
    streamMessageListenerContainer.start()
    return streamMessageListenerContainer
  }

  private fun length(): Long = stringRedisTemplate.opsForStream<String, String>().size(stream) ?: 0

  private fun pendingCount(): Long =
    stringRedisTemplate.opsForStream<String, String>().pending(stream, StreamConsumers.GROUP)?.totalPendingMessages ?: 0

  private fun count(outcome: StreamOutcome): Double =
    meterRegistry.counter("stream.messages", "stream", stream, "outcome", outcome.tag).count()

  data class TestMessage(val label: String) : StreamMessage {
    override val streamType: StreamType get() = StreamType.MAIL_SEND
  }

  private class TestHandler(
    override val concurrency: Int,
    private val action: (TestMessage) -> Unit,
  ) : StreamHandler<TestMessage> {
    override val streamType = StreamType.MAIL_SEND
    override val messageType = TestMessage::class
    override val maxAge: Duration = Duration.ofMinutes(1)

    override fun handle(message: TestMessage) = action(message)
  }
}
