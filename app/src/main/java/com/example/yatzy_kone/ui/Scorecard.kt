package com.example.yatzy_kone.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.yatzy.solver.Category
import com.example.yatzy.solver.GameState
import com.example.yatzy.solver.UPPER_BONUS
import com.example.yatzy.solver.UPPER_BONUS_THRESHOLD

/** The 15 boxes, the bonus progress and the running total. */
@Composable
fun Scorecard(
    game: GameState,
    scores: Map<Category, Int>,
    modifier: Modifier = Modifier,
) {
    Card(modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                "Scorecard",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )

            Category.ALL.take(6).forEach { ScoreRow(it, scores[it]) }

            HorizontalDivider(Modifier.padding(vertical = 4.dp))
            BonusRow(game)
            HorizontalDivider(Modifier.padding(vertical = 4.dp))

            Category.ALL.drop(6).forEach { ScoreRow(it, scores[it]) }

            HorizontalDivider(Modifier.padding(vertical = 4.dp))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("Total", fontWeight = FontWeight.Bold)
                Text(
                    text = "${game.bankedScore + if (game.hasBonus) UPPER_BONUS else 0}",
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
private fun ScoreRow(category: Category, score: Int?) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = category.displayName,
            style = MaterialTheme.typography.bodyMedium,
            color = if (score == null) MaterialTheme.colorScheme.onSurfaceVariant
            else MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = score?.toString() ?: "–",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (score != null) FontWeight.SemiBold else FontWeight.Normal,
            color = if (score == null) MaterialTheme.colorScheme.outline
            else MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun BonusRow(game: GameState) {
    val upper = game.upperScore
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = if (game.hasBonus) "Bonus secured" else "Upper section",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = if (game.hasBonus) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = if (game.hasBonus) "+$UPPER_BONUS" else "$upper / $UPPER_BONUS_THRESHOLD",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = if (game.hasBonus) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurface,
            )
        }
        LinearProgressIndicator(
            progress = { (upper.toFloat() / UPPER_BONUS_THRESHOLD).coerceIn(0f, 1f) },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
