package com.example.habittracker.ui.backlog

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.habittracker.data.Category
import com.example.habittracker.data.HabitRepository
import com.example.habittracker.data.Task
import com.example.habittracker.ui.components.parseColor
import com.example.habittracker.ui.theme.DoneGreen
import java.time.Instant
import java.time.ZoneId

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BacklogScreen(
    repository: HabitRepository,
    modifier: Modifier = Modifier
) {
    val viewModel: BacklogViewModel = viewModel(
        factory = BacklogViewModel.Factory(repository)
    )
    val tasks by viewModel.tasks.collectAsStateWithLifecycle()
    val scheduledTasks by viewModel.scheduledTasks.collectAsStateWithLifecycle()
    val categories by viewModel.categories.collectAsStateWithLifecycle()

    var showAddDialog by remember { mutableStateOf(false) }
    var taskToDelete by remember { mutableStateOf<Task?>(null) }
    var taskToSchedule by remember { mutableStateOf<Task?>(null) }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Backlog",
                        style = MaterialTheme.typography.headlineMedium
                    )
                }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showAddDialog = true },
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("New task") }
            )
        }
    ) { innerPadding ->
        if (tasks.isEmpty() && scheduledTasks.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "No tasks yet. Tap \"New task\" to add one.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            val categoriesById = categories.associateBy { it.id }
            val tasksByCategory: Map<Long?, List<Task>> = tasks.groupBy { it.categoryId }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 120.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                categories.forEach { category ->
                    val categoryTasks = tasksByCategory[category.id].orEmpty()
                    if (categoryTasks.isNotEmpty()) {
                        item(key = "header-${category.id}") {
                            CategoryHeader(
                                name = category.name,
                                colorHex = category.colorHex
                            )
                        }
                        items(categoryTasks, key = { "task-${it.id}" }) { task ->
                            TaskRow(
                                task = task,
                                category = category,
                                showCategoryDot = false,
                                onToggle = { viewModel.toggleTask(task) },
                                onDelete = { taskToDelete = task },
                                onScheduleClick = { taskToSchedule = task }
                            )
                        }
                        item(key = "spacer-${category.id}") {
                            Spacer(modifier = Modifier.size(12.dp))
                        }
                    }
                }

                val uncategorized = tasksByCategory[null].orEmpty()
                if (uncategorized.isNotEmpty()) {
                    item(key = "header-uncategorized") {
                        Text(
                            text = "UNCATEGORIZED",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 1.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    }
                    items(uncategorized, key = { "task-${it.id}" }) { task ->
                        TaskRow(
                            task = task,
                            category = null,
                            showCategoryDot = false,
                            onToggle = { viewModel.toggleTask(task) },
                            onDelete = { taskToDelete = task },
                            onScheduleClick = { taskToSchedule = task }
                        )
                    }
                    item(key = "spacer-uncategorized") {
                        Spacer(modifier = Modifier.size(12.dp))
                    }
                }

                if (scheduledTasks.isNotEmpty()) {
                    item(key = "header-scheduled") {
                        Text(
                            text = "SCHEDULED",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 1.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    }
                    items(scheduledTasks, key = { "scheduled-${it.id}" }) { task ->
                        TaskRow(
                            task = task,
                            category = task.categoryId?.let { categoriesById[it] },
                            showCategoryDot = true,
                            onToggle = { viewModel.toggleTask(task) },
                            onDelete = { taskToDelete = task },
                            onScheduleClick = null
                        )
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddTaskDialog(
            categories = categories,
            onConfirm = { title, categoryId, dueDate ->
                viewModel.addTask(title, categoryId, dueDate)
                showAddDialog = false
            },
            onDismiss = { showAddDialog = false }
        )
    }

    taskToDelete?.let { task ->
        AlertDialog(
            onDismissRequest = { taskToDelete = null },
            title = { Text("Delete task?") },
            text = { Text("Delete \"${task.title}\"?") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteTask(task)
                    taskToDelete = null
                }) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { taskToDelete = null }) { Text("Cancel") }
            }
        )
    }

    taskToSchedule?.let { task ->
        ScheduleTaskDialog(
            task = task,
            onConfirm = { date ->
                viewModel.scheduleTask(task, date)
                taskToSchedule = null
            },
            onDismiss = { taskToSchedule = null }
        )
    }
}

@Composable
private fun CategoryHeader(
    name: String,
    colorHex: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 12.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .background(parseColor(colorHex), CircleShape)
        )
        Spacer(modifier = Modifier.size(8.dp))
        Text(
            text = name.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 1.sp,
            color = parseColor(colorHex)
        )
    }
}

@Composable
private fun TaskRow(
    task: Task,
    category: Category?,
    showCategoryDot: Boolean,
    onToggle: () -> Unit,
    onDelete: () -> Unit,
    onScheduleClick: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(
            checked = task.isDone,
            onCheckedChange = { onToggle() }
        )
        if (showCategoryDot) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .background(
                        if (category != null) parseColor(category.colorHex)
                        else MaterialTheme.colorScheme.outline,
                        CircleShape
                    )
            )
            Spacer(modifier = Modifier.size(8.dp))
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .then(
                    if (onScheduleClick != null) {
                        Modifier.clickable(onClick = onScheduleClick)
                    } else {
                        Modifier
                    }
                )
                .padding(vertical = 4.dp)
        ) {
            Text(
                text = task.title,
                style = MaterialTheme.typography.bodyLarge,
                textDecoration = if (task.isDone) TextDecoration.LineThrough else null,
                color = if (task.isDone) DoneGreen
                else MaterialTheme.colorScheme.onSurface
            )
            if (task.dueDate != null) {
                Text(
                    text = task.dueDate,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        IconButton(onClick = onDelete) {
            Icon(Icons.Default.Delete, contentDescription = "Delete")
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddTaskDialog(
    categories: List<Category>,
    onConfirm: (String, Long?, String?) -> Unit,
    onDismiss: () -> Unit
) {
    var title by remember { mutableStateOf("") }
    var selectedCategoryId by remember { mutableStateOf<Long?>(null) }
    var selectedDate by remember { mutableStateOf<String?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add task") },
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
                Text("Schedule (optional)", style = MaterialTheme.typography.labelMedium)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(onClick = { showDatePicker = true }) {
                        Text(selectedDate ?: "Pick date")
                    }
                    if (selectedDate != null) {
                        TextButton(onClick = { selectedDate = null }) {
                            Text("Clear")
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(title, selectedCategoryId, selectedDate) },
                enabled = title.isNotBlank()
            ) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    val millis = datePickerState.selectedDateMillis
                    if (millis != null) {
                        val date = Instant.ofEpochMilli(millis)
                            .atZone(ZoneId.systemDefault())
                            .toLocalDate()
                        selectedDate = date.toString()
                    }
                    showDatePicker = false
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ScheduleTaskDialog(
    task: Task,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val datePickerState = rememberDatePickerState()
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                val millis = datePickerState.selectedDateMillis
                if (millis != null) {
                    val date = Instant.ofEpochMilli(millis)
                        .atZone(ZoneId.systemDefault())
                        .toLocalDate()
                    onConfirm(date.toString())
                }
            }) { Text("OK") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    ) {
        DatePicker(state = datePickerState)
    }
}