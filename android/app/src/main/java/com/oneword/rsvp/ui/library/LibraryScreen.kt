package com.oneword.rsvp.ui.library

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.FileOpen
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.automirrored.outlined.Notes
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.IconButton
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.RectangleShape
import com.oneword.rsvp.ui.components.GroupedDivider
import com.oneword.rsvp.ui.components.LargeTitle
import com.oneword.rsvp.ui.components.Pill
import com.oneword.rsvp.ui.components.ThinProgress
import com.oneword.rsvp.ui.theme.CardColor
import com.oneword.rsvp.ui.theme.IosGreen
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.oneword.rsvp.AppContainer
import com.oneword.rsvp.R
import com.oneword.rsvp.data.DocumentSummary
import com.oneword.rsvp.importer.DocumentImporter
import com.oneword.rsvp.monetization.BannerAd
import com.oneword.rsvp.ui.importErrorMessage
import java.net.URI
import kotlin.math.ceil

@Composable
fun LibraryScreen(container: AppContainer, onOpen: (Long) -> Unit) {
    val vm = viewModel { LibraryViewModel(container) }
    val docs by vm.documents.collectAsStateWithLifecycle()
    val settings by vm.wpm.collectAsStateWithLifecycle()
    val showAds by vm.showAds.collectAsStateWithLifecycle()
    val busy by vm.busy.collectAsStateWithLifecycle()
    val confirmUrl by vm.confirmUrl.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbar = remember { SnackbarHostState() }

    var menuOpen by remember { mutableStateOf(false) }
    var urlDialog by rememberSaveable { mutableStateOf(false) }
    var textDialog by rememberSaveable { mutableStateOf(false) }
    var toDelete by remember { mutableStateOf<DocumentSummary?>(null) }

    val pickFile = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) vm.importFile(uri, null)
    }

    LaunchedEffect(vm) {
        vm.events.collect { event ->
            when (event) {
                is LibraryEvent.Open -> onOpen(event.id)
                is LibraryEvent.Failed -> snackbar.showSnackbar(context.importErrorMessage(event.reason))
            }
        }
    }

    val openMenu = { menuOpen = true }
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            LargeTitle(stringResource(R.string.app_name)) {
                Box {
                    IconButton(onClick = openMenu) {
                        Icon(
                            Icons.Filled.AddCircle,
                            contentDescription = stringResource(R.string.add),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(30.dp),
                        )
                    }
                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.import_file)) },
                            leadingIcon = { Icon(Icons.Outlined.FileOpen, contentDescription = null) },
                            onClick = {
                                menuOpen = false
                                pickFile.launch(DocumentImporter.MIME_TYPES)
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.import_web)) },
                            leadingIcon = { Icon(Icons.Outlined.Link, contentDescription = null) },
                            onClick = {
                                menuOpen = false
                                urlDialog = true
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.paste_text)) },
                            leadingIcon = { Icon(Icons.Outlined.ContentPaste, contentDescription = null) },
                            onClick = {
                                menuOpen = false
                                textDialog = true
                            },
                        )
                    }
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = { if (showAds) BannerAd() },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
            val list = docs
            when {
                list == null -> Unit
                list.isEmpty() -> {
                    val sampleTitle = stringResource(R.string.sample_title)
                    val sampleText = stringResource(R.string.sample_text)
                    EmptyLibrary(onImport = openMenu, onSample = { vm.addText(sampleTitle, sampleText) })
                }
                else -> LazyColumn(contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp)) {
                    itemsIndexed(list, key = { _, doc -> doc.id }) { index, doc ->
                        val shape = when {
                            list.size == 1 -> RoundedCornerShape(12.dp)
                            index == 0 -> RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp)
                            index == list.lastIndex -> RoundedCornerShape(bottomStart = 12.dp, bottomEnd = 12.dp)
                            else -> RectangleShape
                        }
                        Column(Modifier.clip(shape).background(CardColor)) {
                            DocumentRow(doc, settings?.wpm ?: 300, onClick = { onOpen(doc.id) }, onLongClick = { toDelete = doc })
                            if (index != list.lastIndex) GroupedDivider(inset = false)
                        }
                    }
                }
            }
        }
    }

    if (urlDialog) {
        var url by rememberSaveable { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { urlDialog = false },
            title = { Text(stringResource(R.string.import_web)) },
            text = {
                OutlinedTextField(url, { url = it }, label = { Text(stringResource(R.string.url_hint)) }, singleLine = true)
            },
            confirmButton = {
                TextButton(enabled = url.isNotBlank(), onClick = {
                    urlDialog = false
                    vm.importUrl(url.trim())
                }) { Text(stringResource(R.string.import_action)) }
            },
            dismissButton = { TextButton(onClick = { urlDialog = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }

    if (textDialog) {
        var title by rememberSaveable { mutableStateOf("") }
        var text by rememberSaveable { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { textDialog = false },
            title = { Text(stringResource(R.string.paste_text)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(title, { title = it }, label = { Text(stringResource(R.string.title_hint)) }, singleLine = true)
                    OutlinedTextField(text, { text = it }, label = { Text(stringResource(R.string.text_hint)) }, modifier = Modifier.heightIn(min = 140.dp))
                }
            },
            confirmButton = {
                TextButton(enabled = text.isNotBlank(), onClick = {
                    textDialog = false
                    vm.addText(title, text)
                }) { Text(stringResource(R.string.save)) }
            },
            dismissButton = { TextButton(onClick = { textDialog = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }

    confirmUrl?.let { url ->
        val host = runCatching { URI(url).host }.getOrNull() ?: url
        AlertDialog(
            onDismissRequest = vm::dismissPendingUrl,
            title = { Text(stringResource(R.string.confirm_link_title)) },
            text = { Text(stringResource(R.string.confirm_link_body, host)) },
            confirmButton = { TextButton(onClick = vm::confirmPendingUrl) { Text(stringResource(R.string.import_action)) } },
            dismissButton = { TextButton(onClick = vm::dismissPendingUrl) { Text(stringResource(R.string.cancel)) } },
        )
    }

    toDelete?.let { doc ->
        AlertDialog(
            onDismissRequest = { toDelete = null },
            title = { Text(stringResource(R.string.delete_title)) },
            text = { Text(stringResource(R.string.delete_body, doc.title)) },
            confirmButton = {
                TextButton(onClick = {
                    vm.delete(doc.id)
                    toDelete = null
                }) { Text(stringResource(R.string.delete)) }
            },
            dismissButton = { TextButton(onClick = { toDelete = null }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DocumentRow(doc: DocumentSummary, wpm: Int, onClick: () -> Unit, onLongClick: () -> Unit) {
    val done = doc.wordCount > 0 && doc.currentIndex >= doc.wordCount
    val progress = if (doc.wordCount > 0) (doc.currentIndex.toFloat() / doc.wordCount).coerceIn(0f, 1f) else 0f
    val minutesLeft = (doc.wordCount - doc.currentIndex).coerceAtLeast(0) / wpm.toDouble()
    val accent = if (done) IosGreen else MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.onSurfaceVariant
    Column(
        Modifier.fillMaxWidth().combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(doc.title, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                val preview = doc.snippet.replace(Regex("\\s+"), " ").trim()
                if (preview.isNotEmpty() && preview != doc.title) {
                    Text(preview, style = MaterialTheme.typography.bodyMedium, color = secondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
            Spacer(Modifier.width(12.dp))
            Pill("${(progress * 100).toInt()}%", accent)
        }
        ThinProgress(progress, accent)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.AutoMirrored.Outlined.Notes, contentDescription = null, tint = secondary, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(4.dp))
            Text(pluralStringResource(R.plurals.doc_words, doc.wordCount, doc.wordCount), style = MaterialTheme.typography.labelSmall, color = secondary)
            Spacer(Modifier.weight(1f))
            Icon(Icons.Outlined.Schedule, contentDescription = null, tint = secondary, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(4.dp))
            Text(
                if (minutesLeft < 1.0) stringResource(R.string.doc_under_minute)
                else stringResource(R.string.doc_minutes_left, ceil(minutesLeft).toInt()),
                style = MaterialTheme.typography.labelSmall,
                color = secondary,
            )
        }
    }
}

@Composable
private fun EmptyLibrary(onImport: () -> Unit, onSample: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            Icons.Outlined.Description,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(64.dp),
        )
        Spacer(Modifier.height(20.dp))
        Text(stringResource(R.string.empty_title), style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
        Text(
            stringResource(R.string.empty_body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 8.dp, bottom = 24.dp),
        )
        Button(
            onClick = onImport,
            shape = RoundedCornerShape(14.dp),
            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 14.dp),
        ) { Text(stringResource(R.string.import_action), style = MaterialTheme.typography.titleMedium) }
        TextButton(onClick = onSample, modifier = Modifier.padding(top = 8.dp)) { Text(stringResource(R.string.try_sample)) }
    }
}
