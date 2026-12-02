package com.toy.hmacauthentication.infra.security.hmac

import jakarta.servlet.ReadListener
import jakarta.servlet.ServletInputStream
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletRequestWrapper
import java.io.BufferedReader
import java.io.ByteArrayInputStream
import java.io.InputStreamReader
import java.nio.charset.Charset

class CachedBodyHttpServletRequest(
  request: HttpServletRequest,
) : HttpServletRequestWrapper(request) {

  val body: ByteArray = request.inputStream.readAllBytes()

  override fun getInputStream(): ServletInputStream {
    val input = ByteArrayInputStream(body)
    return object : ServletInputStream() {
      override fun read(): Int = input.read()
      override fun read(b: ByteArray, off: Int, len: Int): Int = input.read(b, off, len)
      override fun isFinished(): Boolean = input.available() == 0
      override fun isReady(): Boolean = true
      override fun setReadListener(listener: ReadListener) = throw UnsupportedOperationException()
    }
  }

  override fun getReader(): BufferedReader =
    BufferedReader(InputStreamReader(inputStream, characterEncoding?.let(Charset::forName) ?: Charsets.UTF_8))
}
