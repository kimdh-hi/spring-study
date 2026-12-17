package com.study.redisstreams

import org.springframework.boot.test.context.TestConfiguration
import org.springframework.boot.testcontainers.service.connection.ServiceConnection
import org.springframework.context.annotation.Bean
import org.testcontainers.containers.GenericContainer
import org.testcontainers.utility.DockerImageName

@TestConfiguration(proxyBeanMethods = false)
class RedisContainerConfig {

  @Bean
  @ServiceConnection(name = "redis")
  fun redisContainer(): GenericContainer<*> =
    GenericContainer(DockerImageName.parse("redis:7.4")).withExposedPorts(6379)
}
