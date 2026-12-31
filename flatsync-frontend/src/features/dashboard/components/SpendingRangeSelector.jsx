const RANGES = [3, 6, 12];

export function SpendingRangeSelector({ months, scope, disabled, onChangeMonths, onChangeScope }) {
  return (
    <div className="db-fin-controls">
      <div className="db-seg" role="group" aria-label="Spending scope">
        <button
          type="button"
          className={`db-seg__btn ${scope === 'PERSONAL' ? 'is-active' : ''}`}
          aria-pressed={scope === 'PERSONAL'}
          disabled={disabled}
          onClick={() => onChangeScope?.('PERSONAL')}
        >
          My spending
        </button>
        <button
          type="button"
          className={`db-seg__btn ${scope === 'HOUSEHOLD' ? 'is-active' : ''}`}
          aria-pressed={scope === 'HOUSEHOLD'}
          disabled={disabled}
          onClick={() => onChangeScope?.('HOUSEHOLD')}
        >
          Household spending
        </button>
      </div>

      <div className="db-seg" role="group" aria-label="Date range">
        {RANGES.map((r) => (
          <button
            key={r}
            type="button"
            className={`db-seg__btn ${months === r ? 'is-active' : ''}`}
            aria-pressed={months === r}
            disabled={disabled}
            onClick={() => onChangeMonths?.(r)}
          >
            {r}M
          </button>
        ))}
      </div>
    </div>
  );
}
