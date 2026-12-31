import { AnimatePresence } from 'framer-motion';
import { groupTasksForList } from '../utils/taskIcons';
import { TaskItem } from './TaskItem';

export function TaskList({
  tasks = [],
  loading = false,
  isAdmin = false,
  emptyTitle = 'No tasks here yet',
  emptyDescription = 'Add a household task to keep everything moving smoothly.',
  onOpenDetails,
  onToggleComplete,
  onClaim,
  onRequestSwap,
  onDelete,
  onAddTask,
}) {
  if (loading && tasks.length === 0) {
    return (
      <div className="tk-skel-list" aria-busy="true">
        <div className="tk-skel-row" />
        <div className="tk-skel-row" />
        <div className="tk-skel-row" />
      </div>
    );
  }

  if (tasks.length === 0) {
    return (
      <div className="tk-empty-box">
        <p className="tk-empty-box__title">{emptyTitle}</p>
        <p className="tk-empty-box__desc">{emptyDescription}</p>
        {onAddTask && (
          <button type="button" className="tk-btn-secondary" onClick={onAddTask}>
            Add task
          </button>
        )}
      </div>
    );
  }

  const groups = groupTasksForList(tasks);

  return (
    <div className="tk-groups">
      {groups.map((group) => (
        <section key={group.id} className="tk-group">
          <h3 className={`tk-group__head ${group.id === 'overdue' ? 'is-overdue' : ''}`}>
            <span>{group.label}</span>
            <span className="tk-group__count">{group.items.length}</span>
          </h3>
          <div className="tk-list">
            <AnimatePresence initial={false}>
              {group.items.map((task) => (
                <TaskItem
                  key={task.id}
                  task={task}
                  isAdmin={isAdmin}
                  onOpenDetails={onOpenDetails}
                  onToggleComplete={onToggleComplete}
                  onClaim={onClaim}
                  onRequestSwap={onRequestSwap}
                  onDelete={onDelete}
                />
              ))}
            </AnimatePresence>
          </div>
        </section>
      ))}
    </div>
  );
}
