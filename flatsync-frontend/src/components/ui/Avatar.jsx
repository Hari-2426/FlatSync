import { getUserInitials } from '../../features/authentication/utils/authUtils';
import './ui.css';

/**
 * Displays an authenticated user avatar (via shared object URL from AppProfileContext)
 * or falls back cleanly to initials. Never exposes private URLs or auth tokens.
 */
export function Avatar({ src, name = '', size = 34, className = '' }) {
  const initials = getUserInitials(name || 'User');
  const fontSize = Math.max(11, Math.round(size * 0.36));

  return (
    <span
      className={`fs-avatar ${className}`.trim()}
      style={{ width: size, height: size, fontSize }}
      aria-hidden={!src}
    >
      {src ? <img src={src} alt={name ? `${name}'s avatar` : 'User avatar'} /> : initials}
    </span>
  );
}
