import { FlatmateAvatar } from '../../flatmate/components/FlatmateAvatar';

export function PercentageSplitForm({ members = [], pctMap = {}, onChange }) {
  const sum = members.reduce((s, m) => s + (Number(pctMap[m.userId]) || 0), 0);
  const diff = 100 - sum;

  return (
    <div className="ex-split-rows">
      {members.map((m) => (
        <div key={m.userId} className="ex-split-row">
          <span className="ex-split-row__who">
            <FlatmateAvatar src={m.avatarUrl} name={m.displayName} size={24} />
            <span>{m.displayName}</span>
          </span>
          <div className="ex-money-input-wrap">
            <input
              type="number"
              step="0.01"
              min="0"
              max="100"
              className="ex-input ex-split-input"
              placeholder="0"
              value={pctMap[m.userId] ?? ''}
              onChange={(e) => onChange?.({ ...pctMap, [m.userId]: e.target.value })}
            />
            <span className="ex-money-suffix">%</span>
          </div>
        </div>
      ))}
      <p className={`ex-split-hint ${Math.abs(diff) < 0.001 ? 'is-ok' : 'is-warn'}`}>
        {Math.abs(diff) < 0.001
          ? 'Percentages total 100%.'
          : diff > 0
            ? `${diff.toFixed(2).replace(/\.00$/, '')}% left to allocate`
            : `${Math.abs(diff).toFixed(2).replace(/\.00$/, '')}% over 100%`}
      </p>
    </div>
  );
}
