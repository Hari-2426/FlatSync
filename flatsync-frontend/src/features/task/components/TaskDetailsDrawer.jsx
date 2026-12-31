import { useEffect, useState } from 'react';
import { createPortal } from 'react-dom';
import { AnimatePresence, motion } from 'framer-motion';
import { ArrowLeftRight, Calendar, Check, Pencil, Repeat, RotateCcw, Trash2, UserCheck, X } from 'lucide-react';
import { useScrollLock } from '../../../hooks/useScrollLock';
import { taskService } from '../services/taskService';
import { FlatmateAvatar } from '../../flatmate/components/FlatmateAvatar';
import { formatDueDateTime, getTaskCategoryIcon } from '../utils/taskIcons';
import { TaskActivityFeed } from './TaskActivityFeed';

export function TaskDetailsDrawer({
  taskId,
  members = [],
  onClose,
  onEdit,
  onSwap,
  onChanged,
}) {
  const [details, setDetails] = useState(null);
  const [loading, setLoading] = useState(false);
  const [busy, setBusy] = useState(false);
  const [note, setNote] = useState('');
  const [reassignOpen, setReassignOpen] = useState(false);
  const [confirmDelete, setConfirmDelete] = useState(false);
  const [deleteScope, setDeleteScope] = useState('THIS_OCCURRENCE');
  const [error, setError] = useState('');

  useScrollLock(Boolean(taskId));

  useEffect(() => {
    if (!taskId) {
      setDetails(null);
      return undefined;
    }
    setLoading(true);
    setError('');
    setReassignOpen(false);
    setConfirmDelete(false);
    setDeleteScope('THIS_OCCURRENCE');
    setNote('');
    taskService.getDetails(taskId)
      .then((res) => setDetails(res))
      .catch((err) => setError(err?.message || 'Could not load task details.'))
      .finally(() => setLoading(false));

    const onKey = (e) => { if (e.key === 'Escape') onClose?.(); };
    document.addEventListener('keydown', onKey);
    return () => document.removeEventListener('keydown', onKey);
  }, [taskId]);

  const runAction = async (fn, msg) => {
    setBusy(true);
    setError('');
    try {
      await fn();
      onChanged?.(msg);
      const fresh = await taskService.getDetails(taskId).catch(() => null);
      if (fresh) setDetails(fresh);
    } catch (err) {
      setError(err?.message || 'Action failed.');
    } finally {
      setBusy(false);
    }
  };

  const t = details?.task;
  const Icon = t ? getTaskCategoryIcon(t.category) : null;

  return createPortal(
    <AnimatePresence>
      {taskId && (
        <div className="tk-drawer-root" role="dialog" aria-modal="true" aria-label="Task details">
          <motion.div className="tk-modal-backdrop" initial={{ opacity: 0 }} animate={{ opacity: 1 }} exit={{ opacity: 0 }} onClick={onClose} />
          <motion.aside
            className="tk-drawer"
            initial={{ x: '100%' }}
            animate={{ x: 0 }}
            exit={{ x: '100%' }}
            transition={{ duration: 0.24, ease: [0.22, 1, 0.36, 1] }}
          >
            <div className="tk-drawer__head">
              <span className="tk-drawer__eyebrow">{t?.categoryLabel || 'Task details'}</span>
              <button type="button" className="tk-icon-btn" aria-label="Close" onClick={onClose}><X size={18} /></button>
            </div>

            {error && <div className="tk-alert-error">{error}</div>}

            {loading || !t ? (
              <p className="tk-muted" style={{ padding: '12px 0' }}>{loading ? 'Loading task…' : 'Task unavailable.'}</p>
            ) : (
              <div className="tk-drawer__body">
                <div className="tk-drawer__title-wrap">
                  {Icon && <span className="tk-item__cat"><Icon size={18} /></span>}
                  <div>
                    <h2 className="tk-drawer__title">{t.title}</h2>
                    <div className="tk-badges">
                      <span className={`tk-status-pill is-${t.status.toLowerCase()}`}>{t.status.replace('_', ' ')}</span>
                      <span className={`tk-pri-pill is-${t.priority.toLowerCase()}`}>{t.priority}</span>
                      {t.overdue && <span className="tk-overdue-pill">Overdue</span>}
                    </div>
                  </div>
                </div>

                {t.description && <p className="tk-drawer__desc">{t.description}</p>}

                <div className="tk-meta-grid">
                  <div className="tk-meta-item">
                    <span className="tk-meta-label">Assigned to</span>
                    <span className="tk-meta-person">
                      {t.assigneeName ? (
                        <>
                          <FlatmateAvatar src={t.assigneeAvatarUrl} name={t.assigneeName} size={22} />
                          <span>{t.assigneeName}{t.assignedToMe ? ' (You)' : ''}</span>
                        </>
                      ) : <span>Unassigned</span>}
                    </span>
                  </div>
                  <div className="tk-meta-item">
                    <span className="tk-meta-label">Due</span>
                    <span className="tk-meta-val"><Calendar size={13} /> {formatDueDateTime(t.dueAt)}</span>
                  </div>
                  <div className="tk-meta-item">
                    <span className="tk-meta-label">Created by</span>
                    <span className="tk-meta-val">{t.createdByName}</span>
                  </div>
                  {details.recurrenceSummary && (
                    <div className="tk-meta-item">
                      <span className="tk-meta-label">Schedule</span>
                      <span className="tk-meta-val"><Repeat size={13} /> {details.recurrenceSummary}</span>
                    </div>
                  )}
                  {details.nextRotationAssigneeName && (
                    <div className="tk-meta-item">
                      <span className="tk-meta-label">Next in rotation</span>
                      <span className="tk-meta-val">{details.nextRotationAssigneeName}</span>
                    </div>
                  )}
                </div>

                {details.canComplete && (
                  <div className="tk-complete-box">
                    <input
                      type="text"
                      className="tk-input"
                      placeholder="Optional completion note..."
                      value={note}
                      onChange={(e) => setNote(e.target.value)}
                      maxLength={500}
                    />
                    <button
                      type="button"
                      className="tk-btn-primary"
                      disabled={busy}
                      onClick={() => runAction(() => taskService.complete(t.id, note.trim() || null), 'Task completed.')}
                    >
                      <Check size={15} /> <span>Mark completed</span>
                    </button>
                  </div>
                )}

                <div className="tk-drawer__actions">
                  {details.canClaim && (
                    <button type="button" className="tk-btn-primary" disabled={busy} onClick={() => runAction(() => taskService.claim(t.id), 'Task claimed.')}>
                      <UserCheck size={14} /> <span>Claim task</span>
                    </button>
                  )}
                  {details.canReopen && (
                    <button type="button" className="tk-btn-secondary-sm" disabled={busy} onClick={() => runAction(() => taskService.reopen(t.id), 'Task reopened.')}>
                      <RotateCcw size={14} /> <span>Reopen</span>
                    </button>
                  )}
                  {details.canRequestSwap && (
                    <button type="button" className="tk-btn-secondary-sm" onClick={() => onSwap?.(t)}>
                      <ArrowLeftRight size={14} /> <span>Request swap</span>
                    </button>
                  )}
                  {details.canEdit && (
                    <button type="button" className="tk-btn-secondary-sm" onClick={() => onEdit?.(t)}>
                      <Pencil size={14} /> <span>Edit</span>
                    </button>
                  )}
                  {details.canAssign && (
                    <button type="button" className="tk-btn-secondary-sm" onClick={() => setReassignOpen((o) => !o)}>
                      <span>Reassign</span>
                    </button>
                  )}
                  {details.canDelete && (
                    <button type="button" className="tk-btn-danger-outline-sm" onClick={() => setConfirmDelete((o) => !o)}>
                      <Trash2 size={14} /> <span>Delete</span>
                    </button>
                  )}
                </div>

                {reassignOpen && details.canAssign && (
                  <div className="tk-sub-panel">
                    <p className="tk-label">Assign to member</p>
                    <div className="tk-reassign-list">
                      <button
                        type="button"
                        className="tk-member-opt"
                        disabled={busy}
                        onClick={() => runAction(() => taskService.assign(t.id, null), 'Task unassigned.').then(() => setReassignOpen(false))}
                      >
                        <span className="tk-member-opt__name">Unassigned</span>
                      </button>
                      {members.map((m) => (
                        <button
                          key={m.userId}
                          type="button"
                          className={`tk-member-opt ${t.assigneeUserId === m.userId ? 'is-selected' : ''}`}
                          disabled={busy}
                          onClick={() => runAction(() => taskService.assign(t.id, m.userId), `Assigned to ${m.displayName}.`).then(() => setReassignOpen(false))}
                        >
                          <FlatmateAvatar src={m.avatarUrl} name={m.displayName} size={24} />
                          <span className="tk-member-opt__name">{m.displayName}</span>
                        </button>
                      ))}
                    </div>
                  </div>
                )}

                {confirmDelete && details.canDelete && (
                  <div className="tk-sub-panel is-danger">
                    <p className="tk-label">Delete this task?</p>
                    {t.recurring && (
                      <div className="tk-seg" style={{ marginBottom: 10 }}>
                        <button type="button" className={`tk-seg__btn ${deleteScope === 'THIS_OCCURRENCE' ? 'is-active' : ''}`} onClick={() => setDeleteScope('THIS_OCCURRENCE')}>This occurrence</button>
                        <button type="button" className={`tk-seg__btn ${deleteScope === 'THIS_AND_FUTURE' ? 'is-active' : ''}`} onClick={() => setDeleteScope('THIS_AND_FUTURE')}>This &amp; future</button>
                      </div>
                    )}
                    <div className="tk-modal-foot">
                      <button type="button" className="tk-btn-secondary-sm" onClick={() => setConfirmDelete(false)}>Cancel</button>
                      <button
                        type="button"
                        className="tk-btn-danger-sm"
                        disabled={busy}
                        onClick={async () => {
                          setBusy(true);
                          try {
                            await taskService.remove(t.id, deleteScope);
                            onChanged?.('Task removed.');
                            onClose?.();
                          } catch (err) {
                            setError(err?.message || 'Could not delete task.');
                          } finally {
                            setBusy(false);
                          }
                        }}
                      >
                        Confirm delete
                      </button>
                    </div>
                  </div>
                )}

                <section className="tk-drawer__sec">
                  <h3 className="tk-sec-title">Activity</h3>
                  <TaskActivityFeed activities={details.activities || []} />
                </section>
              </div>
            )}
          </motion.aside>
        </div>
      )}
    </AnimatePresence>,
    document.body
  );
}
