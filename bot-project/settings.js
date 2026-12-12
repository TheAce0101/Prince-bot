/**
 * ============================================================================
 *  PRINCE-MD — Diamond Tech Core
 *  Clean Manual Configuration File (settings.js)
 * ============================================================================
 *  Edit the fields below to customize your bot identity, owner access,
 *  channel reactions, currency, and per-command media assignments.
 */

try {
  require('dotenv').config();
} catch (_) {
  // Optional before npm install
}

/**
 * Normalize a local or international phone number into digits with country code.
 * Example: '0717388728' with defaultCountryCode '263' -> '263717388728'
 */
function normalizePhoneDigits(raw, defaultCountryCode = '263') {
  const digits = String(raw || '').replace(/[^0-9]/g, '');
  if (!digits) return '';
  if (digits.startsWith('0') && defaultCountryCode) {
    return `${defaultCountryCode}${digits.slice(1)}`;
  }
  return digits;
}

const countryCode = process.env.COUNTRY_CODE || '263';
const botNumber = process.env.BOT_NUMBER || '0782860374';
const ownerNumber = process.env.OWNER_NUMBER || '0717388728';

const normalizedBotDigits = normalizePhoneDigits(botNumber, countryCode);
const normalizedOwnerDigits = normalizePhoneDigits(ownerNumber, countryCode);

module.exports = {
  // ---- Core Identity ----
  botName: process.env.BOT_NAME || 'PRINCE-MD',
  brandTagline: process.env.BRAND_TAGLINE || 'Diamond Tech Core',
  ownerName: process.env.OWNER_NAME || 'Prince Tapfuma',
  countryCode,
  botNumber,
  ownerNumber,

  // Configurable Owner JIDs (supports local, international, and WhatsApp JID forms)
  ownerJids: [
    `${normalizedOwnerDigits}@s.whatsapp.net`,
    `${ownerNumber}@s.whatsapp.net`,
    `${normalizedBotDigits}@s.whatsapp.net`,
    `${botNumber}@s.whatsapp.net`,
  ],

  // Explicitly authorized non-owner JIDs allowed when .private on is active
  authorizedUsers: [],

  // ---- Command & Access Mode ----
  prefix: process.env.PREFIX || '.',
  privateMode: false, // Public by default; toggleable via .private on / .private off

  // ---- Channel & Auto-Reaction Settings ----
  channelJid: process.env.CHANNEL_JID || '120363000000000000@newsletter',
  autoChannelReactEmojis: ['❤️', '⚡', '👍'],
  autoReactEmojis: ['⚡', '💎', '🔥', '👑', '✨'],

  // ---- Economy / Wheel of Fortune Settings ----
  defaultCurrency: 'Diamonds',
  startingBalance: 100,

  // ---- Strict Per-Command Media Assignments ----
  // Each command ONLY uses its own assigned image file.
  // If a file is missing on disk, the command cleanly falls back to text-only
  // and NEVER borrows another command's image.
  mediaMap: {
    menu: 'media/menu.jpg',
    alive: 'media/alive.jpg',
    song: 'media/song.jpg',
    video: 'media/video.jpg',
    owner: 'media/owner.jpg',
  },

  // ---- Default Toggle States ----
  defaults: {
    alwaysOnline: false,
    alwaysOffline: false,
    autoCrown: false,
    autoStatus: false,
    autoTyping: false,
    autoRecording: false,
    autoReact: false,
    autoChannelReact: false,
    antiDelete: false,
    antiDeleteStatus: false,
    antiBlock: false,
  },

  // ---- Helpers ----
  normalizePhoneDigits,
  normalizedOwnerDigits,
  normalizedBotDigits,
};
