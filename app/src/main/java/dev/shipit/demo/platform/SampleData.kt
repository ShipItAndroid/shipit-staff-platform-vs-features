package dev.shipit.demo.platform

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/** Writes a synthetic order history file once, off the main thread. */
object SampleData {

    private const val FILE_NAME = "orders.csv"
    private const val ORDER_COUNT = 300_000
    private val STATUSES = listOf("DELIVERED", "SHIPPED", "RETURNED")

    suspend fun ordersFile(context: Context): File {
        return withContext(Dispatchers.IO) {
            val file = File(context.filesDir, FILE_NAME)
            if (!file.exists()) {
                writeOrders(file)
            }
            file
        }
    }

    private fun writeOrders(file: File) {
        file.bufferedWriter().use { writer ->
            for (index in 1..ORDER_COUNT) {
                val cents = 500 + (index * 37) % 20_000
                val status = STATUSES[index % STATUSES.size]
                writer.write("order-$index,USD,$cents,$status\n")
            }
        }
    }
}
