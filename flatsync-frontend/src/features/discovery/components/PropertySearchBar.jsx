import { useEffect, useRef, useState } from 'react';
import { Building2, MapPin, MapPinned, Search, X } from 'lucide-react';
import { locationService } from '../../location/services/locationService';

const TYPE_META = {
  CITY: { label: 'Cities', Icon: MapPin },
  LOCALITY: { label: 'Localities', Icon: MapPinned },
  PROPERTY: { label: 'Properties', Icon: Building2 },
};

export function PropertySearchBar({
  value = '',
  onChange,
  onSubmit,
  onClear,
  onSelectSuggestion,
  placeholder = 'Search city, locality or property',
}) {
  const [open, setOpen] = useState(false);
  const [suggestions, setSuggestions] = useState([]);
  const [isLoading, setIsLoading] = useState(false);
  const [highlightIdx, setHighlightIdx] = useState(-1);
  const wrapRef = useRef(null);
  const timerRef = useRef(null);
  const abortRef = useRef(null);

  useEffect(() => {
    const close = (e) => {
      if (wrapRef.current && !wrapRef.current.contains(e.target)) {
        setOpen(false);
      }
    };
    document.addEventListener('mousedown', close);
    return () => document.removeEventListener('mousedown', close);
  }, []);

  useEffect(() => {
    if (!open) return undefined;
    clearTimeout(timerRef.current);
    abortRef.current?.abort();

    const controller = new AbortController();
    abortRef.current = controller;
    setIsLoading(true);

    timerRef.current = setTimeout(() => {
      locationService
        .searchLocations(value, { includeProperties: true, limit: 9, signal: controller.signal })
        .then((res) => {
          if (controller.signal.aborted) return;
          setSuggestions(res || []);
          setHighlightIdx(-1);
        })
        .catch(() => {
          if (!controller.signal.aborted) setSuggestions([]);
        })
        .finally(() => {
          if (!controller.signal.aborted) setIsLoading(false);
        });
    }, 220);

    return () => {
      clearTimeout(timerRef.current);
      controller.abort();
    };
  }, [value, open]);

  const pick = (s) => {
    setOpen(false);
    setHighlightIdx(-1);
    onSelectSuggestion?.(s);
  };

  const handleKeyDown = (e) => {
    if (e.key === 'ArrowDown' && open && suggestions.length > 0) {
      e.preventDefault();
      setHighlightIdx((prev) => (prev + 1) % suggestions.length);
    } else if (e.key === 'ArrowUp' && open && suggestions.length > 0) {
      e.preventDefault();
      setHighlightIdx((prev) => (prev <= 0 ? suggestions.length - 1 : prev - 1));
    } else if (e.key === 'Enter') {
      e.preventDefault();
      if (open && highlightIdx >= 0 && suggestions[highlightIdx]) {
        pick(suggestions[highlightIdx]);
      } else {
        setOpen(false);
        onSubmit?.(value);
      }
    } else if (e.key === 'Escape') {
      setOpen(false);
    }
  };

  // Group suggestions cleanly while keeping flat keyboard index
  const groups = [];
  const groupMap = {};
  suggestions.forEach((s, flatIdx) => {
    const type = s.type === 'LISTING' ? 'PROPERTY' : s.type || 'CITY';
    if (groupMap[type] === undefined) {
      groupMap[type] = groups.length;
      groups.push({ type, items: [] });
    }
    groups[groupMap[type]].items.push({ s, flatIdx });
  });

  return (
    <div className="fd-search-wrap" ref={wrapRef}>
      <Search size={18} strokeWidth={1.9} className="fd-search-icon" aria-hidden="true" />
      <input
        type="text"
        className="fd-search-input"
        placeholder={placeholder}
        value={value}
        aria-label={placeholder}
        role="combobox"
        aria-expanded={open && suggestions.length > 0}
        aria-autocomplete="list"
        onFocus={() => setOpen(true)}
        onChange={(e) => {
          onChange(e.target.value);
          setOpen(true);
        }}
        onKeyDown={handleKeyDown}
      />
      {value && (
        <button
          type="button"
          className="fd-search-clear"
          aria-label="Clear search"
          onClick={() => {
            if (onClear) onClear();
            else {
              onChange('');
              onSubmit?.('');
            }
            setOpen(false);
          }}
        >
          <X size={16} />
        </button>
      )}

      {open && (groups.length > 0 || (isLoading && value.trim())) && (
        <div className="fd-suggestions" role="listbox" aria-label="Search suggestions">
          {groups.length === 0 && isLoading ? (
            <div className="loc-suggestions-empty">Searching…</div>
          ) : (
            groups.map((group) => {
              const meta = TYPE_META[group.type] || TYPE_META.CITY;
              const Icon = meta.Icon;
              return (
                <div key={group.type} className="loc-suggestions__group">
                  <p className="loc-section-label" style={{ padding: '4px 12px 2px' }}>
                    {meta.label}
                  </p>
                  {group.items.map(({ s, flatIdx }) => (
                    <button
                      key={`${group.type}-${s.listingId || s.cityId || `${s.city}-${s.locality}-${s.label}`}`}
                      type="button"
                      role="option"
                      aria-selected={flatIdx === highlightIdx}
                      className={`fd-suggestion ${flatIdx === highlightIdx ? 'is-highlighted' : ''}`}
                      onMouseDown={(e) => {
                        e.preventDefault();
                        pick(s);
                      }}
                    >
                      <span className="fd-suggestion__icon" aria-hidden="true">
                        <Icon size={15} />
                      </span>
                      <span className="fd-suggestion__text">
                        <strong>{s.label}</strong>
                        {s.subtitle && <small>{s.subtitle}</small>}
                      </span>
                    </button>
                  ))}
                </div>
              );
            })
          )}
        </div>
      )}
    </div>
  );
}
