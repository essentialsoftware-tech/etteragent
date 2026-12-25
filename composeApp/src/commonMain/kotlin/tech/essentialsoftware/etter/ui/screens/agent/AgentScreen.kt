package tech.essentialsoftware.etter.ui.screens.agent

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import tech.essentialsoftware.etter.shared.agent.AgentRepository
import tech.essentialsoftware.etter.ui.components.AgentMessageBubble
import tech.essentialsoftware.etter.ui.components.PendingActionCard
import tech.essentialsoftware.etter.ui.components.ThinkingIndicator
import tech.essentialsoftware.etter.shared.weather.model.WeatherLocation

private val EXAMPLES = listOf(
    "Help me plan my week",
    "Turn this idea into a project plan",
    "What can you do for me?",
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AgentScreen(
    repository: AgentRepository,
    modifier: Modifier = Modifier,
) {
    val state by repository.state.collectAsState()
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    var question by remember { mutableStateOf("") }
    var showSettings by remember { mutableStateOf(false) }

    LaunchedEffect(state.messages.size, state.loading) {
        if (state.messages.isNotEmpty()) {
            listState.animateScrollToItem(state.messages.lastIndex)
        }
    }

    fun send() {
        val text = question.trim()
        if (text.isNotEmpty() && !state.loading) {
            scope.launch { repository.sendMessage(text) }
            question = ""
        }
    }

    Column(
        modifier = modifier.fillMaxSize(),
    ) {
        TopAppBar(
            title = { Text(state.preferences.agentName) },
            actions = {
                IconButton(onClick = { repository.clearConversation() }) {
                    Icon(Icons.Rounded.Delete, contentDescription = "Clear conversation")
                }
                IconButton(onClick = { showSettings = true }) {
                    Icon(Icons.Rounded.Settings, contentDescription = "Agent settings")
                }
            },
        )
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (state.messages.isEmpty()) {
                item {
                    AgentWelcome(
                        onExample = { text -> scope.launch { repository.sendMessage(text) } },
                        onWeather = {
                            repository.requestWeatherAction(
                                WeatherLocation(40.7128, -74.0060, "New York"),
                            )
                        },
                    )
                }
            }
            items(state.messages, key = { it.id }) { message ->
                AgentMessageBubble(message)
            }
            if (state.loading) {
                item(key = "thinking") { ThinkingIndicator() }
            }
            state.error?.let { error ->
                item(key = "error") {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = error,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(16.dp),
                        )
                    }
                }
            }
            items(state.pendingActions, key = { it.id }) { action ->
                PendingActionCard(
                    action = action,
                    loading = state.actionLoading,
                    onApprove = { scope.launch { repository.approveAction(action.id) } },
                    onReject = { repository.rejectAction(action.id) },
                )
            }
        }
        OutlinedTextField(
            value = question,
            onValueChange = { question = it.take(4000) },
            placeholder = { Text("Ask Etter anything") },
            trailingIcon = {
                FilledIconButton(
                    onClick = { send() },
                    enabled = question.isNotBlank() && !state.loading,
                ) {
                    Icon(Icons.Rounded.ArrowUpward, contentDescription = "Send")
                }
            },
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Sentences,
                imeAction = ImeAction.Send,
            ),
            keyboardActions = KeyboardActions(onSend = { send() }),
            maxLines = 4,
            shape = RoundedCornerShape(28.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
        )
    }

    if (showSettings) {
        AgentSettingsSheet(
            repository = repository,
            onDismiss = { showSettings = false },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AgentWelcome(
    onExample: (String) -> Unit,
    onWeather: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            imageVector = Icons.Rounded.AutoAwesome,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(40.dp),
        )
        Text(
            text = "How can Etter help?",
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.padding(top = 12.dp),
        )
        Text(
            text = "Give it a goal, ask a question, or add context to your agent.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 8.dp, bottom = 16.dp),
        )
        EXAMPLES.forEach { example ->
            Surface(
                onClick = { onExample(example) },
                color = MaterialTheme.colorScheme.surfaceBright,
                contentColor = MaterialTheme.colorScheme.onSurface,
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
            ) {
                Text(
                    text = example,
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp),
                )
            }
        }
        TextButton(onClick = onWeather) {
            Text("Request New York weather with approval")
        }
    }
}
