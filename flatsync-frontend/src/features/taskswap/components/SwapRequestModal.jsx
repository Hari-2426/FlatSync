import { useEffect, useState } from 'react';
import { createPortal } from 'react-dom';
import { AnimatePresence, motion } from 'framer-motion';
import { ArrowLeftRight, X } from 'lucide-react';
import { useScrollLock } from '../../../hooks/useScrollLock';
import { taskService } from '../../task/services/taskService';
import { taskSwapService } from '../services/taskSwapService';
import { FlatmateAvatar } from '../../flatmate/components/FlatmateAvatar';
import { formatDueDateTime } from '../../task/utils/taskIcons';

export function SwapRequestModal({ offeredTask, members = [], currentUserId, onClose, onSubmitted }) {
  const [selectedUserId, setSelectedUserId] = useState('');
  const [candidateTasks, setCandidateTasks] = useState([]);
  const [requestedTaskId, setRequestedTaskId] = useState('');
  const [message, setMessage] = useState('');
  const [loadingTasks, setLoadingTasks] = useState(false);
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState('');

  useScrollLock(Boolean(offeredTask));

  const otherMembers = members.filter((m) => m.userId !== currentUserId);

  useEffect(() => {
    if (!offeredTask) return undefined;
    setError('');
    setMessage('');
    setRequestedTaskId('');
    const first = otherMembers[0]?.userId || '';
    setSelectedUserId(first);
    const onKey = (e) => { if (e.key === 'Escape' && !submitting) onClose?.(); };
    document.addEventListener('keydown', onKey);
    return () => document.removeEventListener('keydown', onKey);
  }, [offeredTask]);

  useEffect(() => {
    if (!offeredTask || !selectedUserId) {
      setCandidateTasks([]);
      return;
    }
    setLoadingTasks(true);
    setRequestedTaskId('');
    taskService.list({ scope: 'ALL', assigneeUserId: selectedUserId })
      .then((res) => {
        const list = (res?.items || []).filter(
          (t) => (t.status === 'PENDING' || t.status === 'IN_PROGRESS') && !t.hasPendingSwap && t.id !== offeredTask.id
        );
        setCandidateTasks(list);
        if (list.length > 0) setRequestedTaskId(list[0].id);
      })
      .catch(() => setCandidateTasks([]))
      .finally(() => setLoadingTasks(false));
  }, [offeredTask, selectedUserId]);

  const handleSubmit = async (e) => {
    e.preventDefault();
    if (!requestedTaskId) {
      setError('Select one of their eligible tasks to swap.');
      return;
    }
    setSubmitting(true);
    setError('');
    try {
      const created = await taskSwapService.create({
        offeredTaskId: offeredTask.id,
        requestedTaskId,
        message: message.trim() || null,
      });
      onSubmitted?.(created);
      onClose?.();
    } catch (err) {
      setError(err?.message || 'Could not send swap request.');
    } finally {
      setSubmitting(false);
    }
  };

  return createPortal(
    <AnimatePresence>
      {offeredTask && (
        <div className="tk-modal-root" role="dialog" aria-modal="true" aria-labelledby="ts-swap-title">
          <motion.div className="tk-modal-backdrop" initial={{ opacity: 0 }} animate={{ opacity: 1 }} exit={{ opacity: 0 }} onClick={() => !submitting && onClose?.()} />
          <motion.div className="tk-modal-card tk-modal-card--sm" initial={{ opacity: 0, scale: 0.98 }} animate={{ opacity: 1, scale: 1 }} exit={{ opacity: 0, scale: 0.98 }}>
            <div className="tk-modal-head">
              <div>
                <h2 id="ts-swap-title" className="tk-modal-title">Request task swap</h2>
                <p className="tk-muted">Offer: <strong>{offeredTask.title}</strong></p>
              </div>
              <button type="button" className="tk-icon-btn" aria-label="Close" onClick={onClose}><X size={18} /></button>
            </div>

            {error && <div className="tk-alert-error">{error}</div>}

            {otherMembers.length === 0 ? (
              <p className="tk-muted">Invite another member to your flat before requesting task swaps.</p>
            ) : (
              <form className="tk-form" onSubmit={handleSubmit}>
                <div className="tk-field">
                  <span>Swap with</span>
                  <div className="ts-members">
                    {otherMembers.map((m) => (
                      <button
                        key={m.userId}
                        type="button"
                        className={`tr-chip-member ${selectedUserId === m.userId ? 'is-selected' : ''}`}
                        onClick={() => setSelectedUserId(m.userId)}
                      >
                        <FlatmateAvatar src={m.avatarUrl} name={m.displayName} size={22} />
                        <span>{m.displayName}</span>
                      </button>
                    ))}
                  </div>
                </div>

                <div className="tk-field">
                  <span>Their task</span>
                  {loadingTasks ? (
                    <p className="tk-muted">Loading eligible tasks…</p>
                  ) : candidateTasks.length === 0 ? (
                    <p className="tk-muted">No swappable pending tasks assigned to this member.</p>
                  ) : (
                    <div className="ts-task-list" role="radiogroup">
                      {candidateTasks.map((ct) => (
                        <button
                          key={ct.id}
                          type="button"
                          role="radio"
                          aria-checked={requestedTaskId === ct.id}
                          className={`tk-member-opt ${requestedTaskId === ct.id ? 'is-selected' : ''}`}
                          onClick={() => setRequestedTaskId(ct.id)}
                        >
                          <div className="ts-task-opt">
                            <strong>{ct.title}</strong>
                            <span>{formatDueDateTime(ct.dueAt)}</span>
                          </div>
                          <span className="tk-radio-dot" aria-hidden="true" />
                        </button>
                      ))}
                    </div>
                  )}
                </div>

                <label className="tk-field">
                  <span>Message (optional)</span>
                  <textarea
                    className="tk-textarea"
                    rows={2}
                    placeholder="Can we exchange tasks? I will be travelling today."
                    value={message}
                    onChange={(e) => setMessage(e.target.value)}
                    maxLength={500}
                  />
                </label>

                <div className="tk-modal-foot">
                  <button type="button" className="tk-btn-secondary" disabled={submitting} onClick={onClose}>Cancel</button>
                  <button type="submit" className="tk-btn-primary" disabled={submitting || !requestedTaskId}>
                    <ArrowLeftRight size={14} />
                    <span>{submitting ? 'Sending…' : 'Send swap request'}</span>
                  </button>
                </div>
              </form>
            )}
          </motion.div>
        </div>
      )}
    </AnimatePresence>,
    document.body
  );
}
