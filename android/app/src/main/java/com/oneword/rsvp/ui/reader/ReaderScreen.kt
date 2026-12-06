package com.oneword.rsvp.ui.reader

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBackIos
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import com.oneword.rsvp.ui.components.IosSlider
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.oneword.rsvp.AppContainer
import com.oneword.rsvp.R
import com.oneword.rsvp.core.Orp
import com.oneword.rsvp.core.RsvpConfig
import com.oneword.rsvp.ui.theme.FocalRed

@Composable
fun ReaderScreen(container: AppContainer, documentId: Long, onBack: () -> Unit) {
    val vm = viewModel(key = "reader-$documentId") { ReaderViewModel(container, documentId) }
    val ui by vm.ui.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()

    // Tela acesa só enquanto lê; pausa ao sair do app.
    val view = LocalView.current
    DisposableEffect(ui.playing) {
        view.keepScreenOn = ui.playing
        onDispose { view.keepScreenOn = false }
    }
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) { vm.pause() }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Box(Modifier.fillMaxWidth().statusBarsPadding().height(52.dp), contentAlignment = Alignment.Center) {
                IconButton(onClick = onBack, modifier = Modifier.align(Alignment.CenterStart)) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBackIos,
                        contentDescription = stringResource(R.string.back),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
                Text(
                    ui.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 56.dp),
                )
            }
        },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize().padding(horizontal = 20.dp)) {
            Box(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { vm.togglePlay() }
                    .semantics { contentDescription = ui.word },
                contentAlignment = Alignment.Center,
            ) {
                if (ui.completed && !ui.playing) {
                    Text(stringResource(R.string.reader_finished), style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
                } else {
                    FocusWord(ui.word, settings.orpHighlight)
                }
            }

            ProgressBar(ui.index, ui.total, onSeek = vm::seekTo)

            Row(
                Modifier.fillMaxWidth().padding(vertical = 16.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val tint = MaterialTheme.colorScheme.onSurface
                IconButton(onClick = vm::previousSentence) {
                    Icon(Icons.Filled.SkipPrevious, contentDescription = stringResource(R.string.previous_sentence), tint = tint)
                }
                IconButton(onClick = vm::stepBack) {
                    Icon(Icons.Filled.FastRewind, contentDescription = stringResource(R.string.back_10), tint = tint)
                }
                FilledIconButton(onClick = vm::togglePlay, modifier = Modifier.size(72.dp), shape = CircleShape) {
                    Icon(
                        if (ui.playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = stringResource(if (ui.playing) R.string.pause else R.string.play),
                        modifier = Modifier.size(38.dp),
                    )
                }
                IconButton(onClick = vm::stepForward) {
                    Icon(Icons.Filled.FastForward, contentDescription = stringResource(R.string.forward_10), tint = tint)
                }
                IconButton(onClick = vm::nextSentence) {
                    Icon(Icons.Filled.SkipNext, contentDescription = stringResource(R.string.next_sentence), tint = tint)
                }
            }

            WpmChip(settings.wpm, onChange = vm::setWpm, modifier = Modifier.align(Alignment.CenterHorizontally))
            Spacer(Modifier.height(20.dp))
        }
    }
}

/** Palavra com a letra de foco centralizada na tela e marcas-guia acima e abaixo. */
@Composable
private fun FocusWord(word: String, highlight: Boolean) {
    val split = Orp.split(word)
    val size = if (word.length > 14) 32.sp else 42.sp
    val guide = MaterialTheme.colorScheme.onSurfaceVariant
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.width(2.dp).height(14.dp).background(guide))
        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(split.prefix, Modifier.weight(1f), fontSize = size, textAlign = TextAlign.End, maxLines = 1, softWrap = false)
            Text(
                split.focal,
                fontSize = size,
                fontWeight = FontWeight.Bold,
                color = if (highlight) FocalRed else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
            Text(split.suffix, Modifier.weight(1f), fontSize = size, textAlign = TextAlign.Start, maxLines = 1, softWrap = false)
        }
        Box(Modifier.width(2.dp).height(14.dp).background(guide))
    }
}

@Composable
private fun ProgressBar(index: Int, total: Int, onSeek: (Float) -> Unit) {
    var dragging by remember { mutableStateOf(false) }
    var dragValue by remember { mutableFloatStateOf(0f) }
    val value = if (dragging) dragValue else if (total > 0) index.toFloat() / total else 0f
    val secondary = MaterialTheme.colorScheme.onSurfaceVariant
    Column {
        IosSlider(
            value = value,
            onValueChange = { dragging = true; dragValue = it },
            onValueChangeFinished = { dragging = false; onSeek(dragValue) },
        )
        Row(Modifier.fillMaxWidth()) {
            Text(
                stringResource(R.string.reader_position, (index + 1).coerceAtMost(total), total),
                style = MaterialTheme.typography.labelSmall,
                color = secondary,
                modifier = Modifier.weight(1f),
            )
            Text("${(value * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = secondary)
        }
    }
}

/** Velocidade num chip: − 300 ppm +, em passos de 25. */
@Composable
private fun WpmChip(wpm: Int, onChange: (Int) -> Unit, modifier: Modifier = Modifier) {
    fun clamp(v: Int) = v.coerceIn(RsvpConfig.MIN_WPM, RsvpConfig.MAX_WPM)
    Row(
        modifier.clip(CircleShape).background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = { onChange(clamp(wpm - 25)) }, enabled = wpm > RsvpConfig.MIN_WPM) {
            Icon(Icons.Filled.Remove, contentDescription = stringResource(R.string.slower), tint = MaterialTheme.colorScheme.primary)
        }
        Text(
            stringResource(R.string.wpm_short, wpm),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.width(96.dp),
            textAlign = TextAlign.Center,
        )
        IconButton(onClick = { onChange(clamp(wpm + 25)) }, enabled = wpm < RsvpConfig.MAX_WPM) {
            Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.faster), tint = MaterialTheme.colorScheme.primary)
        }
    }
}
