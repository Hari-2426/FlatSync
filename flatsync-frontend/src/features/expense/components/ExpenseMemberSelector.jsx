import { FlatmateAvatar } from '../../flatmate/components/FlatmateAvatar';

export function ExpenseMemberSelector({ members = [], selectedIds = [], onToggle }) {
  return (
    <div className="ex-member-chips" role="group" aria-label="Select participants">
      {members.map((m) => {
        const selected = selectedIds.includes(m.userId);
        return (
          <button
            key={m.userId}
            type="button"
            className={`ex-chip-member ${selected ? 'is-selected' : ''}`}
            onClick={() => onToggle?.(m.userId)}
          >
            <FlatmateAvatar src={m.avatarUrl} name={m.displayName} size={22} />
            <span>{m.displayName}{m.self ? ' (You)' : ''}</span>
          </button>
        );
      })}
    </div>
  );
}
