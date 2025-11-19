package com.example.todoapp2025

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.todoapp2025.data.Todo
import com.example.todoapp2025.vm.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

class CalendarActivity : ComponentActivity() {
    private val factory by lazy { TodoVMFactory(application) }
    private val vm: TodoViewModel by viewModels { factory }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                CalendarScreen(vm)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarScreen(vm: TodoViewModel) {
    val state by vm.state.collectAsState()
    val context = LocalContext.current
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    // Group tasks by date
    val activeTasks = state.items.filter { !it.completed }
    val overdue = mutableListOf<Todo>()
    val today = mutableListOf<Todo>()
    val upcoming = mutableListOf<Todo>()
    val noDue = mutableListOf<Todo>()

    val now = System.currentTimeMillis()
    val todayStart = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis
    val todayEnd = todayStart + 24 * 60 * 60 * 1000

    activeTasks.forEach { task ->
        when {
            task.dueAt == null -> noDue.add(task)
            task.dueAt < todayStart -> overdue.add(task)
            task.dueAt < todayEnd -> today.add(task)
            else -> upcoming.add(task)
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet {
                Text(
                    text = "Navigate",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(16.dp)
                )

                NavigationDrawerItem(
                    label = { Text("Main") },
                    selected = false,
                    onClick = {
                        scope.launch { drawerState.close() }
                        context.startActivity(Intent(context, MainActivity::class.java))
                    },
                    modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                )

                NavigationDrawerItem(
                    label = { Text("Completed") },
                    selected = false,
                    onClick = {
                        scope.launch { drawerState.close() }
                        context.startActivity(Intent(context, CompletedActivity::class.java))
                    },
                    modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                )

                NavigationDrawerItem(
                    label = { Text("Categories") },
                    selected = false,
                    onClick = {
                        scope.launch { drawerState.close() }
                        context.startActivity(Intent(context, CategoriesActivity::class.java))
                    },
                    modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                )

                NavigationDrawerItem(
                    label = { Text("Calendar") },
                    selected = true,
                    onClick = { scope.launch { drawerState.close() } },
                    modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                )

                NavigationDrawerItem(
                    label = { Text("Stats") },
                    selected = false,
                    onClick = {
                        scope.launch { drawerState.close() }
                        context.startActivity(Intent(context, StatsActivity::class.java))
                    },
                    modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                )
            }
        }
    ) {
        Scaffold(
            topBar = {
                CenterAlignedTopAppBar(
                    title = { Text("Calendar") },
                    navigationIcon = {
                        IconButton(onClick = { scope.launch { drawerState.open() } }) {
                            Icon(Icons.Filled.Menu, "Menu")
                        }
                    }
                )
            }
        ) { padding ->
            LazyColumn(
                modifier = Modifier.padding(padding).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (overdue.isNotEmpty()) {
                    item {
                        DateSection(
                            title = "⚠️ Overdue",
                            tasks = overdue.sortedBy { it.dueAt },
                            onToggle = vm::toggleComplete,
                            onDelete = vm::delete,
                            color = MaterialTheme.colorScheme.errorContainer
                        )
                    }
                }

                if (today.isNotEmpty()) {
                    item {
                        DateSection(
                            title = "📅 Today",
                            tasks = today.sortedBy { it.dueAt },
                            onToggle = vm::toggleComplete,
                            onDelete = vm::delete,
                            color = MaterialTheme.colorScheme.primaryContainer
                        )
                    }
                }

                if (upcoming.isNotEmpty()) {
                    item {
                        DateSection(
                            title = "📆 Upcoming",
                            tasks = upcoming.sortedBy { it.dueAt },
                            onToggle = vm::toggleComplete,
                            onDelete = vm::delete,
                            color = MaterialTheme.colorScheme.secondaryContainer
                        )
                    }
                }

                if (noDue.isNotEmpty()) {
                    item {
                        DateSection(
                            title = "📝 No Due Date",
                            tasks = noDue,
                            onToggle = vm::toggleComplete,
                            onDelete = vm::delete,
                            color = MaterialTheme.colorScheme.surfaceVariant
                        )
                    }
                }

                if (activeTasks.isEmpty()) {
                    item {
                        Box(Modifier.fillMaxWidth().padding(vertical = 32.dp), contentAlignment = Alignment.Center) {
                            Text("No active tasks!")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DateSection(
    title: String,
    tasks: List<Todo>,
    onToggle: (Todo) -> Unit,
    onDelete: (Todo) -> Unit,
    color: androidx.compose.ui.graphics.Color
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = color)
    ) {
        Column(Modifier.padding(12.dp)) {
            Text(
                title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 8.dp)
            )
            tasks.forEach { todo ->
                CalendarTaskRow(todo, onToggle, onDelete)
                if (todo != tasks.last()) {
                    Spacer(Modifier.height(4.dp))
                }
            }
        }
    }
}

@Composable
fun CalendarTaskRow(todo: Todo, onToggle: (Todo) -> Unit, onDelete: (Todo) -> Unit) {
    val dueText = todo.dueAt?.let {
        SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()).format(Date(it))
    } ?: ""

    Row(
        Modifier.fillMaxWidth().padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(checked = todo.completed, onCheckedChange = { onToggle(todo) })
        Column(Modifier.weight(1f).padding(start = 8.dp)) {
            Text(todo.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            if (dueText.isNotEmpty()) {
                Text(dueText, style = MaterialTheme.typography.bodySmall)
            }
        }
        Text(
            "P${todo.priority}",
            modifier = Modifier.padding(horizontal = 8.dp),
            style = MaterialTheme.typography.bodySmall
        )
        Text(
            "×",
            modifier = Modifier.clickable { onDelete(todo) },
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.error
        )
    }
}