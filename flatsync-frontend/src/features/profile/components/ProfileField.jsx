export function ProfileField({ label, value, emptyText = 'Not added', fullWidth = false, badge = null }) {
  const isEmpty = value === null || value === undefined || value === '';
  return (
    <div className={`pf-field ${fullWidth ? 'pf-field--full' : ''}`}>
      <p className="pf-field__label">{label}</p>
      <div className={`pf-field__value ${isEmpty ? 'pf-field__value--empty' : ''}`}>
        <span>{isEmpty ? emptyText : value}</span>
        {badge}
      </div>
    </div>
  );
}
