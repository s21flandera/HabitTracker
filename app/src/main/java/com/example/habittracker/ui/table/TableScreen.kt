package com.example.habittracker.ui.table

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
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
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity

private val CELL_HEIGHT = 48.dp
private const val NAME_COLUMN_WEIGHT = 1.5f
private const val CELL_WEIGHT = 1f

private val dayNameFormatter = DateTimeFormatter.ofPattern("EEE", Locale.ENGLISH)
private val dayNumberFormatter = DateTimeFormatter.ofPattern("dd", Locale.ENGLISH)

@Composable
fun TableScreen(
    repository: HabitRepository,
    modifier: Modifier = Modifier
) {
    val viewModel: TableViewModel = viewModel(
        factory = TableViewModel.Factory(repository)
    )
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    var hasReset by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (!hasReset) {
            viewModel.resetToCurrentWeek()
            hasReset = true
        }
    }

    var dialogState by remember { mutableStateOf<DialogState>(DialogState.None) }

    TableScreenContent(
        uiState = uiState,
        onPreviousWeek = viewModel::previousWeek,
        onNextWeek = viewModel::nextWeek,
        onCellClick = { habit, date, entry ->
            dialogState = when {
                habit.type == HabitType.CHECK -> {
                    viewModel.toggleHabit(habit, date)
                    DialogState.None
                }
                entry == null -> DialogState.NumberInput(habit, date, null)
                entry.isDone -> DialogState.UncheckOrEdit(habit, date, entry.value)
                else -> DialogState.NumberInput(habit, date, entry.value)
            }
        },
        modifier = modifier
    )

    when (val state = dialogState) {
        DialogState.None -> Unit
        is DialogState.NumberInput -> NumberInputDialog(
            habit = state.habit,
            initialValue = state.existingValue,
            onConfirm = { value ->
                viewModel.setValue(state.habit, state.date, value)
                dialogState = DialogState.None
            },
            onDismiss = { dialogState = DialogState.None }
        )
        is DialogState.UncheckOrEdit -> UncheckOrEditDialog(
            habit = state.habit,
            onUncheck = {
                viewModel.clear(state.habit, state.date)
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
fun TableScreenContent(
    uiState: TableUiState,
    onPreviousWeek: () -> Unit,
    onNextWeek: () -> Unit,
    onCellClick: (Habit, String, HabitEntry?) -> Unit,
    modifier: Modifier = Modifier
) {
    val thresholdPx = with(LocalDensity.current) { 80.dp.toPx() }

    Column(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(uiState.canGoNext) {
                var totalDrag = 0f
                detectHorizontalDragGestures(
                    onDragStart = { totalDrag = 0f },
                    onDragEnd = {
                        if (totalDrag > thresholdPx) {
                            onPreviousWeek()
                        } else if (totalDrag < -thresholdPx && uiState.canGoNext) {
                            onNextWeek()
                        }
                    },
                    onHorizontalDrag = { change, dragAmount ->
                        change.consume()
                        totalDrag += dragAmount
                    }
                )
            }
    ) {
        WeekNavigation(
            weekStart = uiState.weekStart,
            weekEnd = uiState.weekEnd,
            canGoNext = uiState.canGoNext,
            onPrevious = onPreviousWeek,
            onNext = onNextWeek
        )

        when {
            uiState.isLoading -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }
            uiState.habits.isEmpty() -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text("No habits yet.")
                }
            }
            else -> {
                TableBody(
                    uiState = uiState,
                    onCellClick = onCellClick
                )
            }
        }
    }
}

@Composable
private fun WeekNavigation(
    weekStart: String,
    weekEnd: String,
    canGoNext: Boolean,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onPrevious) {
            Icon(Icons.Default.ChevronLeft, contentDescription = "Previous week")
        }
        Text(
            text = "$weekStart — $weekEnd",
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.weight(1f),
            textAlign = TextAlign.Center
        )
        IconButton(onClick = onNext, enabled = canGoNext) {
            Icon(Icons.Default.ChevronRight, contentDescription = "Next week")
        }
    }
}

@Composable
private fun TableBody(
    uiState: TableUiState,
    onCellClick: (Habit, String, HabitEntry?) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .height(CELL_HEIGHT)
        ) {
            Spacer(
                modifier = Modifier
                    .weight(NAME_COLUMN_WEIGHT)
                    .fillMaxHeight()
                    .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant)
            )
            uiState.dates.forEach { date ->
                HeaderCell(date = date, modifier = Modifier.weight(CELL_WEIGHT))
            }
        }

        LazyColumn(modifier = Modifier.fillMaxSize()) {
            items(uiState.habits, key = { it.id }) { habit ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(CELL_HEIGHT),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .weight(NAME_COLUMN_WEIGHT)
                            .fillMaxHeight()
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                            .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant)
                            .padding(horizontal = 8.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Text(
                            text = habit.name,
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    uiState.dates.forEach { date ->
                        val dateString = date.toString()
                        val entry = uiState.entriesByHabitAndDate[habit.id to dateString]
                        Cell(
                            habit = habit,
                            entry = entry,
                            onClick = { onCellClick(habit, dateString, entry) },
                            modifier = Modifier.weight(CELL_WEIGHT)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HeaderCell(
    date: LocalDate,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxHeight()
            .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant)
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = dayNameFormatter.format(date),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = dayNumberFormatter.format(date),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun Cell(
    habit: Habit,
    entry: HabitEntry?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(CELL_HEIGHT)
            .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (entry?.isDone == true) {
            if (habit.type == HabitType.NUMBER && entry.value != null) {
                Text(
                    text = formatValue(entry.value) + " ${habit.unit ?: ""}".trim(),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            } else {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = "Done",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

private fun formatValue(value: Double): String {
    return if (value % 1.0 == 0.0) value.toInt().toString() else value.toString()
}