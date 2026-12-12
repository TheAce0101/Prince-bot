const { evaluateAccess, isOwner, getPrimaryOwnerJid } = require('./middleware/accessControl');
const { extractTextFromMessage } = require('./utils/media');
const {
  forwardDeletedMessageCleanly,
  forwardDeletedStatusCleanly,
} = require('./commands/owner');

function createBotEngine({
  settings,
  store,
  registry,
  downloadMedia,
}) {
  function resolveSenderJid(msg) {
    if (msg?.key?.fromMe) {
      return getPrimaryOwnerJid(settings);
    }
    return msg?.key?.participant || msg?.key?.remoteJid || '';
  }

  async function safeSendRead(sock, key) {
    if (store.config.alwaysOffline) return;
    if (typeof sock.readMessages === 'function') {
      await sock.readMessages([key]);
    }
  }

  async function safePresence(sock, chatJid, type) {
    if (store.config.alwaysOffline) return;
    if (typeof sock.sendPresenceUpdate === 'function') {
      await sock.sendPresenceUpdate(type, chatJid);
    }
  }

  async function handleIncomingMessage(sock, msg) {
    if (!msg || !msg.message) return { handled: false };
    const receivedAt = Date.now();
    const chatJid = msg.key?.remoteJid || '';
    const senderJid = resolveSenderJid(msg);
    const fromMe = Boolean(msg.key?.fromMe);
    const pushname = msg.pushName || 'Diamond User';

    // Handle protocolMessage REVOKE (Anti-Delete)
    const proto = msg.message?.protocolMessage;
    if (proto && proto.type === 0 && proto.key?.id) {
      if (chatJid === 'status@broadcast' && store.config.antiDeleteStatus) {
        const cachedStatus = store.getCachedStatus(proto.key.id);
        if (cachedStatus) {
          await forwardDeletedStatusCleanly(sock, cachedStatus, store.config ? settings : settings, downloadMedia);
        }
        return { handled: true, event: 'antiDeleteStatus' };
      }
      if (chatJid !== 'status@broadcast' && store.config.antiDelete) {
        const cachedMsg = store.getCachedMessage(proto.key.id);
        if (cachedMsg) {
          await forwardDeletedMessageCleanly(sock, cachedMsg, settings, downloadMedia);
        }
        return { handled: true, event: 'antiDelete' };
      }
      return { handled: true, event: 'revokeIgnored' };
    }

    // Cache status updates & normal messages for recovery
    if (chatJid === 'status@broadcast') {
      store.cacheStatus(msg);
      if (store.config.autoStatus && !store.config.alwaysOffline) {
        await safeSendRead(sock, msg.key);
      }
      return { handled: true, event: 'status' };
    }

    store.cacheMessage(msg);

    // Auto Channel React
    if (
      store.config.autoChannelReact &&
      chatJid &&
      (chatJid === settings.channelJid || chatJid.endsWith('@newsletter'))
    ) {
      const emojis = settings.autoChannelReactEmojis || ['❤️', '⚡', '👍'];
      const chosen = emojis[Math.floor(Math.random() * emojis.length)] || '❤️';
      await sock.sendMessage(chatJid, {
        react: { text: chosen, key: msg.key },
      });
    }

    // Auto Crown on Owner messages
    if (store.config.autoCrown && isOwner(senderJid, fromMe, settings)) {
      await sock.sendMessage(chatJid, {
        react: { text: '👑', key: msg.key },
      });
    } else if (store.config.autoReact && !fromMe) {
      const emojis = settings.autoReactEmojis || ['⚡', '💎', '🔥'];
      const chosen = emojis[Math.floor(Math.random() * emojis.length)] || '⚡';
      await sock.sendMessage(chatJid, {
        react: { text: chosen, key: msg.key },
      });
    }

    const body = extractTextFromMessage(msg.message).trim();
    const prefix = settings.prefix || '.';
    if (!body || !body.startsWith(prefix)) {
      return { handled: false };
    }

    const withoutPrefix = body.slice(prefix.length).trim();
    if (!withoutPrefix) return { handled: false };

    const spaceIdx = withoutPrefix.search(/\s/);
    const cmdName = (spaceIdx === -1 ? withoutPrefix : withoutPrefix.slice(0, spaceIdx)).toLowerCase();
    const rawArgs = spaceIdx === -1 ? '' : withoutPrefix.slice(spaceIdx + 1).trim();
    const args = rawArgs ? rawArgs.split(/\s+/) : [];

    const command = registry[cmdName];
    if (!command) {
      return { handled: false };
    }

    const access = evaluateAccess({
      senderJid,
      fromMe,
      ownerOnly: Boolean(command.ownerOnly),
      stateConfig: store.config,
      settings,
    });

    if (!access.allowed) {
      if (!access.silent) {
        await sock.sendMessage(
          chatJid,
          { text: '⛔ *PRINCE-MD* | This command is restricted to the bot owner.' },
          { quoted: msg }
        );
      }
      return { handled: true, blocked: true, reason: access.reason };
    }

    // Read receipt & fake presence (suppressed when alwaysOffline is active or silent commands)
    const isSilentCmd = cmdName === 'silentsavevv' || cmdName === 'silentsavestatus';
    if (!isSilentCmd && !store.config.alwaysOffline) {
      if (store.config.autoTyping) {
        await safePresence(sock, chatJid, 'composing');
      } else if (store.config.autoRecording) {
        await safePresence(sock, chatJid, 'recording');
      }
    }

    const result = await command.execute({
      sock,
      msg,
      chatJid,
      senderJid,
      pushname,
      args,
      rawArgs,
      settings,
      store,
      receivedAt,
      registry,
    });

    if (!isSilentCmd && !store.config.alwaysOffline && (store.config.autoTyping || store.config.autoRecording)) {
      await safePresence(sock, chatJid, store.config.alwaysOnline ? 'available' : 'paused');
    }

    return { handled: true, command: cmdName, result };
  }

  async function handleMessagesUpdate(sock, updates) {
    if (!Array.isArray(updates)) return;
    for (const item of updates) {
      const key = item?.key;
      const update = item?.update;
      const isRevoked =
        update?.message === null ||
        update?.messageStubType === 1 ||
        update?.messageStubType === 'REVOKE';
      if (!isRevoked || !key?.id) continue;

      if (key.remoteJid === 'status@broadcast' && store.config.antiDeleteStatus) {
        const cachedStatus = store.getCachedStatus(key.id);
        if (cachedStatus) {
          await forwardDeletedStatusCleanly(sock, cachedStatus, settings, downloadMedia);
        }
      } else if (key.remoteJid !== 'status@broadcast' && store.config.antiDelete) {
        const cachedMsg = store.getCachedMessage(key.id);
        if (cachedMsg) {
          await forwardDeletedMessageCleanly(sock, cachedMsg, settings, downloadMedia);
        }
      }
    }
  }

  async function handleBlocklistUpdate(sock, event) {
    if (!event) return;
    store.recordBlockEvent(event.type || 'update', event.blocklist || []);
    if (store.config.antiBlock) {
      const ownerJid = getPrimaryOwnerJid(settings);
      if (ownerJid) {
        const list = (event.blocklist || []).map((j) => j.split('@')[0]).join(', ') || 'unknown';
        await sock.sendMessage(ownerJid, {
          text: `🛡️ *PRINCE-MD Anti-Block Update*\nEvent: *${event.type || 'update'}*\nContacts: ${list}`,
        });
      }
    }
  }

  return {
    handleIncomingMessage,
    handleMessagesUpdate,
    handleBlocklistUpdate,
  };
}

module.exports = { createBotEngine };
