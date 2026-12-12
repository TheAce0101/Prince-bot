const { describe, it } = require('node:test');
const assert = require('node:assert/strict');
const fs = require('fs');
const os = require('os');
const path = require('path');

const settings = require('../settings');
const { StateStore } = require('../src/store/stateStore');
const { createCommandRegistry } = require('../src/commands/registry');
const { createBotEngine } = require('../src/botEngine');

const PROJECT_ROOT = path.join(__dirname, '..');

function createHarness() {
  const tmpDir = fs.mkdtempSync(path.join(os.tmpdir(), 'prince-md-test-'));
  const store = new StateStore(settings, tmpDir);

  const sentMessages = [];
  const presenceUpdates = [];
  const readReceipts = [];

  const mockSock = {
    async sendMessage(jid, content, options = {}) {
      const id = `msg_${sentMessages.length + 1}`;
      const record = { jid, content, options, key: { id, remoteJid: jid, fromMe: true } };
      sentMessages.push(record);
      return { key: record.key };
    },
    async sendPresenceUpdate(type, jid) {
      presenceUpdates.push({ type, jid });
    },
    async readMessages(keys) {
      readReceipts.push(...keys);
    },
    async requestPairingCode(digits) {
      return `PRNC${digits.slice(-4)}`;
    },
  };

  const mockDownloadMedia = async (_mediaObj, type) =>
    Buffer.from(`decrypted-${type}-payload`);

  const mockMediaFetchers = {
    async searchYouTube(query) {
      return {
        title: `Track for ${query}`,
        timestamp: '3:45',
        url: 'https://youtube.com/watch?v=dQw4w9WgXcQ',
        author: { name: 'Diamond Audio' },
      };
    },
    async downloadStreamBuffer(_url, opts) {
      return Buffer.from(`stream-${opts.filter}`);
    },
  };

  const registry = createCommandRegistry({
    downloadMedia: mockDownloadMedia,
    startedAt: Date.now() - 65000,
    baseDir: PROJECT_ROOT,
    mediaFetchers: mockMediaFetchers,
    loveStepDelayMs: 0,
    fortuneStepDelayMs: 0,
    rng: () => 0.1,
  });

  const engine = createBotEngine({
    settings,
    store,
    registry,
    downloadMedia: mockDownloadMedia,
  });

  const sendText = async (text, { fromOwner = true, sender = '263770001111@s.whatsapp.net', chat = '123456@s.whatsapp.net', id } = {}) => {
    const msg = {
      key: {
        id: id || `in_${Date.now()}_${Math.random()}`,
        remoteJid: chat,
        fromMe: false,
        participant: fromOwner ? '263717388728@s.whatsapp.net' : sender,
      },
      pushName: fromOwner ? 'Prince Tapfuma' : 'Guest User',
      message: { conversation: text },
    };
    return engine.handleIncomingMessage(mockSock, msg);
  };

  return {
    tmpDir,
    store,
    mockSock,
    sentMessages,
    presenceUpdates,
    readReceipts,
    registry,
    engine,
    sendText,
  };
}

describe('PRINCE-MD WhatsApp Bot Suite', () => {
  it('verifies core identity and settings.js defaults', () => {
    assert.equal(settings.botName, 'PRINCE-MD');
    assert.equal(settings.brandTagline, 'Diamond Tech Core');
    assert.equal(settings.ownerName, 'Prince Tapfuma');
    assert.equal(settings.botNumber, '0782860374');
    assert.equal(settings.ownerNumber, '0717388728');
    assert.equal(settings.prefix, '.');
    assert.equal(settings.privateMode, false);
  });

  it('enforces strict per-command image assignments and text fallback without cross-mixing', async () => {
    const { sendText, sentMessages } = createHarness();

    const ownerBuf = fs.readFileSync(path.join(PROJECT_ROOT, 'media/owner.jpg'));
    const aliveBuf = fs.readFileSync(path.join(PROJECT_ROOT, 'media/alive.jpg'));
    const songBuf = fs.readFileSync(path.join(PROJECT_ROOT, 'media/song.jpg'));

    await sendText('.owner');
    const ownerMsg = sentMessages.at(-1);
    assert.ok(Buffer.isBuffer(ownerMsg.content.image));
    assert.equal(Buffer.compare(ownerMsg.content.image, ownerBuf), 0);
    assert.match(ownerMsg.content.caption, /Prince Tapfuma/);
    assert.match(ownerMsg.content.caption, /0717388728/);

    await sendText('.alive');
    const aliveMsg = sentMessages.at(-1);
    assert.ok(Buffer.isBuffer(aliveMsg.content.image));
    assert.equal(Buffer.compare(aliveMsg.content.image, aliveBuf), 0);
    assert.match(aliveMsg.content.caption, /Online/);
    assert.match(aliveMsg.content.caption, /ms/);

    await sendText('.song Diamond Core');
    const songPreview = sentMessages.at(-2);
    const songAudio = sentMessages.at(-1);
    assert.ok(Buffer.isBuffer(songPreview.content.image));
    assert.equal(Buffer.compare(songPreview.content.image, songBuf), 0);
    assert.ok(Buffer.isBuffer(songAudio.content.audio));

    // .menu and .video do not have separate attached images -> must use clean text fallback, never borrowing another command's image
    await sendText('.menu');
    const menuMsg = sentMessages.at(-1);
    assert.equal(menuMsg.content.image, undefined);
    assert.match(menuMsg.content.text, /PRINCE-MD/);
    assert.match(menuMsg.content.text, /Diamond Tech Core/);
    assert.match(menuMsg.content.text, /Prince Tapfuma/);

    await sendText('.video Diamond Core');
    const videoPreview = sentMessages.at(-2);
    assert.equal(videoPreview.content.image, undefined);
    assert.match(videoPreview.content.text, /VIDEO/);
  });

  it('enforces .private on/off and .ban/.unban middleware silently', async () => {
    const { sendText, sentMessages, store } = createHarness();

    // Public mode allows guest to run .alive
    await sendText('.alive', { fromOwner: false });
    assert.equal(sentMessages.length, 1);

    // Non-owner cannot toggle .private
    await sendText('.private on', { fromOwner: false });
    assert.equal(store.config.privateMode, false);
    assert.match(sentMessages.at(-1).content.text, /restricted to the bot owner/i);

    // Owner enables private mode
    await sendText('.private on', { fromOwner: true });
    assert.equal(store.config.privateMode, true);

    const beforeCount = sentMessages.length;
    // Unauthorized guest commands (.give, .fortune, .song, .video) are silently ignored
    for (const cmd of ['.give 0712345678 10', '.fortune', '.song hello', '.video hello']) {
      const res = await sendText(cmd, { fromOwner: false });
      assert.equal(res.blocked, true);
      assert.equal(res.reason, 'private_mode');
    }
    assert.equal(sentMessages.length, beforeCount);

    // Owner still works in private mode
    await sendText('.fortune', { fromOwner: true });
    assert.ok(sentMessages.length > beforeCount);

    // Test ban/unban in public mode
    await sendText('.private off', { fromOwner: true });
    await sendText('.ban 0770001111', { fromOwner: true });
    const countAfterBan = sentMessages.length;
    const bannedRes = await sendText('.alive', { fromOwner: false, sender: '263770001111@s.whatsapp.net' });
    assert.equal(bannedRes.blocked, true);
    assert.equal(bannedRes.reason, 'banned');
    assert.equal(sentMessages.length, countAfterBan);

    await sendText('.unban 0770001111', { fromOwner: true });
    const countAfterUnban = sentMessages.length;
    await sendText('.alive', { fromOwner: false, sender: '263770001111@s.whatsapp.net' });
    assert.equal(sentMessages.length, countAfterUnban + 1);
  });

  it('toggles alwaysonline and alwaysoffline mutually exclusively and covers owner toggles', async () => {
    const { sendText, store, presenceUpdates, sentMessages } = createHarness();

    await sendText('.alwaysonline on');
    assert.equal(store.config.alwaysOnline, true);
    assert.equal(store.config.alwaysOffline, false);
    assert.equal(presenceUpdates.at(-1).type, 'available');

    await sendText('.alwaysoffline on');
    assert.equal(store.config.alwaysOffline, true);
    assert.equal(store.config.alwaysOnline, false);
    assert.equal(presenceUpdates.at(-1).type, 'unavailable');

    await sendText('.alwaysonline on');
    assert.equal(store.config.alwaysOnline, true);
    assert.equal(store.config.alwaysOffline, false);

    for (const cmd of [
      '.autocrown on',
      '.autostatus on',
      '.autotyping on',
      '.autorecording on',
      '.autoreact on',
      '.autochannelreact on',
      '.antidelete on',
      '.antideletestatus on',
      '.antiblock on',
    ]) {
      await sendText(cmd);
    }

    assert.equal(store.config.autoCrown, true);
    assert.equal(store.config.autoStatus, true);
    assert.equal(store.config.autoTyping, true);
    assert.equal(store.config.autoRecording, true);
    assert.equal(store.config.autoReact, true);
    assert.equal(store.config.autoChannelReact, true);
    assert.equal(store.config.antiDelete, true);
    assert.equal(store.config.antiDeleteStatus, true);
    assert.equal(store.config.antiBlock, true);

    await sendText('.pair 0782860374');
    assert.match(sentMessages.at(-1).content.text, /PRNC-0374/);
  });

  it('executes .love 5-stage live message edits and reacts with ❤️', async () => {
    const { sendText, sentMessages } = createHarness();
    await sendText('.love Prince | Queen');

    const recent = sentMessages.slice(-6);
    assert.equal(recent[0].content.text, 'I am in love with you... 💓');
    assert.equal(recent[1].content.text, 'I really, really do... 💖');
    assert.equal(recent[2].content.text, 'I am yours... 💘');
    assert.equal(recent[3].content.text, 'Prince ❤️ Queen');
    assert.equal(recent[4].content.text, 'I love you forever, Queen 💞✨');
    assert.ok(recent[1].content.edit);
    assert.equal(recent[5].content.react.text, '❤️');
  });

  it('executes .fortune / .spin and persists player data in fortune.json', async () => {
    const { sendText, store, sentMessages } = createHarness();
    await sendText('.fortune');
    await sendText('.spin');

    const player = store.getPlayer('263717388728@s.whatsapp.net');
    assert.equal(player.spins, 2);
    assert.ok(player.balance > 100);
    assert.ok(fs.existsSync(store.fortuneFile));
    assert.match(sentMessages.at(-1).content.text, /WHEEL OF FORTUNE/);
  });

  it('unlocks View-Once via .vv and .silentsavevv, saves status via .silentsavestatus, and runs .antidelete without exposing source', async () => {
    const { engine, mockSock, sentMessages, readReceipts, store, sendText } = createHarness();

    await sendText('.antidelete on');
    await sendText('.antideletestatus on');

    // View-Once reveal in chat (.vv)
    await engine.handleIncomingMessage(mockSock, {
      key: { id: 'vv_cmd_1', remoteJid: 'group@g.us', participant: '263717388728@s.whatsapp.net' },
      message: {
        extendedTextMessage: {
          text: '.vv',
          contextInfo: {
            quotedMessage: {
              viewOnceMessageV2: {
                message: { imageMessage: { caption: 'Secret snap' } },
              },
            },
          },
        },
      },
    });
    assert.equal(sentMessages.at(-1).jid, 'group@g.us');
    assert.match(sentMessages.at(-1).content.caption, /View-Once Unlocked/);

    // Silent View-Once save to owner DM (.silentsavevv) without read receipts
    const receiptsBefore = readReceipts.length;
    await engine.handleIncomingMessage(mockSock, {
      key: { id: 'svv_cmd_1', remoteJid: 'group@g.us', participant: '263717388728@s.whatsapp.net' },
      message: {
        extendedTextMessage: {
          text: '.silentsavevv 👀',
          contextInfo: {
            quotedMessage: {
              viewOnceMessageV2: {
                message: { videoMessage: { caption: 'Private vid' } },
              },
            },
          },
        },
      },
    });
    assert.equal(sentMessages.at(-1).jid, '263717388728@s.whatsapp.net');
    assert.match(sentMessages.at(-1).content.caption, /Silent View-Once Vault/);
    assert.equal(readReceipts.length, receiptsBefore);

    // Silent Status Save (.silentsavestatus)
    await engine.handleIncomingMessage(mockSock, {
      key: { id: 'sss_cmd_1', remoteJid: '263717388728@s.whatsapp.net', fromMe: true },
      message: {
        extendedTextMessage: {
          text: '.silentsavestatus',
          contextInfo: {
            quotedMessage: {
              imageMessage: { caption: 'Status photo' },
            },
          },
        },
      },
    });
    assert.equal(sentMessages.at(-1).jid, '263717388728@s.whatsapp.net');
    assert.match(sentMessages.at(-1).content.caption, /Silent Status Save/);

    // Anti-delete forwards cleanly to owner DM without exposing original sender JID/name
    await engine.handleIncomingMessage(mockSock, {
      key: { id: 'victim_msg_99', remoteJid: 'secretgroup@g.us', participant: '263779998888@s.whatsapp.net' },
      pushName: 'HiddenSenderName',
      message: { conversation: 'Deleted confidential text' },
    });
    await engine.handleIncomingMessage(mockSock, {
      key: { id: 'revoke_1', remoteJid: 'secretgroup@g.us', participant: '263779998888@s.whatsapp.net' },
      message: {
        protocolMessage: {
          type: 0,
          key: { id: 'victim_msg_99', remoteJid: 'secretgroup@g.us' },
        },
      },
    });
    const recovered = sentMessages.at(-1);
    assert.equal(recovered.jid, '263717388728@s.whatsapp.net');
    assert.match(recovered.content.text, /Deleted confidential text/);
    assert.equal(recovered.content.text.includes('HiddenSenderName'), false);
    assert.equal(recovered.content.text.includes('263779998888'), false);
    assert.equal(recovered.content.text.includes('secretgroup'), false);

    // Anti-delete status alert
    await engine.handleIncomingMessage(mockSock, {
      key: { id: 'status_msg_55', remoteJid: 'status@broadcast', participant: '263771112222@s.whatsapp.net' },
      message: { conversation: 'Ephemeral status text' },
    });
    await engine.handleMessagesUpdate(mockSock, [
      { key: { id: 'status_msg_55', remoteJid: 'status@broadcast' }, update: { message: null } },
    ]);
    assert.match(sentMessages.at(-1).content.text, /Anti-Delete Status Alert/);
    assert.match(sentMessages.at(-1).content.text, /Ephemeral status text/);
    assert.equal(store.config.antiDelete, true);
  });

  it('handles .autocrown, .autochannelreact, .antiblock, .give, .balance, and alwaysOffline suppression', async () => {
    const { engine, mockSock, sentMessages, readReceipts, store, sendText } = createHarness();

    await sendText('.autocrown on');
    await sendText('.autochannelreact on');
    await sendText('.autostatus on');
    await sendText('.antiblock on');

    // Owner message triggers 👑 reaction
    await engine.handleIncomingMessage(mockSock, {
      key: { id: 'owner_hi', remoteJid: 'group@g.us', participant: '263717388728@s.whatsapp.net' },
      message: { conversation: 'hello team' },
    });
    assert.equal(sentMessages.at(-1).content.react.text, '👑');

    // Channel message triggers configured emoji reaction
    await engine.handleIncomingMessage(mockSock, {
      key: { id: 'chan_post_1', remoteJid: settings.channelJid },
      message: { conversation: 'New Diamond Tech Core release!' },
    });
    assert.ok(settings.autoChannelReactEmojis.includes(sentMessages.at(-1).content.react.text));

    // alwaysOffline suppresses status read receipts
    await sendText('.alwaysoffline on');
    const receiptsBefore = readReceipts.length;
    await engine.handleIncomingMessage(mockSock, {
      key: { id: 'status_stealth_1', remoteJid: 'status@broadcast', participant: '263771234567@s.whatsapp.net' },
      message: { conversation: 'Stealth status' },
    });
    assert.equal(readReceipts.length, receiptsBefore);

    // Blocklist update event alerts owner when antiblock is ON
    await engine.handleBlocklistUpdate(mockSock, {
      type: 'add',
      blocklist: ['263779990000@s.whatsapp.net'],
    });
    assert.match(sentMessages.at(-1).content.text, /Anti-Block Update/);
    assert.deepEqual(store.blocklist.blockedJids, ['263779990000@s.whatsapp.net']);

    // .give transfers Diamonds cleanly and .balance reports it
    await sendText('.give 0775554444 40');
    assert.equal(store.getPlayer('263717388728@s.whatsapp.net').balance, 60);
    assert.equal(store.getPlayer('263775554444@s.whatsapp.net').balance, 140);
    await sendText('.balance');
    assert.match(sentMessages.at(-1).content.text, /60 Diamonds/);
  });
});
