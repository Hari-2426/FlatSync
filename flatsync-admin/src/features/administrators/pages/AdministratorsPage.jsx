import { useCallback, useEffect, useState } from 'react';
import { Plus } from 'lucide-react';
import { adminRequest } from '../../../services/adminApiClient';
import { useAdminAuth } from '../../../context/AdminAuthContext';

export function AdministratorsPage() {
  const { showToast } = useAdminAuth();
  const [rows, setRows] = useState([]);
  const [search, setSearch] = useState('');
  const [status, setStatus] = useState('ALL');
  const [loading, setLoading] = useState(true);
  const [addOpen, setAddOpen] = useState(false);
  const [fullName, setFullName] = useState('');
  const [email, setEmail] = useState('');
  const [busy, setBusy] = useState(false);
  const [modalErr, setModalErr] = useState('');
  const [actionTarget, setActionTarget] = useState(null); // { id, name, type }
  const [reason, setReason] = useState('');

  const load = useCallback(async () => {
    setLoading(true);
    try {
      const qs = new URLSearchParams({ page: '0', size: '50', status });
      if (search.trim()) qs.set('search', search.trim());
      const res = await adminRequest(`/admin/administrators?${qs.toString()}`);
      setRows(res?.content || []);
    } catch (err) {
      showToast(err?.message || 'Could not load administrators.', 'error');
    } finally { setLoading(false); }
  }, [search, status, showToast]);

  useEffect(() => {
    const t = setTimeout(load, 220);
    return () => clearTimeout(t);
  }, [load]);

  const handleAdd = async (e) => {
    e.preventDefault();
    setModalErr(''); setBusy(true);
    try {
      await adminRequest('/admin/administrators', { method: 'POST', body: { fullName: fullName.trim(), email: email.trim() } });
      showToast('Administrator invitation sent successfully.');
      setAddOpen(false); setFullName(''); setEmail('');
      load();
    } catch (err) {
      setModalErr(err?.message || 'Could not send invitation.');
    } finally { setBusy(false); }
  };

  const quickPost = async (path, msg) => {
    try {
      await adminRequest(path, { method: 'POST' });
      showToast(msg); load();
    } catch (err) { showToast(err?.message || 'Action failed.', 'error'); }
  };

  const confirmReasonAction = async (e) => {
    e.preventDefault();
    if (!actionTarget) return;
    setBusy(true);
    try {
      await adminRequest(`/admin/administrators/${actionTarget.id}/${actionTarget.type}`, {
        method: 'POST', body: { reason: reason.trim() },
      });
      showToast(`Administrator ${actionTarget.type}d.`);
      setActionTarget(null); setReason(''); load();
    } catch (err) { showToast(err?.message || 'Action failed.', 'error'); }
    finally { setBusy(false); }
  };

  return (
    <div>
      <div className="ad-page-head">
        <div>
          <h1 className="ad-page-title">Administrators</h1>
          <p className="ad-page-sub">Manage platform administrator invitations, access, and sessions.</p>
        </div>
        <button type="button" className="ad-btn ad-btn--primary" onClick={() => setAddOpen(true)}>
          <Plus size={15} /> Add Admin
        </button>
      </div>

      <div className="ad-card ad-card--flush">
        <div className="ad-toolbar">
          <input className="ad-input" placeholder="Search name or email…" value={search} onChange={(e) => setSearch(e.target.value)} />
          <select className="ad-select" value={status} onChange={(e) => setStatus(e.target.value)}>
            <option value="ALL">All statuses</option>
            <option value="ACTIVE">Active</option>
            <option value="PENDING_ACTIVATION">Pending activation</option>
            <option value="SUSPENDED">Suspended</option>
            <option value="DEACTIVATED">Deactivated</option>
          </select>
        </div>
        <div className="ad-table-wrap">
          <table className="ad-table">
            <thead><tr><th>Administrator</th><th>Email</th><th>Role</th><th>Status</th><th>Created by</th><th>Last login</th><th>Actions</th></tr></thead>
            <tbody>
              {loading ? <tr><td colSpan={7} className="ad-empty">Loading…</td></tr>
                : rows.length === 0 ? <tr><td colSpan={7} className="ad-empty">No administrators found.</td></tr>
                  : rows.map((a) => (
                    <tr key={a.id}>
                      <td><strong>{a.fullName}</strong></td>
                      <td>{a.email}</td>
                      <td><span className={`ad-badge ${a.role === 'SUPER_ADMIN' ? 'ad-badge--accent' : ''}`}>{a.role}</span></td>
                      <td>
                        <span className={`ad-badge ${a.accountStatus === 'ACTIVE' ? 'ad-badge--success' : a.accountStatus === 'SUSPENDED' ? 'ad-badge--danger' : 'ad-badge--warning'}`}>
                          {a.accountStatus.replace(/_/g, ' ')}
                        </span>
                      </td>
                      <td>{a.createdByName || '—'}</td>
                      <td>{a.lastLoginAt ? new Date(a.lastLoginAt).toLocaleDateString('en-IN') : 'Never'}</td>
                      <td>
                        {a.role === 'SUPER_ADMIN' ? <span style={{ fontSize: 12, color: '#747B84' }}>Protected</span> : (
                          <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                            {a.accountStatus === 'PENDING_ACTIVATION' && (
                              <>
                                <button type="button" className="ad-btn ad-btn--secondary" onClick={() => quickPost(`/admin/administrators/${a.id}/resend-invitation`, 'Invitation resent.')}>Resend</button>
                                <button type="button" className="ad-btn ad-btn--ghost" onClick={() => quickPost(`/admin/administrators/${a.id}/revoke-invitation`, 'Invitation revoked.')}>Revoke</button>
                              </>
                            )}
                            {a.accountStatus === 'ACTIVE' && (
                              <>
                                <button type="button" className="ad-btn ad-btn--secondary" onClick={() => quickPost(`/admin/administrators/${a.id}/revoke-sessions`, 'Sessions revoked.')}>Revoke sessions</button>
                                <button type="button" className="ad-btn ad-btn--danger" onClick={() => setActionTarget({ id: a.id, name: a.fullName, type: 'suspend' })}>Suspend</button>
                              </>
                            )}
                            {a.accountStatus === 'SUSPENDED' && (
                              <button type="button" className="ad-btn ad-btn--primary" onClick={() => quickPost(`/admin/administrators/${a.id}/reactivate`, 'Administrator reactivated.')}>Reactivate</button>
                            )}
                          </div>
                        )}
                      </td>
                    </tr>
                  ))}
            </tbody>
          </table>
        </div>
      </div>

      {addOpen && (
        <div className="ad-overlay" role="dialog" aria-modal="true">
          <div className="ad-modal">
            <h3 className="ad-modal__title">Add Admin</h3>
            <p className="ad-modal__sub">An activation link will be sent to this email address. Role is fixed to Administrator.</p>
            {modalErr && <div className="ad-alert ad-alert--error">{modalErr}</div>}
            <form onSubmit={handleAdd}>
              <div className="ad-field">
                <label className="ad-label">Full name</label>
                <input className="ad-input" required value={fullName} onChange={(e) => setFullName(e.target.value)} />
              </div>
              <div className="ad-field">
                <label className="ad-label">Email address</label>
                <input type="email" className="ad-input" required value={email} onChange={(e) => setEmail(e.target.value)} />
              </div>
              <div className="ad-modal__foot">
                <button type="button" className="ad-btn ad-btn--secondary" onClick={() => setAddOpen(false)}>Cancel</button>
                <button type="submit" className="ad-btn ad-btn--primary" disabled={busy}>{busy ? 'Sending…' : 'Send invitation'}</button>
              </div>
            </form>
          </div>
        </div>
      )}

      {actionTarget && (
        <div className="ad-overlay" role="dialog" aria-modal="true">
          <div className="ad-modal">
            <h3 className="ad-modal__title">Suspend {actionTarget.name}?</h3>
            <p className="ad-modal__sub">Their active sessions will be revoked immediately.</p>
            <form onSubmit={confirmReasonAction}>
              <div className="ad-field">
                <label className="ad-label">Reason (required)</label>
                <textarea className="ad-textarea" rows={3} required value={reason} onChange={(e) => setReason(e.target.value)} />
              </div>
              <div className="ad-modal__foot">
                <button type="button" className="ad-btn ad-btn--secondary" onClick={() => setActionTarget(null)}>Cancel</button>
                <button type="submit" className="ad-btn ad-btn--danger" disabled={busy}>Suspend administrator</button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}
