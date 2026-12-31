import { useEffect, useRef, useState } from 'react';
import { motion } from 'framer-motion';
import { ArrowLeftRight, MoreHorizontal, Repeat, Trash2, UserCheck } from 'lucide-react';
import { FlatmateAvatar } from '../../flatmate/components/FlatmateAvatar';
import { TaskCheckbox } from './TaskCheckbox';
import { formatDueDateTime, getTaskCategoryIcon } from '../utils/taskIcons';

export function TaskItem({
  task,
  isAdmin,
  onOpenDetails,
  onToggleComplete,
  onClaim,
  onRequestSwap,
  onDelete,
}) {
  const [menuOpen, setMenuOpen] = useState(false);
  const menuRef = useRef(null);
  const Icon = getTaskCategoryIcon(task.category);
  const isCompleted = task.status === 'COMPLETED';
  const canToggle = task.assignedToMe || isAdmin;
  const canClaim = !task.assigneeUserId && !isCompleted;
  const canSwap = task.assignedToMe && !isCompleted && !task.hasPendingSwap;
  const canDelete = isAdmin || (task.assignedToMe && !isCompleted);

  useEffect(() => {
    if (!menuOpen) return undefined;
    const onOut = (e) => {
      if (menuRef.current && !menuRef.current.contains(e.target)) setMenuOpen(false);
    };
    const onEsc = (e) => { if (e.key === 'Escape') setMenuOpen(false); };
    document.addEventListener('mousedown', onOut);
    document.addEventListener('keydown', onEsc);
    return () => {
      document.removeEventListener('mousedown', onOut);
      document.removeEventListener('keydown', onEsc);
    };
  }, [menuOpen]);

  const assigneeLabel = task.assignedToMe
    ? 'Assigned to you'
    : task.assigneeName
      ? task.assigneeName
      : 'Unassigned';

  return (
    <motion.div
      layout="position"
      initial={{ opacity: 0, y: 6 }}
      animate={{ opacity: 1, y: 0 }}
      exit={{ opacity: 0, height: 0, overflow: 'hidden' }}
      transition={{ duration: 0.2 }}
      className={`tk-item ${isCompleted ? 'is-completed' : ''} ${task.overdue ? 'is-overdue' : ''}`}
      onClick={() => onOpenDetails?.(task)}
    >
      <TaskCheckbox
        checked={isCompleted}
        disabled={!canToggle}
        onToggle={() => onToggleComplete?.(task)}
        label={isCompleted ? `Reopen ${task.title}` : `Complete ${task.title}`}
      />

      <span className="tk-item__cat" aria-hidden="true">
        <Icon size={16} strokeWidth={1.85} />
      </span>

      <div className="tk-item__body">
        <div className="tk-item__title-row">
          <span className={`tk-item__title ${isCompleted ? 'is-struck' : ''}`}>{task.title}</span>
          <span className={`tk-pri-dot is-${String(task.priority || 'MEDIUM').toLowerCase()}`} title={`${task.priority} priority`} />
          {task.hasPendingSwap && <span className="tk-swap-tag">Swap pending</span>}
        </div>
        <p className="tk-item__meta">
          <span>{assigneeLabel}</span>
          {task.dueAt && (
            <>
              <span aria-hidden="true">·</span>
              <span className={task.overdue ? 'is-overdue-text' : ''}>{formatDueDateTime(task.dueAt)}</span>
            </>
          )}
          {task.recurring && (
            <>
              <span aria-hidden="true">·</span>
              <span className="tk-rec-meta">
                <Repeat size={11} strokeWidth={2.2} />
                <span>{task.recurrenceType ? task.recurrenceType.charAt(0) + task.recurrenceType.slice(1).toLowerCase() : 'Recurring'}</span>
              </span>
            </>
          )}
        </p>
      </div>

      <div className="tk-item__right" onClick={(e) => e.stopPropagation()}>
        {task.assigneeName ? (
          <FlatmateAvatar src={task.assigneeAvatarUrl} name={task.assigneeName} size={28} />
        ) : canClaim ? (
          <button type="button" className="tk-btn-claim" onClick={() => onClaim?.(task)}>
            <UserCheck size={13} />
            <span>Claim</span>
          </button>
        ) : null}

        <div className="tk-menu-wrap" ref={menuRef}>
          <button
            type="button"
            className="tk-icon-btn"
            aria-label="Task actions"
            onClick={() => setMenuOpen((o) => !o)}
          >
            <MoreHorizontal size={16} />
          </button>
          {menuOpen && (
            <div className="tk-menu" role="menu">
              <button type="button" role="menuitem" className="tk-menu__item" onClick={() => { setMenuOpen(false); onOpenDetails?.(task); }}>
                <span>View details</span>
              </button>
              {canClaim && (
                <button type="button" role="menuitem" className="tk-menu__item" onClick={() => { setMenuOpen(false); onClaim?.(task); }}>
                  <UserCheck size={14} /> <span>Claim task</span>
                </button>
              )}
              {canSwap && (
                <button type="button" role="menuitem" className="tk-menu__item" onClick={() => { setMenuOpen(false); onRequestSwap?.(task); }}>
                  <ArrowLeftRight size={14} /> <span>Request swap</span>
                </button>
              )}
              {canDelete && (
                <button type="button" role="menuitem" className="tk-menu__item is-danger" onClick={() => { setMenuOpen(false); onDelete?.(task); }}>
                  <Trash2 size={14} /> <span>Delete task</span>
                </button>
              )}
            </div>
          )}
        </div>
      </div>
    </motion.div>
  );
}
