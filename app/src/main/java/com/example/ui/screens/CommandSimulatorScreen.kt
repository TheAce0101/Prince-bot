package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.AssistChip
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.model.SimulatedChatMessage
import com.example.model.SimulatorActor
import com.example.ui.PrinceMdUiState
import com.example.ui.PrinceMdViewModel
import com.example.ui.theme.CrownGold
import com.example.ui.theme.DiamondCyanContainer
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianCard

@Composable
fun CommandSimulatorScreen(
  uiState: PrinceMdUiState,
  viewModel: PrinceMdViewModel,
  modifier: Modifier = Modifier,
) {
  var commandInput by remember { mutableStateOf("") }
  val listState = rememberLazyListState()

  val quickCommands = remember(uiState.settings.prefix) {
    val p = uiState.settings.prefix.ifEmpty { "." }
    listOf(
      "${p}menu",
      "${p}alive",
      "${p}owner",
      "${p}song Diamond Core",
      "${p}video Diamond Core",
      "${p}love Prince | Queen",
      "${p}fortune",
      "${p}spin",
      "${p}private on",
      "${p}private off",
      "${p}alwaysonline on",
      "${p}alwaysoffline on",
      "${p}pair 0782860374",
    )
  }

  LaunchedEffect(uiState.messages.size) {
    if (uiState.messages.isNotEmpty()) {
      listState.animateScrollToItem(uiState.messages.lastIndex)
    }
  }

  Box(
    modifier = modifier.fillMaxSize(),
    contentAlignment = Alignment.TopCenter,
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .widthIn(max = 720.dp),
    ) {
      // Top Simulator Bar (Actor + Mode + Clear)
      Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 10.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                imageVector = if (uiState.settings.privateMode) Icons.Default.Lock else Icons.Default.Public,
                contentDescription = null,
                tint = if (uiState.settings.privateMode) CrownGold else MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
              )
              Text(
                text = if (uiState.settings.privateMode) "Private Mode ON" else "Public Mode",
                style = MaterialTheme.typography.titleMedium,
              )
              Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                shape = RoundedCornerShape(999.dp),
              ) {
                Text(
                  text = "💎 ${uiState.fortuneBalance}",
                  style = MaterialTheme.typography.labelMedium,
                  color = CrownGold,
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                )
              }
            }

            IconButton(
              onClick = { viewModel.clearChat() },
              modifier = Modifier.testTag("clear_simulator_button"),
            ) {
              Icon(Icons.Default.DeleteSweep, contentDescription = "Clear simulated chat")
            }
          }

          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SimulatorActor.entries.forEach { actor ->
              FilterChip(
                selected = uiState.activeActor == actor,
                onClick = { viewModel.setActor(actor) },
                label = { Text(if (actor.isOwner) "Owner (${actor.phone})" else "Guest (${actor.phone})") },
                leadingIcon = {
                  Icon(
                    imageVector = if (actor.isOwner) Icons.Default.Shield else Icons.Default.Person,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                  )
                },
                modifier = Modifier.testTag("actor_${actor.name.lowercase()}"),
              )
            }
          }
        }
      }

      // Chat Feed
      LazyColumn(
        state = listState,
        modifier = Modifier
          .weight(1f)
          .fillMaxWidth()
          .background(ObsidianBg),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        items(uiState.messages, key = { it.id }) { msg ->
          ChatBubble(message = msg)
        }
      }

      // Quick Commands Strip
      LazyRow(
        modifier = Modifier
          .fillMaxWidth()
          .background(MaterialTheme.colorScheme.surface),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        items(quickCommands) { cmd ->
          AssistChip(
            onClick = { viewModel.runSimulatedCommand(cmd) },
            label = { Text(cmd, style = MaterialTheme.typography.labelMedium) },
          )
        }
      }

      // Input Composer
      Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 4.dp,
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          OutlinedTextField(
            value = commandInput,
            onValueChange = { commandInput = it },
            placeholder = { Text("Type command e.g. ${uiState.settings.prefix}menu") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
            keyboardActions = KeyboardActions(
              onSend = {
                viewModel.runSimulatedCommand(commandInput)
                commandInput = ""
              }
            ),
            modifier = Modifier
              .weight(1f)
              .testTag("simulator_input"),
          )

          IconButton(
            onClick = {
              viewModel.runSimulatedCommand(commandInput)
              commandInput = ""
            },
            colors = IconButtonDefaults.filledIconButtonColors(
              containerColor = MaterialTheme.colorScheme.primary,
              contentColor = MaterialTheme.colorScheme.onPrimary,
            ),
            modifier = Modifier
              .size(48.dp)
              .minimumInteractiveComponentSize()
              .testTag("simulator_send_button"),
          ) {
            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Run command")
          }
        }
      }
    }
  }
}

@Composable
private fun ChatBubble(message: SimulatedChatMessage) {
  val alignment = if (message.isFromBot) Alignment.CenterStart else Alignment.CenterEnd
  val bubbleColor = if (message.isFromBot) ObsidianCard else DiamondCyanContainer

  Box(
    modifier = Modifier.fillMaxWidth(),
    contentAlignment = alignment,
  ) {
    Column(
      horizontalAlignment = if (message.isFromBot) Alignment.Start else Alignment.End,
    ) {
      Surface(
        color = bubbleColor,
        shape = RoundedCornerShape(
          topStart = 16.dp,
          topEnd = 16.dp,
          bottomStart = if (message.isFromBot) 4.dp else 16.dp,
          bottomEnd = if (message.isFromBot) 16.dp else 4.dp,
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
        modifier = Modifier.widthIn(max = 320.dp),
      ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            text = message.senderLabel,
            style = MaterialTheme.typography.labelSmall,
            color = if (message.isFromBot) MaterialTheme.colorScheme.primary else CrownGold,
          )

          if (message.imageModel != null) {
            AsyncImage(
              model = message.imageModel,
              contentDescription = "Command image attachment",
              contentScale = ContentScale.Crop,
              modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 200.dp)
                .clip(RoundedCornerShape(10.dp)),
            )
          }

          Text(
            text = message.text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onBackground,
          )

          if (message.isEdited) {
            Text(
              text = "edited live",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }

      if (message.reaction != null) {
        Surface(
          color = MaterialTheme.colorScheme.surfaceContainerHigh,
          shape = CircleShape,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
          modifier = Modifier.padding(top = 2.dp, start = 8.dp),
        ) {
          Text(
            text = message.reaction,
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
          )
        }
      }
    }
  }
}
