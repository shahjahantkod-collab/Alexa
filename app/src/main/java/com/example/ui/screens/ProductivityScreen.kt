package com.example.ui.screens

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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.domain.model.AlexaLanguage
import com.example.domain.model.AlexaNote
import com.example.domain.model.AlexaReminder
import com.example.domain.model.AlexaTask
import com.example.domain.model.CustomVoiceResponse
import com.example.domain.model.TaskPriority
import com.example.domain.model.UiState
import com.example.ui.AlexaViewModel
import com.example.ui.components.HoloGlassCard
import com.example.ui.theme.LocalAlexaHoloColors

@Composable
fun ProductivityScreen(
    viewModel: AlexaViewModel,
    tasksState: UiState<List<AlexaTask>>,
    remindersState: UiState<List<AlexaReminder>>,
    notesState: UiState<List<AlexaNote>>,
    customResponsesState: UiState<List<CustomVoiceResponse>>
) {
    val holo = LocalAlexaHoloColors.current
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Tasks", "Reminders", "Notes", "Voices")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize()
        ) {
            Text("MEMORY & AUTOMATION", style = MaterialTheme.typography.titleLarge, color = holo.primaryGlow)
            Spacer(modifier = Modifier.height(8.dp))

            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = holo.cardGlass,
                contentColor = holo.primaryGlow
            ) {
                tabs.forEachIndexed { idx, label ->
                    Tab(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        text = { Text(label) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (selectedTab) {
                    0 -> TasksTab(viewModel, tasksState)
                    1 -> RemindersTab(viewModel, remindersState)
                    2 -> NotesTab(viewModel, notesState)
                    3 -> CustomResponsesTab(viewModel, customResponsesState)
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun TasksTab(viewModel: AlexaViewModel, state: UiState<List<AlexaTask>>) {
    val holo = LocalAlexaHoloColors.current
    var title by remember { mutableStateOf("") }
    var priority by remember { mutableStateOf(TaskPriority.MEDIUM) }

    HoloGlassCard(modifier = Modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text("New Task") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("task_title_input")
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TaskPriority.entries.forEach { p ->
                    FilterChip(
                        selected = priority == p,
                        onClick = { priority = p },
                        label = { Text(p.label) }
                    )
                }
            }
            Button(
                onClick = {
                    if (title.isNotBlank()) {
                        viewModel.addTask(title, priority.name)
                        title = ""
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = holo.primaryGlow, contentColor = holo.onAccent),
                modifier = Modifier.testTag("add_task_button")
            ) {
                Icon(Icons.Default.Add, null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Add")
            }
        }
    }

    when (state) {
        is UiState.Loading -> CircularProgressIndicator(color = holo.primaryGlow)
        is UiState.Error -> Text(state.message, color = MaterialTheme.colorScheme.error)
        is UiState.Success -> {
            if (state.data.isEmpty()) {
                Text("No tasks yet. Say \"Add a task to review notes\" or type above.", color = holo.textMuted)
            } else {
                state.data.forEach { task ->
                    HoloGlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = task.completed,
                                onCheckedChange = { viewModel.toggleTask(task) }
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = task.title,
                                    textDecoration = if (task.completed) TextDecoration.LineThrough else null,
                                    color = if (task.completed) holo.textMuted else holo.textPrimary
                                )
                                Text("Priority: ${task.priority}", style = MaterialTheme.typography.labelSmall, color = holo.secondaryGlow)
                            }
                            IconButton(onClick = { viewModel.deleteTask(task.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete task", tint = holo.textMuted)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RemindersTab(viewModel: AlexaViewModel, state: UiState<List<AlexaReminder>>) {
    val holo = LocalAlexaHoloColors.current
    var title by remember { mutableStateOf("") }
    var timeLabel by remember { mutableStateOf("08:30 AM") }

    HoloGlassCard(modifier = Modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text("Reminder Title") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("reminder_title_input")
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = timeLabel,
                onValueChange = { timeLabel = it },
                label = { Text("Daily Time") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            Button(
                onClick = {
                    if (title.isNotBlank()) {
                        viewModel.addReminder(title, timeLabel)
                        title = ""
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = holo.primaryGlow, contentColor = holo.onAccent),
                modifier = Modifier.testTag("add_reminder_button")
            ) {
                Text("Save")
            }
        }
    }

    when (state) {
        is UiState.Loading -> CircularProgressIndicator(color = holo.primaryGlow)
        is UiState.Error -> Text(state.message, color = MaterialTheme.colorScheme.error)
        is UiState.Success -> {
            if (state.data.isEmpty()) {
                Text("No daily reminders yet.", color = holo.textMuted)
            } else {
                state.data.forEach { rem ->
                    HoloGlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(rem.title, style = MaterialTheme.typography.titleMedium)
                                Text(rem.timeLabel, style = MaterialTheme.typography.labelMedium, color = holo.primaryGlow)
                            }
                            Switch(checked = rem.active, onCheckedChange = { viewModel.toggleReminder(rem) })
                            IconButton(onClick = { viewModel.deleteReminder(rem.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete reminder", tint = holo.textMuted)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NotesTab(viewModel: AlexaViewModel, state: UiState<List<AlexaNote>>) {
    val holo = LocalAlexaHoloColors.current
    var title by remember { mutableStateOf("") }
    var content by remember { mutableStateOf("") }

    HoloGlassCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Voice-Controlled Notes", style = MaterialTheme.typography.titleMedium, color = holo.primaryGlow)
            IconButton(onClick = { viewModel.startVoiceInput() }) {
                Icon(Icons.Default.Mic, contentDescription = "Dictate note", tint = holo.primaryGlow)
            }
        }
        OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text("Note Title") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("note_title_input")
        )
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(
            value = content,
            onValueChange = { content = it },
            label = { Text("Note Content") },
            minLines = 2,
            modifier = Modifier.fillMaxWidth().testTag("note_content_input")
        )
        Spacer(modifier = Modifier.height(8.dp))
        Button(
            onClick = {
                if (title.isNotBlank() || content.isNotBlank()) {
                    viewModel.addNote(title.ifBlank { "Voice Note" }, content)
                    title = ""
                    content = ""
                }
            },
            colors = ButtonDefaults.buttonColors(containerColor = holo.primaryGlow, contentColor = holo.onAccent),
            modifier = Modifier.align(Alignment.End).testTag("add_note_button")
        ) {
            Text("Save Note")
        }
    }

    when (state) {
        is UiState.Loading -> CircularProgressIndicator(color = holo.primaryGlow)
        is UiState.Error -> Text(state.message, color = MaterialTheme.colorScheme.error)
        is UiState.Success -> {
            if (state.data.isEmpty()) {
                Text("No voice notes saved yet.", color = holo.textMuted)
            } else {
                state.data.forEach { note ->
                    HoloGlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(note.title, style = MaterialTheme.typography.titleMedium, color = holo.primaryGlow)
                                if (note.content.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(note.content, style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                            IconButton(onClick = { viewModel.speakMessageAloud("${note.title}. ${note.content}", "EN") }) {
                                Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Read note", tint = holo.primaryGlow)
                            }
                            IconButton(onClick = { viewModel.deleteNote(note.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete note", tint = holo.textMuted)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CustomResponsesTab(viewModel: AlexaViewModel, state: UiState<List<CustomVoiceResponse>>) {
    val holo = LocalAlexaHoloColors.current
    var trigger by remember { mutableStateOf("") }
    var response by remember { mutableStateOf("") }
    var lang by remember { mutableStateOf(AlexaLanguage.EN) }

    HoloGlassCard(modifier = Modifier.fillMaxWidth()) {
        Text("Custom Voice Responses", style = MaterialTheme.typography.titleMedium, color = holo.primaryGlow)
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(
            value = trigger,
            onValueChange = { trigger = it },
            label = { Text("When I say (trigger phrase)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("custom_trigger_input")
        )
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(
            value = response,
            onValueChange = { response = it },
            label = { Text("Alexa replies") },
            modifier = Modifier.fillMaxWidth().testTag("custom_response_input")
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                AlexaLanguage.entries.forEach { l ->
                    FilterChip(selected = lang == l, onClick = { lang = l }, label = { Text(l.code) })
                }
            }
            Button(
                onClick = {
                    if (trigger.isNotBlank() && response.isNotBlank()) {
                        viewModel.addCustomResponse(trigger, response, lang.code)
                        trigger = ""
                        response = ""
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = holo.primaryGlow, contentColor = holo.onAccent),
                modifier = Modifier.testTag("add_custom_response_button")
            ) {
                Text("Save")
            }
        }
    }

    when (state) {
        is UiState.Loading -> CircularProgressIndicator(color = holo.primaryGlow)
        is UiState.Error -> Text(state.message, color = MaterialTheme.colorScheme.error)
        is UiState.Success -> {
            if (state.data.isEmpty()) {
                Text("Add custom personal phrases and Alexa will reply exactly as programmed.", color = holo.textMuted)
            } else {
                state.data.forEach { item ->
                    HoloGlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("\"${item.triggerPhrase}\" (${item.language})", style = MaterialTheme.typography.labelMedium, color = holo.secondaryGlow)
                                Text(item.responseText, style = MaterialTheme.typography.bodyMedium)
                            }
                            IconButton(onClick = { viewModel.deleteCustomResponse(item.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete custom response", tint = holo.textMuted)
                            }
                        }
                    }
                }
            }
        }
    }
}
