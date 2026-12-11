package com.anjunar.blog.frontend

import com.anjunar.blog.frontend.HttpJson.Response
import org.scalajs.dom
import com.anjunar.scalaee.property.Property
import com.anjunar.scalaee.json.mapper.JsonMapper
import com.anjunar.scalaee.reflection.TypeToken

import scala.concurrent.{ExecutionContext, Future}
import scala.scalajs.js
import scala.scalajs.js.URIUtils.{decodeURIComponent, encodeURIComponent}
import scala.util.control.NonFatal

// This describes one public HTTP response, not another copy of the entity model.
final class PageSnapshot(
  var format: Int = 1,
  var url: String = "",
  var request: String = "",
  var status: Int = 0,
  var contentType: String = "",
  var body: String = ""
)
