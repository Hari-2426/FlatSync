export function Button({
  variant = 'primary',
  type = 'button',
  className = '',
  children,
  ...props
}) {
  return (
    <button
      type={type}
      className={`fs-btn fs-btn--${variant} ${className}`.trim()}
      {...props}
    >
      {children}
    </button>
  );
}
