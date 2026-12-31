export function UnreadDivider({ count }) {
  if (!count || count < 1) return null;
  return (
    <div className="msg-unread-divider" role="separator">
      <span>{count === 1 ? '1 unread message' : `${count} unread messages`}</span>
    </div>
  );
}
