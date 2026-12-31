import { AnimatePresence, motion } from 'framer-motion';
import { ChevronLeft, ChevronRight, RotateCcw } from 'lucide-react';
import { PlannerDay } from './PlannerDay';
import { PlannerTaskItem } from './PlannerTaskItem';

export function WeeklyPlanner({
  data,
  days,
  selectedDay,
  selectedDate,
  loading,
  error,
  busyTaskId,
  onSelectDate,
  onPrevWeek,
  onNextWeek,
  onToday,
  onCompleteTask,
  onReopenTask,
  onOpenTaskDetails,
  onRetry,
}) {
  // Conditional visibility: hide when user has no active household
  if (!loading && !error && data && !data.available) {
    return null;
  }

  return (
    <motion.section
      className="db-section"
      aria-labelledby="db-planner-heading"
      initial={{ opacity: 0, y: 10 }}
      whileInView={{ opacity: 1, y: 0 }}
      viewport={{ once: true, amount: 0.12 }}
      transition={{ duration: 0.28, ease: [0.22, 1, 0.36, 1] }}
    >
      <div className="db-section__head">
        <h2 id="db-planner-heading" className="db-section__title">Weekly planner</h2>
        {data?.weekLabel && (
          <div className="db-planner-controls">
            <span className="db-planner-range">{data.weekLabel}</span>
            <button
              type="button"
              className="db-planner-nav-btn"
              aria-label="Previous week"
              onClick={onPrevWeek}
            >
              <ChevronLeft size={16} />
            </button>
            <button
              type="button"
              className="db-planner-today-btn"
              onClick={onToday}
            >
              Today
            </button>
            <button
              type="button"
              className="db-planner-nav-btn"
              aria-label="Next week"
              onClick={onNextWeek}
            >
              <ChevronRight size={16} />
            </button>
          </div>
        )}
      </div>

      {error ? (
        <div className="db-error-box" role="alert">
          <span>{error}</span>
          <button type="button" className="db-error-box__retry" onClick={onRetry}>
            <RotateCcw size={14} /> <span>Retry</span>
          </button>
        </div>
      ) : loading && days.length === 0 ? (
        <div className="db-skel-surface">
          <div style={{ display: 'grid', gridTemplateColumns: 'repeat(7, minmax(0, 1fr))', gap: 8 }}>
            {[0, 1, 2, 3, 4, 5, 6].map((i) => (
              <div key={i} className="db-skel" style={{ height: 70, borderRadius: 12 }} />
            ))}
          </div>
        </div>
      ) : (
        <div className="db-surface">
          <div className="db-week-grid" role="group" aria-label="Seven day schedule">
            {days.map((day) => (
              <PlannerDay
                key={day.date}
                day={day}
                selected={day.date === selectedDate}
                onSelect={onSelectDate}
              />
            ))}
          </div>

          {selectedDay && (
            <div className="db-day-detail">
              <div className="db-day-detail__head">
                <h3 className="db-day-detail__title">{selectedDay.fullDateLabel}</h3>
                {selectedDay.totalCount > 0 && (
                  <span className="db-day-detail__meta">
                    {selectedDay.completedCount} of {selectedDay.totalCount} completed
                  </span>
                )}
              </div>

              <AnimatePresence mode="wait">
                <motion.div
                  key={selectedDay.date}
                  initial={{ opacity: 0, y: 4 }}
                  animate={{ opacity: 1, y: 0 }}
                  exit={{ opacity: 0, y: -4 }}
                  transition={{ duration: 0.16, ease: [0.22, 1, 0.36, 1] }}
                >
                  {selectedDay.tasks?.length > 0 ? (
                    <ul className="db-task-list">
                      {selectedDay.tasks.map((task) => (
                        <PlannerTaskItem
                          key={task.key}
                          task={task}
                          busy={Boolean(task.id && busyTaskId === task.id)}
                          onComplete={onCompleteTask}
                          onReopen={onReopenTask}
                          onOpenDetails={onOpenTaskDetails}
                        />
                      ))}
                    </ul>
                  ) : (
                    <p className="db-day-empty">No responsibilities scheduled for this day.</p>
                  )}
                </motion.div>
              </AnimatePresence>
            </div>
          )}
        </div>
      )}
    </motion.section>
  );
}
