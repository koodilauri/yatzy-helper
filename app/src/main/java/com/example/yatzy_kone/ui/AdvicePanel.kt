package com.example.yatzy_kone.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.yatzy.solver.Category
import com.example.yatzy.solver.KeepOption
import com.example.yatzy.solver.TurnAdvice

private fun ev(value: Float) = "%.1f".format(value)

/**
 * The recommendation for the dice currently on the table: what to hold when rerolls
 * remain, and which box to write them into.
 */
@Composable
fun AdvicePanel(
    advice: TurnAdvice,
    onNextThrow: () -> Unit,
    onScore: (Category, Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (advice.rerollsRemaining > 0) {
            KeepAdvice(advice, onNextThrow)
        }
        ScoreAdvice(advice, onScore)
    }
}

@Composable
private fun KeepAdvice(advice: TurnAdvice, onNextThrow: () -> Unit) {
    val best = advice.bestKeep ?: return
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = headline(best),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            if (best.keptDice.isNotEmpty()) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    best.keptDice.forEach { Die(value = it, size = 42.dp) }
                }
            }
            Text(
                text = "Expected final score ${ev(best.expectedFinalScore)}",
                style = MaterialTheme.typography.bodyMedium,
            )

            val alternatives = advice.keepOptions.drop(1).take(3)
            if (alternatives.isNotEmpty()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.2f))
                Text("Next best", style = MaterialTheme.typography.labelMedium)
                alternatives.forEach { option ->
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            if (option.keptDice.isEmpty()) {
                                Text("reroll all", style = MaterialTheme.typography.bodySmall)
                            } else {
                                option.keptDice.forEach { Die(value = it, size = 22.dp) }
                            }
                        }
                        Text(
                            text = "%.1f".format(option.expectedFinalScore - best.expectedFinalScore),
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }

            if (advice.rerollsRemaining > 0) {
                Button(onClick = onNextThrow, modifier = Modifier.fillMaxWidth()) {
                    Text("Next throw")
                }
            }
        }
    }
}

private fun headline(keep: KeepOption): String = when (keep.keptDice.size) {
    0 -> "Reroll all five dice"
    5 -> "Stop rerolling and keep all five"
    else -> "Keep these, reroll ${keep.rerollCount}"
}

@Composable
private fun ScoreAdvice(advice: TurnAdvice, onScore: (Category, Int) -> Unit) {
    val best = advice.bestScore ?: return
    val isFinalThrow = advice.rerollsRemaining == 0
    Card {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = if (isFinalThrow) "Write it down" else "If you stop now",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = "Tap a row to score it",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            advice.scoreOptions.take(if (isFinalThrow) 6 else 3).forEach { option ->
                val isBest = option === best
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            if (isBest) MaterialTheme.colorScheme.tertiaryContainer
                            else MaterialTheme.colorScheme.surfaceContainerHighest
                        )
                        .clickable { onScore(option.category, option.score) }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text = option.category.displayName,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = if (isBest) FontWeight.Bold else FontWeight.Normal,
                        )
                        if (option.isSacrifice) {
                            Text(
                                text = "sacrifice",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "${option.score}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "→ ${ev(option.expectedFinalScore)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}
