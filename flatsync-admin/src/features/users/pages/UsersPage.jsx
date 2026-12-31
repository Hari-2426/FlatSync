import { useCallback, useEffect, useState } from 'react';
import { X } from 'lucide-react';
import { adminRequest } from '../../../services/adminApiClient';
import { useAdminAuth } from '../../../context/AdminAuthContext';

export function UsersPage() {
  const { showToast } = useAdminAuth();
  const [rows, setRows] = useState([]);
  const [total, setTotal] = useState(0);
  const [page, setPage] = useState(0);
  const [search, setSearch] = useState('');
  const [status, setStatus] = useState('ALL');
  const [verified, setVerified] = useState('ALL');
  const [loading, setLoading] = useState(true);
  const [detail, setDetail] = useState(null);
  const [modal, setModal] = useState(null); // { type: warn|suspend|reactivate|deactivate, userId, name }
  const [reason, setReason] = useState('');
  const [durationHours, setDurationHours] = useState(168);
  const [busy, setBusy] = useState(false);

  const load = useCallback(async () => {
    setLoading(true);
    try {
      const qs = new URLSearchParams({ page: String(page), size: '25', status });
      if (search.trim()) qs.set('search', search.trim());
      if (verified !== 'ALL') qs.set('emailVerified', verified);
      const res = await adminRequest(`/admin/users?${qs.toString()}`);
      setRows(res?.content || []);
      setTotal(res?.totalElements || 0);
    } catch (err) {
      showToast(err?.message || 'Could not load users.', 'error');
    } finally { setLoading(false); }
  }, [page, search, status, verified, showToast]);

  useEffect(() => {
    const t = setTimeout(load, 220);
    return () => clearTimeout(t);
  }, [load]);

  const openDetail = async (id) => {
    try {
      const d = await adminRequest(`/admin/users/${id}`);
      setDetail(d);
    } catch (err) { showToast(err?.message || 'Unable to load user details.', 'error'); }
  };

  const submitModeration = async (e) => {
    e.preventDefault();
    if (!modal) return;
    setBusy(true);
    try {
      const body = modal.type === 'suspend'
        ? { reason: reason.trim(), durationHours: Number(durationHours) }
        : { reason: reason.trim() };
      await adminRequest(`/admin/users/${modal.userId}/${modal.type}`, { method: 'POST', body });
      showToast('Moderation action applied.');
      setModal(null); setReason('');
      load();
      if (detail?.id === modal.userId) openDetail(modal.userId);
    } catch (err) { showToast(err?.message || 'Action failed.', 'error'); }
    finally { setBusy(false); }
  };

  return (
    <div>
      <div className="ad-page-head">
        <div>
          <h1 className="ad-page-title">Users</h1>
          <p className="ad-page-sub">Inspect and moderate normal user accounts ({total} total).</p>
        </div>
      </div>

      <div className="ad-card ad-card--flush">
        <div className="ad-toolbar">
          <input className="ad-input" placeholder="Search name or email…" value={search} onChange={(e) => { setSearch(e.target.value); setPage(0); }} />
          <select className="ad-select" value={status} onChange={(e) => { setStatus(e.target.value); setPage(0); }}>
            <option value="ALL">All statuses</option>
            <option value="ACTIVE">Active</option>
            <option value="PENDING_VERIFICATION">Pending verification</option>
            <option value="SUSPENDED">Suspended</option>
            <option value="DEACTIVATED">Deactivated</option>
          </select>
          <select className="ad-select" value={verified} onChange={(e) => { setVerified(e.target.value); setPage(0); }}>
            <option value="ALL">Any verification</option>
            <option value="true">Verified</option>
            <option value="false">Unverified</option>
          </select>
        </div>

        <div className="ad-table-wrap">
          <table className="ad-table">
            <thead><tr><th>Name</th><th>Email</th><th>City</th><th>Verified</th><th>Status</th><th>Listings</th><th>Reports</th><th>Actions</th></tr></thead>
            <tbody>
              {loading ? <tr><td colSpan={8} className="ad-empty">Loading users…</td></tr>
                : rows.length === 0 ? <tr><td colSpan={8} className="ad-empty">No users match these filters.</td></tr>
                  : rows.map((u) => (
                    <tr key={u.id}>
                      <td><strong>{u.fullName}</strong></td>
                      <td>{u.email}</td>
                      <td>{u.city || '—'}</td>
                      <td><span className={`ad-badge ${u.emailVerified ? 'ad-badge--success' : 'ad-badge--warning'}`}>{u.emailVerified ? 'Verified' : 'Pending'}</span></td>
                      <td><span className={`ad-badge ${u.accountStatus === 'ACTIVE' ? 'ad-badge--success' : u.accountStatus === 'SUSPENDED' ? 'ad-badge--danger' : 'ad-badge--warning'}`}>{u.accountStatus}</span></td>
                      <td>{u.listingCount}</td>
                      <td>{u.reportCount}</td>
                      <td><button type="button" className="ad-btn ad-btn--secondary" onClick={() => openDetail(u.id)}>View</button></td>
                    </tr>
                  ))}
            </tbody>
          </table>
        </div>
        <div className="ad-table-foot">
          <span>Showing {rows.length} of {total}</span>
          <div style={{ display: 'flex', gap: 8 }}>
            <button type="button" className="ad-btn ad-btn--secondary" disabled={page === 0} onClick={() => setPage((p) => p - 1)}>Previous</button>
            <button type="button" className="ad-btn ad-btn--secondary" disabled={(page + 1) * 25 >= total} onClick={() => setPage((p) => p + 1)}>Next</button>
          </div>
        </div>
      </div>

      {detail && (
        <div className="ad-drawer-root" role="dialog" aria-modal="true">
          <div className="ad-drawer-backdrop" onClick={() => setDetail(null)} />
          <aside className="ad-drawer">
            <div className="ad-drawer__head">
              <h2 style={{ margin: 0, fontSize: 18 }}>{detail.fullName}</h2>
              <button type="button" className="ad-btn ad-btn--ghost" onClick={() => setDetail(null)}><X size={18} /></button>
            </div>
            <p style={{ margin: '0 0 14px', color: '#626870' }}>{detail.email} {detail.phoneMasked ? `· ${detail.phoneMasked}` : ''}</p>
            <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 10, marginBottom: 18 }}>
              <div className="ad-metric" style={{ padding: 12 }}><div className="ad-label">Status</div><strong>{detail.accountStatus}</strong></div>
              <div className="ad-metric" style={{ padding: 12 }}><div className="ad-label">City</div><strong>{detail.city || '—'}</strong></div>
              <div className="ad-metric" style={{ padding: 12 }}><div className="ad-label">Listings</div><strong>{detail.listingCount}</strong></div>
              <div className="ad-metric" style={{ padding: 12 }}><div className="ad-label">Reports</div><strong>{detail.receivedReportCount}</strong></div>
            </div>
            <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', marginBottom: 20 }}>
              <button type="button" className="ad-btn ad-btn--secondary" onClick={() => setModal({ type: 'warn', userId: detail.id, name: detail.fullName })}>Warn</button>
              {detail.accountStatus !== 'SUSPENDED' && (
                <button type="button" className="ad-btn ad-btn--danger" onClick={() => setModal({ type: 'suspend', userId: detail.id, name: detail.fullName })}>Suspend</button>
              )}
              {detail.accountStatus === 'SUSPENDED' && (
                <button type="button" className="ad-btn ad-btn--primary" onClick={() => setModal({ type: 'reactivate', userId: detail.id, name: detail.fullName })}>Reactivate</button>
              )}
              {detail.accountStatus !== 'DEACTIVATED' && (
                <button type="button" className="ad-btn ad-btn--secondary" onClick={() => setModal({ type: 'deactivate', userId: detail.id, name: detail.fullName })}>Deactivate</button>
              )}
            </div>
            <h3 style={{ fontSize: 14, marginBottom: 8 }}>Moderation history</h3>
            {(detail.moderationHistory || []).length === 0 ? <p style={{ color: '#626870', fontSize: 13 }}>No prior moderation actions.</p> : (
              detail.moderationHistory.map((h) => (
                <div key={h.id} style={{ padding: '10px 0', borderBottom: '1px solid #E6E8EB', fontSize: 13 }}>
                  <strong>{h.actionType.replace(/_/g, ' ')}</strong>
                  <div style={{ color: '#626870' }}>{h.reason}</div>
                </div>
              ))
            )}
          </aside>
        </div>
      )}

      {modal && (
        <div className="ad-overlay" role="dialog" aria-modal="true">
          <div className="ad-modal">
            <h3 className="ad-modal__title">{modal.type.charAt(0).toUpperCase() + modal.type.slice(1)} {modal.name}?</h3>
            {modal.type === 'suspend' && (
              <p className="ad-modal__sub">Active sessions will be revoked immediately. Financial and household history is preserved.</p>
            )}
            <form onSubmit={submitModeration}>
              {modal.type === 'suspend' && (
                <div className="ad-field">
                  <label className="ad-label">Duration</label>
                  <select className="ad-select" value={durationHours} onChange={(e) => setDurationHours(e.target.value)}>
                    <option value={24}>24 hours</option>
                    <option value={72}>3 days</option>
                    <option value={168}>7 days</option>
                    <option value={720}>30 days</option>
                  </select>
                </div>
              )}
              <div className="ad-field">
                <label className="ad-label">Reason (required)</label>
                <textarea className="ad-textarea" rows={3} required value={reason} onChange={(e) => setReason(e.target.value)} />
              </div>
              <div className="ad-modal__foot">
                <button type="button" className="ad-btn ad-btn--secondary" onClick={() => setModal(null)}>Cancel</button>
                <button type="submit" className={`ad-btn ${modal.type === 'suspend' || modal.type === 'deactivate' ? 'ad-btn--danger' : 'ad-btn--primary'}`} disabled={busy}>Confirm</button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}
