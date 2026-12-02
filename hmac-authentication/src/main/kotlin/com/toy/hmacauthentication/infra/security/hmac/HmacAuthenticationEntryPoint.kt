package com.toy.hmacauthentication.infra.security.hmac

import com.toy.hmacauthentication.common.hmac.HmacSignature
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.http.HttpHeaders
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.security.core.AuthenticationException
import org.springframework.security.web.AuthenticationEntryPoint
import tools.jackson.databind.json.JsonMapper

class HmacAuthenticationEntryPoint(
  private val jsonMapper: JsonMapper,
) : AuthenticationEntryPoint {

  override fun commence(
    request: HttpServletRequest,
    response: HttpServletResponse,
    authException: AuthenticationException,
  ) {
    response.status = HttpStatus.UNAUTHORIZED.value()
    response.contentType = MediaType.APPLICATION_JSON_VALUE
    response.setHeader(HttpHeaders.WWW_AUTHENTICATE, HmacSignature.SCHEME)
    jsonMapper.writeValue(
      response.outputStream,
      mapOf(
        "status" to HttpStatus.UNAUTHORIZED.value(),
        "error" to HttpStatus.UNAUTHORIZED.reasonPhrase,
        "message" to (authException.message ?: "Authentication required"),
      ),
    )
  }
}
