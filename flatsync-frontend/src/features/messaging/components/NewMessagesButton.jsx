import { ArrowDown } from 'lucide-react';

export function NewMessagesButton({ count = 0, onClick }) {
  return (
    <button type="button" className="msg-new-btn" onClick={onClick}>
      <ArrowDown size={14} strokeWidth={2.2} />
      <span>{count > 0 ? `${count} new` : 'New messages'}</span>
    </button>
  );
}
