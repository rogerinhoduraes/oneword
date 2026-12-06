package com.oneword.rsvp.ui.settings

import android.app.Activity
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.SwitchDefaults
import androidx.compose.ui.graphics.Color
import com.oneword.rsvp.ui.components.GroupedDivider
import com.oneword.rsvp.ui.components.GroupedRow
import com.oneword.rsvp.ui.components.GroupedSection
import com.oneword.rsvp.ui.components.IosSlider
import com.oneword.rsvp.ui.components.LargeTitle
import com.oneword.rsvp.ui.theme.FocalRed
import com.oneword.rsvp.ui.theme.IosGreen
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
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

@Composable
fun SettingsScreen(container: AppContainer) {
    val context = LocalContext.current
    val activity = context as? Activity
    val scope = rememberCoroutineScope()
    val settings by container.settings.reader.collectAsStateWithLifecycle(initialValue = ReaderSettings())
    val billing by container.billing.state.collectAsStateWithLifecycle()
    val privacyRequired by container.ads.privacyOptionsRequired.collectAsStateWithLifecycle()
    var licenses by remember { mutableStateOf(false) }

    val blue = MaterialTheme.colorScheme.primary
    val chevron: @Composable () -> Unit = {
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.outline)
    }
    val buyAvailable = billing.available && activity != null
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { LargeTitle(stringResource(R.string.tab_settings)) },
    ) { padding ->
        Column(
            Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState()).padding(top = 8.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(28.dp),
        ) {
            GroupedSection(stringResource(R.string.settings_reading)) {
                var wpm by remember(settings.wpm) { mutableFloatStateOf(settings.wpm.toFloat()) }
                GroupedRow(Icons.Filled.Speed, blue, stringResource(R.string.settings_speed)) {
                    Text(
                        stringResource(R.string.wpm_short, wpm.toInt()),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IosSlider(
                    value = wpm,
                    onValueChange = { wpm = (it / 25).toInt() * 25f },
                    onValueChangeFinished = { scope.launch { container.settings.setWpm(wpm.toInt()) } },
                    valueRange = RsvpConfig.MIN_WPM.toFloat()..RsvpConfig.MAX_WPM.toFloat(),
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
                GroupedDivider()
                GroupedRow(Icons.Filled.CenterFocusStrong, FocalRed, stringResource(R.string.settings_orp)) {
                    Switch(
                        settings.orpHighlight,
                        onCheckedChange = { scope.launch { container.settings.setOrpHighlight(it) } },
                        colors = SwitchDefaults.colors(checkedTrackColor = IosGreen, checkedBorderColor = IosGreen),
                    )
                }
            }

            GroupedSection(
                stringResource(R.string.settings_ads),
                footer = if (!billing.purchased && !billing.pending && !buyAvailable) {
                    stringResource(R.string.purchase_unavailable) + "\n\n" + stringResource(R.string.settings_ads_body)
                } else stringResource(R.string.settings_ads_body),
            ) {
                when {
                    billing.purchased -> GroupedRow(Icons.Filled.CheckCircle, IosGreen, stringResource(R.string.ads_removed_thanks))
                    billing.pending -> GroupedRow(Icons.Filled.HourglassTop, Color(0xFFFF9500), stringResource(R.string.purchase_pending))
                    else -> GroupedRow(
                        Icons.Filled.Block,
                        if (buyAvailable) blue else MaterialTheme.colorScheme.outline,
                        billing.price?.let { stringResource(R.string.remove_ads_price, it) } ?: stringResource(R.string.remove_ads),
                        labelColor = if (buyAvailable) blue else MaterialTheme.colorScheme.onSurfaceVariant,
                        onClick = if (buyAvailable) ({ activity?.let(container.billing::purchase) }) else null,
                    )
                }
                GroupedDivider()
                GroupedRow(
                    Icons.Filled.Restore,
                    Color(0xFF8E8E93),
                    stringResource(R.string.restore_purchase),
                    labelColor = blue,
                    onClick = { scope.launch { container.billing.refresh() } },
                )
            }

            GroupedSection(stringResource(R.string.settings_privacy), footer = stringResource(R.string.settings_privacy_body)) {
                if (privacyRequired && activity != null) {
                    GroupedRow(Icons.Filled.Tune, Color(0xFF5856D6), stringResource(R.string.privacy_options), onClick = {
                        container.ads.showPrivacyOptions(activity)
                    }, trailing = chevron)
                    GroupedDivider()
                }
                GroupedRow(Icons.Filled.PrivacyTip, blue, stringResource(R.string.privacy_policy), onClick = {
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(PRIVACY_URL)))
                }, trailing = chevron)
                GroupedDivider()
                GroupedRow(Icons.Filled.Description, Color(0xFF8E8E93), stringResource(R.string.open_source_licenses), onClick = {
                    licenses = true
                }, trailing = chevron)
            }

            GroupedSection(stringResource(R.string.settings_about)) {
                GroupedRow(Icons.Filled.Info, Color(0xFF8E8E93), stringResource(R.string.version_label)) {
                    Text(BuildConfig.VERSION_NAME, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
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
