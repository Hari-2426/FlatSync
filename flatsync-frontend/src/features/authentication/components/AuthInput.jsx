export function AuthInput({
  id,
  label,
  type = 'text',
  value,
  onChange,
  placeholder,
  autoComplete,
  error,
  icon: Icon,
  labelAction,
  disabled = false,
  autoFocus = false,
}) {
  return (
    <div className="auth-field">
      <div className="auth-field__label-row">
        <label htmlFor={id} className="auth-label">
          {label}
        </label>
        {labelAction}
      </div>

      <div className="auth-input-wrap">
        {Icon && <Icon size={17} strokeWidth={1.8} className="auth-input-icon" />}
        <input
          id={id}
          type={type}
          value={value}
          onChange={onChange}
          placeholder={placeholder}
          autoComplete={autoComplete}
          disabled={disabled}
          autoFocus={autoFocus}
          aria-invalid={Boolean(error)}
          aria-describedby={error ? `${id}-error` : undefined}
          className={`auth-input ${Icon ? 'auth-input--with-icon' : ''} ${
            error ? 'has-error' : ''
          }`}
        />
      </div>

      {error && (
        <span id={`${id}-error`} className="auth-field__error" role="alert">
          {error}
        </span>
      )}
    </div>
  );
}
