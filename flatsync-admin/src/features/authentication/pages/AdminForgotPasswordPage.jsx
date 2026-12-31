import { useState } from 'react';
import { Link } from 'react-router-dom';
import { adminRequest } from '../../../services/adminApiClient';
import { OtpInput } from '../components/OtpInput';

export function AdminForgotPasswordPage() {
  const [step, setStep] = useState('email'); // email | otp | reset | done
  const [email, setEmail] = useState('');
  const [otp, setOtp] = useState('');
  const [resetToken, setResetToken] = useState('');
  const [newPassword, setNewPassword] = useState('');
  const [confirmNewPassword, setConfirmNewPassword] = useState('');
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');

  const submitEmail = async (e) => {
    e.preventDefault();
    setError(''); setBusy(true);
    try {
      await adminRequest('/admin/auth/forgot-password', { method: 'POST', auth: false, body: { email: email.trim() } });
      setStep('otp');
    } catch (err) { setError(err?.message || 'Unable to send recovery code.'); }
    finally { setBusy(false); }
  };

  const submitOtp = async (e) => {
    e.preventDefault();
    setError(''); setBusy(true);
    try {
      const res = await adminRequest('/admin/auth/verify-reset-otp', { method: 'POST', auth: false, body: { email: email.trim(), otp } });
      setResetToken(res.resetToken);
      setStep('reset');
    } catch (err) { setError(err?.message || 'Invalid or expired code.'); }
    finally { setBusy(false); }
  };

  const submitReset = async (e) => {
    e.preventDefault();
    if (newPassword !== confirmNewPassword) { setError('Passwords do not match.'); return; }
    setError(''); setBusy(true);
    try {
      await adminRequest('/admin/auth/reset-password', {
        method: 'POST', auth: false, body: { resetToken, newPassword, confirmNewPassword },
      });
      setStep('done');
    } catch (err) { setError(err?.message || 'Could not reset password.'); }
    finally { setBusy(false); }
  };

  return (
    <div className="ad-auth-page">
      <div className="ad-auth-card">
        <div className="ad-auth-logo">
          <span className="ad-brand-mark" aria-hidden="true">F</span>
          <strong style={{ fontSize: 16 }}>FlatSync Administration</strong>
        </div>

        {step === 'email' && (
          <>
            <h1 className="ad-auth-title">Recover password</h1>
            <p className="ad-auth-sub">Enter your registered administrator email address to receive a recovery code.</p>
            {error && <div className="ad-alert ad-alert--error">{error}</div>}
            <form onSubmit={submitEmail}>
              <div className="ad-field">
                <label className="ad-label">Email address</label>
                <input type="email" className="ad-input" required value={email} onChange={(e) => setEmail(e.target.value)} />
              </div>
              <button type="submit" className="ad-btn ad-btn--primary" style={{ width: '100%' }} disabled={busy}>
                {busy ? 'Sending…' : 'Send recovery code'}
              </button>
            </form>
            <div style={{ marginTop: 14, textAlign: 'center' }}>
              <Link to="/login" style={{ fontSize: 13, fontWeight: 600, color: '#626870' }}>Back to login</Link>
            </div>
          </>
        )}

        {step === 'otp' && (
          <>
            <h1 className="ad-auth-title">Enter recovery code</h1>
            <p className="ad-auth-sub">If an eligible account exists for {email}, a 6-digit code was sent.</p>
            {error && <div className="ad-alert ad-alert--error">{error}</div>}
            <form onSubmit={submitOtp}>
              <OtpInput value={otp} onChange={setOtp} disabled={busy} />
              <button type="submit" className="ad-btn ad-btn--primary" style={{ width: '100%' }} disabled={busy || otp.length !== 6}>
                {busy ? 'Verifying…' : 'Verify code'}
              </button>
            </form>
          </>
        )}

        {step === 'reset' && (
          <>
            <h1 className="ad-auth-title">Create new password</h1>
            <p className="ad-auth-sub">Use 12+ characters including upper, lower, digit, and special character.</p>
            {error && <div className="ad-alert ad-alert--error">{error}</div>}
            <form onSubmit={submitReset}>
              <div className="ad-field">
                <label className="ad-label">New password</label>
                <input type="password" className="ad-input" required value={newPassword} onChange={(e) => setNewPassword(e.target.value)} />
              </div>
              <div className="ad-field">
                <label className="ad-label">Confirm new password</label>
                <input type="password" className="ad-input" required value={confirmNewPassword} onChange={(e) => setConfirmNewPassword(e.target.value)} />
              </div>
              <button type="submit" className="ad-btn ad-btn--primary" style={{ width: '100%' }} disabled={busy}>
                {busy ? 'Updating…' : 'Reset password'}
              </button>
            </form>
          </>
        )}

        {step === 'done' && (
          <>
            <h1 className="ad-auth-title">Password updated</h1>
            <p className="ad-auth-sub">Your password has been reset and previous sessions have been revoked.</p>
            <Link to="/login" className="ad-btn ad-btn--primary" style={{ width: '100%' }}>Sign in</Link>
          </>
        )}
      </div>
    </div>
  );
}
