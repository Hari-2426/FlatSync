import { FlatmateAvatar } from '../../flatmate/components/FlatmateAvatar';
import { formatINR } from '../utils/expenseUtils';

export function ExactSplitForm({ members = [], totalAmount = 0, exactMap = {}, onChange }) {
  const sum = members.reduce((s, m) => s + (Number(exactMap[m.userId]) || 0), 0);
  const diff = Number(totalAmount || 0) - sum;

  return (
    <div className="ex-split-rows">
      {members.map((m) => (
        <div key={m.userId} className="ex-split-row">
          <span className="ex-split-row__who">
            <FlatmateAvatar src={m.avatarUrl} name={m.displayName} size={24} />
            <span>{m.displayName}</span>
          </span>
          <div className="ex-money-input-wrap">
            <span className="ex-money-prefix">₹</span>
            <input
              type="number"
              step="0.01"
              min="0"
              className="ex-input ex-split-input"
              placeholder="0.00"
              value={exactMap[m.userId] ?? ''}
              onChange={(e) => onChange?.({ ...exactMap, [m.userId]: e.target.value })}
            />
          </div>
        </div>
      ))}
      <p className={`ex-split-hint ${Math.abs(diff) < 0.005 ? 'is-ok' : 'is-warn'}`}>
        {Math.abs(diff) < 0.005
          ? 'Amounts match the total exactly.'
          : diff > 0
            ? `${formatINR(diff)} left to allocate`
            : `${formatINR(Math.abs(diff))} over the total`}
      </p>
    </div>
  );
}
