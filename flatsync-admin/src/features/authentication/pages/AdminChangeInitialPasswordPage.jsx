import { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { adminRequest } from '../../../services/adminApiClient';
import { useAdminAuth } from '../../../context/AdminAuthContext';

export function AdminChangeInitialPasswordPage() {
  const navigate = useNavigate();
  const { clearAuth, showToast } = useAdminAuth();
  const [currentPassword, setCurrentPassword] = useState('');
  const [newPassword, setNewPassword] = useState('');
  const [confirmNewPassword, setConfirmNewPassword] = useState('');
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    if (newPassword !== confirmNewPassword) {
      setError('New password and confirmation do not match.');
      return;
    }
    setBusy(true);
    try {
      await adminRequest('/admin/auth/change-initial-password', {
        method: 'POST',
        body: { currentPassword, newPassword, confirmNewPassword },
      });
      clearAuth();
      showToast('Your password has been updated successfully. Please sign in again.');
      navigate('/login', { replace: true });
    } catch (err) {
      setError(err?.message || 'Unable to update password.');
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
        <h1 className="ad-auth-title">Replace initial password</h1>
        <p className="ad-auth-sub">For security, you must replace your initial bootstrap password before accessing the administration portal.</p>
        {error && <div className="ad-alert ad-alert--error">{error}</div>}
        <form onSubmit={handleSubmit}>
          <div className="ad-field">
            <label className="ad-label">Initial password</label>
            <input type="password" className="ad-input" required value={currentPassword} onChange={(e) => setCurrentPassword(e.target.value)} />
          </div>
          <div className="ad-field">
            <label className="ad-label">New password</label>
            <input type="password" className="ad-input" required value={newPassword} onChange={(e) => setNewPassword(e.target.value)} />
          </div>
          <div className="ad-field">
            <label className="ad-label">Confirm new password</label>
            <input type="password" className="ad-input" required value={confirmNewPassword} onChange={(e) => setConfirmNewPassword(e.target.value)} />
          </div>
          <button type="submit" className="ad-btn ad-btn--primary" style={{ width: '100%' }} disabled={busy}>
            {busy ? 'Updating…' : 'Update password'}
          </button>
        </form>
      </div>
    </div>
  );
}
