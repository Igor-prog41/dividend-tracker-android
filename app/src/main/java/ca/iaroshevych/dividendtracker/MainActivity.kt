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
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.CompositionLocalProvider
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
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Calendar
import java.util.Locale

/** Theme palette. Accents (declared green, estimated yellow) are shared. */
private data class Palette(
    val bg: Color,
    val surface: Color,
    val surface2: Color,
    val text: Color,
    val muted: Color,
)

private val DarkPalette = Palette(
    bg = Color(0xFF0F1419),
    surface = Color(0xFF1A2129),
    surface2 = Color(0xFF222C37),
    text = Color(0xFFE8EEF4),
    muted = Color(0xFF93A3B3),
)

private val LightPalette = Palette(
    bg = Color(0xFFF4F6F8),
    surface = Color(0xFFFFFFFF),
    surface2 = Color(0xFFE3EAF0),
    text = Color(0xFF16202A),
    muted = Color(0xFF5A6B7A),
)

private val LocalPalette = compositionLocalOf { DarkPalette }
private val Accent = Color(0xFF3FB96F)
private val Estimated = Color(0xFFE3B341)
private val FULL_MONTH_NAMES = listOf(
    "January", "February", "March", "April", "May", "June",
    "July", "August", "September", "October", "November", "December",
)

private enum class Screen { HOME, SIGN_IN, REGISTER, CABINET, FORECAST }

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val repository: DividendRepository = DemoRepository()
        val prefs = getSharedPreferences("settings", MODE_PRIVATE)
        setContent {
            var darkTheme by remember {
                mutableStateOf(prefs.getBoolean("dark_theme", true))
            }
            val palette = if (darkTheme) DarkPalette else LightPalette
            val scheme = if (darkTheme) {
                darkColorScheme(
                    primary = Accent,
                    background = palette.bg,
                    surface = palette.surface,
                    onBackground = palette.text,
                    onSurface = palette.text,
                )
            } else {
                lightColorScheme(
                    primary = Accent,
                    background = palette.bg,
                    surface = palette.surface,
                    onBackground = palette.text,
                    onSurface = palette.text,
                )
            }
            MaterialTheme(colorScheme = scheme) {
                CompositionLocalProvider(LocalPalette provides palette) {
                    Surface(modifier = Modifier.fillMaxSize(), color = palette.bg) {
                        App(
                            repository = repository,
                            darkTheme = darkTheme,
                            onToggleTheme = {
                                darkTheme = !darkTheme
                                prefs.edit().putBoolean("dark_theme", darkTheme).apply()
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun App(repository: DividendRepository, darkTheme: Boolean, onToggleTheme: () -> Unit) {
    var screen by remember { mutableStateOf(Screen.HOME) }
    val positions = remember { mutableStateListOf<Position>().apply { addAll(repository.demoPositions()) } }

    Column(modifier = Modifier.fillMaxSize()) {
        TopBar(
            darkTheme = darkTheme,
            onToggleTheme = onToggleTheme,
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
private fun TopBar(
    darkTheme: Boolean,
    onToggleTheme: () -> Unit,
    onCabinet: () -> Unit,
    onForecast: () -> Unit,
    onHome: () -> Unit,
) {
    val palette = LocalPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(palette.surface)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        TextButton(onClick = onHome) {
            Text("Dividend Tracker", color = palette.text, fontWeight = FontWeight.Bold, fontSize = 18.sp)
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onCabinet) { Text("Cabinet", color = Accent) }
            TextButton(onClick = onForecast) { Text("Forecast", color = Accent) }
            OutlinedButton(onClick = onToggleTheme) {
                Text(if (darkTheme) "Light" else "Dark", color = palette.text)
            }
        }
    }
}

@Composable
private fun HomeScreen(onGuest: () -> Unit, onSignIn: () -> Unit, onRegister: () -> Unit) {
    val palette = LocalPalette.current
    Card(colors = CardDefaults.cardColors(containerColor = palette.surface)) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text("See your dividends coming", fontSize = 24.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Text(
                "Enter tickers and quantities, get a payout forecast for the " +
                    "next 3, 6 or 12 months. Declared payouts in green, " +
                    "estimated ones in yellow.",
                color = palette.muted,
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
                color = palette.muted, fontSize = 13.sp,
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
    val palette = LocalPalette.current
    Card(colors = CardDefaults.cardColors(containerColor = palette.surface)) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text(title, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Text(text, color = palette.muted)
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
    val palette = LocalPalette.current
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
                Text("Demo portfolio", color = palette.muted, fontSize = 13.sp)
            }
            Text(
                "Demo prices. Changes are not saved for guests.",
                color = palette.muted, fontSize = 13.sp,
            )
            Spacer(Modifier.height(6.dp))
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = palette.surface2)) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        "Current market value: $" + money(positions.sumOf { it.value }),
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        "Expected dividends / year: $" +
                            money(positions.sumOf { it.annualDividends }),
                        color = palette.muted,
                    )
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = onForecast,
                        colors = ButtonDefaults.buttonColors(containerColor = Accent),
                    ) { Text("Forecast payouts", color = Color(0xFF08130C)) }
                }
            }
        }
        items(positions, key = { it.symbol }) { p ->
            Card(colors = CardDefaults.cardColors(containerColor = palette.surface)) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column {
                            Text(p.symbol, fontWeight = FontWeight.Bold)
                            Text(p.name, color = palette.muted, fontSize = 12.sp)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("$" + money(p.value), fontWeight = FontWeight.Bold)
                            Text(
                                "Price $" + money(p.price) + " (" + p.priceDate + ") · yield " +
                                    String.format(Locale.US, "%.1f", p.yieldPct) + "%",
                                color = palette.muted, fontSize = 12.sp,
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
            Text(
                "Demo data, not investment advice. Prices show the date they are actual for.",
                color = palette.muted, fontSize = 12.sp,
                modifier = Modifier.padding(vertical = 4.dp),
            )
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
    val palette = LocalPalette.current
    var months by remember { mutableStateOf(6) }
    val payouts = remember(positions.toList(), months) { forecastPayouts(positions, months) }
    val startMonth = remember { Calendar.getInstance().get(Calendar.MONTH) }
    val startYear = remember { Calendar.getInstance().get(Calendar.YEAR) }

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
                Text("Declared", color = palette.muted, fontSize = 13.sp)
                Box(Modifier.size(10.dp).clip(CircleShape).background(Estimated))
                Text("Estimated from history", color = palette.muted, fontSize = 13.sp)
            }
            Spacer(Modifier.height(8.dp))
            Card(colors = CardDefaults.cardColors(containerColor = palette.surface)) {
                PayoutChart(payouts = payouts, months = months)
            }
            Spacer(Modifier.height(8.dp))
        }
        items((0 until months).toList()) { offset ->
            val rows = payouts.filter { it.monthOffset == offset }
                .sortedWith(compareBy({ it.day }, { it.symbol }))
            val monthIndex = (startMonth + offset) % 12
            val year = startYear + (startMonth + offset) / 12
            Card(colors = CardDefaults.cardColors(containerColor = palette.surface)) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            FULL_MONTH_NAMES[monthIndex] + " " + year,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            "$" + money(rows.sumOf { it.amount }),
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    if (rows.isEmpty()) {
                        Spacer(Modifier.height(6.dp))
                        Text("No payouts", color = palette.muted, fontSize = 13.sp)
                    }
                    rows.forEach { payout ->
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                MONTH_NAMES[monthIndex] + " " + payout.day,
                                color = palette.muted, fontSize = 13.sp,
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Box(
                                    Modifier.size(8.dp).clip(CircleShape)
                                        .background(if (payout.declared) Accent else Estimated),
                                )
                                Text(payout.symbol, fontSize = 13.sp)
                            }
                            Text("$" + money(payout.amount), fontSize = 13.sp)
                        }
                    }
                }
            }
        }
    }
}

/**
 * Calendar-axis chart: bars sit on their payout dates with empty gaps,
 * not evenly spaced. Aggregation by horizon: 3 months = one column per
 * day, 6 months = weekly columns, 12 months = four weekly columns per
 * month. Dollar scale with gridlines on the left, one large month label
 * under each month span. Declared (green) stacks below estimated
 * (yellow, hatched).
 */
@Composable
private fun PayoutChart(payouts: List<Payout>, months: Int) {
    val palette = LocalPalette.current
    if (payouts.isEmpty()) {
        Text("No payouts in this horizon.", color = palette.muted, modifier = Modifier.padding(16.dp))
        return
    }
    val cal = remember { Calendar.getInstance() }
    val startMonth = cal.get(Calendar.MONTH)
    val startYear = cal.get(Calendar.YEAR)

    // Days in each horizon month, and the day offset where it starts.
    val monthDays = remember(months) {
        (0 until months).map { offset ->
            val c = Calendar.getInstance()
            c.set(startYear, startMonth + offset, 1)
            c.getActualMaximum(Calendar.DAY_OF_MONTH)
        }
    }
    val monthStart = remember(months) {
        var acc = 0
        monthDays.map { d -> val s = acc; acc += d; s }
    }
    val totalDays = monthDays.sum()

    // Bucket payouts: start day offset + span in days + declared/estimated.
    data class Bucket(val startDay: Int, val spanDays: Int, val declared: Double, val estimated: Double)
    val buckets = remember(payouts, months) {
        val map = sortedMapOf<Int, Bucket>()
        for (p in payouts) {
            val dayOfHorizon = monthStart[p.monthOffset] + (p.day - 1).coerceIn(0, monthDays[p.monthOffset] - 1)
            val (bucketStart, span) = when (months) {
                3 -> dayOfHorizon to 1
                6 -> (dayOfHorizon / 7 * 7) to 7
                else -> {
                    // Four weekly columns per month: days 1-7, 8-14, 15-21, 22-end.
                    val weekInMonth = ((p.day - 1) / 7).coerceAtMost(3)
                    val start = monthStart[p.monthOffset] + weekInMonth * 7
                    val spanDays = if (weekInMonth < 3) 7
                        else monthDays[p.monthOffset] - 21
                    start to spanDays
                }
            }
            val old = map[bucketStart]
            map[bucketStart] = Bucket(
                startDay = bucketStart,
                spanDays = span,
                declared = (old?.declared ?: 0.0) + if (p.declared) p.amount else 0.0,
                estimated = (old?.estimated ?: 0.0) + if (p.declared) 0.0 else p.amount,
            )
        }
        map.values.toList()
    }
    val peak = buckets.maxOf { it.declared + it.estimated }
    // Nice ceiling strictly above the peak (with headroom), so no bar
    // can ever reach or cross the top of the plot area.
    val scaleMax = remember(peak) {
        val target = peak * 1.15
        var magnitude = 1.0
        while (magnitude * 10 <= target) magnitude *= 10
        val mantissa = target / magnitude
        val nice = when {
            mantissa <= 1.0 -> 1.0
            mantissa <= 2.0 -> 2.0
            mantissa <= 2.5 -> 2.5
            mantissa <= 5.0 -> 5.0
            else -> 10.0
        }
        nice * magnitude
    }

    Column(modifier = Modifier.padding(14.dp)) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(260.dp),
        ) {
            val leftPad = 52.dp.toPx()
            val bottomPad = 30.dp.toPx()
            val topPad = 8.dp.toPx()
            val plotW = size.width - leftPad - 6.dp.toPx()
            val plotH = size.height - bottomPad - topPad
            val baseline = topPad + plotH
            fun x(day: Float) = leftPad + day / totalDays * plotW
            fun y(amount: Double) = baseline - (amount / scaleMax).toFloat() * plotH

            val labelPaint = android.graphics.Paint().apply {
                color = palette.muted.toArgb()
                textSize = 12.dp.toPx()
                isAntiAlias = true
            }
            val monthPaint = android.graphics.Paint().apply {
                color = palette.text.toArgb()
                textSize = 15.dp.toPx()
                isAntiAlias = true
                typeface = android.graphics.Typeface.DEFAULT_BOLD
            }

            // Dollar scale: gridlines + labels from zero upward.
            val gridSteps = 4
            for (i in 0..gridSteps) {
                val amount = scaleMax * i / gridSteps
                val gy = y(amount)
                drawLine(
                    color = if (i == 0) palette.muted else palette.surface2,
                    start = Offset(leftPad, gy),
                    end = Offset(leftPad + plotW, gy),
                    strokeWidth = if (i == 0) 2f else 1.5f,
                )
                val label = "$" + if (amount % 1.0 == 0.0) amount.toInt().toString()
                    else String.format(Locale.US, "%.1f", amount)
                drawContext.canvas.nativeCanvas.drawText(
                    label,
                    leftPad - 8.dp.toPx() - labelPaint.measureText(label),
                    gy + labelPaint.textSize / 3,
                    labelPaint,
                )
            }

            // Month separators and one large label per month span.
            for (offset in 0 until months) {
                val label = MONTH_NAMES[(startMonth + offset) % 12]
                val center = x(monthStart[offset] + monthDays[offset] / 2f)
                drawContext.canvas.nativeCanvas.drawText(
                    label,
                    center - monthPaint.measureText(label) / 2,
                    baseline + 22.dp.toPx(),
                    monthPaint,
                )
            }

            // Bars on their calendar positions, declared below estimated.
            for (b in buckets) {
                val spanW = b.spanDays.toFloat() / totalDays * plotW
                val barW = (spanW * 0.72f).coerceAtLeast(3.dp.toPx())
                val bx = x(b.startDay.toFloat()) + (spanW - barW) / 2f
                if (b.declared > 0) {
                    drawRect(
                        color = Accent,
                        topLeft = Offset(bx, y(b.declared)),
                        size = androidx.compose.ui.geometry.Size(barW, baseline - y(b.declared)),
                    )
                }
                if (b.estimated > 0) {
                    val top = y(b.declared + b.estimated)
                    val bottom = y(b.declared)
                    drawRect(
                        color = Estimated,
                        topLeft = Offset(bx, top),
                        size = androidx.compose.ui.geometry.Size(barW, bottom - top),
                    )
                    // Hatching clipped to the estimated segment.
                    with(drawContext.canvas) {
                        save()
                        clipRect(androidx.compose.ui.geometry.Rect(bx, top, bx + barW, bottom))
                        var hx = bx - (bottom - top)
                        while (hx < bx + barW) {
                            drawLine(
                                color = Color(0xFFC79A2E),
                                start = Offset(hx, bottom),
                                end = Offset(hx + (bottom - top), top),
                                strokeWidth = 3f,
                            )
                            hx += 12f
                        }
                        restore()
                    }
                }
            }
            // Month separators on top of the bars: a clear contrasting
            // line at every month boundary, all horizons.
            for (offset in 1 until months) {
                val mx = x(monthStart[offset].toFloat())
                drawLine(
                    color = palette.muted.copy(alpha = 0.75f),
                    start = Offset(mx, topPad),
                    end = Offset(mx, baseline),
                    strokeWidth = 2.dp.toPx(),
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        val aggregation = when (months) {
            3 -> "One column per payout day."
            6 -> "Payouts summed by week."
            else -> "Four weekly columns per month."
        }
        Text(
            aggregation + " Total: $" + money(payouts.sumOf { it.amount }),
            color = palette.muted, fontSize = 13.sp,
        )
    }
}
