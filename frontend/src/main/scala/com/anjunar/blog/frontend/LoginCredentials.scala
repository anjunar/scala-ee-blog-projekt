package com.anjunar.blog.frontend

import com.anjunar.scalaee.property.Property
import com.anjunar.scalaee.validation.constraints.Size
import com.anjunar.scalaee.json.mapper.annotation.{JsonId, JsonIgnore, JsonProperty}
import com.anjunar.scalaee.json.mapper.JsonMapper
import scala.scalajs.js
import scala.annotation.meta.field

final class LoginCredentials {
  val email: Property[String] = Property("")
  val password: Property[String] = Property("")
}
