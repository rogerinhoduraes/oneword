package com.oneword.rsvp.ui.stats

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.oneword.rsvp.AppContainer
import com.oneword.rsvp.R
import com.oneword.rsvp.core.ReadingStats
import com.oneword.rsvp.core.SessionRecord
import com.oneword.rsvp.monetization.BannerAd
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatsScreen(container: AppContainer) {
    val sessions by container.library.sessions.collectAsStateWithLifecycle(initialValue = emptyList())
    val canShowAds by container.ads.canShowAds.collectAsStateWithLifecycle()
    val billing by container.billing.state.collectAsStateWithLifecycle()
    val summary = remember(sessions) {
        val zone = ZoneId.systemDefault()
        ReadingStats.summarize(
            sessions.map { SessionRecord(Instant.ofEpochMilli(it.startedAt), it.durationSeconds, it.wordsRead) },
            LocalDate.now(zone),
            zone,
        )
    }

    Scaffold(
        topBar = { TopAppBar(title = { Text(stringResource(R.string.tab_stats)) }) },
        bottomBar = { if (canShowAds && !billing.purchased) BannerAd() },
    ) { padding ->
        Column(
            Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatCard(stringResource(R.string.stat_words), "%,d".format(summary.totalWords), Modifier.weight(1f))
                StatCard(stringResource(R.string.stat_avg_wpm), summary.averageWpm.toString(), Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatCard(stringResource(R.string.stat_time), formatMinutes(summary.totalSeconds), Modifier.weight(1f))
                StatCard(stringResource(R.string.stat_saved), formatMinutes(summary.timeSavedSeconds), Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatCard(stringResource(R.string.stat_sessions), summary.sessions.toString(), Modifier.weight(1f))
                StatCard(stringResource(R.string.stat_streak), pluralStringResource(R.plurals.days, summary.streakDays, summary.streakDays), Modifier.weight(1f))
            }
            Text(
                stringResource(R.string.stat_saved_note, ReadingStats.BASELINE_WPM),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun formatMinutes(seconds: Double): String {
    val minutes = (seconds / 60).toInt()
    return if (minutes < 60) stringResource(R.string.minutes_value, minutes)
    else stringResource(R.string.hours_minutes_value, minutes / 60, minutes % 60)
}

@Composable
private fun StatCard(label: String, value: String, modifier: Modifier = Modifier) {
    Card(modifier) {
        Column(Modifier.fillMaxWidth().padding(16.dp)) {
            Text(value, style = MaterialTheme.typography.headlineSmall)
            Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
