package com.study.redisstreams.user

import com.study.redisstreams.mail.SignUpMail
import com.study.redisstreams.stream.StreamPublisher
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class UserService(
  private val userRepository: UserRepository,
  private val streamPublisher: StreamPublisher,
) {

  @Transactional
  fun signUp(request: SignUpRequest): Long {
    val user = userRepository.save(User(request.email, request.name))
    val id = user.id!!
    streamPublisher.publish(SignUpMail.STREAM, SignUpMail(user.email, user.name))
    return id
  }
}
