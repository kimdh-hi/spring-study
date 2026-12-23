package com.toy.redisstreams.notification

import com.toy.redisstreams.common.stream.StreamPublisher
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController

@RestController
class NotificationController(
  private val streamPublisher: StreamPublisher,
) {

  @PostMapping("/mails")
  @ResponseStatus(HttpStatus.ACCEPTED)
  fun sendMail(@RequestBody sendMailCommand: SendMailCommand) = streamPublisher.publish(sendMailCommand)

  @PostMapping("/pushes")
  @ResponseStatus(HttpStatus.ACCEPTED)
  fun sendPush(@RequestBody sendPushCommand: SendPushCommand) = streamPublisher.publish(sendPushCommand)
}
