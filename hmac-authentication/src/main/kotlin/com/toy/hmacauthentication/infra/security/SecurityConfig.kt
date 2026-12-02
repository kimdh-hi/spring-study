package com.toy.hmacauthentication.infra.security

import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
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
  fun securityFilterChain(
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
      csrf { disable() }
      httpBasic { disable() }
      formLogin { disable() }
      sessionManagement { sessionCreationPolicy = SessionCreationPolicy.STATELESS }
      authorizeHttpRequests {
        authorize("/error", permitAll)
        authorize("/api/**", authenticated)
        authorize(anyRequest, denyAll)
      }
      exceptionHandling { authenticationEntryPoint = hmacAuthenticationEntryPoint }
      addFilterBefore<AnonymousAuthenticationFilter>(hmacAuthenticationFilter)
    }
    return http.build()
  }
}
