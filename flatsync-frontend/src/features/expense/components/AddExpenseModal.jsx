import { useEffect, useMemo, useRef, useState } from 'react';
import { createPortal } from 'react-dom';
import { AnimatePresence, motion } from 'framer-motion';
import { ChevronDown, X } from 'lucide-react';
import { useScrollLock } from '../../../hooks/useScrollLock';
import { expenseService } from '../services/expenseService';
import { useExpensePreview } from '../hooks/useExpensePreview';
import { generateIdempotencyKey, suggestCategoryFromTitle } from '../utils/expenseUtils';
import { ExpenseCategorySelector } from './ExpenseCategorySelector';
import { SplitMethodSelector } from './SplitMethodSelector';
import { ExpenseMemberSelector } from './ExpenseMemberSelector';
import { ExactSplitForm } from './ExactSplitForm';
import { PercentageSplitForm } from './PercentageSplitForm';
import { ExpensePreview } from './ExpensePreview';

export function AddExpenseModal({ isOpen, members = [], currentUserId, onClose, onCreated }) {
  const todayStr = useMemo(() => new Date().toISOString().slice(0, 10), []);
  const [title, setTitle] = useState('');
  const [amount, setAmount] = useState('');
  const [category, setCategory] = useState('GROCERIES');
  const [categoryTouched, setCategoryTouched] = useState(false);
  const [paidByUserId, setPaidByUserId] = useState(currentUserId || '');
  const [splitType, setSplitType] = useState('EQUAL');
  const [selectedIds, setSelectedIds] = useState([]);
  const [exactMap, setExactMap] = useState({});
  const [pctMap, setPctMap] = useState({});
  const [expenseDate, setExpenseDate] = useState(todayStr);
  const [description, setDescription] = useState('');
  const [advancedOpen, setAdvancedOpen] = useState(false);
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState('');
  const idemRef = useRef(generateIdempotencyKey('exp'));

  useScrollLock(isOpen);

  useEffect(() => {
    if (!isOpen) return undefined;
    setError('');
    idemRef.current = generateIdempotencyKey('exp');
    setPaidByUserId(currentUserId || members[0]?.userId || '');
    setSelectedIds(members.map((m) => m.userId));
    setExpenseDate(todayStr);
    const onKey = (e) => { if (e.key === 'Escape' && !submitting) onClose?.(); };
    document.addEventListener('keydown', onKey);
    return () => document.removeEventListener('keydown', onKey);
  }, [isOpen, currentUserId, members.length, todayStr, submitting]);

  // Suggest category from title unless manually changed
  useEffect(() => {
    if (categoryTouched || !title.trim()) return;
    const sugg = suggestCategoryFromTitle(title);
    if (sugg) setCategory(sugg);
  }, [title, categoryTouched]);

  const activeParticipants = useMemo(
    () => members.filter((m) => selectedIds.includes(m.userId)),
    [members, selectedIds]
  );

  const participantPayload = useMemo(() => activeParticipants.map((m) => ({
    memberId: m.userId,
    amount: splitType === 'EXACT' ? (exactMap[m.userId] !== '' && exactMap[m.userId] !== undefined ? Number(exactMap[m.userId]) : 0) : null,
    percentage: splitType === 'PERCENTAGE' ? (pctMap[m.userId] !== '' && pctMap[m.userId] !== undefined ? Number(pctMap[m.userId]) : 0) : null,
  })), [activeParticipants, splitType, exactMap, pctMap]);

  const { preview, loading: previewLoading } = useExpensePreview({
    enabled: isOpen,
    totalAmount: amount,
    splitType,
    participants: participantPayload,
  });

  const toggleMember = (uid) => {
    setSelectedIds((prev) => {
      if (prev.includes(uid)) {
        return prev.length > 1 ? prev.filter((id) => id !== uid) : prev;
      }
      return [...prev, uid];
    });
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    if (!title.trim()) { setError('Enter an expense title.'); return; }
    const num = Number(amount);
    if (!num || num <= 0) { setError('Enter a valid amount greater than zero.'); return; }
    if (activeParticipants.length === 0) { setError('Select at least one participant.'); return; }

    setSubmitting(true);
    setError('');
    try {
      const created = await expenseService.create({
        title: title.trim(),
        description: description.trim() || null,
        category,
        totalAmount: num,
        expenseDate,
        paidByUserId: paidByUserId || currentUserId,
        splitType,
        participants: participantPayload,
        idempotencyKey: idemRef.current,
      });
      setTitle('');
      setAmount('');
      setDescription('');
      setCategoryTouched(false);
      setSplitType('EQUAL');
      setExactMap({});
      setPctMap({});
      setAdvancedOpen(false);
      onCreated?.(created);
      onClose?.();
    } catch (err) {
      setError(err?.message || 'Could not save expense.');
    } finally {
      setSubmitting(false);
    }
  };

  const isOtherPayer = paidByUserId && currentUserId && paidByUserId !== currentUserId;

  return createPortal(
    <AnimatePresence>
      {isOpen && (
        <div className="ex-modal-root" role="dialog" aria-modal="true" aria-labelledby="ex-add-title">
          <motion.div className="ex-modal-backdrop" initial={{ opacity: 0 }} animate={{ opacity: 1 }} exit={{ opacity: 0 }} onClick={() => !submitting && onClose?.()} />
          <motion.div className="ex-modal-card" initial={{ opacity: 0, y: 12, scale: 0.98 }} animate={{ opacity: 1, y: 0, scale: 1 }} exit={{ opacity: 0, y: 8, scale: 0.98 }} transition={{ duration: 0.2 }}>
            <div className="ex-modal-head">
              <h2 id="ex-add-title" className="ex-modal-title">Add expense</h2>
              <button type="button" className="ex-icon-btn" aria-label="Close" onClick={onClose}><X size={18} /></button>
            </div>

            {error && <div className="ex-alert-error">{error}</div>}

            <form className="ex-form" onSubmit={handleSubmit}>
              <label className="ex-field">
                <span>Expense title</span>
                <input
                  type="text"
                  className="ex-input"
                  placeholder="Monthly groceries"
                  value={title}
                  onChange={(e) => setTitle(e.target.value)}
                  maxLength={160}
                  autoFocus
                />
              </label>

              <div className="ex-grid-2">
                <label className="ex-field">
                  <span>Amount</span>
                  <div className="ex-money-input-wrap">
                    <span className="ex-money-prefix">₹</span>
                    <input
                      type="number"
                      step="0.01"
                      min="0.01"
                      className="ex-input ex-money-input"
                      placeholder="2000"
                      value={amount}
                      onChange={(e) => setAmount(e.target.value)}
                    />
                  </div>
                </label>

                <label className="ex-field">
                  <span>Category</span>
                  <ExpenseCategorySelector
                    value={category}
                    onChange={(v) => { setCategoryTouched(true); setCategory(v); }}
                  />
                </label>
              </div>

              <div className="ex-grid-2">
                <label className="ex-field">
                  <span>Paid by</span>
                  <select className="ex-input" value={paidByUserId} onChange={(e) => setPaidByUserId(e.target.value)}>
                    {members.map((m) => (
                      <option key={m.userId} value={m.userId}>{m.self ? 'You' : m.displayName}</option>
                    ))}
                  </select>
                </label>

                <label className="ex-field">
                  <span>Date</span>
                  <input type="date" className="ex-input" value={expenseDate} onChange={(e) => setExpenseDate(e.target.value)} />
                </label>
              </div>

              {isOtherPayer && (
                <p className="ex-info-note">
                  Because another flatmate paid, they will receive a notification to confirm before balances update.
                </p>
              )}

              <div className="ex-field">
                <span>Split method</span>
                <SplitMethodSelector value={splitType} onChange={setSplitType} />
              </div>

              <button
                type="button"
                className="ex-advanced-trigger"
                aria-expanded={advancedOpen || splitType !== 'EQUAL'}
                onClick={() => setAdvancedOpen((o) => !o)}
              >
                <span>Split between {activeParticipants.length} member{activeParticipants.length === 1 ? '' : 's'}</span>
                <ChevronDown size={15} style={{ transform: (advancedOpen || splitType !== 'EQUAL') ? 'rotate(180deg)' : 'rotate(0deg)', transition: 'transform 180ms ease' }} />
              </button>

              {(advancedOpen || splitType !== 'EQUAL') && (
                <div className="ex-advanced-body">
                  <ExpenseMemberSelector members={members} selectedIds={selectedIds} onToggle={toggleMember} />
                  {splitType === 'EXACT' && (
                    <ExactSplitForm
                      members={activeParticipants}
                      totalAmount={amount}
                      exactMap={exactMap}
                      onChange={setExactMap}
                    />
                  )}
                  {splitType === 'PERCENTAGE' && (
                    <PercentageSplitForm
                      members={activeParticipants}
                      pctMap={pctMap}
                      onChange={setPctMap}
                    />
                  )}
                </div>
              )}

              <ExpensePreview preview={preview} loading={previewLoading} expanded={advancedOpen || splitType !== 'EQUAL'} />

              <label className="ex-field">
                <span>Optional note</span>
                <textarea
                  className="ex-textarea"
                  rows={2}
                  placeholder="Add a short note..."
                  value={description}
                  onChange={(e) => setDescription(e.target.value)}
                  maxLength={1000}
                />
              </label>

              <div className="ex-modal-foot">
                <button type="button" className="ex-btn-secondary" disabled={submitting} onClick={onClose}>Cancel</button>
                <button type="submit" className="ex-btn-primary" disabled={submitting || (preview && !preview.valid)}>
                  {submitting ? 'Saving…' : 'Save expense'}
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
