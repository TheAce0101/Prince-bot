const { extractTargetJid } = require('../middleware/accessControl');

const WHEEL_SEGMENTS = [
  { id: 'bonus_50', label: '💎 +50 Diamonds', weight: 24, type: 'add', amount: 50 },
  { id: 'bonus_150', label: '💎 +150 Diamonds', weight: 15, type: 'add', amount: 150 },
  { id: 'royal_300', label: '👑 Royal Bonus +300', weight: 8, type: 'add', amount: 300 },
  { id: 'jackpot_2x', label: '🔥 2x Jackpot Multiplier', weight: 7, type: 'multiply', factor: 2 },
  { id: 'free_spin', label: '🎟️ Free Spin (+25 Bonus)', weight: 14, type: 'free_spin', amount: 25 },
  { id: 'mystery', label: '🎁 Mystery Box', weight: 12, type: 'mystery', min: 20, max: 350 },
  { id: 'lose_turn', label: '⚡ Lose Turn (0 change)', weight: 11, type: 'none', amount: 0 },
  { id: 'bankrupt', label: '💀 Bankrupt (-50%)', weight: 9, type: 'bankrupt' },
];

function spinWeightedWheel(rng = Math.random) {
  const totalWeight = WHEEL_SEGMENTS.reduce((sum, seg) => sum + seg.weight, 0);
  let roll = rng() * totalWeight;
  for (const seg of WHEEL_SEGMENTS) {
    roll -= seg.weight;
    if (roll <= 0) return seg;
  }
  return WHEEL_SEGMENTS[0];
}

function applyWheelOutcome(player, segment, rng = Math.random) {
  const next = { ...player };
  next.spins = (next.spins || 0) + 1;
  next.lastSpinAt = new Date().toISOString();

  let deltaText = '';

  switch (segment.type) {
    case 'add': {
      next.balance += segment.amount;
      next.wins = (next.wins || 0) + 1;
      deltaText = `+${segment.amount}`;
      break;
    }
    case 'multiply': {
      const gained = Math.max(50, next.balance * (segment.factor - 1));
      next.balance += gained;
      next.wins = (next.wins || 0) + 1;
      next.jackpots = (next.jackpots || 0) + 1;
      deltaText = `+${gained} (${segment.factor}x)`;
      break;
    }
    case 'free_spin': {
      next.balance += segment.amount;
      next.wins = (next.wins || 0) + 1;
      deltaText = `+${segment.amount} + Free Spin`;
      break;
    }
    case 'mystery': {
      const prize = Math.floor(rng() * (segment.max - segment.min + 1)) + segment.min;
      next.balance += prize;
      next.wins = (next.wins || 0) + 1;
      deltaText = `+${prize} (Mystery)`;
      break;
    }
    case 'bankrupt': {
      const lost = Math.ceil(next.balance / 2);
      next.balance = Math.max(0, next.balance - lost);
      next.bankrupts = (next.bankrupts || 0) + 1;
      deltaText = `-${lost}`;
      break;
    }
    case 'none':
    default: {
      deltaText = '±0';
      break;
    }
  }

  return { updatedPlayer: next, deltaText };
}

function delay(ms) {
  return new Promise((resolve) => setTimeout(resolve, ms));
}

function createGameCommands({ rng = Math.random, stepDelayMs = 450 } = {}) {
  const fortuneHandler = {
    category: 'Games',
    ownerOnly: false,
    description: 'Spin the PRINCE-MD Wheel of Fortune and win Diamonds.',
    async execute({ sock, msg, chatJid, senderJid, pushname, store, settings }) {
      const currency = settings.defaultCurrency || 'Diamonds';
      const segment = spinWeightedWheel(rng);
      let outcomeDelta = '';
      const updated = store.updatePlayer(senderJid, (player) => {
        const res = applyWheelOutcome(player, segment, rng);
        outcomeDelta = res.deltaText;
        return res.updatedPlayer;
      });

      const sent = await sock.sendMessage(
        chatJid,
        { text: `🎰 *PRINCE-MD Wheel of Fortune*\n\n🌀 Spinning the ${currency} wheel for *${pushname || 'Player'}*...` },
        { quoted: msg }
      );

      if (stepDelayMs > 0) await delay(stepDelayMs);
      if (sent?.key) {
        await sock.sendMessage(chatJid, {
          text: `🎡 *Wheel Slowing Down...*\n[ 💎 | 🔥 | 👑 | 🎁 | 💀 ]`,
          edit: sent.key,
        });
      }

      if (stepDelayMs > 0) await delay(stepDelayMs);

      const finalText =
        `╭━━━〔 *WHEEL OF FORTUNE* 〕━━━╮\n` +
        `┃ 👤 *Player:* ${pushname || senderJid.split('@')[0]}\n` +
        `┃ 🎯 *Landed On:* ${segment.label}\n` +
        `┃ 📊 *Change:* ${outcomeDelta} ${currency}\n` +
        `┃ 💰 *Balance:* ${updated.balance} ${currency}\n` +
        `┃ 🎲 *Total Spins:* ${updated.spins}\n` +
        `╰━━━━━━━━━━━━━━━━━━━━━━━━╯`;

      if (sent?.key) {
        await sock.sendMessage(chatJid, { text: finalText, edit: sent.key });
      } else {
        await sock.sendMessage(chatJid, { text: finalText }, { quoted: msg });
      }

      return { segment, player: updated, deltaText: outcomeDelta };
    },
  };

  return {
    fortune: fortuneHandler,
    spin: {
      ...fortuneHandler,
      isAlias: true,
      description: 'Alias for .fortune (Wheel of Fortune).',
    },

    balance: {
      category: 'Games',
      ownerOnly: false,
      description: 'Check your Wheel of Fortune balance.',
      async execute({ sock, msg, chatJid, senderJid, pushname, store, settings }) {
        const player = store.getPlayer(senderJid);
        const currency = settings.defaultCurrency || 'Diamonds';
        return sock.sendMessage(
          chatJid,
          {
            text:
              `💎 *PRINCE-MD Wallet*\n` +
              `👤 *User:* ${pushname || senderJid.split('@')[0]}\n` +
              `💰 *Balance:* ${player.balance} ${currency}\n` +
              `🎲 *Spins:* ${player.spins} | 🏆 *Wins:* ${player.wins}`,
          },
          { quoted: msg }
        );
      },
    },

    give: {
      category: 'Games',
      ownerOnly: false,
      description: 'Transfer Diamonds to another user (.give @user <amount>).',
      async execute({ sock, msg, chatJid, senderJid, args, store, settings }) {
        const currency = settings.defaultCurrency || 'Diamonds';
        const target = extractTargetJid(msg, args, settings);
        const amountArg = args.find((a) => /^[0-9]+$/.test(a) && a.length <= 7);
        const amount = Number(amountArg || 0);

        if (!target || !amount || amount <= 0) {
          return sock.sendMessage(
            chatJid,
            { text: `⚠️ Usage: *.give @user 50* (or *.give 0712345678 50*)` },
            { quoted: msg }
          );
        }

        const senderProfile = store.getPlayer(senderJid);
        if (senderProfile.balance < amount) {
          return sock.sendMessage(
            chatJid,
            { text: `⚠️ Insufficient ${currency}. Current balance: *${senderProfile.balance}*` },
            { quoted: msg }
          );
        }

        const updatedSender = store.updatePlayer(senderJid, (p) => ({
          ...p,
          balance: p.balance - amount,
        }));
        const updatedTarget = store.updatePlayer(target, (p) => ({
          ...p,
          balance: p.balance + amount,
        }));

        return sock.sendMessage(
          chatJid,
          {
            text:
              `💎 *PRINCE-MD Transfer Complete*\n` +
              `➡️ Sent *${amount} ${currency}* to *@${target.split('@')[0]}*\n` +
              `💰 Your Balance: *${updatedSender.balance} ${currency}*`,
            mentions: [target],
          },
          { quoted: msg }
        );
      },
    },
  };
}

module.exports = {
  createGameCommands,
  WHEEL_SEGMENTS,
  spinWeightedWheel,
  applyWheelOutcome,
};
