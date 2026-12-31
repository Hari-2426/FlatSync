import { useEffect, useMemo, useState } from 'react';
import { createPortal } from 'react-dom';
import { AnimatePresence, motion } from 'framer-motion';
import { X } from 'lucide-react';
import { useScrollLock } from '../../../hooks/useScrollLock';
import { taskService } from '../services/taskService';
import {
  QUICK_TASK_SUGGESTIONS,
  TASK_CATEGORIES,
  combineLocalDateTimeToIso,
  toLocalDateInputValue,
} from '../utils/taskIcons';
import { TaskPrioritySelector } from './TaskPrioritySelector';
import { TaskMemberSelector } from './TaskMemberSelector';
import { RecurrenceSelector } from '../../taskrotation/components/RecurrenceSelector';
import { RotationMemberSelector } from '../../taskrotation/components/RotationMemberSelector';
import { RotationPreview } from '../../taskrotation/components/RotationPreview';

export function AddTaskModal({ isOpen, initialDateStr = '', members = [], isAdmin = false, onClose, onCreated }) {
  const todayStr = useMemo(() => toLocalDateInputValue(new Date()), []);
  const tomorrowStr = useMemo(() => {
    const t = new Date();
    t.setDate(t.getDate() + 1);
    return toLocalDateInputValue(t);
  }, []);

  const [title, setTitle] = useState('');
  const [category, setCategory] = useState('KITCHEN_CLEANING');
  const [priority, setPriority] = useState('MEDIUM');
  const [assignmentChoice, setAssignmentChoice] = useState('SELF');
  const [assigneeUserId, setAssigneeUserId] = useState('');
  const [dateMode, setDateMode] = useState('TODAY'); // TODAY | TOMORROW | CUSTOM
  const [dueDate, setDueDate] = useState(todayStr);
  const [dueTime, setDueTime] = useState('20:00');
  const [description, setDescription] = useState('');

  const [recurrenceType, setRecurrenceType] = useState('');
  const [recurrenceInterval, setRecurrenceInterval] = useState(1);
  const [recurrenceUnit, setRecurrenceUnit] = useState('DAYS');
  const [recurrenceDays, setRecurrenceDays] = useState([1]);
  const [targetDayOfMonth, setTargetDayOfMonth] = useState(new Date().getDate());

  const [rotationIds, setRotationIds] = useState([]);
  const [startingUserId, setStartingUserId] = useState('');
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState('');

  useScrollLock(isOpen);

  useEffect(() => {
    if (!isOpen) return undefined;
    setError('');
    if (initialDateStr) {
      setDueDate(initialDateStr);
      setDateMode(initialDateStr === todayStr ? 'TODAY' : initialDateStr === tomorrowStr ? 'TOMORROW' : 'CUSTOM');
    } else {
      setDueDate(todayStr);
      setDateMode('TODAY');
    }
    if (rotationIds.length === 0 && members.length > 0) {
      setRotationIds(members.map((m) => m.userId));
      setStartingUserId(members[0].userId);
    }
    const onKey = (e) => { if (e.key === 'Escape' && !submitting) onClose?.(); };
    document.addEventListener('keydown', onKey);
    return () => document.removeEventListener('keydown', onKey);
  }, [isOpen, initialDateStr, todayStr, tomorrowStr, members.length, submitting]);

  const effectiveDate = dateMode === 'TODAY' ? todayStr : dateMode === 'TOMORROW' ? tomorrowStr : dueDate;
  const filteredSuggestions = title.trim().length > 0
    ? QUICK_TASK_SUGGESTIONS.filter((s) => s.toLowerCase().includes(title.trim().toLowerCase()) && s.toLowerCase() !== title.trim().toLowerCase()).slice(0, 4)
    : QUICK_TASK_SUGGESTIONS.slice(0, 4);

  const handleSubmit = async (e) => {
    e.preventDefault();
    if (!title.trim()) {
      setError('Enter a task title.');
      return;
    }
    if (assignmentChoice === 'MEMBER' && !assigneeUserId) {
      setError('Select a household member.');
      return;
    }
    if (assignmentChoice === 'ROTATION') {
      if (!recurrenceType) {
        setError('Automatic rotation requires a recurring frequency.');
        return;
      }
      if (rotationIds.length === 0) {
        setError('Select at least one member for automatic rotation.');
        return;
      }
    }

    setSubmitting(true);
    setError('');
    try {
      const payload = {
        title: title.trim(),
        description: description.trim() || null,
        category,
        priority,
        dueAt: combineLocalDateTimeToIso(effectiveDate, dueTime),
        assignmentChoice,
        assigneeUserId: assignmentChoice === 'MEMBER' ? assigneeUserId : null,
        recurrenceType: recurrenceType || null,
        recurrenceInterval: recurrenceType === 'CUSTOM' ? recurrenceInterval : 1,
        recurrenceUnit: recurrenceType === 'CUSTOM' ? recurrenceUnit : null,
        recurrenceDays: recurrenceType === 'WEEKLY' ? recurrenceDays : null,
        targetDayOfMonth: recurrenceType === 'MONTHLY' ? targetDayOfMonth : null,
        localDueTime: `${dueTime || '20:00'}:00`,
        startDate: effectiveDate,
        timezone: 'Asia/Kolkata',
        rotationMemberUserIds: assignmentChoice === 'ROTATION' ? rotationIds : null,
        startingMemberUserId: assignmentChoice === 'ROTATION' ? startingUserId : null,
      };
      const created = await taskService.create(payload);
      setTitle('');
      setDescription('');
      setRecurrenceType('');
      setAssignmentChoice('SELF');
      onCreated?.(created);
      onClose?.();
    } catch (err) {
      setError(err?.message || 'Could not create task.');
    } finally {
      setSubmitting(false);
    }
  };

  return createPortal(
    <AnimatePresence>
      {isOpen && (
        <div className="tk-modal-root" role="dialog" aria-modal="true" aria-labelledby="tk-add-title">
          <motion.div className="tk-modal-backdrop" initial={{ opacity: 0 }} animate={{ opacity: 1 }} exit={{ opacity: 0 }} onClick={() => !submitting && onClose?.()} />
          <motion.div className="tk-modal-card" initial={{ opacity: 0, y: 12, scale: 0.98 }} animate={{ opacity: 1, y: 0, scale: 1 }} exit={{ opacity: 0, y: 8, scale: 0.98 }} transition={{ duration: 0.2 }}>
            <div className="tk-modal-head">
              <h2 id="tk-add-title" className="tk-modal-title">Add task</h2>
              <button type="button" className="tk-icon-btn" aria-label="Close" onClick={onClose}><X size={18} /></button>
            </div>

            {error && <div className="tk-alert-error">{error}</div>}

            <form className="tk-form" onSubmit={handleSubmit}>
              <label className="tk-field">
                <span>Task title</span>
                <input
                  type="text"
                  className="tk-input"
                  placeholder="Clean the kitchen"
                  value={title}
                  onChange={(e) => setTitle(e.target.value)}
                  maxLength={160}
                  autoFocus
                />
              </label>

              {filteredSuggestions.length > 0 && (
                <div className="tk-suggestions">
                  {filteredSuggestions.map((s) => (
                    <button key={s} type="button" className="tk-sugg-chip" onClick={() => setTitle(s)}>
                      {s}
                    </button>
                  ))}
                </div>
              )}

              <div className="tk-grid-2">
                <label className="tk-field">
                  <span>Category</span>
                  <select className="tk-input" value={category} onChange={(e) => setCategory(e.target.value)}>
                    {TASK_CATEGORIES.map((c) => <option key={c.code} value={c.code}>{c.label}</option>)}
                  </select>
                </label>

                <div className="tk-field">
                  <span>Priority</span>
                  <TaskPrioritySelector value={priority} onChange={setPriority} />
                </div>
              </div>

              <div className="tk-field">
                <span>Assign to</span>
                <div className="tk-seg" role="radiogroup" aria-label="Assignment option">
                  {[
                    { id: 'SELF', label: 'Myself' },
                    ...(isAdmin ? [{ id: 'MEMBER', label: 'Member' }] : []),
                    ...(isAdmin ? [{ id: 'ROTATION', label: 'Rotation' }] : []),
                    { id: 'UNASSIGNED', label: 'Unassigned' },
                  ].map((opt) => (
                    <button
                      key={opt.id}
                      type="button"
                      className={`tk-seg__btn ${assignmentChoice === opt.id ? 'is-active' : ''}`}
                      onClick={() => {
                        setAssignmentChoice(opt.id);
                        if (opt.id === 'ROTATION' && !recurrenceType) setRecurrenceType('WEEKLY');
                      }}
                    >
                      {opt.label}
                    </button>
                  ))}
                </div>
              </div>

              {assignmentChoice === 'MEMBER' && (
                <TaskMemberSelector members={members} value={assigneeUserId} onChange={setAssigneeUserId} />
              )}

              <div className="tk-grid-2">
                <div className="tk-field">
                  <span>Due date</span>
                  <div className="tk-seg">
                    <button type="button" className={`tk-seg__btn ${dateMode === 'TODAY' ? 'is-active' : ''}`} onClick={() => setDateMode('TODAY')}>Today</button>
                    <button type="button" className={`tk-seg__btn ${dateMode === 'TOMORROW' ? 'is-active' : ''}`} onClick={() => setDateMode('TOMORROW')}>Tomorrow</button>
                    <button type="button" className={`tk-seg__btn ${dateMode === 'CUSTOM' ? 'is-active' : ''}`} onClick={() => setDateMode('CUSTOM')}>Date</button>
                  </div>
                  {dateMode === 'CUSTOM' && (
                    <input type="date" className="tk-input" value={dueDate} onChange={(e) => setDueDate(e.target.value)} style={{ marginTop: 6 }} />
                  )}
                </div>

                <label className="tk-field">
                  <span>Due time</span>
                  <input type="time" className="tk-input" value={dueTime} onChange={(e) => setDueTime(e.target.value)} />
                </label>
              </div>

              <div className="tk-field">
                <span>Repeat</span>
                <RecurrenceSelector
                  recurrenceType={recurrenceType}
                  recurrenceDays={recurrenceDays}
                  recurrenceInterval={recurrenceInterval}
                  recurrenceUnit={recurrenceUnit}
                  targetDayOfMonth={targetDayOfMonth}
                  allowNever={assignmentChoice !== 'ROTATION'}
                  onChange={(patch) => {
                    if ('recurrenceType' in patch) setRecurrenceType(patch.recurrenceType);
                    if ('recurrenceDays' in patch) setRecurrenceDays(patch.recurrenceDays);
                    if ('recurrenceInterval' in patch) setRecurrenceInterval(patch.recurrenceInterval);
                    if ('recurrenceUnit' in patch) setRecurrenceUnit(patch.recurrenceUnit);
                    if ('targetDayOfMonth' in patch) setTargetDayOfMonth(patch.targetDayOfMonth);
                  }}
                />
              </div>

              {assignmentChoice === 'ROTATION' && (
                <div className="tr-box">
                  <RotationMemberSelector
                    members={members}
                    selectedIds={rotationIds}
                    startingUserId={startingUserId}
                    onChangeSelected={setRotationIds}
                    onChangeStarting={setStartingUserId}
                  />
                  <RotationPreview
                    members={members}
                    selectedIds={rotationIds}
                    startingUserId={startingUserId}
                    startDateStr={effectiveDate}
                    dueTimeStr={dueTime}
                    recurrenceType={recurrenceType || 'WEEKLY'}
                    recurrenceInterval={recurrenceInterval}
                    recurrenceUnit={recurrenceUnit}
                    recurrenceDays={recurrenceDays}
                    targetDayOfMonth={targetDayOfMonth}
                  />
                </div>
              )}

              <label className="tk-field">
                <span>Description (optional)</span>
                <textarea
                  className="tk-textarea"
                  rows={2}
                  placeholder="Any helpful notes for the household..."
                  value={description}
                  onChange={(e) => setDescription(e.target.value)}
                  maxLength={1000}
                />
              </label>

              <div className="tk-modal-foot">
                <button type="button" className="tk-btn-secondary" disabled={submitting} onClick={onClose}>Cancel</button>
                <button type="submit" className="tk-btn-primary" disabled={submitting}>
                  {submitting ? 'Creating…' : 'Create task'}
                </button>
              </div>
            </form>
          </motion.div>
        </div>
      )}
    </AnimatePresence>,
    document.body
  );
}
