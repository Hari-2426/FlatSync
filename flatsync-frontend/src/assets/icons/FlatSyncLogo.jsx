export function FlatSyncLogo({ size = 38, className = '' }) {
  return (
    <svg
      width={size}
      height={size}
      viewBox="0 0 42 42"
      fill="none"
      xmlns="http://www.w3.org/2000/svg"
      className={className}
      aria-hidden="true"
    >
      {/* Left connected house */}
      <path
        d="M4.5 21.5L15.5 11.5L26.5 21.5V34.5H4.5V21.5Z"
        stroke="currentColor"
        strokeWidth="2.1"
        strokeLinecap="round"
        strokeLinejoin="round"
      />
      {/* Right connected house */}
      <path
        d="M17.5 18L27.5 9L37.5 18V34.5H26.5"
        stroke="currentColor"
        strokeWidth="2.1"
        strokeLinecap="round"
        strokeLinejoin="round"
      />
      {/* Shared doorway */}
      <path
        d="M12.5 34.5V26.5H18.5V34.5"
        stroke="currentColor"
        strokeWidth="1.9"
        strokeLinecap="round"
        strokeLinejoin="round"
      />
      {/* Subtle window accent */}
      <rect
        x="29.5"
        y="22"
        width="4"
        height="4"
        rx="0.6"
        stroke="currentColor"
        strokeWidth="1.7"
      />
    </svg>
  );
}
