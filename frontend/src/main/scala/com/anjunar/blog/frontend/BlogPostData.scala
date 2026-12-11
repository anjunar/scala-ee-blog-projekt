package com.anjunar.blog.frontend

import com.anjunar.scalaee.property.{ListProperty, Property}
import com.anjunar.scalaee.validation.constraints.{NotBlank, Pattern, Size}
import com.anjunar.scalaee.json.mapper.annotation.{JsonId, JsonIgnore, JsonProperty}
import com.anjunar.scalaee.json.mapper.JsonMapper

import scala.scalajs.js
import scala.scalajs.js.JSConverters.*
import com.anjunar.scalaee.reflection.annotation.reflect

@reflect final class BlogPostData(
  var data: BlogPost = null,
  @JsonProperty("$links") var links: Seq[ApiLink] = Seq.empty
)
