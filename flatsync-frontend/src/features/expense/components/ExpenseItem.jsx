import { motion } from 'framer-motion';
import { formatINR, getExpenseCategoryIcon } from '../utils/expenseUtils';

export function ExpenseItem({ expense, onOpen }) {
  const Icon = getExpenseCategoryIcon(expense.category);
  const isReversed = expense.status === 'REVERSED';
  const isRejected = expense.status === 'REJECTED';
  const isPending = expense.status === 'PENDING_PAYER_CONFIRMATION';
  const impact = Number(expense.myNetImpact || 0);

  return (
    <motion.button
      type="button"
      initial={{ opacity: 0, y: 5 }}
      animate={{ opacity: 1, y: 0 }}
      transition={{ duration: 0.18 }}
      className={`ex-item ${isReversed || isRejected ? 'is-muted' : ''}`}
      onClick={() => onOpen?.(expense)}
    >
      <span className="ex-item__icon" aria-hidden="true">
        <Icon size={17} strokeWidth={1.85} />
      </span>

      <div className="ex-item__body">
        <div className="ex-item__title-row">
          <span className={`ex-item__title ${isReversed ? 'is-struck' : ''}`}>{expense.title}</span>
          {isPending && <span className="ex-pill is-pending">Awaiting payer</span>}
          {isReversed && <span className="ex-pill is-muted">Reversed</span>}
          {isRejected && <span className="ex-pill is-neg">Declined</span>}
        </div>
        <p className="ex-item__meta">
          <span>Paid by {expense.paidByMe ? 'You' : expense.paidByName}</span>
          <span aria-hidden="true">·</span>
          <span>{expense.expenseDate}</span>
          <span aria-hidden="true">·</span>
          <span>{expense.participantCount} member{expense.participantCount === 1 ? '' : 's'}</span>
        </p>
      </div>

      <div className="ex-item__right">
        <strong className="ex-item__total">{formatINR(expense.totalAmount)}</strong>
        <span className={`ex-item__impact ${impact > 0 ? 'is-pos' : impact < 0 ? 'is-neg' : ''}`}>
          {isReversed || isRejected
            ? 'No balance impact'
            : isPending
              ? 'Pending confirmation'
              : expense.myShareAmount > 0
                ? `Your share ${formatINR(expense.myShareAmount)}`
                : 'Not included'}
        </span>
      </div>
    </motion.button>
  );
}
