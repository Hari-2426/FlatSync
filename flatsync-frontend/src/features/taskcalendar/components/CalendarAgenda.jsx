import { formatDueDateTime } from '../../task/utils/taskIcons';
import { FlatmateAvatar } from '../../flatmate/components/FlatmateAvatar';

export function CalendarAgenda({ dateLabel, tasks = [], onSelectTask, onCreateForDate }) {
  return (
    <div className="tc-agenda">
      <div className="tc-agenda__head">
        <strong>{dateLabel}</strong>
        {onCreateForDate && (
          <button type="button" className="tk-btn-secondary-sm" onClick={onCreateForDate}>
            + Add task
          </button>
        )}
      </div>
      {tasks.length === 0 ? (
        <p className="tk-muted">No tasks scheduled for this day.</p>
      ) : (
        <ul className="tc-agenda__list">
          {tasks.map((t, i) => (
            <li key={t.id || `${t.scheduleId}-${i}`}>
              <button
                type="button"
                className="tc-agenda__row"
                disabled={Boolean(t.projected)}
                onClick={() => !t.projected && onSelectTask?.(t)}
              >
                <span className={`tc-dot ${t.status === 'COMPLETED' ? 'is-done' : t.overdue ? 'is-overdue' : t.projected ? 'is-projected' : ''}`} />
                <div className="tc-agenda__body">
                  <span className={`tc-agenda__title ${t.status === 'COMPLETED' ? 'is-struck' : ''}`}>
                    {t.title} {t.projected && <em>(Scheduled)</em>}
                  </span>
                  <span className="tc-agenda__meta">{formatDueDateTime(t.dueAt)}</span>
                </div>
                {t.assigneeName && <FlatmateAvatar src={t.assigneeAvatarUrl} name={t.assigneeName} size={24} />}
              </button>
            </li>
          ))}
        </ul>
      )}
    </div>
  );
}
