package com.anjunar.blog.frontend

import com.anjunar.scalaee.property.Property
import com.anjunar.scalaee.json.mapper.annotation.{JsonId, JsonIgnore, JsonProperty}


import com.anjunar.scalaee.reflection.annotation.reflect@reflect final class MediaData(
  var data: Media = null,
  @JsonProperty("$links") var links: Seq[ApiLink] = Seq.empty
)
