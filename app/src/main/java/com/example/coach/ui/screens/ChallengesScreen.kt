package com.example.coach.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.coach.domain.Challenge
import com.example.coach.domain.ChallengeEngine
import com.example.coach.ui.CoachViewModel

@Composable
fun ChallengesScreen(vm: CoachViewModel, onBack: () -> Unit) {
    val profile by vm.profile.collectAsStateWithLifecycle()
    val logs by vm.logs.collectAsStateWithLifecycle()
    val waterLogs by vm.allWaterLogs.collectAsStateWithLifecycle()
    val foodEntries by vm.allFoodEntries.collectAsStateWithLifecycle()
    val weights by vm.weights.collectAsStateWithLifecycle()

    val p = profile ?: return

    val challenges = remember(p, logs, waterLogs, foodEntries, weights) {
        ChallengeEngine.getChallenges(p, logs, waterLogs, foodEntries, weights)
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.Default.ArrowBack, contentDescription = "Назад")
            }
            Text(
                "Челленджи",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
        }

        Text(
            "Недельные вызовы. Прогресс сбрасывается каждый понедельник.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        challenges.forEach { challenge ->
            ChallengeCard(challenge)
        }

        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun ChallengeCard(challenge: Challenge) {
    Card(
        Modifier.fillMaxWidth(),
        colors = if (challenge.isCompleted) {
            CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer
            )
        } else CardDefaults.cardColors()
    ) {
        Column(
            Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(challenge.icon, style = MaterialTheme.typography.headlineSmall)
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f)) {
                    Text(challenge.title, fontWeight = FontWeight.Medium)
                    Text(
                        challenge.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    "${challenge.current} / ${challenge.target} ${challenge.unit}",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium
                )
                if (challenge.isCompleted) {
                    Text(
                        "✅ Выполнено",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            LinearProgressIndicator(
                progress = { challenge.progress },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
