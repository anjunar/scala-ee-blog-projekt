package com.anjunar.blog.frontend

import com.anjunar.scalaee.property.Property
import com.anjunar.scalaee.json.mapper.annotation.{JsonId, JsonIgnore, JsonProperty}

import scala.annotation.meta.field
import com.anjunar.scalaee.reflection.annotation.reflect

@reflect final class Media {
  @JsonId val id: Property[String] = Property("")
  @JsonIgnore(input = false) val version: Property[Long] = Property(-1L)
  @JsonIgnore(input = false) val name: Property[String] = Property("")
  @JsonIgnore(input = false) val contentType: Property[String] = Property("")
  @JsonIgnore(input = false) val width: Property[Int] = Property(0)
  @JsonIgnore(input = false) val height: Property[Int] = Property(0)
  @JsonIgnore(input = false) val byteSize: Property[Long] = Property(0L)

  @JsonIgnore
  def source: String = {
    require(
      id.get.matches("[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}"),
      "Invalid image identity"
    )
    s"/service/media/${id.get}"
  }
}
