import { createPortal } from 'react-dom';
import { AnimatePresence, motion } from 'framer-motion';
import { formatINR } from '../../expense/utils/expenseUtils';

export function ConfirmSettlementModal({ settlement, busy, onCancel, onConfirm }) {
  return createPortal(
    <AnimatePresence>
      {settlement && (
        <div className="ex-modal-root" role="dialog" aria-modal="true" aria-labelledby="st-conf-title">
          <motion.div className="ex-modal-backdrop" initial={{ opacity: 0 }} animate={{ opacity: 1 }} exit={{ opacity: 0 }} onClick={() => !busy && onCancel?.()} />
          <motion.div className="ex-modal-card ex-modal-card--xs" initial={{ opacity: 0, scale: 0.98 }} animate={{ opacity: 1, scale: 1 }} exit={{ opacity: 0, scale: 0.98 }}>
            <h3 id="st-conf-title" className="ex-modal-title">Confirm payment received?</h3>
            <p className="ex-muted">
              Have you received <strong>{formatINR(settlement.amount)}</strong> from <strong>{settlement.senderName}</strong> via {settlement.paymentMethod.replace(/_/g, ' ')}?
            </p>
            <div className="ex-modal-foot">
              <button type="button" className="ex-btn-secondary" disabled={busy} onClick={onCancel}>Cancel</button>
              <button type="button" className="ex-btn-primary" disabled={busy} onClick={() => onConfirm?.(settlement)}>
                {busy ? 'Confirming…' : 'Confirm received'}
              </button>
            </div>
          </motion.div>
        </div>
      )}
    </AnimatePresence>,
    document.body
  );
}
