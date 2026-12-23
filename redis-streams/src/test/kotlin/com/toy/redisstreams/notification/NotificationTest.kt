package com.toy.redisstreams.notification

import com.toy.redisstreams.support.RedisContainerConfig
import org.junit.jupiter.api.Test
import org.mockito.Mockito.timeout
import org.mockito.Mockito.verify
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.context.annotation.Import
import org.springframework.http.MediaType
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.post

@SpringBootTest
@AutoConfigureMockMvc
@Import(RedisContainerConfig::class)
class NotificationTest {

  @Autowired
  private lateinit var mockMvc: MockMvc

  @MockitoSpyBean
  private lateinit var mailSendHandler: MailSendHandler

  @MockitoSpyBean
  private lateinit var pushSendHandler: PushSendHandler

  @Test
  fun `메일과 푸시 요청은 접수 후 각 핸들러가 처리`() {
    request("/mails", """{"email":"user@example.com","subject":"hello"}""")
    request("/pushes", """{"deviceToken":"token","title":"hello"}""")

    verify(mailSendHandler, timeout(10_000)).handle(SendMailCommand("user@example.com", "hello"))
    verify(pushSendHandler, timeout(10_000)).handle(SendPushCommand("token", "hello"))
  }

  private fun request(path: String, body: String) {
    mockMvc.post(path) {
      contentType = MediaType.APPLICATION_JSON
      content = body
    }.andExpect { status { isAccepted() } }
  }
}
