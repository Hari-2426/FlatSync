import { Check } from 'lucide-react';

export function PlannerDay({ day, selected, onSelect }) {
  const cls = [
    'db-day-cell',
    day.today ? 'is-today' : '',
    selected ? 'is-selected' : '',
  ].filter(Boolean).join(' ');

  const ariaLabel = `${day.fullDateLabel}, ${day.totalCount} ${day.totalCount === 1 ? 'responsibility' : 'responsibilities'}${day.hasOverdue ? ', has overdue' : ''}${day.allCompleted ? ', all completed' : ''}`;

  return (
    <button
      type="button"
      className={cls}
      aria-pressed={selected}
      aria-label={ariaLabel}
      onClick={() => onSelect?.(day.date)}
    >
      <span className="db-day-cell__abbr">{day.dayAbbreviation}</span>
      <span className="db-day-cell__num">{day.dayNumber}</span>
      <span className="db-day-cell__indicators" aria-hidden="true">
        {day.allCompleted ? (
          <span className="db-day-check">
            <Check size={13} strokeWidth={2.5} />
          </span>
        ) : day.hasOverdue ? (
          <>
            <span className="db-day-dot is-overdue" />
            <span className="db-day-count">{day.pendingCount}</span>
          </>
        ) : day.hasPending ? (
          <>
            <span className="db-day-dot" />
            <span className="db-day-count">{day.pendingCount}</span>
          </>
        ) : null}
      </span>
    </button>
  );
}
