package dev.shipit.demo.feature.orders

import android.os.SystemClock
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.shipit.demo.platform.GuardrailLog
import dev.shipit.demo.platform.Guardrails
import dev.shipit.demo.platform.SampleData
import kotlinx.coroutines.launch

private val Warning = Color(0xFFFF8A80)
private val Healthy = Color(0xFFA5D6A7)

@Composable
fun OrderHistoryScreen(variantLabel: String) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var loader by remember { mutableStateOf<OrderHistoryLoader?>(null) }
    var guardrailsOn by remember { mutableStateOf(true) }
    var loading by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<String?>(null) }
    var worstFrameMs by remember { mutableLongStateOf(0L) }

    LaunchedEffect(Unit) {
        val file = SampleData.ordersFile(context)
        loader = OrderHistoryLoader(file)
    }

    LaunchedEffect(Unit) {
        var lastFrame = 0L
        while (true) {
            withFrameNanos { now ->
                if (lastFrame != 0L) {
                    val gapMs = (now - lastFrame) / 1_000_000
                    if (gapMs > worstFrameMs) {
                        worstFrameMs = gapMs
                    }
                }
                lastFrame = now
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(
            text = "Order history",
            fontSize = 32.sp,
            fontWeight = FontWeight.Bold,
        )
        Text(text = variantLabel, fontSize = 18.sp)

        Row(verticalAlignment = Alignment.CenterVertically) {
            CircularProgressIndicator(Modifier.size(40.dp))
            Spacer(Modifier.width(16.dp))
            Text(
                text = "Longest frame: $worstFrameMs ms",
                fontSize = 22.sp,
                color = frameColor(worstFrameMs),
            )
        }

        val currentLoader = loader
        Button(
            onClick = {
                if (currentLoader != null) {
                    loading = true
                    worstFrameMs = 0L
                    scope.launch {
                        val start = SystemClock.elapsedRealtime()
                        val totals = currentLoader.load()
                        val took = SystemClock.elapsedRealtime() - start
                        result = describe(totals, took)
                        loading = false
                    }
                }
            },
            enabled = currentLoader != null && !loading,
            modifier = Modifier.fillMaxWidth(),
        ) {
            val label = if (currentLoader == null) {
                "Preparing sample data"
            } else {
                "Load order history"
            }
            Text(text = label, fontSize = 22.sp)
        }

        Text(
            text = result ?: "Not loaded yet",
            fontSize = 20.sp,
        )

        GuardrailCard(
            guardrailsOn = guardrailsOn,
            onToggle = {
                guardrailsOn = !guardrailsOn
                Guardrails.install(context, guardrailsOn)
            },
        )
    }
}

@Composable
private fun GuardrailCard(
    guardrailsOn: Boolean,
    onToggle: () -> Unit,
) {
    Card(Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val state = if (guardrailsOn) "ON" else "OFF"
            Text(
                text = "Platform guardrails: $state",
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
            )
            val entries = GuardrailLog.entries
            if (entries.isEmpty()) {
                Text(
                    text = "No violations reported",
                    fontSize = 20.sp,
                    color = Healthy,
                )
            } else {
                Text(
                    text = "Violations: ${entries.size}",
                    fontSize = 20.sp,
                    color = Warning,
                )
                for (entry in entries.take(3)) {
                    Text(
                        text = "${entry.rule}\nat ${entry.location}",
                        fontSize = 18.sp,
                        color = Warning,
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val toggleLabel = if (guardrailsOn) {
                    "Turn guardrails off"
                } else {
                    "Turn guardrails on"
                }
                OutlinedButton(onClick = onToggle) {
                    Text(text = toggleLabel, fontSize = 18.sp)
                }
                OutlinedButton(onClick = { GuardrailLog.clear() }) {
                    Text(text = "Clear log", fontSize = 18.sp)
                }
            }
        }
    }
}

@Composable
private fun frameColor(worstFrameMs: Long): Color {
    return if (worstFrameMs > 100) {
        Warning
    } else {
        MaterialTheme.colorScheme.onSurface
    }
}

private fun describe(totals: OrderTotals, tookMs: Long): String {
    val dollars = totals.totalCents / 100
    return "${totals.orderCount} orders, \$$dollars total\n" +
        "Parsed on thread: ${totals.parsedOn}\n" +
        "Load took $tookMs ms"
}
