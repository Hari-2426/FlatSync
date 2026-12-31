import './ui.css';

export function Skeleton({ width = '100%', height = 16, radius, className = '', style = {} }) {
  return (
    <span
      className={`fs-skeleton ${className}`.trim()}
      style={{
        display: 'block',
        width,
        height,
        borderRadius: radius ?? undefined,
        ...style,
      }}
      aria-hidden="true"
    />
  );
}
