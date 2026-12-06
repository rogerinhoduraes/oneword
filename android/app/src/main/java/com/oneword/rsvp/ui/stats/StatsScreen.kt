package com.oneword.rsvp.ui.stats

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.oneword.rsvp.AppContainer
import com.oneword.rsvp.R
import com.oneword.rsvp.core.DayTotal
import com.oneword.rsvp.core.ReadingStats
import com.oneword.rsvp.core.SessionRecord
import com.oneword.rsvp.monetization.BannerAd
import com.oneword.rsvp.ui.components.GroupedDivider
import com.oneword.rsvp.ui.components.LargeTitle
import com.oneword.rsvp.ui.theme.CardColor
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle

private val Orange = Color(0xFFFF9500)
private val Indigo = Color(0xFF5856D6)
private val Purple = Color(0xFFAF52DE)

@Composable
fun StatsScreen(container: AppContainer) {
    val sessions by container.library.sessions.collectAsStateWithLifecycle(initialValue = emptyList())
    val docs by container.library.documents.collectAsStateWithLifecycle(initialValue = emptyList())
    val canShowAds by container.ads.canShowAds.collectAsStateWithLifecycle()
    val billing by container.billing.state.collectAsStateWithLifecycle()
    val zone = remember { ZoneId.systemDefault() }
    val records = remember(sessions) {
        sessions.map { SessionRecord(Instant.ofEpochMilli(it.startedAt), it.durationSeconds, it.wordsRead) }
    }
    val today = LocalDate.now(zone)
    val summary = remember(records) { ReadingStats.summarize(records, today, zone) }
    val week = remember(records) { ReadingStats.lastDays(records, today, zone) }
    val titles = remember(docs) { docs.associate { it.id to it.title } }
    val recent = remember(sessions, titles) { sessions.filter { it.documentId in titles }.take(5) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { LargeTitle(stringResource(R.string.tab_stats)) },
        bottomBar = { if (canShowAds && !billing.purchased) BannerAd() },
    ) { padding ->
        Column(
            Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            StreakCard(summary.streakDays)
            TimeSavedCard(summary.timeSavedSeconds)
            WeekChartCard(week)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MetricCard(Icons.Filled.TextFields, MaterialTheme.colorScheme.primary, "%,d".format(summary.totalWords), stringResource(R.string.stat_words), Modifier.weight(1f))
                MetricCard(Icons.Filled.Speed, Indigo, summary.averageWpm.toString(), stringResource(R.string.stat_avg_wpm), Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MetricCard(Icons.Filled.Schedule, Orange, formatMinutes(summary.totalSeconds), stringResource(R.string.stat_time), Modifier.weight(1f))
                MetricCard(Icons.AutoMirrored.Filled.MenuBook, Purple, summary.sessions.toString(), stringResource(R.string.stat_sessions), Modifier.weight(1f))
            }
            RecentCard(recent.map { Triple(titles.getValue(it.documentId), it.startedAt, it.wordsRead to it.averageWpm) }, zone)
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun Card(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Column(modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(CardColor).padding(16.dp)) { content() }
}

@Composable
private fun StreakCard(days: Int) {
    Card {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.LocalFireDepartment, contentDescription = null, tint = Orange, modifier = Modifier.size(36.dp))
            Spacer(Modifier.width(12.dp))
            Column {
                Text(
                    pluralStringResource(R.plurals.days, days, days),
                    style = MaterialTheme.typography.titleLarge.copy(fontSize = 26.sp),
                )
                Text(stringResource(R.string.stat_streak), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun TimeSavedCard(seconds: Double) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp))
            .background(Brush.linearGradient(listOf(Color(0xFF007AFF), Indigo, Purple)))
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Bolt, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(stringResource(R.string.stat_saved), color = Color.White, style = MaterialTheme.typography.titleMedium)
        }
        Text(
            formatMinutes(seconds),
            color = Color.White,
            fontSize = 42.sp,
            fontWeight = FontWeight.Black,
        )
        Text(
            stringResource(R.string.stat_saved_note, ReadingStats.BASELINE_WPM),
            color = Color.White.copy(alpha = 0.85f),
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

@Composable
private fun WeekChartCard(week: List<DayTotal>) {
    val accent = MaterialTheme.colorScheme.primary
    val empty = MaterialTheme.colorScheme.surfaceVariant
    val max = week.maxOf { it.words }
    val locale = LocalConfiguration.current.locales[0]
    Card {
        Text(stringResource(R.string.stat_last_7_days), style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(16.dp))
        Canvas(Modifier.fillMaxWidth().height(120.dp)) {
            val slot = size.width / week.size
            val barWidth = slot * 0.5f
            val minHeight = 4.dp.toPx()
            week.forEachIndexed { i, day ->
                val h = if (max > 0) (day.words.toFloat() / max) * size.height else 0f
                val height = h.coerceAtLeast(minHeight)
                drawRoundRect(
                    color = if (day.words > 0) accent else empty,
                    topLeft = Offset(i * slot + (slot - barWidth) / 2, size.height - height),
                    size = Size(barWidth, height),
                    cornerRadius = CornerRadius(6.dp.toPx()),
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth()) {
            week.forEach { day ->
                Text(
                    day.date.dayOfWeek.getDisplayName(TextStyle.SHORT, locale).take(3),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun MetricCard(icon: ImageVector, tint: Color, value: String, label: String, modifier: Modifier) {
    Column(
        modifier.clip(RoundedCornerShape(16.dp)).background(CardColor).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
        Text(value, style = MaterialTheme.typography.titleLarge, maxLines = 1)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
    }
}

@Composable
private fun RecentCard(items: List<Triple<String, Long, Pair<Int, Int>>>, zone: ZoneId) {
    val formatter = remember { DateTimeFormatter.ofLocalizedDateTime(FormatStyle.SHORT) }
    Card {
        Text(stringResource(R.string.stat_recent), style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))
        if (items.isEmpty()) {
            Text(
                stringResource(R.string.stat_no_sessions),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        items.forEachIndexed { index, (title, startedAt, numbers) ->
            Row(Modifier.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        Instant.ofEpochMilli(startedAt).atZone(zone).format(formatter),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(
                    pluralStringResource(R.plurals.session_meta, numbers.first, numbers.first, numbers.second),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (index != items.lastIndex) GroupedDivider(inset = false)
        }
    }
}

@Composable
private fun formatMinutes(seconds: Double): String {
    val minutes = (seconds / 60).toInt()
    return if (minutes < 60) stringResource(R.string.minutes_value, minutes)
    else stringResource(R.string.hours_minutes_value, minutes / 60, minutes % 60)
}
