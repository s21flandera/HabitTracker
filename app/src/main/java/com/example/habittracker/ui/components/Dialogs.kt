package com.example.habittracker.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.habittracker.data.Habit

sealed interface DialogState {
    data object None : DialogState
    data class NumberInput(
        val habit: Habit,
        val date: String,
        val existingValue: Double?
    ) : DialogState
    data class UncheckOrEdit(
        val habit: Habit,
        val date: String,
        val existingValue: Double?
    ) : DialogState
}

@Composable
fun NumberInputDialog(
    habit: Habit,
    initialValue: Double?,
    onConfirm: (Double?) -> Unit,
    onDismiss: () -> Unit
) {
    var text by remember { mutableStateOf(initialValue?.toString() ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${habit.name} (${habit.unit})") },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                label = { Text("Enter value") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true
            )
        },
        confirmButton = {
            TextButton(onClick = {
                val parsed = text.replace(',', '.').toDoubleOrNull()
                onConfirm(parsed)
            }) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun UncheckOrEditDialog(
    habit: Habit,
    onUncheck: () -> Unit,
    onEditValue: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Uncheck or edit value?") },
        text = { Text("${habit.name}: do you want to uncheck it or change the value?") },
        confirmButton = {
            TextButton(onClick = onUncheck) { Text("Uncheck") }
        },
        dismissButton = {
            TextButton(onClick = onEditValue) { Text("Edit value") }
        }
    )
}