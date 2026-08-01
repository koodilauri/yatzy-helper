package com.example.yatzy_kone.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/**
 * The five dice on the table plus the 1–6 keypad used to enter them.
 * Tapping a die clears it; the keypad always fills the first empty slot.
 */
@Composable
fun DiceInput(
    dice: List<Int?>,
    throwNumber: Int,
    onEnterDie: (Int) -> Unit,
    onClearDie: (Int) -> Unit,
    onClearAll: () -> Unit,
    onThrowSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(modifier = modifier.fillMaxWidth()) {
        Column(
            Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Throw", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (n in 1..3) {
                        FilterChip(
                            selected = throwNumber == n,
                            onClick = { onThrowSelected(n) },
                            label = { Text("$n") },
                        )
                    }
                }
                TextButton(onClick = onClearAll) { Text("Clear") }
            }

            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            ) {
                dice.forEachIndexed { slot, value ->
                    Die(
                        value = value,
                        size = 54.dp,
                        highlighted = value == null && dice.take(slot).all { it != null },
                        onClick = { onClearDie(slot) },
                    )
                }
            }

            Text(
                text = "Tap a number to add a die, tap a die to clear it",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
            ) {
                for (face in 1..6) {
                    Die(
                        value = face,
                        size = 44.dp,
                        faceColor = MaterialTheme.colorScheme.primaryContainer,
                        pipColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        onClick = { onEnterDie(face) },
                    )
                }
            }
        }
    }
}
