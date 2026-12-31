export function OnlineIndicator({ online = false, showLabel = false, size = 9 }) {
  return (
    <span className={`msg-presence ${online ? 'is-online' : 'is-offline'}`}>
      <span
        className="msg-presence__dot"
        style={{ width: size, height: size }}
        aria-hidden="true"
      />
      {showLabel && (
        <span className="msg-presence__label">{online ? 'Online' : 'Offline'}</span>
      )}
    </span>
  );
}
