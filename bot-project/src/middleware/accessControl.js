/**
 * Centralized Access Control & Private Mode Middleware
 */

function stripJidSuffix(jid) {
  return String(jid || '')
    .split('@')[0]
    .split(':')[0]
    .replace(/[^0-9]/g, '');
}

function normalizeToJid(raw, countryCode = '263') {
  const value = String(raw || '').trim();
  if (!value) return '';
  if (value.includes('@g.us') || value.includes('@newsletter') || value.includes('@broadcast')) {
    return value;
  }
  const digits = stripJidSuffix(value);
  if (!digits) return '';
  const normalized =
    digits.startsWith('0') && countryCode ? `${countryCode}${digits.slice(1)}` : digits;
  return `${normalized}@s.whatsapp.net`;
}

function getNormalizedOwnerSet(settings) {
  const set = new Set();
  const cc = settings.countryCode || '263';
  const addNum = (num) => {
    const rawDigits = stripJidSuffix(num);
    if (rawDigits) set.add(rawDigits);
    const normJid = normalizeToJid(num, cc);
    if (normJid) set.add(stripJidSuffix(normJid));
  };

  addNum(settings.ownerNumber);
  addNum(settings.botNumber);
  for (const jid of settings.ownerJids || []) {
    addNum(jid);
  }
  return set;
}

function isOwner(senderJid, fromMe, settings) {
  if (fromMe) return true;
  const senderDigits = stripJidSuffix(senderJid);
  if (!senderDigits) return false;
  const ownerSet = getNormalizedOwnerSet(settings);
  if (ownerSet.has(senderDigits)) return true;

  // Also compare normalized local-to-country digits
  const cc = settings.countryCode || '263';
  const normalizedSender = stripJidSuffix(normalizeToJid(senderJid, cc));
  return Boolean(normalizedSender && ownerSet.has(normalizedSender));
}

function isBanned(senderJid, stateConfig, settings) {
  const cc = settings.countryCode || '263';
  const normalizedSender = normalizeToJid(senderJid, cc);
  const senderDigits = stripJidSuffix(senderJid);
  return (stateConfig.bannedUsers || []).some((entry) => {
    const normEntry = normalizeToJid(entry, cc);
    return (
      entry === senderJid ||
      (normalizedSender && normEntry === normalizedSender) ||
      (senderDigits && stripJidSuffix(entry) === senderDigits)
    );
  });
}

function isAuthorized(senderJid, stateConfig, settings) {
  const cc = settings.countryCode || '263';
  const normalizedSender = normalizeToJid(senderJid, cc);
  return (stateConfig.authorizedUsers || []).some((entry) => {
    return entry === senderJid || (normalizedSender && normalizeToJid(entry, cc) === normalizedSender);
  });
}

/**
 * Evaluates whether a command may execute.
 * - Banned users are always silently blocked.
 * - In privateMode, only owner and explicitly authorized users can run commands.
 * - Owner-only commands always require owner privileges.
 */
function evaluateAccess({ senderJid, fromMe, ownerOnly, stateConfig, settings }) {
  const owner = isOwner(senderJid, fromMe, settings);

  if (!owner && isBanned(senderJid, stateConfig, settings)) {
    return { allowed: false, silent: true, reason: 'banned', isOwner: false };
  }

  if (stateConfig.privateMode && !owner && !isAuthorized(senderJid, stateConfig, settings)) {
    return { allowed: false, silent: true, reason: 'private_mode', isOwner: false };
  }

  if (ownerOnly && !owner) {
    return { allowed: false, silent: false, reason: 'owner_only', isOwner: false };
  }

  return { allowed: true, silent: false, reason: 'ok', isOwner: owner };
}

function extractTargetJid(msg, args, settings) {
  const cc = settings.countryCode || '263';
  const contextInfo =
    msg?.message?.extendedTextMessage?.contextInfo ||
    msg?.message?.imageMessage?.contextInfo ||
    msg?.message?.videoMessage?.contextInfo ||
    {};

  if (Array.isArray(contextInfo.mentionedJid) && contextInfo.mentionedJid.length > 0) {
    return normalizeToJid(contextInfo.mentionedJid[0], cc);
  }
  if (contextInfo.participant) {
    return normalizeToJid(contextInfo.participant, cc);
  }
  const argPhone = (args || []).find((a) => /[0-9]{5,}/.test(a));
  if (argPhone) {
    return normalizeToJid(argPhone, cc);
  }
  return '';
}

function getPrimaryOwnerJid(settings) {
  return normalizeToJid(settings.ownerNumber, settings.countryCode || '263');
}

module.exports = {
  stripJidSuffix,
  normalizeToJid,
  isOwner,
  isBanned,
  isAuthorized,
  evaluateAccess,
  extractTargetJid,
  getPrimaryOwnerJid,
};
