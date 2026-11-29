package dev.shipit.demo.feature.orders

import dev.shipit.demo.platform.PlatformFiles
import java.io.File

/**
 * Same feature, routed through the platform API. The feature team
 * does not need to know which dispatcher is right. The platform does.
 */
class OrderHistoryLoader(private val file: File) {

    suspend fun load(): OrderTotals {
        return PlatformFiles.read(file) { text ->
            OrderTotals.parse(text)
        }
    }
}
