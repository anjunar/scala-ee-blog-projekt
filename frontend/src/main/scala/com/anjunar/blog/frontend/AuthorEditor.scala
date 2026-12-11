package com.anjunar.blog.frontend

import org.scalajs.dom
import com.anjunar.scalaee.ui.component.AbstractComponent
import com.anjunar.scalaee.ui.html.AttributeDsl
import com.anjunar.scalaee.ui.html.AttributeDsl.*
import com.anjunar.scalaee.ui.html.ClassDsl.classes
import com.anjunar.scalaee.ui.dsl.DslLayer.{child, render}
import com.anjunar.scalaee.ui.html.EventDsl.{on, onClick}
import com.anjunar.scalaee.ui.i18n.i18n
import com.anjunar.scalaee.ui.html.Button.{button, buttonType, disabled, disabled_=}
import com.anjunar.scalaee.ui.statement.when
import com.anjunar.scalaee.ui.html.Div.div
import com.anjunar.scalaee.ui.html.Heading.heading
import com.anjunar.scalaee.ui.html.Label.label
import com.anjunar.scalaee.ui.html.Paragraph.paragraph
import com.anjunar.scalaee.ui.html.TextComponent.text
import com.anjunar.scalaee.ui.statement.foreach
import com.anjunar.scalaee.ui.forms.ErrorResponse
import com.anjunar.scalaee.ui.forms.Form.{form, editable, editable_=}
import com.anjunar.scalaee.ui.forms.Input.input
import com.anjunar.scalaee.ui.router.RouterLink.routerLink

import scala.concurrent.ExecutionContext
import scala.scalajs.js
import com.anjunar.scalaee.ui.browser.Rendering
import com.anjunar.scalaee.ui.html.ElementComponent
import com.anjunar.scalaee.property.Subscription

final class AuthorEditor(initial: AuthorData, service: CatalogService, saved: AuthorData => Unit)(using
  ExecutionContext
) extends ElementComponent {
  val tagName = "section"
  private val account = initial.data
  private val update = initial.links.find(_.rel == "update").getOrElse(throw new HttpFailure(403))
  private val actions = new MetadataSave[AuthorData](body => service.saveAuthor(update, body), saved)

  override def compose(): Unit = {
    own(Subscription.onClose { actions.dispose() })
    render(this) {
      classes = "catalog-editor"
      LanguageNavigation.protect(actions.busy, account.displayName, account.version) {
        actions.busy.get || account.displayName.isDirty
      }
      form(account) { mounted ?=>
        ariaLabel = i18n"Author details"
        editable = actions.busy.map(!_)
        mounted.own(actions.fields.observe(values =>
          mounted.setErrorResponses(values.map(value => ErrorResponse(value.message, value.path)))
        ))
        on("submit") { event =>
          event.preventDefault()
          mounted.clearErrors()
          if (mounted.validateBindings().isEmpty && mounted.validate()) actions(account.writeBody())
        }
        label { AttributeDsl.setAttribute("for", s"author-name-${account.id.get}"); text(i18n"Public name") {} }
        val control = input(_.displayName) {
          id = s"author-name-${account.id.get}"
          AttributeDsl.setAttribute("aria-describedby", s"author-errors-${account.id.get}")
        }
        paragraph {
          id = s"author-errors-${account.id.get}"; classes = "field-error";
          text(control.errors.map((values: js.Array[String]) => values.mkString(", "))) {}
        }
        when(actions.error.map(_.nonEmpty)) {
          paragraph {
            role = "alert"
            text(actions.error.map(value =>
              value match {
                case Some(400) => i18n"Review the public name."
                case Some(409) => i18n"This author changed. Reload before saving again."
                case _         => i18n"The save could not be confirmed. Reload to check the author."
              }
            )) {}
          }
        }
        button(i18n"Save author") {
          buttonType("submit"); disabled = actions.busy.flatMap(busy => actions.blocked.map(blocked => busy || blocked))
        }
        when(actions.blocked) {
          button(i18n"Reload authors and tags") {
            buttonType("button")
            onClick(_ => if (Rendering.isBrowser(using this)) dom.window.location.reload())
          }
        }
      }
    }
  }
}
