export function DateSeparator({ label }) {
  if (!label) return null;
  return (
    <div className="msg-date-sep" role="separator">
      <span>{label}</span>
    </div>
  );
}
