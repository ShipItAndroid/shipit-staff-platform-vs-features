package dev.shipit.demo.platform

import android.content.Context
import android.os.StrictMode

/**
 * Runtime guardrail owned by the platform layer, not by any feature.
 * Every disk read or write on the main thread is reported to
 * [GuardrailLog] so it shows up on screen.
 */
object Guardrails {

    fun install(context: Context, enabled: Boolean) {
        if (enabled) {
            StrictMode.setThreadPolicy(mainThreadPolicy(context))
        } else {
            StrictMode.setThreadPolicy(permitEverything())
        }
    }

    private fun mainThreadPolicy(
        context: Context,
    ): StrictMode.ThreadPolicy {
        return StrictMode.ThreadPolicy.Builder()
            .detectDiskReads()
            .detectDiskWrites()
            .penaltyLog()
            .penaltyListener(context.mainExecutor) { violation ->
                GuardrailLog.record(violation)
            }
            .build()
    }

    private fun permitEverything(): StrictMode.ThreadPolicy {
        return StrictMode.ThreadPolicy.Builder()
            .permitAll()
            .build()
    }
}
