package ca.iaroshevych.dividendtracker

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Calendar
import java.util.Locale

private val Bg = Color(0xFF0F1419)
private val SurfaceColor = Color(0xFF1A2129)
private val Surface2 = Color(0xFF222C37)
private val TextColor = Color(0xFFE8EEF4)
private val Muted = Color(0xFF93A3B3)
private val Accent = Color(0xFF3FB96F)
private val Estimated = Color(0xFFE3B341)

private enum class Screen { HOME, SIGN_IN, REGISTER, CABINET, FORECAST }

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val repository: DividendRepository = DemoRepository()
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = Accent,
                    background = Bg,
                    surface = SurfaceColor,
                    onBackground = TextColor,
                    onSurface = TextColor,
                )
            ) {
                Surface(modifier = Modifier.fillMaxSize(), color = Bg) {
                    App(repository)
                }
            }
        }
    }
}

@Composable
private fun App(repository: DividendRepository) {
    var screen by remember { mutableStateOf(Screen.HOME) }
    val positions = remember { mutableStateListOf<Position>().apply { addAll(repository.demoPositions()) } }

    Column(modifier = Modifier.fillMaxSize()) {
        TopBar(
            onCabinet = { screen = Screen.CABINET },
            onForecast = { screen = Screen.FORECAST },
            onHome = { screen = Screen.HOME },
        )
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 900.dp)
                    .fillMaxWidth()
                    .padding(16.dp),
            ) {
                when (screen) {
                    Screen.HOME -> HomeScreen(
                        onGuest = { screen = Screen.CABINET },
                        onSignIn = { screen = Screen.SIGN_IN },
                        onRegister = { screen = Screen.REGISTER },
                    )
                    Screen.SIGN_IN -> PlaceholderScreen(
                        title = "Sign in",
                        text = "Accounts come with the API step. " +
                            "For now, continue as guest with the demo portfolio.",
                        onBack = { screen = Screen.HOME },
                        onGuest = { screen = Screen.CABINET },
                    )
                    Screen.REGISTER -> PlaceholderScreen(
                        title = "Register",
                        text = "Registration comes with the API step. " +
                            "Your guest combination will be carried into the account.",
                        onBack = { screen = Screen.HOME },
                        onGuest = { screen = Screen.CABINET },
                    )
                    Screen.CABINET -> CabinetScreen(
                        positions = positions,
                        onQuantity = { symbol, qty ->
                            val i = positions.indexOfFirst { it.symbol == symbol }
                            if (i >= 0) {
                                if (qty <= 0) positions.removeAt(i)
                                else positions[i] = positions[i].copy(quantity = qty)
                            }
                        },
                        onForecast = { screen = Screen.FORECAST },
                    )
                    Screen.FORECAST -> ForecastScreen(positions = positions)
                }
            }
        }
    }
}

@Composable
private fun TopBar(onCabinet: () -> Unit, onForecast: () -> Unit, onHome: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(SurfaceColor)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        TextButton(onClick = onHome) {
            Text("Dividend Tracker", color = TextColor, fontWeight = FontWeight.Bold, fontSize = 18.sp)
        }
        Row {
            TextButton(onClick = onCabinet) { Text("Cabinet", color = Accent) }
            TextButton(onClick = onForecast) { Text("Forecast", color = Accent) }
        }
    }
}

@Composable
private fun HomeScreen(onGuest: () -> Unit, onSignIn: () -> Unit, onRegister: () -> Unit) {
    Card(colors = CardDefaults.cardColors(containerColor = SurfaceColor)) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text("See your dividends coming", fontSize = 24.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Text(
                "Enter tickers and quantities, get a payout forecast for the " +
                    "next 3, 6 or 12 months. Declared payouts in green, " +
                    "estimated ones in yellow.",
                color = Muted,
            )
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = onGuest,
                    colors = ButtonDefaults.buttonColors(containerColor = Accent),
                ) { Text("Continue as guest", color = Color(0xFF08130C)) }
                OutlinedButton(onClick = onSignIn) { Text("Sign in") }
                OutlinedButton(onClick = onRegister) { Text("Register") }
            }
            Spacer(Modifier.height(12.dp))
            Text(
                "Guests see a demo portfolio. Registering saves your combination.",
                color = Muted, fontSize = 13.sp,
            )
        }
    }
}

@Composable
private fun PlaceholderScreen(
    title: String,
    text: String,
    onBack: () -> Unit,
    onGuest: () -> Unit,
) {
    Card(colors = CardDefaults.cardColors(containerColor = SurfaceColor)) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text(title, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Text(text, color = Muted)
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = onGuest,
                    colors = ButtonDefaults.buttonColors(containerColor = Accent),
                ) { Text("Continue as guest", color = Color(0xFF08130C)) }
                OutlinedButton(onClick = onBack) { Text("Back") }
            }
        }
    }
}

private fun money(v: Double): String = String.format(Locale.US, "%,.2f", v)

@Composable
private fun CabinetScreen(
    positions: List<Position>,
    onQuantity: (String, Int) -> Unit,
    onForecast: () -> Unit,
) {
    var pendingDelete by remember { mutableStateOf<Position?>(null) }
    val startMonth = remember { Calendar.getInstance().get(Calendar.MONTH) }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Cabinet", fontSize = 24.sp, fontWeight = FontWeight.Bold)
                Text("Demo portfolio", color = Muted, fontSize = 13.sp)
            }
            Text(
                "Demo prices. Changes are not saved for guests.",
                color = Muted, fontSize = 13.sp,
            )
            Spacer(Modifier.height(6.dp))
        }
        items(positions, key = { it.symbol }) { p ->
            Card(colors = CardDefaults.cardColors(containerColor = SurfaceColor)) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column {
                            Text(p.symbol, fontWeight = FontWeight.Bold)
                            Text(p.name, color = Muted, fontSize = 12.sp)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("$" + money(p.value), fontWeight = FontWeight.Bold)
                            Text(
                                "price " + money(p.price) + " · yield " +
                                    String.format(Locale.US, "%.1f", p.yieldPct) + "%",
                                color = Muted, fontSize = 12.sp,
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedButton(
                                onClick = {
                                    if (p.quantity <= 1) pendingDelete = p
                                    else onQuantity(p.symbol, p.quantity - 1)
                                },
                            ) { Text("−") }
                            Text(p.quantity.toString(), fontWeight = FontWeight.Bold)
                            OutlinedButton(
                                onClick = { onQuantity(p.symbol, p.quantity + 1) },
                            ) { Text("+") }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(if (p.nextDeclared) Accent else Estimated),
                            )
                            val m = MONTH_NAMES[(startMonth + p.nextPayoutMonth) % 12]
                            Text(
                                "  Next: $m ${p.payoutDay} · $" + money(p.nextAmount),
                                fontSize = 13.sp,
                            )
                        }
                    }
                }
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = Surface2)) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        "Current market value: $" + money(positions.sumOf { it.value }),
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        "Expected dividends / year: $" +
                            money(positions.sumOf { it.annualDividends }),
                        color = Muted,
                    )
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = onForecast,
                        colors = ButtonDefaults.buttonColors(containerColor = Accent),
                    ) { Text("Forecast payouts", color = Color(0xFF08130C)) }
                }
            }
        }
    }

    pendingDelete?.let { p ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Remove ${p.symbol}?") },
            text = { Text("Quantity reached zero. The position will be removed.") },
            confirmButton = {
                TextButton(onClick = {
                    onQuantity(p.symbol, 0)
                    pendingDelete = null
                }) { Text("Remove") }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun ForecastScreen(positions: List<Position>) {
    var months by remember { mutableStateOf(6) }
    val payouts = remember(positions.toList(), months) { forecastPayouts(positions, months) }
    val startMonth = remember { Calendar.getInstance().get(Calendar.MONTH) }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Payout forecast", fontSize = 24.sp, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(3, 6, 12).forEach { m ->
                        if (m == months) {
                            Button(
                                onClick = { months = m },
                                colors = ButtonDefaults.buttonColors(containerColor = Accent),
                            ) { Text("$m mo", color = Color(0xFF08130C)) }
                        } else {
                            OutlinedButton(onClick = { months = m }) { Text("$m mo") }
                        }
                    }
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(Modifier.size(10.dp).clip(CircleShape).background(Accent))
                Text("Declared", color = Muted, fontSize = 13.sp)
                Box(Modifier.size(10.dp).clip(CircleShape).background(Estimated))
                Text("Estimated from history", color = Muted, fontSize = 13.sp)
            }
            Spacer(Modifier.height(8.dp))
            Card(colors = CardDefaults.cardColors(containerColor = SurfaceColor)) {
                PayoutChart(payouts = payouts, startMonth = startMonth)
            }
            Spacer(Modifier.height(8.dp))
        }
        items((0 until months).toList()) { offset ->
            val rows = payouts.filter { it.monthOffset == offset }
            val declared = rows.filter { it.declared }.sumOf { it.amount }
            val estimated = rows.filter { !it.declared }.sumOf { it.amount }
            Card(colors = CardDefaults.cardColors(containerColor = SurfaceColor)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(MONTH_NAMES[(startMonth + offset) % 12], fontWeight = FontWeight.Bold)
                    Text("declared " + money(declared), color = Muted, fontSize = 13.sp)
                    Text("estimated " + money(estimated), color = Muted, fontSize = 13.sp)
                    Text("$" + money(declared + estimated), fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun PayoutChart(payouts: List<Payout>, startMonth: Int) {
    if (payouts.isEmpty()) {
        Text("No payouts in this horizon.", color = Muted, modifier = Modifier.padding(16.dp))
        return
    }
    val peak = payouts.maxOf { it.amount }
    Column(modifier = Modifier.padding(14.dp)) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp),
        ) {
            val slot = size.width / payouts.size
            val barWidth = (slot * 0.62f).coerceAtMost(56f)
            payouts.forEachIndexed { i, p ->
                val h = (p.amount / peak).toFloat() * (size.height - 24f)
                val x = slot * i + (slot - barWidth) / 2f
                val top = size.height - h
                val color = if (p.declared) Accent else Estimated
                drawRoundRect(
                    color = color,
                    topLeft = Offset(x, top),
                    size = androidx.compose.ui.geometry.Size(barWidth, h),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(6f, 6f),
                )
                if (!p.declared) {
                    // Simple hatching over estimated bars.
                    var hx = x - h
                    while (hx < x + barWidth) {
                        drawLine(
                            color = Color(0xFFC79A2E),
                            start = Offset(hx.coerceIn(x, x + barWidth), size.height),
                            end = Offset((hx + h).coerceIn(x, x + barWidth), top),
                            strokeWidth = 3f,
                        )
                        hx += 14f
                    }
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            payouts.forEach { p ->
                Text(
                    MONTH_NAMES[(startMonth + p.monthOffset) % 12] + " " + p.day,
                    color = Muted,
                    fontSize = 9.sp,
                    maxLines = 1,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            "One bar per payout. Total: $" + money(payouts.sumOf { it.amount }),
            color = Muted, fontSize = 13.sp,
        )
    }
}
