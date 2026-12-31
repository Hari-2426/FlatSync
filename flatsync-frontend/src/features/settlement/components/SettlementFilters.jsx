const FILTERS = [
  { id: 'ALL', label: 'All' },
  { id: 'PENDING_CONFIRMATION', label: 'Pending' },
  { id: 'CONFIRMED', label: 'Confirmed' },
  { id: 'REJECTED', label: 'Rejected' },
  { id: 'CANCELLED', label: 'Cancelled' },
];

export function SettlementFilters({ value = 'ALL', onChange }) {
  return (
    <div className="ex-seg" role="tablist" aria-label="Filter settlements">
      {FILTERS.map((f) => (
        <button
          key={f.id}
          type="button"
          role="tab"
          aria-selected={value === f.id}
          className={`ex-seg__btn ${value === f.id ? 'is-active' : ''}`}
          onClick={() => onChange?.(f.id)}
        >
          {f.label}
        </button>
      ))}
    </div>
  );
}
