package com.toy.hmacauthentication.infra.security

import com.toy.hmacauthentication.infra.security.hmac.HmacAuthenticationEntryPoint
import com.toy.hmacauthentication.infra.security.hmac.HmacAuthenticationFilter
import com.toy.hmacauthentication.infra.security.hmac.HmacAuthenticationProvider
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.core.annotation.Order
import org.springframework.security.authentication.ProviderManager
import org.springframework.security.config.annotation.web.builders.HttpSecurity
import org.springframework.security.config.annotation.web.invoke
import org.springframework.security.config.http.SessionCreationPolicy
import org.springframework.security.web.SecurityFilterChain
import org.springframework.security.web.authentication.AnonymousAuthenticationFilter
import tools.jackson.databind.json.JsonMapper

@Configuration
class SecurityConfig {

  @Bean
  @Order(1)
  fun hmacSecurityFilterChain(
    http: HttpSecurity,
    hmacAuthenticationProvider: HmacAuthenticationProvider,
    jsonMapper: JsonMapper,
  ): SecurityFilterChain {
    val hmacAuthenticationEntryPoint = HmacAuthenticationEntryPoint(jsonMapper)
    val hmacAuthenticationFilter = HmacAuthenticationFilter(
      ProviderManager(hmacAuthenticationProvider),
      hmacAuthenticationEntryPoint,
    )
    http {
      securityMatcher("/internal/**")
      csrf { disable() }
      httpBasic { disable() }
      formLogin { disable() }
      sessionManagement { sessionCreationPolicy = SessionCreationPolicy.STATELESS }
      authorizeHttpRequests {
        authorize("/internal/service-a", hasAuthority("CLIENT_service-a"))
        authorize("/internal/service-b", hasAuthority("CLIENT_service-b"))
        authorize(anyRequest, authenticated)
      }
      exceptionHandling { authenticationEntryPoint = hmacAuthenticationEntryPoint }
      addFilterBefore<AnonymousAuthenticationFilter>(hmacAuthenticationFilter)
    }
    return http.build()
  }

  @Bean
  @Order(2)
  fun jwtSecurityFilterChain(http: HttpSecurity): SecurityFilterChain {
    http {
      csrf { disable() }
      httpBasic { disable() }
      formLogin { disable() }
      sessionManagement { sessionCreationPolicy = SessionCreationPolicy.STATELESS }
      authorizeHttpRequests {
        authorize("/error", permitAll)
        authorize("/users/**", authenticated)
        authorize(anyRequest, denyAll)
      }
      oauth2ResourceServer { jwt { } }
    }
    return http.build()
  }
}
