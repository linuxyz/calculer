package local.paricalc.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import local.paricalc.HistoryCard
import local.paricalc.PariViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PariCalcScreen(viewModel: PariViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()

    LaunchedEffect(state.history.size) {
        if (state.history.isNotEmpty()) {
            listState.animateScrollToItem(state.history.lastIndex)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("PARI/GP")
                        if (state.version.isNotBlank()) {
                            Text(
                                text = state.version,
                                style = MaterialTheme.typography.labelSmall,
                            )
                        }
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .testTag("history_list"),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 8.dp),
            ) {
                if (state.history.isEmpty()) {
                    item {
                        Text(
                            text = "Type a GP expression such as 2 + 2 or factor(2^64 + 1).",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
                items(state.history, key = { it.id.toString() + it.input }) { card ->
                    HistoryCardView(card)
                }
            }

            if (state.status.isNotBlank()) {
                Text(
                    text = state.status,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.testTag("status_text"),
                )
                Spacer(Modifier.height(8.dp))
            }

            OutlinedTextField(
                value = state.input,
                onValueChange = viewModel::onInputChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("gp_input"),
                label = { Text("GP expression") },
                singleLine = true,
                enabled = !state.running,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { viewModel.evaluate() }),
            )
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (state.running) {
                    Button(
                        onClick = viewModel::stop,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("stop_button"),
                    ) {
                        Text("Stop")
                    }
                } else {
                    Button(
                        onClick = viewModel::evaluate,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("evaluate_button"),
                    ) {
                        Text("Evaluate")
                    }
                }
                OutlinedButton(
                    onClick = viewModel::reset,
                    enabled = !state.running,
                    modifier = Modifier.testTag("reset_button"),
                ) {
                    Text("Reset")
                }
            }
        }
    }
}

@Composable
private fun HistoryCardView(card: HistoryCard) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("history_card"),
    ) {
        Column(Modifier.padding(12.dp)) {
            Text(
                text = "? ${card.input}",
                style = MaterialTheme.typography.bodyMedium,
                fontFamily = FontFamily.Monospace,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = card.result.displayText(),
                style = MaterialTheme.typography.bodyLarge,
                fontFamily = FontFamily.Monospace,
                color = if (card.result.ok) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.error
                },
            )
        }
    }
}
