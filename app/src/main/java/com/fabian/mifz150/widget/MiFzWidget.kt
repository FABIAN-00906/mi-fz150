package com.fabian.mifz150.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.fabian.mifz150.MainActivity
import com.fabian.mifz150.MiFzApp
import com.fabian.mifz150.domain.DueState
import com.fabian.mifz150.domain.ReminderCalculator
import com.fabian.mifz150.ui.components.ReminderTexts
import com.fabian.mifz150.ui.theme.Palette
import com.fabian.mifz150.util.Format

/** Lo que muestra el widget, ya calculado. */
data class WidgetData(val km: String, val estimate: String?, val lines: List<Pair<String, Color>>)

/** Widget de la pantalla de inicio: kilometraje y lo próximo que toca. */
class MiFzWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val data = load(context)
        provideContent { Content(data) }
    }

    private suspend fun load(context: Context): WidgetData {
        val container = (context.applicationContext as MiFzApp).container
        val estimate = container.odometer.currentEstimate()
        val urgent = ReminderCalculator.mostUrgentFirst(container.maintenance.currentReminders())
            .filter { it.needsAttention }
            .take(MAX_LINES)
        return WidgetData(
            km = Format.km(estimate.lastKnownKm),
            estimate = if (estimate.isEstimated) "≈ ${Format.km(estimate.estimatedKm)} hoy" else null,
            lines = if (urgent.isEmpty()) {
                listOf("Todo al día" to Palette.Ok)
            } else {
                urgent.map { r ->
                    val detail = ReminderTexts.remaining(r)?.substringBefore(" · ")
                    "${r.type.label}${detail?.let { " · $it" }.orEmpty()}" to
                        if (r.state == DueState.OVERDUE) Palette.Overdue else Palette.Soon
                }
            },
        )
    }

    @Composable
    private fun Content(data: WidgetData) {
        Box(
            GlanceModifier
                .fillMaxSize()
                .cornerRadius(24.dp)
                .background(Palette.Night)
                .clickable(actionStartActivity<MainActivity>())
                .padding(14.dp),
        ) {
            Column(GlanceModifier.fillMaxWidth()) {
                Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("MI FZ", style = TextStyle(color = ColorProvider(Palette.Cyan), fontWeight = FontWeight.Bold, fontSize = 12.sp))
                    Spacer(GlanceModifier.width(8.dp))
                    data.estimate?.let {
                        Text(it, style = TextStyle(color = ColorProvider(Palette.Magenta), fontSize = 12.sp))
                    }
                }
                Text(data.km, style = TextStyle(color = ColorProvider(Color.White), fontWeight = FontWeight.Bold, fontSize = 26.sp))
                Spacer(GlanceModifier.height(6.dp))
                data.lines.forEach { (text, color) ->
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = GlanceModifier.padding(vertical = 2.dp)) {
                        Box(GlanceModifier.size(8.dp).cornerRadius(4.dp).background(color)) {}
                        Spacer(GlanceModifier.width(8.dp))
                        Text(text, maxLines = 1, style = TextStyle(color = ColorProvider(Color(0xFFDDE3FF)), fontSize = 13.sp))
                    }
                }
            }
        }
    }

    companion object {
        private const val MAX_LINES = 3

        suspend fun refresh(context: Context) = MiFzWidget().updateAll(context)
    }
}

class MiFzWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = MiFzWidget()
}
