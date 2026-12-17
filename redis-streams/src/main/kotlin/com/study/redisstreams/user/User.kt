package com.study.redisstreams.user

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.Id

@Entity(name = "users")
class User(
  @Column(unique = true) val email: String,
  val name: String,
  @Id @GeneratedValue val id: Long? = null,
)
