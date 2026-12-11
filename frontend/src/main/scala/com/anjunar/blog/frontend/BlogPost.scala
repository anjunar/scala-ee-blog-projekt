package com.anjunar.blog.frontend

import com.anjunar.scalaee.property.{ListProperty, Property}
import com.anjunar.scalaee.validation.constraints.{NotBlank, Pattern, Size}
import com.anjunar.scalaee.json.mapper.annotation.{JsonId, JsonIgnore, JsonProperty}
import com.anjunar.scalaee.json.mapper.JsonMapper

import scala.annotation.meta.field
import scala.scalajs.js
import scala.scalajs.js.JSConverters.*
import com.anjunar.scalaee.reflection.annotation.reflect

@reflect final class BlogPost {
  @JsonId
  val id: Property[String] = Property("")
  val version: Property[Long] = Property(-1L)
  @(NotBlank @field)()
  @(Size @field)(min = 3, max = 220)
  @(Pattern @field)("^[a-z0-9]+(?:-[a-z0-9]+)*$")
  val slug: Property[String] = Property("")
  @(NotBlank @field)()
  @(Size @field)(min = 3, max = 180)
  val title: Property[String] = Property("")
  // Null preserves the distinction between an omitted list field and an empty draft detail.
  @(Size @field)(max = 100000)
  val content: Property[String] = Property(null)
  @(Pattern @field)("PLAIN_TEXT|MARKDOWN")
  val contentFormat: Property[String] = Property("PLAIN_TEXT")
  @(Size @field)(max = 300)
  val summary: Property[String] = Property(null)
  @JsonIgnore(input = false)
  val status: Property[String] = Property("DRAFT")
  @JsonIgnore(input = false)
  val publishedAt: Property[Option[String]] = Property(None)

  val coverImage: Property[Media] = Property(null)
  @(Size @field)(max = 300)
  val coverAlt: Property[String] = Property(null)

  val author: Property[Account] = Property(null)
  @(Size @field)(max = 20)
  val tags: ListProperty[BlogTag] = ListProperty()

  @JsonIgnore(input = false)
  val translation: Property[BlogPostTranslation] = Property(null)
  @JsonIgnore(input = false)
  val contentLocale: Property[String] = Property("en")
  @JsonIgnore(input = false)
  val availableLocales: ListProperty[String] = ListProperty()

  @JsonIgnore
  def editableFields: Seq[Property[String]] = Seq(slug, title, content, summary, coverAlt, contentFormat)

  @JsonIgnore
  def snapshot: PostSnapshot = PostSnapshot(
    slug.get,
    title.get,
    content.get,
    summary.get,
    Option(author.get).map(_.id.get),
    tags.toSeq.map(_.id.get).toSet,
    coverAlt.get,
    Option(coverImage.get).map(_.id.get),
    contentFormat.get
  )

  @JsonIgnore
  def isDirty: Boolean = editableFields.exists(_.isDirty) || author.isDirty || tags.isDirty || coverImage.isDirty

  def writeBody(): js.Dynamic = {
    require(content.get != null, "Load a detail before editing")
    val body = JsonMapper.serialize(this)
    if (id.get.isEmpty) js.special.delete(body, "id")
    // The serializer emits dirty properties. A PATCH precondition is required even when clean.
    if (id.get.nonEmpty) body.updateDynamic("version")(version.get.toDouble)
    if (!js.isUndefined(body.summary) && body.summary.asInstanceOf[String] == "") body.updateDynamic("summary")(null)
    // The mapper owns field transport. Shared relationships use an ID-only input contract.
    def onlyId(reference: js.Dynamic): Unit =
      if (reference != null && !js.isUndefined(reference))
        js.Object.keys(reference.asInstanceOf[js.Object]).filter(_ != "id")
          .foreach(key => js.special.delete(reference, key))
    onlyId(body.author)
    onlyId(body.coverImage)
    if (!js.isUndefined(body.tags)) body.tags.asInstanceOf[js.Array[js.Dynamic]].foreach(onlyId)
    body
  }

  def mergeSaved(saved: BlogPost, submitted: PostSnapshot): Unit = {
    val before = submitted.values
    editableFields.zip(saved.editableFields).zipWithIndex.foreach { case ((current, fresh), index) =>
      val unchangedSinceSubmit = current.get == before(index)
      current.setDefault(fresh.get)
      if (unchangedSinceSubmit) current.set(fresh.get)
    }
    if (Option(coverImage.get).map(_.id.get) == submitted.coverImageId) coverImage.set(saved.coverImage.get)
    val sameCover = Option(coverImage.get).map(_.id.get) == Option(saved.coverImage.get).map(_.id.get)
    coverImage.setDefault(if (sameCover) coverImage.get else saved.coverImage.get)
    if (Option(author.get).map(_.id.get) == submitted.authorId) author.set(saved.author.get)
    val sameAuthor = Option(author.get).map(_.id.get) == Option(saved.author.get).map(_.id.get)
    author.setDefault(if (sameAuthor) author.get else saved.author.get)
    if (tags.toSeq.map(_.id.get).toSet == submitted.tagIds) tags.setAll(saved.tags.toSeq)
    // Reuse current objects for matching identities so a fresh response does not invent dirty state.
    val freshIds = saved.tags.toSeq.map(_.id.get).toSet
    val currentIds = tags.toSeq.map(_.id.get).toSet
    val baseline = tags.toSeq.filter(tag => freshIds.contains(tag.id.get)) ++
      saved.tags.toSeq.filterNot(tag => currentIds.contains(tag.id.get))
    tags.setDefaultValue(baseline.toJSArray)
    id.set(saved.id.get)
    id.setDefault(saved.id.get)
    version.set(saved.version.get)
    version.setDefault(saved.version.get)
    status.set(saved.status.get)
    publishedAt.set(saved.publishedAt.get)
  }
}
