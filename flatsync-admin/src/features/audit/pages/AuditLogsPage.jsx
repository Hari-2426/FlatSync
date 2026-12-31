import { useCallback, useEffect, useState } from 'react';
import { adminRequest } from '../../../services/adminApiClient';
import { useAdminAuth } from '../../../context/AdminAuthContext';

export function AuditLogsPage() {
  const { showToast } = useAdminAuth();
  const [rows, setRows] = useState([]);
  const [actionType, setActionType] = useState('');
  const [loading, setLoading] = useState(true);

  const load = useCallback(async () => {
    setLoading(true);
    try {
      const qs = new URLSearchParams({ page: '0', size: '50' });
      if (actionType.trim()) qs.set('actionType', actionType.trim().toUpperCase());
      const res = await adminRequest(`/admin/audit-logs?${qs.toString()}`);
      setRows(res?.content || []);
    } catch (err) { showToast(err?.message || 'Unable to load audit logs.', 'error'); }
    finally { setLoading(false); }
  }, [actionType, showToast]);

  useEffect(() => { const t = setTimeout(load, 250); return () => clearTimeout(t); }, [load]);

  return (
    <div>
      <div className="ad-page-head">
        <div>
          <h1 className="ad-page-title">Audit Logs</h1>
          <p className="ad-page-sub">Append-only record of administrative actions. Secrets, passwords, OTPs, and tokens are never logged.</p>
        </div>
      </div>

      <div className="ad-card ad-card--flush">
        <div className="ad-toolbar">
          <input className="ad-input" placeholder="Filter by action type (e.g. ADMIN_LOGIN_SUCCESS)" value={actionType} onChange={(e) => setActionType(e.target.value)} />
        </div>
        <div className="ad-table-wrap">
          <table className="ad-table">
            <thead><tr><th>Timestamp</th><th>Actor</th><th>Action</th><th>Target</th><th>Outcome</th><th>Reason</th></tr></thead>
            <tbody>
              {loading ? <tr><td colSpan={6} className="ad-empty">Loading…</td></tr>
                : rows.length === 0 ? <tr><td colSpan={6} className="ad-empty">No audit log entries found.</td></tr>
                  : rows.map((l) => (
                    <tr key={l.id}>
                      <td>{l.createdAt ? new Date(l.createdAt).toLocaleString('en-IN') : '—'}</td>
                      <td><strong>{l.administratorName}</strong></td>
                      <td><code>{l.actionType}</code></td>
                      <td>{l.targetType || '—'}</td>
                      <td><span className={`ad-badge ${l.outcome === 'SUCCESS' ? 'ad-badge--success' : 'ad-badge--danger'}`}>{l.outcome}</span></td>
                      <td style={{ maxWidth: 260 }}>{l.reason || '—'}</td>
                    </tr>
                  ))}
            </tbody>
          </table>
        </div>
      </div>
    </div>
  );
}
