package com.anjunar.blog.frontend

import com.anjunar.scalaee.ui.component.AbstractComponent
import com.anjunar.scalaee.ui.html.AttributeDsl.*
import com.anjunar.scalaee.ui.html.ClassDsl.classes
import com.anjunar.scalaee.ui.dsl.DslLayer.{child, render}
import com.anjunar.scalaee.ui.i18n.i18n
import com.anjunar.scalaee.ui.html.Div.div
import com.anjunar.scalaee.ui.statement.when
import com.anjunar.scalaee.ui.html.Image
import com.anjunar.scalaee.ui.html.Heading.heading
import com.anjunar.scalaee.ui.html.Paragraph.paragraph
import com.anjunar.scalaee.ui.html.TextComponent.text
import com.anjunar.scalaee.property.Property
import com.anjunar.scalaee.ui.statement.foreach
import com.anjunar.scalaee.ui.router.RouterLink.routerLink
import com.anjunar.scalaee.ui.html.ElementComponent

final class PostPage(post: BlogPost, requestedLocale: String = "en") extends ElementComponent {
  val tagName = "article"
  private val translated = Option(post.translation.get)
  private val titleValue = translated.map(_.title).getOrElse(post.title)
  private val summaryValue = translated.map(_.summary).getOrElse(post.summary)
  private val contentValue = translated.map(_.content).getOrElse(post.content)
  private val formatValue = if (translated.nonEmpty) Property("MARKDOWN") else post.contentFormat

  override def compose(): Unit = {
    import com.anjunar.scalaee.ui.html.AttributeDsl.{setAttribute as attr}
    PageHead.current(using this).foreach(head => head.bind(PageHead.article(head.origin, post)*)(using this))
    render(this) {
      classes = "post-detail"
      ariaLabelledBy = "post-title"
      routerLink("/") { text(i18n"Back to latest posts") {} }
      paragraph {
        classes = "post-date"
        text(post.publishedAt.map(_.fold("")(_.take(10)))) {}
      }
      if (requestedLocale != post.contentLocale.get) {
        paragraph {
          classes = "translation-fallback";
          text(i18n"This article is available in English. A German translation has not been published yet.") {}
        }
      }
      heading(1) { id = "post-title"; lang = post.contentLocale.get; text(titleValue) {} }
      paragraph {
        classes = "post-author"
        val authorName = post.author.flatMap(account =>
          if (account == null) Property("") else account.displayName
        )
        val hasName = authorName.map(name => Option(name).exists(value => !value.isBlank))
        when(hasName) { text(authorName) {} }
        when(hasName.map(!_)) { text(i18n"Editorial team") {} }
      }
      div {
        classes = "post-tags"
        foreach(post.tags) { tag => paragraph { classes = "post-tag"; text(tag.name) {} } }
      }
      if (Option(summaryValue.get).exists(_.nonEmpty)) {
        paragraph {
          classes = "detail-summary"; lang = post.contentLocale.get;
          text(summaryValue.map(value => Option(value).getOrElse(""))) {}
        }
      }
      when(post.coverImage.map(_ != null)) {
        Image.image { picture ?=>
          classes = "post-cover"
          Image.src = post.coverImage.map(value => if (value == null) "" else value.source)
          Image.alt = post.coverAlt.map(value => Option(value).getOrElse(""))
          picture.own(post.coverImage.observe { value =>
            if (value != null) {
              attr("width", value.width.get.toString)
              attr("height", value.height.get.toString)
            }
          })
        }
      }
      child(new PostContent(contentValue, formatValue)) { lang = post.contentLocale.get }
    }
  }
}
