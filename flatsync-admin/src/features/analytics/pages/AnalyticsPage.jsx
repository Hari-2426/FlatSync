import { useEffect, useState } from 'react';
import { Bar, BarChart, CartesianGrid, ResponsiveContainer, Tooltip, XAxis, YAxis } from 'recharts';
import { adminRequest } from '../../../services/adminApiClient';

export function AnalyticsPage() {
  const [days, setDays] = useState(30);
  const [users, setUsers] = useState(null);
  const [props, setProps] = useState(null);
  const [flatmates, setFlatmates] = useState(null);
  const [households, setHouseholds] = useState(null);
  const [mod, setMod] = useState(null);

  useEffect(() => {
    Promise.all([
      adminRequest(`/admin/analytics/users?days=${days}`).catch(() => null),
      adminRequest('/admin/analytics/properties').catch(() => null),
      adminRequest('/admin/analytics/flatmates').catch(() => null),
      adminRequest('/admin/analytics/households').catch(() => null),
      adminRequest('/admin/analytics/moderation').catch(() => null),
    ]).then(([u, p, f, h, m]) => {
      setUsers(u); setProps(p); setFlatmates(f); setHouseholds(h); setMod(m);
    });
  }, [days]);

  return (
    <div>
      <div className="ad-page-head">
        <div>
          <h1 className="ad-page-title">Platform Analytics</h1>
          <p className="ad-page-sub">Aggregate operational metrics. Private messages, balances, and preferences are excluded.</p>
        </div>
        <select className="ad-select" value={days} onChange={(e) => setDays(Number(e.target.value))}>
          <option value={7}>Last 7 days</option>
          <option value={30}>Last 30 days</option>
          <option value={90}>Last 90 days</option>
          <option value={365}>Last 12 months</option>
        </select>
      </div>

      <div className="ad-metrics-grid">
        <div className="ad-metric"><div className="ad-metric__head">Verified accounts</div><p className="ad-metric__val">{users?.verifiedAccounts ?? 0}</p><p className="ad-metric__meta">Of {users?.totalUsers ?? 0} total users</p></div>
        <div className="ad-metric"><div className="ad-metric__head">Onboarding completed</div><p className="ad-metric__val">{users?.onboardingCompleted ?? 0}</p><p className="ad-metric__meta">Completed setup</p></div>
        <div className="ad-metric"><div className="ad-metric__head">Visible flatmate profiles</div><p className="ad-metric__val">{flatmates?.visibleProfiles ?? 0}</p><p className="ad-metric__meta">{flatmates?.acceptanceRatePct ?? 0}% acceptance rate</p></div>
        <div className="ad-metric"><div className="ad-metric__head">Active households</div><p className="ad-metric__val">{households?.activeHouseholds ?? 0}</p><p className="ad-metric__meta">Avg occupancy: {households?.averageOccupancy ?? 0}</p></div>
        <div className="ad-metric"><div className="ad-metric__head">Avg report resolution</div><p className="ad-metric__val">{mod?.avgResolutionHours ?? 0}h</p><p className="ad-metric__meta">{mod?.resolvedReports ?? 0} resolved</p></div>
      </div>

      <div className="ad-charts-grid">
        <div className="ad-card">
          <h2 className="ad-chart-title">Users by city</h2>
          <div style={{ height: 260 }}>
            {(users?.cityDistribution || []).length === 0 ? <div className="ad-empty">No city data yet.</div> : (
              <ResponsiveContainer width="100%" height="100%">
                <BarChart data={users.cityDistribution}>
                  <CartesianGrid stroke="#ECEEF1" strokeDasharray="3 3" vertical={false} />
                  <XAxis dataKey="city" tick={{ fill: '#626870', fontSize: 11 }} axisLine={false} tickLine={false} />
                  <YAxis allowDecimals={false} tick={{ fill: '#626870', fontSize: 11 }} axisLine={false} tickLine={false} />
                  <Tooltip />
                  <Bar dataKey="count" fill="#262B31" radius={[6, 6, 0, 0]} />
                </BarChart>
              </ResponsiveContainer>
            )}
          </div>
        </div>

        <div className="ad-card">
          <h2 className="ad-chart-title">Average advertised rent by city (₹)</h2>
          <div style={{ height: 260 }}>
            {(props?.avgRentByCity || []).length === 0 ? <div className="ad-empty">No pricing data yet.</div> : (
              <ResponsiveContainer width="100%" height="100%">
                <BarChart data={props.avgRentByCity}>
                  <CartesianGrid stroke="#ECEEF1" strokeDasharray="3 3" vertical={false} />
                  <XAxis dataKey="city" tick={{ fill: '#626870', fontSize: 11 }} axisLine={false} tickLine={false} />
                  <YAxis tick={{ fill: '#626870', fontSize: 11 }} axisLine={false} tickLine={false} />
                  <Tooltip />
                  <Bar dataKey="avgRent" fill="#FF6855" radius={[6, 6, 0, 0]} />
                </BarChart>
              </ResponsiveContainer>
            )}
          </div>
        </div>
      </div>
    </div>
  );
}
