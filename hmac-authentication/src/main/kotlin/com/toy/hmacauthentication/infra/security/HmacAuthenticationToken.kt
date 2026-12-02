package com.toy.hmacauthentication.infra.security

import org.springframework.security.authentication.AbstractAuthenticationToken

class HmacAuthenticationToken private constructor(
  private val principal: String,
  private val hmacRequest: HmacRequest?,
) : AbstractAuthenticationToken(emptyList()) {

  override fun getPrincipal(): String = principal

  override fun getCredentials(): HmacRequest? = hmacRequest

  override fun eraseCredentials() = Unit

  companion object {

    fun unauthenticated(hmacRequest: HmacRequest) =
      HmacAuthenticationToken(hmacRequest.hmacAuthorization.clientId, hmacRequest)

    fun authenticated(clientId: String) =
      HmacAuthenticationToken(clientId, null).apply { isAuthenticated = true }
  }
}
