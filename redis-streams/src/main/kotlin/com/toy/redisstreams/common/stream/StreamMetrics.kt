package com.toy.redisstreams.common.stream

import io.micrometer.core.instrument.MeterRegistry
import org.springframework.stereotype.Component

enum class StreamOutcome(val tag: String) {
  PUBLISHED("published"),
  HANDLED("handled"),
  FAILED("failed"),
  EXPIRED("expired"),
}

@Component
class StreamMetrics(
  private val meterRegistry: MeterRegistry,
) {

  fun record(streamType: StreamType, outcome: StreamOutcome) {
    meterRegistry.counter("stream.messages", "stream", streamType.key, "outcome", outcome.tag).increment()
  }
}
