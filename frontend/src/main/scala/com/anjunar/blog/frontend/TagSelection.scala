package com.anjunar.blog.frontend

import com.anjunar.scalaee.ui.component.AbstractComponent
import com.anjunar.scalaee.ui.html.AttributeDsl
import com.anjunar.scalaee.ui.html.AttributeDsl.*
import com.anjunar.scalaee.ui.html.ClassDsl.classes
import com.anjunar.scalaee.ui.dsl.DslLayer.render
import com.anjunar.scalaee.ui.i18n.i18n
import com.anjunar.scalaee.property.{ListProperty, ReadOnlyProperty}
import com.anjunar.scalaee.ui.forms.{ComboBox, Control}
import com.anjunar.scalaee.ui.forms.ComboBox.comboBox
import com.anjunar.scalaee.ui.forms.Form.FormContext

import scala.scalajs.js
import com.anjunar.scalaee.ui.html.ElementComponent
import com.anjunar.scalaee.property.Subscription

// ComboBox exposes one value to forms. This collection control binds its multi-selection
// to ListProperty and lets the parent form own collection validation and server errors.
final class TagSelection(choices: ReadOnlyProperty[js.Array[BlogTag]])
    extends ElementComponent, Control[js.Array[BlogTag]] {
  val tagName = "div"
  val name = "tags"
  val valueProperty: ListProperty[BlogTag] = ListProperty()

  override def compose(): Unit =
    render(this) {
      classes = "tag-selection"
      comboBox[BlogTag]("tag-choices", standalone = true) { choice ?=>
        id = "post-tags"
        ariaLabelledBy = "post-tags-label"
        AttributeDsl.setAttribute("aria-describedby", "post-tags-help post-tags-errors")
        ComboBox.multiSelect = true
        ComboBox.converter = (tag: BlogTag) => tag.name.get
        ComboBox.identityBy = (tag: BlogTag) => tag.id.get
        ComboBox.selectionText = (values: Seq[BlogTag]) => values.map(_.name.get).mkString(", ")
        ComboBox.placeholder = i18n"Choose tags"
        choice.own(choices.observe { values =>
          ComboBox.items[BlogTag].setAll(values.map(tag =>
            valueProperty.find(_.id.get == tag.id.get).getOrElse(tag)
          ))
        })
        choice.own(ComboBox.selection[BlogTag].bindBidirectional(valueProperty))
        choice.own(editableProperty.observe(choice.editableProperty.set))
        choice.own(invalid.observe(value =>
          AttributeDsl.setAttribute("aria-invalid", value.toString)
        ))
        choice.own(ComboBox.selection[BlogTag].onChange((_, _) => setDirty(true)))
      }
      val controller = FormContext.inject.getOrElse(throw new IllegalStateException("Tag selection requires a form"))
      controller.register(this)
      own(Subscription.onClose { controller.unregister(this) })
      own(valueProperty.observe(_ => validate()))
      own(dirtyProperty.observe(_ => validate()))
    }
}
