import { useCallback, useEffect, useState } from 'react';
import { adminRequest } from '../../../services/adminApiClient';
import { useAdminAuth } from '../../../context/AdminAuthContext';

export function HouseholdsPage() {
  const { showToast } = useAdminAuth();
  const [rows, setRows] = useState([]);
  const [search, setSearch] = useState('');
  const [loading, setLoading] = useState(true);

  const load = useCallback(async () => {
    setLoading(true);
    try {
      const qs = new URLSearchParams({ page: '0', size: '50' });
      if (search.trim()) qs.set('search', search.trim());
      const res = await adminRequest(`/admin/households?${qs.toString()}`);
      setRows(res?.content || []);
    } catch (err) { showToast(err?.message || 'Unable to load households.', 'error'); }
    finally { setLoading(false); }
  }, [search, showToast]);

  useEffect(() => { const t = setTimeout(load, 220); return () => clearTimeout(t); }, [load]);

  return (
    <div>
      <div className="ad-page-head">
        <div>
          <h1 className="ad-page-title">Households</h1>
          <p className="ad-page-sub">Privacy-restricted household metadata. Private chats, balances, rules, and compatibility scores are never exposed.</p>
        </div>
      </div>

      <div className="ad-card ad-card--flush">
        <div className="ad-toolbar">
          <input className="ad-input" placeholder="Search household name or locality…" value={search} onChange={(e) => setSearch(e.target.value)} />
        </div>
        <div className="ad-table-wrap">
          <table className="ad-table">
            <thead><tr><th>Household</th><th>City</th><th>Admin</th><th>Occupancy</th><th>Status</th><th>Reports</th><th>Created</th></tr></thead>
            <tbody>
              {loading ? <tr><td colSpan={7} className="ad-empty">Loading…</td></tr>
                : rows.length === 0 ? <tr><td colSpan={7} className="ad-empty">No households found.</td></tr>
                  : rows.map((h) => (
                    <tr key={h.id}>
                      <td><strong>{h.name}</strong></td>
                      <td>{[h.locality, h.city].filter(Boolean).join(', ')}</td>
                      <td>{h.adminName}</td>
                      <td>{h.activeMembers} / {h.maximumMembers}</td>
                      <td><span className={`ad-badge ${h.status === 'ACTIVE' ? 'ad-badge--success' : ''}`}>{h.status}</span></td>
                      <td>{h.reportCount}</td>
                      <td>{h.createdAt ? new Date(h.createdAt).toLocaleDateString('en-IN') : '—'}</td>
                    </tr>
                  ))}
            </tbody>
          </table>
        </div>
      </div>
    </div>
  );
}
