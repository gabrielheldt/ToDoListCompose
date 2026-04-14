package com.example.todolistcompose

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.todolistcompose.ui.theme.ToDoListComposeTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ToDoListComposeTheme {
                TodoApp()
            }
        }
    }
}

private data class TodoItem(
    val title: String,
    val isDone: Boolean = false,
)

private const val PREFS_NAME = "todo_prefs"
private const val TASKS_KEY = "tasks"
private const val ITEM_SEPARATOR = "\u001E"
private const val FIELD_SEPARATOR = "\u001F"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TodoApp(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val tasks = remember(context) {
        mutableStateListOf<TodoItem>().apply {
            addAll(loadTasks(context))
        }
    }
    var showAddDialog by rememberSaveable { mutableStateOf(false) }
    var pendingDeleteIndex by rememberSaveable { mutableStateOf<Int?>(null) }

    LaunchedEffect(tasks, context) {
        snapshotFlow { tasks.toList() }
            .collect { saveTasks(context, it) }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Lista de Tarefas")
                        Text(
                            text = "${tasks.count { !it.isDone }} pendente(s)",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.alpha(0.75f),
                        )
                    }
                },
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { showAddDialog = true }) {
                Text(
                    text = "+",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                )
            }
        },
    ) { innerPadding ->
        if (tasks.isEmpty()) {
            EmptyTasksState(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            )
        } else {
            TasksList(
                tasks = tasks,
                onToggleTask = { index ->
                    tasks[index] = tasks[index].copy(isDone = !tasks[index].isDone)
                },
                onLongPressTask = { index ->
                    pendingDeleteIndex = index
                },
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            )
        }
    }

    if (showAddDialog) {
        AddTaskDialog(
            onDismiss = { showAddDialog = false },
            onAddTask = { title ->
                tasks.add(0, TodoItem(title = title.trim()))
                showAddDialog = false
            },
        )
    }

    pendingDeleteIndex?.let { index ->
        val taskTitle = tasks.getOrNull(index)?.title
        if (taskTitle != null) {
            DeleteTaskDialog(
                taskTitle = taskTitle,
                onDismiss = { pendingDeleteIndex = null },
                onConfirmDelete = {
                    if (index in tasks.indices) {
                        tasks.removeAt(index)
                    }
                    pendingDeleteIndex = null
                },
            )
        } else {
            pendingDeleteIndex = null
        }
    }
}

@Composable
private fun TasksList(
    tasks: List<TodoItem>,
    onToggleTask: (Int) -> Unit,
    onLongPressTask: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(tasks.size) { index ->
            val task = tasks[index]
            TaskCard(
                task = task,
                onToggle = { onToggleTask(index) },
                onLongPress = { onLongPressTask(index) },
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TaskCard(
    task: TodoItem,
    onToggle: () -> Unit,
    onLongPress: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = onToggle,
                onLongClick = onLongPress,
            ),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Checkbox(
                checked = task.isDone,
                onCheckedChange = { onToggle() },
            )
            Column {
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.titleMedium,
                    textDecoration = if (task.isDone) TextDecoration.LineThrough else null,
                    modifier = Modifier.alpha(if (task.isDone) 0.65f else 1f),
                )
                Text(
                    text = if (task.isDone) "Concluída" else "Toque para concluir",
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.alpha(0.75f),
                )
            }
        }
    }
}

@Composable
private fun EmptyTasksState(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = "Nenhuma tarefa por aqui",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Use o botao + para adicionar o primeiro item.",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.alpha(0.8f),
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Segure uma tarefa para excluir.",
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.alpha(0.65f),
            )
        }
    }
}

@Composable
private fun AddTaskDialog(
    onDismiss: () -> Unit,
    onAddTask: (String) -> Unit,
) {
    var taskTitle by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Nova tarefa") },
        text = {
            OutlinedTextField(
                value = taskTitle,
                onValueChange = { taskTitle = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Descricao") },
                singleLine = true,
            )
        },
        confirmButton = {
            Button(
                onClick = { onAddTask(taskTitle) },
                enabled = taskTitle.isNotBlank(),
            ) {
                Text("Adicionar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        },
    )
}

@Composable
private fun DeleteTaskDialog(
    taskTitle: String,
    onDismiss: () -> Unit,
    onConfirmDelete: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Excluir tarefa") },
        text = { Text("Deseja excluir \"$taskTitle\" da lista?") },
        confirmButton = {
            Button(onClick = onConfirmDelete) {
                Text("Excluir")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        },
    )
}

private fun loadTasks(context: Context): List<TodoItem> {
    val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    val raw = prefs.getString(TASKS_KEY, "").orEmpty()

    if (raw.isBlank()) {
        return emptyList()
    }

    return raw.split(ITEM_SEPARATOR).mapNotNull { encodedItem ->
        val parts = encodedItem.split(FIELD_SEPARATOR, limit = 2)
        val title = parts.getOrNull(0)?.trim().orEmpty()
        if (title.isEmpty()) {
            null
        } else {
            TodoItem(
                title = title,
                isDone = parts.getOrNull(1)?.toBoolean() == true,
            )
        }
    }
}

private fun saveTasks(context: Context, tasks: List<TodoItem>) {
    val encoded = tasks.joinToString(ITEM_SEPARATOR) { task ->
        "${sanitize(task.title)}$FIELD_SEPARATOR${task.isDone}"
    }

    context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        .edit()
        .putString(TASKS_KEY, encoded)
        .apply()
}

private fun sanitize(value: String): String {
    return value
        .replace(ITEM_SEPARATOR, " ")
        .replace(FIELD_SEPARATOR, " ")
}

@Preview(showBackground = true)
@Composable
private fun TodoAppPreview() {
    ToDoListComposeTheme {
        TodoApp()
    }
}
