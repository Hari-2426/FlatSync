export function DemoOtpBanner({ code, onAutoFill }) {
  if (!code) return null;

  return (
    <div className="demo-otp-banner" role="status" aria-live="polite">
      <div className="demo-otp-banner__info">
        <span className="demo-otp-banner__tag">Demo notification · dev only</span>
        <span className="demo-otp-banner__code">{code}</span>
      </div>
      {onAutoFill && (
        <button
          type="button"
          className="demo-otp-banner__fill"
          onClick={() => onAutoFill(code)}
        >
          Auto-fill
        </button>
      )}
    </div>
  );
}
