import { useCallback, useEffect, useState } from 'react';
import { adminRequest } from '../../../services/adminApiClient';
import { useAdminAuth } from '../../../context/AdminAuthContext';

export function PlatformSettingsPage() {
  const { showToast } = useAdminAuth();
  const [settings, setSettings] = useState([]);
  const [drafts, setDrafts] = useState({});
  const [loading, setLoading] = useState(true);
  const [savingKey, setSavingKey] = useState(null);

  const load = useCallback(async () => {
    setLoading(true);
    try {
      const list = await adminRequest('/admin/settings');
      setSettings(Array.isArray(list) ? list : []);
      const map = {};
      (list || []).forEach((s) => { map[s.key] = s.value; });
      setDrafts(map);
    } catch (err) { showToast(err?.message || 'Unable to load settings.', 'error'); }
    finally { setLoading(false); }
  }, [showToast]);

  useEffect(() => { load(); }, [load]);

  const save = async (s) => {
    setSavingKey(s.key);
    try {
      await adminRequest(`/admin/settings/${s.key}`, {
        method: 'PUT',
        body: { value: String(drafts[s.key]), reason: 'Updated from Platform Settings' },
      });
      showToast(`Updated ${s.key}.`);
      load();
    } catch (err) { showToast(err?.message || 'Could not update setting.', 'error'); }
    finally { setSavingKey(null); }
  };

  return (
    <div>
      <div className="ad-page-head">
        <div>
          <h1 className="ad-page-title">Platform Settings</h1>
          <p className="ad-page-sub">Allowlisted operational settings only. Secrets and infrastructure credentials are never exposed.</p>
        </div>
      </div>

      <div className="ad-card">
        {loading ? <div className="ad-empty">Loading settings…</div> : settings.map((s) => (
          <div key={s.key} style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 16, padding: '16px 0', borderBottom: '1px solid #E6E8EB', flexWrap: 'wrap' }}>
            <div style={{ flex: 1, minWidth: 240 }}>
              <div style={{ fontWeight: 700, fontSize: 14 }}><code>{s.key}</code></div>
              <div style={{ fontSize: 13, color: '#626870', marginTop: 2 }}>{s.description}</div>
            </div>
            <div style={{ display: 'flex', alignItems: 'center', gap: 10 }}>
              {s.valueType === 'BOOLEAN' ? (
                <select className="ad-select" value={drafts[s.key] || 'false'} onChange={(e) => setDrafts((d) => ({ ...d, [s.key]: e.target.value }))}>
                  <option value="true">Enabled</option>
                  <option value="false">Disabled</option>
                </select>
              ) : (
                <input type="number" className="ad-input" style={{ width: 110 }} value={drafts[s.key] || ''} onChange={(e) => setDrafts((d) => ({ ...d, [s.key]: e.target.value }))} />
              )}
              <button type="button" className="ad-btn ad-btn--primary" disabled={savingKey === s.key || drafts[s.key] === s.value} onClick={() => save(s)}>
                {savingKey === s.key ? 'Saving…' : 'Save'}
              </button>
            </div>
          </div>
        ))}
      </div>
    </div>
  );
}
