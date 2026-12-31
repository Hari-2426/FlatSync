import { formatINR } from '../utils/expenseUtils';

export function ExpensePreview({ preview, loading, expanded = false }) {
  if (loading && !preview) {
    return <div className="ex-preview is-loading">Calculating split…</div>;
  }
  if (!preview) return null;

  return (
    <div className={`ex-preview ${preview.valid ? 'is-valid' : 'is-invalid'}`}>
      <p className="ex-preview__summary">
        {preview.valid ? preview.summaryText : preview.errorMessage}
      </p>
      {expanded && preview.valid && preview.shares?.length > 0 && (
        <ul className="ex-preview__list">
          {preview.shares.map((s) => (
            <li key={s.memberId} className="ex-preview__row">
              <span>{s.memberName}</span>
              <strong>{formatINR(s.shareAmount)}</strong>
            </li>
          ))}
        </ul>
      )}
    </div>
  );
}
