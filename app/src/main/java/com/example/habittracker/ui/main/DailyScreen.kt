package com.example.habittracker.ui.main

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.habittracker.data.Category
import com.example.habittracker.data.Habit
import com.example.habittracker.data.HabitEntry
import com.example.habittracker.data.HabitRepository
import com.example.habittracker.data.HabitType
import com.example.habittracker.ui.components.DialogState
import com.example.habittracker.ui.components.NumberInputDialog
import com.example.habittracker.ui.components.UncheckOrEditDialog
import com.example.habittracker.ui.components.parseColor
import com.example.habittracker.ui.theme.DoneGreen
import com.example.habittracker.ui.theme.DoneGreenContainer
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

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
            ExtendedFloatingActionButton(
                onClick = onEditHabits,
                icon = { Icon(Icons.Default.Edit, contentDescription = null) },
                text = { Text("Edit") }
            )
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
    val date = remember(uiState.date) {
        try {
            LocalDate.parse(uiState.date)
        } catch (e: Exception) {
            null
        }
    }
    val dayName = date?.format(DateTimeFormatter.ofPattern("EEEE", Locale.ENGLISH)) ?: ""
    val monthDay = date?.format(DateTimeFormatter.ofPattern("MMMM d", Locale.ENGLISH)) ?: uiState.date

    val categoriesById = uiState.categories.associateBy { it.id }

    Column(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 16.dp)) {
            if (dayName.isNotEmpty()) {
                Text(
                    text = dayName,
                    style = MaterialTheme.typography.displaySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Text(
                text = monthDay,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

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
                        text = "No habits yet. Tap \"Edit\" to add some.",
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(24.dp)
                    )
                }
            }
            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(uiState.habits, key = { it.id }) { habit ->
                        HabitCard(
                            habit = habit,
                            category = habit.categoryId?.let { categoriesById[it] },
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
fun HabitCard(
    habit: Habit,
    category: Category?,
    entry: HabitEntry?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDone = entry?.isDone == true

    val cardColor by animateColorAsState(
        targetValue = if (isDone) DoneGreenContainer else MaterialTheme.colorScheme.surface,
        label = "cardColor"
    )
    val checkColor by animateColorAsState(
        targetValue = if (isDone) DoneGreen else MaterialTheme.colorScheme.onSurfaceVariant,
        label = "checkColor"
    )

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = cardColor),
        border = androidx.compose.foundation.BorderStroke(
            0.5.dp,
            MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .fillMaxSize()
                    .background(
                        if (category != null) parseColor(category.colorHex)
                        else androidx.compose.ui.graphics.Color.Transparent
                    )
            )

            Spacer(modifier = Modifier.width(12.dp))

            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .border(2.dp, checkColor, CircleShape)
                    .clickable(onClick = onClick),
                contentAlignment = Alignment.Center
            ) {
                if (isDone) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = "Done",
                        tint = DoneGreen,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f).padding(end = 16.dp)) {
                Text(
                    text = habit.name,
                    style = MaterialTheme.typography.titleMedium,
                    textDecoration = if (isDone) TextDecoration.LineThrough else null,
                    color = if (isDone) MaterialTheme.colorScheme.onSurfaceVariant
                    else MaterialTheme.colorScheme.onSurface
                )
                if (habit.type == HabitType.NUMBER && habit.unit != null) {
                    val valueText = entry?.value?.let {
                        "${formatValue(it)} ${habit.unit}"
                    } ?: "— ${habit.unit}"
                    Text(
                        text = valueText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (isDone) DoneGreen
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

private fun formatValue(value: Double): String {
    return if (value % 1.0 == 0.0) value.toInt().toString() else value.toString()
}