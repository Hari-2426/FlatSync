import { useRef } from 'react';

export function OtpInput({ value, onChange, disabled }) {
  const refs = useRef([]);
  const digits = Array.from({ length: 6 }, (_, i) => (value || '')[i] || '');

  const setDigit = (idx, ch) => {
    const clean = ch.replace(/\D/g, '').slice(-1);
    const next = [...digits];
    next[idx] = clean;
    onChange(next.join(''));
    if (clean && idx < 5) refs.current[idx + 1]?.focus();
  };

  const handlePaste = (e) => {
    e.preventDefault();
    const pasted = (e.clipboardData.getData('text') || '').replace(/\D/g, '').slice(0, 6);
    if (!pasted) return;
    onChange(pasted);
    refs.current[Math.min(5, pasted.length)]?.focus();
  };

  return (
    <div className="ad-otp-row" onPaste={handlePaste}>
      {digits.map((d, idx) => (
        <input
          key={idx}
          ref={(el) => { refs.current[idx] = el; }}
          type="text"
          inputMode="numeric"
          maxLength={1}
          className="ad-otp-box"
          disabled={disabled}
          aria-label={`Digit ${idx + 1}`}
          value={d}
          onChange={(e) => setDigit(idx, e.target.value)}
          onKeyDown={(e) => {
            if (e.key === 'Backspace' && !d && idx > 0) {
              refs.current[idx - 1]?.focus();
            }
          }}
        />
      ))}
    </div>
  );
}
