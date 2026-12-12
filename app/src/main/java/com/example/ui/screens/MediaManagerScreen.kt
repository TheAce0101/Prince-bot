package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.model.MediaCommandKey
import com.example.model.MediaSlotState
import com.example.ui.PrinceMdUiState
import com.example.ui.PrinceMdViewModel
import com.example.ui.theme.CrownGold
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldOnline
import com.example.ui.theme.ObsidianBg

@Composable
fun MediaManagerScreen(
  uiState: PrinceMdUiState,
  viewModel: PrinceMdViewModel,
  modifier: Modifier = Modifier,
) {
  var pendingSlot by remember { mutableStateOf<MediaCommandKey?>(null) }

  val photoPicker = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia(),
    onResult = { uri ->
      val target = pendingSlot
      if (target != null && uri != null) {
        viewModel.assignMediaSlot(target, uri)
      }
      pendingSlot = null
    },
  )

  Box(
    modifier = modifier.fillMaxSize(),
    contentAlignment = Alignment.TopCenter,
  ) {
    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .widthIn(max = 720.dp),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      item {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text("Command Media Isolation", style = MaterialTheme.typography.headlineSmall)
          Text(
            "Each command uses only its exact assigned file in media/. Missing slots fall back cleanly to text-only and never cross-use another command's image.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      items(uiState.mediaSlots, key = { it.key.name }) { slot ->
        MediaSlotCard(
          slot = slot,
          onPickImage = {
            pendingSlot = slot.key
            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
          },
          onUseTextFallback = { viewModel.clearMediaSlot(slot.key) },
          onRestoreOriginal = { viewModel.restoreMediaSlot(slot.key) },
        )
      }
    }
  }
}

@Composable
private fun MediaSlotCard(
  slot: MediaSlotState,
  onPickImage: () -> Unit,
  onUseTextFallback: () -> Unit,
  onRestoreOriginal: () -> Unit,
) {
  val key = slot.key

  Card(
    shape = MaterialTheme.shapes.large,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "${key.command}  →  ${key.filename}",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
          )
          Text(
            text = key.description,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }

        Surface(
          color = if (slot.hasAssignedImage) EmeraldContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
          shape = RoundedCornerShape(999.dp),
        ) {
          Text(
            text = if (slot.hasAssignedImage) "IMAGE ACTIVE" else "TEXT FALLBACK",
            style = MaterialTheme.typography.labelSmall,
            color = if (slot.hasAssignedImage) EmeraldOnline else CrownGold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
          )
        }
      }

      if (slot.displayModel != null) {
        AsyncImage(
          model = slot.displayModel,
          contentDescription = "Assigned image for ${key.command}",
          contentScale = ContentScale.Crop,
          modifier = Modifier
            .fillMaxWidth()
            .height(190.dp)
            .clip(MaterialTheme.shapes.medium),
        )
      } else {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .height(104.dp)
            .clip(MaterialTheme.shapes.medium)
            .background(ObsidianBg),
          contentAlignment = Alignment.Center,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = Icons.Default.TextFields,
              contentDescription = "Text fallback active",
              tint = CrownGold,
            )
            Text(
              text = "No image at ${key.filename} — sends text fallback",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        FilledTonalButton(
          onClick = onPickImage,
          modifier = Modifier
            .weight(1f)
            .minimumInteractiveComponentSize()
            .testTag("pick_media_${key.name.lowercase()}"),
        ) {
          Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text(if (slot.hasAssignedImage) "Change Photo" else "Assign Photo")
        }

        if (slot.customUri != null && key.defaultAssetPath != null) {
          OutlinedButton(
            onClick = onRestoreOriginal,
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .testTag("restore_media_${key.name.lowercase()}"),
          ) {
            Icon(Icons.Default.Restore, contentDescription = "Restore original", modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(4.dp))
            Text("Original")
          }
        } else if (slot.hasAssignedImage) {
          OutlinedButton(
            onClick = onUseTextFallback,
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .testTag("clear_media_${key.name.lowercase()}"),
          ) {
            Icon(Icons.Default.Image, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(4.dp))
            Text("Fallback")
          }
        } else if (slot.clearedDefault && key.defaultAssetPath != null) {
          OutlinedButton(
            onClick = onRestoreOriginal,
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .testTag("restore_media_${key.name.lowercase()}"),
          ) {
            Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(4.dp))
            Text("Restore")
          }
        }
      }
    }
  }
}
