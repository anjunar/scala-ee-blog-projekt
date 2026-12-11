package com.anjunar.blog.frontend

import org.scalajs.dom
import com.anjunar.scalaee.json.mapper.JsonMapper
import com.anjunar.scalaee.reflection.TypeToken

import scala.concurrent.{ExecutionContext, Future}
import scala.scalajs.js
import scala.scalajs.js.JSConverters.*
import scala.util.Try

final class HttpFailure(val status: Int, val problem: Option[ProblemDetails] = None)
    extends RuntimeException(s"HTTP $status")
