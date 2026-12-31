import './ui.css';

export function EmptyState({ icon, title, description, action = null, className = '' }) {
  return (
    <div className={`fs-empty ${className}`.trim()}>
      {icon && <div className="fs-empty__icon" aria-hidden="true">{icon}</div>}
      <h3 className="fs-empty__title">{title}</h3>
      {description && <p className="fs-empty__desc">{description}</p>}
      {action && <div className="fs-empty__action">{action}</div>}
    </div>
  );
}
