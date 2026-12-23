package com.toy.redisstreams.support

import org.springframework.boot.test.context.TestConfiguration
import org.springframework.boot.testcontainers.service.connection.ServiceConnection
import org.springframework.context.annotation.Bean
import org.testcontainers.containers.GenericContainer

@TestConfiguration(proxyBeanMethods = false)
class RedisContainerConfig {

  @Bean
  @ServiceConnection(name = "redis")
  fun redisContainer(): GenericContainer<*> = GenericContainer("redis:8.10.1-alpine").withExposedPorts(6379)
}
