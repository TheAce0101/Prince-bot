const fs = require('fs');
const path = require('path');

class StateStore {
  constructor(settings, dataDir = path.join(__dirname, '..', '..', 'data')) {
    this.settings = settings;
    this.dataDir = dataDir;
    this.configFile = path.join(this.dataDir, 'config-state.json');
    this.fortuneFile = path.join(this.dataDir, 'fortune.json');
    this.blocklistFile = path.join(this.dataDir, 'blocklist-state.json');

    this.ensureDir();
    this.config = this.loadConfigState();
    this.fortune = this.loadFortuneState();
    this.blocklist = this.loadBlocklistState();

    // In-memory LRU caches for anti-delete recovery
    this.messageCache = new Map();
    this.statusCache = new Map();
    this.maxCacheSize = 1000;
  }

  ensureDir() {
    if (!fs.existsSync(this.dataDir)) {
      fs.mkdirSync(this.dataDir, { recursive: true });
    }
  }

  readJsonSafe(filePath, fallback) {
    try {
      if (fs.existsSync(filePath)) {
        const raw = fs.readFileSync(filePath, 'utf8');
        if (raw.trim()) {
          return JSON.parse(raw);
        }
      }
    } catch (_) {
      // Fall back cleanly if file is unreadable or malformed
    }
    return typeof fallback === 'function' ? fallback() : JSON.parse(JSON.stringify(fallback));
  }

  writeJsonSafe(filePath, data) {
    this.ensureDir();
    fs.writeFileSync(filePath, JSON.stringify(data, null, 2), 'utf8');
  }

  loadConfigState() {
    const defaults = {
      privateMode: Boolean(this.settings.privateMode),
      alwaysOnline: Boolean(this.settings.defaults?.alwaysOnline),
      alwaysOffline: Boolean(this.settings.defaults?.alwaysOffline),
      autoCrown: Boolean(this.settings.defaults?.autoCrown),
      autoStatus: Boolean(this.settings.defaults?.autoStatus),
      autoTyping: Boolean(this.settings.defaults?.autoTyping),
      autoRecording: Boolean(this.settings.defaults?.autoRecording),
      autoReact: Boolean(this.settings.defaults?.autoReact),
      autoChannelReact: Boolean(this.settings.defaults?.autoChannelReact),
      antiDelete: Boolean(this.settings.defaults?.antiDelete),
      antiDeleteStatus: Boolean(this.settings.defaults?.antiDeleteStatus),
      antiBlock: Boolean(this.settings.defaults?.antiBlock),
      bannedUsers: [],
      authorizedUsers: Array.isArray(this.settings.authorizedUsers)
        ? [...this.settings.authorizedUsers]
        : [],
    };

    const loaded = this.readJsonSafe(this.configFile, defaults);
    return {
      ...defaults,
      ...loaded,
      bannedUsers: Array.isArray(loaded.bannedUsers) ? loaded.bannedUsers : [],
      authorizedUsers: Array.isArray(loaded.authorizedUsers)
        ? loaded.authorizedUsers
        : defaults.authorizedUsers,
    };
  }

  saveConfigState() {
    this.writeJsonSafe(this.configFile, this.config);
  }

  setToggle(key, value) {
    this.config[key] = Boolean(value);
    if (key === 'alwaysOnline' && value === true) {
      this.config.alwaysOffline = false;
    } else if (key === 'alwaysOffline' && value === true) {
      this.config.alwaysOnline = false;
    }
    this.saveConfigState();
    return this.config[key];
  }

  banUser(jid) {
    if (!this.config.bannedUsers.includes(jid)) {
      this.config.bannedUsers.push(jid);
      this.saveConfigState();
    }
    return this.config.bannedUsers;
  }

  unbanUser(jid) {
    const before = this.config.bannedUsers.length;
    this.config.bannedUsers = this.config.bannedUsers.filter((item) => item !== jid);
    if (this.config.bannedUsers.length !== before) {
      this.saveConfigState();
    }
    return this.config.bannedUsers;
  }

  loadFortuneState() {
    return this.readJsonSafe(this.fortuneFile, { players: {} });
  }

  saveFortuneState() {
    this.writeJsonSafe(this.fortuneFile, this.fortune);
  }

  getPlayer(jid) {
    if (!this.fortune.players[jid]) {
      this.fortune.players[jid] = {
        balance: Number(this.settings.startingBalance ?? 100),
        spins: 0,
        wins: 0,
        jackpots: 0,
        bankrupts: 0,
        lastSpinAt: null,
      };
      this.saveFortuneState();
    }
    return this.fortune.players[jid];
  }

  updatePlayer(jid, updater) {
    const current = this.getPlayer(jid);
    const updated = updater({ ...current });
    this.fortune.players[jid] = updated;
    this.saveFortuneState();
    return updated;
  }

  loadBlocklistState() {
    return this.readJsonSafe(this.blocklistFile, {
      blockedJids: [],
      history: [],
    });
  }

  saveBlocklistState() {
    this.writeJsonSafe(this.blocklistFile, this.blocklist);
  }

  recordBlockEvent(type, jids) {
    const list = Array.isArray(jids) ? jids : [jids].filter(Boolean);
    if (type === 'add') {
      for (const jid of list) {
        if (!this.blocklist.blockedJids.includes(jid)) {
          this.blocklist.blockedJids.push(jid);
        }
      }
    } else if (type === 'remove') {
      this.blocklist.blockedJids = this.blocklist.blockedJids.filter(
        (j) => !list.includes(j)
      );
    }
    this.blocklist.history.unshift({
      type,
      jids: list,
      timestamp: new Date().toISOString(),
    });
    this.blocklist.history = this.blocklist.history.slice(0, 100);
    this.saveBlocklistState();
  }

  cacheMessage(msg) {
    const id = msg?.key?.id;
    if (!id) return;
    if (this.messageCache.size >= this.maxCacheSize) {
      const oldestKey = this.messageCache.keys().next().value;
      this.messageCache.delete(oldestKey);
    }
    this.messageCache.set(id, msg);
  }

  getCachedMessage(id) {
    return this.messageCache.get(id) || null;
  }

  cacheStatus(msg) {
    const id = msg?.key?.id;
    if (!id) return;
    if (this.statusCache.size >= this.maxCacheSize) {
      const oldestKey = this.statusCache.keys().next().value;
      this.statusCache.delete(oldestKey);
    }
    this.statusCache.set(id, msg);
  }

  getCachedStatus(id) {
    return this.statusCache.get(id) || null;
  }
}

module.exports = { StateStore };
