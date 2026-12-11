package com.anjunar.blog.frontend

import com.anjunar.scalaee.json.mapper.annotation.JsonProperty
import scala.annotation.meta.field

final class FieldError(var path: Seq[String] = Seq.empty, var message: String = "")
