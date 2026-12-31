import { evaluatePasswordStrength } from '../validators/authValidators';

export function PasswordStrengthMeter({ password }) {
  const { score, label, tone } = evaluatePasswordStrength(password);
  if (!password) return null;

  return (
    <div className={`auth-strength auth-strength--${tone}`} aria-live="polite">
      <div className="auth-strength__bars" aria-hidden="true">
        {[1, 2, 3, 4].map((segment) => (
          <span
            key={segment}
            className={`auth-strength__bar ${score >= segment ? 'is-filled' : ''}`}
          />
        ))}
      </div>
      <div className="auth-strength__meta">
        <span>12+ chars, upper &amp; lowercase, number</span>
        <span className="auth-strength__label">{label}</span>
      </div>
    </div>
  );
}
