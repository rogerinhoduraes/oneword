package com.oneword.rsvp.ui.settings

import android.app.Activity
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.oneword.rsvp.AppContainer
import com.oneword.rsvp.BuildConfig
import com.oneword.rsvp.R
import com.oneword.rsvp.core.RsvpConfig
import com.oneword.rsvp.data.ReaderSettings
import kotlinx.coroutines.launch

private const val PRIVACY_URL = "https://rogerinhoduraes.github.io/oneword/privacy.html"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(container: AppContainer) {
    val context = LocalContext.current
    val activity = context as? Activity
    val scope = rememberCoroutineScope()
    val settings by container.settings.reader.collectAsStateWithLifecycle(initialValue = ReaderSettings())
    val billing by container.billing.state.collectAsStateWithLifecycle()
    val privacyRequired by container.ads.privacyOptionsRequired.collectAsStateWithLifecycle()
    var licenses by remember { mutableStateOf(false) }

    Scaffold(topBar = { TopAppBar(title = { Text(stringResource(R.string.tab_settings)) }) }) { padding ->
        Column(
            Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Section(stringResource(R.string.settings_reading)) {
                var wpm by remember(settings.wpm) { mutableFloatStateOf(settings.wpm.toFloat()) }
                Text(stringResource(R.string.wpm_value, wpm.toInt()))
                Slider(
                    value = wpm,
                    onValueChange = { wpm = (it / 25).toInt() * 25f },
                    onValueChangeFinished = { scope.launch { container.settings.setWpm(wpm.toInt()) } },
                    valueRange = RsvpConfig.MIN_WPM.toFloat()..RsvpConfig.MAX_WPM.toFloat(),
                )
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.settings_orp), Modifier.weight(1f))
                    Switch(settings.orpHighlight, onCheckedChange = { scope.launch { container.settings.setOrpHighlight(it) } })
                }
            }

            Section(stringResource(R.string.settings_ads)) {
                Text(stringResource(R.string.settings_ads_body), style = MaterialTheme.typography.bodySmall)
                when {
                    billing.purchased -> Text(stringResource(R.string.ads_removed_thanks), color = MaterialTheme.colorScheme.primary)
                    billing.pending -> Text(stringResource(R.string.purchase_pending))
                    else -> Button(
                        enabled = billing.available && activity != null,
                        onClick = { activity?.let(container.billing::purchase) },
                    ) {
                        Text(billing.price?.let { stringResource(R.string.remove_ads_price, it) } ?: stringResource(R.string.remove_ads))
                    }
                }
                OutlinedButton(onClick = { scope.launch { container.billing.refresh() } }) {
                    Text(stringResource(R.string.restore_purchase))
                }
            }

            Section(stringResource(R.string.settings_privacy)) {
                Text(stringResource(R.string.settings_privacy_body), style = MaterialTheme.typography.bodySmall)
                if (privacyRequired && activity != null) {
                    TextButton(onClick = { container.ads.showPrivacyOptions(activity) }) {
                        Text(stringResource(R.string.privacy_options))
                    }
                }
                TextButton(onClick = {
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(PRIVACY_URL)))
                }) { Text(stringResource(R.string.privacy_policy)) }
                TextButton(onClick = { licenses = true }) { Text(stringResource(R.string.open_source_licenses)) }
            }

            HorizontalDivider()
            Text(
                stringResource(R.string.version_value, BuildConfig.VERSION_NAME),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }

    if (licenses) {
        AlertDialog(
            onDismissRequest = { licenses = false },
            title = { Text(stringResource(R.string.open_source_licenses)) },
            text = { Text(stringResource(R.string.licenses_body)) },
            confirmButton = { TextButton(onClick = { licenses = false }) { Text(stringResource(R.string.ok)) } },
        )
    }
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Card {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            content()
        }
    }
}
