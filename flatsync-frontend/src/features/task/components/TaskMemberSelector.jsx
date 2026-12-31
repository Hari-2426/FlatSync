import { FlatmateAvatar } from '../../flatmate/components/FlatmateAvatar';

export function TaskMemberSelector({
  members = [],
  value = '',
  allowUnassigned = false,
  onChange,
  label = 'Assign to member',
}) {
  return (
    <div className="tk-member-list" role="radiogroup" aria-label={label}>
      {allowUnassigned && (
        <button
          type="button"
          role="radio"
          aria-checked={!value}
          className={`tk-member-opt ${!value ? 'is-selected' : ''}`}
          onClick={() => onChange?.('')}
        >
          <span className="tk-member-opt__name">Unassigned</span>
          <span className="tk-radio-dot" aria-hidden="true" />
        </button>
      )}
      {members.map((m) => {
        const selected = value === m.userId;
        return (
          <button
            key={m.userId}
            type="button"
            role="radio"
            aria-checked={selected}
            className={`tk-member-opt ${selected ? 'is-selected' : ''}`}
            onClick={() => onChange?.(m.userId)}
          >
            <FlatmateAvatar src={m.avatarUrl} name={m.displayName} size={28} />
            <span className="tk-member-opt__name">
              {m.displayName}{m.self ? ' (You)' : ''}
            </span>
            <span className="tk-radio-dot" aria-hidden="true" />
          </button>
        );
      })}
    </div>
  );
}
