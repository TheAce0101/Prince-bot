const { sendCommandWithMedia, formatUptime } = require('../utils/media');

function delay(ms) {
  return new Promise((resolve) => setTimeout(resolve, ms));
}

function createGeneralCommands({ getCommandCount, startedAt, baseDir, stepDelayMs = 700 }) {
  return {
    owner: {
      category: 'Bot',
      ownerOnly: false,
      description: 'Display owner contact details (Prince Tapfuma) and bot info.',
      async execute({ sock, msg, chatJid, settings }) {
        const caption =
          `╭━━━〔 *${settings.botName} • OWNER* 〕━━━╮\n` +
          `┃ 👑 *Owner:* ${settings.ownerName}\n` +
          `┃ 📞 *Owner Number:* ${settings.ownerNumber}\n` +
          `┃ 🤖 *Bot Number:* ${settings.botNumber}\n` +
          `┃ 💎 *Core:* ${settings.brandTagline}\n` +
          `┃ ⚙️ *Prefix:* ${settings.prefix}\n` +
          `╰━━━━━━━━━━━━━━━━━━━━━━━━━━━━╯`;

        return sendCommandWithMedia(sock, chatJid, 'owner', caption, msg, settings, baseDir);
      },
    },

    alive: {
      category: 'Bot',
      ownerOnly: false,
      description: 'Show bot online status, runtime, and response speed.',
      async execute({ sock, msg, chatJid, settings, receivedAt }) {
        const uptime = formatUptime(Date.now() - startedAt);
        const speed = Math.max(1, Date.now() - (receivedAt || Date.now()));
        const caption =
          `╭━━━〔 *${settings.botName} • ALIVE* 〕━━━╮\n` +
          `┃ 🟢 *Status:* Online & Operational\n` +
          `┃ 💎 *Tagline:* ${settings.brandTagline}\n` +
          `┃ ⏱️ *Runtime:* ${uptime}\n` +
          `┃ ⚡ *Speed:* ${speed}ms\n` +
          `┃ 👑 *Owner:* ${settings.ownerName}\n` +
          `╰━━━━━━━━━━━━━━━━━━━━━━━━━━━━╯`;

        return sendCommandWithMedia(sock, chatJid, 'alive', caption, msg, settings, baseDir);
      },
    },

    menu: {
      category: 'Bot',
      ownerOnly: false,
      description: 'Display the styled PRINCE-MD command menu.',
      async execute({ sock, msg, chatJid, settings, store, pushname, receivedAt, registry }) {
        const uptime = formatUptime(Date.now() - startedAt);
        const speed = Math.max(1, Date.now() - (receivedAt || Date.now()));
        const modeLabel = store.config.privateMode ? 'Private 🔒' : 'Public 🌐';
        const commandCount = getCommandCount();
        const userLabel = pushname || 'Diamond User';

        const groups = { Owner: [], Bot: [], Games: [], Media: [] };
        for (const [name, cmd] of Object.entries(registry || {})) {
          if (cmd.isAlias) continue;
          const cat = groups[cmd.category] ? cmd.category : 'Bot';
          groups[cat].push(`${settings.prefix}${name}`);
        }

        const caption =
          `╭━━━〔 *${settings.botName}* 〕━━━╮\n` +
          `┃ 💎 *${settings.brandTagline}*\n` +
          `┣━━━━━━━━━━━━━━━━━━━━━━━━┫\n` +
          `┃ 👑 *Owner:* ${settings.ownerName}\n` +
          `┃ 🤖 *Name:* ${settings.botName}\n` +
          `┃ ⚙️ *Prefix:* ${settings.prefix}\n` +
          `┃ 🛡️ *Mode:* ${modeLabel}\n` +
          `┃ ⚡ *Speed:* ${speed}ms\n` +
          `┃ ⏱️ *Runtime:* ${uptime}\n` +
          `┃ 📦 *Commands:* ${commandCount}\n` +
          `┃ 👤 *User:* ${userLabel}\n` +
          `┣━━━━━━━━━━━━━━━━━━━━━━━━┫\n` +
          `┃ 👑 *OWNER COMMANDS*\n` +
          `┃ ${groups.Owner.join(', ')}\n` +
          `┣━━━━━━━━━━━━━━━━━━━━━━━━┫\n` +
          `┃ 💎 *BOT & UTILITY*\n` +
          `┃ ${groups.Bot.join(', ')}\n` +
          `┣━━━━━━━━━━━━━━━━━━━━━━━━┫\n` +
          `┃ 🎰 *GAMES & ECONOMY*\n` +
          `┃ ${groups.Games.join(', ')}\n` +
          `┣━━━━━━━━━━━━━━━━━━━━━━━━┫\n` +
          `┃ 🎵 *MEDIA DOWNLOADER*\n` +
          `┃ ${groups.Media.join(', ')}\n` +
          `╰━━━━━━━━━━━━━━━━━━━━━━━━╯`;

        return sendCommandWithMedia(sock, chatJid, 'menu', caption, msg, settings, baseDir);
      },
    },

    love: {
      category: 'Bot',
      ownerOnly: false,
      description: 'Send a live-edited 5-stage love animation (.love Sender | Receiver).',
      async execute({ sock, msg, chatJid, rawArgs, settings }) {
        const joined = String(rawArgs || '').trim();
        const parts = joined.split('|').map((p) => p.trim()).filter(Boolean);
        const sender = parts[0] || settings.ownerName || 'Prince';
        const receiver = parts[1] || 'My Love';

        const stages = [
          'I am in love with you... 💓',
          'I really, really do... 💖',
          'I am yours... 💘',
          `${sender} ❤️ ${receiver}`,
          `I love you forever, ${receiver} 💞✨`,
        ];

        const sent = await sock.sendMessage(chatJid, { text: stages[0] }, { quoted: msg });
        const editKey = sent?.key;

        for (let i = 1; i < stages.length; i += 1) {
          if (stepDelayMs > 0) await delay(stepDelayMs);
          if (editKey) {
            await sock.sendMessage(chatJid, { text: stages[i], edit: editKey });
          } else {
            await sock.sendMessage(chatJid, { text: stages[i] });
          }
        }

        if (editKey) {
          await sock.sendMessage(chatJid, {
            react: { text: '❤️', key: editKey },
          });
        }

        return { stages, key: editKey };
      },
    },
  };
}

module.exports = { createGeneralCommands };
