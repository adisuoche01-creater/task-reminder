package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import android.content.Intent
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.DateTimeHelpers
import com.example.core.Translations
import com.example.data.NoteEntity
import com.example.data.TaskEntity
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.theme.DailyTaskColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotepadScreen(
    lang: String,
    notes: List<NoteEntity>,
    tasks: List<TaskEntity>,
    selectedNoteId: Long?,
    isSpeaking: Boolean,
    onSelectNote: (Long) -> Unit,
    onCreateNote: () -> Unit,
    onSaveNote: (NoteEntity, String, String, Long?, Boolean) -> Unit,
    onDeleteNote: (Long) -> Unit,
    onReadAloud: (String, String) -> Unit,
    onExportNote: (android.net.Uri, String, String, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var confirmDelete by remember { mutableStateOf<NoteEntity?>(null) }

    val filteredNotes = remember(notes, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) notes
        else notes.filter { it.title.lowercase().contains(q) || it.content.lowercase().contains(q) }
    }

    val activeNote = remember(notes, selectedNoteId) {
        notes.firstOrNull { it.id == selectedNoteId } ?: notes.firstOrNull()
    }

    var title by remember(activeNote?.id) { mutableStateOf(activeNote?.title ?: "") }
    var content by remember(activeNote?.id) { mutableStateOf(activeNote?.content ?: "") }
    var linkedTaskId by remember(activeNote?.id) { mutableStateOf(activeNote?.taskId) }
    var linkExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(activeNote?.id) {
        if (activeNote != null) {
            title = activeNote.title
            content = activeNote.content
            linkedTaskId = activeNote.taskId
        }
    }

    val metaLine = if (activeNote != null) {
        val c = DateTimeHelpers.formatTimestamp(activeNote.createdAt)
        val u = DateTimeHelpers.formatTimestamp(activeNote.updatedAt)
        "${Translations.tr(lang, "note_created")}: $c · ${Translations.tr(lang, "note_updated")}: $u"
    } else ""

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->
        if (uri != null && activeNote != null) {
            val safeTitle = title.trim().ifEmpty { Translations.tr(lang, "note_untitled") }
            onExportNote(uri, safeTitle, content, metaLine)
        }
    }

    val wordCount = remember(content) {
        if (content.trim().isEmpty()) 0 else content.trim().split(Regex("\\s+")).size
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Header row: Search + New Note
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("${Translations.tr(lang, "search")}...") },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Outlined.Close, contentDescription = Translations.tr(lang, "close"))
                        }
                    }
                },
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
            Button(
                onClick = onCreateNote,
                modifier = Modifier
                    .height(54.dp)
                    .testTag("note_new_button"),
                contentPadding = PaddingValues(horizontal = 14.dp),
            ) {
                Icon(Icons.Outlined.Add, contentDescription = null)
                Spacer(Modifier.width(4.dp))
                Text(Translations.tr(lang, "note_new"), maxLines = 1)
            }
        }

        // Horizontal note selector strip
        if (filteredNotes.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                filteredNotes.forEach { n ->
                    val selected = activeNote?.id == n.id
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectNote(n.id) },
                        leadingIcon = if (n.pinned) {
                            { Icon(Icons.Rounded.PushPin, contentDescription = null, modifier = Modifier.size(14.dp)) }
                        } else null,
                        label = {
                            Text(
                                text = n.title.ifBlank { Translations.tr(lang, "note_untitled") }.take(22),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                    )
                }
            }
        }

        // Editor Card
        if (activeNote == null) {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = Translations.tr(lang, "note_empty"),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(12.dp))
                    Button(onClick = onCreateNote) {
                        Icon(Icons.Outlined.Add, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text(Translations.tr(lang, "note_new"))
                    }
                }
            }
        } else {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text(Translations.tr(lang, "note_untitled")) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("note_title_input"),
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = DateTimeHelpers.formatTimestampCompact(activeNote.updatedAt),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = if (lang == "am") "$wordCount ቃላት · ${content.length} ፊደላት" else "$wordCount words · ${content.length} chars",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    OutlinedTextField(
                        value = content,
                        onValueChange = { content = it },
                        minLines = 8,
                        maxLines = 18,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("note_content_input"),
                    )

                    // Linked task picker
                    val currentLinkLabel = linkedTaskId?.let { id ->
                        tasks.firstOrNull { it.id == id }?.let { "${it.title} (${it.dueDate})" }
                    } ?: Translations.tr(lang, "note_none")

                    ExposedDropdownMenuBox(
                        expanded = linkExpanded,
                        onExpandedChange = { linkExpanded = !linkExpanded },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        OutlinedTextField(
                            value = currentLinkLabel,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text(Translations.tr(lang, "note_link")) },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = linkExpanded) },
                            modifier = Modifier
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                .fillMaxWidth(),
                        )
                        ExposedDropdownMenu(
                            expanded = linkExpanded,
                            onDismissRequest = { linkExpanded = false },
                        ) {
                            DropdownMenuItem(
                                text = { Text(Translations.tr(lang, "note_none")) },
                                onClick = {
                                    linkedTaskId = null
                                    linkExpanded = false
                                    onSaveNote(activeNote, title, content, null, activeNote.pinned)
                                },
                            )
                            tasks.forEach { t ->
                                DropdownMenuItem(
                                    text = { Text("${t.title} (${t.dueDate})") },
                                    onClick = {
                                        linkedTaskId = t.id
                                        linkExpanded = false
                                        onSaveNote(activeNote, title, content, t.id, activeNote.pinned)
                                    },
                                )
                            }
                        }
                    }

                    // Action buttons
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Button(
                            onClick = { onSaveNote(activeNote, title, content, linkedTaskId, activeNote.pinned) },
                            modifier = Modifier.testTag("note_save_button"),
                        ) {
                            Icon(Icons.Outlined.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(Translations.tr(lang, "save"))
                        }
                        OutlinedButton(
                            onClick = { onSaveNote(activeNote, title, content, linkedTaskId, !activeNote.pinned) },
                        ) {
                            Icon(
                                if (activeNote.pinned) Icons.Rounded.PushPin else Icons.Outlined.PushPin,
                                contentDescription = null,
                                tint = if (activeNote.pinned) DailyTaskColors.extended.accentText else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(Translations.tr(lang, if (activeNote.pinned) "note_unpin" else "note_pin"))
                        }
                        OutlinedButton(onClick = { onReadAloud(title, content) }) {
                            Icon(
                                if (isSpeaking) Icons.Outlined.Stop else Icons.Outlined.RecordVoiceOver,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(Translations.tr(lang, if (isSpeaking) "stop" else "note_read"))
                        }
                        OutlinedButton(
                            onClick = {
                                val shareBody = buildString {
                                    val t = title.trim().ifEmpty { Translations.tr(lang, "note_untitled") }
                                    append(t)
                                    if (content.isNotBlank()) {
                                        append("\n\n")
                                        append(content.trim())
                                    }
                                }
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, title.trim())
                                    putExtra(Intent.EXTRA_TEXT, shareBody)
                                }
                                context.startActivity(
                                    Intent.createChooser(intent, Translations.tr(lang, "note_share"))
                                )
                            },
                            modifier = Modifier.testTag("note_share_button"),
                        ) {
                            Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(Translations.tr(lang, "note_share"))
                        }
                        OutlinedButton(
                            onClick = {
                                val safeName = title.trim().ifEmpty { "note" }
                                    .replace(Regex("[^a-zA-Z0-9_\\- ]"), "_")
                                    .take(36)
                                exportLauncher.launch("$safeName.txt")
                            }
                        ) {
                            Icon(Icons.Outlined.FileDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(Translations.tr(lang, "note_export"))
                        }
                        OutlinedButton(
                            onClick = { confirmDelete = activeNote },
                        ) {
                            Icon(
                                Icons.Outlined.DeleteOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(Translations.tr(lang, "delete"), color = MaterialTheme.colorScheme.error)
                        }
                    }

                    Text(
                        text = metaLine,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        Spacer(Modifier.height(72.dp))
    }

    confirmDelete?.let { target ->
        ConfirmActionDialog(
            title = Translations.tr(lang, "delete"),
            message = "${Translations.tr(lang, "delete_note_confirm")}\n\"${target.title}\"",
            confirmLabel = Translations.tr(lang, "delete"),
            cancelLabel = Translations.tr(lang, "cancel"),
            onConfirm = {
                onDeleteNote(target.id)
                confirmDelete = null
            },
            onDismiss = { confirmDelete = null },
        )
    }
}
