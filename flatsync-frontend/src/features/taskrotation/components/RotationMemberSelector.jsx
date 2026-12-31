import { ArrowDown, ArrowUp } from 'lucide-react';
import { FlatmateAvatar } from '../../flatmate/components/FlatmateAvatar';

export function RotationMemberSelector({
  members = [],
  selectedIds = [],
  startingUserId = '',
  onChangeSelected,
  onChangeStarting,
}) {
  const memberById = new Map(members.map((m) => [m.userId, m]));

  const toggleMember = (userId) => {
    const exists = selectedIds.includes(userId);
    const next = exists ? selectedIds.filter((id) => id !== userId) : [...selectedIds, userId];
    onChangeSelected?.(next);
    if (!next.includes(startingUserId)) {
      onChangeStarting?.(next[0] || '');
    }
  };

  const move = (idx, dir) => {
    const target = idx + dir;
    if (target < 0 || target >= selectedIds.length) return;
    const copy = [...selectedIds];
    [copy[idx], copy[target]] = [copy[target], copy[idx]];
    onChangeSelected?.(copy);
  };

  return (
    <div className="tr-member-select">
      <p className="tk-label">Participating members &amp; rotation order</p>
      <div className="tr-checks">
        {members.map((m) => {
          const checked = selectedIds.includes(m.userId);
          return (
            <button
              key={m.userId}
              type="button"
              className={`tr-chip-member ${checked ? 'is-selected' : ''}`}
              onClick={() => toggleMember(m.userId)}
            >
              <FlatmateAvatar src={m.avatarUrl} name={m.displayName} size={22} />
              <span>{m.displayName}{m.self ? ' (You)' : ''}</span>
            </button>
          );
        })}
      </div>

      {selectedIds.length > 0 && (
        <ul className="tr-order-list" aria-label="Rotation order">
          {selectedIds.map((uid, idx) => {
            const m = memberById.get(uid);
            if (!m) return null;
            const isStart = startingUserId === uid || (!startingUserId && idx === 0);
            return (
              <li key={uid} className="tr-order-row">
                <span className="tr-order-num">{idx + 1}</span>
                <FlatmateAvatar src={m.avatarUrl} name={m.displayName} size={24} />
                <span className="tr-order-name">{m.displayName}</span>
                <button
                  type="button"
                  className={`tr-start-pill ${isStart ? 'is-active' : ''}`}
                  onClick={() => onChangeStarting?.(uid)}
                >
                  {isStart ? 'Starts' : 'Start here'}
                </button>
                <div className="tr-order-arrows">
                  <button
                    type="button"
                    className="tk-icon-btn"
                    aria-label={`Move ${m.displayName} up`}
                    disabled={idx === 0}
                    onClick={() => move(idx, -1)}
                  >
                    <ArrowUp size={13} />
                  </button>
                  <button
                    type="button"
                    className="tk-icon-btn"
                    aria-label={`Move ${m.displayName} down`}
                    disabled={idx === selectedIds.length - 1}
                    onClick={() => move(idx, 1)}
                  >
                    <ArrowDown size={13} />
                  </button>
                </div>
              </li>
            );
          })}
        </ul>
      )}
    </div>
  );
}
