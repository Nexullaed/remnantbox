package com.remnantbox.app.core.ui.components

import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.background
import androidx.glance.layout.Column
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.LinearProgressIndicator
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.remnantbox.app.core.ui.theme.MidnightNavy
import com.remnantbox.app.core.ui.theme.PowderBlue
import com.remnantbox.app.core.ui.theme.SkyBlue

class RbProgressWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val preferences = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val done = preferences.getInt("done", 0)
        val total = preferences.getInt("total", 0)

        val textStyle = TextStyle(
            color = ColorProvider(Color.White),
            fontSize = 14.sp,
        )

        provideContent {
            Column(
                modifier = GlanceModifier
    .fillMaxSize()
    .background(ColorProvider(MidnightNavy))
    .padding(16.dp),
            ) {
                Text("Study progress", style = textStyle)
                Spacer(GlanceModifier.height(8.dp))

                if (total <= 0) {
                    Text(
                        "Plan a session to see progress.",
                        style = textStyle,
                    )
                } else {
                    val fraction = (done.toFloat() / total).coerceIn(0f, 1f)

                    LinearProgressIndicator(
                        progress = fraction,
                        modifier = GlanceModifier.fillMaxWidth(),
                        color = ColorProvider(SkyBlue),
                        backgroundColor = ColorProvider(PowderBlue),
                    )

                    Spacer(GlanceModifier.height(8.dp))

                    Text(
                        "$done of $total sessions done",
                        style = textStyle,
                    )
                }
            }
        }
    }

    companion object {
        private const val PREFS = "rb_widget"

        suspend fun publish(context: Context, done: Int, total: Int) {
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit()
                .putInt("done", done.coerceAtLeast(0))
                .putInt("total", total.coerceAtLeast(0))
                .apply()

            RbProgressWidget().updateAll(context)
        }

        suspend fun clear(context: Context) {
            publish(context, 0, 0)
        }
    }
}

class RbProgressWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = RbProgressWidget()
}
