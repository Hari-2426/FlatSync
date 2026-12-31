import { Repeat } from 'lucide-react';

export function CalendarTaskItem({ task, onSelect }) {
  const cls = task.status === 'COMPLETED'
    ? 'is-done'
    : task.overdue
      ? 'is-overdue'
      : task.projected
        ? 'is-projected'
        : 'is-open';

  return (
    <button
      type="button"
      className={`tc-chip ${cls}`}
      onClick={(e) => {
        e.stopPropagation();
        if (!task.projected && task.id) {
          onSelect?.(task);
        }
      }}
      title={`${task.title}${task.assigneeName ? ` — ${task.assigneeName}` : ''}${task.projected ? ' (Scheduled)' : ''}`}
    >
      {task.recurring && <Repeat size={10} strokeWidth={2.2} />}
      <span className="tc-chip__text">{task.title}</span>
    </button>
  );
}
