/**
 * Custom minimal architectural line-art SVG illustrations for listing types.
 * Palette: Charcoal (#262B31) strokes, white/silver surfaces, subtle Poppy (#FF6855) accents.
 */

export function EntireFlatIllustration({ className = '' }) {
  return (
    <svg
      className={className}
      width="56"
      height="48"
      viewBox="0 0 56 48"
      fill="none"
      aria-hidden="true"
    >
      {/* Ground line */}
      <line x1="6" y1="43" x2="50" y2="43" stroke="#DDE1E5" strokeWidth="1.5" strokeLinecap="round" />
      {/* Side wing */}
      <rect x="33" y="20" width="13" height="23" rx="1.5" fill="#F3F4F6" stroke="#262B31" strokeWidth="1.4" />
      <rect x="37" y="25" width="5" height="4" rx="0.7" fill="#FFFFFF" stroke="#262B31" strokeWidth="1.1" />
      <rect x="37" y="33" width="5" height="4" rx="0.7" fill="#FFFFFF" stroke="#262B31" strokeWidth="1.1" />
      {/* Main tower */}
      <rect x="11" y="9" width="24" height="34" rx="2" fill="#FFFFFF" stroke="#262B31" strokeWidth="1.5" />
      {/* Roof accent bar */}
      <line x1="9" y1="9" x2="37" y2="9" stroke="#262B31" strokeWidth="1.8" strokeLinecap="round" />
      {/* Windows */}
      <rect x="16" y="14" width="5.5" height="5" rx="0.8" fill="#FFF0EE" stroke="#FF6855" strokeWidth="1.2" />
      <rect x="24.5" y="14" width="5.5" height="5" rx="0.8" fill="#F3F4F6" stroke="#262B31" strokeWidth="1.2" />
      <rect x="16" y="23" width="5.5" height="5" rx="0.8" fill="#F3F4F6" stroke="#262B31" strokeWidth="1.2" />
      <rect x="24.5" y="23" width="5.5" height="5" rx="0.8" fill="#FFF0EE" stroke="#FF6855" strokeWidth="1.2" />
      {/* Entrance door */}
      <rect x="20" y="33" width="6" height="10" rx="1" fill="#F3F4F6" stroke="#262B31" strokeWidth="1.3" />
      <circle cx="24.2" cy="38.2" r="0.7" fill="#FF6855" />
    </svg>
  );
}

export function PrivateRoomIllustration({ className = '' }) {
  return (
    <svg
      className={className}
      width="56"
      height="48"
      viewBox="0 0 56 48"
      fill="none"
      aria-hidden="true"
    >
      {/* Floor line */}
      <line x1="6" y1="43" x2="50" y2="43" stroke="#DDE1E5" strokeWidth="1.5" strokeLinecap="round" />
      {/* Room frame */}
      <rect x="9" y="11" width="38" height="32" rx="2" fill="#FFFFFF" stroke="#262B31" strokeWidth="1.4" />
      {/* Window */}
      <rect x="33" y="16" width="9" height="9" rx="1" fill="#F3F4F6" stroke="#262B31" strokeWidth="1.2" />
      <line x1="37.5" y1="16" x2="37.5" y2="25" stroke="#DDE1E5" strokeWidth="1" />
      <line x1="33" y1="20.5" x2="42" y2="20.5" stroke="#DDE1E5" strokeWidth="1" />
      {/* Single bed */}
      <rect x="13" y="26" width="3.2" height="17" rx="1" fill="#F3F4F6" stroke="#262B31" strokeWidth="1.3" />
      <rect x="16" y="31" width="23" height="8" rx="1.2" fill="#FFFFFF" stroke="#262B31" strokeWidth="1.4" />
      {/* Pillow */}
      <rect x="17.5" y="27.5" width="7.5" height="4" rx="1.5" fill="#FFF0EE" stroke="#FF6855" strokeWidth="1.2" />
      {/* Blanket */}
      <path d="M27 31H38C38.6 31 39 31.4 39 32V39H27V31Z" fill="#F3F4F6" stroke="#262B31" strokeWidth="1.3" />
      {/* Legs */}
      <line x1="17" y1="39" x2="17" y2="43" stroke="#262B31" strokeWidth="1.5" strokeLinecap="round" />
      <line x1="38" y1="39" x2="38" y2="43" stroke="#262B31" strokeWidth="1.5" strokeLinecap="round" />
      {/* Wall lamp accent */}
      <line x1="19" y1="15" x2="19" y2="18.5" stroke="#262B31" strokeWidth="1.2" strokeLinecap="round" />
      <path d="M16 18.5H22L21 22H17L16 18.5Z" fill="#FFF0EE" stroke="#FF6855" strokeWidth="1.2" strokeLinejoin="round" />
    </svg>
  );
}

export function SharedRoomIllustration({ className = '' }) {
  return (
    <svg
      className={className}
      width="56"
      height="48"
      viewBox="0 0 56 48"
      fill="none"
      aria-hidden="true"
    >
      {/* Floor line */}
      <line x1="6" y1="43" x2="50" y2="43" stroke="#DDE1E5" strokeWidth="1.5" strokeLinecap="round" />
      {/* Room frame */}
      <rect x="8" y="11" width="40" height="32" rx="2" fill="#FFFFFF" stroke="#262B31" strokeWidth="1.4" />
      {/* Subtle center divider window */}
      <rect x="24" y="15.5" width="8" height="8" rx="1" fill="#F3F4F6" stroke="#262B31" strokeWidth="1.2" />
      {/* Left bed */}
      <rect x="11.5" y="29" width="2.5" height="14" rx="0.8" fill="#F3F4F6" stroke="#262B31" strokeWidth="1.2" />
      <rect x="14" y="33" width="11.5" height="6.5" rx="1" fill="#FFFFFF" stroke="#262B31" strokeWidth="1.3" />
      <rect x="15" y="30" width="5" height="3.2" rx="1.2" fill="#FFF0EE" stroke="#FF6855" strokeWidth="1.1" />
      <line x1="25" y1="39.5" x2="25" y2="43" stroke="#262B31" strokeWidth="1.4" strokeLinecap="round" />
      {/* Right bed */}
      <rect x="42" y="29" width="2.5" height="14" rx="0.8" fill="#F3F4F6" stroke="#262B31" strokeWidth="1.2" />
      <rect x="30.5" y="33" width="11.5" height="6.5" rx="1" fill="#FFFFFF" stroke="#262B31" strokeWidth="1.3" />
      <rect x="36" y="30" width="5" height="3.2" rx="1.2" fill="#FFF0EE" stroke="#FF6855" strokeWidth="1.1" />
      <line x1="31" y1="39.5" x2="31" y2="43" stroke="#262B31" strokeWidth="1.4" strokeLinecap="round" />
      {/* Center nightstand */}
      <rect x="26.5" y="35.5" width="3" height="7.5" rx="0.5" fill="#F3F4F6" stroke="#DDE1E5" strokeWidth="1.1" />
    </svg>
  );
}
