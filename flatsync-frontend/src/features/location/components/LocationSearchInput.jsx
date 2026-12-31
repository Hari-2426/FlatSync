import { forwardRef } from 'react';
import { Search, X } from 'lucide-react';

export const LocationSearchInput = forwardRef(function LocationSearchInput(
  {
    value = '',
    onChange,
    onClear,
    onKeyDown,
    onFocus,
    placeholder = 'Search city or locality',
    autoFocus = false,
    inputId,
  },
  ref
) {
  return (
    <div className="loc-search-wrap">
      <Search size={16} strokeWidth={1.9} className="loc-search-icon" aria-hidden="true" />
      <input
        ref={ref}
        id={inputId}
        type="text"
        autoFocus={autoFocus}
        className="loc-search-input"
        placeholder={placeholder}
        value={value}
        aria-label={placeholder}
        onFocus={onFocus}
        onChange={(e) => onChange?.(e.target.value)}
        onKeyDown={onKeyDown}
        autoComplete="off"
      />
      {value && (
        <button
          type="button"
          className="loc-search-clear"
          aria-label="Clear location search"
          onClick={() => onClear?.()}
        >
          <X size={15} strokeWidth={2} />
        </button>
      )}
    </div>
  );
});
