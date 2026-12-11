package com.anjunar.blog.frontend

import com.anjunar.scalaee.ui.component.AbstractComponent
import com.anjunar.scalaee.ui.html.AttributeDsl.*
import com.anjunar.scalaee.ui.html.ClassDsl.classes
import com.anjunar.scalaee.ui.dsl.DslLayer.render
import com.anjunar.scalaee.ui.html.EventDsl.onClick
import com.anjunar.scalaee.ui.i18n.i18n
import com.anjunar.scalaee.ui.html.Button.{button, buttonType, disabled, disabled_=}
import com.anjunar.scalaee.ui.statement.when
import com.anjunar.scalaee.ui.html.Div.div
import com.anjunar.scalaee.ui.html.Image
import com.anjunar.scalaee.ui.html.Heading.heading
import com.anjunar.scalaee.ui.html.Paragraph.paragraph
import com.anjunar.scalaee.ui.html.TextComponent.text
import com.anjunar.scalaee.ui.statement.dynamic
import com.anjunar.scalaee.ui.router.RouterLink.routerLink

import scala.concurrent.ExecutionContext
import com.anjunar.scalaee.ui.html.ElementComponent
import com.anjunar.scalaee.property.Subscription

final class EditorialPostPage(initial: BlogPostData, service: EditorialService, retry: () => Unit)(using
  ExecutionContext
) extends ElementComponent {
  val tagName = "section"
  private val actions = new EditorialActions(initial, service)

  override def compose(): Unit = {
    own(Subscription.onClose { actions.dispose() })
    LanguageNavigation.protect(actions.busy)(actions.busy.get)(using this)
    render(this) {
      classes = "editorial-detail"
      paragraph { classes = "eyebrow"; text(i18n"Editorial preview") {} }
      heading(1) { text(actions.current.flatMap(_.data.title)) {} }
      paragraph {
        classes = "publication-status"
        role = "status"
        ariaLabel = i18n"Publication status"
        text(actions.current.map(value =>
          if (value.data.status.get == "PUBLISHED") i18n"Published" else i18n"Draft"
        )) {}
      }
      paragraph {
        classes = "post-author"
        val authorName = actions.current.map(value =>
          Option(value.data.author.get).flatMap(account => Option(account.displayName.get)).getOrElse("")
        )
        when(authorName.map(_.nonEmpty)) { text(authorName) {} }
        when(authorName.map(_.isEmpty)) { text(i18n"Editorial team") {} }
      }
      paragraph {
        classes = "post-tags"; text(actions.current.map(_.data.tags.toSeq.map(_.name.get).mkString(", "))) {}
      }
      paragraph { text(actions.current.flatMap(_.data.summary.map(value => Option(value).getOrElse("")))) {} }
      div {
        classes = "editorial-controls"
        when(actions.current.map(_.links.exists(_.rel == "update"))) {
          routerLink(s"/editorial/posts/${initial.data.id.get}/edit") { text(i18n"Edit post") {} }
        }
        when(actions.current.map(_.links.exists(_.rel == "translation"))) {
          routerLink(s"/editorial/posts/${initial.data.id.get}/translations/de") { text(i18n"German translation") {} }
        }
        when(actions.current.map(_.links.exists(_.rel == "publish"))) {
          button(i18n"Publish") { buttonType("button"); disabled = actions.busy; onClick(_ => actions.run("publish")) }
        }
        when(actions.current.map(_.links.exists(_.rel == "retract"))) {
          button(i18n"Retract") { buttonType("button"); disabled = actions.busy; onClick(_ => actions.run("retract")) }
        }
        when(actions.current.map(_.links.exists(_.rel == "public"))) {
          routerLink(s"/posts/${initial.data.slug.get}") { text(i18n"Open public post") {} }
        }
      }
      when(actions.error.map(_ != 0)) {
        paragraph {
          role = "alert"
          text(actions.error.map(code =>
            code match {
              case 401 => i18n"Your session ended. Sign in again."
              case 403 => i18n"This action is no longer allowed. Reload to check your access."
              case 409 => i18n"The post changed. Reload before trying again."
              case _   => i18n"The action could not be confirmed. Reload to check the post."
            }
          )) {}
        }
        div {
          classes = "editorial-controls"
          routerLink("/account") { text(i18n"Your account") {} }
          button(i18n"Reload post") { buttonType("button"); onClick(_ => retry()) }
        }
      }
      when(actions.busy) { paragraph { role = "status"; text(i18n"Saving…") {} } }
      when(actions.current.map(_.data.coverImage.get != null)) {
        Image.image {
          classes = "post-cover"
          Image.src = actions.current.map(value => Option(value.data.coverImage.get).map(_.source).getOrElse(""))
          Image.alt = actions.current.map(value => Option(value.data.coverAlt.get).getOrElse(""))
        }
      }
      dynamic(actions.current.map(value => new PostContent(value.data)))
      routerLink("/editorial") { text(i18n"Back to editorial") {} }
    }
  }
}
