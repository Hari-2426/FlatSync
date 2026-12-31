import { AlertCircle, Check, Loader2 } from 'lucide-react';

export function DraftSaveIndicator({ status, onRetry }) {
  if (status === 'saving') {
    return (
      <span className="ls-save-status ls-save-status--saving" role="status">
        <Loader2 size={13} className="ls-spin" aria-hidden="true" />
        <span>Saving…</span>
      </span>
    );
  }
  if (status === 'saved') {
    return (
      <span className="ls-save-status ls-save-status--saved" role="status">
        <Check size={13} strokeWidth={2.4} aria-hidden="true" />
        <span>All changes saved</span>
      </span>
    );
  }
  if (status === 'saved-now') {
    return (
      <span className="ls-save-status ls-save-status--saved" role="status">
        <Check size={13} strokeWidth={2.4} aria-hidden="true" />
        <span>Saved just now</span>
      </span>
    );
  }
  if (status === 'error') {
    return (
      <span className="ls-save-status ls-save-status--error" role="alert">
        <AlertCircle size={13} aria-hidden="true" />
        <span>Unable to save</span>
        {onRetry && (
          <button type="button" className="ls-save-retry" onClick={onRetry}>
            · Retry
          </button>
        )}
      </span>
    );
  }
  return (
    <span className="ls-save-status" aria-live="polite">
      <span>Draft ready</span>
    </span>
  );
}
