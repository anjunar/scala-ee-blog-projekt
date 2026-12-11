package com.anjunar.blog.frontend

import com.anjunar.scalaee.property.Property
import com.anjunar.scalaee.validation.constraints.Size
import com.anjunar.scalaee.json.mapper.annotation.{JsonId, JsonIgnore, JsonProperty}
import com.anjunar.scalaee.json.mapper.JsonMapper
import scala.scalajs.js

import com.anjunar.scalaee.reflection.annotation.reflect@reflect final class SessionState(
  var csrfToken: String = "",
  var account: Option[Account] = None,
  @JsonProperty("$links") var links: Seq[ApiLink] = Seq.empty
)
