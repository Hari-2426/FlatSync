import { EXPENSE_CATEGORIES } from '../utils/expenseUtils';

export function ExpenseCategorySelector({ value = 'OTHER', onChange }) {
  return (
    <select className="ex-input" aria-label="Expense category" value={value} onChange={(e) => onChange?.(e.target.value)}>
      {EXPENSE_CATEGORIES.map((c) => (
        <option key={c.code} value={c.code}>{c.label}</option>
      ))}
    </select>
  );
}
