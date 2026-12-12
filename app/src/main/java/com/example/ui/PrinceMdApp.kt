package com.example.ui

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.Chat
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.screens.BotConfigScreen
import com.example.ui.screens.CommandSimulatorScreen
import com.example.ui.screens.MediaManagerScreen
import com.example.ui.screens.StudioDashboardScreen

enum class StudioDestination(
  val label: String,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
) {
  STUDIO("Studio", Icons.Filled.Dashboard, Icons.Outlined.Dashboard),
  CONFIG("Settings", Icons.Filled.Tune, Icons.Outlined.Tune),
  MEDIA("Media", Icons.Filled.PhotoLibrary, Icons.Outlined.PhotoLibrary),
  SIMULATOR("Test Chat", Icons.Filled.Chat, Icons.Outlined.Chat),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrinceMdApp(viewModel: PrinceMdViewModel = viewModel()) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val context = LocalContext.current
  val snackbarHostState = remember { SnackbarHostState() }
  var currentTab by rememberSaveable { mutableStateOf(StudioDestination.STUDIO) }

  if (currentTab != StudioDestination.STUDIO) {
    BackHandler { currentTab = StudioDestination.STUDIO }
  }

  val saveZipLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.CreateDocument("application/zip"),
    onResult = { uri ->
      if (uri != null) {
        viewModel.exportZipToUri(uri)
      }
    },
  )

  LaunchedEffect(uiState.statusBanner) {
    val msg = uiState.statusBanner
    if (msg != null) {
      snackbarHostState.showSnackbar(msg)
      viewModel.clearStatusBanner()
    }
  }

  val launchSaveZip: () -> Unit = {
    saveZipLauncher.launch("prince-md-bot.zip")
  }

  val launchShareZip: () -> Unit = {
    viewModel.prepareShareZip { file ->
      val authority = "${context.packageName}.fileprovider"
      val uri = FileProvider.getUriForFile(context, authority, file)
      val shareIntent = Intent(Intent.ACTION_SEND).apply {
        type = "application/zip"
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_SUBJECT, "PRINCE-MD WhatsApp Bot ZIP")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
      }
      context.startActivity(Intent.createChooser(shareIntent, "Share PRINCE-MD Bot ZIP"))
    }
  }

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val useRail = maxWidth >= 600.dp

    Scaffold(
      contentWindowInsets = WindowInsets.safeDrawing,
      snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
      topBar = {
        TopAppBar(
          title = {
            Text(
              text = "${uiState.settings.botName} Studio",
              style = MaterialTheme.typography.titleLarge,
            )
          },
          colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.surface,
          ),
        )
      },
      bottomBar = {
        if (!useRail) {
          NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
            StudioDestination.entries.forEach { dest ->
              val selected = currentTab == dest
              NavigationBarItem(
                selected = selected,
                onClick = { currentTab = dest },
                icon = {
                  Icon(
                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                    contentDescription = dest.label,
                  )
                },
                label = { Text(dest.label) },
                modifier = Modifier.testTag("nav_${dest.name.lowercase()}"),
              )
            }
          }
        }
      },
    ) { innerPadding ->
      Row(
        modifier = Modifier
          .fillMaxSize()
          .padding(innerPadding),
      ) {
        if (useRail) {
          NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
            StudioDestination.entries.forEach { dest ->
              val selected = currentTab == dest
              NavigationRailItem(
                selected = selected,
                onClick = { currentTab = dest },
                icon = {
                  Icon(
                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                    contentDescription = dest.label,
                  )
                },
                label = { Text(dest.label) },
                modifier = Modifier.testTag("nav_${dest.name.lowercase()}"),
              )
            }
          }
        }

        when (currentTab) {
          StudioDestination.STUDIO -> StudioDashboardScreen(
            uiState = uiState,
            onSaveZip = launchSaveZip,
            onShareZip = launchShareZip,
            onCopiedOneLiner = { viewModel.showBanner(it) },
            onNavigateToSimulator = { currentTab = StudioDestination.SIMULATOR },
            modifier = Modifier.weight(1f),
          )

          StudioDestination.CONFIG -> BotConfigScreen(
            uiState = uiState,
            viewModel = viewModel,
            modifier = Modifier.weight(1f),
          )

          StudioDestination.MEDIA -> MediaManagerScreen(
            uiState = uiState,
            viewModel = viewModel,
            modifier = Modifier.weight(1f),
          )

          StudioDestination.SIMULATOR -> CommandSimulatorScreen(
            uiState = uiState,
            viewModel = viewModel,
            modifier = Modifier.weight(1f),
          )
        }
      }
    }
  }
}
