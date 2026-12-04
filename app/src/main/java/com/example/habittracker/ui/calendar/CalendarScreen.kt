package com.example.habittracker.ui.calendar

import android.annotation.SuppressLint
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.List
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.habittracker.data.Category
import com.example.habittracker.data.HabitRepository
import com.example.habittracker.data.Task
import com.example.habittracker.ui.components.parseColor
import com.example.habittracker.ui.theme.DoneGreen
import java.time.LocalDate
import java.time.Month
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import java.time.format.DateTimeFormatter
import java.util.Locale
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity

@Composable
fun CalendarScreen(
    repository: HabitRepository,
    modifier: Modifier = Modifier
) {
    val viewModel: CalendarViewModel = viewModel(
        factory = CalendarViewModel.Factory(repository)
    )
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val backlogTasks by viewModel.backlogTasks.collectAsStateWithLifecycle()

    var hasReset by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (!hasReset) {
            viewModel.resetToCurrentMonth()
            hasReset = true
        }
    }

    var selectedDate by remember { mutableStateOf<String?>(null) }

    CalendarScreenContent(
        uiState = uiState,
        onPreviousMonth = viewModel::previousMonth,
        onNextMonth = viewModel::nextMonth,
        onDayClick = { date -> selectedDate = date.toString() },
        modifier = modifier
    )

    selectedDate?.let { date ->
        DayTasksSheet(
            date = date,
            existingTasks = uiState.tasksByDate[date].orEmpty(),
            backlogTasks = backlogTasks,
            categories = uiState.categories,
            onAddNew = { title, categoryId ->
                viewModel.addTaskForDate(title, categoryId, date)
            },
            onScheduleExisting = { task ->
                viewModel.scheduleExistingTask(task, date)
            },
            onToggle = { task -> viewModel.toggleTask(task) },
            onDelete = { task -> viewModel.deleteTask(task) },
            onDismiss = { selectedDate = null }
        )
    }
}

@SuppressLint("UnusedContentLambdaTargetStateParameter")
@OptIn(ExperimentalAnimationApi::class)
@Composable
fun CalendarScreenContent(
    uiState: CalendarUiState,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onDayClick: (LocalDate) -> Unit,
    modifier: Modifier = Modifier
) {
    var direction by remember { mutableStateOf(1) }
    val thresholdPx = with(LocalDensity.current) { 80.dp.toPx() }

    Column(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                var totalDrag = 0f
                detectHorizontalDragGestures(
                    onDragStart = { totalDrag = 0f },
                    onDragEnd = {
                        if (totalDrag > thresholdPx) {
                            direction = -1
                            onPreviousMonth()
                        } else if (totalDrag < -thresholdPx) {
                            direction = 1
                            onNextMonth()
                        }
                    },
                    onHorizontalDrag = { change, dragAmount ->
                        change.consume()
                        totalDrag += dragAmount
                    }
                )
            }
    ) {
        MonthNavigation(
            monthLabel = uiState.monthLabel,
            onPrevious = {
                direction = -1
                onPreviousMonth()
            },
            onNext = {
                direction = 1
                onNextMonth()
            }
        )

        if (uiState.isLoading) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else {
            val today = LocalDate.now()
            val categoriesById = uiState.categories.associateBy { it.id }

            DayOfWeekHeader()

            AnimatedContent(
                targetState = uiState.month,
                transitionSpec = {
                    if (direction >= 0) {
                        (slideInHorizontally { it } + fadeIn()) togetherWith
                                (slideOutHorizontally { -it } + fadeOut())
                    } else {
                        (slideInHorizontally { -it } + fadeIn()) togetherWith
                                (slideOutHorizontally { it } + fadeOut())
                    }
                },
                label = "monthTransition"
            ) {
                Column {
                    uiState.weeks.forEach { week ->
                        WeekRow(
                            week = week,
                            today = today,
                            tasksByDate = uiState.tasksByDate,
                            categoriesById = categoriesById,
                            currentMonth = uiState.month.month,
                            onDayClick = onDayClick
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MonthNavigation(
    monthLabel: String,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onPrevious) {
            Icon(Icons.Default.ChevronLeft, contentDescription = "Previous month")
        }
        Text(
            text = monthLabel,
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.weight(1f),
            textAlign = TextAlign.Center
        )
        IconButton(onClick = onNext) {
            Icon(Icons.Default.ChevronRight, contentDescription = "Next month")
        }
    }
}

@Composable
private fun DayOfWeekHeader(modifier: Modifier = Modifier) {
    Row(modifier = modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun").forEach { label ->
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun WeekRow(
    week: List<LocalDate>,
    today: LocalDate,
    tasksByDate: Map<String, List<Task>>,
    categoriesById: Map<Long, Category>,
    currentMonth: Month?,
    onDayClick: (LocalDate) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(modifier = modifier.fillMaxWidth()) {
        week.forEach { date ->
            DayCell(
                date = date,
                isToday = date == today,
                isInCurrentMonth = currentMonth == null || date.month == currentMonth,
                tasks = tasksByDate[date.toString()].orEmpty(),
                categoriesById = categoriesById,
                onClick = { onDayClick(date) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun DayCell(
    date: LocalDate,
    isToday: Boolean,
    isInCurrentMonth: Boolean,
    tasks: List<Task>,
    categoriesById: Map<Long, Category>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val backgroundColor = when {
        isToday -> MaterialTheme.colorScheme.primaryContainer
        else -> Color.Transparent
    }
    val textColor = when {
        !isInCurrentMonth -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
        isToday -> MaterialTheme.colorScheme.onPrimaryContainer
        else -> MaterialTheme.colorScheme.onSurface
    }

    Column(
        modifier = modifier
            .aspectRatio(0.75f)
            .padding(2.dp)
            .background(backgroundColor, CircleShape)
            .clickable(onClick = onClick)
            .padding(4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = date.dayOfMonth.toString(),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
            color = textColor
        )
        Spacer(modifier = Modifier.size(2.dp))
        Column(
            verticalArrangement = Arrangement.spacedBy(2.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            tasks.take(3).forEach { task ->
                val category = task.categoryId?.let { categoriesById[it] }
                val dotColor = category?.let { parseColor(it.colorHex) }
                    ?: MaterialTheme.colorScheme.outline

                Box {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .background(dotColor, CircleShape)
                    )
                    if (task.isDone) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .offset(x = 3.dp, y = (-3).dp)
                                .size(7.dp)
                                .background(MaterialTheme.colorScheme.surface, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = "Done",
                                tint = DoneGreen,
                                modifier = Modifier.size(6.dp)
                            )
                        }
                    }
                }
            }
            if (tasks.size > 3) {
                Text(
                    text = "+",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DayTasksSheet(
    date: String,
    existingTasks: List<Task>,
    backlogTasks: List<Task>,
    categories: List<Category>,
    onAddNew: (String, Long?) -> Unit,
    onScheduleExisting: (Task) -> Unit,
    onToggle: (Task) -> Unit,
    onDelete: (Task) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showNewTaskForm by remember { mutableStateOf(false) }
    var showBacklogPicker by remember { mutableStateOf(false) }

    if (showNewTaskForm) {
        NewTaskForDateDialog(
            date = date,
            categories = categories,
            onConfirm = { title, categoryId ->
                onAddNew(title, categoryId)
                showNewTaskForm = false
            },
            onDismiss = { showNewTaskForm = false }
        )
    }

    if (showBacklogPicker) {
        AlertDialog(
            onDismissRequest = { showBacklogPicker = false },
            title = { Text("From backlog") },
            text = {
                if (backlogTasks.isEmpty()) {
                    Text("Backlog is empty.")
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        backlogTasks.forEach { task ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onScheduleExisting(task)
                                        showBacklogPicker = false
                                    }
                                    .padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Default.Add,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.size(8.dp))
                                Text(task.title)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showBacklogPicker = false }) {
                    Text("Close")
                }
            }
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp)
        ) {
            // Красивая дата
            val parsedDate = runCatching { LocalDate.parse(date) }.getOrNull()
            if (parsedDate != null) {
                Text(
                    text = parsedDate.format(
                        DateTimeFormatter.ofPattern("EEEE", Locale.ENGLISH)
                    ),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = parsedDate.format(
                        DateTimeFormatter.ofPattern("MMMM d, yyyy", Locale.ENGLISH)
                    ),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Text(
                    text = date,
                    style = MaterialTheme.typography.headlineSmall
                )
            }

            Spacer(modifier = Modifier.size(20.dp))

            if (existingTasks.isEmpty()) {
                Text(
                    text = "No tasks yet.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.size(20.dp))
            } else {
                val categoriesById = categories.associateBy { it.id }
                existingTasks.forEach { task ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = task.isDone,
                            onCheckedChange = { onToggle(task) }
                        )
                        val category = task.categoryId?.let { categoriesById[it] }
                        if (category != null) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .background(parseColor(category.colorHex), CircleShape)
                            )
                            Spacer(modifier = Modifier.size(8.dp))
                        }
                        Text(
                            text = task.title,
                            style = MaterialTheme.typography.bodyLarge,
                            textDecoration = if (task.isDone) TextDecoration.LineThrough else null,
                            color = if (task.isDone) DoneGreen
                            else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { onDelete(task) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete")
                        }
                    }
                }
                Spacer(modifier = Modifier.size(16.dp))
            }

            // Кнопки в Row, primary — New task
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { showNewTaskForm = true },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        Icons.Default.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.size(6.dp))
                    Text("New task")
                }
                OutlinedButton(
                    onClick = { showBacklogPicker = true },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        Icons.Default.List,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.size(6.dp))
                    Text("Backlog")
                }
            }
        }
    }
}

@Composable
private fun NewTaskForDateDialog(
    date: String,
    categories: List<Category>,
    onConfirm: (String, Long?) -> Unit,
    onDismiss: () -> Unit
) {
    var title by remember { mutableStateOf("") }
    var selectedCategoryId by remember { mutableStateOf<Long?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New task on $date") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Task title") },
                    singleLine = true
                )
                if (categories.isNotEmpty()) {
                    Text("Category", style = MaterialTheme.typography.labelMedium)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        categories.forEach { category ->
                            FilterChip(
                                selected = selectedCategoryId == category.id,
                                onClick = {
                                    selectedCategoryId =
                                        if (selectedCategoryId == category.id) null
                                        else category.id
                                },
                                label = { Text(category.name) },
                                leadingIcon = {
                                    Box(
                                        modifier = Modifier
                                            .size(12.dp)
                                            .background(parseColor(category.colorHex), CircleShape)
                                    )
                                }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(title, selectedCategoryId) },
                enabled = title.isNotBlank()
            ) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}