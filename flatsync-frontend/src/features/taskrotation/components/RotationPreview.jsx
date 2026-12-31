import { FlatmateAvatar } from '../../flatmate/components/FlatmateAvatar';

function addDays(base, n) {
  const d = new Date(base.getTime());
  d.setDate(d.getDate() + n);
  return d;
}

function computeNextDate(cur, type, interval, unit, days = [], dom = 1) {
  const safeInt = Math.max(1, Number(interval || 1));
  if (type === 'DAILY') return addDays(cur, safeInt);
  if (type === 'CUSTOM') return addDays(cur, unit === 'WEEKS' ? safeInt * 7 : safeInt);
  if (type === 'MONTHLY') {
    const targetMonth = cur.getMonth() + safeInt;
    const year = cur.getFullYear() + Math.floor(targetMonth / 12);
    const month = ((targetMonth % 12) + 12) % 12;
    const lastDay = new Date(year, month + 1, 0).getDate();
    return new Date(year, month, Math.min(Math.max(1, dom), lastDay), cur.getHours(), cur.getMinutes());
  }
  // WEEKLY
  const sorted = days && days.length > 0 ? [...days].sort((a, b) => a - b) : [cur.getDay() === 0 ? 7 : cur.getDay()];
  const curIso = cur.getDay() === 0 ? 7 : cur.getDay();
  for (const d of sorted) {
    if (d > curIso) return addDays(cur, d - curIso);
  }
  const first = sorted[0];
  return addDays(cur, 7 * safeInt - (curIso - first));
}

export function RotationPreview({
  members = [],
  selectedIds = [],
  startingUserId = '',
  startDateStr = '',
  dueTimeStr = '20:00',
  recurrenceType = 'WEEKLY',
  recurrenceInterval = 1,
  recurrenceUnit = 'DAYS',
  recurrenceDays = [],
  targetDayOfMonth = 1,
}) {
  if (!selectedIds.length || !recurrenceType) return null;

  const memberById = new Map(members.map((m) => [m.userId, m]));
  const startIdx = Math.max(0, selectedIds.indexOf(startingUserId));
  const [y, m, d] = (startDateStr || '').split('-').map(Number);
  const [hh, mm] = (dueTimeStr || '20:00').split(':').map(Number);
  let date = y ? new Date(y, (m || 1) - 1, d || 1, hh || 20, mm || 0) : new Date();

  const items = [];
  for (let i = 0; i < 4; i++) {
    const uid = selectedIds[(startIdx + i) % selectedIds.length];
    const mem = memberById.get(uid);
    items.push({
      key: `${uid}-${i}`,
      dateLabel: date.toLocaleDateString('en-IN', { day: '2-digit', month: 'short', year: 'numeric' }),
      name: mem?.displayName || 'Member',
      avatarUrl: mem?.avatarUrl,
    });
    date = computeNextDate(date, recurrenceType, recurrenceInterval, recurrenceUnit, recurrenceDays, targetDayOfMonth);
  }

  return (
    <div className="tr-preview">
      <p className="tr-preview__title">Upcoming rotation preview</p>
      <ul className="tr-preview__list">
        {items.map((it) => (
          <li key={it.key} className="tr-preview__row">
            <span className="tr-preview__date">{it.dateLabel}</span>
            <span className="tr-preview__dash" aria-hidden="true">—</span>
            <span className="tr-preview__who">
              <FlatmateAvatar src={it.avatarUrl} name={it.name} size={20} />
              <span>{it.name}</span>
            </span>
          </li>
        ))}
      </ul>
    </div>
  );
}
