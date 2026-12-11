package com.anjunar.blog.frontend

import com.anjunar.scalaee.property.Property
import com.anjunar.scalaee.validation.constraints.{NotBlank, Pattern, Size}
import com.anjunar.scalaee.json.mapper.annotation.{JsonId, JsonProperty}
import com.anjunar.scalaee.json.mapper.JsonMapper

import scala.annotation.meta.field
import scala.scalajs.js
import com.anjunar.scalaee.reflection.annotation.reflect

@reflect final class BlogTag {
  @JsonId val id: Property[String] = Property("")
  val version: Property[Long] = Property(-1L)
  @(NotBlank @field)() @(Size @field)(min = 2, max = 80)
  @(Pattern @field)("^[a-z0-9]+(?:-[a-z0-9]+)*$")
  val slug: Property[String] = Property("")
  @(NotBlank @field)() @(Size @field)(min = 2, max = 80)
  val name: Property[String] = Property("")

  def writeBody(): js.Dynamic = {
    val body = JsonMapper.serialize(this)
    if (id.get.isEmpty) js.special.delete(body, "id")
    else body.updateDynamic("version")(version.get.toDouble)
    body
  }
}
