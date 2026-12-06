package com.oneword.rsvp.ui.library

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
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

@OptIn(ExperimentalMaterial3Api::class)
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

    Scaffold(
        topBar = { TopAppBar(title = { Text(stringResource(R.string.app_name)) }) },
        snackbarHost = { SnackbarHost(snackbar) },
        floatingActionButton = {
            Box {
                FloatingActionButton(onClick = { menuOpen = true }) {
                    Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.add))
                }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    DropdownMenuItem(text = { Text(stringResource(R.string.import_file)) }, onClick = {
                        menuOpen = false
                        pickFile.launch(DocumentImporter.MIME_TYPES)
                    })
                    DropdownMenuItem(text = { Text(stringResource(R.string.import_web)) }, onClick = {
                        menuOpen = false
                        urlDialog = true
                    })
                    DropdownMenuItem(text = { Text(stringResource(R.string.paste_text)) }, onClick = {
                        menuOpen = false
                        textDialog = true
                    })
                }
            }
        },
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
                    EmptyLibrary(onSample = { vm.addText(sampleTitle, sampleText) })
                }
                else -> LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(list, key = { it.id }) { doc ->
                        DocumentCard(doc, settings?.wpm ?: 300, onClick = { onOpen(doc.id) }, onLongClick = { toDelete = doc })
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
private fun DocumentCard(doc: DocumentSummary, wpm: Int, onClick: () -> Unit, onLongClick: () -> Unit) {
    val progress = if (doc.wordCount > 0) doc.currentIndex.toFloat() / doc.wordCount else 0f
    val minutesLeft = ceil((doc.wordCount - doc.currentIndex).coerceAtLeast(0) / wpm.toDouble()).toInt()
    Card(Modifier.fillMaxWidth().combinedClickable(onClick = onClick, onLongClick = onLongClick)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(doc.title, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
            LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth())
            Text(
                stringResource(R.string.doc_meta, (progress * 100).toInt(), doc.wordCount, minutesLeft),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun EmptyLibrary(onSample: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(stringResource(R.string.empty_title), style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
        Text(
            stringResource(R.string.empty_body),
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 8.dp, bottom = 16.dp),
        )
        TextButton(onClick = onSample) { Text(stringResource(R.string.try_sample)) }
    }
}
