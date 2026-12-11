package com.anjunar.blog.frontend

import com.anjunar.scalaee.property.Property
import com.anjunar.scalaee.validation.constraints.Size
import com.anjunar.scalaee.json.mapper.annotation.{JsonId, JsonIgnore, JsonProperty}
import com.anjunar.scalaee.json.mapper.JsonMapper
import scala.scalajs.js
import scala.annotation.meta.field
import com.anjunar.scalaee.reflection.annotation.reflect

@reflect final class Account {
  @JsonId val id: Property[String] = Property("")
  val version: Property[Long] = Property(-1L)
  @JsonIgnore(input = false) val email: Property[String] = Property("")
  @JsonIgnore(input = false) val role: Property[String] = Property("")
  @(Size @field)(min = 2, max = 80)
  val displayName: Property[String] = Property(null)

  def writeBody(): js.Dynamic = {
    val body = JsonMapper.serialize(this)
    body.updateDynamic("version")(version.get.toDouble)
    if (!js.isUndefined(body.displayName) && body.displayName.asInstanceOf[String] == "")
      body.updateDynamic("displayName")(null)
    body
  }
}
