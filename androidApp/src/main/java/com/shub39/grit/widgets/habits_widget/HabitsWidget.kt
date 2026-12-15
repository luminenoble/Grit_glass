/*
 * Copyright (C) 2026  Shubham Gorai
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */
package com.shub39.grit.widgets.habits_widget

import android.content.Context
import android.graphics.Paint
import android.text.TextPaint
import android.os.Build
import android.util.TypedValue
import android.widget.RemoteViews
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import androidx.glance.GlanceComposable
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.AndroidRemoteViews
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.components.TitleBar
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.items
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.material3.ColorProviders
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.shub39.grit.R
import com.shub39.grit.app.MainActivity
import com.shub39.grit.core.habits.Habit
import com.shub39.grit.core.habits.HabitRepo
import com.shub39.grit.core.interfaces.SettingsDatastore
import com.shub39.grit.core.now
import com.shub39.grit.core.settings.WidgetTextSize
import com.shub39.grit.core.tasks.titleColorStops
import com.shub39.grit.shared.ui.theme.GlassTokens
import com.shub39.grit.shared.ui.theme.GritBaseColors
import com.shub39.grit.shared.ui.theme.titleColor
import com.shub39.grit.widgets.bodyFontSize
import com.shub39.grit.widgets.gradientTitle
import com.shub39.grit.widgets.itemPadding
import com.shub39.grit.widgets.itemSpacing
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import org.koin.core.component.KoinComponent
import org.koin.core.component.get

/**
 * Today's habits (docs/项目概览.md §6): those due on this day of the week and not suspended, done
 * ones settled into the deeper beige. Tapping one ticks it off for today, or takes the tick back.
 */
class HabitsWidget : GlanceAppWidget(), KoinComponent {
    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val repo = get<HabitRepo>()
        val habits = repo.getHabitsFlow()
        val initialHabits = habits.first()
        // Read before the first frame, as the tasks widget does, so it never starts at Medium.
        val textSizes = get<SettingsDatastore>().getWidgetTextSizeFlow()
        val initialTextSize = textSizes.first()

        provideContent {
            val scope = rememberCoroutineScope()
            val size = LocalSize.current
            val all by habits.collectAsState(initialHabits)
            val textSize by textSizes.collectAsState(initialTextSize)
            // Read on every composition: the date receiver updates the widget when the day turns.
            val today = LocalDate.now()

            key(size) {
                GlanceTheme(colors = ColorProviders(GritBaseColors, GritBaseColors)) {
                    Content(
                        habits = all.filter { it.isActiveOn(today) },
                        today = today,
                        textSize = textSize,
                        onToggle = { habit ->
                            scope.launch {
                                runCatching {
                                    repo.setHabitDone(habit.id, today, !habit.isDoneOn(today))
                                }
                            }
                        },
                    )
                }
            }
        }
    }

    override suspend fun providePreview(context: Context, widgetCategory: Int) {
        val today = LocalDate.now()
        val textSize = get<SettingsDatastore>().getWidgetTextSizeFlow().first()
        provideContent {
            Content(
                habits =
                    listOf(
                        Habit(id = 1, title = "Read 20 pages", doneOn = listOf(today)),
                        Habit(id = 2, title = "Stretch", titleColor = "#2F6E8F"),
                        Habit(id = 3, title = "No phone after 11 pm"),
                    ),
                today = today,
                textSize = textSize,
                onToggle = {},
            )
        }
    }
}

/**
 * One habit row in the tasks widget's own row layout. The launcher reuses row views between
 * habits, so every property is set on every bind.
 */
@Composable
@GlanceComposable
private fun HabitRow(
    habit: Habit,
    done: Boolean,
    textSize: WidgetTextSize,
    titleWidth: androidx.compose.ui.unit.Dp,
    modifier: GlanceModifier = GlanceModifier,
) {
    val context = LocalContext.current
    val metrics = context.resources.displayMetrics
    fun px(dp: androidx.compose.ui.unit.Dp) = (dp.value * metrics.density).roundToInt()
    val pad = textSize.itemPadding
    val vertical = px(textSize.itemSpacing + pad)
    // A ticked habit drops its colour for the quiet done style.
    val stops =
        if (done) null else titleColorStops(habit.titleColor)?.map { it or 0xFF000000.toInt() }
    val paint =
        TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.textSize =
                TypedValue.applyDimension(
                    TypedValue.COMPLEX_UNIT_SP,
                    textSize.bodyFontSize.value,
                    metrics,
                )
        }
    val views =
        RemoteViews(context.packageName, R.layout.widget_task_row).apply {
            setInt(
                R.id.widget_task_title,
                "setBackgroundResource",
                if (done) R.drawable.widget_glass_item_done else R.drawable.widget_glass_item,
            )
            setViewPadding(R.id.widget_task_title, px(pad * 2), vertical, px(pad * 2), vertical)
            setTextViewTextSize(
                R.id.widget_task_title,
                TypedValue.COMPLEX_UNIT_SP,
                textSize.bodyFontSize.value,
            )
            setTextColor(
                R.id.widget_task_title,
                if (done) GlassTokens.SecondaryText.toArgb()
                else stops?.first() ?: titleColor(null).toArgb(),
            )
            setTextViewText(
                R.id.widget_task_title,
                if (done) "✓  ${habit.title}"
                else gradientTitle(habit.title, stops.orEmpty(), paint, px(titleWidth)),
            )
        }
    AndroidRemoteViews(views, modifier)
}

@Composable
@GlanceComposable
private fun Content(
    habits: List<Habit>,
    today: LocalDate,
    textSize: WidgetTextSize,
    onToggle: (Habit) -> Unit,
) {
    val done = habits.count { it.isDoneOn(today) }
    val size = LocalSize.current
    Column(
        modifier =
            GlanceModifier.fillMaxSize()
                .background(ImageProvider(R.drawable.widget_glass_bg))
                .then(
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S)
                        GlanceModifier.cornerRadius(24.dp)
                    else GlanceModifier
                )
                .clickable(actionStartActivity<MainActivity>())
    ) {
        TitleBar(
            startIcon = ImageProvider(R.drawable.heat_outlined),
            title = if (habits.isEmpty()) "Habits" else "Habits  $done/${habits.size}",
        )

        if (habits.isEmpty()) {
            Text(
                text = "Nothing due today",
                style =
                    TextStyle(
                        fontSize = textSize.bodyFontSize,
                        color = ColorProvider(GlassTokens.SecondaryText),
                    ),
                modifier = GlanceModifier.padding(horizontal = 16.dp, vertical = 8.dp),
            )
            return@Column
        }

        LazyColumn(
            modifier = GlanceModifier.padding(horizontal = 8.dp).fillMaxSize(),
            horizontalAlignment = Alignment.Start,
        ) {
            items(habits, itemId = { it.id }) { habit ->
                // The row is the column's only child; the gap below is padding.
                Column(
                    GlanceModifier.fillMaxWidth().padding(bottom = textSize.itemSpacing)
                ) {
                    HabitRow(
                        habit = habit,
                        done = habit.isDoneOn(today),
                        textSize = textSize,
                        titleWidth = size.width - 16.dp - textSize.itemPadding * 4,
                        modifier = GlanceModifier.fillMaxWidth().clickable { onToggle(habit) },
                    )
                }
            }
            item { Spacer(GlanceModifier.height(4.dp)) }
        }
    }
}
