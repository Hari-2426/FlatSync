import { useEffect, useState } from 'react';
import { createPortal } from 'react-dom';
import { AnimatePresence, motion } from 'framer-motion';
import { X } from 'lucide-react';
import { expenseService } from '../services/expenseService';
import { formatINR } from '../utils/expenseUtils';
import { ExpenseCategorySelector } from './ExpenseCategorySelector';

export function EditExpenseModal({ expense, onClose, onSaved }) {
  const [title, setTitle] = useState('');
  const [amount, setAmount] = useState('');
  const [category, setCategory] = useState('OTHER');
  const [expenseDate, setExpenseDate] = useState('');
  const [description, setDescription] = useState('');
  const [reason, setReason] = useState('');
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState('');

  useEffect(() => {
    if (!expense) return;
    setTitle(expense.title || '');
    setAmount(String(expense.totalAmount ?? ''));
    setCategory(expense.category || 'OTHER');
    setExpenseDate(expense.expenseDate || '');
    setDescription(expense.description || '');
    setReason('');
    setError('');
  }, [expense]);

  const handleSubmit = async (e) => {
    e.preventDefault();
    const num = Number(amount);
    if (!title.trim() || !num || num <= 0) {
      setError('Enter a valid title and amount.');
      return;
    }
    setSaving(true);
    setError('');
    try {
      const updated = await expenseService.update(expense.id, {
        title: title.trim(),
        totalAmount: num,
        category,
        expenseDate,
        description: description.trim() || null,
        reason: reason.trim() || null,
      });
      onSaved?.(updated);
      onClose?.();
    } catch (err) {
      setError(err?.message || 'Could not update expense.');
    } finally {
      setSaving(false);
    }
  };

  return createPortal(
    <AnimatePresence>
      {expense && (
        <div className="ex-modal-root" role="dialog" aria-modal="true" aria-labelledby="ex-edit-title">
          <motion.div className="ex-modal-backdrop" initial={{ opacity: 0 }} animate={{ opacity: 1 }} exit={{ opacity: 0 }} onClick={() => !saving && onClose?.()} />
          <motion.div className="ex-modal-card ex-modal-card--sm" initial={{ opacity: 0, scale: 0.98 }} animate={{ opacity: 1, scale: 1 }} exit={{ opacity: 0, scale: 0.98 }}>
            <div className="ex-modal-head">
              <h2 id="ex-edit-title" className="ex-modal-title">Edit expense</h2>
              <button type="button" className="ex-icon-btn" aria-label="Close" onClick={onClose}><X size={18} /></button>
            </div>
            <p className="ex-info-note">
              Original amount: <strong>{formatINR(expense.totalAmount)}</strong>
              {Number(amount) > 0 && Number(amount) !== Number(expense.totalAmount) && (
                <> → Updated: <strong>{formatINR(amount)}</strong></>
              )}
              . Updating this expense will recalculate balances for the affected flatmates.
            </p>
            {error && <div className="ex-alert-error">{error}</div>}
            <form className="ex-form" onSubmit={handleSubmit}>
              <label className="ex-field">
                <span>Title</span>
                <input type="text" className="ex-input" value={title} onChange={(e) => setTitle(e.target.value)} maxLength={160} />
              </label>
              <div className="ex-grid-2">
                <label className="ex-field">
                  <span>Amount (₹)</span>
                  <input type="number" step="0.01" min="0.01" className="ex-input" value={amount} onChange={(e) => setAmount(e.target.value)} />
                </label>
                <label className="ex-field">
                  <span>Category</span>
                  <ExpenseCategorySelector value={category} onChange={setCategory} />
                </label>
              </div>
              <label className="ex-field">
                <span>Date</span>
                <input type="date" className="ex-input" value={expenseDate} onChange={(e) => setExpenseDate(e.target.value)} />
              </label>
              <label className="ex-field">
                <span>Reason for edit (optional)</span>
                <input type="text" className="ex-input" placeholder="Corrected bill amount" value={reason} onChange={(e) => setReason(e.target.value)} maxLength={500} />
              </label>
              <div className="ex-modal-foot">
                <button type="button" className="ex-btn-secondary" disabled={saving} onClick={onClose}>Cancel</button>
                <button type="submit" className="ex-btn-primary" disabled={saving}>{saving ? 'Updating…' : 'Update expense'}</button>
              </div>
            </form>
          </motion.div>
        </div>
      )}
    </AnimatePresence>,
    document.body
  );
}
