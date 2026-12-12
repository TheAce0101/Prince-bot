const {
  extractTargetJid,
  getPrimaryOwnerJid,
  normalizeToJid,
} = require('../middleware/accessControl');
const {
  unwrapMessageContent,
  isViewOnceMessage,
} = require('../utils/media');

function parseOnOff(arg, current) {
  const normalized = String(arg || '').trim().toLowerCase();
  if (normalized === 'on' || normalized === 'enable' || normalized === 'true' || normalized === '1') {
    return true;
  }
  if (normalized === 'off' || normalized === 'disable' || normalized === 'false' || normalized === '0') {
    return false;
  }
  if (!normalized) {
    return !current;
  }
  return null;
}

async function handleBooleanToggle({
  sock,
  chatJid,
  quoted,
  args,
  store,
  key,
  label,
  extraNote = '',
  onChanged,
}) {
  const next = parseOnOff(args[0], store.config[key]);
  if (next === null) {
    return sock.sendMessage(
      chatJid,
      { text: `Usage: .${key.toLowerCase()} on | off` },
      { quoted }
    );
  }
  store.setToggle(key, next);
  if (typeof onChanged === 'function') {
    await onChanged(next);
  }
  const badge = next ? 'ON ✅' : 'OFF ❌';
  const note = extraNote ? `\n${extraNote}` : '';
  return sock.sendMessage(
    chatJid,
    { text: `💎 *PRINCE-MD* | *${label}*: *${badge}*${note}` },
    { quoted }
  );
}

async function downloadViewOnceMedia(quotedMsg, downloadMediaFn) {
  const unwrapped = unwrapMessageContent(quotedMsg);
  if (!unwrapped) return null;

  if (unwrapped.imageMessage) {
    const buffer = await downloadMediaFn(unwrapped.imageMessage, 'image');
    return {
      type: 'image',
      buffer,
      caption: unwrapped.imageMessage.caption || '',
      mimetype: unwrapped.imageMessage.mimetype || 'image/jpeg',
    };
  }
  if (unwrapped.videoMessage) {
    const buffer = await downloadMediaFn(unwrapped.videoMessage, 'video');
    return {
      type: 'video',
      buffer,
      caption: unwrapped.videoMessage.caption || '',
      mimetype: unwrapped.videoMessage.mimetype || 'video/mp4',
    };
  }
  if (unwrapped.audioMessage) {
    const buffer = await downloadMediaFn(unwrapped.audioMessage, 'audio');
    return {
      type: 'audio',
      buffer,
      mimetype: unwrapped.audioMessage.mimetype || 'audio/mp4',
      ptt: Boolean(unwrapped.audioMessage.ptt),
    };
  }
  return null;
}

function getQuotedContext(msg) {
  const inner = unwrapMessageContent(msg?.message);
  if (!inner) return {};
  return (
    inner.extendedTextMessage?.contextInfo ||
    inner.imageMessage?.contextInfo ||
    inner.videoMessage?.contextInfo ||
    inner.audioMessage?.contextInfo ||
    inner.documentMessage?.contextInfo ||
    {}
  );
}

async function extractStatusMedia(quotedMessage, downloadMediaFn) {
  const inner = unwrapMessageContent(quotedMessage);
  if (!inner) return null;

  if (inner.imageMessage) {
    const buffer = await downloadMediaFn(inner.imageMessage, 'image');
    return { type: 'image', buffer, caption: inner.imageMessage.caption || '' };
  }
  if (inner.videoMessage) {
    const buffer = await downloadMediaFn(inner.videoMessage, 'video');
    return { type: 'video', buffer, caption: inner.videoMessage.caption || '' };
  }
  if (inner.audioMessage) {
    const buffer = await downloadMediaFn(inner.audioMessage, 'audio');
    return { type: 'audio', buffer, caption: '' };
  }
  if (inner.extendedTextMessage?.text || inner.conversation) {
    return {
      type: 'text',
      text: inner.extendedTextMessage?.text || inner.conversation,
    };
  }
  return null;
}

/**
 * Cleanly forwards a deleted message to the owner's DM without exposing the original source.
 */
async function forwardDeletedMessageCleanly(sock, cachedMsg, settings, downloadMediaFn) {
  const ownerJid = getPrimaryOwnerJid(settings);
  if (!ownerJid || !cachedMsg?.message) return false;

  const inner = unwrapMessageContent(cachedMsg.message);
  if (!inner) return false;

  const header = '💎 *PRINCE-MD Anti-Delete Recovery*\nRecovered deleted content:';

  if (inner.conversation || inner.extendedTextMessage?.text) {
    const text = inner.conversation || inner.extendedTextMessage.text;
    await sock.sendMessage(ownerJid, {
      text: `${header}\n\n${text}`,
    });
    return true;
  }

  if (inner.imageMessage) {
    const buffer = await downloadMediaFn(inner.imageMessage, 'image');
    await sock.sendMessage(ownerJid, {
      image: buffer,
      caption: `${header}${inner.imageMessage.caption ? `\n\n${inner.imageMessage.caption}` : ''}`,
    });
    return true;
  }

  if (inner.videoMessage) {
    const buffer = await downloadMediaFn(inner.videoMessage, 'video');
    await sock.sendMessage(ownerJid, {
      video: buffer,
      caption: `${header}${inner.videoMessage.caption ? `\n\n${inner.videoMessage.caption}` : ''}`,
    });
    return true;
  }

  if (inner.audioMessage) {
    const buffer = await downloadMediaFn(inner.audioMessage, 'audio');
    await sock.sendMessage(ownerJid, { text: header });
    await sock.sendMessage(ownerJid, {
      audio: buffer,
      mimetype: inner.audioMessage.mimetype || 'audio/mp4',
      ptt: Boolean(inner.audioMessage.ptt),
    });
    return true;
  }

  if (inner.stickerMessage) {
    const buffer = await downloadMediaFn(inner.stickerMessage, 'sticker');
    await sock.sendMessage(ownerJid, { text: header });
    await sock.sendMessage(ownerJid, { sticker: buffer });
    return true;
  }

  return false;
}

/**
 * Forward a deleted WhatsApp status update to owner's DM.
 */
async function forwardDeletedStatusCleanly(sock, cachedStatus, settings, downloadMediaFn) {
  const ownerJid = getPrimaryOwnerJid(settings);
  if (!ownerJid || !cachedStatus?.message) return false;

  const extracted = await extractStatusMedia(cachedStatus.message, downloadMediaFn);
  if (!extracted) return false;

  const header = '💎 *PRINCE-MD Anti-Delete Status Alert*\nA status update was deleted:';
  if (extracted.type === 'text') {
    await sock.sendMessage(ownerJid, { text: `${header}\n\n${extracted.text}` });
    return true;
  }
  if (extracted.type === 'image') {
    await sock.sendMessage(ownerJid, {
      image: extracted.buffer,
      caption: `${header}${extracted.caption ? `\n\n${extracted.caption}` : ''}`,
    });
    return true;
  }
  if (extracted.type === 'video') {
    await sock.sendMessage(ownerJid, {
      video: extracted.buffer,
      caption: `${header}${extracted.caption ? `\n\n${extracted.caption}` : ''}`,
    });
    return true;
  }
  if (extracted.type === 'audio') {
    await sock.sendMessage(ownerJid, { text: header });
    await sock.sendMessage(ownerJid, { audio: extracted.buffer, mimetype: 'audio/mp4' });
    return true;
  }
  return false;
}

function createOwnerCommands({ downloadMedia }) {
  return {
    alwaysonline: {
      category: 'Owner',
      ownerOnly: true,
      description: 'Keep bot presence permanently available (disables alwaysoffline).',
      async execute(ctx) {
        return handleBooleanToggle({
          ...ctx,
          key: 'alwaysOnline',
          label: 'Always Online',
          extraNote: ctx.args[0]?.toLowerCase() === 'on' || !ctx.store.config.alwaysOnline
            ? 'Always Offline automatically turned OFF.'
            : '',
          onChanged: async (enabled) => {
            if (enabled && typeof ctx.sock.sendPresenceUpdate === 'function') {
              await ctx.sock.sendPresenceUpdate('available', ctx.chatJid);
            }
          },
        });
      },
    },

    alwaysoffline: {
      category: 'Owner',
      ownerOnly: true,
      description: 'Hide online status, last seen, read receipts, and status-view receipts (disables alwaysonline).',
      async execute(ctx) {
        return handleBooleanToggle({
          ...ctx,
          key: 'alwaysOffline',
          label: 'Always Offline (Stealth)',
          extraNote:
            'Online status, read receipts, and status-view receipts suppressed; Always Online turned OFF.',
          onChanged: async (enabled) => {
            if (enabled && typeof ctx.sock.sendPresenceUpdate === 'function') {
              await ctx.sock.sendPresenceUpdate('unavailable', ctx.chatJid);
            }
          },
        });
      },
    },

    autocrown: {
      category: 'Owner',
      ownerOnly: true,
      description: 'Auto-react with 👑 on owner messages.',
      async execute(ctx) {
        return handleBooleanToggle({ ...ctx, key: 'autoCrown', label: 'Auto Crown (👑)' });
      },
    },

    autostatus: {
      category: 'Owner',
      ownerOnly: true,
      description: 'Toggle automatic WhatsApp status viewing.',
      async execute(ctx) {
        return handleBooleanToggle({ ...ctx, key: 'autoStatus', label: 'Auto Status View' });
      },
    },

    autotyping: {
      category: 'Owner',
      ownerOnly: true,
      description: 'Toggle fake typing (composing) presence.',
      async execute(ctx) {
        return handleBooleanToggle({ ...ctx, key: 'autoTyping', label: 'Auto Typing' });
      },
    },

    autorecording: {
      category: 'Owner',
      ownerOnly: true,
      description: 'Toggle fake recording presence.',
      async execute(ctx) {
        return handleBooleanToggle({ ...ctx, key: 'autoRecording', label: 'Auto Recording' });
      },
    },

    autoreact: {
      category: 'Owner',
      ownerOnly: true,
      description: 'Toggle automatic emoji reactions on incoming messages.',
      async execute(ctx) {
        return handleBooleanToggle({ ...ctx, key: 'autoReact', label: 'Auto React' });
      },
    },

    autochannelreact: {
      category: 'Owner',
      ownerOnly: true,
      description: 'Auto-react to posts in configured channel JID.',
      async execute(ctx) {
        return handleBooleanToggle({
          ...ctx,
          key: 'autoChannelReact',
          label: 'Auto Channel React',
          extraNote: `Target Channel: ${ctx.settings.channelJid}\nEmojis: ${(ctx.settings.autoChannelReactEmojis || []).join(' ')}`,
        });
      },
    },

    antidelete: {
      category: 'Owner',
      ownerOnly: true,
      description: 'Forward deleted messages to owner DM cleanly without exposing source.',
      async execute(ctx) {
        return handleBooleanToggle({
          ...ctx,
          key: 'antiDelete',
          label: 'Anti-Delete Recovery',
        });
      },
    },

    antideletestatus: {
      category: 'Owner',
      ownerOnly: true,
      description: 'Alert and forward deleted statuses to owner DM.',
      async execute(ctx) {
        return handleBooleanToggle({
          ...ctx,
          key: 'antiDeleteStatus',
          label: 'Anti-Delete Status',
        });
      },
    },

    silentsavestatus: {
      category: 'Owner',
      ownerOnly: true,
      description: 'Reply to a status to silently save/forward it to owner DM without read receipts.',
      async execute({ sock, msg, chatJid, settings, store }) {
        const contextInfo = getQuotedContext(msg);
        const quotedMsg = contextInfo.quotedMessage;
        const cached = contextInfo.stanzaId ? store.getCachedStatus(contextInfo.stanzaId) : null;
        const sourceMessage = quotedMsg || cached?.message;

        if (!sourceMessage) {
          return sock.sendMessage(
            chatJid,
            { text: '⚠️ Reply to a WhatsApp status update with *.silentsavestatus*.' },
            { quoted: msg }
          );
        }

        const extracted = await extractStatusMedia(sourceMessage, downloadMedia);
        if (!extracted) {
          return sock.sendMessage(
            chatJid,
            { text: '⚠️ Unable to extract media or text from the replied status.' },
            { quoted: msg }
          );
        }

        const ownerJid = getPrimaryOwnerJid(settings);
        const captionPrefix = '💎 *PRINCE-MD Silent Status Save*';

        if (extracted.type === 'text') {
          await sock.sendMessage(ownerJid, {
            text: `${captionPrefix}\n\n${extracted.text}`,
          });
        } else if (extracted.type === 'image') {
          await sock.sendMessage(ownerJid, {
            image: extracted.buffer,
            caption: `${captionPrefix}${extracted.caption ? `\n\n${extracted.caption}` : ''}`,
          });
        } else if (extracted.type === 'video') {
          await sock.sendMessage(ownerJid, {
            video: extracted.buffer,
            caption: `${captionPrefix}${extracted.caption ? `\n\n${extracted.caption}` : ''}`,
          });
        } else if (extracted.type === 'audio') {
          await sock.sendMessage(ownerJid, {
            audio: extracted.buffer,
            mimetype: 'audio/mp4',
          });
        }

        return { silentSaved: true, target: ownerJid };
      },
    },

    vv: {
      category: 'Owner',
      ownerOnly: true,
      description: 'Reply to View-Once media to unlock and reveal it in the chat.',
      async execute({ sock, msg, chatJid }) {
        const contextInfo = getQuotedContext(msg);
        const quotedMsg = contextInfo.quotedMessage;
        if (!quotedMsg || !isViewOnceMessage(quotedMsg)) {
          return sock.sendMessage(
            chatJid,
            { text: '⚠️ Reply to a *View-Once* image, video, or audio with *.vv*.' },
            { quoted: msg }
          );
        }

        const unlocked = await downloadViewOnceMedia(quotedMsg, downloadMedia);
        if (!unlocked) {
          return sock.sendMessage(
            chatJid,
            { text: '⚠️ Unsupported or empty View-Once media.' },
            { quoted: msg }
          );
        }

        if (unlocked.type === 'image') {
          return sock.sendMessage(
            chatJid,
            {
              image: unlocked.buffer,
              caption: `💎 *PRINCE-MD View-Once Unlocked*${unlocked.caption ? `\n\n${unlocked.caption}` : ''}`,
            },
            { quoted: msg }
          );
        }
        if (unlocked.type === 'video') {
          return sock.sendMessage(
            chatJid,
            {
              video: unlocked.buffer,
              caption: `💎 *PRINCE-MD View-Once Unlocked*${unlocked.caption ? `\n\n${unlocked.caption}` : ''}`,
            },
            { quoted: msg }
          );
        }
        return sock.sendMessage(
          chatJid,
          {
            audio: unlocked.buffer,
            mimetype: unlocked.mimetype,
            ptt: unlocked.ptt,
          },
          { quoted: msg }
        );
      },
    },

    silentsavevv: {
      category: 'Owner',
      ownerOnly: true,
      description: 'Reply to View-Once media to silently unlock and send to owner DM without read receipts.',
      async execute({ sock, msg, chatJid, settings }) {
        const contextInfo = getQuotedContext(msg);
        const quotedMsg = contextInfo.quotedMessage;
        if (!quotedMsg || !isViewOnceMessage(quotedMsg)) {
          return sock.sendMessage(
            chatJid,
            { text: '⚠️ Reply to a *View-Once* media message with *.silentsavevv*.' },
            { quoted: msg }
          );
        }

        const unlocked = await downloadViewOnceMedia(quotedMsg, downloadMedia);
        if (!unlocked) {
          return sock.sendMessage(
            chatJid,
            { text: '⚠️ Could not unlock that View-Once media.' },
            { quoted: msg }
          );
        }

        const ownerJid = getPrimaryOwnerJid(settings);
        const header = '💎 *PRINCE-MD Silent View-Once Vault*';

        if (unlocked.type === 'image') {
          await sock.sendMessage(ownerJid, {
            image: unlocked.buffer,
            caption: `${header}${unlocked.caption ? `\n\n${unlocked.caption}` : ''}`,
          });
        } else if (unlocked.type === 'video') {
          await sock.sendMessage(ownerJid, {
            video: unlocked.buffer,
            caption: `${header}${unlocked.caption ? `\n\n${unlocked.caption}` : ''}`,
          });
        } else {
          await sock.sendMessage(ownerJid, {
            audio: unlocked.buffer,
            mimetype: unlocked.mimetype,
            ptt: unlocked.ptt,
          });
        }

        return { silentSaved: true, target: ownerJid };
      },
    },

    ban: {
      category: 'Owner',
      ownerOnly: true,
      description: 'Ban a user from using the bot (.ban @user|number).',
      async execute({ sock, msg, chatJid, args, store, settings }) {
        const target = extractTargetJid(msg, args, settings);
        if (!target) {
          return sock.sendMessage(
            chatJid,
            { text: '⚠️ Mention, reply to, or provide a phone number: *.ban 0712345678*' },
            { quoted: msg }
          );
        }
        store.banUser(target);
        return sock.sendMessage(
          chatJid,
          { text: `🚫 *PRINCE-MD* | User *@${target.split('@')[0]}* has been *banned*.`, mentions: [target] },
          { quoted: msg }
        );
      },
    },

    unban: {
      category: 'Owner',
      ownerOnly: true,
      description: 'Unban a user so they can use the bot (.unban @user|number).',
      async execute({ sock, msg, chatJid, args, store, settings }) {
        const target = extractTargetJid(msg, args, settings);
        if (!target) {
          return sock.sendMessage(
            chatJid,
            { text: '⚠️ Mention, reply to, or provide a phone number: *.unban 0712345678*' },
            { quoted: msg }
          );
        }
        store.unbanUser(target);
        return sock.sendMessage(
          chatJid,
          { text: `✅ *PRINCE-MD* | User *@${target.split('@')[0]}* has been *unbanned*.`, mentions: [target] },
          { quoted: msg }
        );
      },
    },

    antiblock: {
      category: 'Owner',
      ownerOnly: true,
      description: 'Track and handle block/unblock interaction state cleanly.',
      async execute(ctx) {
        return handleBooleanToggle({
          ...ctx,
          key: 'antiBlock',
          label: 'Anti-Block Guard',
          extraNote: `Tracked blocked contacts: ${ctx.store.blocklist.blockedJids.length}`,
        });
      },
    },

    private: {
      category: 'Owner',
      ownerOnly: true,
      description: 'Switch bot mode between Private (owner/authorized only) and Public.',
      async execute(ctx) {
        return handleBooleanToggle({
          ...ctx,
          key: 'privateMode',
          label: 'Private Mode',
          extraNote:
            ctx.args[0]?.toLowerCase() === 'on' || !ctx.store.config.privateMode
              ? 'Only owner & authorized users can execute commands.'
              : 'Bot is now Public for non-banned users.',
        });
      },
    },

    pair: {
      category: 'Owner',
      ownerOnly: true,
      description: 'Request a WhatsApp pairing code (.pair <phone_number>).',
      async execute({ sock, msg, chatJid, args, settings }) {
        const raw = args[0];
        if (!raw) {
          return sock.sendMessage(
            chatJid,
            { text: '⚠️ Provide a phone number with country code or local prefix: *.pair 263782860374*' },
            { quoted: msg }
          );
        }
        const digits = settings.normalizePhoneDigits(raw, settings.countryCode || '263');
        if (digits.length < 9) {
          return sock.sendMessage(
            chatJid,
            { text: '⚠️ Invalid phone number for pairing code.' },
            { quoted: msg }
          );
        }
        if (typeof sock.requestPairingCode !== 'function') {
          return sock.sendMessage(
            chatJid,
            { text: '⚠️ Pairing code API is unavailable on this socket instance.' },
            { quoted: msg }
          );
        }
        const code = await sock.requestPairingCode(digits);
        const formatted = String(code || '').match(/.{1,4}/g)?.join('-') || code;
        return sock.sendMessage(
          chatJid,
          {
            text:
              `💎 *PRINCE-MD Pairing Code*\n\n` +
              `📱 Target Number: *+${digits}*\n` +
              `🔑 Pairing Code: *${formatted}*\n\n` +
              `_Open WhatsApp → Linked Devices → Link with phone number._`,
          },
          { quoted: msg }
        );
      },
    },
  };
}

module.exports = {
  createOwnerCommands,
  forwardDeletedMessageCleanly,
  forwardDeletedStatusCleanly,
  downloadViewOnceMedia,
  getQuotedContext,
  parseOnOff,
};
