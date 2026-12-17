package com.study.redisstreams.stream

import tools.jackson.databind.json.JsonMapper

abstract class StreamHandler<T : Any>(
  val stream: String,
  val group: String,
  private val type: Class<T>,
) {
  abstract fun handle(message: T)

  fun handleJson(json: JsonMapper, payload: String) = handle(json.readValue(payload, type))
}
