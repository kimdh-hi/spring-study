package com.toy.hmacauthentication.infra.security.hmac

import com.toy.hmacauthentication.common.hmac.HmacAuthorization
import jakarta.servlet.FilterChain
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.http.HttpHeaders
import org.springframework.security.authentication.AuthenticationManager
import org.springframework.security.authentication.BadCredentialsException
import org.springframework.security.core.AuthenticationException
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.security.web.AuthenticationEntryPoint
import org.springframework.web.filter.OncePerRequestFilter

class HmacAuthenticationFilter(
  private val authenticationManager: AuthenticationManager,
  private val authenticationEntryPoint: AuthenticationEntryPoint,
) : OncePerRequestFilter() {

  private val securityContextHolderStrategy = SecurityContextHolder.getContextHolderStrategy()

  override fun doFilterInternal(
    request: HttpServletRequest,
    response: HttpServletResponse,
    filterChain: FilterChain,
  ) {
    /**
     * POST /api/test HTTP/1.1
     * Host: localhost:8080
     * Content-Type: application/json
     * Authorization: HMAC-SHA256 clientId="service-a", timestamp="1796198400", signature="e7aiMYXakk0MLjoV9xw2sV9et6djnVe808pg9Q7m20U="
     */
    val header = request.getHeader(HttpHeaders.AUTHORIZATION)
    if (header == null) {
      filterChain.doFilter(request, response)
      return
    }

    val cachedBodyHttpServletRequest = CachedBodyHttpServletRequest(request)
    try {
      val hmacAuthorization = HmacAuthorization.parse(header)
        ?: throw BadCredentialsException("Malformed HMAC authorization header")
      val authentication = authenticationManager.authenticate(
        HmacAuthenticationToken.unauthenticated(HmacRequest.of(hmacAuthorization, cachedBodyHttpServletRequest)),
      )
      securityContextHolderStrategy.context = securityContextHolderStrategy.createEmptyContext().apply { this.authentication = authentication }
    } catch (e: AuthenticationException) {
      securityContextHolderStrategy.clearContext()
      authenticationEntryPoint.commence(cachedBodyHttpServletRequest, response, e)
      return
    }

    filterChain.doFilter(cachedBodyHttpServletRequest, response)
  }
}
