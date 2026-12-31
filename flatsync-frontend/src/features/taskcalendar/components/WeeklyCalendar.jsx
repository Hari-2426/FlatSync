import { useState } from 'react';
import { motion } from 'framer-motion';
import { toLocalDateInputValue } from '../../task/utils/taskIcons';
import { CalendarTaskItem } from './CalendarTaskItem';
import { CalendarAgenda } from './CalendarAgenda';

const DAY_NAMES = ['Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat', 'Sun'];

export function WeeklyCalendar({ weekStart, tasks = [], onSelectTask, onPickDate }) {
  const [selectedKey, setSelectedKey] = useState(toLocalDateInputValue(new Date()));

  const days = [];
  for (let i = 0; i < 7; i++) {
    const d = new Date(weekStart.getTime());
    d.setDate(weekStart.getDate() + i);
    days.push(d);
  }

  const byDate = new Map();
  tasks.forEach((t) => {
    if (!t.dueAt) return;
    const key = toLocalDateInputValue(new Date(t.dueAt));
    if (!byDate.has(key)) byDate.set(key, []);
    byDate.get(key).push(t);
  });

  const todayKey = toLocalDateInputValue(new Date());
  const activeKey = days.some((d) => toLocalDateInputValue(d) === selectedKey)
    ? selectedKey
    : toLocalDateInputValue(days[0]);
  const activeTasks = byDate.get(activeKey) || [];
  const activeDateObj = days.find((d) => toLocalDateInputValue(d) === activeKey) || days[0];

  return (
    <motion.div
      key={weekStart.toISOString()}
      initial={{ opacity: 0, x: 8 }}
      animate={{ opacity: 1, x: 0 }}
      transition={{ duration: 0.2 }}
      className="tc-week-wrap"
    >
      <div className="tc-week-grid">
        {days.map((d, idx) => {
          const key = toLocalDateInputValue(d);
          const list = byDate.get(key) || [];
          const isToday = key === todayKey;
          const isSel = key === activeKey;
          return (
            <div
              key={key}
              className={`tc-day-col ${isToday ? 'is-today' : ''} ${isSel ? 'is-selected' : ''}`}
              onClick={() => setSelectedKey(key)}
            >
              <div className="tc-day-col__head">
                <span className="tc-day-name">{DAY_NAMES[idx]}</span>
                <span className="tc-day-num">{d.getDate()}</span>
              </div>
              <div className="tc-day-col__items">
                {list.slice(0, 4).map((t, i) => (
                  <CalendarTaskItem key={t.id || `${t.scheduleId}-${i}`} task={t} onSelect={onSelectTask} />
                ))}
                {list.length > 4 && (
                  <span className="tc-more">+{list.length - 4} more</span>
                )}
              </div>
            </div>
          );
        })}
      </div>

      <CalendarAgenda
        dateLabel={activeDateObj.toLocaleDateString('en-IN', { weekday: 'long', day: 'numeric', month: 'short' })}
        tasks={activeTasks}
        onSelectTask={onSelectTask}
        onCreateForDate={() => onPickDate?.(activeKey)}
      />
    </motion.div>
  );
}
