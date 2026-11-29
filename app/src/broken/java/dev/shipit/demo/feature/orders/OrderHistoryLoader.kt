package dev.shipit.demo.feature.orders

import java.io.File

/**
 * Feature code as it often ships: marked suspend, so it looks safe.
 * Nothing here leaves the caller's thread, and the caller is main.
 */
class OrderHistoryLoader(private val file: File) {

    suspend fun load(): OrderTotals {
        val text = file.readText()
        return OrderTotals.parse(text)
    }
}
