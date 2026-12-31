import { ArrowRightLeft, Plus } from 'lucide-react';

export function ExpenseHeader({ householdName, onAddExpense, onSettleUp, canSettle }) {
  return (
    <header className="ex-header">
      <div>
        <h1 className="ex-header__title">Expenses</h1>
        {householdName && <p className="ex-header__sub">{householdName}</p>}
      </div>
      <div className="ex-header__actions">
        <button type="button" className="ex-btn-secondary" onClick={onSettleUp} disabled={!canSettle}>
          <ArrowRightLeft size={15} strokeWidth={2} />
          <span>Settle up</span>
        </button>
        <button type="button" className="ex-btn-primary" onClick={onAddExpense}>
          <Plus size={16} strokeWidth={2.2} />
          <span>Add expense</span>
        </button>
      </div>
    </header>
  );
}
