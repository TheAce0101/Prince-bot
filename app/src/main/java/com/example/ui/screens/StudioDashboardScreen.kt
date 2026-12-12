package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.model.PrinceMdCatalog
import com.example.ui.PrinceMdUiState
import com.example.ui.theme.CrownGold
import com.example.ui.theme.CrimsonRuby
import com.example.ui.theme.DiamondCyan
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldOnline
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianElevated

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StudioDashboardScreen(
  uiState: PrinceMdUiState,
  onSaveZip: () -> Unit,
  onShareZip: () -> Unit,
  onCopiedOneLiner: (String) -> Unit,
  onNavigateToSimulator: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val clipboardManager = LocalClipboardManager.current
  var selectedTerminalTab by remember { mutableIntStateOf(0) }
  val oneLiner =
    if (selectedTerminalTab == 0) PrinceMdCatalog.ONE_LINER_LINUX else PrinceMdCatalog.ONE_LINER_TERMUX

  Box(
    modifier = modifier.fillMaxSize(),
    contentAlignment = Alignment.TopCenter,
  ) {
    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .widthIn(max = 720.dp),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      // Hero Identity Card
      item {
        Card(
          shape = MaterialTheme.shapes.large,
          colors = CardDefaults.cardColors(containerColor = ObsidianCard),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .background(
                Brush.linearGradient(
                  colors = listOf(
                    ObsidianElevated,
                    ObsidianCard,
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                  )
                )
              )
              .padding(20.dp)
          ) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
              ) {
                Box(modifier = Modifier.size(68.dp)) {
                  AsyncImage(
                    model = "file:///android_asset/media/song.jpg",
                    contentDescription = "Prince Tapfuma Diamond Tech Core Badge",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                      .size(64.dp)
                      .clip(CircleShape)
                      .border(2.dp, CrimsonRuby, CircleShape),
                  )
                  AsyncImage(
                    model = "file:///android_asset/media/owner.jpg",
                    contentDescription = "Owner Portrait",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                      .size(28.dp)
                      .align(Alignment.BottomEnd)
                      .clip(CircleShape)
                      .border(2.dp, DiamondCyan, CircleShape),
                  )
                }

                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = uiState.settings.botName,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                  )
                  Text(
                    text = "${uiState.settings.brandTagline} • ${uiState.settings.ownerName}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                  )
                  Spacer(modifier = Modifier.height(6.dp))
                  Surface(
                    color = EmeraldContainer,
                    shape = RoundedCornerShape(999.dp),
                  ) {
                    Row(
                      modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                      Icon(
                        imageVector = Icons.Default.Verified,
                        contentDescription = "Node tests verified",
                        tint = EmeraldOnline,
                        modifier = Modifier.size(14.dp),
                      )
                      Text(
                        text = "Node.js & Baileys • 8/8 Tests Verified",
                        style = MaterialTheme.typography.labelSmall,
                        color = EmeraldOnline,
                      )
                    }
                  }
                }
              }

              FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                InfoChip(label = "Prefix: ${uiState.settings.prefix}")
                InfoChip(label = "Bot: ${uiState.settings.botNumber}")
                InfoChip(label = "Owner: ${uiState.settings.ownerNumber}")
                AssistChip(
                  onClick = onNavigateToSimulator,
                  label = {
                    Text(
                      if (uiState.settings.privateMode) "Mode: Private" else "Mode: Public",
                      style = MaterialTheme.typography.labelMedium,
                    )
                  },
                  leadingIcon = {
                    Icon(
                      imageVector = if (uiState.settings.privateMode) Icons.Default.Lock else Icons.Default.Public,
                      contentDescription = null,
                      modifier = Modifier.size(16.dp),
                    )
                  },
                  colors = AssistChipDefaults.assistChipColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                  ),
                )
              }
            }
          }
        }
      }

      // Download & Share Full ZIP Card
      item {
        Card(
          shape = MaterialTheme.shapes.large,
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
          Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = CircleShape,
              ) {
                Icon(
                  imageVector = Icons.Default.FolderZip,
                  contentDescription = "Downloadable ZIP package",
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.padding(10.dp),
                )
              }
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = "Downloadable Bot ZIP",
                  style = MaterialTheme.typography.titleLarge,
                )
                Text(
                  text = "${uiState.zipSummary.fileCount} files • Includes your settings.js, tests & attached media",
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Button(
                onClick = onSaveZip,
                enabled = !uiState.isExporting,
                modifier = Modifier
                  .weight(1f)
                  .minimumInteractiveComponentSize()
                  .testTag("save_zip_button"),
                colors = ButtonDefaults.buttonColors(
                  containerColor = MaterialTheme.colorScheme.primary,
                  contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
              ) {
                Icon(
                  imageVector = Icons.Default.Download,
                  contentDescription = null,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(if (uiState.isExporting) "Packaging..." else "Save ZIP")
              }

              FilledTonalButton(
                onClick = onShareZip,
                enabled = !uiState.isExporting,
                modifier = Modifier
                  .weight(1f)
                  .minimumInteractiveComponentSize()
                  .testTag("share_zip_button"),
              ) {
                Icon(
                  imageVector = Icons.Default.Share,
                  contentDescription = null,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Share ZIP")
              }
            }
          }
        }
      }

      // One-Liner Install Card
      item {
        Card(
          shape = MaterialTheme.shapes.large,
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
          Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                imageVector = Icons.Default.Terminal,
                contentDescription = "One-liner terminal install",
                tint = CrownGold,
              )
              Text(
                text = "Exact One-Liner Install",
                style = MaterialTheme.typography.titleLarge,
              )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              FilterChip(
                selected = selectedTerminalTab == 0,
                onClick = { selectedTerminalTab = 0 },
                label = { Text("Linux / VPS / macOS") },
                modifier = Modifier.testTag("oneliner_linux_chip"),
              )
              FilterChip(
                selected = selectedTerminalTab == 1,
                onClick = { selectedTerminalTab = 1 },
                label = { Text("Android Termux") },
                modifier = Modifier.testTag("oneliner_termux_chip"),
              )
            }

            Surface(
              color = ObsidianBg,
              shape = MaterialTheme.shapes.small,
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            ) {
              Text(
                text = oneLiner,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(14.dp),
              )
            }

            FilledTonalButton(
              onClick = {
                clipboardManager.setText(AnnotatedString(oneLiner))
                onCopiedOneLiner("Copied one-liner to clipboard!")
              },
              modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .testTag("copy_oneliner_button"),
            ) {
              Icon(
                imageVector = Icons.Default.ContentCopy,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text("Copy One-Liner")
            }
          }
        }
      }

      // Command Reference Header
      item {
        Text(
          text = "Implemented Commands (${PrinceMdCatalog.allCommands.size})",
          style = MaterialTheme.typography.titleLarge,
          modifier = Modifier.padding(top = 4.dp),
        )
      }

      items(PrinceMdCatalog.allCommands, key = { it.name }) { cmd ->
        Card(
          shape = MaterialTheme.shapes.medium,
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Icon(
              imageVector = Icons.Default.CheckCircle,
              contentDescription = null,
              tint = if (cmd.ownerOnly) CrownGold else EmeraldOnline,
              modifier = Modifier.size(18.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Text(
                  text = cmd.usage,
                  style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                  color = MaterialTheme.colorScheme.primary,
                )
                Surface(
                  color = MaterialTheme.colorScheme.surfaceContainerHigh,
                  shape = RoundedCornerShape(6.dp),
                ) {
                  Text(
                    text = if (cmd.ownerOnly) "OWNER" else cmd.category.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (cmd.ownerOnly) CrownGold else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                  )
                }
              }
              Spacer(modifier = Modifier.height(2.dp))
              Text(
                text = cmd.description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
          HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
        }
      }
    }
  }
}

@Composable
private fun InfoChip(label: String) {
  Surface(
    color = MaterialTheme.colorScheme.surfaceContainerHigh,
    shape = RoundedCornerShape(8.dp),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelMedium,
      color = MaterialTheme.colorScheme.onSurface,
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
    )
  }
}
