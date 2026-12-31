import { useEffect, useRef } from 'react';
import '../styles/otp.css';

const LENGTH = 6;

export function OtpInput({ value, onChange, hasError = false, shakeKey = 0, disabled = false }) {
  const inputsRef = useRef([]);
  const digits = Array.from({ length: LENGTH }, (_, index) => value[index] || '');

  useEffect(() => {
    inputsRef.current[0]?.focus();
  }, []);

  const updateAt = (index, digit) => {
    const next = digits.slice();
    next[index] = digit;
    onChange(next.join(''));
  };

  const handleChange = (index, event) => {
    const raw = event.target.value.replace(/\D/g, '');
    if (!raw) {
      updateAt(index, '');
      return;
    }

    // Handle multi-digit mobile autofill or quick typing
    if (raw.length > 1) {
      const next = digits.slice();
      for (let i = 0; i < raw.length && index + i < LENGTH; i += 1) {
        next[index + i] = raw[i];
      }
      onChange(next.join(''));
      const targetIdx = Math.min(index + raw.length, LENGTH - 1);
      inputsRef.current[targetIdx]?.focus();
      return;
    }

    updateAt(index, raw);
    if (index < LENGTH - 1) {
      inputsRef.current[index + 1]?.focus();
    }
  };

  const handleKeyDown = (index, event) => {
    if (event.key === 'Backspace') {
      if (digits[index]) {
        event.preventDefault();
        updateAt(index, '');
      } else if (index > 0) {
        event.preventDefault();
        updateAt(index - 1, '');
        inputsRef.current[index - 1]?.focus();
      }
    } else if (event.key === 'ArrowLeft' && index > 0) {
      event.preventDefault();
      inputsRef.current[index - 1]?.focus();
    } else if (event.key === 'ArrowRight' && index < LENGTH - 1) {
      event.preventDefault();
      inputsRef.current[index + 1]?.focus();
    }
  };

  const handlePaste = (event) => {
    event.preventDefault();
    const pasted = event.clipboardData.getData('text').replace(/\D/g, '').slice(0, LENGTH);
    if (!pasted) return;
    onChange(pasted.padEnd(0, ''));
    const focusIdx = Math.min(pasted.length, LENGTH - 1);
    inputsRef.current[focusIdx]?.focus();
  };

  return (
    <div
      key={shakeKey}
      className={`otp-group ${hasError && shakeKey > 0 ? 'is-shaking' : ''}`}
      role="group"
      aria-label="Six-digit verification code"
      onPaste={handlePaste}
    >
      {digits.map((digit, index) => (
        <input
          key={index}
          ref={(el) => {
            inputsRef.current[index] = el;
          }}
          type="text"
          inputMode="numeric"
          pattern="[0-9]*"
          maxLength={6}
          autoComplete={index === 0 ? 'one-time-code' : 'off'}
          value={digit}
          disabled={disabled}
          aria-label={`Digit ${index + 1} of ${LENGTH}`}
          aria-invalid={hasError}
          onChange={(e) => handleChange(index, e)}
          onKeyDown={(e) => handleKeyDown(index, e)}
          onFocus={(e) => e.target.select()}
          className={`otp-box ${digit ? 'is-filled' : ''} ${hasError ? 'has-error' : ''}`}
        />
      ))}
    </div>
  );
}
