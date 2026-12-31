import { formatINR } from '../../expense/utils/expenseUtils';

export function PersonalExpenseSummary({ report }) {
  if (!report) return null;
  const items = [
    { label: 'This month', value: formatINR(report.currentMonthTotal || 0) },
    { label: 'Last month', value: formatINR(report.previousMonthTotal || 0) },
    { label: 'My share this month', value: formatINR(report.myTotalShare || 0) },
    { label: 'Paid by me', value: formatINR(report.myTotalPaid || 0) },
  ];

  return (
    <div className="ei-summary-strip">
      {items.map((it) => (
        <div key={it.label} className="ei-summary-item">
          <strong className="ei-summary-item__val">{it.value}</strong>
          <span className="ei-summary-item__label">{it.label}</span>
        </div>
      ))}
    </div>
  );
}
