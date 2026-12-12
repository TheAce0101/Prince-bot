package com.example

import com.example.model.BotSettingsState
import com.example.model.MediaCommandKey
import com.example.model.MediaSlotState
import com.example.model.PrinceMdCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.util.zip.ZipInputStream

class ExampleUnitTest {
  @Test
  fun catalog_contains_all_requested_commands() {
    val names = PrinceMdCatalog.allCommands.map { it.name }.toSet()
    val required = listOf(
      ".alwaysonline", ".alwaysoffline", ".autocrown", ".autostatus",
      ".autotyping", ".autorecording", ".autoreact", ".autochannelreact",
      ".antidelete", ".antideletestatus", ".silentsavestatus", ".vv",
      ".silentsavevv", ".ban", ".unban", ".antiblock", ".private", ".pair",
      ".owner", ".alive", ".menu", ".love", ".fortune", ".give", ".song", ".video"
    )
    required.forEach { cmd ->
      assertTrue("Missing command $cmd", names.contains(cmd))
    }
  }

  @Test
  fun media_slots_are_strictly_isolated_with_text_fallback() {
    val filenames = MediaCommandKey.entries.map { it.filename }
    assertEquals(filenames.size, filenames.toSet().size)

    val menuSlot = MediaSlotState(MediaCommandKey.MENU)
    assertFalse(menuSlot.hasAssignedImage)
    assertNull(menuSlot.displayModel)

    val videoSlot = MediaSlotState(MediaCommandKey.VIDEO)
    assertFalse(videoSlot.hasAssignedImage)
    assertNull(videoSlot.displayModel)

    val ownerSlot = MediaSlotState(MediaCommandKey.OWNER)
    assertTrue(ownerSlot.hasAssignedImage)
    assertEquals("file:///android_asset/media/owner.jpg", ownerSlot.displayModel)
  }

  @Test
  fun bundled_bot_zip_contains_all_required_files_and_media() {
    val candidates = listOf(
      File("src/main/assets/prince-md-bot.zip"),
      File("app/src/main/assets/prince-md-bot.zip"),
    )
    val zipFile = candidates.firstOrNull { it.exists() }
    assertTrue("Bundled prince-md-bot.zip should exist", zipFile != null && zipFile.exists())

    val entries = mutableSetOf<String>()
    ZipInputStream(zipFile!!.inputStream()).use { zis ->
      var entry = zis.nextEntry
      while (entry != null) {
        if (!entry.isDirectory) entries.add(entry.name)
        zis.closeEntry()
        entry = zis.nextEntry
      }
    }

    assertTrue(entries.contains("settings.js"))
    assertTrue(entries.contains("index.js"))
    assertTrue(entries.contains("package.json"))
    assertTrue(entries.contains("test/bot.test.js"))
    assertTrue(entries.contains("media/owner.jpg"))
    assertTrue(entries.contains("media/alive.jpg"))
    assertTrue(entries.contains("media/song.jpg"))
    assertTrue(entries.contains("media/originals/IMG-20261211-WA0120_6f19d71b.jpg"))
    assertTrue(entries.contains("media/originals/IMG-20261211-WA0121_dea98023.jpg"))
    assertTrue(entries.contains("media/originals/IMG-20261211-WA0122_193f07b5.jpg"))
  }

  @Test
  fun default_bot_settings_match_prince_md_identity() {
    val s = BotSettingsState()
    assertEquals("PRINCE-MD", s.botName)
    assertEquals("Diamond Tech Core", s.brandTagline)
    assertEquals("Prince Tapfuma", s.ownerName)
    assertEquals("0782860374", s.botNumber)
    assertEquals("0717388728", s.ownerNumber)
    assertEquals(".", s.prefix)
    assertFalse(s.privateMode)
  }
}
