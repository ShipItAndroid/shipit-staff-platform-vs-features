package dev.shipit.demo.feature.orders

data class OrderTotals(
    val orderCount: Int,
    val totalCents: Long,
    val parsedOn: String,
) {
    companion object {

        fun parse(csv: String): OrderTotals {
            var count = 0
            var total = 0L
            for (line in csv.lineSequence()) {
                val fields = line.split(',')
                if (fields.size == 4) {
                    count += 1
                    total += fields[2].toLong()
                }
            }
            val thread = Thread.currentThread().name
            return OrderTotals(count, total, thread)
        }
    }
}
