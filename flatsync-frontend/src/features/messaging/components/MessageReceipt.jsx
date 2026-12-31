import { Check, CheckCheck, Clock, AlertCircle } from 'lucide-react';

export function MessageReceipt({ status = 'SENT', onRetry }) {
  if (status === 'SENDING') {
    return (
      <span className="msg-receipt is-sending" title="Sending…" aria-label="Sending">
        <Clock size={12} strokeWidth={2.2} />
      </span>
    );
  }
  if (status === 'FAILED') {
    return (
      <span className="msg-receipt is-failed" aria-label="Failed to send">
        <AlertCircle size={12.5} strokeWidth={2.2} />
        {onRetry && (
          <button type="button" className="msg-retry-btn" onClick={onRetry}>
            Retry
          </button>
        )}
      </span>
    );
  }
  if (status === 'READ') {
    return (
      <span className="msg-receipt is-read" title="Read" aria-label="Read">
        <CheckCheck size={14} strokeWidth={2.3} />
      </span>
    );
  }
  if (status === 'DELIVERED') {
    return (
      <span className="msg-receipt is-delivered" title="Delivered" aria-label="Delivered">
        <CheckCheck size={14} strokeWidth={2.1} />
      </span>
    );
  }
  return (
    <span className="msg-receipt is-sent" title="Sent" aria-label="Sent">
      <Check size={13.5} strokeWidth={2.2} />
    </span>
  );
}
