const fs = require('fs');
const path = require('path');

/**
 * Resolve the exact image assigned to a specific command.
 * STRICT RULE:
 *  - Never substitutes another command's image.
 *  - Returns { exists: false, filePath: null, buffer: null } when missing
 *    so the caller falls back cleanly to text-only output.
 */
function resolveCommandImage(commandKey, settings, baseDir = path.join(__dirname, '..', '..')) {
  const relativePath = settings?.mediaMap?.[commandKey];
  if (!relativePath) {
    return { exists: false, filePath: null, buffer: null };
  }
  const fullPath = path.isAbsolute(relativePath)
    ? relativePath
    : path.join(baseDir, relativePath);

  if (!fs.existsSync(fullPath)) {
    return { exists: false, filePath: fullPath, buffer: null };
  }

  try {
    const stat = fs.statSync(fullPath);
    if (!stat.isFile() || stat.size === 0) {
      return { exists: false, filePath: fullPath, buffer: null };
    }
    const buffer = fs.readFileSync(fullPath);
    return { exists: true, filePath: fullPath, buffer };
  } catch (_) {
    return { exists: false, filePath: fullPath, buffer: null };
  }
}

/**
 * Send command output with its strictly assigned image, or text fallback if missing.
 */
async function sendCommandWithMedia(
  sock,
  jid,
  commandKey,
  caption,
  quoted,
  settings,
  baseDir = path.join(__dirname, '..', '..')
) {
  const resolved = resolveCommandImage(commandKey, settings, baseDir);
  const options = quoted ? { quoted } : {};

  if (resolved.exists && resolved.buffer) {
    return sock.sendMessage(
      jid,
      {
        image: resolved.buffer,
        caption,
      },
      options
    );
  }

  return sock.sendMessage(
    jid,
    {
      text: caption,
    },
    options
  );
}

/**
 * Unwrap ephemeral / view-once message wrappers from Baileys message objects.
 */
function unwrapMessageContent(message) {
  if (!message || typeof message !== 'object') return null;
  if (message.ephemeralMessage?.message) {
    return unwrapMessageContent(message.ephemeralMessage.message);
  }
  if (message.viewOnceMessage?.message) {
    return unwrapMessageContent(message.viewOnceMessage.message);
  }
  if (message.viewOnceMessageV2?.message) {
    return unwrapMessageContent(message.viewOnceMessageV2.message);
  }
  if (message.viewOnceMessageV2Extension?.message) {
    return unwrapMessageContent(message.viewOnceMessageV2Extension.message);
  }
  return message;
}

function isViewOnceMessage(message) {
  if (!message || typeof message !== 'object') return false;
  if (
    message.viewOnceMessage ||
    message.viewOnceMessageV2 ||
    message.viewOnceMessageV2Extension
  ) {
    return true;
  }
  if (message.ephemeralMessage?.message) {
    return isViewOnceMessage(message.ephemeralMessage.message);
  }
  return Boolean(
    message.imageMessage?.viewOnce ||
      message.videoMessage?.viewOnce ||
      message.audioMessage?.viewOnce
  );
}

function extractTextFromMessage(message) {
  const inner = unwrapMessageContent(message);
  if (!inner) return '';
  return (
    inner.conversation ||
    inner.extendedTextMessage?.text ||
    inner.imageMessage?.caption ||
    inner.videoMessage?.caption ||
    inner.documentMessage?.caption ||
    ''
  );
}

function formatUptime(ms) {
  const totalSeconds = Math.max(0, Math.floor(ms / 1000));
  const days = Math.floor(totalSeconds / 86400);
  const hours = Math.floor((totalSeconds % 86400) / 3600);
  const minutes = Math.floor((totalSeconds % 3600) / 60);
  const seconds = totalSeconds % 60;

  const parts = [];
  if (days > 0) parts.push(`${days}d`);
  if (hours > 0 || days > 0) parts.push(`${hours}h`);
  if (minutes > 0 || hours > 0 || days > 0) parts.push(`${minutes}m`);
  parts.push(`${seconds}s`);
  return parts.join(' ');
}

module.exports = {
  resolveCommandImage,
  sendCommandWithMedia,
  unwrapMessageContent,
  isViewOnceMessage,
  extractTextFromMessage,
  formatUptime,
};
