import { useState } from 'react';
import { motion } from 'framer-motion';
import { toLocalDateInputValue } from '../../task/utils/taskIcons';
import { CalendarTaskItem } from './CalendarTaskItem';
import { CalendarAgenda } from './CalendarAgenda';

const HEADERS = ['Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat', 'Sun'];

export function MonthlyCalendar({ monthDate, tasks = [], onSelectTask, onPickDate }) {
  const [expandedKey, setExpandedKey] = useState(null);

  const year = monthDate.getFullYear();
  const month = monthDate.getMonth();
  const firstDay = new Date(year, month, 1);
  const startOffset = (firstDay.getDay() + 6) % 7; // Monday = 0
  const daysInMonth = new Date(year, month + 1, 0).getDate();

  const cells = [];
  for (let i = 0; i < startOffset; i++) cells.push(null);
  for (let d = 1; d <= daysInMonth; d++) cells.push(new Date(year, month, d));

  const byDate = new Map();
  tasks.forEach((t) => {
    if (!t.dueAt) return;
    const key = toLocalDateInputValue(new Date(t.dueAt));
    if (!byDate.has(key)) byDate.set(key, []);
    byDate.get(key).push(t);
  });

  const todayKey = toLocalDateInputValue(new Date());
  const expandedTasks = expandedKey ? (byDate.get(expandedKey) || []) : [];

  return (
    <motion.div
      key={`${year}-${month}`}
      initial={{ opacity: 0, y: 6 }}
      animate={{ opacity: 1, y: 0 }}
      transition={{ duration: 0.2 }}
      className="tc-month-wrap"
    >
      <div className="tc-month-head">
        {HEADERS.map((h) => <span key={h}>{h}</span>)}
      </div>
      <div className="tc-month-grid">
        {cells.map((d, idx) => {
          if (!d) return <div key={`empty-${idx}`} className="tc-cell is-empty" />;
          const key = toLocalDateInputValue(d);
          const list = byDate.get(key) || [];
          const isToday = key === todayKey;
          const isExp = key === expandedKey;
          return (
            <div
              key={key}
              className={`tc-cell ${isToday ? 'is-today' : ''} ${isExp ? 'is-selected' : ''}`}
              onClick={() => setExpandedKey(key)}
            >
              <span className="tc-cell__num">{d.getDate()}</span>
              <div className="tc-cell__items">
                {list.slice(0, 2).map((t, i) => (
                  <CalendarTaskItem key={t.id || `${t.scheduleId}-${i}`} task={t} onSelect={onSelectTask} />
                ))}
                {list.length > 2 && (
                  <span className="tc-more">+{list.length - 2} more</span>
                )}
              </div>
            </div>
          );
        })}
      </div>

      {expandedKey && (
        <CalendarAgenda
          dateLabel={new Date(`${expandedKey}T00:00:00`).toLocaleDateString('en-IN', { weekday: 'long', day: 'numeric', month: 'short' })}
          tasks={expandedTasks}
          onSelectTask={onSelectTask}
          onCreateForDate={() => onPickDate?.(expandedKey)}
        />
      )}
    </motion.div>
  );
}
