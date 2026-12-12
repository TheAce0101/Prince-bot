const { sendCommandWithMedia } = require('../utils/media');

function createDefaultMediaFetchers() {
  const yts = require('yt-search');
  const ytdl = require('@distube/ytdl-core');

  async function searchYouTube(query) {
    const res = await yts(query);
    return res?.videos?.[0] || null;
  }

  async function downloadStreamBuffer(url, options) {
    return new Promise((resolve, reject) => {
      const chunks = [];
      const stream = ytdl(url, options);
      stream.on('data', (chunk) => chunks.push(chunk));
      stream.on('end', () => resolve(Buffer.concat(chunks)));
      stream.on('error', reject);
    });
  }

  return { searchYouTube, downloadStreamBuffer };
}

function createMediaCommands({ baseDir, mediaFetchers } = {}) {
  const getFetchers = () => mediaFetchers || createDefaultMediaFetchers();

  return {
    song: {
      category: 'Media',
      ownerOnly: false,
      description: 'Search and download a song (.song <title or artist>).',
      async execute({ sock, msg, chatJid, rawArgs, settings }) {
        const query = String(rawArgs || '').trim();
        if (!query) {
          return sock.sendMessage(
            chatJid,
            { text: `⚠️ Usage: *${settings.prefix}song <song title or artist>*` },
            { quoted: msg }
          );
        }

        try {
          const { searchYouTube, downloadStreamBuffer } = getFetchers();
          const video = await searchYouTube(query);
          if (!video) {
            return sock.sendMessage(
              chatJid,
              { text: `❌ No song results found for *"${query}"*.` },
              { quoted: msg }
            );
          }

          const caption =
            `╭━━━〔 *${settings.botName} • SONG* 〕━━━╮\n` +
            `┃ 🎵 *Title:* ${video.title}\n` +
            `┃ ⏱️ *Duration:* ${video.timestamp || 'N/A'}\n` +
            `┃ 📺 *Channel:* ${video.author?.name || 'Unknown'}\n` +
            `┃ 🔗 *URL:* ${video.url}\n` +
            `╰━━━━━━━━━━━━━━━━━━━━━━━━━━╯`;

          await sendCommandWithMedia(sock, chatJid, 'song', caption, msg, settings, baseDir);

          const audioBuffer = await downloadStreamBuffer(video.url, {
            filter: 'audioonly',
            quality: 'highestaudio',
          });

          return sock.sendMessage(
            chatJid,
            {
              audio: audioBuffer,
              mimetype: 'audio/mp4',
              fileName: `${video.title}.mp3`,
            },
            { quoted: msg }
          );
        } catch (err) {
          return sock.sendMessage(
            chatJid,
            { text: `⚠️ Unable to download song right now: ${err.message || 'Stream error'}` },
            { quoted: msg }
          );
        }
      },
    },

    video: {
      category: 'Media',
      ownerOnly: false,
      description: 'Search and download a video (.video <title or query>).',
      async execute({ sock, msg, chatJid, rawArgs, settings }) {
        const query = String(rawArgs || '').trim();
        if (!query) {
          return sock.sendMessage(
            chatJid,
            { text: `⚠️ Usage: *${settings.prefix}video <video title or query>*` },
            { quoted: msg }
          );
        }

        try {
          const { searchYouTube, downloadStreamBuffer } = getFetchers();
          const video = await searchYouTube(query);
          if (!video) {
            return sock.sendMessage(
              chatJid,
              { text: `❌ No video results found for *"${query}"*.` },
              { quoted: msg }
            );
          }

          const caption =
            `╭━━━〔 *${settings.botName} • VIDEO* 〕━━━╮\n` +
            `┃ 🎬 *Title:* ${video.title}\n` +
            `┃ ⏱️ *Duration:* ${video.timestamp || 'N/A'}\n` +
            `┃ 📺 *Channel:* ${video.author?.name || 'Unknown'}\n` +
            `┃ 🔗 *URL:* ${video.url}\n` +
            `╰━━━━━━━━━━━━━━━━━━━━━━━━━━╯`;

          await sendCommandWithMedia(sock, chatJid, 'video', caption, msg, settings, baseDir);

          const videoBuffer = await downloadStreamBuffer(video.url, {
            filter: 'audioandvideo',
            quality: 'highest',
          });

          return sock.sendMessage(
            chatJid,
            {
              video: videoBuffer,
              mimetype: 'video/mp4',
              caption: `🎬 *${video.title}*`,
            },
            { quoted: msg }
          );
        } catch (err) {
          return sock.sendMessage(
            chatJid,
            { text: `⚠️ Unable to download video right now: ${err.message || 'Stream error'}` },
            { quoted: msg }
          );
        }
      },
    },
  };
}

module.exports = { createMediaCommands };
