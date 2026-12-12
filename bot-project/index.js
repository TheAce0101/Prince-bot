const path = require('path');
const pino = require('pino');
const qrcode = require('qrcode-terminal');
const {
  default: makeWASocket,
  useMultiFileAuthState,
  DisconnectReason,
  fetchLatestBaileysVersion,
  downloadContentFromMessage,
} = require('@whiskeysockets/baileys');

const settings = require('./settings');
const { StateStore } = require('./store/stateStore');
const { createCommandRegistry } = require('./commands/registry');
const { createBotEngine } = require('./src/botEngine');

async function downloadBaileysMedia(mediaObj, mediaType) {
  const stream = await downloadContentFromMessage(mediaObj, mediaType);
  const chunks = [];
  for await (const chunk of stream) {
    chunks.push(chunk);
  }
  return Buffer.concat(chunks);
}

async function startPrinceMdBot() {
  const startedAt = Date.now();
  const baseDir = __dirname;
  const store = new StateStore(settings, path.join(baseDir, 'data'));

  const registry = createCommandRegistry({
    downloadMedia: downloadBaileysMedia,
    startedAt,
    baseDir,
  });

  const engine = createBotEngine({
    settings,
    store,
    registry,
    downloadMedia: downloadBaileysMedia,
  });

  const authDir = path.join(baseDir, 'auth_info');
  const { state, saveCreds } = await useMultiFileAuthState(authDir);
  const { version } = await fetchLatestBaileysVersion();

  const usePairingCode = process.argv.includes('--pair') || process.env.PAIRING_MODE === 'true';

  const sock = makeWASocket({
    version,
    logger: pino({ level: 'silent' }),
    printQRInTerminal: !usePairingCode,
    auth: state,
    browser: ['PRINCE-MD', 'Chrome', '1.0.0'],
    markOnlineOnConnect: store.config.alwaysOnline && !store.config.alwaysOffline,
    syncFullHistory: false,
  });

  // Optional CLI pairing code on first boot
  if (usePairingCode && !sock.authState.creds.registered) {
    const rawNum = process.env.PAIR_NUMBER || settings.botNumber;
    const digits = settings.normalizePhoneDigits(rawNum, settings.countryCode);
    setTimeout(async () => {
      try {
        const code = await sock.requestPairingCode(digits);
        const formatted = String(code || '').match(/.{1,4}/g)?.join('-') || code;
        console.log(`\n💎 [PRINCE-MD] Pairing Code for +${digits}: ${formatted}\n`);
      } catch (err) {
        console.error('Failed to request pairing code:', err.message);
      }
    }, 3000);
  }

  sock.ev.on('creds.update', saveCreds);

  let presenceTimer = null;

  sock.ev.on('connection.update', async (update) => {
    const { connection, lastDisconnect, qr } = update;
    if (qr && !usePairingCode) {
      console.log('\n💎 Scan this QR code in WhatsApp -> Linked Devices:');
      qrcode.generate(qr, { small: true });
    }

    if (connection === 'open') {
      console.log(
        `\n💎 ${settings.botName} (${settings.brandTagline}) connected! Owner: ${settings.ownerName} (${settings.ownerNumber})`
      );

      if (presenceTimer) clearInterval(presenceTimer);
      presenceTimer = setInterval(async () => {
        try {
          if (store.config.alwaysOffline) {
            await sock.sendPresenceUpdate('unavailable');
          } else if (store.config.alwaysOnline) {
            await sock.sendPresenceUpdate('available');
          }
        } catch (_) {
          // Ignore transient presence errors
        }
      }, 25000);
    }

    if (connection === 'close') {
      if (presenceTimer) clearInterval(presenceTimer);
      const statusCode = lastDisconnect?.error?.output?.statusCode;
      const shouldReconnect = statusCode !== DisconnectReason.loggedOut;
      console.log(`Connection closed (code ${statusCode}). Reconnecting: ${shouldReconnect}`);
      if (shouldReconnect) {
        setTimeout(() => startPrinceMdBot(), 3000);
      }
    }
  });

  sock.ev.on('messages.upsert', async ({ messages, type }) => {
    if (type !== 'notify' && type !== 'append') return;
    for (const msg of messages || []) {
      try {
        await engine.handleIncomingMessage(sock, msg);
      } catch (err) {
        console.error('Error handling message:', err);
      }
    }
  });

  sock.ev.on('messages.update', async (updates) => {
    try {
      await engine.handleMessagesUpdate(sock, updates);
    } catch (err) {
      console.error('Error handling message update:', err);
    }
  });

  sock.ev.on('blocklist.update', async (event) => {
    try {
      await engine.handleBlocklistUpdate(sock, event);
    } catch (err) {
      console.error('Error handling blocklist update:', err);
    }
  });

  return sock;
}

if (require.main === module) {
  startPrinceMdBot().catch((err) => {
    console.error('Fatal PRINCE-MD startup error:', err);
    process.exit(1);
  });
}

module.exports = { startPrinceMdBot };
