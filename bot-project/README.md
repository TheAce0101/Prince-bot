# PRINCE-MD WhatsApp Bot
**Diamond Tech Core** — Built by **Prince Tapfuma**

## Quick One-Liner Install & Start
After downloading `prince-md-bot.zip`:

**Linux / macOS / VPS:**
```bash
unzip prince-md-bot.zip -d prince-md && cd prince-md && npm install && npm test && npm start
```

**Android (Termux):**
```bash
pkg update -y && pkg install -y nodejs-lts unzip && unzip ~/Downloads/prince-md-bot.zip -d ~/prince-md && cd ~/prince-md && npm install && npm start
```

**Link via Pairing Code instead of QR:**
```bash
npm run pair
```

## Configuration (`settings.js`)
- **Bot Name:** `PRINCE-MD`
- **Brand Tagline:** `Diamond Tech Core`
- **Owner Name:** `Prince Tapfuma`
- **Bot Number:** `0782860374`
- **Owner Number:** `0717388728`
- **Command Prefix:** `.`
- **Default Mode:** Public (`privateMode: false`)

## Strict Per-Command Media Mapping (`media/`)
- `.owner` -> `media/owner.jpg`
- `.alive` -> `media/alive.jpg`
- `.song` -> `media/song.jpg`
- `.menu` -> `media/menu.jpg` (text fallback if not provided)
- `.video` -> `media/video.jpg` (text fallback if not provided)

Each command strictly uses only its own assigned image and falls back cleanly to text if missing.
