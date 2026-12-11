package com.anjunar.blog.frontend

import com.anjunar.scalaee.property.Property
import com.anjunar.scalaee.validation.constraints.{NotBlank, Size}
import com.anjunar.scalaee.json.mapper.annotation.{JsonId, JsonIgnore, JsonProperty}
import com.anjunar.scalaee.json.mapper.JsonMapper

import scala.scalajs.js
import com.anjunar.scalaee.reflection.annotation.reflect

@reflect final class TranslationData(
  var data: BlogPostTranslation = null,
  @JsonProperty("$links") var links: Seq[ApiLink] = Seq.empty
)
