package com.polovinkin.quicklaunch.suggest

import android.content.Context
import com.polovinkin.quicklaunch.R
import com.polovinkin.quicklaunch.settings.AppSettings

/** `3x3` shows `= 9`; Enter copies the result and closes. */
class CalculatorSource(context: Context) : SuggestionSource {
    private val appContext = context.applicationContext
    private val prefs = AppSettings.prefs(appContext)

    override fun suggest(raw: String, query: String, out: MutableList<Suggestion>) {
        if (!AppSettings.isCalculatorEnabled(prefs)) return
        val value = Calculator.evaluate(raw) ?: return
        val text = Calculator.format(value)
        out.add(
            Suggestion(
                key = "calc",
                title = "= $text",
                badge = appContext.getText(R.string.copy),
                glyph = R.drawable.ic_calculator,
                handlerUrl = null,
            ) { c -> Suggestion.copy(c, text) },
        )
    }
}
