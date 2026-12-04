package com.toy.passwordencoder.member

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.Id

@Entity
class Member(
  @Column(nullable = false, unique = true)
  val username: String,
  password: String,
  @Id
  @GeneratedValue
  val id: Long? = null,
) {
  @Column(nullable = false)
  var password: String = password
    protected set

  fun changePassword(encodedPassword: String) {
    password = encodedPassword
  }
}
