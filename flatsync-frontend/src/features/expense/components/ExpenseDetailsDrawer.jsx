import { useEffect, useState } from 'react';
import { createPortal } from 'react-dom';
import { AnimatePresence, motion } from 'framer-motion';
import { Check, Pencil, Trash2, X } from 'lucide-react';
import { useScrollLock } from '../../../hooks/useScrollLock';
import { expenseService } from '../services/expenseService';
import { FlatmateAvatar } from '../../flatmate/components/FlatmateAvatar';
import { formatINR, getExpenseCategoryIcon } from '../utils/expenseUtils';

export function ExpenseDetailsDrawer({ expenseId, onClose, onEdit, onChanged }) {
  const [details, setDetails] = useState(null);
  const [loading, setLoading] = useState(false);
  const [busy, setBusy] = useState(false);
  const [confirmDelete, setConfirmDelete] = useState(false);
  const [error, setError] = useState('');

  useScrollLock(Boolean(expenseId));

  useEffect(() => {
    if (!expenseId) { setDetails(null); return undefined; }
    setLoading(true);
    setError('');
    setConfirmDelete(false);
    expenseService.getDetails(expenseId)
      .then((res) => setDetails(res))
      .catch((err) => setError(err?.message || 'Unable to load expense details.'))
      .finally(() => setLoading(false));
    const onKey = (e) => { if (e.key === 'Escape') onClose?.(); };
    document.addEventListener('keydown', onKey);
    return () => document.removeEventListener('keydown', onKey);
  }, [expenseId]);

  const e = details?.expense;
  const Icon = e ? getExpenseCategoryIcon(e.category) : null;

  const runAction = async (fn, msg) => {
    setBusy(true);
    setError('');
    try {
      await fn();
      onChanged?.(msg);
      const fresh = await expenseService.getDetails(expenseId).catch(() => null);
      if (fresh) setDetails(fresh);
    } catch (err) {
      setError(err?.message || 'Action failed.');
    } finally {
      setBusy(false);
    }
  };

  return createPortal(
    <AnimatePresence>
      {expenseId && (
        <div className="ex-drawer-root" role="dialog" aria-modal="true" aria-label="Expense details">
          <motion.div className="ex-modal-backdrop" initial={{ opacity: 0 }} animate={{ opacity: 1 }} exit={{ opacity: 0 }} onClick={onClose} />
          <motion.aside
            className="ex-drawer"
            initial={{ x: '100%' }}
            animate={{ x: 0 }}
            exit={{ x: '100%' }}
            transition={{ duration: 0.24, ease: [0.22, 1, 0.36, 1] }}
          >
            <div className="ex-drawer__head">
              <span className="ex-drawer__eyebrow">{e?.categoryLabel || 'Expense details'}</span>
              <button type="button" className="ex-icon-btn" aria-label="Close" onClick={onClose}><X size={18} /></button>
            </div>

            {error && <div className="ex-alert-error">{error}</div>}

            {loading || !e ? (
              <p className="ex-muted">{loading ? 'Loading expense…' : 'Expense unavailable.'}</p>
            ) : (
              <div className="ex-drawer__body">
                <div className="ex-drawer__hero">
                  {Icon && <span className="ex-item__icon"><Icon size={20} /></span>}
                  <div>
                    <h2 className="ex-drawer__title">{e.title}</h2>
                    <p className="ex-drawer__amount">{formatINR(e.totalAmount)}</p>
                  </div>
                </div>

                {e.description && <p className="ex-drawer__desc">{e.description}</p>}

                <div className="ex-meta-grid">
                  <div><span className="ex-meta-label">Paid by</span><strong className="ex-meta-val">{e.paidByMe ? 'You' : e.paidByName}</strong></div>
                  <div><span className="ex-meta-label">Date</span><strong className="ex-meta-val">{e.expenseDate}</strong></div>
                  <div><span className="ex-meta-label">Split method</span><strong className="ex-meta-val">{e.splitType}</strong></div>
                  <div><span className="ex-meta-label">Status</span><strong className="ex-meta-val">{e.status.replace(/_/g, ' ')}</strong></div>
                </div>

                {e.canConfirmPayer && (
                  <div className="ex-payer-bar">
                    <p className="ex-muted">Confirm that you paid <strong>{formatINR(e.totalAmount)}</strong> for this expense.</p>
                    <div className="ex-drawer__actions">
                      <button type="button" className="ex-btn-secondary-sm" disabled={busy} onClick={() => runAction(() => expenseService.rejectPayer(e.id), 'Expense rejected.')}>Decline</button>
                      <button type="button" className="ex-btn-primary-sm" disabled={busy} onClick={() => runAction(() => expenseService.confirmPayer(e.id), 'Expense confirmed and posted.')}>
                        <Check size={14} /> <span>Confirm paid</span>
                      </button>
                    </div>
                  </div>
                )}

                <section className="ex-drawer__sec">
                  <h3 className="ex-sec-title">Split breakdown</h3>
                  <ul className="ex-split-detail">
                    {(e.splits || []).map((s) => (
                      <li key={s.id} className="ex-split-detail__row">
                        <span className="ex-split-row__who">
                          <FlatmateAvatar src={s.memberAvatarUrl} name={s.memberName} size={24} />
                          <span>{s.memberName}</span>
                        </span>
                        <strong>{formatINR(s.shareAmount)}</strong>
                      </li>
                    ))}
                  </ul>
                </section>

                {(e.canEdit || e.canDelete) && (
                  <div className="ex-drawer__actions">
                    {e.canEdit && (
                      <button type="button" className="ex-btn-secondary-sm" onClick={() => onEdit?.(e)}>
                        <Pencil size={13} /> <span>Edit</span>
                      </button>
                    )}
                    {e.canDelete && (
                      <button type="button" className="ex-btn-danger-outline-sm" onClick={() => setConfirmDelete((v) => !v)}>
                        <Trash2 size={13} /> <span>Delete expense</span>
                      </button>
                    )}
                  </div>
                )}

                {confirmDelete && (
                  <div className="ex-confirm-box">
                    <p><strong>Delete this expense?</strong> Affected balances will be recalculated via an audited reversal.</p>
                    <div className="ex-modal-foot">
                      <button type="button" className="ex-btn-secondary-sm" onClick={() => setConfirmDelete(false)}>Cancel</button>
                      <button
                        type="button"
                        className="ex-btn-danger-sm"
                        disabled={busy}
                        onClick={async () => {
                          setBusy(true);
                          try {
                            await expenseService.remove(e.id, 'Deleted by creator');
                            onChanged?.('Expense reversed.');
                            onClose?.();
                          } catch (err) {
                            setError(err?.message || 'Could not reverse expense.');
                          } finally {
                            setBusy(false);
                          }
                        }}
                      >
                        Delete expense
                      </button>
                    </div>
                  </div>
                )}

                <section className="ex-drawer__sec">
                  <h3 className="ex-sec-title">Revision history</h3>
                  <ul className="ex-rev-list">
                    {(details.revisions || []).map((r) => (
                      <li key={r.id} className="ex-rev-item">
                        <strong>Rev {r.revisionNumber} · {r.actionType.replace(/_/g, ' ')}</strong>
                        <span>by {r.changedByName}{r.reason ? ` — ${r.reason}` : ''}</span>
                      </li>
                    ))}
                  </ul>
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
