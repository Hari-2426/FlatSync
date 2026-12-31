const METHODS = [
  { id: 'EQUAL', label: 'Equally' },
  { id: 'EXACT', label: 'Exact amounts' },
  { id: 'PERCENTAGE', label: 'Percentage' },
];

export function SplitMethodSelector({ value = 'EQUAL', onChange }) {
  return (
    <div className="ex-seg" role="radiogroup" aria-label="Split method">
      {METHODS.map((m) => (
        <button
          key={m.id}
          type="button"
          role="radio"
          aria-checked={value === m.id}
          className={`ex-seg__btn ${value === m.id ? 'is-active' : ''}`}
          onClick={() => onChange?.(m.id)}
        >
          {m.label}
        </button>
      ))}
    </div>
  );
}
