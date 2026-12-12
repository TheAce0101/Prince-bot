package com.example.model

enum class MediaCommandKey(
  val command: String,
  val filename: String,
  val defaultAssetPath: String?,
  val description: String,
) {
  OWNER(
    command = ".owner",
    filename = "media/owner.jpg",
    defaultAssetPath = "media/owner.jpg",
    description = "Owner portrait (Prince Tapfuma)",
  ),
  ALIVE(
    command = ".alive",
    filename = "media/alive.jpg",
    defaultAssetPath = "media/alive.jpg",
    description = "Bot online status photo",
  ),
  SONG(
    command = ".song",
    filename = "media/song.jpg",
    defaultAssetPath = "media/song.jpg",
    description = "Red Prince Tapfuma music badge",
  ),
  MENU(
    command = ".menu",
    filename = "media/menu.jpg",
    defaultAssetPath = null,
    description = "Command menu banner (text fallback if unassigned)",
  ),
  VIDEO(
    command = ".video",
    filename = "media/video.jpg",
    defaultAssetPath = null,
    description = "Video downloader banner (text fallback if unassigned)",
  ),
}

data class MediaSlotState(
  val key: MediaCommandKey,
  val customUri: String? = null,
  val clearedDefault: Boolean = false,
) {
  val hasAssignedImage: Boolean
    get() = customUri != null || (!clearedDefault && key.defaultAssetPath != null)

  val displayModel: Any?
    get() = when {
      customUri != null -> customUri
      !clearedDefault && key.defaultAssetPath != null -> "file:///android_asset/${key.defaultAssetPath}"
      else -> null
    }
}

data class BotSettingsState(
  val botName: String = "PRINCE-MD",
  val brandTagline: String = "Diamond Tech Core",
  val ownerName: String = "Prince Tapfuma",
  val botNumber: String = "0782860374",
  val ownerNumber: String = "0717388728",
  val countryCode: String = "263",
  val prefix: String = ".",
  val privateMode: Boolean = false,
  val channelJid: String = "120363000000000000@newsletter",
  val autoChannelReactEmojis: String = "❤️, ⚡, 👍",
  val defaultCurrency: String = "Diamonds",
  val alwaysOnline: Boolean = false,
  val alwaysOffline: Boolean = false,
  val autoCrown: Boolean = false,
  val autoStatus: Boolean = false,
  val autoTyping: Boolean = false,
  val autoRecording: Boolean = false,
  val autoReact: Boolean = false,
  val autoChannelReact: Boolean = false,
  val antiDelete: Boolean = false,
  val antiDeleteStatus: Boolean = false,
  val antiBlock: Boolean = false,
  val bannedUsers: List<String> = emptyList(),
)

data class BotCommandSpec(
  val name: String,
  val category: String,
  val usage: String,
  val description: String,
  val ownerOnly: Boolean,
)

data class SimulatedChatMessage(
  val id: String,
  val senderLabel: String,
  val isFromBot: Boolean,
  val text: String,
  val imageModel: Any? = null,
  val reaction: String? = null,
  val timestamp: String = "Now",
  val isEdited: Boolean = false,
)

enum class SimulatorActor(val label: String, val phone: String, val isOwner: Boolean) {
  OWNER("Owner (Prince Tapfuma)", "0717388728", true),
  GUEST("Guest User", "0770001111", false),
}

data class ZipFileSummary(
  val fileCount: Int = 0,
  val totalBytes: Long = 0L,
  val files: List<String> = emptyList(),
)

object PrinceMdCatalog {
  val allCommands: List<BotCommandSpec> = listOf(
    BotCommandSpec(".alwaysonline", "Owner", ".alwaysonline [on/off]", "Keep presence permanently available; auto-disables alwaysoffline.", true),
    BotCommandSpec(".alwaysoffline", "Owner", ".alwaysoffline [on/off]", "Hide online status, read receipts, and status-view receipts; auto-disables alwaysonline.", true),
    BotCommandSpec(".autocrown", "Owner", ".autocrown [on/off]", "Auto-react with 👑 on owner messages.", true),
    BotCommandSpec(".autostatus", "Owner", ".autostatus [on/off]", "Toggle automatic WhatsApp status viewing.", true),
    BotCommandSpec(".autotyping", "Owner", ".autotyping [on/off]", "Toggle fake typing (composing) presence.", true),
    BotCommandSpec(".autorecording", "Owner", ".autorecording [on/off]", "Toggle fake recording presence.", true),
    BotCommandSpec(".autoreact", "Owner", ".autoreact [on/off]", "Toggle automatic emoji reactions on incoming messages.", true),
    BotCommandSpec(".autochannelreact", "Owner", ".autochannelreact [on/off]", "Monitor configured channel JID and react with ❤️ ⚡ 👍.", true),
    BotCommandSpec(".antidelete", "Owner", ".antidelete [on/off]", "Forward deleted messages to owner DM cleanly without exposing source.", true),
    BotCommandSpec(".antideletestatus", "Owner", ".antideletestatus [on/off]", "Alert owner DM when status updates are deleted.", true),
    BotCommandSpec(".silentsavestatus", "Owner", ".silentsavestatus", "Reply to a status to silently save to owner DM without read receipts.", true),
    BotCommandSpec(".vv", "Owner", ".vv", "Reply to View-Once media to unlock and reveal in chat.", true),
    BotCommandSpec(".silentsavevv", "Owner", ".silentsavevv [text/emoji]", "Reply to View-Once media to silently save to owner DM without read receipts.", true),
    BotCommandSpec(".ban", "Owner", ".ban <@user|number>", "Ban a user from running bot commands.", true),
    BotCommandSpec(".unban", "Owner", ".unban <@user|number>", "Unban a previously banned user.", true),
    BotCommandSpec(".antiblock", "Owner", ".antiblock [on/off]", "Track and handle block/unblock state cleanly.", true),
    BotCommandSpec(".private", "Owner", ".private [on/off]", "Switch between Private (owner/authorized) and Public mode.", true),
    BotCommandSpec(".pair", "Owner", ".pair <phone_number>", "Request a WhatsApp pairing code for session linking.", true),
    BotCommandSpec(".owner", "Bot", ".owner", "Display owner contact details (Prince Tapfuma / 0717388728) + owner image.", false),
    BotCommandSpec(".alive", "Bot", ".alive", "Show bot online status, runtime, speed + alive image.", false),
    BotCommandSpec(".menu", "Bot", ".menu", "Display styled PRINCE-MD command menu + menu image or fallback.", false),
    BotCommandSpec(".love", "Bot", ".love <Sender> | <Receiver>", "Live-edit 1 message across 5 romantic stages and react ❤️.", false),
    BotCommandSpec(".fortune", "Games", ".fortune (or .spin)", "Spin weighted Wheel of Fortune persisted in data/fortune.json.", false),
    BotCommandSpec(".balance", "Games", ".balance", "Check Wheel of Fortune Diamonds balance.", false),
    BotCommandSpec(".give", "Games", ".give <@user|number> <amount>", "Transfer Diamonds to another user.", false),
    BotCommandSpec(".song", "Media", ".song <query>", "Download audio with assigned song image.", false),
    BotCommandSpec(".video", "Media", ".video <query>", "Download video with assigned video image or text fallback.", false),
  )

  const val ONE_LINER_LINUX =
    "unzip prince-md-bot.zip -d prince-md && cd prince-md && npm install && npm test && npm start"

  const val ONE_LINER_TERMUX =
    "pkg update -y && pkg install -y nodejs-lts unzip && unzip ~/Downloads/prince-md-bot.zip -d ~/prince-md && cd ~/prince-md && npm install && npm start"
}
