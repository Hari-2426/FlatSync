import { useEffect, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { Eye, EyeOff } from 'lucide-react';
import { adminRequest } from '../../../services/adminApiClient';
import { useAdminAuth } from '../../../context/AdminAuthContext';
import { OtpInput } from '../components/OtpInput';

export function AdminLoginPage() {
  const navigate = useNavigate();
  const { isAuthenticated, mustChangePassword, completeOtpLogin } = useAdminAuth();

  const [step, setStep] = useState('credentials'); // credentials | otp
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [showPwd, setShowPwd] = useState(false);
  const [otp, setOtp] = useState('');
  const [cooldown, setCooldown] = useState(0);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');
  const [info, setInfo] = useState('');

  useEffect(() => {
    if (isAuthenticated) {
      navigate(mustChangePassword ? '/change-initial-password' : '/dashboard', { replace: true });
    }
  }, [isAuthenticated, mustChangePassword, navigate]);

  useEffect(() => {
    if (cooldown <= 0) return undefined;
    const t = setTimeout(() => setCooldown((c) => c - 1), 1000);
    return () => clearTimeout(t);
  }, [cooldown]);

  const handleLogin = async (e) => {
    e.preventDefault();
    setError('');
    setInfo('');
    setBusy(true);
    try {
      const res = await adminRequest('/admin/auth/login', {
        method: 'POST',
        auth: false,
        body: { email: email.trim(), password },
      });
      setStep('otp');
      setOtp('');
      setCooldown(Number(res?.resendCooldownSeconds || 60));
      setInfo(res?.message || 'We sent a verification code to your registered email.');
    } catch (err) {
      setError(err?.message || 'Invalid email or password.');
    } finally {
      setBusy(false);
    }
  };

  const handleVerifyOtp = async (e) => {
    e.preventDefault();
    if (otp.length !== 6) {
      setError('Enter the 6-digit verification code.');
      return;
    }
    setError('');
    setBusy(true);
    try {
      const data = await adminRequest('/admin/auth/verify-otp', {
        method: 'POST',
        auth: false,
        body: { email: email.trim(), otp },
      });
      completeOtpLogin(data);
      navigate(data?.mustChangePassword ? '/change-initial-password' : '/dashboard', { replace: true });
    } catch (err) {
      setError(err?.message || 'The verification code is incorrect or expired.');
    } finally {
      setBusy(false);
    }
  };

  const handleResend = async () => {
    setError('');
    setBusy(true);
    try {
      const res = await adminRequest('/admin/auth/resend-otp', {
        method: 'POST',
        auth: false,
        body: { email: email.trim() },
      });
      setCooldown(Number(res?.resendCooldownSeconds || 60));
      setInfo('A new verification code has been sent.');
    } catch (err) {
      setError(err?.message || 'Unable to resend code right now.');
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

        {step === 'credentials' ? (
          <>
            <h1 className="ad-auth-title">Sign in</h1>
            <p className="ad-auth-sub">Sign in to manage the FlatSync platform.</p>

            {error && <div className="ad-alert ad-alert--error" role="alert">{error}</div>}

            <form onSubmit={handleLogin}>
              <div className="ad-field">
                <label className="ad-label" htmlFor="ad-email">Email address</label>
                <input
                  id="ad-email"
                  type="email"
                  className="ad-input"
                  autoComplete="email"
                  required
                  value={email}
                  onChange={(e) => setEmail(e.target.value)}
                  placeholder="admin@company.com"
                />
              </div>

              <div className="ad-field">
                <label className="ad-label" htmlFor="ad-password">Password</label>
                <div style={{ position: 'relative' }}>
                  <input
                    id="ad-password"
                    type={showPwd ? 'text' : 'password'}
                    className="ad-input"
                    autoComplete="current-password"
                    required
                    style={{ paddingRight: 40 }}
                    value={password}
                    onChange={(e) => setPassword(e.target.value)}
                  />
                  <button
                    type="button"
                    aria-label={showPwd ? 'Hide password' : 'Show password'}
                    onClick={() => setShowPwd((v) => !v)}
                    style={{
                      position: 'absolute', right: 8, top: '50%', transform: 'translateY(-50%)',
                      border: 'none', background: 'transparent', color: '#626870', cursor: 'pointer', padding: 4,
                    }}
                  >
                    {showPwd ? <EyeOff size={16} /> : <Eye size={16} />}
                  </button>
                </div>
              </div>

              <div style={{ display: 'flex', justifyContent: 'flex-end', marginBottom: 16 }}>
                <Link to="/forgot-password" style={{ fontSize: 13, fontWeight: 600, color: '#626870' }}>
                  Forgot password?
                </Link>
              </div>

              <button type="submit" className="ad-btn ad-btn--primary" style={{ width: '100%', padding: '10px 16px' }} disabled={busy}>
                {busy ? 'Verifying…' : 'Sign in'}
              </button>
            </form>
          </>
        ) : (
          <>
            <h1 className="ad-auth-title">Verify your identity</h1>
            <p className="ad-auth-sub">{info || 'We sent a verification code to your registered email.'}</p>

            {error && <div className="ad-alert ad-alert--error" role="alert">{error}</div>}

            <form onSubmit={handleVerifyOtp}>
              <OtpInput value={otp} onChange={setOtp} disabled={busy} />
              <button type="submit" className="ad-btn ad-btn--primary" style={{ width: '100%', padding: '10px 16px' }} disabled={busy || otp.length !== 6}>
                {busy ? 'Signing in…' : 'Verify'}
              </button>
            </form>

            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginTop: 16 }}>
              <button type="button" className="ad-btn ad-btn--ghost" style={{ fontSize: 13 }} onClick={() => { setStep('credentials'); setError(''); }}>
                Back to login
              </button>
              <button
                type="button"
                className="ad-btn ad-btn--ghost"
                style={{ fontSize: 13 }}
                disabled={cooldown > 0 || busy}
                onClick={handleResend}
              >
                {cooldown > 0 ? `Resend in ${cooldown}s` : 'Resend code'}
              </button>
            </div>
          </>
        )}
      </div>
    </div>
  );
}
