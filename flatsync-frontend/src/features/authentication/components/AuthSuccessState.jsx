export function AuthSuccessState({ title, description, actionLabel, onAction }) {
  return (
    <div className="auth-success" role="status" aria-live="polite">
      <div className="auth-success__badge" aria-hidden="true">
        <svg width="32" height="32" viewBox="0 0 32 32" fill="none">
          <path
            d="M8 16.8L13.6 22.4L24.5 10.5"
            stroke="currentColor"
            strokeWidth="2.8"
            strokeLinecap="round"
            strokeLinejoin="round"
            className="auth-success__check"
          />
        </svg>
      </div>
      <h3 className="auth-success__title">{title}</h3>
      <p className="auth-success__desc">{description}</p>
      {actionLabel && onAction && (
        <button
          type="button"
          className="fs-btn fs-btn--navy"
          onClick={onAction}
        >
          {actionLabel}
        </button>
      )}
    </div>
  );
}
