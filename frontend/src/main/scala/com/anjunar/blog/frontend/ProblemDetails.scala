package com.anjunar.blog.frontend

import com.anjunar.scalaee.json.mapper.annotation.JsonProperty

import com.anjunar.scalaee.reflection.annotation.reflect@reflect final class ProblemDetails(
  @JsonProperty("type") var problemType: String = "about:blank",
  var title: String = "",
  var status: Int = 0,
  var detail: String = "",
  var instance: String = "",
  var errors: Seq[FieldError] = Seq.empty,
  var errorId: Option[String] = None
)
