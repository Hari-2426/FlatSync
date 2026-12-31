import { useEffect, useRef, useState } from 'react';
import { createPortal } from 'react-dom';
import { AnimatePresence, motion } from 'framer-motion';
import { X } from 'lucide-react';
import { useScrollLock } from '../../../hooks/useScrollLock';
import { settlementService } from '../services/settlementService';
import { formatINR, generateIdempotencyKey } from '../../expense/utils/expenseUtils';

const METHODS = [
  { id: 'UPI', label: 'UPI' },
  { id: 'CASH', label: 'Cash' },
  { id: 'BANK_TRANSFER', label: 'Bank transfer' },
  { id: 'OTHER', label: 'Other' },
];

export function SettleUpModal({ isOpen, suggestion, onClose, onSubmitted }) {
  const [amount, setAmount] = useState('');
  const [paymentMethod, setPaymentMethod] = useState('UPI');
  const [paymentDate, setPaymentDate] = useState(new Date().toISOString().slice(0, 10));
  const [note, setNote] = useState('');
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState('');
  const idemRef = useRef(generateIdempotencyKey('set'));

  useScrollLock(isOpen);

  useEffect(() => {
    if (!isOpen || !suggestion) return undefined;
    idemRef.current = generateIdempotencyKey('set');
    const maxPayable = Number(suggestion.remainingAmount ?? suggestion.amount ?? 0);
    setAmount(maxPayable > 0 ? String(maxPayable) : '');
    setPaymentMethod('UPI');
    setPaymentDate(new Date().toISOString().slice(0, 10));
    setNote('');
    setError('');
    const onKey = (e) => { if (e.key === 'Escape' && !submitting) onClose?.(); };
    document.addEventListener('keydown', onKey);
    return () => document.removeEventListener('keydown', onKey);
  }, [isOpen, suggestion, submitting]);

  const handleSubmit = async (e) => {
    e.preventDefault();
    const num = Number(amount);
    if (!num || num <= 0) { setError('Enter a valid payment amount.'); return; }
    setSubmitting(true);
    setError('');
    try {
      const created = await settlementService.create({
        receiverUserId: suggestion.toUserId,
        amount: num,
        paymentMethod,
        paymentDate,
        note: note.trim() || null,
        idempotencyKey: idemRef.current,
      });
      onSubmitted?.(created);
      onClose?.();
    } catch (err) {
      setError(err?.message || 'Could not record payment.');
    } finally {
      setSubmitting(false);
    }
  };

  return createPortal(
    <AnimatePresence>
      {isOpen && suggestion && (
        <div className="ex-modal-root" role="dialog" aria-modal="true" aria-labelledby="st-up-title">
          <motion.div className="ex-modal-backdrop" initial={{ opacity: 0 }} animate={{ opacity: 1 }} exit={{ opacity: 0 }} onClick={() => !submitting && onClose?.()} />
          <motion.div className="ex-modal-card ex-modal-card--sm" initial={{ opacity: 0, scale: 0.98 }} animate={{ opacity: 1, scale: 1 }} exit={{ opacity: 0, scale: 0.98 }}>
            <div className="ex-modal-head">
              <h2 id="st-up-title" className="ex-modal-title">Settle up</h2>
              <button type="button" className="ex-icon-btn" aria-label="Close" onClick={onClose}><X size={18} /></button>
            </div>

            <div className="st-summary-box">
              <div><span>Paying to</span><strong>{suggestion.toUserName}</strong></div>
              <div><span>Outstanding amount</span><strong>{formatINR(suggestion.remainingAmount ?? suggestion.amount)}</strong></div>
            </div>

            <p className="ex-info-note">
              FlatSync records external payments only. It does not transfer money. {suggestion.toUserName} will be asked to confirm receipt.
            </p>

            {error && <div className="ex-alert-error">{error}</div>}

            <form className="ex-form" onSubmit={handleSubmit}>
              <div className="ex-grid-2">
                <label className="ex-field">
                  <span>Amount paid (₹)</span>
                  <input type="number" step="0.01" min="0.01" className="ex-input" value={amount} onChange={(e) => setAmount(e.target.value)} />
                </label>
                <label className="ex-field">
                  <span>Payment date</span>
                  <input type="date" className="ex-input" value={paymentDate} onChange={(e) => setPaymentDate(e.target.value)} />
                </label>
              </div>

              <div className="ex-field">
                <span>Payment method</span>
                <div className="ex-seg">
                  {METHODS.map((m) => (
                    <button key={m.id} type="button" className={`ex-seg__btn ${paymentMethod === m.id ? 'is-active' : ''}`} onClick={() => setPaymentMethod(m.id)}>
                      {m.label}
                    </button>
                  ))}
                </div>
              </div>

              <label className="ex-field">
                <span>Optional note</span>
                <textarea className="ex-textarea" rows={2} placeholder="UTR or short note..." value={note} onChange={(e) => setNote(e.target.value)} maxLength={500} />
              </label>

              <div className="ex-modal-foot">
                <button type="button" className="ex-btn-secondary" disabled={submitting} onClick={onClose}>Cancel</button>
                <button type="submit" className="ex-btn-primary" disabled={submitting}>{submitting ? 'Recording…' : "I've paid"}</button>
              </div>
            </form>
          </motion.div>
        </div>
      )}
    </AnimatePresence>,
    document.body
  );
}
