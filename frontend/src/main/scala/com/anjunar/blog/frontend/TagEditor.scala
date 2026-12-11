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

final class TagEditor(initial: BlogTagData, service: CatalogService, saved: BlogTagData => Unit)(using ExecutionContext)
    extends ElementComponent {
  val tagName = "section"
  private val tag = initial.data
  private val creating = tag.id.get.isEmpty
  private val operation = initial.links.find(_.rel == (if (creating) "create" else "update"))
    .getOrElse(throw new HttpFailure(403))
  private val suffix = if (creating) "new" else tag.id.get
  private val actions = new MetadataSave[BlogTagData](
    body => service.saveTag(operation, body),
    value => {
      saved(value)
      if (creating) {
        tag.name.set(""); tag.name.setDefault("")
        tag.slug.set(""); tag.slug.setDefault("")
      }
    }
  )

  override def compose(): Unit = {
    own(Subscription.onClose { actions.dispose() })
    render(this) {
      classes = "catalog-editor"
      LanguageNavigation.protect(actions.busy, tag.name, tag.slug, tag.version) {
        actions.busy.get || tag.name.isDirty || tag.slug.isDirty
      }
      heading(3) {
        if (creating) text(i18n"New tag") {} else text(tag.name) {}
      }
      form(tag) { mounted ?=>
        if (creating) ariaLabel = i18n"New tag" else ariaLabel = tag.name
        editable = actions.busy.map(!_)
        mounted.own(actions.fields.observe(values =>
          mounted.setErrorResponses(values.map(value => ErrorResponse(value.message, value.path)))
        ))
        on("submit") { event =>
          event.preventDefault()
          mounted.clearErrors()
          if (mounted.validateBindings().isEmpty && mounted.validate()) actions(tag.writeBody())
        }
        label {
          AttributeDsl.setAttribute("for", s"tag-name-$suffix");
          text(if (creating) i18n"New tag name" else i18n"Tag name") {}
        }
        val nameControl = input(_.name) {
          id = s"tag-name-$suffix"
          AttributeDsl.setAttribute("aria-describedby", s"tag-name-errors-$suffix")
        }
        paragraph {
          id = s"tag-name-errors-$suffix"; classes = "field-error";
          text(nameControl.errors.map((values: js.Array[String]) => values.mkString(", "))) {}
        }
        label {
          AttributeDsl.setAttribute("for", s"tag-slug-$suffix");
          text(if (creating) i18n"New tag slug" else i18n"Tag slug") {}
        }
        val slugControl = input(_.slug) {
          id = s"tag-slug-$suffix"
          spellCheck = false
          AttributeDsl.setAttribute("aria-describedby", s"tag-slug-errors-$suffix")
        }
        paragraph {
          id = s"tag-slug-errors-$suffix"; classes = "field-error";
          text(slugControl.errors.map((values: js.Array[String]) => values.mkString(", "))) {}
        }
        when(actions.error.map(_.nonEmpty)) {
          paragraph {
            role = "alert"
            text(actions.error.map(value =>
              value match {
                case Some(400) => i18n"Review the tag fields."
                case Some(409) => i18n"The tag conflicts with saved data. Review the fields or reload."
                case _         => i18n"The save could not be confirmed. Reload to check the tag."
              }
            )) {}
          }
        }
        button(if (creating) i18n"Create tag" else i18n"Save tag") {
          buttonType("submit")
          disabled = actions.busy.flatMap(busy => actions.blocked.map(blocked => busy || blocked))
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
