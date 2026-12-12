package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.PrinceMdUiState
import com.example.ui.PrinceMdViewModel
import com.example.ui.theme.ObsidianBg

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BotConfigScreen(
  uiState: PrinceMdUiState,
  viewModel: PrinceMdViewModel,
  modifier: Modifier = Modifier,
) {
  var showCodeDialog by remember { mutableStateOf(false) }
  var banPhoneInput by remember { mutableStateOf("") }
  val s = uiState.settings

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
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text("settings.js & Access", style = MaterialTheme.typography.headlineSmall)
            Text(
              "Changes automatically update the exported ZIP",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          FilledTonalButton(
            onClick = { showCodeDialog = true },
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .testTag("inspect_code_button"),
          ) {
            Icon(Icons.Default.Code, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("View Code")
          }
        }
      }

      // Core Identity Card
      item {
        Card(
          shape = MaterialTheme.shapes.large,
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Text("Core Identity", style = MaterialTheme.typography.titleLarge)

            OutlinedTextField(
              value = s.botName,
              onValueChange = { v -> viewModel.updateSettings { it.copy(botName = v) } },
              label = { Text("Bot Name") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth().testTag("input_bot_name"),
            )
            OutlinedTextField(
              value = s.brandTagline,
              onValueChange = { v -> viewModel.updateSettings { it.copy(brandTagline = v) } },
              label = { Text("Brand Tagline") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth().testTag("input_tagline"),
            )
            OutlinedTextField(
              value = s.ownerName,
              onValueChange = { v -> viewModel.updateSettings { it.copy(ownerName = v) } },
              label = { Text("Owner Name") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth().testTag("input_owner_name"),
            )
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              OutlinedTextField(
                value = s.botNumber,
                onValueChange = { v -> viewModel.updateSettings { it.copy(botNumber = v) } },
                label = { Text("Bot Number") },
                singleLine = true,
                modifier = Modifier.weight(1f).testTag("input_bot_number"),
              )
              OutlinedTextField(
                value = s.ownerNumber,
                onValueChange = { v -> viewModel.updateSettings { it.copy(ownerNumber = v) } },
                label = { Text("Owner Number") },
                singleLine = true,
                modifier = Modifier.weight(1f).testTag("input_owner_number"),
              )
            }
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              OutlinedTextField(
                value = s.prefix,
                onValueChange = { v -> viewModel.updateSettings { it.copy(prefix = v) } },
                label = { Text("Prefix") },
                singleLine = true,
                modifier = Modifier.weight(0.35f).testTag("input_prefix"),
              )
              OutlinedTextField(
                value = s.defaultCurrency,
                onValueChange = { v -> viewModel.updateSettings { it.copy(defaultCurrency = v) } },
                label = { Text("Currency / Points") },
                singleLine = true,
                modifier = Modifier.weight(0.65f).testTag("input_currency"),
              )
            }
            OutlinedTextField(
              value = s.channelJid,
              onValueChange = { v -> viewModel.updateSettings { it.copy(channelJid = v) } },
              label = { Text("Channel JID (.autochannelreact)") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth().testTag("input_channel_jid"),
            )
            OutlinedTextField(
              value = s.autoChannelReactEmojis,
              onValueChange = { v -> viewModel.updateSettings { it.copy(autoChannelReactEmojis = v) } },
              label = { Text("Channel React Emojis (comma separated)") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth().testTag("input_channel_emojis"),
            )
          }
        }
      }

      // Owner Toggle Matrix
      item {
        Card(
          shape = MaterialTheme.shapes.large,
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
          Column(modifier = Modifier.padding(16.dp)) {
            Text("Mode & Owner Automation", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(8.dp))

            ToggleRow(
              title = "Private Mode (.private)",
              subtitle = "Block unauthorized users silently on all commands",
              checked = s.privateMode,
              testTag = "toggle_private_mode",
              onCheckedChange = { c -> viewModel.updateSettings { it.copy(privateMode = c) } },
            )
            ToggleRow(
              title = "Always Online (.alwaysonline)",
              subtitle = "Keep presence available; auto-disables Always Offline",
              checked = s.alwaysOnline,
              testTag = "toggle_always_online",
              onCheckedChange = { viewModel.toggleAlwaysOnline(it) },
            )
            ToggleRow(
              title = "Always Offline (.alwaysoffline)",
              subtitle = "Hide online status, read & status receipts; auto-disables Always Online",
              checked = s.alwaysOffline,
              testTag = "toggle_always_offline",
              onCheckedChange = { viewModel.toggleAlwaysOffline(it) },
            )
            ToggleRow(
              title = "Auto Crown (.autocrown)",
              subtitle = "Auto-react with 👑 on owner messages",
              checked = s.autoCrown,
              testTag = "toggle_auto_crown",
              onCheckedChange = { c -> viewModel.updateSettings { it.copy(autoCrown = c) } },
            )
            ToggleRow(
              title = "Auto Status (.autostatus)",
              subtitle = "Automatically view status updates",
              checked = s.autoStatus,
              testTag = "toggle_auto_status",
              onCheckedChange = { c -> viewModel.updateSettings { it.copy(autoStatus = c) } },
            )
            ToggleRow(
              title = "Auto Typing (.autotyping)",
              subtitle = "Show composing presence while handling messages",
              checked = s.autoTyping,
              testTag = "toggle_auto_typing",
              onCheckedChange = { c -> viewModel.updateSettings { it.copy(autoTyping = c) } },
            )
            ToggleRow(
              title = "Auto Recording (.autorecording)",
              subtitle = "Show recording presence while handling messages",
              checked = s.autoRecording,
              testTag = "toggle_auto_recording",
              onCheckedChange = { c -> viewModel.updateSettings { it.copy(autoRecording = c) } },
            )
            ToggleRow(
              title = "Auto React (.autoreact)",
              subtitle = "React with curated emojis on incoming chats",
              checked = s.autoReact,
              testTag = "toggle_auto_react",
              onCheckedChange = { c -> viewModel.updateSettings { it.copy(autoReact = c) } },
            )
            ToggleRow(
              title = "Auto Channel React (.autochannelreact)",
              subtitle = "Monitor channelJid and react to new posts",
              checked = s.autoChannelReact,
              testTag = "toggle_auto_channel_react",
              onCheckedChange = { c -> viewModel.updateSettings { it.copy(autoChannelReact = c) } },
            )
            ToggleRow(
              title = "Anti-Delete (.antidelete)",
              subtitle = "Forward deleted messages to owner DM without exposing source",
              checked = s.antiDelete,
              testTag = "toggle_anti_delete",
              onCheckedChange = { c -> viewModel.updateSettings { it.copy(antiDelete = c) } },
            )
            ToggleRow(
              title = "Anti-Delete Status (.antideletestatus)",
              subtitle = "Alert owner DM when status updates are deleted",
              checked = s.antiDeleteStatus,
              testTag = "toggle_anti_delete_status",
              onCheckedChange = { c -> viewModel.updateSettings { it.copy(antiDeleteStatus = c) } },
            )
            ToggleRow(
              title = "Anti-Block (.antiblock)",
              subtitle = "Track blocklist updates cleanly",
              checked = s.antiBlock,
              testTag = "toggle_anti_block",
              onCheckedChange = { c -> viewModel.updateSettings { it.copy(antiBlock = c) } },
              showDivider = false,
            )
          }
        }
      }

      // Ban / Unban Card
      item {
        Card(
          shape = MaterialTheme.shapes.large,
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(Icons.Default.Block, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
              Text("Banned Users (.ban / .unban)", style = MaterialTheme.typography.titleLarge)
            }
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              OutlinedTextField(
                value = banPhoneInput,
                onValueChange = { banPhoneInput = it },
                label = { Text("Phone number (e.g. 0770001111)") },
                singleLine = true,
                modifier = Modifier.weight(1f).testTag("ban_phone_input"),
              )
              Button(
                onClick = {
                  viewModel.banUser(banPhoneInput)
                  banPhoneInput = ""
                },
                modifier = Modifier.minimumInteractiveComponentSize().testTag("ban_user_button"),
              ) {
                Icon(Icons.Default.PersonAdd, contentDescription = "Ban user", modifier = Modifier.size(18.dp))
              }
            }

            if (s.bannedUsers.isEmpty()) {
              Text(
                "No banned users configured.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            } else {
              FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                s.bannedUsers.forEach { phone ->
                  InputChip(
                    selected = true,
                    onClick = { viewModel.unbanUser(phone) },
                    label = { Text(phone) },
                    trailingIcon = {
                      Icon(Icons.Default.Close, contentDescription = "Unban $phone", modifier = Modifier.size(16.dp))
                    },
                  )
                }
              }
            }
          }
        }
      }
    }
  }

  if (showCodeDialog) {
    CodeInspectorDialog(
      uiState = uiState,
      onSelectFile = { viewModel.selectCodeFile(it) },
      onDismiss = { showCodeDialog = false },
    )
  }
}

@Composable
private fun ToggleRow(
  title: String,
  subtitle: String,
  checked: Boolean,
  testTag: String,
  onCheckedChange: (Boolean) -> Unit,
  showDivider: Boolean = true,
) {
  Column {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(vertical = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium)
        Text(
          subtitle,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = Modifier.testTag(testTag),
      )
    }
    if (showDivider) {
      HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CodeInspectorDialog(
  uiState: PrinceMdUiState,
  onSelectFile: (String) -> Unit,
  onDismiss: () -> Unit,
) {
  val files = listOf(
    "settings.js",
    "index.js",
    "src/botEngine.js",
    "src/middleware/accessControl.js",
    "src/commands/owner.js",
    "src/commands/general.js",
    "src/commands/games.js",
    "src/commands/media.js",
    "test/bot.test.js",
    "README.md",
  )

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      modifier = Modifier
        .fillMaxSize()
        .padding(16.dp),
      shape = MaterialTheme.shapes.large,
      color = MaterialTheme.colorScheme.surface,
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
      Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text("Bot Source Explorer", style = MaterialTheme.typography.titleLarge)
          IconButton(onClick = onDismiss) {
            Icon(Icons.Default.Close, contentDescription = "Close source explorer")
          }
        }

        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          files.forEach { path ->
            FilterChip(
              selected = uiState.selectedCodeFile == path,
              onClick = { onSelectFile(path) },
              label = { Text(path.substringAfterLast('/'), style = MaterialTheme.typography.labelSmall) },
            )
          }
        }

        Spacer(Modifier.height(10.dp))

        Surface(
          modifier = Modifier.weight(1f).fillMaxWidth(),
          color = ObsidianBg,
          shape = MaterialTheme.shapes.small,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
          Text(
            text = uiState.codeContent,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier
              .verticalScroll(rememberScrollState())
              .padding(12.dp),
          )
        }
      }
    }
  }
}
