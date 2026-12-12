package com.example.data

import android.content.Context
import android.net.Uri
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.BotSettingsState
import com.example.model.MediaCommandKey
import com.example.model.MediaSlotState
import com.example.model.ZipFileSummary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

private val Context.princeMdDataStore by preferencesDataStore(name = "prince_md_studio_prefs")

class BotPackageRepository(private val context: Context) {

  private object Keys {
    val BOT_NAME = stringPreferencesKey("bot_name")
    val TAGLINE = stringPreferencesKey("brand_tagline")
    val OWNER_NAME = stringPreferencesKey("owner_name")
    val BOT_NUMBER = stringPreferencesKey("bot_number")
    val OWNER_NUMBER = stringPreferencesKey("owner_number")
    val PREFIX = stringPreferencesKey("prefix")
    val PRIVATE_MODE = booleanPreferencesKey("private_mode")
    val CHANNEL_JID = stringPreferencesKey("channel_jid")
    val CHANNEL_EMOJIS = stringPreferencesKey("channel_emojis")
    val CURRENCY = stringPreferencesKey("default_currency")
    val ALWAYS_ONLINE = booleanPreferencesKey("always_online")
    val ALWAYS_OFFLINE = booleanPreferencesKey("always_offline")
    val AUTO_CROWN = booleanPreferencesKey("auto_crown")
    val AUTO_STATUS = booleanPreferencesKey("auto_status")
    val AUTO_TYPING = booleanPreferencesKey("auto_typing")
    val AUTO_RECORDING = booleanPreferencesKey("auto_recording")
    val AUTO_REACT = booleanPreferencesKey("auto_react")
    val AUTO_CHANNEL_REACT = booleanPreferencesKey("auto_channel_react")
    val ANTI_DELETE = booleanPreferencesKey("anti_delete")
    val ANTI_DELETE_STATUS = booleanPreferencesKey("anti_delete_status")
    val ANTI_BLOCK = booleanPreferencesKey("anti_block")
    val BANNED_USERS = stringPreferencesKey("banned_users_csv")
    val FORTUNE_BALANCE = intPreferencesKey("fortune_balance")
    val FORTUNE_SPINS = intPreferencesKey("fortune_spins")

    fun mediaUri(key: MediaCommandKey) = stringPreferencesKey("media_uri_${key.name}")
    fun mediaCleared(key: MediaCommandKey) = booleanPreferencesKey("media_cleared_${key.name}")
  }

  val settingsFlow: Flow<BotSettingsState> = context.princeMdDataStore.data.map { prefs ->
    BotSettingsState(
      botName = prefs[Keys.BOT_NAME] ?: "PRINCE-MD",
      brandTagline = prefs[Keys.TAGLINE] ?: "Diamond Tech Core",
      ownerName = prefs[Keys.OWNER_NAME] ?: "Prince Tapfuma",
      botNumber = prefs[Keys.BOT_NUMBER] ?: "0782860374",
      ownerNumber = prefs[Keys.OWNER_NUMBER] ?: "0717388728",
      prefix = prefs[Keys.PREFIX] ?: ".",
      privateMode = prefs[Keys.PRIVATE_MODE] ?: false,
      channelJid = prefs[Keys.CHANNEL_JID] ?: "120363000000000000@newsletter",
      autoChannelReactEmojis = prefs[Keys.CHANNEL_EMOJIS] ?: "❤️, ⚡, 👍",
      defaultCurrency = prefs[Keys.CURRENCY] ?: "Diamonds",
      alwaysOnline = prefs[Keys.ALWAYS_ONLINE] ?: false,
      alwaysOffline = prefs[Keys.ALWAYS_OFFLINE] ?: false,
      autoCrown = prefs[Keys.AUTO_CROWN] ?: false,
      autoStatus = prefs[Keys.AUTO_STATUS] ?: false,
      autoTyping = prefs[Keys.AUTO_TYPING] ?: false,
      autoRecording = prefs[Keys.AUTO_RECORDING] ?: false,
      autoReact = prefs[Keys.AUTO_REACT] ?: false,
      autoChannelReact = prefs[Keys.AUTO_CHANNEL_REACT] ?: false,
      antiDelete = prefs[Keys.ANTI_DELETE] ?: false,
      antiDeleteStatus = prefs[Keys.ANTI_DELETE_STATUS] ?: false,
      antiBlock = prefs[Keys.ANTI_BLOCK] ?: false,
      bannedUsers = (prefs[Keys.BANNED_USERS] ?: "")
        .split(",")
        .map { it.trim() }
        .filter { it.isNotEmpty() },
    )
  }

  val mediaSlotsFlow: Flow<List<MediaSlotState>> = context.princeMdDataStore.data.map { prefs ->
    MediaCommandKey.entries.map { key ->
      MediaSlotState(
        key = key,
        customUri = prefs[Keys.mediaUri(key)],
        clearedDefault = prefs[Keys.mediaCleared(key)] ?: false,
      )
    }
  }

  val fortuneStatsFlow: Flow<Pair<Int, Int>> = context.princeMdDataStore.data.map { prefs ->
    Pair(prefs[Keys.FORTUNE_BALANCE] ?: 100, prefs[Keys.FORTUNE_SPINS] ?: 0)
  }

  suspend fun saveSettings(state: BotSettingsState) {
    context.princeMdDataStore.edit { prefs ->
      prefs[Keys.BOT_NAME] = state.botName
      prefs[Keys.TAGLINE] = state.brandTagline
      prefs[Keys.OWNER_NAME] = state.ownerName
      prefs[Keys.BOT_NUMBER] = state.botNumber
      prefs[Keys.OWNER_NUMBER] = state.ownerNumber
      prefs[Keys.PREFIX] = state.prefix
      prefs[Keys.PRIVATE_MODE] = state.privateMode
      prefs[Keys.CHANNEL_JID] = state.channelJid
      prefs[Keys.CHANNEL_EMOJIS] = state.autoChannelReactEmojis
      prefs[Keys.CURRENCY] = state.defaultCurrency
      prefs[Keys.ALWAYS_ONLINE] = state.alwaysOnline
      prefs[Keys.ALWAYS_OFFLINE] = state.alwaysOffline
      prefs[Keys.AUTO_CROWN] = state.autoCrown
      prefs[Keys.AUTO_STATUS] = state.autoStatus
      prefs[Keys.AUTO_TYPING] = state.autoTyping
      prefs[Keys.AUTO_RECORDING] = state.autoRecording
      prefs[Keys.AUTO_REACT] = state.autoReact
      prefs[Keys.AUTO_CHANNEL_REACT] = state.autoChannelReact
      prefs[Keys.ANTI_DELETE] = state.antiDelete
      prefs[Keys.ANTI_DELETE_STATUS] = state.antiDeleteStatus
      prefs[Keys.ANTI_BLOCK] = state.antiBlock
      prefs[Keys.BANNED_USERS] = state.bannedUsers.joinToString(",")
    }
  }

  suspend fun updateMediaSlot(key: MediaCommandKey, uriString: String?, clearDefault: Boolean) {
    context.princeMdDataStore.edit { prefs ->
      if (uriString != null) {
        prefs[Keys.mediaUri(key)] = uriString
        prefs[Keys.mediaCleared(key)] = false
      } else {
        prefs.remove(Keys.mediaUri(key))
        prefs[Keys.mediaCleared(key)] = clearDefault
      }
    }
  }

  suspend fun saveFortuneStats(balance: Int, spins: Int) {
    context.princeMdDataStore.edit { prefs ->
      prefs[Keys.FORTUNE_BALANCE] = balance
      prefs[Keys.FORTUNE_SPINS] = spins
    }
  }

  suspend fun readBundledZipSummary(): ZipFileSummary = withContext(Dispatchers.IO) {
    val files = mutableListOf<String>()
    var totalSize = 0L
    context.assets.open("prince-md-bot.zip").use { input ->
      ZipInputStream(input).use { zis ->
        var entry = zis.nextEntry
        while (entry != null) {
          if (!entry.isDirectory) {
            files.add(entry.name)
            totalSize += entry.size.coerceAtLeast(0L)
          }
          zis.closeEntry()
          entry = zis.nextEntry
        }
      }
    }
    ZipFileSummary(fileCount = files.size, totalBytes = totalSize, files = files.sorted())
  }

  suspend fun readBundledFileContent(entryPath: String, settings: BotSettingsState): String =
    withContext(Dispatchers.IO) {
      if (entryPath == "settings.js") {
        return@withContext generateSettingsJs(settings)
      }
      context.assets.open("prince-md-bot.zip").use { input ->
        ZipInputStream(input).use { zis ->
          var entry = zis.nextEntry
          while (entry != null) {
            if (!entry.isDirectory && entry.name == entryPath) {
              return@withContext zis.bufferedReader(Charsets.UTF_8).readText()
            }
            zis.closeEntry()
            entry = zis.nextEntry
          }
        }
      }
      "// File not found in package: $entryPath"
    }

  suspend fun writeConfiguredZipToUri(
    destinationUri: Uri,
    settings: BotSettingsState,
    mediaSlots: List<MediaSlotState>,
  ) = withContext(Dispatchers.IO) {
    context.contentResolver.openOutputStream(destinationUri)?.use { out ->
      buildConfiguredZip(out, settings, mediaSlots)
    } ?: error("Could not open output stream for destination URI")
  }

  suspend fun createShareableZipFile(
    settings: BotSettingsState,
    mediaSlots: List<MediaSlotState>,
  ): File = withContext(Dispatchers.IO) {
    val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
    val outFile = File(exportDir, "prince-md-bot.zip")
    outFile.outputStream().use { out ->
      buildConfiguredZip(out, settings, mediaSlots)
    }
    outFile
  }

  private fun buildConfiguredZip(
    outputStream: OutputStream,
    settings: BotSettingsState,
    mediaSlots: List<MediaSlotState>,
  ) {
    val slotByFilename = mediaSlots.associateBy { it.key.filename }
    val writtenEntries = mutableSetOf<String>()

    ZipOutputStream(outputStream).use { zos ->
      context.assets.open("prince-md-bot.zip").use { assetIn ->
        ZipInputStream(assetIn).use { zis ->
          var entry = zis.nextEntry
          while (entry != null) {
            val name = entry.name
            if (!entry.isDirectory) {
              val slot = slotByFilename[name]
              if (slot != null && slot.clearedDefault && slot.customUri == null) {
                // Skip cleared media slot so fallback text mode applies cleanly
                zis.closeEntry()
                entry = zis.nextEntry
                continue
              }

              val bytes = when {
                name == "settings.js" -> generateSettingsJs(settings).toByteArray(Charsets.UTF_8)
                slot?.customUri != null -> readUriBytes(Uri.parse(slot.customUri)) ?: readAllBytes(zis)
                else -> readAllBytes(zis)
              }

              zos.putNextEntry(ZipEntry(name))
              zos.write(bytes)
              zos.closeEntry()
              writtenEntries.add(name)
            }
            zis.closeEntry()
            entry = zis.nextEntry
          }
        }
      }

      // Add any custom-picked images for slots that weren't in the base ZIP (e.g. media/menu.jpg, media/video.jpg)
      for (slot in mediaSlots) {
        val filename = slot.key.filename
        if (slot.customUri != null && !writtenEntries.contains(filename)) {
          val customBytes = readUriBytes(Uri.parse(slot.customUri))
          if (customBytes != null) {
            zos.putNextEntry(ZipEntry(filename))
            zos.write(customBytes)
            zos.closeEntry()
            writtenEntries.add(filename)
          }
        }
      }

      // Write data/config-state.json reflecting user's current toggles and ban list
      if (!writtenEntries.contains("data/config-state.json")) {
        zos.putNextEntry(ZipEntry("data/config-state.json"))
        zos.write(generateConfigStateJson(settings).toByteArray(Charsets.UTF_8))
        zos.closeEntry()
      }
    }
  }

  private fun readAllBytes(zis: ZipInputStream): ByteArray {
    val buffer = ByteArrayOutputStream()
    val chunk = ByteArray(8192)
    var count: Int
    while (zis.read(chunk).also { count = it } != -1) {
      buffer.write(chunk, 0, count)
    }
    return buffer.toByteArray()
  }

  private fun readUriBytes(uri: Uri): ByteArray? = try {
    context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
  } catch (_: Exception) {
    null
  }

  fun generateConfigStateJson(settings: BotSettingsState): String {
    val json = JSONObject()
    json.put("privateMode", settings.privateMode)
    json.put("alwaysOnline", settings.alwaysOnline)
    json.put("alwaysOffline", settings.alwaysOffline)
    json.put("autoCrown", settings.autoCrown)
    json.put("autoStatus", settings.autoStatus)
    json.put("autoTyping", settings.autoTyping)
    json.put("autoRecording", settings.autoRecording)
    json.put("autoReact", settings.autoReact)
    json.put("autoChannelReact", settings.autoChannelReact)
    json.put("antiDelete", settings.antiDelete)
    json.put("antiDeleteStatus", settings.antiDeleteStatus)
    json.put("antiBlock", settings.antiBlock)
    json.put("bannedUsers", JSONArray(settings.bannedUsers))
    json.put("authorizedUsers", JSONArray())
    return json.toString(2)
  }

  fun generateSettingsJs(s: BotSettingsState): String {
    val emojisList = s.autoChannelReactEmojis
      .split(",")
      .map { it.trim() }
      .filter { it.isNotEmpty() }
      .joinToString(", ") { "'${escapeJs(it)}'" }
      .ifEmpty { "'❤️', '⚡', '👍'" }

    return """
/**
 * ============================================================================
 *  ${s.botName} — ${s.brandTagline}
 *  Clean Manual Configuration File (settings.js)
 * ============================================================================
 */

try {
  require('dotenv').config();
} catch (_) {
  // Optional before npm install
}

function normalizePhoneDigits(raw, defaultCountryCode = '${escapeJs(s.countryCode)}') {
  const digits = String(raw || '').replace(/[^0-9]/g, '');
  if (!digits) return '';
  if (digits.startsWith('0') && defaultCountryCode) {
    return `${'$'}{defaultCountryCode}${'$'}{digits.slice(1)}`;
  }
  return digits;
}

const countryCode = process.env.COUNTRY_CODE || '${escapeJs(s.countryCode)}';
const botNumber = process.env.BOT_NUMBER || '${escapeJs(s.botNumber)}';
const ownerNumber = process.env.OWNER_NUMBER || '${escapeJs(s.ownerNumber)}';

const normalizedBotDigits = normalizePhoneDigits(botNumber, countryCode);
const normalizedOwnerDigits = normalizePhoneDigits(ownerNumber, countryCode);

module.exports = {
  // ---- Core Identity ----
  botName: process.env.BOT_NAME || '${escapeJs(s.botName)}',
  brandTagline: process.env.BRAND_TAGLINE || '${escapeJs(s.brandTagline)}',
  ownerName: process.env.OWNER_NAME || '${escapeJs(s.ownerName)}',
  countryCode,
  botNumber,
  ownerNumber,

  ownerJids: [
    `${'$'}{normalizedOwnerDigits}@s.whatsapp.net`,
    `${'$'}{ownerNumber}@s.whatsapp.net`,
    `${'$'}{normalizedBotDigits}@s.whatsapp.net`,
    `${'$'}{botNumber}@s.whatsapp.net`,
  ],
  authorizedUsers: [],

  // ---- Command & Access Mode ----
  prefix: process.env.PREFIX || '${escapeJs(s.prefix)}',
  privateMode: ${s.privateMode},

  // ---- Channel & Auto-Reaction Settings ----
  channelJid: process.env.CHANNEL_JID || '${escapeJs(s.channelJid)}',
  autoChannelReactEmojis: [$emojisList],
  autoReactEmojis: ['⚡', '💎', '🔥', '👑', '✨'],

  // ---- Economy / Wheel of Fortune Settings ----
  defaultCurrency: '${escapeJs(s.defaultCurrency)}',
  startingBalance: 100,

  // ---- Strict Per-Command Media Assignments ----
  mediaMap: {
    menu: 'media/menu.jpg',
    alive: 'media/alive.jpg',
    song: 'media/song.jpg',
    video: 'media/video.jpg',
    owner: 'media/owner.jpg',
  },

  // ---- Default Toggle States ----
  defaults: {
    alwaysOnline: ${s.alwaysOnline},
    alwaysOffline: ${s.alwaysOffline},
    autoCrown: ${s.autoCrown},
    autoStatus: ${s.autoStatus},
    autoTyping: ${s.autoTyping},
    autoRecording: ${s.autoRecording},
    autoReact: ${s.autoReact},
    autoChannelReact: ${s.autoChannelReact},
    antiDelete: ${s.antiDelete},
    antiDeleteStatus: ${s.antiDeleteStatus},
    antiBlock: ${s.antiBlock},
  },

  normalizePhoneDigits,
  normalizedOwnerDigits,
  normalizedBotDigits,
};
""".trimIndent()
  }

  private fun escapeJs(value: String): String =
    value.replace("\\", "\\\\").replace("'", "\\'")
}
