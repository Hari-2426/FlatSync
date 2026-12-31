import { useEffect, useRef, useState } from 'react';
import { Link, useSearchParams } from 'react-router-dom';
import { adminRequest } from '../../../services/adminApiClient';

export function AdminActivatePage() {
  const [searchParams] = useSearchParams();
  const tokenRef = useRef(searchParams.get('token') || '');
  const [preview, setPreview] = useState(null);
  const [loading, setLoading] = useState(true);
  const [password, setPassword] = useState('');
  const [confirmPassword, setConfirmPassword] = useState('');
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');
  const [done, setDone] = useState(false);

  useEffect(() => {
    const raw = tokenRef.current;
    // Remove secret token from address bar after capturing in memory
    if (raw && window.location.search.includes('token=')) {
      window.history.replaceState({}, document.title, '/activate');
    }
    if (!raw) {
      setPreview({ valid: false, message: 'Invitation token is missing.' });
      setLoading(false);
      return;
    }
    adminRequest(`/admin/auth/activate/preview?token=${encodeURIComponent(raw)}`, { auth: false })
      .then((res) => setPreview(res))
      .catch(() => setPreview({ valid: false, message: 'Unable to validate invitation link.' }))
      .finally(() => setLoading(false));
  }, []);

  const handleActivate = async (e) => {
    e.preventDefault();
    setError('');
    if (password !== confirmPassword) {
      setError('Password and confirm password do not match.');
      return;
    }
    setBusy(true);
    try {
      await adminRequest('/admin/auth/activate', {
        method: 'POST',
        auth: false,
        body: { token: tokenRef.current, password, confirmPassword },
      });
      setDone(true);
    } catch (err) {
      setError(err?.message || 'Activation failed.');
    } finally {
      setBusy(false);
    }
  };

  return (
    <div className="ad-auth-page">
      <div className="ad-auth-card">
        <div className="ad-auth-logo">
          <span className="ad-brand-mark" aria-hidden="true">F</span>
          <strong style={{ fontSize: 16 }}>FlatSync Administration</strong>
        </div>

        {loading ? (
          <p className="ad-auth-sub">Validating your invitation…</p>
        ) : done ? (
          <>
            <h1 className="ad-auth-title">Account activated</h1>
            <p className="ad-auth-sub">Your password has been saved and your administrator account is now active.</p>
            <Link to="/login" className="ad-btn ad-btn--primary" style={{ width: '100%', padding: '10px 16px' }}>
              Go to sign in
            </Link>
          </>
        ) : !preview?.valid ? (
          <>
            <h1 className="ad-auth-title">Invitation unavailable</h1>
            <div className="ad-alert ad-alert--error">{preview?.message || 'This invitation link is invalid or expired.'}</div>
            <Link to="/login" className="ad-btn ad-btn--secondary" style={{ width: '100%' }}>Back to login</Link>
          </>
        ) : (
          <>
            <h1 className="ad-auth-title">Set your password</h1>
            <p className="ad-auth-sub">
              Welcome, {preview.fullName} ({preview.emailMasked}). Create a strong password (at least 12 characters with upper, lower, number, and symbol).
            </p>
            {error && <div className="ad-alert ad-alert--error" role="alert">{error}</div>}
            <form onSubmit={handleActivate}>
              <div className="ad-field">
                <label className="ad-label" htmlFor="act-pwd">New password</label>
                <input id="act-pwd" type="password" className="ad-input" required value={password} onChange={(e) => setPassword(e.target.value)} />
              </div>
              <div className="ad-field">
                <label className="ad-label" htmlFor="act-cpwd">Confirm password</label>
                <input id="act-cpwd" type="password" className="ad-input" required value={confirmPassword} onChange={(e) => setConfirmPassword(e.target.value)} />
              </div>
              <button type="submit" className="ad-btn ad-btn--primary" style={{ width: '100%', padding: '10px 16px' }} disabled={busy}>
                {busy ? 'Activating…' : 'Activate account'}
              </button>
            </form>
          </>
        )}
      </div>
    </div>
  );
}
