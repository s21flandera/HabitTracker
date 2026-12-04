package com.example.habittracker.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.example.habittracker.data.HabitRepository
import com.example.habittracker.ui.edit.EditHabitsScreen
import com.example.habittracker.ui.main.DailyScreen
import com.example.habittracker.ui.table.TableScreen

private enum class Screen { Daily, Table }

@Composable
fun AppNavigation(
    repository: HabitRepository,
    modifier: Modifier = Modifier
) {
    var currentScreen by rememberSaveable { mutableStateOf(Screen.Daily) }
    var showEditHabits by rememberSaveable { mutableStateOf(false) }

    if (showEditHabits) {
        EditHabitsScreen(
            repository = repository,
            onBack = { showEditHabits = false },
            modifier = modifier
        )
    } else {
        Scaffold(
            modifier = modifier,
            bottomBar = {
                NavigationBar {
                    NavigationBarItem(
                        selected = currentScreen == Screen.Daily,
                        onClick = { currentScreen = Screen.Daily },
                        icon = { Icon(Icons.Default.CheckCircle, contentDescription = "Daily") },
                        label = { Text("Daily") }
                    )
                    NavigationBarItem(
                        selected = currentScreen == Screen.Table,
                        onClick = { currentScreen = Screen.Table },
                        icon = { Icon(Icons.Default.CalendarMonth, contentDescription = "Table") },
                        label = { Text("Table") }
                    )
                }
            }
        ) { innerPadding ->
            when (currentScreen) {
                Screen.Daily -> DailyScreen(
                    repository = repository,
                    onEditHabits = { showEditHabits = true },
                    modifier = Modifier.padding(innerPadding)
                )
                Screen.Table -> TableScreen(
                    repository = repository,
                    modifier = Modifier.padding(innerPadding)
                )
            }
        }
    }
}