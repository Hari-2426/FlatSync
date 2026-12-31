import { useCallback, useEffect, useState } from 'react';
import { X } from 'lucide-react';
import { adminRequest } from '../../../services/adminApiClient';
import { useAdminAuth } from '../../../context/AdminAuthContext';

export function ReportsPage() {
  const { showToast } = useAdminAuth();
  const [rows, setRows] = useState([]);
  const [status, setStatus] = useState('ALL');
  const [loading, setLoading] = useState(true);
  const [detail, setDetail] = useState(null);
  const [note, setNote] = useState('');
  const [busy, setBusy] = useState(false);

  const load = useCallback(async () => {
    setLoading(true);
    try {
      const res = await adminRequest(`/admin/reports?status=${status}&page=0&size=50`);
      setRows(res?.content || []);
    } catch (err) { showToast(err?.message || 'Unable to load reports.', 'error'); }
    finally { setLoading(false); }
  }, [status, showToast]);

  useEffect(() => { load(); }, [load]);

  const openReport = async (id) => {
    try { setDetail(await adminRequest(`/admin/reports/${id}`)); setNote(''); }
    catch (err) { showToast(err?.message || 'Could not load report.', 'error'); }
  };

  const act = async (endpoint, msg) => {
    if (!detail) return;
    setBusy(true);
    try {
      const updated = await adminRequest(`/admin/reports/${detail.id}/${endpoint}`, {
        method: 'POST', body: { resolution: note.trim(), internalNote: note.trim() },
      });
      setDetail(updated); showToast(msg); load();
    } catch (err) { showToast(err?.message || 'Action failed.', 'error'); }
    finally { setBusy(false); }
  };

  return (
    <div>
      <div className="ad-page-head">
        <div>
          <h1 className="ad-page-title">Reports &amp; Complaints</h1>
          <p className="ad-page-sub">Investigate submitted reports safely. Reporter identities remain protected from reported users.</p>
        </div>
      </div>

      <div className="ad-card ad-card--flush">
        <div className="ad-toolbar">
          <select className="ad-select" value={status} onChange={(e) => setStatus(e.target.value)}>
            <option value="ALL">All statuses</option>
            <option value="OPEN">Open</option>
            <option value="UNDER_REVIEW">Under review</option>
            <option value="RESOLVED">Resolved</option>
            <option value="DISMISSED">Dismissed</option>
          </select>
        </div>
        <div className="ad-table-wrap">
          <table className="ad-table">
            <thead><tr><th>Type</th><th>Reported entity</th><th>Category</th><th>Priority</th><th>Status</th><th>Assigned to</th><th>Submitted</th><th>Actions</th></tr></thead>
            <tbody>
              {loading ? <tr><td colSpan={8} className="ad-empty">Loading reports…</td></tr>
                : rows.length === 0 ? <tr><td colSpan={8} className="ad-empty">No reports found.</td></tr>
                  : rows.map((r) => (
                    <tr key={r.id}>
                      <td><span className="ad-badge">{r.targetType}</span></td>
                      <td><strong>{r.reportedEntityName}</strong></td>
                      <td>{r.category.replace(/_/g, ' ')}</td>
                      <td><span className={`ad-badge ${r.priority === 'URGENT' || r.priority === 'HIGH' ? 'ad-badge--danger' : ''}`}>{r.priority}</span></td>
                      <td><span className={`ad-badge ${r.status === 'RESOLVED' ? 'ad-badge--success' : r.status === 'DISMISSED' ? '' : 'ad-badge--warning'}`}>{r.status.replace(/_/g, ' ')}</span></td>
                      <td>{r.assignedAdminName || 'Unassigned'}</td>
                      <td>{r.createdAt ? new Date(r.createdAt).toLocaleDateString('en-IN') : '—'}</td>
                      <td><button type="button" className="ad-btn ad-btn--secondary" onClick={() => openReport(r.id)}>Investigate</button></td>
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
              <h2 style={{ margin: 0, fontSize: 18 }}>Report investigation</h2>
              <button type="button" className="ad-btn ad-btn--ghost" onClick={() => setDetail(null)}><X size={18} /></button>
            </div>
            <p style={{ margin: '0 0 8px' }}><strong>Category:</strong> {detail.category.replace(/_/g, ' ')}</p>
            <p style={{ margin: '0 0 8px' }}><strong>Target:</strong> {detail.targetType} · {detail.reportedEntityName}</p>
            <p style={{ margin: '0 0 12px' }}><strong>Status:</strong> <span className="ad-badge">{detail.status}</span></p>
            <div className="ad-card" style={{ background: '#F7F8FA', marginBottom: 14, padding: 14 }}>
              <div className="ad-label" style={{ marginBottom: 4 }}>Submitted explanation</div>
              <div style={{ fontSize: 13.5 }}>{detail.description || 'No description provided.'}</div>
            </div>
            {detail.resolutionNote && (
              <div className="ad-alert ad-alert--success"><strong>Resolution:</strong> {detail.resolutionNote}</div>
            )}
            {detail.status !== 'RESOLVED' && detail.status !== 'DISMISSED' && (
              <>
                <div className="ad-field">
                  <label className="ad-label">Internal note / resolution</label>
                  <textarea className="ad-textarea" rows={3} value={note} onChange={(e) => setNote(e.target.value)} placeholder="Document your investigation findings…" />
                </div>
                <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
                  <button type="button" className="ad-btn ad-btn--secondary" disabled={busy} onClick={() => act('assign', 'Report assigned to you.')}>Assign to me</button>
                  <button type="button" className="ad-btn ad-btn--secondary" disabled={busy} onClick={() => act('dismiss', 'Report dismissed.')}>Dismiss</button>
                  <button type="button" className="ad-btn ad-btn--primary" disabled={busy} onClick={() => act('resolve', 'Report resolved.')}>Resolve report</button>
                </div>
              </>
            )}
          </aside>
        </div>
      )}
    </div>
  );
}
