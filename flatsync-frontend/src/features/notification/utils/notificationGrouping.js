/**
 * Groups notifications by user local timezone into:
 * Today | Yesterday | Earlier this week | Older
 */
export function groupNotificationsByDate(items = []) {
  const now = new Date();
  const startOfToday = new Date(now.getFullYear(), now.getMonth(), now.getDate()).getTime();
  const startOfYesterday = startOfToday - 24 * 60 * 60 * 1000;
  const startOfWeek = startOfToday - 6 * 24 * 60 * 60 * 1000;

  const buckets = {
    Today: [],
    Yesterday: [],
    'Earlier this week': [],
    Older: [],
  };

  for (const item of items) {
    const raw = item?.updatedAt || item?.createdAt;
    const ts = raw ? new Date(raw).getTime() : 0;
    if (ts >= startOfToday) {
      buckets.Today.push(item);
    } else if (ts >= startOfYesterday) {
      buckets.Yesterday.push(item);
    } else if (ts >= startOfWeek) {
      buckets['Earlier this week'].push(item);
    } else {
      buckets.Older.push(item);
    }
  }

  return Object.entries(buckets)
    .filter(([, list]) => list.length > 0)
    .map(([label, list]) => ({ label, items: list }));
}

export function mergeNotificationsById(existing = [], incoming = []) {
  const map = new Map();
  for (const item of existing) {
    if (item?.id) map.set(item.id, item);
  }
  for (const item of incoming) {
    if (!item?.id) continue;
    const prev = map.get(item.id);
    if (!prev || Number(item.version ?? 0) >= Number(prev.version ?? 0)) {
      map.set(item.id, { ...(prev || {}), ...item });
    }
  }
  return Array.from(map.values()).sort((a, b) => {
    const ta = new Date(a.updatedAt || a.createdAt || 0).getTime();
    const tb = new Date(b.updatedAt || b.createdAt || 0).getTime();
    if (tb !== ta) return tb - ta;
    return String(b.id).localeCompare(String(a.id));
  });
}
