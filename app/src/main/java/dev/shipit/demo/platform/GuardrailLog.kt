package dev.shipit.demo.platform

import android.os.strictmode.Violation
import androidx.compose.runtime.mutableStateListOf

data class GuardrailEntry(
    val rule: String,
    val location: String,
)

object GuardrailLog {

    private const val APP_PACKAGE = "dev.shipit.demo."

    val entries = mutableStateListOf<GuardrailEntry>()

    fun record(violation: Violation) {
        val appFrame = violation.stackTrace.firstOrNull { frame ->
            frame.className.startsWith(APP_PACKAGE)
        }
        val location = if (appFrame == null) {
            "outside app code"
        } else {
            "${appFrame.fileName}:${appFrame.lineNumber}"
        }
        val rule = violation.javaClass.simpleName
        entries.add(0, GuardrailEntry(rule, location))
    }

    fun clear() {
        entries.clear()
    }
}
