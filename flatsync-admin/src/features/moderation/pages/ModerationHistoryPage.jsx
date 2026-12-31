import { useCallback, useEffect, useState } from 'react';
import { adminRequest } from '../../../services/adminApiClient';
import { useAdminAuth } from '../../../context/AdminAuthContext';

export function ModerationHistoryPage() {
  const { showToast } = useAdminAuth();
  const [rows, setRows] = useState([]);
  const [loading, setLoading] = useState(true);

  const load = useCallback(async () => {
    setLoading(true);
    try {
      const res = await adminRequest('/admin/moderation-history?page=0&size=50');
      setRows(res?.content || []);
    } catch (err) { showToast(err?.message || 'Unable to load history.', 'error'); }
    finally { setLoading(false); }
  }, [showToast]);

  useEffect(() => { load(); }, [load]);

  const reverse = async (id) => {
    try {
      await adminRequest(`/admin/moderation-history/${id}/reverse`, { method: 'POST', body: { resolution: 'Reversed from moderation history' } });
      showToast('Action reversed.'); load();
    } catch (err) { showToast(err?.message || 'Could not reverse action.', 'error'); }
  };

  return (
    <div>
      <div className="ad-page-head">
        <div>
          <h1 className="ad-page-title">Moderation History</h1>
          <p className="ad-page-sub">Auditable log of all moderation actions across users, properties, and reports.</p>
        </div>
      </div>

      <div className="ad-card ad-card--flush">
        <div className="ad-table-wrap">
          <table className="ad-table">
            <thead><tr><th>Administrator</th><th>Action</th><th>Target</th><th>Reason</th><th>Status</th><th>Date</th><th>Actions</th></tr></thead>
            <tbody>
              {loading ? <tr><td colSpan={7} className="ad-empty">Loading…</td></tr>
                : rows.length === 0 ? <tr><td colSpan={7} className="ad-empty">No moderation actions recorded yet.</td></tr>
                  : rows.map((a) => (
                    <tr key={a.id}>
                      <td>{a.administratorName}</td>
                      <td><strong>{a.actionType.replace(/_/g, ' ')}</strong></td>
                      <td><span className="ad-badge">{a.targetType}</span></td>
                      <td style={{ maxWidth: 260 }}>{a.reason}</td>
                      <td><span className={`ad-badge ${a.status === 'ACTIVE' ? 'ad-badge--warning' : 'ad-badge--success'}`}>{a.status}</span></td>
                      <td>{a.createdAt ? new Date(a.createdAt).toLocaleString('en-IN') : '—'}</td>
                      <td>
                        {a.status === 'ACTIVE' && (
                          <button type="button" className="ad-btn ad-btn--secondary" onClick={() => reverse(a.id)}>Reverse</button>
                        )}
                      </td>
                    </tr>
                  ))}
            </tbody>
          </table>
        </div>
      </div>
    </div>
  );
}
