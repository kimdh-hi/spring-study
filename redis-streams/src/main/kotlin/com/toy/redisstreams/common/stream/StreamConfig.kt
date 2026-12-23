package com.toy.redisstreams.common.stream

import java.time.Duration
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.core.task.SimpleAsyncTaskExecutor
import org.springframework.data.redis.connection.RedisConnectionFactory
import org.springframework.data.redis.connection.stream.MapRecord
import org.springframework.data.redis.stream.StreamMessageListenerContainer
import org.springframework.data.redis.stream.StreamMessageListenerContainer.StreamMessageListenerContainerOptions

@Configuration
class StreamConfig {

  @Bean
  fun streamMessageListenerContainer(
    redisConnectionFactory: RedisConnectionFactory,
  ): StreamMessageListenerContainer<String, MapRecord<String, String, String>> {
    val options = StreamMessageListenerContainerOptions.builder()
      .pollTimeout(Duration.ofSeconds(2))
      .batchSize(16)
      .executor(SimpleAsyncTaskExecutor("stream-poll-").apply { setVirtualThreads(true) })
      .build()
    return StreamMessageListenerContainer.create(redisConnectionFactory, options)
  }
}
