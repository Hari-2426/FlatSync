import { useCallback, useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { adminRequest } from '../../../services/adminApiClient';
import { useAdminAuth } from '../../../context/AdminAuthContext';
import { OtpInput } from '../../authentication/components/OtpInput';

export function MyAccountPage() {
  const navigate = useNavigate();
  const { admin, refreshMe, clearAuth, showToast } = useAdminAuth();
  const [fullName, setFullName] = useState(admin?.fullName || '');
  const [sessions, setSessions] = useState([]);
  const [pwdOpen, setPwdOpen] = useState(false);
  const [otpSent, setOtpSent] = useState(false);
  const [currentPassword, setCurrentPassword] = useState('');
  const [newPassword, setNewPassword] = useState('');
  const [confirmNewPassword, setConfirmNewPassword] = useState('');
  const [otp, setOtp] = useState('');
  const [busy, setBusy] = useState(false);
  const [err, setErr] = useState('');

  const loadSessions = useCallback(async () => {
    try { setSessions(await adminRequest('/admin/auth/sessions') || []); } catch {}
  }, []);

  useEffect(() => {
    setFullName(admin?.fullName || '');
    loadSessions();
  }, [admin?.fullName, loadSessions]);

  const saveName = async (e) => {
    e.preventDefault();
    try {
      await adminRequest('/admin/auth/me', { method: 'PUT', body: { fullName: fullName.trim() } });
      await refreshMe();
      showToast('Profile updated.');
    } catch (e2) { showToast(e2?.message || 'Could not update profile.', 'error'); }
  };

  const sendOtp = async () => {
    setErr(''); setBusy(true);
    try {
      await adminRequest('/admin/auth/change-password/request-otp', { method: 'POST' });
      setOtpSent(true);
      showToast('Verification code sent to your email.');
    } catch (e2) { setErr(e2?.message || 'Could not send OTP.'); }
    finally { setBusy(false); }
  };

  const submitPasswordChange = async (e) => {
    e.preventDefault();
    if (newPassword !== confirmNewPassword) { setErr('Passwords do not match.'); return; }
    setErr(''); setBusy(true);
    try {
      await adminRequest('/admin/auth/change-password', {
        method: 'POST',
        body: { currentPassword, newPassword, confirmNewPassword, otp },
      });
      clearAuth();
      showToast('Your password has been updated successfully. Please sign in again.');
      navigate('/login', { replace: true });
    } catch (e2) { setErr(e2?.message || 'Password change failed.'); }
    finally { setBusy(false); }
  };

  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: 18 }}>
      <div className="ad-page-head" style={{ marginBottom: 4 }}>
        <div>
          <h1 className="ad-page-title">My Account</h1>
          <p className="ad-page-sub">Manage personal details, password security, and active administration sessions.</p>
        </div>
      </div>

      <div className="ad-card">
        <h2 className="ad-chart-title">Personal information</h2>
        <form onSubmit={saveName} style={{ maxWidth: 460 }}>
          <div className="ad-field"><label className="ad-label">Full name</label><input className="ad-input" value={fullName} onChange={(e) => setFullName(e.target.value)} required /></div>
          <div className="ad-field"><label className="ad-label">Email address</label><input className="ad-input" value={admin?.email || ''} disabled /></div>
          <div className="ad-field"><label className="ad-label">Role</label><input className="ad-input" value={admin?.role || ''} disabled /></div>
          <button type="submit" className="ad-btn ad-btn--primary">Save changes</button>
        </form>
      </div>

      <div className="ad-card">
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: 12 }}>
          <div>
            <h2 className="ad-chart-title" style={{ marginBottom: 4 }}>Security</h2>
            <p style={{ margin: 0, fontSize: 13, color: '#626870' }}>
              Password · Last changed: {admin?.passwordChangedAt ? new Date(admin.passwordChangedAt).toLocaleString('en-IN') : 'Not recorded'}
            </p>
          </div>
          <button type="button" className="ad-btn ad-btn--secondary" onClick={() => setPwdOpen(true)}>Change password</button>
        </div>
      </div>

      <div className="ad-card">
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 12 }}>
          <h2 className="ad-chart-title" style={{ margin: 0 }}>Active sessions</h2>
          <button type="button" className="ad-btn ad-btn--secondary" onClick={async () => { await adminRequest('/admin/auth/sessions/others', { method: 'DELETE' }); showToast('Other sessions revoked.'); loadSessions(); }}>
            Revoke other sessions
          </button>
        </div>
        {sessions.length === 0 ? <div className="ad-empty" style={{ padding: 14 }}>No active sessions.</div> : sessions.map((s) => (
          <div key={s.id} style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', padding: '10px 0', borderBottom: '1px solid #E6E8EB', fontSize: 13 }}>
            <div>
              <strong>{s.current ? 'Current session' : 'Active session'}</strong>
              <div style={{ color: '#626870' }}>Last seen: {new Date(s.lastSeenAt).toLocaleString('en-IN')}</div>
            </div>
            {!s.current && (
              <button type="button" className="ad-btn ad-btn--ghost" onClick={async () => { await adminRequest(`/admin/auth/sessions/${s.id}`, { method: 'DELETE' }); loadSessions(); }}>Revoke</button>
            )}
          </div>
        ))}
      </div>

      {pwdOpen && (
        <div className="ad-overlay" role="dialog" aria-modal="true">
          <div className="ad-modal">
            <h3 className="ad-modal__title">Change password</h3>
            <p className="ad-modal__sub">Minimum 12 characters with upper, lower, digit, and special character. Verified via email OTP.</p>
            {err && <div className="ad-alert ad-alert--error">{err}</div>}
            <form onSubmit={submitPasswordChange}>
              <div className="ad-field"><label className="ad-label">Current password</label><input type="password" className="ad-input" required value={currentPassword} onChange={(e) => setCurrentPassword(e.target.value)} /></div>
              <div className="ad-field"><label className="ad-label">New password</label><input type="password" className="ad-input" required value={newPassword} onChange={(e) => setNewPassword(e.target.value)} /></div>
              <div className="ad-field"><label className="ad-label">Confirm new password</label><input type="password" className="ad-input" required value={confirmNewPassword} onChange={(e) => setConfirmNewPassword(e.target.value)} /></div>
              <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 6 }}>
                <span className="ad-label">Email verification code</span>
                <button type="button" className="ad-btn ad-btn--ghost" style={{ fontSize: 12 }} disabled={busy} onClick={sendOtp}>
                  {otpSent ? 'Resend OTP' : 'Send OTP'}
                </button>
              </div>
              <OtpInput value={otp} onChange={setOtp} disabled={busy} />
              <div className="ad-modal__foot">
                <button type="button" className="ad-btn ad-btn--secondary" onClick={() => setPwdOpen(false)}>Cancel</button>
                <button type="submit" className="ad-btn ad-btn--primary" disabled={busy || otp.length !== 6}>Update password</button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}
