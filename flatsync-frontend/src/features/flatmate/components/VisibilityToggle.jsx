import { Loader2 } from 'lucide-react';

/**
 * Accessible sliding visibility switch (220ms thumb transition, loading state).
 */
export function VisibilityToggle({
  checked = false,
  disabled = false,
  isUpdating = false,
  label = 'Toggle flatmate discovery visibility',
  onChange,
  id,
}) {
  const isDisabled = disabled || isUpdating;

  return (
    <button
      id={id}
      type="button"
      role="switch"
      aria-checked={checked}
      aria-busy={isUpdating}
      aria-label={label}
      disabled={isDisabled}
      className={`fm-switch ${checked ? 'is-checked' : ''} ${isUpdating ? 'is-updating' : ''}`}
      onClick={() => {
        if (!isDisabled) onChange?.(!checked);
      }}
    >
      <span className="fm-switch__thumb" aria-hidden="true">
        {isUpdating && <Loader2 size={11} strokeWidth={2.5} className="fm-spin" />}
      </span>
    </button>
  );
}
