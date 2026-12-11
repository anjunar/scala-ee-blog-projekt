package com.anjunar.blog.frontend

import org.scalajs.dom
import com.anjunar.scalaee.property.{ListProperty, Property}

import scala.concurrent.{ExecutionContext, Future}
import scala.scalajs.js
import scala.util.{Failure, Success, Try}

final case class CatalogData(authors: AuthorTable, tags: BlogTagTable)
