package com.example.habittracker.ui.main

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.habittracker.data.Habit
import com.example.habittracker.data.HabitEntry
import com.example.habittracker.data.HabitRepository
import com.example.habittracker.data.HabitType
import com.example.habittracker.ui.components.DialogState
import com.example.habittracker.ui.components.NumberInputDialog
import com.example.habittracker.ui.components.UncheckOrEditDialog

@Composable
fun DailyScreen(
    repository: HabitRepository,
    onEditHabits: () -> Unit,
    modifier: Modifier = Modifier
) {
    val viewModel: MainViewModel = viewModel(
        factory = MainViewModel.Factory(repository)
    )
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var dialogState by remember { mutableStateOf<DialogState>(DialogState.None) }

    Scaffold(
        modifier = modifier,
        floatingActionButton = {
            FloatingActionButton(onClick = onEditHabits) {
                Icon(Icons.Default.Settings, contentDescription = "Edit habits")
            }
        }
    ) { innerPadding ->
        DailyScreenContent(
            uiState = uiState,
            onHabitClick = { habit ->
                val entry = uiState.entriesByHabitId[habit.id]
                dialogState = when {
                    habit.type == HabitType.CHECK -> {
                        viewModel.toggleHabit(habit, uiState.date)
                        DialogState.None
                    }
                    entry == null -> DialogState.NumberInput(habit, uiState.date, null)
                    entry.isDone -> DialogState.UncheckOrEdit(habit, uiState.date, entry.value)
                    else -> DialogState.NumberInput(habit, uiState.date, entry.value)
                }
            },
            modifier = Modifier.padding(innerPadding)
        )
    }

    when (val state = dialogState) {
        DialogState.None -> Unit
        is DialogState.NumberInput -> NumberInputDialog(
            habit = state.habit,
            initialValue = state.existingValue,
            onConfirm = { value ->
                viewModel.setHabitValue(state.habit, state.date, value)
                dialogState = DialogState.None
            },
            onDismiss = { dialogState = DialogState.None }
        )
        is DialogState.UncheckOrEdit -> UncheckOrEditDialog(
            habit = state.habit,
            onUncheck = {
                viewModel.clearHabit(state.habit, state.date)
                dialogState = DialogState.None
            },
            onEditValue = {
                dialogState = DialogState.NumberInput(
                    habit = state.habit,
                    date = state.date,
                    existingValue = state.existingValue
                )
            },
            onDismiss = { dialogState = DialogState.None }
        )
    }
}

@Composable
fun DailyScreenContent(
    uiState: MainUiState,
    onHabitClick: (Habit) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxSize()) {
        Text(
            text = uiState.date,
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.padding(16.dp)
        )

        when {
            uiState.isLoading -> {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    CircularProgressIndicator()
                }
            }
            uiState.habits.isEmpty() -> {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "No habits yet. Tap the settings button to add some.",
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(24.dp)
                    )
                }
            }
            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(uiState.habits, key = { it.id }) { habit ->
                        HabitRow(
                            habit = habit,
                            entry = uiState.entriesByHabitId[habit.id],
                            onClick = { onHabitClick(habit) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun HabitRow(
    habit: Habit,
    entry: HabitEntry?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(
            checked = entry?.isDone == true,
            onCheckedChange = { onClick() }
        )
        Spacer(modifier = Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = habit.name,
                style = MaterialTheme.typography.bodyLarge
            )
            if (habit.type == HabitType.NUMBER && habit.unit != null) {
                val valueText = entry?.value?.let { "$it ${habit.unit}" } ?: "— ${habit.unit}"
                Text(
                    text = valueText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}