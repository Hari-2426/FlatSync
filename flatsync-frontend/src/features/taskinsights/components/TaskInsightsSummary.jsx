export function TaskInsightsSummary({ report }) {
  if (!report) return null;
  const items = [
    { label: 'Completed', value: report.completedTasks ?? 0 },
    { label: 'Pending', value: report.pendingTasks ?? 0 },
    { label: 'Overdue', value: report.overdueTasks ?? 0 },
    { label: 'On time', value: report.completedOnTime ?? 0 },
  ];

  return (
    <div className="ti-summary-strip">
      {items.map((it) => (
        <div key={it.label} className="ti-summary-item">
          <span className="ti-summary-item__val">{it.value}</span>
          <span className="ti-summary-item__label">{it.label}</span>
        </div>
      ))}
    </div>
  );
}
