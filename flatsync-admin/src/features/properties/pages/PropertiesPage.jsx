import { useCallback, useEffect, useState } from 'react';
import { X } from 'lucide-react';
import { adminRequest } from '../../../services/adminApiClient';
import { useAdminAuth } from '../../../context/AdminAuthContext';

export function PropertiesPage() {
  const { showToast } = useAdminAuth();
  const [rows, setRows] = useState([]);
  const [total, setTotal] = useState(0);
  const [search, setSearch] = useState('');
  const [modStatus, setModStatus] = useState('ALL');
  const [loading, setLoading] = useState(true);
  const [detail, setDetail] = useState(null);
  const [action, setAction] = useState(null); // { id, title, type: hide|restore|remove }
  const [reason, setReason] = useState('');

  const load = useCallback(async () => {
    setLoading(true);
    try {
      const qs = new URLSearchParams({ page: '0', size: '50', moderationStatus: modStatus });
      if (search.trim()) qs.set('search', search.trim());
      const res = await adminRequest(`/admin/properties?${qs.toString()}`);
      setRows(res?.content || []);
      setTotal(res?.totalElements || 0);
    } catch (err) { showToast(err?.message || 'Unable to load properties.', 'error'); }
    finally { setLoading(false); }
  }, [search, modStatus, showToast]);

  useEffect(() => { const t = setTimeout(load, 220); return () => clearTimeout(t); }, [load]);

  const openDetail = async (id) => {
    try { setDetail(await adminRequest(`/admin/properties/${id}`)); }
    catch (err) { showToast(err?.message || 'Could not load listing.', 'error'); }
  };

  const applyAction = async (e) => {
    e.preventDefault();
    if (!action) return;
    try {
      const updated = await adminRequest(`/admin/properties/${action.id}/${action.type}`, { method: 'POST', body: { reason: reason.trim() } });
      showToast(`Listing ${action.type === 'restore' ? 'restored' : action.type === 'hide' ? 'hidden from discovery' : 'removed'}.`);
      setAction(null); setReason('');
      load();
      if (detail?.id === action.id) setDetail(updated);
    } catch (err) { showToast(err?.message || 'Action failed.', 'error'); }
  };

  return (
    <div>
      <div className="ad-page-head">
        <div>
          <h1 className="ad-page-title">Properties</h1>
          <p className="ad-page-sub">Moderate published listings without overwriting lifecycle status ({total} total).</p>
        </div>
      </div>

      <div className="ad-card ad-card--flush">
        <div className="ad-toolbar">
          <input className="ad-input" placeholder="Search title, owner, or locality…" value={search} onChange={(e) => setSearch(e.target.value)} />
          <select className="ad-select" value={modStatus} onChange={(e) => setModStatus(e.target.value)}>
            <option value="ALL">All moderation states</option>
            <option value="CLEAR">Clear</option>
            <option value="HIDDEN">Hidden</option>
            <option value="REMOVED">Removed</option>
          </select>
        </div>
        <div className="ad-table-wrap">
          <table className="ad-table">
            <thead><tr><th>Listing</th><th>Owner</th><th>Location</th><th>Rent</th><th>Lifecycle</th><th>Moderation</th><th>Reports</th><th>Actions</th></tr></thead>
            <tbody>
              {loading ? <tr><td colSpan={8} className="ad-empty">Loading…</td></tr>
                : rows.length === 0 ? <tr><td colSpan={8} className="ad-empty">No listings found.</td></tr>
                  : rows.map((p) => (
                    <tr key={p.id}>
                      <td><strong>{p.title}</strong></td>
                      <td>{p.ownerName}</td>
                      <td>{[p.locality, p.city].filter(Boolean).join(', ') || '—'}</td>
                      <td>{p.monthlyRent ? `₹${Number(p.monthlyRent).toLocaleString('en-IN')}` : '—'}</td>
                      <td><span className="ad-badge">{p.status}</span></td>
                      <td><span className={`ad-badge ${p.moderationStatus === 'CLEAR' ? 'ad-badge--success' : 'ad-badge--danger'}`}>{p.moderationStatus}</span></td>
                      <td>{p.reportCount}</td>
                      <td><button type="button" className="ad-btn ad-btn--secondary" onClick={() => openDetail(p.id)}>Review</button></td>
                    </tr>
                  ))}
            </tbody>
          </table>
        </div>
      </div>

      {detail && (
        <div className="ad-drawer-root" role="dialog" aria-modal="true">
          <div className="ad-drawer-backdrop" onClick={() => setDetail(null)} />
          <aside className="ad-drawer">
            <div className="ad-drawer__head">
              <h2 style={{ margin: 0, fontSize: 18 }}>{detail.title}</h2>
              <button type="button" className="ad-btn ad-btn--ghost" onClick={() => setDetail(null)}><X size={18} /></button>
            </div>
            <p style={{ margin: '0 0 12px', color: '#626870' }}>Owner: {detail.ownerName} · {[detail.locality, detail.city].filter(Boolean).join(', ')}</p>
            <p style={{ margin: '0 0 14px', fontSize: 13.5 }}>{detail.description || 'No description provided.'}</p>
            <div style={{ display: 'flex', gap: 8, marginBottom: 18 }}>
              <span className="ad-badge">Lifecycle: {detail.status}</span>
              <span className={`ad-badge ${detail.moderationStatus === 'CLEAR' ? 'ad-badge--success' : 'ad-badge--danger'}`}>Moderation: {detail.moderationStatus}</span>
            </div>
            <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
              {detail.moderationStatus === 'CLEAR' && (
                <button type="button" className="ad-btn ad-btn--secondary" onClick={() => setAction({ id: detail.id, title: detail.title, type: 'hide' })}>Hide from discovery</button>
              )}
              {detail.moderationStatus !== 'CLEAR' && (
                <button type="button" className="ad-btn ad-btn--primary" onClick={() => setAction({ id: detail.id, title: detail.title, type: 'restore' })}>Restore listing</button>
              )}
              {detail.moderationStatus !== 'REMOVED' && (
                <button type="button" className="ad-btn ad-btn--danger" onClick={() => setAction({ id: detail.id, title: detail.title, type: 'remove' })}>Remove listing</button>
              )}
            </div>
          </aside>
        </div>
      )}

      {action && (
        <div className="ad-overlay" role="dialog" aria-modal="true">
          <div className="ad-modal">
            <h3 className="ad-modal__title">{action.type === 'hide' ? 'Hide' : action.type === 'restore' ? 'Restore' : 'Remove'} listing?</h3>
            <p className="ad-modal__sub">{action.title}</p>
            <form onSubmit={applyAction}>
              <div className="ad-field">
                <label className="ad-label">Reason (required)</label>
                <textarea className="ad-textarea" rows={3} required value={reason} onChange={(e) => setReason(e.target.value)} />
              </div>
              <div className="ad-modal__foot">
                <button type="button" className="ad-btn ad-btn--secondary" onClick={() => setAction(null)}>Cancel</button>
                <button type="submit" className={`ad-btn ${action.type === 'restore' ? 'ad-btn--primary' : 'ad-btn--danger'}`}>Confirm</button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}
