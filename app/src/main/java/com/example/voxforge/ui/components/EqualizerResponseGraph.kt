package com.example.voxforge.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.voxforge.dsp.EqualizerConfig
import com.example.voxforge.dsp.EqualizerEffect
import com.example.voxforge.ui.theme.CyanSignal
import com.example.voxforge.ui.theme.EmeraldSafe
import com.example.voxforge.ui.theme.StudioBorder
import com.example.voxforge.ui.theme.StudioRack
import com.example.voxforge.ui.theme.TextMuted
import kotlin.math.ln
import kotlin.math.pow

@Composable
fun EqualizerResponseGraph(
    config: EqualizerConfig,
    modifier: Modifier = Modifier
) {
    val freqPoints = remember {
        FloatArray(64) { i ->
            val t = i / 63f
            (20.0 * 1000.0.pow(t.toDouble())).toFloat()
        }
    }
    val responseDb = remember(config) {
        EqualizerEffect.computeMagnitudeCurveDb(config, freqPoints)
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("eq_frequency_graph"),
        shape = RoundedCornerShape(10.dp),
        color = StudioRack,
        border = BorderStroke(1.dp, StudioBorder)
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "EQ FREQUENCY RESPONSE",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
                Text(
                    text = "±15 dB",
                    style = MaterialTheme.typography.labelSmall,
                    color = CyanSignal
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(92.dp)
            ) {
                val w = size.width
                val h = size.height
                val midY = h * 0.5f

                listOf(-6f, 0f, 6f).forEach { db ->
                    val y = midY - (db / 15f) * (h * 0.45f)
                    drawLine(
                        color = if (db == 0f) Color(0xFF3A4A66) else Color(0xFF1F2838),
                        start = Offset(0f, y),
                        end = Offset(w, y),
                        strokeWidth = if (db == 0f) 1.5f else 1f
                    )
                }
                listOf(100f, 1000f, 10000f).forEach { fMark ->
                    val xNorm = (ln(fMark / 20f) / ln(1000f)).coerceIn(0f, 1f)
                    drawLine(
                        color = Color(0xFF1F2838),
                        start = Offset(xNorm * w, 0f),
                        end = Offset(xNorm * w, h),
                        strokeWidth = 1f
                    )
                }

                val linePath = Path()
                val fillPath = Path()
                responseDb.forEachIndexed { idx, db ->
                    val x = (idx / (responseDb.size - 1f)) * w
                    val y = (midY - (db / 15f) * (h * 0.45f)).coerceIn(2f, h - 2f)
                    if (idx == 0) {
                        linePath.moveTo(x, y)
                        fillPath.moveTo(x, midY)
                        fillPath.lineTo(x, y)
                    } else {
                        linePath.lineTo(x, y)
                        fillPath.lineTo(x, y)
                    }
                }
                fillPath.lineTo(w, midY)
                fillPath.close()

                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        listOf(CyanSignal.copy(alpha = 0.25f), Color.Transparent)
                    )
                )
                drawPath(
                    path = linePath,
                    color = CyanSignal,
                    style = Stroke(width = 3f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )

                val bands = listOf(
                    config.lowFreqHz to config.lowGainDb,
                    config.mid1FreqHz to config.mid1GainDb,
                    config.mid2FreqHz to config.mid2GainDb,
                    config.mid3FreqHz to config.mid3GainDb,
                    config.highFreqHz to config.highGainDb
                )
                bands.forEach { (freq, gain) ->
                    val xNorm = (ln(freq.coerceIn(20f, 20000f) / 20f) / ln(1000f)).coerceIn(0f, 1f)
                    val x = xNorm * w
                    val y = (midY - (gain / 15f) * (h * 0.45f)).coerceIn(4f, h - 4f)
                    drawCircle(color = StudioRack, radius = 6f, center = Offset(x, y))
                    drawCircle(color = EmeraldSafe, radius = 4f, center = Offset(x, y))
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                listOf("20 Hz", "100 Hz", "1 kHz", "10 kHz", "20 kHz").forEach { lbl ->
                    Text(text = lbl, style = MaterialTheme.typography.labelSmall, color = TextMuted)
                }
            }
        }
    }
}
