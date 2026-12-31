const PRIORITIES = [
  { value: 'LOW', label: 'Low' },
  { value: 'MEDIUM', label: 'Medium' },
  { value: 'HIGH', label: 'High' },
];

export function TaskPrioritySelector({ value = 'MEDIUM', onChange }) {
  return (
    <div className="tk-seg" role="radiogroup" aria-label="Task priority">
      {PRIORITIES.map((p) => {
        const active = value === p.value;
        return (
          <button
            key={p.value}
            type="button"
            role="radio"
            aria-checked={active}
            className={`tk-seg__btn is-pri-${p.value.toLowerCase()} ${active ? 'is-active' : ''}`}
            onClick={() => onChange?.(p.value)}
          >
            {p.label}
          </button>
        );
      })}
    </div>
  );
}
