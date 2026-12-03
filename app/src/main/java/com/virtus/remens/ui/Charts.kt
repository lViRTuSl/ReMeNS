package com.virtus.remens.ui

import com.virtus.remens.data.L.t
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.virtus.remens.domain.CycleInfo
import kotlin.math.max

/** Basit çubuk grafik; isteğe bağlı normal aralık bandı ve hedef çizgisi. */
@Composable
fun BarChart(
    values: List<Float>, labels: List<String> = emptyList(), color: Color,
    band: ClosedFloatingPointRange<Float>? = null, target: Float? = null, height: Dp = 150.dp,
    highlight: (Float) -> Boolean = { false }
) {
    if (values.isEmpty()) { Text(t("Henüz veri yok"), color = MaterialTheme.colorScheme.onSurfaceVariant); return }
    val grid = MaterialTheme.colorScheme.outlineVariant
    val text = MaterialTheme.colorScheme.onSurfaceVariant
    Column {
        Canvas(Modifier.fillMaxWidth().height(height)) {
            val top = max(values.max(), max(band?.endInclusive ?: 0f, target ?: 0f)) * 1.15f
            val maxV = if (top <= 0f) 1f else top
            fun yOf(v: Float) = size.height - v / maxV * size.height
            band?.let {
                drawRect(Pal.ok.copy(alpha = 0.10f), Offset(0f, yOf(it.endInclusive)), Size(size.width, yOf(it.start) - yOf(it.endInclusive)))
            }
            target?.let { drawLine(Pal.ok, Offset(0f, yOf(it)), Offset(size.width, yOf(it)), strokeWidth = 2f) }
            drawLine(grid, Offset(0f, size.height), Offset(size.width, size.height), 1f)
            val slot = size.width / values.size
            val bw = slot * 0.62f
            values.forEachIndexed { i, v ->
                val x = i * slot + (slot - bw) / 2
                val c = if (highlight(v)) Pal.warn else color
                drawRoundRect(c, Offset(x, yOf(v)), Size(bw, size.height - yOf(v)), CornerRadius(6f, 6f))
            }
        }
        if (labels.isNotEmpty()) {
            androidx.compose.foundation.layout.Row(Modifier.fillMaxWidth()) {
                labels.forEach { Text(it, Modifier.weight(1f), style = MaterialTheme.typography.labelSmall, color = text, maxLines = 1) }
            }
        }
    }
}

/** Çizgi grafik (null değerler atlanır), isteğe bağlı dikey işaret çizgisi. */
@Composable
fun LineChart(values: List<Float?>, color: Color, marker: Int? = null, height: Dp = 150.dp, minY: Float? = null, maxY: Float? = null) {
    val pts = values.withIndex().filter { it.value != null }
    if (pts.size < 2) { Text(t("Grafik için en az 2 kayıt gerekli"), color = MaterialTheme.colorScheme.onSurfaceVariant); return }
    val grid = MaterialTheme.colorScheme.outlineVariant
    Canvas(Modifier.fillMaxWidth().height(height)) {
        val lo = minY ?: (pts.minOf { it.value!! } - 0.2f)
        val hi = maxY ?: (pts.maxOf { it.value!! } + 0.2f)
        val span = if (hi - lo <= 0f) 1f else hi - lo
        val stepX = size.width / max(1, values.size - 1)
        fun p(i: Int, v: Float) = Offset(i * stepX, size.height - (v - lo) / span * size.height)
        drawLine(grid, Offset(0f, size.height), Offset(size.width, size.height), 1f)
        marker?.let { m -> drawLine(Pal.ovulation, Offset(m * stepX, 0f), Offset(m * stepX, size.height), 3f) }
        val path = Path()
        pts.forEachIndexed { k, iv ->
            val o = p(iv.index, iv.value!!)
            if (k == 0) path.moveTo(o.x, o.y) else path.lineTo(o.x, o.y)
        }
        drawPath(path, color, style = Stroke(width = 4f, cap = StrokeCap.Round))
        pts.forEach { iv -> drawCircle(color, 5f, p(iv.index, iv.value!!)) }
    }
}

/** Ana ekrandaki döngü halkası. */
@Composable
fun CycleRing(info: CycleInfo, periodLen: Int, sizeDp: Dp = 220.dp, track: Color = MaterialTheme.colorScheme.surfaceVariant,
              marker: Color = MaterialTheme.colorScheme.onSurface, center: @Composable () -> Unit) {
    androidx.compose.foundation.layout.Box(Modifier.size(sizeDp), contentAlignment = androidx.compose.ui.Alignment.Center) {
        Canvas(Modifier.size(sizeDp)) {
            val total = max(info.avgCycle.toFloat(), info.cycleDay.toFloat()).coerceAtLeast(20f)
            val sw = size.minDimension * 0.09f
            val inset = sw / 2 + 4f
            val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
            val tl = Offset(inset, inset)
            fun ang(day: Float) = -90f + day / total * 360f
            drawArc(track, 0f, 360f, false, tl, arcSize, style = Stroke(sw))
            drawArc(Pal.period, ang(0f), periodLen / total * 360f, false, tl, arcSize, style = Stroke(sw, cap = StrokeCap.Round))
            val lastStart = info.lastStart
            if (lastStart != null) {
                val fs = com.virtus.remens.domain.CycleEngine.between(lastStart, info.fertileStart).toFloat()
                val fl = com.virtus.remens.domain.CycleEngine.between(info.fertileStart, info.fertileEnd).toFloat() + 1
                if (fs >= 0) drawArc(Pal.fertile.copy(alpha = 0.7f), ang(fs), fl / total * 360f, false, tl, arcSize, style = Stroke(sw))
                val ov = com.virtus.remens.domain.CycleEngine.between(lastStart, info.ovulation).toFloat()
                if (ov >= 0) drawArc(Pal.ovulation, ang(ov), 1f / total * 360f, false, tl, arcSize, style = Stroke(sw))
                // bugün işareti
                val a = Math.toRadians(ang(info.cycleDay - 0.5f).toDouble())
                val r = arcSize.width / 2
                val c = Offset(size.width / 2, size.height / 2)
                drawCircle(marker, sw * 0.42f, Offset(c.x + (r * kotlin.math.cos(a)).toFloat(), c.y + (r * kotlin.math.sin(a)).toFloat()))
            }
        }
        center()
    }
}
