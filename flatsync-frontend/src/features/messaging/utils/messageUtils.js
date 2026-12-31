export const MAX_MESSAGE_LENGTH = 4000;

export function generateClientMessageId() {
  if (typeof crypto !== 'undefined' && typeof crypto.randomUUID === 'function') {
    return crypto.randomUUID();
  }
  return 'xxxxxxxx-xxxx-4xxx-yxxx-xxxxxxxxxxxx'.replace(/[xy]/g, (c) => {
    const r = (Math.random() * 16) | 0;
    const v = c === 'x' ? r : (r & 0x3) | 0x8;
    return v.toString(16);
  });
}

export function formatUnreadBadge(count) {
  const n = Number(count || 0);
  if (n <= 0) return '';
  return n > 99 ? '99+' : String(n);
}

export function formatMessageTime(iso) {
  if (!iso) return '';
  const d = new Date(iso);
  if (Number.isNaN(d.getTime())) return '';
  return d.toLocaleTimeString('en-IN', { hour: 'numeric', minute: '2-digit', hour12: true });
}

export function formatConversationTime(iso) {
  if (!iso) return '';
  const d = new Date(iso);
  if (Number.isNaN(d.getTime())) return '';
  const now = new Date();
  const startToday = new Date(now.getFullYear(), now.getMonth(), now.getDate()).getTime();
  const startMsg = new Date(d.getFullYear(), d.getMonth(), d.getDate()).getTime();
  const diffDays = Math.round((startToday - startMsg) / 86400000);
  if (diffDays === 0) return formatMessageTime(iso);
  if (diffDays === 1) return 'Yesterday';
  if (diffDays < 7) return d.toLocaleDateString('en-IN', { weekday: 'short' });
  return d.toLocaleDateString('en-IN', { day: 'numeric', month: 'short' });
}

export function formatDateSeparator(iso) {
  if (!iso) return '';
  const d = new Date(iso);
  if (Number.isNaN(d.getTime())) return '';
  const now = new Date();
  const startToday = new Date(now.getFullYear(), now.getMonth(), now.getDate()).getTime();
  const startMsg = new Date(d.getFullYear(), d.getMonth(), d.getDate()).getTime();
  const diffDays = Math.round((startToday - startMsg) / 86400000);
  if (diffDays === 0) return 'Today';
  if (diffDays === 1) return 'Yesterday';
  return d.toLocaleDateString('en-IN', { day: 'numeric', month: 'long', year: now.getFullYear() === d.getFullYear() ? undefined : 'numeric' });
}

export function getDateKey(iso) {
  if (!iso) return '';
  const d = new Date(iso);
  if (Number.isNaN(d.getTime())) return '';
  return `${d.getFullYear()}-${d.getMonth()}-${d.getDate()}`;
}

const STATUS_RANK = {
  FAILED: -1,
  SENDING: 0,
  SENT: 1,
  DELIVERED: 2,
  READ: 3,
};

export function pickHigherStatus(current, incoming) {
  if (!incoming) return current;
  if (!current) return incoming;
  if (current === 'FAILED' && incoming !== 'FAILED') return incoming;
  if (incoming === 'FAILED' && current !== 'SENDING') return current;
  return (STATUS_RANK[incoming] ?? 0) >= (STATUS_RANK[current] ?? 0) ? incoming : current;
}

/**
 * Deduplicates and orders messages monotonically by server sequence
 * (keeping pending optimistic SENDING / FAILED messages at the bottom).
 */
export function mergeMessages(existing = [], incoming = []) {
  const byClientId = new Map();
  const byId = new Map();
  const result = [];

  const upsert = (msg) => {
    const keyC = msg.clientMessageId || null;
    const keyI = msg.id || null;
    let idx = -1;
    if (keyI && byId.has(keyI)) idx = byId.get(keyI);
    else if (keyC && byClientId.has(keyC)) idx = byClientId.get(keyC);

    if (idx >= 0) {
      const prev = result[idx];
      const merged = {
        ...prev,
        ...msg,
        status: pickHigherStatus(prev.status, msg.status),
        _isNew: prev._isNew,
      };
      result[idx] = merged;
      if (merged.id) byId.set(merged.id, idx);
      if (merged.clientMessageId) byClientId.set(merged.clientMessageId, idx);
    } else {
      const newIdx = result.length;
      result.push(msg);
      if (keyI) byId.set(keyI, newIdx);
      if (keyC) byClientId.set(keyC, newIdx);
    }
  };

  existing.forEach(upsert);
  incoming.forEach(upsert);

  result.sort((a, b) => {
    const sa = a.messageSequence ?? Number.MAX_SAFE_INTEGER;
    const sb = b.messageSequence ?? Number.MAX_SAFE_INTEGER;
    if (sa !== sb) return sa - sb;
    const ta = new Date(a.createdAt || 0).getTime();
    const tb = new Date(b.createdAt || 0).getTime();
    return ta - tb;
  });
  return result;
}

export function buildPropertyEnquiryDraft(property) {
  if (!property) return '';
  const bhk = property.bhkConfiguration ? String(property.bhkConfiguration).replace('_', ' ') : 'property';
  const loc = property.location?.locality || property.location?.city || '';
  const title = property.listingTitle || `your ${bhk}`;
  if (loc) {
    return `Hi, I'm interested in ${title} in ${loc}. Is it still available?`;
  }
  return `Hi, I'm interested in ${title}. Is it still available?`;
}

export function sortConversations(list = []) {
  return [...list].sort((a, b) => {
    const ta = new Date(a.lastMessageAt || a.updatedAt || 0).getTime();
    const tb = new Date(b.lastMessageAt || b.updatedAt || 0).getTime();
    return tb - ta;
  });
}
