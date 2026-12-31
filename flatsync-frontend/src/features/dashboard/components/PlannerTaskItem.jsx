import { motion } from 'framer-motion';
import { Check, Clock, Repeat } from 'lucide-react';

export function PlannerTaskItem({ task, busy, onComplete, onReopen, onOpenDetails }) {
  const isProjected = Boolean(task.projected);
  const isCompleted = Boolean(task.completed);

  const handleCheckClick = () => {
    if (isProjected || busy) return;
    if (isCompleted) onReopen?.(task);
    else onComplete?.(task);
  };

  return (
    <motion.li
      layout
      className={`db-task-row ${isCompleted ? 'is-completed' : ''}`}
      initial={{ opacity: 0, y: 4 }}
      animate={{ opacity: 1, y: 0 }}
      transition={{ duration: 0.18, ease: [0.22, 1, 0.36, 1] }}
    >
      <div className="db-task-row__left">
        <button
          type="button"
          className={`db-check-btn ${isCompleted ? 'is-checked' : ''} ${isProjected ? 'is-projected' : ''}`}
          disabled={isProjected || busy}
          aria-label={
            isProjected
              ? `${task.title} (scheduled preview)`
              : isCompleted
                ? `Reopen ${task.title}`
                : `Complete ${task.title}`
          }
          onClick={handleCheckClick}
        >
          {isCompleted && (
            <motion.span
              initial={{ scale: 0.5, opacity: 0 }}
              animate={{ scale: 1, opacity: 1 }}
              transition={{ duration: 0.16 }}
              style={{ display: 'inline-flex' }}
            >
              <Check size={13} strokeWidth={2.8} />
            </motion.span>
          )}
        </button>

        <button
          type="button"
          className="db-task-info"
          disabled={isProjected}
          onClick={() => !isProjected && onOpenDetails?.(task)}
        >
          <div className="db-task-title-line">
            <span className="db-task-title">{task.title}</span>
            {task.overdue && !isCompleted && (
              <span className="db-task-pill is-overdue">Overdue</span>
            )}
            {task.priority === 'HIGH' && !isCompleted && !task.overdue && (
              <span className="db-task-pill is-high">High priority</span>
            )}
            {isProjected && (
              <span className="db-task-pill is-projected">Scheduled</span>
            )}
          </div>
          <div className="db-task-sub">
            <span style={{ display: 'inline-flex', alignItems: 'center', gap: 4 }}>
              <Clock size={12} strokeWidth={1.9} aria-hidden="true" />
              <span>{task.dueTimeLabel}</span>
            </span>
            {task.recurrenceLabel && (
              <span style={{ display: 'inline-flex', alignItems: 'center', gap: 4 }}>
                <Repeat size={12} strokeWidth={1.9} aria-hidden="true" />
                <span>{task.recurrenceLabel}</span>
              </span>
            )}
          </div>
        </button>
      </div>

      <div className="db-task-actions">
        {!isProjected && !isCompleted && (
          <button
            type="button"
            className="db-btn-secondary"
            disabled={busy}
            onClick={() => onComplete?.(task)}
          >
            {busy ? 'Saving…' : 'Complete'}
          </button>
        )}
        {!isProjected && isCompleted && (
          <button
            type="button"
            className="db-btn-secondary"
            disabled={busy}
            onClick={() => onReopen?.(task)}
          >
            Undo
          </button>
        )}
      </div>
    </motion.li>
  );
}
