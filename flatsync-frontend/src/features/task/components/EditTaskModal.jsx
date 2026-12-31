import { useEffect, useState } from 'react';
import { createPortal } from 'react-dom';
import { AnimatePresence, motion } from 'framer-motion';
import { X } from 'lucide-react';
import { taskService } from '../services/taskService';
import { TASK_CATEGORIES, combineLocalDateTimeToIso, toLocalDateInputValue } from '../utils/taskIcons';
import { TaskPrioritySelector } from './TaskPrioritySelector';

export function EditTaskModal({ task, isAdmin = false, onClose, onSaved }) {
  const [title, setTitle] = useState('');
  const [description, setDescription] = useState('');
  const [category, setCategory] = useState('OTHER');
  const [priority, setPriority] = useState('MEDIUM');
  const [dueDate, setDueDate] = useState('');
  const [dueTime, setDueTime] = useState('20:00');
  const [editScope, setEditScope] = useState('THIS_OCCURRENCE');
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState('');

  useEffect(() => {
    if (!task) return;
    setTitle(task.title || '');
    setDescription(task.description || '');
    setCategory(task.category || 'OTHER');
    setPriority(task.priority || 'MEDIUM');
    setEditScope('THIS_OCCURRENCE');
    setError('');
    if (task.dueAt) {
      const d = new Date(task.dueAt);
      setDueDate(toLocalDateInputValue(d));
      setDueTime(`${String(d.getHours()).padStart(2, '0')}:${String(d.getMinutes()).padStart(2, '0')}`);
    }
  }, [task]);

  const handleSubmit = async (e) => {
    e.preventDefault();
    if (!title.trim()) { setError('Title is required.'); return; }
    setSaving(true);
    setError('');
    try {
      const updated = await taskService.update(task.id, {
        title: title.trim(),
        description: description.trim() || null,
        category,
        priority,
        dueAt: dueDate ? combineLocalDateTimeToIso(dueDate, dueTime) : null,
        editScope: task.recurring && isAdmin ? editScope : 'THIS_OCCURRENCE',
      });
      onSaved?.(updated);
      onClose?.();
    } catch (err) {
      setError(err?.message || 'Could not update task.');
    } finally {
      setSaving(false);
    }
  };

  return createPortal(
    <AnimatePresence>
      {task && (
        <div className="tk-modal-root" role="dialog" aria-modal="true" aria-labelledby="tk-edit-title">
          <motion.div className="tk-modal-backdrop" initial={{ opacity: 0 }} animate={{ opacity: 1 }} exit={{ opacity: 0 }} onClick={() => !saving && onClose?.()} />
          <motion.div className="tk-modal-card tk-modal-card--sm" initial={{ opacity: 0, scale: 0.98 }} animate={{ opacity: 1, scale: 1 }} exit={{ opacity: 0, scale: 0.98 }}>
            <div className="tk-modal-head">
              <h2 id="tk-edit-title" className="tk-modal-title">Edit task</h2>
              <button type="button" className="tk-icon-btn" aria-label="Close" onClick={onClose}><X size={18} /></button>
            </div>
            {error && <div className="tk-alert-error">{error}</div>}
            <form className="tk-form" onSubmit={handleSubmit}>
              <label className="tk-field">
                <span>Title</span>
                <input type="text" className="tk-input" value={title} onChange={(e) => setTitle(e.target.value)} maxLength={160} />
              </label>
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
              <div className="tk-grid-2">
                <label className="tk-field">
                  <span>Due date</span>
                  <input type="date" className="tk-input" value={dueDate} onChange={(e) => setDueDate(e.target.value)} />
                </label>
                <label className="tk-field">
                  <span>Due time</span>
                  <input type="time" className="tk-input" value={dueTime} onChange={(e) => setDueTime(e.target.value)} />
                </label>
              </div>
              <label className="tk-field">
                <span>Description</span>
                <textarea className="tk-textarea" rows={2} value={description} onChange={(e) => setDescription(e.target.value)} maxLength={1000} />
              </label>
              {task.recurring && isAdmin && (
                <div className="tk-field">
                  <span>Apply changes to</span>
                  <div className="tk-seg">
                    <button type="button" className={`tk-seg__btn ${editScope === 'THIS_OCCURRENCE' ? 'is-active' : ''}`} onClick={() => setEditScope('THIS_OCCURRENCE')}>This occurrence</button>
                    <button type="button" className={`tk-seg__btn ${editScope === 'THIS_AND_FUTURE' ? 'is-active' : ''}`} onClick={() => setEditScope('THIS_AND_FUTURE')}>This &amp; future</button>
                  </div>
                </div>
              )}
              <div className="tk-modal-foot">
                <button type="button" className="tk-btn-secondary" disabled={saving} onClick={onClose}>Cancel</button>
                <button type="submit" className="tk-btn-primary" disabled={saving}>{saving ? 'Saving…' : 'Save changes'}</button>
              </div>
            </form>
          </motion.div>
        </div>
      )}
    </AnimatePresence>,
    document.body
  );
}
