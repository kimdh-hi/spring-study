package com.study.redisstreams.stream

import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.data.redis.connection.RedisConnectionFactory
import org.springframework.data.redis.connection.stream.MapRecord
import org.springframework.data.redis.stream.StreamMessageListenerContainer
import org.springframework.data.redis.stream.StreamMessageListenerContainer.StreamMessageListenerContainerOptions
import java.time.Duration

typealias StreamContainer = StreamMessageListenerContainer<String, MapRecord<String, String, String>>

@Configuration
class StreamConfig {

  @Bean
  fun streamContainer(connectionFactory: RedisConnectionFactory): StreamContainer =
    StreamMessageListenerContainer.create(
      connectionFactory,
      StreamMessageListenerContainerOptions.builder()
        .pollTimeout(Duration.ofSeconds(1))
        .autoStartup(true)
        .build(),
    )
}
