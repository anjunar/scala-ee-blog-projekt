package com.anjunar.blog.frontend

import com.anjunar.scalaee.property.Property
import com.anjunar.scalaee.validation.constraints.{NotBlank, Pattern, Size}
import com.anjunar.scalaee.json.mapper.annotation.{JsonId, JsonProperty}
import com.anjunar.scalaee.json.mapper.JsonMapper

import scala.scalajs.js
import com.anjunar.scalaee.reflection.annotation.reflect

@reflect final class BlogTagTable(
  var rows: Seq[BlogTagData] = Seq.empty,
  var size: Long = -1L,
  @JsonProperty("$links") var links: Seq[ApiLink] = Seq.empty
)
