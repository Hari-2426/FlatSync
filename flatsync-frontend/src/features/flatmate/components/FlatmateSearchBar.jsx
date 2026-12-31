import { useEffect, useRef, useState } from 'react';
import { MapPin, MapPinned, Search, X } from 'lucide-react';
import { locationService } from '../../location/services/locationService';

export function FlatmateSearchBar({
  value = '',
  onChange,
  onSubmit,
  onClear,
  onSelectSuggestion,
  placeholder = 'Search by name, city or locality',
}) {
  const [open, setOpen] = useState(false);
  const [suggestions, setSuggestions] = useState([]);
  const [highlightIdx, setHighlightIdx] = useState(-1);
  const wrapRef = useRef(null);
  const timerRef = useRef(null);
  const abortRef = useRef(null);

  useEffect(() => {
    const close = (e) => {
      if (wrapRef.current && !wrapRef.current.contains(e.target)) setOpen(false);
    };
    document.addEventListener('mousedown', close);
    return () => document.removeEventListener('mousedown', close);
  }, []);

  useEffect(() => {
    if (!open || !value.trim()) {
      setSuggestions([]);
      return undefined;
    }
    clearTimeout(timerRef.current);
    abortRef.current?.abort();
    const controller = new AbortController();
    abortRef.current = controller;

    timerRef.current = setTimeout(() => {
      locationService
        .searchLocations(value, { includeProperties: false, limit: 7, signal: controller.signal })
        .then((res) => {
          if (controller.signal.aborted) return;
          setSuggestions(res || []);
          setHighlightIdx(-1);
        })
        .catch(() => {
          if (!controller.signal.aborted) setSuggestions([]);
        });
    }, 220);

    return () => {
      clearTimeout(timerRef.current);
      controller.abort();
    };
  }, [value, open]);

  const handleKeyDown = (e) => {
    if (e.key === 'ArrowDown' && open && suggestions.length > 0) {
      e.preventDefault();
      setHighlightIdx((p) => (p + 1) % suggestions.length);
    } else if (e.key === 'ArrowUp' && open && suggestions.length > 0) {
      e.preventDefault();
      setHighlightIdx((p) => (p <= 0 ? suggestions.length - 1 : p - 1));
    } else if (e.key === 'Enter') {
      e.preventDefault();
      if (open && highlightIdx >= 0 && suggestions[highlightIdx]) {
        setOpen(false);
        onSelectSuggestion?.(suggestions[highlightIdx]);
      } else {
        setOpen(false);
        onSubmit?.(value);
      }
    } else if (e.key === 'Escape') {
      setOpen(false);
    }
  };

  return (
    <div className="fm-search-wrap" ref={wrapRef}>
      <Search size={17} strokeWidth={1.9} className="fm-search-icon" aria-hidden="true" />
      <input
        type="text"
        className="fm-search-input"
        placeholder={placeholder}
        aria-label={placeholder}
        value={value}
        onFocus={() => setOpen(true)}
        onChange={(e) => {
          onChange?.(e.target.value);
          setOpen(true);
        }}
        onKeyDown={handleKeyDown}
      />
      {value && (
        <button
          type="button"
          className="fm-search-clear"
          aria-label="Clear search"
          onClick={() => {
            onClear ? onClear() : onChange?.('');
            setOpen(false);
          }}
        >
          <X size={15} />
        </button>
      )}

      {open && suggestions.length > 0 && (
        <div className="fm-suggestions" role="listbox" aria-label="Location suggestions">
          {suggestions.map((s, idx) => {
            const Icon = s.type === 'LOCALITY' ? MapPinned : MapPin;
            return (
              <button
                key={`${s.type}-${s.cityId || `${s.city}-${s.locality}-${s.label}`}`}
                type="button"
                role="option"
                aria-selected={idx === highlightIdx}
                className={`fm-suggestion ${idx === highlightIdx ? 'is-highlighted' : ''}`}
                onMouseDown={(e) => {
                  e.preventDefault();
                  setOpen(false);
                  onSelectSuggestion?.(s);
                }}
              >
                <Icon size={14} strokeWidth={1.9} className="fm-suggestion__icon" aria-hidden="true" />
                <span className="fm-suggestion__text">
                  <strong>{s.label}</strong>
                  {s.subtitle && <small>{s.subtitle}</small>}
                </span>
              </button>
            );
          })}
        </div>
      )}
    </div>
  );
}
