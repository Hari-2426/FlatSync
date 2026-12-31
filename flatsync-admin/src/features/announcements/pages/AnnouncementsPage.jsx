import { useCallback, useEffect, useState } from 'react';
import { Plus } from 'lucide-react';
import { adminRequest } from '../../../services/adminApiClient';
import { useAdminAuth } from '../../../context/AdminAuthContext';

export function AnnouncementsPage() {
  const { showToast } = useAdminAuth();
  const [rows, setRows] = useState([]);
  const [loading, setLoading] = useState(true);
  const [createOpen, setCreateOpen] = useState(false);
  const [title, setTitle] = useState('');
  const [content, setContent] = useState('');
  const [audienceType, setAudienceType] = useState('ALL_USERS');
  const [audienceCities, setAudienceCities] = useState('');
  const [priority, setPriority] = useState('NORMAL');
  const [previewData, setPreviewData] = useState(null);

  const load = useCallback(async () => {
    setLoading(true);
    try {
      const res = await adminRequest('/admin/announcements?page=0&size=50');
      setRows(res?.content || []);
    } catch (err) { showToast(err?.message || 'Unable to load announcements.', 'error'); }
    finally { setLoading(false); }
  }, [showToast]);

  useEffect(() => { load(); }, [load]);

  const handleCreate = async (e) => {
    e.preventDefault();
    try {
      await adminRequest('/admin/announcements', {
        method: 'POST',
        body: { title, content, audienceType, audienceCities: audienceType === 'SELECTED_CITIES' ? audienceCities : null, priority },
      });
      showToast('Announcement draft saved.');
      setCreateOpen(false); setTitle(''); setContent(''); load();
    } catch (err) { showToast(err?.message || 'Could not create draft.', 'error'); }
  };

  const openPreview = async (id) => {
    try { setPreviewData(await adminRequest(`/admin/announcements/${id}/preview`, { method: 'POST' })); }
    catch (err) { showToast(err?.message || 'Preview failed.', 'error'); }
  };

  const publish = async (id) => {
    try {
      await adminRequest(`/admin/announcements/${id}/publish`, { method: 'POST' });
      showToast('Announcement published to eligible users.');
      setPreviewData(null); load();
    } catch (err) { showToast(err?.message || 'Publish failed.', 'error'); }
  };

  const archive = async (id) => {
    try {
      await adminRequest(`/admin/announcements/${id}/archive`, { method: 'POST' });
      showToast('Announcement archived.'); load();
    } catch (err) { showToast(err?.message || 'Archive failed.', 'error'); }
  };

  return (
    <div>
      <div className="ad-page-head">
        <div>
          <h1 className="ad-page-title">Announcements</h1>
          <p className="ad-page-sub">Draft, preview audience size, and publish in-app announcements respecting user preferences.</p>
        </div>
        <button type="button" className="ad-btn ad-btn--primary" onClick={() => setCreateOpen(true)}>
          <Plus size={15} /> New announcement
        </button>
      </div>

      <div className="ad-card ad-card--flush">
        <div className="ad-table-wrap">
          <table className="ad-table">
            <thead><tr><th>Title</th><th>Audience</th><th>Priority</th><th>Status</th><th>Estimated</th><th>Delivered</th><th>Actions</th></tr></thead>
            <tbody>
              {loading ? <tr><td colSpan={7} className="ad-empty">Loading…</td></tr>
                : rows.length === 0 ? <tr><td colSpan={7} className="ad-empty">No announcements created yet.</td></tr>
                  : rows.map((a) => (
                    <tr key={a.id}>
                      <td><strong>{a.title}</strong></td>
                      <td>{a.audienceType.replace(/_/g, ' ')}</td>
                      <td><span className={`ad-badge ${a.priority === 'URGENT' ? 'ad-badge--danger' : a.priority === 'IMPORTANT' ? 'ad-badge--accent' : ''}`}>{a.priority}</span></td>
                      <td><span className={`ad-badge ${a.status === 'PUBLISHED' ? 'ad-badge--success' : a.status === 'DRAFT' ? 'ad-badge--warning' : ''}`}>{a.status}</span></td>
                      <td>{a.estimatedCount}</td>
                      <td>{a.deliveredCount}</td>
                      <td>
                        <div style={{ display: 'flex', gap: 6 }}>
                          {a.status === 'DRAFT' && (
                            <button type="button" className="ad-btn ad-btn--primary" onClick={() => openPreview(a.id)}>Preview &amp; publish</button>
                          )}
                          {a.status !== 'ARCHIVED' && (
                            <button type="button" className="ad-btn ad-btn--secondary" onClick={() => archive(a.id)}>Archive</button>
                          )}
                        </div>
                      </td>
                    </tr>
                  ))}
            </tbody>
          </table>
        </div>
      </div>

      {createOpen && (
        <div className="ad-overlay" role="dialog" aria-modal="true">
          <div className="ad-modal">
            <h3 className="ad-modal__title">Create announcement draft</h3>
            <form onSubmit={handleCreate}>
              <div className="ad-field"><label className="ad-label">Title</label><input className="ad-input" required value={title} onChange={(e) => setTitle(e.target.value)} /></div>
              <div className="ad-field"><label className="ad-label">Message</label><textarea className="ad-textarea" rows={4} required value={content} onChange={(e) => setContent(e.target.value)} /></div>
              <div className="ad-field">
                <label className="ad-label">Target audience</label>
                <select className="ad-select" value={audienceType} onChange={(e) => setAudienceType(e.target.value)}>
                  <option value="ALL_USERS">All eligible users</option>
                  <option value="FINDING_FLAT">Users searching for flats</option>
                  <option value="FINDING_FLATMATE">Users searching for flatmates</option>
                  <option value="PROPERTY_OWNERS">Property owners</option>
                  <option value="HOUSEHOLD_MEMBERS">Active household members</option>
                  <option value="SELECTED_CITIES">Selected cities</option>
                </select>
              </div>
              {audienceType === 'SELECTED_CITIES' && (
                <div className="ad-field"><label className="ad-label">Cities (comma-separated)</label><input className="ad-input" value={audienceCities} onChange={(e) => setAudienceCities(e.target.value)} placeholder="Bengaluru, Hyderabad" /></div>
              )}
              <div className="ad-field">
                <label className="ad-label">Priority</label>
                <select className="ad-select" value={priority} onChange={(e) => setPriority(e.target.value)}>
                  <option value="NORMAL">Normal</option>
                  <option value="IMPORTANT">Important</option>
                  <option value="URGENT">Urgent</option>
                </select>
              </div>
              <div className="ad-modal__foot">
                <button type="button" className="ad-btn ad-btn--secondary" onClick={() => setCreateOpen(false)}>Cancel</button>
                <button type="submit" className="ad-btn ad-btn--primary">Save draft</button>
              </div>
            </form>
          </div>
        </div>
      )}

      {previewData && (
        <div className="ad-overlay" role="dialog" aria-modal="true">
          <div className="ad-modal">
            <h3 className="ad-modal__title">Confirm publish</h3>
            <p className="ad-modal__sub">Estimated eligible recipients: <strong>{previewData.estimatedRecipients}</strong></p>
            <div className="ad-card" style={{ background: '#F7F8FA', padding: 14, marginBottom: 14 }}>
              <strong>{previewData.announcement.title}</strong>
              <p style={{ margin: '6px 0 0', fontSize: 13.5, color: '#626870' }}>{previewData.announcement.content}</p>
            </div>
            <div className="ad-modal__foot">
              <button type="button" className="ad-btn ad-btn--secondary" onClick={() => setPreviewData(null)}>Cancel</button>
              <button type="button" className="ad-btn ad-btn--primary" onClick={() => publish(previewData.announcement.id)}>Publish now</button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
