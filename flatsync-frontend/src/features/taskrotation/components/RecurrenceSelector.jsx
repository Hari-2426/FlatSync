const WEEKDAYS = [
  { val: 1, short: 'Mon' },
  { val: 2, short: 'Tue' },
  { val: 3, short: 'Wed' },
  { val: 4, short: 'Thu' },
  { val: 5, short: 'Fri' },
  { val: 6, short: 'Sat' },
  { val: 7, short: 'Sun' },
];

export function RecurrenceSelector({
  recurrenceType,
  recurrenceDays = [],
  recurrenceInterval = 1,
  recurrenceUnit = 'DAYS',
  targetDayOfMonth = 1,
  allowNever = true,
  onChange,
}) {
  const update = (patch) => onChange?.({ ...patch });

  const toggleDay = (d) => {
    const exists = recurrenceDays.includes(d);
    const next = exists ? recurrenceDays.filter((x) => x !== d) : [...recurrenceDays, d].sort((a, b) => a - b);
    update({ recurrenceDays: next.length > 0 ? next : [d] });
  };

  return (
    <div className="tr-recurrence">
      <div className="tk-field-row">
        <select
          className="tk-input"
          aria-label="Repeat frequency"
          value={recurrenceType || 'NEVER'}
          onChange={(e) => {
            const v = e.target.value;
            update({ recurrenceType: v === 'NEVER' ? '' : v });
          }}
        >
          {allowNever && <option value="NEVER">Never</option>}
          <option value="DAILY">Daily</option>
          <option value="WEEKLY">Weekly</option>
          <option value="MONTHLY">Monthly</option>
          <option value="CUSTOM">Custom</option>
        </select>
      </div>

      {recurrenceType === 'WEEKLY' && (
        <div className="tr-weekdays" role="group" aria-label="Repeat on weekdays">
          {WEEKDAYS.map((w) => {
            const active = recurrenceDays.includes(w.val);
            return (
              <button
                key={w.val}
                type="button"
                className={`tr-day-chip ${active ? 'is-active' : ''}`}
                onClick={() => toggleDay(w.val)}
              >
                {w.short}
              </button>
            );
          })}
        </div>
      )}

      {recurrenceType === 'MONTHLY' && (
        <label className="tk-field tk-field--inline">
          <span>Day of month</span>
          <input
            type="number"
            min={1}
            max={31}
            className="tk-input tr-num-input"
            value={targetDayOfMonth}
            onChange={(e) => update({ targetDayOfMonth: Math.max(1, Math.min(31, Number(e.target.value) || 1)) })}
          />
        </label>
      )}

      {recurrenceType === 'CUSTOM' && (
        <div className="tr-custom-row">
          <span>Every</span>
          <input
            type="number"
            min={1}
            max={365}
            className="tk-input tr-num-input"
            value={recurrenceInterval}
            onChange={(e) => update({ recurrenceInterval: Math.max(1, Math.min(365, Number(e.target.value) || 1)) })}
          />
          <select
            className="tk-input"
            value={recurrenceUnit}
            onChange={(e) => update({ recurrenceUnit: e.target.value })}
          >
            <option value="DAYS">day(s)</option>
            <option value="WEEKS">week(s)</option>
          </select>
        </div>
      )}
    </div>
  );
}
