package com.gestaobem.auraweather

import android.app.Activity
import android.app.AlertDialog
import android.view.View
import android.widget.Button
import android.widget.CheckBox
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.ScrollView
import android.widget.TextView
import com.gestaobem.aura.AppLanguage
import com.gestaobem.aura.AuraState
import com.gestaobem.aura.DASHBOARD_SECTIONS
import com.gestaobem.aura.DashboardSection
import com.gestaobem.aura.FONT_SCALES
import com.gestaobem.aura.UiStrings
import kotlin.math.abs

class AuraSettingsDialog(
  private val activity: Activity,
  private val strings: UiStrings,
  private val state: AuraState,
  private val onToggleSection: (DashboardSection, Boolean) -> Unit,
  private val onFontScaleChanged: (Double) -> Unit,
  private val onShowAll: () -> Unit,
  private val onResetLayout: () -> Unit,
) {
  private val sectionChecks = mutableListOf<Pair<DashboardSection, CheckBox>>()
  private val fontRadios = mutableListOf<Pair<Double, RadioButton>>()

  fun show() {
    val container = buildContainer()
    AlertDialog
      .Builder(activity)
      .setTitle(strings.customize)
      .setView(ScrollView(activity).apply { addView(container) })
      .setPositiveButton(if (strings.language == AppLanguage.PT_BR) "Concluir" else "Done", null)
      .show()
  }

  private fun buildContainer(): LinearLayout {
    val container =
      LinearLayout(activity).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(20), dp(8), dp(20), dp(8))
      }
    addSectionChecks(container)
    addFontSelector(container)
    addActions(container)
    return container
  }

  private fun addSectionChecks(container: LinearLayout) {
    for (section in DASHBOARD_SECTIONS) {
      val box = createSectionCheck(section)
      sectionChecks.add(section to box)
      container.addView(box)
    }
  }

  private fun createSectionCheck(section: DashboardSection): CheckBox =
    CheckBox(activity).apply {
      text = strings.sectionName(section)
      isChecked = section !in state.hiddenSections
      setOnCheckedChangeListener { _, checked -> onToggleSection(section, checked) }
    }

  private fun addFontSelector(container: LinearLayout) {
    container.addView(fontSelectorLabel())
    val group = RadioGroup(activity)
    for (scale in FONT_SCALES) {
      val radio = createFontRadio(scale)
      fontRadios.add(scale to radio)
      group.addView(radio)
    }
    container.addView(group)
  }

  private fun fontSelectorLabel(): TextView =
    TextView(activity).apply {
      text = strings.textSize
      textSize = 12f
      setTextColor(0xFF94A3B8.toInt())
      setPadding(0, dp(10), 0, dp(2))
    }

  private fun createFontRadio(scale: Double): RadioButton =
    RadioButton(activity).apply {
      id = View.generateViewId()
      text = strings.fontScaleLabel(scale)
      isChecked = abs(scale - state.fontScale) < 1e-9
      setOnClickListener { onFontScaleChanged(scale) }
    }

  private fun addActions(container: LinearLayout) {
    container.addView(
      Button(activity).apply {
        text = strings.showAll
        setOnClickListener {
          onShowAll()
          sectionChecks.forEach { it.second.isChecked = true }
        }
      },
    )
    container.addView(
      Button(activity).apply {
        text = strings.resetLayout
        setOnClickListener {
          onResetLayout()
          applyResetSelection()
        }
      },
    )
  }

  private fun applyResetSelection() {
    sectionChecks.forEach { it.second.isChecked = true }
    fontRadios.forEach { (scale, radio) -> radio.isChecked = abs(scale - 1.0) < 1e-9 }
  }

  private fun dp(value: Int): Int = (value * activity.resources.displayMetrics.density).toInt()
}
