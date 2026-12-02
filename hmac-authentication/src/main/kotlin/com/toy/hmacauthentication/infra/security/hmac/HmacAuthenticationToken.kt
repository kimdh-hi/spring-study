package com.toy.hmacauthentication.infra.security.hmac

import org.springframework.security.authentication.AbstractAuthenticationToken
import org.springframework.security.core.GrantedAuthority
import org.springframework.security.core.authority.SimpleGrantedAuthority

class HmacAuthenticationToken private constructor(
  private val principal: String,
  private val hmacRequest: HmacRequest?,
  authorities: Collection<GrantedAuthority>,
) : AbstractAuthenticationToken(authorities) {

  override fun getPrincipal(): String = principal

  override fun getCredentials(): HmacRequest? = hmacRequest

  override fun eraseCredentials() = Unit

  companion object {

    fun unauthenticated(hmacRequest: HmacRequest) =
      HmacAuthenticationToken(hmacRequest.hmacAuthorization.clientId, hmacRequest, emptyList())

    fun authenticated(clientId: String) =
      HmacAuthenticationToken(clientId, null, listOf(SimpleGrantedAuthority("CLIENT_$clientId")))
        .apply { isAuthenticated = true }
  }
}
