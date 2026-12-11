package com.anjunar.blog.frontend

import org.scalajs.dom
import com.anjunar.scalaee.property.Property
import com.anjunar.scalaee.json.mapper.JsonMapper

import scala.concurrent.ExecutionContext
import scala.scalajs.js
import scala.util.{Failure, Success}

final class TokenPasswordCommand(var token: String = "", var password: String = "")
