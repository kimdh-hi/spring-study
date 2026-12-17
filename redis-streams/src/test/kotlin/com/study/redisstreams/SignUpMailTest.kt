package com.study.redisstreams

import com.study.redisstreams.mail.MailSender
import com.study.redisstreams.mail.MailListener
import com.study.redisstreams.mail.SignUpMail
import com.study.redisstreams.user.SignUpRequest
import com.study.redisstreams.user.UserService
import org.junit.jupiter.api.Test
import org.mockito.Mockito.timeout
import org.mockito.Mockito.verify
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.context.annotation.Import
import org.springframework.data.redis.core.StringRedisTemplate
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean

@Import(RedisContainerConfig::class)
@SpringBootTest
class SignUpMailTest(
  @Autowired private val userService: UserService,
  @Autowired private val redis: StringRedisTemplate,
) {

  @MockitoSpyBean
  lateinit var mailSender: MailSender

  @Test
  fun `가입 시 메일 발송 후 ack`() {
    userService.signUp(SignUpRequest("ok@test.com", "kim"))

    verify(mailSender, timeout(5_000)).sendWelcome("ok@test.com", "kim")
    val deadline = System.currentTimeMillis() + 5_000
    while (redis.opsForStream<String, String>().pending(SignUpMail.STREAM, MailListener.GROUP).totalPendingMessages != 0L) {
      check(System.currentTimeMillis() < deadline) { "ack timeout" }
      Thread.sleep(100)
    }
  }
}
