package com.example.yatzy_kone.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun YatzyScreen(viewModel: YatzyViewModel = viewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Yatzy Helper") },
                actions = {
                    TextButton(
                        onClick = viewModel::undo,
                        enabled = state.filled.isNotEmpty(),
                    ) { Text("Undo") }
                    TextButton(onClick = viewModel::newGame) { Text("New") }
                },
            )
        },
    ) { padding ->
        when {
            state.loading -> Loading(Modifier.padding(padding))
            state.error != null -> Message(state.error!!, Modifier.padding(padding))
            else -> LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item { OutlookCard(state, viewModel.expectedFinalScore()) }

                if (!state.game.isComplete) {
                    item {
                        DiceInput(
                            dice = state.dice,
                            throwNumber = state.throwNumber,
                            onEnterDie = viewModel::enterDie,
                            onClearDie = viewModel::clearDie,
                            onClearAll = viewModel::clearDice,
                            onThrowSelected = viewModel::setThrowNumber,
                        )
                    }
                    item {
                        val advice = state.advice
                        if (advice != null) {
                            AdvicePanel(
                                advice = advice,
                                onNextThrow = viewModel::nextThrow,
                                onScore = viewModel::score,
                            )
                        } else {
                            Hint("Enter all five dice to get a recommendation.")
                        }
                    }
                }

                item { Scorecard(state.game, state.scoreOf) }
            }
        }
    }
}

/** Running total and what optimal play is still worth from here. */
@Composable
private fun OutlookCard(state: UiState, expectedFinal: Float?) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        ),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Stat(
                label = if (state.game.isComplete) "Final score" else "Scored so far",
                value = "${state.game.bankedScore + if (state.game.hasBonus) 50 else 0}",
            )
            Stat(label = "Turn", value = "${minOf(state.game.turnsPlayed + 1, 15)} / 15")
            if (!state.game.isComplete && expectedFinal != null) {
                Stat(label = "Expected final", value = "%.0f".format(expectedFinal))
            }
        }
    }
}

@Composable
private fun Stat(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text(label, style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun Hint(text: String) {
    Card {
        Text(
            text = text,
            modifier = Modifier.padding(16.dp),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun Loading(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            CircularProgressIndicator()
            Text("Loading solver…", style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun Message(text: String, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(text, Modifier.padding(24.dp), color = MaterialTheme.colorScheme.error)
    }
}
