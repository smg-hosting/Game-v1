package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.*
import com.example.data.repository.GameCatalogs
import com.example.ui.GameUiState
import com.example.ui.components.*
import com.example.ui.theme.*

@Composable
fun JobsScreen(
  state: GameUiState,
  onBack: () -> Unit,
  onOpenShop: () -> Unit,
  onAcceptJob: (JobContract, Boolean) -> Unit,
  onCancelActiveJob: () -> Unit,
) {
  var selectedCategory by remember { mutableStateOf(JobCategory.AVAILABLE) }

  Column(modifier = Modifier.fillMaxSize().safeDrawingPadding().padding(bottom = 8.dp)) {
    PageTopHeader(
      title = "Delivery Jobs",
      icon = Icons.Filled.ReceiptLong,
      cashBalance = state.profile.cashBalance,
      gemBalance = state.profile.gemBalance,
      onBack = onBack,
      onOpenShop = onOpenShop,
    )

    Row(
      modifier = Modifier
        .weight(1f)
        .fillMaxWidth()
        .padding(horizontal = 12.dp),
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      // Left Sidebar Tabs
      Column(modifier = Modifier.width(175.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        JobCategory.entries.forEach { cat ->
          LeftCategoryPill(
            label = cat.label,
            icon = when (cat) {
              JobCategory.AVAILABLE -> Icons.Filled.Work
              JobCategory.DAILY -> Icons.Filled.Today
              JobCategory.SPECIAL -> Icons.Filled.Star
              JobCategory.COMPLETED -> Icons.Filled.CheckCircle
              JobCategory.CANCELLED -> Icons.Filled.Cancel
            },
            selected = selectedCategory == cat,
            onClick = { selectedCategory = cat },
            testTag = "jobs_tab_${cat.name}",
          )
        }
      }

      // Main Job Cards List
      GlassPanel(modifier = Modifier.weight(1f).fillMaxHeight()) {
        Column(modifier = Modifier.fillMaxSize().padding(12.dp)) {
          if (state.activeJob != null) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFF123026))
                .border(1.dp, EmeraldStart, RoundedCornerShape(10.dp))
                .padding(horizontal = 12.dp, vertical = 8.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                "Active Contract: ${state.activeJob.title} (${state.activeJob.pickupName} → ${state.activeJob.dropName})",
                style = MaterialTheme.typography.labelLarge,
                color = EmeraldStart,
                modifier = Modifier.weight(1f),
              )
              TextButton(onClick = onCancelActiveJob) {
                Text("Cancel", color = CrimsonRed)
              }
            }
            Spacer(modifier = Modifier.height(8.dp))
          }

          if (selectedCategory == JobCategory.COMPLETED || selectedCategory == JobCategory.CANCELLED) {
            val targetStatus = if (selectedCategory == JobCategory.COMPLETED) "COMPLETED" else "CANCELLED"
            val logs = state.jobLogs.filter { it.status == targetStatus }
            if (logs.isEmpty()) {
              Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("No ${selectedCategory.label.lowercase()} deliveries recorded yet.", color = TextSecondary)
              }
            } else {
              LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(logs) { log ->
                  Row(
                    modifier = Modifier
                      .fillMaxWidth()
                      .clip(RoundedCornerShape(10.dp))
                      .background(NavyCard)
                      .border(1.dp, PanelBorder, RoundedCornerShape(10.dp))
                      .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Column {
                      Text(log.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                      Text("${log.packageType} • ${log.elapsedSeconds}s • ${log.distanceMeters}m", color = TextSecondary, style = MaterialTheme.typography.bodyMedium)
                    }
                    Text(
                      text = if (log.rewardCash > 0) "+${formatTk(log.rewardCash)}" else log.status,
                      style = MaterialTheme.typography.titleMedium,
                      color = if (log.rewardCash > 0) GoldStart else CrimsonRed,
                    )
                  }
                }
              }
            }
          } else {
            val filteredJobs = GameCatalogs.jobs.filter {
              selectedCategory == JobCategory.AVAILABLE || it.category == selectedCategory
            }
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
              items(filteredJobs) { job ->
                val isCurrent = state.activeJob?.id == job.id
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(NavyCard)
                    .border(1.dp, if (isCurrent) EmeraldStart else PanelBorder, RoundedCornerShape(12.dp))
                    .padding(12.dp),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                      Text(job.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                      Box(
                        modifier = Modifier
                          .clip(RoundedCornerShape(6.dp))
                          .background(Color(0xFF1E3A5F))
                          .padding(horizontal = 6.dp, vertical = 2.dp),
                      ) {
                        Text(job.packageType.label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = CyanGlow)
                      }
                      Box(
                        modifier = Modifier
                          .clip(RoundedCornerShape(6.dp))
                          .background(Color(0xFF3B1D5E))
                          .padding(horizontal = 6.dp, vertical = 2.dp),
                      ) {
                        Text(job.difficulty.label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = GoldStart)
                      }
                    }
                    Text("Pickup: ${job.pickupName}  →  Drop: ${job.dropName}", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                    Text(
                      "Area: ${job.areaName} • Est. ${job.estimatedDistanceKm} km • Time Limit: ${job.timeLimitSeconds / 60}m ${job.timeLimitSeconds % 60}s",
                      style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                      color = TextSecondary,
                    )
                  }

                  Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("${formatTk(job.baseRewardCash)} + ${job.rewardXp} XP", style = MaterialTheme.typography.titleMedium, color = GoldStart)
                    EmeraldButton(
                      text = if (isCurrent) "Start Now" else "Accept Job",
                      icon = Icons.Filled.PlayArrow,
                      onClick = { onAcceptJob(job, true) },
                      testTag = "accept_job_${job.id}",
                    )
                  }
                }
              }
            }
          }
        }
      }
    }
  }
}
