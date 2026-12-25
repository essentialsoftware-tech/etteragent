package tech.essentialsoftware.etter.ui.screens.agent

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import tech.essentialsoftware.etter.shared.ai.AiProviders
import tech.essentialsoftware.etter.shared.agent.AgentRepository

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AgentSettingsSheet(
    repository: AgentRepository,
    onDismiss: () -> Unit,
) {
    val state by repository.state.collectAsState()
    val provider = AiProviders.byId(state.preferences.providerId)
    var apiKey by remember(provider.id) { mutableStateOf("") }
    var baseUrl by remember(provider.id) { mutableStateOf(state.preferences.baseUrl) }
    var memoryText by remember { mutableStateOf("") }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
        ) {
            Text(
                text = "Agent settings",
                style = MaterialTheme.typography.titleLarge,
            )
            Text(
                text = "Provider",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(top = 20.dp),
            )
            AiProviders.all.forEach { option ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    RadioButton(
                        selected = option.id == provider.id,
                        onClick = {
                            repository.updatePreferences(state.preferences.copy(providerId = option.id))
                        },
                    )
                    Column {
                        Text(option.displayName)
                        if (option.description.isNotBlank()) {
                            Text(
                                text = option.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            if (!provider.isOff) {
                OutlinedTextField(
                    value = apiKey,
                    onValueChange = { apiKey = it },
                    label = { Text("API key") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                )
                Text(
                    text = "The key is kept only in memory and is not written to disk.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (provider.needsBaseUrl) {
                    OutlinedTextField(
                        value = baseUrl,
                        onValueChange = {
                            baseUrl = it
                            repository.updatePreferences(state.preferences.copy(baseUrl = it))
                        },
                        label = { Text("API base URL") },
                        placeholder = { Text(provider.defaultBaseUrl.orEmpty()) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp),
                    )
                }
                OutlinedTextField(
                    value = state.preferences.model,
                    onValueChange = {
                        repository.updatePreferences(state.preferences.copy(model = it))
                    },
                    label = { Text("Model") },
                    placeholder = { Text(provider.defaultModel) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                )
                Button(
                    onClick = {
                        repository.setCredentials(provider.id, apiKey, baseUrl)
                        apiKey = ""
                    },
                    enabled = apiKey.isNotBlank(),
                    modifier = Modifier.padding(top = 12.dp),
                ) {
                    Text("Save key for this session")
                }
            }

            OutlinedTextField(
                value = state.preferences.agentName,
                onValueChange = {
                    repository.updatePreferences(state.preferences.copy(agentName = it))
                },
                label = { Text("Agent name") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 20.dp),
            )
            OutlinedTextField(
                value = state.preferences.instructions,
                onValueChange = {
                    repository.updatePreferences(state.preferences.copy(instructions = it))
                },
                label = { Text("Instructions") },
                minLines = 4,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
            )

            Text(
                text = "Memory",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(top = 20.dp),
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                OutlinedTextField(
                    value = memoryText,
                    onValueChange = { memoryText = it.take(1000) },
                    placeholder = { Text("Something Etter should remember") },
                    modifier = Modifier.weight(1f),
                )
                IconButton(
                    onClick = {
                        repository.addMemory(memoryText)
                        memoryText = ""
                    },
                    enabled = memoryText.isNotBlank(),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Add memory")
                }
            }
            state.memory.forEach { item ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = item.text,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = { repository.removeMemory(item.id) }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Remove memory")
                    }
                }
            }
            if (state.memory.isNotEmpty()) {
                TextButton(onClick = repository::clearMemory) {
                    Text("Clear memory")
                }
            }
            Text(
                text = "Tools never run without your approval. Etter currently includes a weather tool that reuses the Open-Meteo provider.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 20.dp, bottom = 24.dp),
            )
        }
    }
}
