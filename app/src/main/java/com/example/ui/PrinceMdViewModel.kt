package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.BotPackageRepository
import com.example.model.BotSettingsState
import com.example.model.MediaCommandKey
import com.example.model.MediaSlotState
import com.example.model.PrinceMdCatalog
import com.example.model.SimulatedChatMessage
import com.example.model.SimulatorActor
import com.example.model.ZipFileSummary
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import kotlin.random.Random

data class PrinceMdUiState(
  val settings: BotSettingsState = BotSettingsState(),
  val mediaSlots: List<MediaSlotState> = MediaCommandKey.entries.map { MediaSlotState(it) },
  val zipSummary: ZipFileSummary = ZipFileSummary(),
  val activeActor: SimulatorActor = SimulatorActor.OWNER,
  val messages: List<SimulatedChatMessage> = emptyList(),
  val fortuneBalance: Int = 100,
  val fortuneSpins: Int = 0,
  val selectedCodeFile: String = "settings.js",
  val codeContent: String = "",
  val statusBanner: String? = null,
  val isExporting: Boolean = false,
)

class PrinceMdViewModel(application: Application) : AndroidViewModel(application) {
  private val repository = BotPackageRepository(application.applicationContext)
  private val startedAtMs = System.currentTimeMillis()

  private val _uiState = MutableStateFlow(PrinceMdUiState())
  val uiState: StateFlow<PrinceMdUiState> = _uiState.asStateFlow()

  private var messageSeq = 1

  init {
    viewModelScope.launch {
      combine(
        repository.settingsFlow,
        repository.mediaSlotsFlow,
        repository.fortuneStatsFlow,
      ) { settings, mediaSlots, fortune ->
        Triple(settings, mediaSlots, fortune)
      }.collect { (settings, mediaSlots, fortune) ->
        _uiState.update { current ->
          current.copy(
            settings = settings,
            mediaSlots = mediaSlots,
            fortuneBalance = fortune.first,
            fortuneSpins = fortune.second,
          )
        }
      }
    }

    viewModelScope.launch {
      val summary = repository.readBundledZipSummary()
      val initialCode = repository.readBundledFileContent("settings.js", _uiState.value.settings)
      _uiState.update {
        it.copy(
          zipSummary = summary,
          codeContent = initialCode,
          messages = listOf(
            SimulatedChatMessage(
              id = nextId(),
              senderLabel = "PRINCE-MD",
              isFromBot = true,
              text = "💎 *PRINCE-MD Simulator Ready*\nTap any command chip below or type `${it.settings.prefix}menu` to test commands, media slots, `.private` mode, `.love` live edits, and `.fortune`!",
            )
          ),
        )
      }
    }
  }

  private fun nextId(): String = "sim_${messageSeq++}"

  fun clearStatusBanner() {
    _uiState.update { it.copy(statusBanner = null) }
  }

  fun showBanner(message: String) {
    _uiState.update { it.copy(statusBanner = message) }
  }

  fun setActor(actor: SimulatorActor) {
    _uiState.update { it.copy(activeActor = actor) }
  }

  fun updateSettings(transform: (BotSettingsState) -> BotSettingsState) {
    val updated = transform(_uiState.value.settings)
    _uiState.update { it.copy(settings = updated) }
    viewModelScope.launch {
      repository.saveSettings(updated)
      if (_uiState.value.selectedCodeFile == "settings.js") {
        _uiState.update {
          it.copy(codeContent = repository.generateSettingsJs(updated))
        }
      }
    }
  }

  fun toggleAlwaysOnline(enabled: Boolean) {
    updateSettings {
      it.copy(
        alwaysOnline = enabled,
        alwaysOffline = if (enabled) false else it.alwaysOffline,
      )
    }
  }

  fun toggleAlwaysOffline(enabled: Boolean) {
    updateSettings {
      it.copy(
        alwaysOffline = enabled,
        alwaysOnline = if (enabled) false else it.alwaysOnline,
      )
    }
  }

  fun banUser(rawPhone: String) {
    val clean = rawPhone.trim()
    if (clean.isEmpty()) return
    updateSettings { state ->
      if (state.bannedUsers.contains(clean)) state
      else state.copy(bannedUsers = state.bannedUsers + clean)
    }
  }

  fun unbanUser(rawPhone: String) {
    updateSettings { state ->
      state.copy(bannedUsers = state.bannedUsers.filterNot { it == rawPhone })
    }
  }

  fun assignMediaSlot(key: MediaCommandKey, uri: Uri?) {
    viewModelScope.launch {
      repository.updateMediaSlot(key, uri?.toString(), clearDefault = false)
      showBanner("Assigned ${key.filename} for ${key.command}")
    }
  }

  fun clearMediaSlot(key: MediaCommandKey) {
    viewModelScope.launch {
      repository.updateMediaSlot(key, null, clearDefault = true)
      showBanner("${key.command} switched to text-only fallback")
    }
  }

  fun restoreMediaSlot(key: MediaCommandKey) {
    viewModelScope.launch {
      repository.updateMediaSlot(key, null, clearDefault = false)
      showBanner("Restored original attached image for ${key.command}")
    }
  }

  fun selectCodeFile(path: String) {
    viewModelScope.launch {
      val content = repository.readBundledFileContent(path, _uiState.value.settings)
      _uiState.update { it.copy(selectedCodeFile = path, codeContent = content) }
    }
  }

  fun exportZipToUri(uri: Uri) {
    viewModelScope.launch {
      _uiState.update { it.copy(isExporting = true) }
      runCatching {
        repository.writeConfiguredZipToUri(
          uri,
          _uiState.value.settings,
          _uiState.value.mediaSlots,
        )
      }.onSuccess {
        _uiState.update {
          it.copy(
            isExporting = false,
            statusBanner = "Saved prince-md-bot.zip with your images & settings!",
          )
        }
      }.onFailure { err ->
        _uiState.update {
          it.copy(
            isExporting = false,
            statusBanner = "ZIP export failed: ${err.localizedMessage}",
          )
        }
      }
    }
  }

  fun prepareShareZip(onReady: (File) -> Unit) {
    viewModelScope.launch {
      _uiState.update { it.copy(isExporting = true) }
      runCatching {
        repository.createShareableZipFile(_uiState.value.settings, _uiState.value.mediaSlots)
      }.onSuccess { file ->
        _uiState.update { it.copy(isExporting = false) }
        onReady(file)
      }.onFailure { err ->
        _uiState.update {
          it.copy(
            isExporting = false,
            statusBanner = "Share failed: ${err.localizedMessage}",
          )
        }
      }
    }
  }

  fun clearChat() {
    _uiState.update { it.copy(messages = emptyList()) }
  }

  fun runSimulatedCommand(rawInput: String) {
    val trimmed = rawInput.trim()
    if (trimmed.isEmpty()) return

    val state = _uiState.value
    val actor = state.activeActor
    val settings = state.settings
    val prefix = settings.prefix.ifEmpty { "." }

    appendMessage(
      SimulatedChatMessage(
        id = nextId(),
        senderLabel = actor.label,
        isFromBot = false,
        text = trimmed,
      )
    )

    if (!trimmed.startsWith(prefix)) return

    val body = trimmed.removePrefix(prefix).trim()
    val parts = body.split(Regex("\\s+"), limit = 2)
    val cmd = parts[0].lowercase()
    val rawArgs = parts.getOrNull(1)?.trim().orEmpty()
    val args = if (rawArgs.isEmpty()) emptyList() else rawArgs.split(Regex("\\s+"))

    // Middleware check: Banned
    if (!actor.isOwner && settings.bannedUsers.any { it.contains(actor.phone) || actor.phone.contains(it) }) {
      return // Silently ignored
    }

    // Middleware check: Private mode
    if (settings.privateMode && !actor.isOwner) {
      return // Silently ignored
    }

    val ownerOnlySet = setOf(
      "alwaysonline", "alwaysoffline", "autocrown", "autostatus", "autotyping",
      "autorecording", "autoreact", "autochannelreact", "antidelete",
      "antideletestatus", "silentsavestatus", "vv", "silentsavevv",
      "ban", "unban", "antiblock", "private", "pair"
    )
    if (cmd in ownerOnlySet && !actor.isOwner) {
      appendBotText("⛔ *PRINCE-MD* | This command is restricted to the bot owner.")
      return
    }

    when (cmd) {
      "owner" -> {
        val caption = buildString {
          appendLine("╭━━━〔 *${settings.botName} • OWNER* 〕━━━╮")
          appendLine("┃ 👑 *Owner:* ${settings.ownerName}")
          appendLine("┃ 📞 *Owner Number:* ${settings.ownerNumber}")
          appendLine("┃ 🤖 *Bot Number:* ${settings.botNumber}")
          appendLine("┃ 💎 *Core:* ${settings.brandTagline}")
          appendLine("┃ ⚙️ *Prefix:* ${settings.prefix}")
          append("╰━━━━━━━━━━━━━━━━━━━━━━━━━━━━╯")
        }
        appendBotWithSlot(MediaCommandKey.OWNER, caption)
      }

      "alive" -> {
        val uptimeSec = ((System.currentTimeMillis() - startedAtMs) / 1000).coerceAtLeast(1)
        val caption = buildString {
          appendLine("╭━━━〔 *${settings.botName} • ALIVE* 〕━━━╮")
          appendLine("┃ 🟢 *Status:* Online & Operational")
          appendLine("┃ 💎 *Tagline:* ${settings.brandTagline}")
          appendLine("┃ ⏱️ *Runtime:* ${uptimeSec}s")
          appendLine("┃ ⚡ *Speed:* 14ms")
          appendLine("┃ 👑 *Owner:* ${settings.ownerName}")
          append("╰━━━━━━━━━━━━━━━━━━━━━━━━━━━━╯")
        }
        appendBotWithSlot(MediaCommandKey.ALIVE, caption)
      }

      "menu" -> {
        val mode = if (settings.privateMode) "Private 🔒" else "Public 🌐"
        val caption = buildString {
          appendLine("╭━━━〔 *${settings.botName}* 〕━━━╮")
          appendLine("┃ 💎 *${settings.brandTagline}*")
          appendLine("┣━━━━━━━━━━━━━━━━━━━━━━━━┫")
          appendLine("┃ 👑 *Owner:* ${settings.ownerName}")
          appendLine("┃ ⚙️ *Prefix:* ${settings.prefix}  |  🛡️ *Mode:* $mode")
          appendLine("┃ ⚡ *Speed:* 12ms  |  📦 *Commands:* ${PrinceMdCatalog.allCommands.size}")
          appendLine("┃ 👤 *User:* ${actor.label}")
          appendLine("┣━━━━━━━━━━━━━━━━━━━━━━━━┫")
          appendLine("┃ 👑 Owner: .alwaysonline, .alwaysoffline, .autocrown, .autostatus, .autotyping, .autorecording, .autoreact, .autochannelreact, .antidelete, .antideletestatus, .silentsavestatus, .vv, .silentsavevv, .ban, .unban, .antiblock, .private, .pair")
          appendLine("┃ 💎 Bot & Games: .owner, .alive, .menu, .love, .fortune, .spin, .balance, .give")
          append("┃ 🎵 Media: .song, .video")
        }
        appendBotWithSlot(MediaCommandKey.MENU, caption)
      }

      "song" -> {
        val query = rawArgs.ifEmpty { "Diamond Tech Core Anthem" }
        val caption = buildString {
          appendLine("╭━━━〔 *${settings.botName} • SONG* 〕━━━╮")
          appendLine("┃ 🎵 *Title:* $query")
          appendLine("┃ ⏱️ *Duration:* 3:42")
          appendLine("┃ 🎧 *Format:* MP3 High Quality Audio")
          append("╰━━━━━━━━━━━━━━━━━━━━━━━━━━╯")
        }
        appendBotWithSlot(MediaCommandKey.SONG, caption)
      }

      "video" -> {
        val query = rawArgs.ifEmpty { "PRINCE-MD Showcase" }
        val caption = buildString {
          appendLine("╭━━━〔 *${settings.botName} • VIDEO* 〕━━━╮")
          appendLine("┃ 🎬 *Title:* $query")
          appendLine("┃ ⏱️ *Duration:* 4:15")
          appendLine("┃ 📹 *Format:* MP4 720p Stream")
          append("╰━━━━━━━━━━━━━━━━━━━━━━━━━━╯")
        }
        appendBotWithSlot(MediaCommandKey.VIDEO, caption)
      }

      "love" -> {
        val split = rawArgs.split("|").map { it.trim() }.filter { it.isNotEmpty() }
        val sender = split.getOrElse(0) { settings.ownerName }
        val receiver = split.getOrElse(1) { "My Queen" }
        val stages = listOf(
          "I am in love with you... 💓",
          "I really, really do... 💖",
          "I am yours... 💘",
          "$sender ❤️ $receiver",
          "I love you forever, $receiver 💞✨",
        )
        val msgId = nextId()
        appendMessage(
          SimulatedChatMessage(
            id = msgId,
            senderLabel = settings.botName,
            isFromBot = true,
            text = stages[0],
          )
        )
        viewModelScope.launch {
          for (i in 1 until stages.size) {
            delay(550)
            editMessage(msgId, stages[i], reaction = null)
          }
          delay(250)
          editMessage(msgId, stages.last(), reaction = "❤️")
        }
      }

      "fortune", "spin" -> {
        val msgId = nextId()
        appendMessage(
          SimulatedChatMessage(
            id = msgId,
            senderLabel = settings.botName,
            isFromBot = true,
            text = "🎰 *PRINCE-MD Wheel of Fortune*\n\n🌀 Spinning the ${settings.defaultCurrency} wheel...",
          )
        )
        viewModelScope.launch {
          delay(450)
          editMessage(msgId, "🎡 *Wheel Slowing Down...*\n[ 💎 | 🔥 | 👑 | 🎁 | 💀 ]", reaction = null)
          delay(450)
          val roll = Random.nextInt(100)
          val currentBal = _uiState.value.fortuneBalance
          val (label, delta, newBal) = when {
            roll < 25 -> Triple("💎 +50 ${settings.defaultCurrency}", "+50", currentBal + 50)
            roll < 45 -> Triple("💎 +150 ${settings.defaultCurrency}", "+150", currentBal + 150)
            roll < 55 -> Triple("👑 Royal Bonus +300", "+300", currentBal + 300)
            roll < 65 -> Triple("🔥 2x Jackpot Multiplier", "+${currentBal.coerceAtLeast(50)}", currentBal + currentBal.coerceAtLeast(50))
            roll < 78 -> Triple("🎟️ Free Spin (+25 Bonus)", "+25", currentBal + 25)
            roll < 88 -> Triple("🎁 Mystery Box", "+120", currentBal + 120)
            roll < 94 -> Triple("⚡ Lose Turn", "±0", currentBal)
            else -> Triple("💀 Bankrupt (-50%)", "-${currentBal / 2}", currentBal - currentBal / 2)
          }
          val nextSpins = _uiState.value.fortuneSpins + 1
          repository.saveFortuneStats(newBal, nextSpins)
          editMessage(
            msgId,
            """
            ╭━━━〔 *WHEEL OF FORTUNE* 〕━━━╮
            ┃ 🎯 *Landed On:* $label
            ┃ 📊 *Change:* $delta ${settings.defaultCurrency}
            ┃ 💰 *Balance:* $newBal ${settings.defaultCurrency}
            ┃ 🎲 *Total Spins:* $nextSpins
            ╰━━━━━━━━━━━━━━━━━━━━━━━━╯
            """.trimIndent(),
            reaction = "💎",
          )
        }
      }

      "balance", "bal" -> {
        appendBotText(
          "💎 *PRINCE-MD Wallet*\n💰 *Balance:* ${state.fortuneBalance} ${settings.defaultCurrency}\n🎲 *Spins:* ${state.fortuneSpins}"
        )
      }

      "give" -> {
        val target = args.getOrNull(0) ?: "0771234567"
        val amt = args.getOrNull(1)?.toIntOrNull() ?: 25
        if (state.fortuneBalance < amt) {
          appendBotText("⚠️ Insufficient ${settings.defaultCurrency}. Balance: *${state.fortuneBalance}*")
        } else {
          val nextBal = state.fortuneBalance - amt
          viewModelScope.launch { repository.saveFortuneStats(nextBal, state.fortuneSpins) }
          appendBotText("💎 *PRINCE-MD Transfer*\n➡️ Sent *$amt ${settings.defaultCurrency}* to *$target*\n💰 Balance: *$nextBal ${settings.defaultCurrency}*")
        }
      }

      "private" -> {
        val next = parseToggleArg(args.firstOrNull(), settings.privateMode)
        updateSettings { it.copy(privateMode = next) }
        appendBotText("💎 *PRINCE-MD* | *Private Mode*: *${if (next) "ON ✅" else "OFF ❌"}*")
      }

      "alwaysonline" -> {
        val next = parseToggleArg(args.firstOrNull(), settings.alwaysOnline)
        toggleAlwaysOnline(next)
        appendBotText("💎 *PRINCE-MD* | *Always Online*: *${if (next) "ON ✅" else "OFF ❌"}*\nAlways Offline automatically turned OFF.")
      }

      "alwaysoffline" -> {
        val next = parseToggleArg(args.firstOrNull(), settings.alwaysOffline)
        toggleAlwaysOffline(next)
        appendBotText("💎 *PRINCE-MD* | *Always Offline (Stealth)*: *${if (next) "ON ✅" else "OFF ❌"}*\nAlways Online automatically turned OFF.")
      }

      "autocrown", "autostatus", "autotyping", "autorecording",
      "autoreact", "autochannelreact", "antidelete", "antideletestatus", "antiblock" -> {
        val next = parseToggleArg(args.firstOrNull(), false)
        updateSettings { s ->
          when (cmd) {
            "autocrown" -> s.copy(autoCrown = next)
            "autostatus" -> s.copy(autoStatus = next)
            "autotyping" -> s.copy(autoTyping = next)
            "autorecording" -> s.copy(autoRecording = next)
            "autoreact" -> s.copy(autoReact = next)
            "autochannelreact" -> s.copy(autoChannelReact = next)
            "antidelete" -> s.copy(antiDelete = next)
            "antideletestatus" -> s.copy(antiDeleteStatus = next)
            "antiblock" -> s.copy(antiBlock = next)
            else -> s
          }
        }
        appendBotText("💎 *PRINCE-MD* | *.$cmd*: *${if (next) "ON ✅" else "OFF ❌"}*")
      }

      "ban" -> {
        val target = args.firstOrNull()
        if (target == null) {
          appendBotText("⚠️ Usage: *.ban 0770001111*")
        } else {
          banUser(target)
          appendBotText("🚫 *PRINCE-MD* | User *$target* has been *banned*.")
        }
      }

      "unban" -> {
        val target = args.firstOrNull()
        if (target == null) {
          appendBotText("⚠️ Usage: *.unban 0770001111*")
        } else {
          unbanUser(target)
          appendBotText("✅ *PRINCE-MD* | User *$target* has been *unbanned*.")
        }
      }

      "pair" -> {
        val num = args.firstOrNull() ?: settings.botNumber
        appendBotText("💎 *PRINCE-MD Pairing Code*\n📱 Target: *+$num*\n🔑 Simulated Code: *PRNC-7388*\n_Run `npm run pair` in the exported Node.js project for live WhatsApp linking._")
      }

      "vv", "silentsavevv", "silentsavestatus" -> {
        val targetInfo = if (cmd == "vv") "current chat" else "owner DM (${settings.ownerNumber}) silently without read receipts"
        appendBotText("💎 *PRINCE-MD .$cmd*\nUnlocked/forwarded replied media to *$targetInfo*.")
      }

      else -> appendBotText("❓ Unknown command `$prefix$cmd`. Try `${prefix}menu`.")
    }
  }

  private fun parseToggleArg(arg: String?, current: Boolean): Boolean = when (arg?.lowercase()) {
    "on", "enable", "true", "1" -> true
    "off", "disable", "false", "0" -> false
    else -> !current
  }

  private fun appendBotWithSlot(key: MediaCommandKey, caption: String) {
    val slot = _uiState.value.mediaSlots.firstOrNull { it.key == key }
    appendMessage(
      SimulatedChatMessage(
        id = nextId(),
        senderLabel = _uiState.value.settings.botName,
        isFromBot = true,
        text = caption,
        imageModel = slot?.displayModel,
      )
    )
  }

  private fun appendBotText(text: String) {
    appendMessage(
      SimulatedChatMessage(
        id = nextId(),
        senderLabel = _uiState.value.settings.botName,
        isFromBot = true,
        text = text,
      )
    )
  }

  private fun appendMessage(msg: SimulatedChatMessage) {
    _uiState.update { it.copy(messages = (it.messages + msg).takeLast(60)) }
  }

  private fun editMessage(id: String, newText: String, reaction: String?) {
    _uiState.update { state ->
      state.copy(
        messages = state.messages.map { m ->
          if (m.id == id) m.copy(text = newText, reaction = reaction ?: m.reaction, isEdited = true)
          else m
        }
      )
    }
  }
}
