import { LocateFixed, Loader2 } from 'lucide-react';

export function CurrentLocationButton({ isDetecting = false, error = '', onClick }) {
  return (
    <div className="loc-current-wrap">
      <button
        type="button"
        className="loc-current-btn"
        disabled={isDetecting}
        onClick={onClick}
      >
        <span className="loc-current-btn__icon" aria-hidden="true">
          {isDetecting ? (
            <Loader2 size={16} strokeWidth={2} className="loc-spin" />
          ) : (
            <LocateFixed size={16} strokeWidth={1.9} />
          )}
        </span>
        <span className="loc-current-btn__text">
          <strong>{isDetecting ? 'Detecting your city…' : 'Use my current location'}</strong>
          <small>Uses approximate city only</small>
        </span>
      </button>
      {error && (
        <p className="loc-error-text" role="alert">
          {error}
        </p>
      )}
    </div>
  );
}
