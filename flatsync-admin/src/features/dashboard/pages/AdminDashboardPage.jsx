import { useEffect, useState } from 'react';
import {
  Area, AreaChart, Bar, BarChart, CartesianGrid, Cell, Pie, PieChart,
  ResponsiveContainer, Tooltip, XAxis, YAxis,
} from 'recharts';
import { Building2, Flag, Home, UserPlus, Users } from 'lucide-react';
import { adminRequest } from '../../../services/adminApiClient';
import { useAdminAuth } from '../../../context/AdminAuthContext';

const PIE_COLORS = ['#262B31', '#FF6855', '#216A4B', '#A16207', '#747B84', '#DDE1E5'];

export function AdminDashboardPage() {
  const { isSuperAdmin } = useAdminAuth();
  const [days, setDays] = useState(30);
  const [data, setData] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  useEffect(() => {
    setLoading(true);
    setError('');
    adminRequest(`/admin/dashboard?days=${days}`)
      .then((res) => setData(res))
      .catch((err) => setError(err?.message || 'Unable to load dashboard.'))
      .finally(() => setLoading(false));
  }, [days]);

  const m = data?.metrics || {};
  const reportChart = Object.entries(data?.reportsOverview || {}).map(([name, value]) => ({ name, value }));

  return (
    <div>
      <div className="ad-page-head">
        <div>
          <h1 className="ad-page-title">Platform overview</h1>
          <p className="ad-page-sub">Monitor platform activity and review pending actions.</p>
        </div>
        <select className="ad-select" value={days} onChange={(e) => setDays(Number(e.target.value))} aria-label="Date range">
          <option value={1}>Today</option>
          <option value={7}>Last 7 days</option>
          <option value={30}>Last 30 days</option>
          <option value={90}>Last 90 days</option>
        </select>
      </div>

      {error && <div className="ad-alert ad-alert--error">{error}</div>}
      {loading && !data ? (
        <div className="ad-card ad-empty">Loading platform metrics…</div>
      ) : data && (
        <>
          <div className="ad-metrics-grid">
            <div className="ad-metric">
              <div className="ad-metric__head"><span>Total users</span><Users size={16} /></div>
              <p className="ad-metric__val">{m.totalUsers ?? 0}</p>
              <p className="ad-metric__meta">Registered user accounts</p>
            </div>
            <div className="ad-metric">
              <div className="ad-metric__head"><span>Active accounts</span><Users size={16} /></div>
              <p className="ad-metric__val">{m.activeUsers ?? 0}</p>
              <p className="ad-metric__meta">Verified and unrestricted</p>
            </div>
            <div className="ad-metric">
              <div className="ad-metric__head"><span>Active listings</span><Building2 size={16} /></div>
              <p className="ad-metric__val">{m.activeListings ?? 0}</p>
              <p className="ad-metric__meta">Visible in discovery</p>
            </div>
            <div className="ad-metric">
              <div className="ad-metric__head"><span>Active households</span><Home size={16} /></div>
              <p className="ad-metric__val">{m.activeHouseholds ?? 0}</p>
              <p className="ad-metric__meta">Currently active groups</p>
            </div>
            <div className="ad-metric">
              <div className="ad-metric__head"><span>Pending reports</span><Flag size={16} /></div>
              <p className="ad-metric__val">{m.pendingReports ?? 0}</p>
              <p className="ad-metric__meta">Open or under review</p>
            </div>
            <div className="ad-metric">
              <div className="ad-metric__head"><span>New registrations</span><UserPlus size={16} /></div>
              <p className="ad-metric__val">{m.newRegistrations ?? 0}</p>
              <p className="ad-metric__meta">
                {m.registrationChangePct !== null && m.registrationChangePct !== undefined
                  ? `${m.registrationChangePct >= 0 ? '+' : ''}${m.registrationChangePct}% vs prior period`
                  : 'No prior period registrations'}
              </p>
            </div>
          </div>

          <div className="ad-charts-grid">
            <div className="ad-card">
              <h2 className="ad-chart-title">User growth</h2>
              <div style={{ width: '100%', height: 240 }}>
                {(data.userGrowth || []).length === 0 ? <div className="ad-empty">No registrations in this period.</div> : (
                  <ResponsiveContainer width="100%" height="100%">
                    <AreaChart data={data.userGrowth}>
                      <CartesianGrid stroke="#ECEEF1" strokeDasharray="3 3" vertical={false} />
                      <XAxis dataKey="date" tick={{ fill: '#626870', fontSize: 11 }} axisLine={false} tickLine={false} />
                      <YAxis allowDecimals={false} tick={{ fill: '#626870', fontSize: 11 }} axisLine={false} tickLine={false} />
                      <Tooltip />
                      <Area type="monotone" dataKey="count" stroke="#FF6855" strokeWidth={2} fill="#FF6855" fillOpacity={0.08} />
                    </AreaChart>
                  </ResponsiveContainer>
                )}
              </div>
            </div>

            <div className="ad-card">
              <h2 className="ad-chart-title">Property listing status</h2>
              <div style={{ width: '100%', height: 240 }}>
                {(data.listingStatuses || []).length === 0 ? <div className="ad-empty">No listings recorded yet.</div> : (
                  <ResponsiveContainer width="100%" height="100%">
                    <PieChart>
                      <Pie data={data.listingStatuses} dataKey="count" nameKey="status" innerRadius={52} outerRadius={86} paddingAngle={2}>
                        {data.listingStatuses.map((_, i) => <Cell key={i} fill={PIE_COLORS[i % PIE_COLORS.length]} />)}
                      </Pie>
                      <Tooltip />
                    </PieChart>
                  </ResponsiveContainer>
                )}
              </div>
            </div>

            <div className="ad-card">
              <h2 className="ad-chart-title">Top cities by active listings</h2>
              <div style={{ width: '100%', height: 240 }}>
                {(data.topCities || []).length === 0 ? <div className="ad-empty">No active city listings yet.</div> : (
                  <ResponsiveContainer width="100%" height="100%">
                    <BarChart data={data.topCities} layout="vertical" margin={{ left: 16 }}>
                      <CartesianGrid stroke="#ECEEF1" strokeDasharray="3 3" horizontal={false} />
                      <XAxis type="number" allowDecimals={false} tick={{ fill: '#626870', fontSize: 11 }} axisLine={false} tickLine={false} />
                      <YAxis type="category" dataKey="city" width={90} tick={{ fill: '#17191C', fontSize: 12 }} axisLine={false} tickLine={false} />
                      <Tooltip />
                      <Bar dataKey="count" fill="#262B31" radius={[0, 6, 6, 0]} />
                    </BarChart>
                  </ResponsiveContainer>
                )}
              </div>
            </div>

            <div className="ad-card">
              <h2 className="ad-chart-title">Reports overview</h2>
              <div style={{ width: '100%', height: 240 }}>
                <ResponsiveContainer width="100%" height="100%">
                  <BarChart data={reportChart}>
                    <CartesianGrid stroke="#ECEEF1" strokeDasharray="3 3" vertical={false} />
                    <XAxis dataKey="name" tick={{ fill: '#626870', fontSize: 11 }} axisLine={false} tickLine={false} />
                    <YAxis allowDecimals={false} tick={{ fill: '#626870', fontSize: 11 }} axisLine={false} tickLine={false} />
                    <Tooltip />
                    <Bar dataKey="value" fill="#FF6855" radius={[6, 6, 0, 0]} />
                  </BarChart>
                </ResponsiveContainer>
              </div>
            </div>
          </div>

          <div className="ad-charts-grid">
            <div className="ad-card">
              <h2 className="ad-chart-title">Pending administrative actions</h2>
              <div style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
                <div style={{ display: 'flex', justifyContent: 'space-between', padding: '8px 0', borderBottom: '1px solid #E6E8EB' }}>
                  <span>High-priority reports</span><strong>{data.pendingActions?.highPriorityReports ?? 0}</strong>
                </div>
                <div style={{ display: 'flex', justifyContent: 'space-between', padding: '8px 0', borderBottom: isSuperAdmin ? '1px solid #E6E8EB' : 'none' }}>
                  <span>Open investigations</span><strong>{data.pendingActions?.pendingInvestigations ?? 0}</strong>
                </div>
                {isSuperAdmin && (
                  <div style={{ display: 'flex', justifyContent: 'space-between', padding: '8px 0' }}>
                    <span>Expiring admin invitations</span><strong>{data.pendingActions?.expiringInvitations ?? 0}</strong>
                  </div>
                )}
              </div>
            </div>

            <div className="ad-card">
              <h2 className="ad-chart-title">Recent administrative activity</h2>
              {(data.recentActivity || []).length === 0 ? (
                <div className="ad-empty" style={{ padding: 18 }}>No recent activity recorded.</div>
              ) : (
                <div style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
                  {data.recentActivity.slice(0, 6).map((a) => (
                    <div key={a.id} style={{ display: 'flex', justifyContent: 'space-between', gap: 12, paddingBottom: 8, borderBottom: '1px solid #E6E8EB' }}>
                      <div>
                        <div style={{ fontWeight: 600, fontSize: 13 }}>{a.actionType.replace(/_/g, ' ')}</div>
                        <div style={{ fontSize: 12, color: '#626870' }}>{a.administratorName}</div>
                      </div>
                      <span className={`ad-badge ${a.outcome === 'SUCCESS' ? 'ad-badge--success' : 'ad-badge--danger'}`}>{a.outcome}</span>
                    </div>
                  ))}
                </div>
              )}
            </div>
          </div>
        </>
      )}
    </div>
  );
}
